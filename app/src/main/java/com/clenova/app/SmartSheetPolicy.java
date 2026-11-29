package com.clenova.app;

/** Shared sheet detents. Pure policy for gesture tests. */
final class SmartSheetPolicy {
    static boolean tall(int kind){return kind==2||kind==3;}
    static int initial(int kind,int available){return Math.round(available*(tall(kind)?.75f:.50f));}
    static int full(int available){return Math.round(available*.96f);}
    // A short drag snaps back; a deliberate downward drag collapses or dismisses.
    static int target(boolean expanded,float delta,float threshold){
        if(Math.abs(delta)<threshold)return expanded?2:1;
        return delta<0?2:expanded?1:0;
    }
    private SmartSheetPolicy(){}
}
