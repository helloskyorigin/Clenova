package com.clenova.app;
public final class AgentOrbStateTest {
    public static void main(String[] args){
        for(int i=0;i<8;i++)if(!AgentOrbState.valid(i)||AgentOrbState.SPEED[i]<=0)throw new AssertionError("state "+i);
        if(AgentOrbState.valid(-1)||AgentOrbState.valid(8))throw new AssertionError("invalid state");
        if(AgentOrbState.scanStage(2)!=AgentOrbState.PLANNING||AgentOrbState.scanStage(0)!=AgentOrbState.SCANNING||AgentOrbState.scanStage(1)!=AgentOrbState.SCANNING||AgentOrbState.scanStage(3)!=AgentOrbState.SCANNING)throw new AssertionError("real scan stages");
        if(AgentOrbState.SPEED[AgentOrbState.SCANNING]<=AgentOrbState.SPEED[AgentOrbState.IDLE])throw new AssertionError("scan energy");
        if(AgentOrbState.result(false,0)!=AgentOrbState.UNAVAILABLE||AgentOrbState.result(true,0)!=AgentOrbState.IDLE||AgentOrbState.result(true,2)!=AgentOrbState.APPROVAL)throw new AssertionError("honest result states");
        if(AgentOrbState.work(true,false,false,false,0)!=AgentOrbState.ACCESS||AgentOrbState.work(false,true,false,false,0)!=AgentOrbState.SCANNING||AgentOrbState.work(false,false,true,false,3)!=AgentOrbState.PLANNING||AgentOrbState.work(false,false,false,true,0)!=AgentOrbState.THINKING||AgentOrbState.work(false,false,false,false,0)!=AgentOrbState.IDLE)throw new AssertionError("observed work states");
        if(AgentOrbState.warmColor(0)!=0xffff486b||AgentOrbState.coolColor(0)!=0xff246bff)throw new AssertionError("signature palette");
        for(int i=0;i<8;i++)if((AgentOrbState.warmColor(i)>>>24)!=255||(AgentOrbState.coolColor(i)>>>24)!=255||AgentOrbState.warmColor(i)==AgentOrbState.coolColor(i))throw new AssertionError("state glow "+i);
        if(AgentOrbState.warmColor(-1)!=AgentOrbState.warmColor(0)||AgentOrbState.coolColor(99)!=AgentOrbState.coolColor(0))throw new AssertionError("invalid glow state");
        if(AgentOrbState.frameInterval(true,false)<AgentOrbState.frameInterval(false,false)||AgentOrbState.frameInterval(false,true)<30||AgentOrbState.frameInterval(false,false)<16)throw new AssertionError("frame budget");
        System.out.println("Agent Orb states, glow palette and frame budget passed");
    }
}
