package com.clenova.app;
public final class HistoryPresentationTest {
    static void check(boolean ok){if(!ok)throw new AssertionError("History presentation policy");}
    public static void main(String[] args){
        check(HistoryPresentation.verifiedTrash("cleanup","Duplicate photos moved to Trash",2));
        check(!HistoryPresentation.verifiedTrash("cleanup","Document removal reported",9));
        check(!HistoryPresentation.verifiedTrash("cleanup","Duplicate photos moved to Trash",0));
        check(!HistoryPresentation.verifiedTrash("photo_compression","Photos compressed",5));
        check(!HistoryPresentation.verifiedTrash("autopilot","Autopilot check",99));
        check(HistoryPresentation.matches(1,"autopilot")&&HistoryPresentation.matches(1,"agent_scan")&&HistoryPresentation.matches(1,"scan"));
        check(HistoryPresentation.matches(2,"cleanup")&&HistoryPresentation.matches(2,"document_cleanup")&&HistoryPresentation.matches(2,"app_manager"));
        check(HistoryPresentation.matches(3,"compression")&&HistoryPresentation.matches(3,"protection")&&!HistoryPresentation.matches(3,"scan"));
        check(HistoryPresentation.cleanupShare(0,0)==0&&HistoryPresentation.cleanupShare(1,4)==.25f&&HistoryPresentation.cleanupShare(6,2)==1);
        check(HistoryPresentation.metric("autopilot","Autopilot check",4).equals("Media items examined"));
        check(HistoryPresentation.metric("cleanup","Document removal reported",5).equals("Provider-reported removals"));
        check(HistoryPresentation.metric("photo_compression","Photos compressed",3).equals("Compressed copies saved"));
        check(HistoryPresentation.summary("scan","Media scan finished","Partial coverage · checked",4).contains("Partial coverage"));
        System.out.println("Activity history presentation policy passed");
    }
}
