package com.clenova.app;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.os.Build;
import java.io.IOException;
import java.security.MessageDigest;
import android.os.CancellationSignal;
import android.os.OperationCanceledException;
import java.io.InputStream;
import java.util.*;

/** Conservative local visual similarity heuristic, not a semantic AI model. */
final class SimilarPhotoScan {
    static final int LIMIT=600, MAX_GROUP=6;
    static final long WINDOW=120000L;
    static final class Signature {
        final long hash;final int red,green,blue,width,height;final double quality;final int[] spatial;final byte[] pixelDigest;
        Signature(long h,int r,int g,int b,int w,int he,double q,int[] cells,byte[] digest){hash=h;red=r;green=g;blue=b;width=w;height=he;quality=q;spatial=cells;pixelDigest=digest;}
    }
    static final class Group {
        final List<SmartMediaScan.Item> items=new ArrayList<>();
        final Map<String,Signature> signatures=new HashMap<>();
        SmartMediaScan.Item best;
    }
    static final class Match {
        final SmartMediaScan.Item item;final Signature signature;
        Match(SmartMediaScan.Item i,Signature s){item=i;signature=s;}
    }
    static boolean close(Signature a,Signature b){
        return a!=null&&b!=null&&VisualSimilarityPolicy.close(a.hash,b.hash,a.red,a.green,a.blue,b.red,b.green,b.blue,a.width,a.height,b.width,b.height,a.spatial,b.spatial);
    }
    static Signature signature(ContentResolver resolver,SmartMediaScan.Item item,CancellationSignal signal)throws Exception{
        signal.throwIfCanceled();
        // Animated images and unknown formats are not reliable still-photo comparisons.
        String mime=item.mime==null?"":item.mime.toLowerCase(Locale.ROOT);
        if(mime.equals("image/gif")||mime.equals("image/svg+xml"))return null;
        int width,height;Bitmap image;
        if(Build.VERSION.SDK_INT>=28){
            final int[] dimensions={0,0};final boolean[] animated={false};
            image=ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver,item.uri),(decoder,info,source)->{
                signal.throwIfCanceled();widthForInfo(info,dimensions);animated[0]=info.isAnimated();
                int w=dimensions[0],h=dimensions[1];float scale=Math.min(1f,256f/Math.max(1,Math.max(w,h)));
                decoder.setTargetSize(Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)));
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            });
            width=dimensions[0];height=dimensions[1];
            if(animated[0]){if(image!=null)image.recycle();return null;}
        }else{
            BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
            try(InputStream in=resolver.openInputStream(item.uri)){if(in==null)throw new IOException("Unreadable photo");BitmapFactory.decodeStream(in,null,opts);}
            width=opts.outWidth;height=opts.outHeight;if(width<=0||height<=0)throw new IOException("Invalid photo dimensions");
            int factor=1;while(Math.max(width,height)/factor>256&&factor<1<<24)factor*=2;
            opts.inSampleSize=factor;opts.inJustDecodeBounds=false;opts.inPreferredConfig=Bitmap.Config.ARGB_8888;
            try(InputStream in=resolver.openInputStream(item.uri)){if(in==null)throw new IOException("Unreadable photo");image=BitmapFactory.decodeStream(in,null,opts);}
        }
        if(image==null)throw new IOException("Photo decode failed");
        if(width<=0||height<=0){image.recycle();throw new IOException("Invalid photo dimensions");}
        Bitmap sample=null;try{
            signal.throwIfCanceled();sample=Bitmap.createScaledBitmap(image,32,32,true);
            int[] pixels=new int[1024];sample.getPixels(pixels,0,32,0,0,32,32);
            int[] gray=new int[1024];int r=0,g=0,b=0,l=0;
            for(int i=0;i<pixels.length;i++){int c=pixels[i],rr=(c>>16)&255,gg=(c>>8)&255,bb=c&255;if((c>>>24)<250)return null;r+=rr;g+=gg;b+=bb;gray[i]=(77*rr+150*gg+29*bb)>>8;l+=gray[i];}
            long hash=0;for(int y=0;y<8;y++)for(int x=0;x<8;x++){
                int left=gray[(y*4+1)*32+x*3],right=gray[(y*4+1)*32+x*3+3];
                if(left>right)hash|=1L<<(y*8+x);
            }
            double edge=0;for(int y=1;y<31;y++)for(int x=1;x<31;x++){int i=y*32+x;edge+=Math.abs(4*gray[i]-gray[i-1]-gray[i+1]-gray[i-32]-gray[i+32]);}
            if(edge/900d<4)return null; // Flat images do not provide a reliable visual signature.
            double mean=l/1024d;double quality=edge/900d-0.18*Math.abs(mean-128)+2*Math.log1p((double)width*height/1000000);
            MessageDigest digest=MessageDigest.getInstance("SHA-256");for(int pixel:pixels){digest.update((byte)(pixel>>>24));digest.update((byte)(pixel>>>16));digest.update((byte)(pixel>>>8));digest.update((byte)pixel);}
            return new Signature(hash,r/1024,g/1024,b/1024,width,height,quality,VisualSimilarityPolicy.spatial(pixels),digest.digest());
        }finally{if(sample!=null&&sample!=image)sample.recycle();image.recycle();}
    }
    private static void widthForInfo(ImageDecoder.ImageInfo info,int[] dimensions){dimensions[0]=info.getSize().getWidth();dimensions[1]=info.getSize().getHeight();}
    static List<Group> run(ContentResolver resolver,List<SmartMediaScan.Item> input,CancellationSignal cancel,SmartMediaScan.Result result,SmartMediaScan.Progress progress){
        List<SmartMediaScan.Item> sorted=new ArrayList<>(input);
        sorted.sort(Comparator.comparingLong((SmartMediaScan.Item i)->i.modified).reversed().thenComparing(i->i.uri.toString()));
        if(sorted.size()>LIMIT){result.similarPartial=true;sorted=new ArrayList<>(sorted.subList(0,LIMIT));}
        List<Match> matches=new ArrayList<>();int done=0;progress.update(3,0,sorted.size());
        for(SmartMediaScan.Item item:sorted){cancel.throwIfCanceled();try{
            Signature sig=signature(resolver,item,cancel);if(sig!=null)matches.add(new Match(item,sig));
        }catch(OperationCanceledException e){throw e;}catch(Exception|OutOfMemoryError e){result.similarPartial=true;}progress.update(3,++done,sorted.size());}
        List<Group> groups=new ArrayList<>();Set<String> used=new HashSet<>();
        for(int i=0;i<matches.size();i++){
            cancel.throwIfCanceled();Match anchor=matches.get(i);if(used.contains(anchor.item.uri.toString())||anchor.item.modified<=0)continue;
            List<Match> cluster=new ArrayList<>();cluster.add(anchor);
            for(int j=i+1;j<matches.size()&&cluster.size()<MAX_GROUP;j++){
                Match candidate=matches.get(j);if(anchor.item.modified-candidate.item.modified>WINDOW)break;
                if(used.contains(candidate.item.uri.toString())||candidate.item.modified<=0||!Objects.equals(anchor.item.path,candidate.item.path)||anchor.item.path==null||!Objects.equals(anchor.item.volume,candidate.item.volume))continue;
                boolean fits=true;for(Match existing:cluster)if(!close(existing.signature,candidate.signature)){fits=false;break;}
                if(fits)cluster.add(candidate);
            }
            if(cluster.size()<2)continue;
            // Always keep the strongest quality heuristic; existing exclusions remain locked.
            cluster.sort(Comparator.comparingDouble((Match m)->m.signature.quality).reversed().thenComparing(m->m.item.uri.toString()));
            Group group=new Group();group.best=cluster.get(0).item;
            for(Match m:cluster){used.add(m.item.uri.toString());group.items.add(m.item);group.signatures.put(m.item.uri.toString(),m.signature);}
            groups.add(group);
        }
        return groups;
    }
    static boolean candidate(Group g,SmartMediaScan.Item i){return g!=null&&g.best!=null&&i!=null&&i!=g.best&&!i.protectedItem&&g.items.contains(i);}
    private static boolean sameSignature(Signature a,Signature b){return a!=null&&b!=null&&a.hash==b.hash&&Arrays.equals(a.pixelDigest,b.pixelDigest)&&Arrays.equals(a.spatial,b.spatial)&&a.width==b.width&&a.height==b.height&&a.red==b.red&&a.green==b.green&&a.blue==b.blue;}
    static List<android.net.Uri> verify(SmartMediaScan.Result original,SmartMediaScan.Result fresh,Set<String> selected,Set<String> keep){
        if(original==null||fresh==null||selected==null||keep==null||selected.isEmpty()||selected.size()>100||!original.imagesScanned||!original.similarScanned||!fresh.imagesScanned||!fresh.similarScanned||!Collections.disjoint(selected,keep))return Collections.emptyList();
        Map<String,Group> freshGroups=new HashMap<>();Map<String,SmartMediaScan.Item> freshItems=new HashMap<>();
        for(Group g:fresh.similarGroups)for(SmartMediaScan.Item i:g.items){String id=i.uri.toString();if(freshGroups.put(id,g)!=null||freshItems.put(id,i)!=null)return Collections.emptyList();}
        List<android.net.Uri> out=new ArrayList<>();Set<String> seen=new HashSet<>();
        for(Group g:original.similarGroups)for(SmartMediaScan.Item item:g.items)if(selected.contains(item.uri.toString())){
            String id=item.uri.toString();if(!candidate(g,item)||selected.contains(g.best.uri.toString()))return Collections.emptyList();
            String retainedId=g.best.uri.toString();Group current=freshGroups.get(id);SmartMediaScan.Item target=freshItems.get(id),retained=freshItems.get(retainedId);
            if(current==null||freshGroups.get(retainedId)!=current||!candidate(current,target)||!SmartMediaScan.sameGalleryItem(item,target)||!SmartMediaScan.sameIdentity(g.best,retained)
                ||!sameSignature(g.signatures.get(id),current.signatures.get(id))||!sameSignature(g.signatures.get(retainedId),current.signatures.get(retainedId))
                ||!close(current.signatures.get(id),current.signatures.get(retainedId))||!seen.add(id))return Collections.emptyList();
            out.add(target.uri);
        }
        return out.size()==selected.size()?out:Collections.emptyList();
    }
}
