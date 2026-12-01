package com.clenova.app;

/** Presentation only. A state cannot authorize work or claim a cleanup result. */
final class AgentOrbState {
    static final int IDLE=0, THINKING=1, SCANNING=2, PLANNING=3, APPROVAL=4, COMPLETE=5, ACCESS=6, UNAVAILABLE=7;
    static final float[] SPEED={.35f,1.2f,1.9f,.85f,.2f,.65f,.25f,.18f};
    static int scanStage(int stage){return stage==2?PLANNING:SCANNING;}
    static boolean valid(int state){return state>=IDLE&&state<=UNAVAILABLE;}
    static int result(boolean covered,int candidates){return !covered?UNAVAILABLE:candidates>0?APPROVAL:IDLE;}
    static int work(boolean access,boolean device,boolean scan,boolean cloud,int stage){if(access)return ACCESS;if(device)return SCANNING;if(scan)return valid(stage)?stage:SCANNING;return cloud?THINKING:IDLE;}
    private AgentOrbState(){}
}
