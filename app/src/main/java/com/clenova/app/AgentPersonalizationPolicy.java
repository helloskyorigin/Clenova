package com.clenova.app;

import java.util.Arrays;

/** Opt-in ranking only. No file identifiers, prompt text, approvals or execution authority. */
final class AgentPersonalizationPolicy {
    static final long WINDOW=30L*24*60*60*1000;
    static final int CAP=32, SIZE=6;
    private static final int[] TASKS={0,7,2,1,5,6};
    static int index(int task){for(int i=0;i<SIZE;i++)if(TASKS[i]==task)return i;return -1;}
    static boolean current(long start,long now){return start>0&&now>=start&&now-start<WINDOW;}
    static int[] decode(String raw,long start,long now){
        int[] counts=new int[SIZE];
        if(!current(start,now)||raw==null||raw.length()>32)return counts;
        String[] parts=raw.split(",",-1);if(parts.length!=SIZE)return counts;
        try{for(int i=0;i<SIZE;i++){int n=Integer.parseInt(parts[i]);if(n<0||n>CAP)return new int[SIZE];counts[i]=n;}}
        catch(NumberFormatException e){return new int[SIZE];}
        return counts;
    }
    static String encode(int[] counts){
        StringBuilder out=new StringBuilder();
        for(int i=0;i<SIZE;i++){if(i>0)out.append(',');out.append(count(counts,i));}return out.toString();
    }
    private static int count(int[] counts,int i){return counts==null||counts.length!=SIZE?0:Math.max(0,Math.min(CAP,counts[i]));}
    static int[] record(int[] counts,int task){
        int[] next=new int[SIZE];for(int i=0;i<SIZE;i++)next[i]=count(counts,i);
        int i=index(task);if(i>=0)next[i]=Math.min(CAP,next[i]+1);return next;
    }
    static int[] suggestions(boolean enabled,int[] counts){
        Integer[] order={0,1,2,3,4,5};
        if(enabled)Arrays.sort(order,(a,b)->Integer.compare(count(counts,b),count(counts,a)));
        return new int[]{TASKS[order[0]],TASKS[order[1]],TASKS[order[2]]};
    }
    private AgentPersonalizationPolicy(){}
}
