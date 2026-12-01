package com.clenova.app;

/** Conservative perceptual comparison. A small hash alone is not enough to
 * distinguish photographs with similar color and composition. */
final class VisualSimilarityPolicy {
    private VisualSimilarityPolicy(){}
    static final int GRID=8, CELLS=GRID*GRID;
    static int[] spatial(int[] pixels){
        if(pixels==null||pixels.length!=1024)throw new IllegalArgumentException("32x32 sample required");
        int[] out=new int[CELLS*3];
        for(int y=0;y<32;y++)for(int x=0;x<32;x++){
            int c=pixels[y*32+x],i=((y/4)*GRID+x/4)*3;
            out[i]+=(c>>>16)&255;out[i+1]+=(c>>>8)&255;out[i+2]+=c&255;
        }
        for(int i=0;i<out.length;i++)out[i]=(out[i]+8)/16;
        return out;
    }
    static boolean close(long a,long b,int ar,int ag,int ab,int br,int bg,int bb,int aw,int ah,int bw,int bh,int[] left,int[] right){
        if(aw<=0||ah<=0||bw<=0||bh<=0||left==null||right==null||left.length!=CELLS*3||right.length!=CELLS*3)return false;
        if(Long.bitCount(a^b)>5||Math.abs(ar-br)+Math.abs(ag-bg)+Math.abs(ab-bb)>36
            ||Math.abs(Math.log((aw/(double)ah)/(bw/(double)bh)))>.10)return false;
        int total=0,bad=0;
        for(int i=0;i<left.length;i+=3){
            int distance=Math.abs(left[i]-right[i])+Math.abs(left[i+1]-right[i+1])+Math.abs(left[i+2]-right[i+2]);
            total+=distance;if(distance>96)bad++;
        }
        return total<=CELLS*36&&bad<=6;
    }
}
