package com.clenova.app;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Bound pending preview work and cache usage; never execute bitmap decoding on the UI thread. */
final class PreviewWork {
    static final int MAX_PENDING=256;
    static ThreadPoolExecutor pool(int workers){
        ThreadPoolExecutor pool=new ThreadPoolExecutor(workers,workers,15,TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(MAX_PENDING),(task,executor)->{
                if(executor.isShutdown()){cancel(task);return;}
                Runnable oldest=executor.getQueue().poll();cancel(oldest);
                // The worker may have drained the queue since rejection. Try the newest task
                // even when there is no longer an oldest queued task to evict.
                if(executor.isShutdown()||!executor.getQueue().offer(task)){cancel(task);return;}
                // Recheck after insertion, just as ThreadPoolExecutor.execute does.
                if(executor.isShutdown()&&executor.remove(task)){cancel(task);return;}
                if(executor.getPoolSize()==0&&!executor.isShutdown())executor.prestartCoreThread();
            }){
                @Override public java.util.List<Runnable> shutdownNow(){
                    java.util.List<Runnable> dropped=super.shutdownNow();
                    for(Runnable pending:dropped)cancel(pending);
                    return dropped;
                }
            };
        pool.allowCoreThreadTimeOut(true);
        return pool;
    }
    static void clear(ThreadPoolExecutor executor){Runnable pending;while((pending=executor.getQueue().poll())!=null)cancel(pending);}
    static boolean bitmapBudget(int width,int height,int edge,long available){
        if(width<=0||height<=0||edge<=0||available<4L*1024*1024)return false;
        double ratio=Math.min(1d,edge/(double)Math.max(width,height));long pixels=Math.max(1,Math.round(width*ratio))*Math.max(1,Math.round(height*ratio));return pixels<=(available-4L*1024*1024)/8;
    }
    static int adaptiveEdge(int requested,long maxHeap,long available){int limit=previewEdge(requested,maxHeap);if(available<8L*1024*1024)return Math.min(limit,256);if(available<24L*1024*1024)return Math.min(limit,512);return limit;}
    private static void cancel(Runnable task){if(task instanceof java.util.concurrent.Future<?>)((java.util.concurrent.Future<?>)task).cancel(false);}
    static int cacheBytes(long heapBytes){
        return (int)Math.max(1024*1024,Math.min(12L*1024*1024,heapBytes/16));
    }
    static int previewEdge(int requested,long heapBytes){
        return Math.max(1,Math.min(requested,heapBytes<=96L*1024*1024?768:heapBytes<=160L*1024*1024?1024:1800));
    }
    static int sampleSize(int width,int height,int edge){
        if(width<=0||height<=0||edge<=0)throw new IllegalArgumentException("Invalid image bounds");
        long largest=Math.max(width,height);int sample=1;
        while((largest+sample-1)/sample>edge&&sample<(1<<30))sample*=2;
        return sample;
    }
    static boolean photoBudget(int width,int height,int edge,long availableHeap,boolean legacy){
        if(width<=0||height<=0||edge<=0||availableHeap<=0)return false;
        double ratio=Math.min(1d,edge/(double)Math.max(width,height));
        long pixels=Math.max(1,Math.round(width*ratio))*Math.max(1,Math.round(height*ratio));
        // Bounded decoder, optional rotation/alpha flattening and encoder overhead.
        return pixels<=(availableHeap-8L*1024*1024)/(legacy?32L:12L)&&availableHeap>=8L*1024*1024;
    }
    static long remainingHeap(long max,long total,long free){return Math.max(0,max-Math.max(0,total-free));}
    static boolean storageBudget(long available,long estimated,long reserve){
        return available>=0&&estimated>=0&&reserve>=0&&available>=reserve&&estimated<=available-reserve;
    }
    static final long MIB=1024L*1024;
    /** Bounds background discovery; foreground and approval verification keep their existing limits. */
    static long backgroundHashBudget(long heapBytes,boolean lowRam){
        return lowRam||heapBytes<=96*MIB?128*MIB:heapBytes<=160*MIB?256*MIB:512*MIB;
    }
    static int backgroundRows(long heapBytes,boolean lowRam){
        return lowRam||heapBytes<=96*MIB?4000:heapBytes<=160*MIB?7000:10000;
    }
    static boolean progressDue(int stage,int previousStage,int done,int total,long now,long previous){
        return stage!=previousStage||done==total||now<previous||now-previous>=100;
    }
    static boolean canDecode(long available){return available>=8*MIB;}
    private PreviewWork(){}
}
