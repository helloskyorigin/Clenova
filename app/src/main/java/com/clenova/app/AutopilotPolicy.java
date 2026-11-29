package com.clenova.app;

/** Pure scheduling and access rules. Selected-only grants are foreground-only. */
final class AutopilotPolicy {
    static final long DAY=86400000L;
    static final int DUPLICATES=1, SIMILAR=2, VIDEOS=4;
    static int eligible(int requested,int mediaMask){
        return requested & (((mediaMask&1)!=0?DUPLICATES|SIMILAR:0)|((mediaMask&2)!=0?VIDEOS:0));
    }
    static long interval(int days){return (days==3||days==7?days:1)*DAY;}
    static boolean fresh(long checked,long now,int days){
        return checked>0&&now>=checked&&now-checked<=2*interval(days);
    }
    static final int EVIDENCE_VERSION=1;
    static boolean validEvidence(int eligible,int count,int duplicates,int similar,int videos,long duplicateBytes,long similarBytes,long videoBytes){
        if(eligible<=0||(eligible&~7)!=0||count<0||duplicates<0||similar<0||videos<0)return false;
        if((long)duplicates+similar+videos!=count)return false;
        int[] counts={duplicates,similar,videos};long[] bytes={duplicateBytes,similarBytes,videoBytes};
        for(int i=0;i<3;i++){
            if(bytes[i]<0||(counts[i]==0)!=(bytes[i]==0))return false;
            if((eligible&(1<<i))==0&&(counts[i]!=0||bytes[i]!=0))return false;
        }
        return true;
    }
    // Rank only observed eligible candidates; stable tie-breaking favors exact duplicates.
    static int recommendedTask(int eligible,long duplicates,long similar,long videos){
        long best=0;int task=-1;long[] sizes={duplicates,similar,videos};int[] tasks={1,7,5};
        for(int i=0;i<3;i++)if((eligible&(1<<i))!=0&&sizes[i]>best){best=sizes[i];task=tasks[i];}
        return task;
    }
    private AutopilotPolicy(){}
}
