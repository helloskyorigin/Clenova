package com.clenova.app;
public final class AgentSessionPolicyTest{
    static void expect(boolean value){if(!value)throw new AssertionError("Session expiry assertion failed");}
    public static void main(String[] args){
        Object old=new Object(), fresh=new Object();
        expect(AgentSessionPolicy.acceptsMessage(null,fresh,fresh,true));
        expect(!AgentSessionPolicy.acceptsMessage(null,fresh,fresh,false));
        expect(!AgentSessionPolicy.acceptsMessage(null,null,old,true));
        expect(!AgentSessionPolicy.acceptsMessage(null,null,old,false));
        expect(!AgentSessionPolicy.acceptsMessage(null,fresh,old,true));
        expect(AgentSessionPolicy.acceptsMessage(fresh,null,fresh,false));
        expect(!AgentSessionPolicy.acceptsMessage(fresh,null,old,false));
        expect(!AgentSessionPolicy.acceptsMessage(null,null,null,true));
        long last=1700000000000L,ttl=AgentSessionPolicy.TTL_MS;
        expect(!AgentSessionPolicy.expired(last,last));
        expect(!AgentSessionPolicy.expired(last,last+ttl-1));
        expect(AgentSessionPolicy.expired(last,last+ttl));
        expect(AgentSessionPolicy.expired(last,last+ttl+1));
        expect(AgentSessionPolicy.expired(0,last));
        expect(AgentSessionPolicy.expired(last,last-1));
        expect(AgentSessionPolicy.remaining(last,last+ttl-1)==1);
        expect(AgentSessionPolicy.remaining(last,last+ttl)==0);
        expect(AgentSessionPolicy.remaining(last,last)==ttl);
        for(int task=-1;task<=12;task++)expect(AgentSessionPolicy.recoverable(AgentSessionPolicy.RECOVERY_SCAN,task)==(task==0||task==1||task==5||task==6||task==7));
        for(int kind=-1;kind<=9;kind++)expect(AgentSessionPolicy.recoverable(AgentSessionPolicy.RECOVERY_FACT,kind)==(kind>=1&&kind<=8));
        expect(!AgentSessionPolicy.recoverable(0,0));
        expect(AgentSessionPolicy.canRetry(1,1,"a","a",last,last+AgentSessionPolicy.RECOVERY_TTL_MS));
        expect(!AgentSessionPolicy.canRetry(1,1,"a","b",last,last));
        expect(!AgentSessionPolicy.canRetry(1,1,"","",last,last));
        expect(!AgentSessionPolicy.canRetry(1,1,"a","a",last,last-1));
        expect(!AgentSessionPolicy.canRetry(1,1,"a","a",last,last+AgentSessionPolicy.RECOVERY_TTL_MS+1));
        expect(!AgentSessionPolicy.canRetry(1,10,"a","a",last,last));
        expect(AgentSessionPolicy.validCallback("a","a",true,true,false));
        expect(!AgentSessionPolicy.validCallback("a","b",true,true,false));
        expect(!AgentSessionPolicy.validCallback("a","a",false,true,false));
        expect(!AgentSessionPolicy.validCallback("a","a",true,false,false));
        expect(!AgentSessionPolicy.validCallback("a","a",true,true,true));
        expect(!AgentSessionPolicy.validCallback("","",true,true,false));
        expect(AgentSessionPolicy.freshReview(100,100,"a","a"));
        expect(AgentSessionPolicy.freshReview(100,100+AgentSessionPolicy.REVIEW_TTL_MS,"a","a"));
        expect(!AgentSessionPolicy.freshReview(100,101+AgentSessionPolicy.REVIEW_TTL_MS,"a","a"));
        expect(!AgentSessionPolicy.freshReview(100,99,"a","a"));
        expect(!AgentSessionPolicy.freshReview(100,101,"a","b"));
        expect(!AgentSessionPolicy.freshReview(0,101,"a","a"));
        expect(AgentSessionPolicy.permissionReturn(true,false,true,true));
        expect(!AgentSessionPolicy.permissionReturn(false,false,true,true));
        expect(!AgentSessionPolicy.permissionReturn(true,true,true,true));
        expect(!AgentSessionPolicy.permissionReturn(true,false,false,true));
        expect(!AgentSessionPolicy.permissionReturn(true,false,true,false));
        System.out.println("Agent session, review freshness and permission recovery assertions passed");
    }
}
