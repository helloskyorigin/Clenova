package com.clenova.app;
public final class HomePlanPolicyTest {
    private static void check(boolean value){if(!value)throw new AssertionError();}
    public static void main(String[] args){
        check(HomePlanPolicy.sameAccess(1,3,1));check(HomePlanPolicy.sameAccess(2,3,2));
        check(HomePlanPolicy.sameAccess(5,7,1));check(!HomePlanPolicy.sameAccess(3,2,1));
        check(!HomePlanPolicy.sameAccess(4,0,1));check(!HomePlanPolicy.sameAccess(4,5,1));
        check(HomePlanPolicy.sameAccess(4,6,1));check(!HomePlanPolicy.sameAccess(0,0,1));
        check(HomePlanPolicy.restoredCategory(1)==1);check(HomePlanPolicy.restoredCategory(3)==3);check(HomePlanPolicy.restoredCategory(HomePlanPolicy.QUICK_SCAN)==4);check(HomePlanPolicy.restoredCategory(-1)==0);check(HomePlanPolicy.restoredCategory(5)==0);
        check(HomePlanPolicy.measuredCategory(0,true,false,false));check(!HomePlanPolicy.measuredCategory(1,true,false,false));check(HomePlanPolicy.measuredCategory(1,true,true,false));check(HomePlanPolicy.measuredCategory(2,false,false,true));check(!HomePlanPolicy.measuredCategory(2,true,true,false));
        check(!HomePlanPolicy.validCount(0));check(HomePlanPolicy.validCount(100));check(!HomePlanPolicy.validCount(101));
        check(HomePlanPolicy.completeBatch(3,3,3));check(!HomePlanPolicy.completeBatch(3,2,2));check(!HomePlanPolicy.completeBatch(3,3,2));check(!HomePlanPolicy.completeBatch(101,101,101));
        System.out.println("Home plan access and combined approval constraints passed");
    }
}
