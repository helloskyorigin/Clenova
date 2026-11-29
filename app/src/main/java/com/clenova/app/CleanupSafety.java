package com.clenova.app;
/** Pure fail-closed identity predicates shared by media approval and receipts. */
final class CleanupSafety {
    private CleanupSafety(){}
    static boolean sameVersion(String a,String b){return a!=null&&!a.isEmpty()&&a.equals(b);}
    static boolean sameGenerations(long added,long modified,long freshAdded,long freshModified){
        return added>0&&modified>=added&&added==freshAdded&&modified==freshModified;
    }
    static boolean trashConfirmed(long modified,long added,long observedModified,long observedAdded){
        return added>0&&modified>=added&&observedAdded==added&&observedModified>modified;
    }
}
