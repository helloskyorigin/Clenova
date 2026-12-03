package com.clenova.app;
import java.util.Arrays;
public final class AgentPersonalizationPolicyTest {
    static void same(int[] a,int... b){if(!Arrays.equals(a,b))throw new AssertionError(Arrays.toString(a));}
    public static void main(String[] args){
        long start=1000,now=start+100;
        int[] zero=AgentPersonalizationPolicy.decode(null,start,now);
        same(zero,0,0,0,0,0,0);
        int[] c=AgentPersonalizationPolicy.record(zero,5);
        c=AgentPersonalizationPolicy.record(c,6);c=AgentPersonalizationPolicy.record(c,5);
        same(AgentPersonalizationPolicy.suggestions(true,c),5,6,0);
        same(AgentPersonalizationPolicy.suggestions(false,c),0,7,2);
        same(AgentPersonalizationPolicy.decode(AgentPersonalizationPolicy.encode(c),start,now),0,0,0,0,2,1);
        same(AgentPersonalizationPolicy.decode("0,0,0,0,2,1",start,start+AgentPersonalizationPolicy.WINDOW),0,0,0,0,0,0);
        same(AgentPersonalizationPolicy.decode("0,0,0,0,2,1",start,start-1),0,0,0,0,0,0);
        same(AgentPersonalizationPolicy.decode("1,0,0,0,999,1",start,now),0,0,0,0,0,0);
        same(AgentPersonalizationPolicy.record(c,10),0,0,0,0,2,1);
        for(int i=0;i<100;i++)c=AgentPersonalizationPolicy.record(c,5);
        same(c,0,0,0,0,32,1);
        System.out.println("Opt-in personalization ranking, bounds and expiry passed");
    }
}
