package com.clenova.app;

/** Conservative policy: unknown usage is not evidence of inactivity. */
final class UnusedAppPolicy {
    static final long DAY=86400000L;
    static final int MAX_BATCH=20;
    private UnusedAppPolicy(){}
    static boolean validHistory(long now,long installed,long updated,long last){
        return now>0&&installed>0&&updated>=installed&&updated<=now&&last>=installed&&last>0&&last<=now&&now-last<=180*DAY;
    }
    static long inactiveDays(long now,long installed,long updated,long last){
        return validHistory(now,installed,updated,last)?(now-Math.max(last,updated))/DAY:-1;
    }
    static boolean eligible(long now,long installed,long updated,long last,int days){
        return (days==30||days==60||days==90)&&inactiveDays(now,installed,updated,last)>=days;
    }
    static long totalBytes(long app,long data){
        return app<0||data<0||app>Long.MAX_VALUE-data?-1:app+data;
    }
    static boolean validBatch(int count){return count>0&&count<=MAX_BATCH;}
}
