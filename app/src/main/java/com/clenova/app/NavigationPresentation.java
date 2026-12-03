package com.clenova.app;

/** Dashboard geometry and selected state; never owns a feature or permission route. */
final class NavigationPresentation {
    static final int HOME=0,CLEAN=1,AGENT=2,TOOLS=3;
    static final int TOUCH_TARGET=48;
    static int selected(boolean tools,boolean agent,boolean clean){return tools?TOOLS:agent?AGENT:clean?TOOLS:HOME;}
    static int height(float fontScale){return fontScale>1.6f?92:fontScale>1.15f?76:64;}
    static boolean isTab(int target){return target==AGENT||target==TOOLS;}
    static int capsuleWidth(int widthDp,float fontScale){
        int preferred=fontScale>1.6f?248:fontScale>1.15f?224:208;
        return Math.max(112,Math.min(preferred,widthDp-48));
    }
    static int agentWidth(int widthDp,float fontScale){return fontScale>1.6f?(widthDp<360?88:100):widthDp<360?64:72;}
    static boolean motion(boolean animations,boolean touchExploration){return animations&&!touchExploration;}
    static int scroll(int value){return Math.max(0,value);}
    private NavigationPresentation(){}
}
