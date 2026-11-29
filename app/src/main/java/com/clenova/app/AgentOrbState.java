package com.clenova.app;

/** Presentation only. A state cannot authorize work or claim a cleanup result. */
final class AgentOrbState {
    static final int IDLE=0, THINKING=1, SCANNING=2, PLANNING=3, APPROVAL=4, COMPLETE=5;
    static final float[] SPEED={.35f,1.2f,1.9f,.85f,.2f,.65f};
    static int scanStage(int stage){return stage==2?PLANNING:SCANNING;}
    static boolean valid(int state){return state>=IDLE&&state<=COMPLETE;}
    private AgentOrbState(){}
}
