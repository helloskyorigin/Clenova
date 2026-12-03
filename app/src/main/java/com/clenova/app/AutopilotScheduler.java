package com.clenova.app;

import android.app.NotificationManager;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import java.util.UUID;

/** Persistent OS schedule, local aggregate only. Never stores a deletion plan or file URI. */
final class AutopilotScheduler {
    static final int JOB_ID=0x434c55;
    private static final String STORE="clenova_autopilot";
    static final String ACTION_REVIEW="com.clenova.app.AUTOPILOT_REVIEW";
    static final String EXTRA_REVISION="autopilot_revision",EXTRA_CHECKED="autopilot_checked",EXTRA_TASK="autopilot_task";
    static SharedPreferences state(Context c){return c.getSharedPreferences(STORE,Context.MODE_PRIVATE);}
    static String revision(Context c){return state(c).getString("revision","");}
    static int requested(AppPreferences p){return (p.discovery(0)?1:0)|(p.discovery(1)?2:0)|(p.discovery(2)?4:0);}
    static int eligible(Context c,AppPreferences p){return AutopilotPolicy.eligible(requested(p),ToolAccess.mediaMask(c));}
    static void clear(Context c){
        JobScheduler js=c.getSystemService(JobScheduler.class);
        if(js!=null)try{js.cancel(JOB_ID);}catch(RuntimeException ignored){}
        state(c).edit().clear().putString("revision",UUID.randomUUID().toString()).commit();
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        if(nm!=null)nm.cancel("agent_updates",0);
    }
    static void changed(Context c,AppPreferences p){clear(c);reconcile(c,p);}
    static boolean reconcile(Context c,AppPreferences p){
        JobScheduler js=c.getSystemService(JobScheduler.class);
        if(js==null)return false;
        try{
            if(!p.autopilot()||!p.onboardingComplete()||requested(p)==0){
                if(js.getPendingJob(JOB_ID)!=null||state(c).contains("checked")||state(c).contains("failed"))clear(c);
                return false;
            }
            int mask=ToolAccess.mediaMask(c);
            if(eligible(c,p)==0){if(js.getPendingJob(JOB_ID)!=null||state(c).contains("checked")||state(c).contains("failed"))clear(c);return false;}
            long interval=AutopilotPolicy.interval(p.scanDays());
            JobInfo old=js.getPendingJob(JOB_ID);
            if(old!=null&&old.getIntervalMillis()==interval&&state(c).getInt("scheduled_mask",-1)==mask&&state(c).getInt("scheduled_categories",0)==requested(p)&&old.getExtras().getString("revision","").equals(revision(c))&&!revision(c).isEmpty())return true;
            clear(c);
            String revision=revision(c);if(revision.isEmpty()||!state(c).edit().putInt("scheduled_mask",mask).putInt("scheduled_categories",requested(p)).commit())return false;
            android.os.PersistableBundle extras=new android.os.PersistableBundle();extras.putString("revision",revision);
            JobInfo info=new JobInfo.Builder(JOB_ID,new ComponentName(c,AutopilotJobService.class))
                .setPeriodic(interval,Math.min(interval,6L*60*60*1000))
                .setPersisted(true).setRequiresCharging(true).setRequiresBatteryNotLow(true)
                .setExtras(extras).build();
            return js.schedule(info)==JobScheduler.RESULT_SUCCESS;
        }catch(RuntimeException e){return false;}
    }
    static boolean scheduled(Context c){
        JobScheduler js=c.getSystemService(JobScheduler.class);
        try{return js!=null&&js.getPendingJob(JOB_ID)!=null;}catch(RuntimeException e){return false;}
    }
    /** One immutable aggregate snapshot: no URI, name, selection or executable approval. */
    static final class Evidence {
        final int eligible,count,duplicates,similar,videos;
        final long checked,duplicateBytes,similarBytes,videoBytes;
        final boolean partial;
        final String revision;
        Evidence(int eligible,int count,int duplicates,int similar,int videos,long checked,long duplicateBytes,long similarBytes,long videoBytes,boolean partial,String revision){
            this.eligible=eligible;this.count=count;this.duplicates=duplicates;this.similar=similar;this.videos=videos;this.checked=checked;
            this.duplicateBytes=duplicateBytes;this.similarBytes=similarBytes;this.videoBytes=videoBytes;this.partial=partial;this.revision=revision;
        }
        int recommendedTask(){return AutopilotPolicy.recommendedTask(eligible,duplicateBytes,similarBytes,videoBytes);}
    }
    private static int number(java.util.Map<String,?> m,String key,int fallback){Object value=m.get(key);return value instanceof Integer?(Integer)value:fallback;}
    private static long time(java.util.Map<String,?> m,String key,long fallback){Object value=m.get(key);return value instanceof Long?(Long)value:fallback;}
    static Evidence evidence(Context c,AppPreferences p){
        if(!p.autopilot()||!p.onboardingComplete()||!scheduled(c))return null;
        java.util.Map<String,?> m=state(c).getAll();
        int allowed=eligible(c,p),count=number(m,"count",-1),d=number(m,"duplicates",-1),s=number(m,"similar",-1),v=number(m,"videos",-1);
        long checked=time(m,"checked",0),db=time(m,"duplicate_bytes",-1),sb=time(m,"similar_bytes",-1),vb=time(m,"video_bytes",-1);
        if(number(m,"evidence_version",0)!=AutopilotPolicy.EVIDENCE_VERSION||number(m,"eligible",0)!=allowed
            ||number(m,"scheduled_mask",-1)!=ToolAccess.mediaMask(c)||number(m,"scheduled_categories",0)!=requested(p)
            ||!AutopilotPolicy.fresh(checked,System.currentTimeMillis(),p.scanDays())
            ||!AutopilotPolicy.validEvidence(allowed,count,d,s,v,db,sb,vb))return null;
        Object rev=m.get("revision");if(!(rev instanceof String)||((String)rev).isEmpty())return null;
        return new Evidence(allowed,count,d,s,v,checked,db,sb,vb,!Boolean.FALSE.equals(m.get("partial")),(String)rev);
    }
    /** Storage observations are tied to the same completed, current background check. */
    static final class StorageInsight {
        final long total,free,checked,previousFree,previousChecked;
        final boolean comparable;
        StorageInsight(long total,long free,long checked,long previousFree,long previousChecked,boolean comparable){
            this.total=total;this.free=free;this.checked=checked;this.previousFree=previousFree;this.previousChecked=previousChecked;this.comparable=comparable;
        }
        boolean low(){return AutopilotPolicy.lowStorage(total,free);}
        long delta(){return comparable?AutopilotPolicy.availableDelta(free,previousFree):0;}
    }
    static StorageInsight storageInsight(Context c,AppPreferences p){
        Evidence e=evidence(c,p);if(e==null)return null;
        java.util.Map<String,?> m=state(c).getAll();
        long total=time(m,"storage_total",-1),free=time(m,"storage_free",-1),checked=time(m,"storage_checked",0);
        if(!e.revision.equals(m.get("revision"))||checked!=e.checked||!AutopilotPolicy.storageCurrent(total,free,checked,System.currentTimeMillis(),p.scanDays()))return null;
        long oldTotal=time(m,"storage_previous_total",-1),oldFree=time(m,"storage_previous_free",-1),oldChecked=time(m,"storage_previous_checked",0);
        return new StorageInsight(total,free,checked,oldFree,oldChecked,AutopilotPolicy.comparable(total,free,checked,oldTotal,oldFree,oldChecked,p.scanDays()));
    }
    static String storageSummary(Context c,AppPreferences p){
        StorageInsight s=storageInsight(c,p);if(s==null)return "";
        String summary=AppStrings.translate(p.language(),"Last background storage check")+": "+DeviceOverview.format(s.free)+" / "+DeviceOverview.format(s.total)+" "+AppStrings.translate(p.language(),"free");
        if(s.low())summary+=" · "+AppStrings.translate(p.language(),"Storage was low");
        if(s.comparable){
            long delta=s.delta();
            summary+="\n"+AppStrings.translate(p.language(),delta==0?"Available space unchanged":delta<0?"Less available since previous check":"More available since previous check");
            if(delta!=0)summary+=": "+DeviceOverview.format(Math.abs(delta));
        }
        return summary;
    }
    static boolean sameFinding(Evidence expected,Evidence current){
        return expected!=null&&current!=null&&AutopilotPolicy.sameFinding(expected.revision,current.revision,expected.checked,current.checked,expected.recommendedTask(),current.recommendedTask());
    }
    static boolean matchesIntent(android.content.Intent intent,Evidence current){
        return intent!=null&&ACTION_REVIEW.equals(intent.getAction())&&current!=null&&AutopilotPolicy.sameFinding(intent.getStringExtra(EXTRA_REVISION),current.revision,intent.getLongExtra(EXTRA_CHECKED,0),current.checked,intent.getIntExtra(EXTRA_TASK,-1),current.recommendedTask());
    }
    static String status(Context c,AppPreferences p){
        if(!p.autopilot())return "Autopilot paused";
        int wanted=requested(p),allowed=eligible(c,p);
        if(wanted==0)return "Choose media discovery in Agent settings";
        if(allowed==0)return "Full media access needed for background checks";
        SharedPreferences s=state(c);
        Evidence evidence=evidence(c,p);
        if(evidence!=null){
            String when=java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(new java.util.Date(evidence.checked));
            return (evidence.count>0?evidence.count+" category candidates": evidence.partial?"No candidates in checked items":"No candidates found")
                +(evidence.partial?" · Partial check":"")+" · "+when;
        }
        long failed=s.getLong("failed",0);
        if(s.getInt("eligible",0)==allowed&&AutopilotPolicy.fresh(failed,System.currentTimeMillis(),p.scanDays()))return "Last background check incomplete · Try a manual scan";
        return scheduled(c)?"Background check scheduled · While charging":"Background check not scheduled";
    }
    static String breakdown(Context c,AppPreferences p){
        Evidence e=evidence(c,p);if(e==null)return "";
        java.util.List<String> items=new java.util.ArrayList<>();
        if(e.duplicates>0)items.add(e.duplicates+" duplicate copies");
        if(e.similar>0)items.add(e.similar+" similar photos");
        if(e.videos>0)items.add(e.videos+" large videos");
        return String.join(" · ",items);
    }
    private AutopilotScheduler(){}
}
