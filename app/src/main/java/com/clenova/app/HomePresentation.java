package com.clenova.app;

/** Presentation helpers for observed device metadata. No device operations or inferred savings. */
final class HomePresentation {
    static final int BAR_MAX=1000;
    static int progress(long total,long free){
        if(!DeviceEvidencePolicy.validStorage(total,free))return -1;
        return (int)Math.round((total-free)*(double)BAR_MAX/total);
    }
    static int columns(int widthDp,float fontScale){return widthDp<340||fontScale>1.15f?1:2;}
    static String refreshStatus(boolean refreshing,boolean known,boolean finished,boolean partial){
        return refreshing?"Updating device data…":status(known,finished,partial);
    }
    static String status(boolean known,boolean finished,boolean partial){
        if(!finished)return "Reading device data";
        if(!known)return "Storage unavailable · Try again later";
        return partial?"Limited overview · Some data unavailable":"Read from your device";
    }
    static String candidateStatus(boolean access,boolean scanFinished,boolean categoryChecked,boolean partial,boolean failed){
        if(!access)return "Access unavailable";
        if(categoryChecked)return partial?"No items in checked media":"No items";
        return failed||scanFinished?"Not checked":"Checking…";
    }
    static long sumCandidateBytes(long a,long b,long c){
        if(a<0||b<0||c<0)return 0;
        long first=Long.MAX_VALUE-a<b?Long.MAX_VALUE:a+b;
        return Long.MAX_VALUE-first<c?Long.MAX_VALUE:first+c;
    }
    static int share(long total,long bytes){if(total<=0||bytes<0||bytes>total)return -1;return (int)Math.round(bytes*(double)BAR_MAX/total);}
    static final int AGENT_OPEN=-1, AGENT_STORAGE=-2;
    /** Only a fresh, measured category can become a suggested read-only Agent task. */
    static int recommendedTask(boolean fresh,boolean storageKnown,long total,long free,boolean photos,boolean similar,boolean videos,long duplicates,long lookalikes,long largeVideos){
        if(!fresh)return AGENT_OPEN;
        long best=0;int task=AGENT_OPEN;
        long[] bytes={duplicates,lookalikes,largeVideos};boolean[] checked={photos,photos&&similar,videos};int[] routes={1,7,5};
        for(int i=0;i<bytes.length;i++)if(checked[i]&&bytes[i]>best){best=bytes[i];task=routes[i];}
        if(task!=AGENT_OPEN)return task;
        return storageKnown&&DeviceEvidencePolicy.lowStorage(total,free)?AGENT_STORAGE:AGENT_OPEN;
    }
    static boolean freshCandidates(boolean refreshing,boolean finished,boolean foreground,boolean available,int capturedMask,int currentMask,long capturedAt,long currentAt,String capturedRevision,String revision){
        return !refreshing&&finished&&foreground&&available&&capturedMask==currentMask&&capturedAt>0&&capturedAt==currentAt&&capturedRevision!=null&&capturedRevision.equals(revision);
    }
    private HomePresentation(){}
}
