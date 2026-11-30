package com.clenova.app;
/** Pure constraints for a foreground, user-approved media plan. */
final class HomePlanPolicy {
    static final int MAX_BATCH=100,QUICK_SCAN=4;
    static int restoredCategory(int category){return category>=1&&category<=QUICK_SCAN?category:0;}
    static boolean measuredCategory(int index,boolean photos,boolean similar,boolean videos){return index==0?photos:index==1?photos&&similar:index==2&&videos;}
    static boolean sameAccess(int previous,int current,int category){
        if(category!=1&&category!=2)return false;
        // A full grant makes the selected-media bit irrelevant for that category.
        if((previous&category)!=0&&(current&category)!=0)return true;
        if((previous&category)!=(current&category))return false;
        return (previous&4)!=0&&(current&4)!=0;
    }
    static boolean validCount(int count){return count>0&&count<=MAX_BATCH;}
    static boolean completeBatch(int requested,int verified,int unique){return validCount(requested)&&requested==verified&&verified==unique;}
    private HomePlanPolicy(){}
}
