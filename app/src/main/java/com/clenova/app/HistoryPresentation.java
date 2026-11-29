package com.clenova.app;

/** No preview, candidate, saved-copy or provider-reported count is a verified Trash count. */
final class HistoryPresentation {
    static boolean verifiedTrash(String category,String title,int count){
        return count>0&&"cleanup".equals(category)&&title.endsWith(" moved to Trash");
    }
    static boolean matches(int filter,String category){
        boolean agent="scan".equals(category)||"agent_scan".equals(category)||"autopilot".equals(category);
        boolean cleaning="cleanup".equals(category)||"document_cleanup".equals(category)||"app_manager".equals(category);
        return filter==0||(filter==1&&agent)||(filter==2&&cleaning)||(filter==3&&!agent&&!cleaning);
    }
    static float cleanupShare(long verifiedEvents,long events){return events<=0?0f:Math.min(1f,Math.max(0f,verifiedEvents/(float)events));}
    static String metric(String category,String title,int count){
        if(verifiedTrash(category,title,count))return "Items confirmed in Android Trash";
        if("document_cleanup".equals(category)||("cleanup".equals(category)&&"Document removal reported".equals(title)))return "Provider-reported removals";
        if("scan".equals(category)||"agent_scan".equals(category)||"autopilot".equals(category))return "Media items examined";
        if("photo_compression".equals(category)||"compression".equals(category))return "Compressed copies saved";
        if("app_manager".equals(category))return "Confirmed uninstalls";
        return count>0?"Recorded items":"";
    }
    static String summary(String category,String title,String detail,int count){
        if(verifiedTrash(category,title,count))return count+" items confirmed in Trash";
        if("document_cleanup".equals(category)||("cleanup".equals(category)&&"Document removal reported".equals(title)))return count+" provider-reported removals";
        if("photo_compression".equals(category)||"compression".equals(category))return count+" compressed copies saved";
        if("scan".equals(category)||"agent_scan".equals(category))return count+" media items examined"+(detail.startsWith("Partial")?" · Partial coverage":"");
        return detail;
    }
    static String note(String category,String title,int count){
        if(verifiedTrash(category,title,count))return "Confirmed in Android Trash. Storage recovery is not measured.";
        if("document_cleanup".equals(category)||"cleanup".equals(category))return "Recorded removal outcome, not independently measured storage recovery.";
        if("photo_compression".equals(category)||"compression".equals(category))return "Saved copies only. Original deletion and storage recovery are not claimed.";
        if("scan".equals(category)||"agent_scan".equals(category)||"autopilot".equals(category))return "Read-only discovery. No files were removed.";
        if("app_manager".equals(category))return "Android confirmed uninstall and the app is no longer visible. Storage recovery is not measured.";
        if("protection".equals(category))return "Recorded protection change, not a file deletion.";
        return "Local activity record. No storage recovery is assumed.";
    }
    private HistoryPresentation(){}
}
