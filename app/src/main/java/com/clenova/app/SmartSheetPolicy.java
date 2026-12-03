package com.clenova.app;

/** Shared sheet detents and bounded motion; independent of Android for regression tests. */
final class SmartSheetPolicy {
    static boolean tall(int kind){return kind==2||kind==3;}
    static int initial(int kind,int available){return Math.round(Math.max(0,available)*(tall(kind)?.75f:.50f));}
    static int full(int available){return Math.round(Math.max(0,available)*.96f);}
    static int initial(int kind,int available,int minimum){
        return Math.min(full(available),Math.max(initial(kind,available),Math.max(0,minimum)));
    }
    /** Give tool lists room for a first result plus the action footer, without starting full. */
    static int manualToolPeek(int available,int readableMinimum,boolean largeText){
        int height=Math.max(0,available);
        int defaultHeight=initial(7,height), upper=Math.round(height*(largeText?.76f:.72f));
        return Math.min(full(height),Math.min(upper,Math.max(defaultHeight,Math.max(0,readableMinimum))));
    }
    static int dragHeight(int start,float delta,int minimum,int maximum){
        int max=Math.max(0,maximum),min=Math.min(max,Math.max(0,minimum));
        if(!Float.isFinite(delta))return Math.max(min,Math.min(max,start));
        return (int)Math.max(min,Math.min(max,Math.round((double)start-delta)));
    }
    static int duration(int distance,int travel){
        if(distance<=0||travel<=0)return 0;
        return Math.max(110,Math.min(260,Math.round(260f*Math.min(1f,distance/(float)travel))));
    }
    /** Distinguish vertical drag from horizontal/diagonal movement before claiming a gesture. */
    static int gesture(float dx,float dy,float slop){
        if(!Float.isFinite(dx)||!Float.isFinite(dy))return -1;
        float x=Math.abs(dx),y=Math.abs(dy),s=Math.max(1f,slop);
        if(x<=s&&y<=s)return 0;
        if(x>y)return -1;
        return y>s?1:0;
    }
    static int target(boolean expanded,float delta,float threshold){
        if(!Float.isFinite(delta)||Math.abs(delta)<Math.max(1f,threshold))return expanded?2:1;
        return delta<0?2:expanded?1:0;
    }
    static boolean workspaceExpanded(boolean current,boolean detail,boolean changed,Boolean remembered){
        if(!changed)return current;
        return remembered!=null?remembered:detail;
    }
    private SmartSheetPolicy(){}
}
