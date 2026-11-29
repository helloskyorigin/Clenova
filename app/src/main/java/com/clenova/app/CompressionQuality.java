package com.clenova.app;
/** Codec-independent constraints. Estimates are never treated as actual output sizes. */
final class CompressionQuality {
    private CompressionQuality(){}
    static boolean photoDimensions(int w,int h,int max){return w>0&&h>0&&max>0&&Math.max(w,h)<=max;}
    static int targetHeight(int w,int h,int cap){
        if(w<2||h<2||cap<2)throw new IllegalArgumentException("Invalid dimensions");
        // Bound both dimensions; 16:9 landscape remains up to 1920x1080 at High.
        double scale=Math.min(1d,Math.min(cap/(double)h,(cap*16d/9)/w));
        return Math.max(2,((int)Math.floor(h*scale))/2*2);
    }
    static boolean videoDimensions(int sw,int sh,int w,int h,int cap){
        if(sw<2||sh<2||w<2||h<2||cap<2||h>cap+2||w>sw+2||h>sh+2)return false;
        double expected=sw*(double)h/sh;
        return Math.abs(w-expected)<=Math.max(4,expected*.035);
    }
    static boolean durationMatches(long original,long result){
        if(original<=0||result<=0)return false;
        long tolerance=Math.min(3000,Math.max(150,original/100));
        tolerance=Math.min(tolerance,Math.max(1,original/5));
        return Math.abs(original-result)<=tolerance;
    }
    static long estimateBytes(int bitrate,boolean audio,long duration){
        return Math.max(1,Math.round((bitrate+(audio?128000d:0))*duration/8000d*1.03));
    }
}
