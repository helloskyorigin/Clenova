package com.clenova.app;
import java.util.concurrent.*;
public final class PreviewWorkTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        check(PreviewWork.cacheBytes(32L*1024*1024)==2*1024*1024);
        check(PreviewWork.cacheBytes(512L*1024*1024)==12*1024*1024);
        check(PreviewWork.cacheBytes(0)==1024*1024);
        ThreadPoolExecutor p=PreviewWork.pool(1);
        CountDownLatch release=new CountDownLatch(1), started=new CountDownLatch(1), newest=new CountDownLatch(1);
        try{
            p.execute(()->{started.countDown();try{release.await();}catch(InterruptedException e){Thread.currentThread().interrupt();}});
            check(started.await(2,TimeUnit.SECONDS));
            Future<?> oldest=p.submit(()->{});
            for(int i=0;i<600;i++)p.execute(()->{});
            check(oldest.isCancelled());
            p.execute(newest::countDown);
            check(p.getQueue().size()==PreviewWork.MAX_PENDING);
            check(p.allowsCoreThreadTimeOut());
            release.countDown();check(newest.await(2,TimeUnit.SECONDS));
        }finally{release.countDown();p.shutdownNow();}
        System.out.println("PreviewWork: 8 assertions passed");
        long mb=1024L*1024;
        if(PreviewWork.previewEdge(1800,64*mb)!=768||PreviewWork.previewEdge(1800,128*mb)!=1024||PreviewWork.previewEdge(256,64*mb)!=256)throw new AssertionError("preview limits");
        if(PreviewWork.sampleSize(8000,6000,1024)!=8||PreviewWork.sampleSize(512,256,1024)!=1||PreviewWork.sampleSize(Integer.MAX_VALUE,1,768)!=4194304)throw new AssertionError("bounded sample");
        if(PreviewWork.photoBudget(4000,3000,3200,32*mb,false)||!PreviewWork.photoBudget(1800,1200,1280,48*mb,false))throw new AssertionError("photo budget");
        if(PreviewWork.storageBudget(32*mb,Long.MAX_VALUE,16*mb)||!PreviewWork.storageBudget(32*mb,16*mb,16*mb)||PreviewWork.storageBudget(15*mb,0,16*mb))throw new AssertionError("storage budget");
        if(PreviewWork.remainingHeap(100,80,30)!=50)throw new AssertionError("remaining heap");
    }
}
