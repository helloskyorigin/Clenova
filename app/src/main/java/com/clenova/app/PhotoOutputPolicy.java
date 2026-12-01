package com.clenova.app;

/** Bounds decoded pixels and output allocation; never upscales the original. */
final class PhotoOutputPolicy {
    static final long RESERVE=16L*1024*1024;
    private PhotoOutputPolicy(){}
    static int[] target(int w,int h,int edge){
        if(w<=0||h<=0||edge<=0)throw new IllegalArgumentException("Invalid photo dimensions");
        double scale=Math.min(1d,edge/(double)Math.max(w,h));
        return new int[]{Math.max(1,(int)Math.round(w*scale)),Math.max(1,(int)Math.round(h*scale))};
    }
    static int legacySample(int w,int h,int edge){
        if(w<=0||h<=0||edge<=0)throw new IllegalArgumentException("Invalid photo dimensions");
        long largest=Math.max(w,h);int sample=1;
        while((largest+sample-1)/sample>2L*edge&&sample<(1<<30))sample*=2;
        return sample;
    }
    static boolean validDimensions(int sw,int sh,int w,int h,int edge){
        if(sw<=0||sh<=0||w<=0||h<=0||edge<=0||Math.max(w,h)>edge)return false;
        // Orientation can swap axes. Accept bounded decoder rounding, never enlargement.
        int srcLong=Math.max(sw,sh),srcShort=Math.min(sw,sh),outLong=Math.max(w,h),outShort=Math.min(w,h);
        return outLong<=srcLong&&outShort<=srcShort&&Math.abs(outShort-srcShort*(double)outLong/srcLong)<=Math.max(2d,0.02d*outShort);
    }
    static boolean memoryBudget(int w,int h,int edge,long available,boolean legacy){
        if(w<=0||h<=0||edge<=0||available<8L*1024*1024)return false;
        int[] target=target(w,h,edge);long pixels=(long)target[0]*target[1];
        if(legacy){int sample=legacySample(w,h,edge);long dw=((long)w+sample-1)/sample,dh=((long)h+sample-1)/sample;long budget=(available-8L*1024*1024);return dw*dh<=budget/8&&pixels<=(budget-8L*dw*dh)/12;}
        return pixels<=(available-8L*1024*1024)/12;
    }
    static long outputBudget(long available,int w,int h,int edge){
        if(available<=RESERVE||w<=0||h<=0||edge<=0)return 0;
        int[] target=target(w,h,edge);long pixels=(long)target[0]*target[1];
        // Allow lossless PNG overhead and metadata without consuming the disk reserve.
        long cap=pixels>(Long.MAX_VALUE-1024*1024)/8?Long.MAX_VALUE:pixels*8+1024*1024;
        return Math.min(available-RESERVE,cap);
    }
}
