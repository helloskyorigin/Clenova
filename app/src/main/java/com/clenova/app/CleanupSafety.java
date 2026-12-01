package com.clenova.app;
/** Pure fail-closed identity predicates shared by media approval and receipts. */
final class CleanupSafety {
    private CleanupSafety(){}
    static boolean receiptItem(String version,long bytes,long added,long modified,int category,boolean combined){
        return version!=null&&!version.isEmpty()&&bytes>0&&added>0&&modified>=added&&(combined?category>=0&&category<3:category>=-1&&category<3);
    }
    static long sumBytes(long current,long added){
        if(current<0||added<0)return 0;
        return Long.MAX_VALUE-current<added?Long.MAX_VALUE:current+added;
    }

    static boolean sameVersion(String a,String b){return a!=null&&!a.isEmpty()&&a.equals(b);}
    static boolean sameGenerations(long added,long modified,long freshAdded,long freshModified){
        return added>0&&modified>=added&&added==freshAdded&&modified==freshModified;
    }
    static boolean trashConfirmed(long modified,long added,long observedModified,long observedAdded){
        return added>0&&modified>=added&&observedAdded==added&&observedModified>modified;
    }
}
