package com.clenova.app;

/** Presentation only. A state cannot authorize work or claim a cleanup result. */
final class AgentOrbState {
    static final int IDLE=0, THINKING=1, SCANNING=2, PLANNING=3, APPROVAL=4, COMPLETE=5, ACCESS=6, UNAVAILABLE=7;
    static final float[] SPEED={.35f,1.2f,1.9f,.85f,.2f,.65f,.25f,.18f};
    static int scanStage(int stage){return stage==2?PLANNING:SCANNING;}
    static boolean valid(int state){return state>=IDLE&&state<=UNAVAILABLE;}
    static int result(boolean covered,int candidates){return !covered?UNAVAILABLE:candidates>0?APPROVAL:IDLE;}
    static int work(boolean access,boolean device,boolean scan,boolean cloud,int stage){if(access)return ACCESS;if(device)return SCANNING;if(scan)return valid(stage)?stage:SCANNING;return cloud?THINKING:IDLE;}
    // Glow is a visual identity, not a permission or completion indicator.
    private static final int[] WARM={0xffff486b,0xffff587f,0xfffd446d,0xffff5074,0xffffaa65,0xff58d8ab,0xffffb26a,0xff8394ae};
    private static final int[] COOL={0xff246bff,0xff6475ff,0xff1db9ff,0xff315cff,0xff7964ee,0xff219baf,0xff7d92de,0xff677a99};
    static int warmColor(int state){return WARM[valid(state)?state:IDLE];}
    static int coolColor(int state){return COOL[valid(state)?state:IDLE];}
    static long frameInterval(boolean low,boolean idle){return low||idle?33L:16L;}
    private AgentOrbState(){}
}
