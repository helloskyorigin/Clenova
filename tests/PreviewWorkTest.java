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
        check(PreviewWork.adaptiveEdge(1800,256*mb,7*mb)==256);
        check(PreviewWork.adaptiveEdge(1800,256*mb,16*mb)==512);
        check(PreviewWork.adaptiveEdge(1800,256*mb,64*mb)==1800);
        check(PreviewWork.adaptiveEdge(128,64*mb,7*mb)==128);
        check(!PreviewWork.bitmapBudget(8000,6000,1024,4*mb));
        check(PreviewWork.bitmapBudget(8000,6000,512,12*mb));
        check(!PreviewWork.bitmapBudget(0,6000,512,12*mb));
        ThreadPoolExecutor cleared=PreviewWork.pool(1);
        CountDownLatch hold=new CountDownLatch(1),active=new CountDownLatch(1);
        try{
            cleared.execute(()->{active.countDown();try{hold.await();}catch(InterruptedException e){Thread.currentThread().interrupt();}});
            check(active.await(2,TimeUnit.SECONDS));
            Future<?> pending=cleared.submit(()->{throw new AssertionError("cancelled task ran");});
            PreviewWork.clear(cleared);check(pending.isCancelled());check(cleared.getQueue().isEmpty());
            Future<?> next=cleared.submit(()->{});hold.countDown();next.get(2,TimeUnit.SECONDS);
        }finally{hold.countDown();cleared.shutdownNow();}
        ThreadPoolExecutor stopping=PreviewWork.pool(1);
        CountDownLatch running=new CountDownLatch(1), waitForStop=new CountDownLatch(1);
        try{
            stopping.execute(()->{running.countDown();try{waitForStop.await();}catch(InterruptedException e){Thread.currentThread().interrupt();}});
            check(running.await(2,TimeUnit.SECONDS));
            Future<?> queued=stopping.submit(()->{throw new AssertionError("shutdown task ran");});
            stopping.shutdownNow();
            check(queued.isCancelled());check(stopping.getQueue().isEmpty());
            Future<?> rejected=stopping.submit(()->{throw new AssertionError("rejected task ran");});
            check(rejected.isCancelled());
            check(stopping.awaitTermination(2,TimeUnit.SECONDS));
        }finally{waitForStop.countDown();stopping.shutdownNow();}
        check(PreviewWork.backgroundHashBudget(64*mb,false)==128*mb);
        check(PreviewWork.backgroundHashBudget(256*mb,true)==128*mb);
        check(PreviewWork.backgroundHashBudget(128*mb,false)==256*mb);
        check(PreviewWork.backgroundHashBudget(256*mb,false)==512*mb);
        check(PreviewWork.backgroundRows(96*mb,false)==4000);
        check(PreviewWork.backgroundRows(128*mb,false)==7000);
        check(PreviewWork.backgroundRows(256*mb,false)==10000);
        check(PreviewWork.backgroundRows(256*mb,true)==4000);
        check(PreviewWork.progressDue(1,0,1,100,10,9));
        check(!PreviewWork.progressDue(1,1,99,100,109,10));
        check(PreviewWork.progressDue(1,1,99,100,110,10));
        check(PreviewWork.progressDue(1,1,100,100,11,10));
        check(PreviewWork.progressDue(1,1,1,100,9,10));
        // Fast scanning bursts may publish at most one nonterminal update per 100 ms.
        int published=0;long last=-100;int stage=-1;
        for(int done=0;done<=1000;done++){
            if(PreviewWork.progressDue(1,stage,done,1000,done/10,last)){
                published++;last=done/10;stage=1;
            }
        }
        check(published==2); // Initial + terminal update, even when the worker is very fast.
        check(PreviewWork.progressDue(3,1,0,1000,100,last));
        check(!PreviewWork.canDecode(8*mb-1));
        check(PreviewWork.canDecode(8*mb));
        System.out.println("Adaptive preview, queue and background workload policy passed");
    }
}
