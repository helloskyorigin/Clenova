package com.clenova.app;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobParameters;
import android.app.job.JobService;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

/** Cancellable read-only background discovery. All persisted results are non-executable aggregates. */
public final class AutopilotJobService extends JobService {
    private final Handler main=new Handler(Looper.getMainLooper());
    private SmartMediaScan scan;
    private JobParameters running;
    private Runnable deadline;
    @Override public boolean onStartJob(JobParameters params){
        AppPreferences prefs=new AppPreferences(this);
        final String revision=params.getExtras().getString("revision","");
        final int mask=ToolAccess.mediaMask(this);
        final int eligible=AutopilotScheduler.eligible(this,prefs);
        if(!prefs.autopilot()||!prefs.onboardingComplete()||eligible==0||revision.isEmpty()||!revision.equals(AutopilotScheduler.revision(this)))return false;
        if(running!=null)return false;
        final SmartMediaScan work;
        try{work=new SmartMediaScan(this,prefs,new ProtectedFiles(this),new ProtectedFolders(this));}
        catch(RuntimeException|OutOfMemoryError e){safeFailure(revision,mask,eligible);return false;}
        running=params;scan=work;
        deadline=()->{if(running==params){cancelScan();try{safeFailure(revision,mask,eligible);}finally{jobFinished(params,false);}}};
        main.postDelayed(deadline,120000);
        try{new Thread(()->{
            try{android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);}catch(RuntimeException ignored){}
            try{
                SmartMediaScan.Result result=work.runScheduled((stage,done,total)->{},(eligible&3)!=0,(eligible&4)!=0,(eligible&1)!=0,(eligible&2)!=0);
                DeviceOverview.Snapshot storage=null;
                try{storage=new DeviceOverview(this,prefs).runForAgent(DeviceEvidencePolicy.STORAGE);}catch(RuntimeException|OutOfMemoryError ignored){}
                final DeviceOverview.Snapshot measured=storage;
                main.post(()->complete(params,work,revision,mask,eligible,result,measured));
            }catch(Exception|OutOfMemoryError e){main.post(()->complete(params,work,revision,mask,eligible,null,null));}
        },"Clenova-autopilot").start();}catch(RuntimeException|OutOfMemoryError e){cancelScan();safeFailure(revision,mask,eligible);return false;}
        return true;
    }
    private void complete(JobParameters params,SmartMediaScan work,String revision,int mask,int eligible,SmartMediaScan.Result result,DeviceOverview.Snapshot storage){
        if(running!=params||scan!=work)return;
        cancelScan();
        try{
        AppPreferences prefs=new AppPreferences(this);
        if(result!=null&&prefs.autopilot()&&prefs.onboardingComplete()&&mask==ToolAccess.mediaMask(this)
            &&eligible==AutopilotScheduler.eligible(this,prefs)&&revision.equals(AutopilotScheduler.revision(this))){
            if(!AutopilotPolicy.completeCoverage(eligible,result.imagesScanned,result.similarScanned,result.videosScanned)){safeFailure(revision,mask,eligible);return;}
            int duplicates=(eligible&1)!=0?result.groups.get(SmartMediaScan.DUPLICATES).size():0;
            int similar=(eligible&2)!=0?result.groups.get(SmartMediaScan.SIMILAR).size():0;
            int videos=(eligible&4)!=0?result.groups.get(SmartMediaScan.VIDEOS).size():0;
            int count=duplicates+similar+videos;
            long duplicateBytes=(eligible&1)!=0?result.bytes(SmartMediaScan.DUPLICATES):0;
            long similarBytes=(eligible&2)!=0?result.bytes(SmartMediaScan.SIMILAR):0;
            long videoBytes=(eligible&4)!=0?result.bytes(SmartMediaScan.VIDEOS):0;
            if(!AutopilotPolicy.validEvidence(eligible,count,duplicates,similar,videos,duplicateBytes,similarBytes,videoBytes)){
                safeFailure(revision,mask,eligible);return;
            }
            boolean partial=result.partial||result.limited||eligible!=AutopilotScheduler.requested(prefs)||((eligible&3)!=0&&!result.imagesScanned)||((eligible&4)!=0&&!result.videosScanned);
            final long checked=System.currentTimeMillis();
            android.content.SharedPreferences state=AutopilotScheduler.state(this);
            java.util.Map<String,?> old=state.getAll();
            android.content.SharedPreferences.Editor edit=state.edit().remove("failed").putLong("checked",checked).putInt("eligible",eligible).putInt("count",count).putInt("duplicates",duplicates).putInt("similar",similar).putInt("videos",videos).putLong("duplicate_bytes",duplicateBytes).putLong("similar_bytes",similarBytes).putLong("video_bytes",videoBytes).putInt("evidence_version",AutopilotPolicy.EVIDENCE_VERSION).putBoolean("partial",partial);
            edit.remove("storage_total").remove("storage_free").remove("storage_checked").remove("storage_previous_total").remove("storage_previous_free").remove("storage_previous_checked");
            if(storage!=null&&storage.storageKnown()){
                edit.putLong("storage_total",storage.total).putLong("storage_free",storage.free).putLong("storage_checked",checked);
                Object oldTotal=old.get("storage_total"),oldFree=old.get("storage_free"),oldChecked=old.get("storage_checked");
                if(revision.equals(old.get("revision"))&&oldTotal instanceof Long&&oldFree instanceof Long&&oldChecked instanceof Long&&oldChecked.equals(old.get("checked"))
                    &&AutopilotPolicy.comparable(storage.total,storage.free,checked,(Long)oldTotal,(Long)oldFree,(Long)oldChecked,prefs.scanDays())){
                    edit.putLong("storage_previous_total",(Long)oldTotal).putLong("storage_previous_free",(Long)oldFree).putLong("storage_previous_checked",(Long)oldChecked);
                }
            }
            boolean saved=edit.commit();
            if(!saved){safeFailure(revision,mask,eligible);return;}
            try{new ActivityHistory(this).add(null,"autopilot","Autopilot check", (partial?"Partial check · ":"")+count+" category candidates found. No files removed.",0,result.examined,false);if(count>0&&prefs.canNotify(0)){AutopilotScheduler.Evidence evidence=AutopilotScheduler.evidence(this,prefs);if(evidence!=null)notifyReview(evidence);}else{NotificationManager nm=getSystemService(NotificationManager.class);if(nm!=null)nm.cancel("agent_updates",0);}}catch(RuntimeException|OutOfMemoryError ignored){/* Evidence was saved; optional history or notification must not strand the job. */}
        }else if(result==null)safeFailure(revision,mask,eligible);
        }catch(RuntimeException|OutOfMemoryError e){safeFailure(revision,mask,eligible);}
        finally{jobFinished(params,false);}
    }
    private void safeFailure(String revision,int mask,int eligible){
        try{recordFailure(revision,mask,eligible);}catch(RuntimeException|OutOfMemoryError ignored){}
    }
    private void recordFailure(String revision,int mask,int eligible){
        AppPreferences p=new AppPreferences(this);
        if(p.autopilot()&&p.onboardingComplete()&&mask==ToolAccess.mediaMask(this)
            &&eligible==AutopilotScheduler.eligible(this,p)&&revision.equals(AutopilotScheduler.revision(this))){
            AutopilotScheduler.state(this).edit().remove("checked").remove("count").remove("duplicates").remove("similar").remove("videos").remove("duplicate_bytes").remove("similar_bytes").remove("video_bytes").remove("evidence_version").remove("partial").remove("storage_total").remove("storage_free").remove("storage_checked").remove("storage_previous_total").remove("storage_previous_free").remove("storage_previous_checked").putInt("eligible",eligible).putLong("failed",System.currentTimeMillis()).commit();
            NotificationManager nm=getSystemService(NotificationManager.class);if(nm!=null)nm.cancel("agent_updates",0);
        }
    }
    private void notifyReview(AutopilotScheduler.Evidence evidence){
        try{
            NotificationManager nm=getSystemService(NotificationManager.class);if(nm==null)return;
            if(!AutopilotPolicy.notifyFinding(new AppPreferences(this).canNotify(0),evidence.count,evidence.recommendedTask(),evidence.checked,AutopilotScheduler.state(this).getLong("last_notified",0))){nm.cancel("agent_updates",0);return;}
            Intent open=new Intent(this,MainActivity.class).setAction(AutopilotScheduler.ACTION_REVIEW).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(AutopilotScheduler.EXTRA_REVISION,evidence.revision).putExtra(AutopilotScheduler.EXTRA_CHECKED,evidence.checked).putExtra(AutopilotScheduler.EXTRA_TASK,evidence.recommendedTask());
            PendingIntent target=PendingIntent.getActivity(this,AutopilotScheduler.JOB_ID,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
            Notification notification=new Notification.Builder(this,"agent_updates").setSmallIcon(android.R.drawable.ic_menu_search)
                .setContentTitle("Clenova Agent").setContentText("Cleanup candidates ready for a fresh review.")
                .setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(target).setAutoCancel(true).build();
            nm.notify("agent_updates",0,notification);AutopilotScheduler.state(this).edit().putLong("last_notified",evidence.checked).apply();
        }catch(RuntimeException ignored){}
    }
    private void cancelScan(){
        if(deadline!=null)main.removeCallbacks(deadline);deadline=null;
        if(scan!=null)scan.cancel();scan=null;running=null;
    }
    @Override public boolean onStopJob(JobParameters params){if(running==params)cancelScan();return false;}
    @Override public void onDestroy(){cancelScan();super.onDestroy();}
}
