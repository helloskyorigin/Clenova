package com.clenova.app;
public final class AgentOrbStateTest {
    public static void main(String[] args){
        for(int i=0;i<6;i++)if(!AgentOrbState.valid(i)||AgentOrbState.SPEED[i]<=0)throw new AssertionError("state "+i);
        if(AgentOrbState.valid(-1)||AgentOrbState.valid(6))throw new AssertionError("invalid state");
        if(AgentOrbState.scanStage(2)!=AgentOrbState.PLANNING||AgentOrbState.scanStage(0)!=AgentOrbState.SCANNING||AgentOrbState.scanStage(1)!=AgentOrbState.SCANNING||AgentOrbState.scanStage(3)!=AgentOrbState.SCANNING)throw new AssertionError("real scan stages");
        if(AgentOrbState.SPEED[AgentOrbState.SCANNING]<=AgentOrbState.SPEED[AgentOrbState.IDLE])throw new AssertionError("scan energy");
        System.out.println("Agent Orb states passed");
    }
}
