package com.clenova.app;

public final class UnusedAppPolicyTest {
    private static void check(boolean v,String message){if(!v)throw new AssertionError(message);}
    public static void main(String[] args){
        long day=UnusedAppPolicy.DAY,now=200*day,installed=now-150*day;
        check(UnusedAppPolicy.eligible(now,installed,installed,now-30*day,30),"exact 30-day threshold");
        check(!UnusedAppPolicy.eligible(now,installed,installed,now-30*day+1,30),"just below threshold");
        check(!UnusedAppPolicy.eligible(now,installed,now-day,now-90*day,30),"recent update protected");
        check(UnusedAppPolicy.eligible(now,installed,now-90*day,now-120*day,90),"update and activity boundary");
        check(!UnusedAppPolicy.eligible(now,installed,installed,now-59*day,60),"60-day filter");
        check(!UnusedAppPolicy.eligible(now,installed,installed,0,30),"unknown usage excluded");
        check(!UnusedAppPolicy.eligible(now,installed,installed,now+1,30),"future usage excluded");
        check(!UnusedAppPolicy.eligible(now,installed,installed,installed-1,30),"pre-install history excluded");
        check(!UnusedAppPolicy.eligible(now,installed,now+1,now-90*day,30),"future update excluded");
        check(!UnusedAppPolicy.eligible(now,installed,installed-1,now-90*day,30),"invalid update excluded");
        check(!UnusedAppPolicy.eligible(now,day,day,now-181*day,90),"outside observed window excluded");
        check(!UnusedAppPolicy.eligible(now,installed,installed,now-90*day,0),"unsupported filter excluded");
        check(UnusedAppPolicy.totalBytes(100,250)==350,"app and data include cache once");
        check(UnusedAppPolicy.totalBytes(-1,250)==-1,"unknown size not zero");
        check(UnusedAppPolicy.totalBytes(Long.MAX_VALUE,1)==-1,"overflow rejected");
        check(!UnusedAppPolicy.validBatch(0)&&UnusedAppPolicy.validBatch(20)&&!UnusedAppPolicy.validBatch(21),"bounded batch");
        System.out.println("Unused app policy passed");
    }
}
