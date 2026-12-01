package com.clenova.app;
public final class AgentControlPolicyTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        check(AgentControlPolicy.task(false,false,0,false,false,false)==0);
        check(AgentControlPolicy.task(true,true,4,true,true,true)==2);
        check(AgentControlPolicy.task(false,true,4,true,true,true)==1);
        check(AgentControlPolicy.task(false,false,4,true,true,true)==3);
        check(AgentControlPolicy.task(false,false,0,true,true,true)==4);
        check(AgentControlPolicy.task(false,false,0,false,true,true)==5);
        check(AgentControlPolicy.task(false,false,0,false,false,true)==6);
        check(AgentControlPolicy.schedule(false,true,7,7)==0);
        check(AgentControlPolicy.schedule(true,true,0,0)==4);
        check(AgentControlPolicy.schedule(true,true,7,0)==2);
        check(AgentControlPolicy.schedule(true,false,7,7)==3);
        check(AgentControlPolicy.schedule(true,true,7,1)==1);
        System.out.println("Agent control states passed");
    }
}
