package com.clenova.app;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.transformer.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;

@UnstableApi
public final class CompressionQaRunner extends Instrumentation {
    private final List<Uri> owned=new ArrayList<>();
    private final List<File> temporary=new ArrayList<>();
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    private static void require(boolean ok,String label)throws IOException{if(!ok)throw new IOException(label);}
    private Uri fixture(boolean video,String name,String mime,byte[] data)throws Exception{
        Context c=getTargetContext();ContentValues v=new ContentValues();v.put(MediaStore.MediaColumns.DISPLAY_NAME,name);
        v.put(MediaStore.MediaColumns.MIME_TYPE,mime);v.put(MediaStore.MediaColumns.RELATIVE_PATH,video?"Movies/ClenovaQA":"Pictures/ClenovaQA");v.put(MediaStore.MediaColumns.IS_PENDING,1);
        Uri uri=c.getContentResolver().insert(video?MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY):MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),v);
        require(uri!=null,"fixture insert");owned.add(uri);
        try(OutputStream out=c.getContentResolver().openOutputStream(uri,"w")){require(out!=null,"fixture stream");out.write(data);}
        ContentValues ready=new ContentValues();ready.put(MediaStore.MediaColumns.IS_PENDING,0);require(c.getContentResolver().update(uri,ready,null,null)==1,"fixture publish");return uri;
    }
    private byte[] read(InputStream in)throws IOException{
        require(in!=null,"input missing");try(InputStream src=in;ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[32768];int n;while((n=src.read(b))!=-1)out.write(b,0,n);return out.toByteArray();}
    }
    private byte[] bytes(Uri u)throws IOException{return read(getTargetContext().getContentResolver().openInputStream(u));}
    private void photos()throws Exception{
        Context c=getTargetContext();
        for(int index=0;index<2;index++){
            Bitmap bitmap=Bitmap.createBitmap(1800,1200,Bitmap.Config.ARGB_8888);
            ByteArrayOutputStream data=new ByteArrayOutputStream();
            try{Canvas canvas=new Canvas(bitmap);Paint paint=new Paint();paint.setShader(new LinearGradient(0,0,1800,1200,new int[]{0xff1643ff,0xff24d9ba,0xffff7834},null,Shader.TileMode.CLAMP));canvas.drawRect(0,0,1800,1200,paint);require(bitmap.compress(Bitmap.CompressFormat.PNG,100,data),"PNG fixture");}finally{bitmap.recycle();}
            byte[] original=data.toByteArray();Uri uri=fixture(false,"clenova-compression-qa-"+UUID.randomUUID()+".png","image/png",original);
            PhotoCompressionEngine.Source source=PhotoCompressionEngine.inspect(c,uri);
            PhotoCompressionEngine.Output out=PhotoCompressionEngine.compress(c,source,PhotoCompressionEngine.Preset.SMALL,index==0?PhotoCompressionEngine.Format.JPEG:PhotoCompressionEngine.Format.WEBP);
            temporary.add(out.file);require(out.width==1280&&out.height==853,"photo aspect and dimensions");
            require(out.bytes>0&&out.mime.equals(index==0?"image/jpeg":"image/webp"),"photo format");
            Uri saved=PhotoCompressionEngine.save(c,out,null);owned.add(saved);out.saved=saved;
            require(PhotoCompressionEngine.matches(c,out),"saved photo hash");require(Arrays.equals(original,bytes(uri)),"photo original unchanged");
        }
    }
    private void photoEdgeCases()throws Exception{
        Context c=getTargetContext();
        // Transparent pixels must become white when explicitly converting to JPEG.
        Bitmap alpha=Bitmap.createBitmap(64,32,Bitmap.Config.ARGB_8888);
        ByteArrayOutputStream png=new ByteArrayOutputStream();
        try{alpha.eraseColor(Color.TRANSPARENT);require(alpha.compress(Bitmap.CompressFormat.PNG,100,png),"alpha fixture");}finally{alpha.recycle();}
        byte[] original=png.toByteArray();Uri src=fixture(false,"clenova-alpha-"+UUID.randomUUID()+".png","image/png",original);
        PhotoCompressionEngine.Output jpeg=PhotoCompressionEngine.compress(c,PhotoCompressionEngine.inspect(c,src),PhotoCompressionEngine.Preset.HIGH,PhotoCompressionEngine.Format.JPEG);
        temporary.add(jpeg.file);require(jpeg.width==64&&jpeg.height==32,"small image not enlarged");
        Bitmap decoded=BitmapFactory.decodeFile(jpeg.file.getAbsolutePath());require(decoded!=null,"JPEG decode");
        try{int pixel=decoded.getPixel(16,16);require(Color.red(pixel)>245&&Color.green(pixel)>245&&Color.blue(pixel)>245,"transparent pixels flattened to white");}finally{decoded.recycle();}
        // A same-length corrupted private temporary file must fail before creating a destination.
        try(RandomAccessFile f=new RandomAccessFile(jpeg.file,"rw")){int first=f.read();f.seek(0);f.write(first^1);}
        boolean rejected=false;try{Uri unexpected=PhotoCompressionEngine.save(c,jpeg,null);owned.add(unexpected);}catch(IOException expected){rejected=true;}
        require(rejected,"corrupt output rejected");require(Arrays.equals(original,bytes(src)),"alpha original unchanged");
        File rotated=File.createTempFile("clenova-qa-orientation-",".jpg",c.getCacheDir());temporary.add(rotated);
        Bitmap base=Bitmap.createBitmap(160,80,Bitmap.Config.ARGB_8888);
        try{base.eraseColor(Color.BLUE);try(OutputStream stream=new FileOutputStream(rotated)){require(base.compress(Bitmap.CompressFormat.JPEG,95,stream),"orientation fixture");}}finally{base.recycle();}
        android.media.ExifInterface exif=new android.media.ExifInterface(rotated.getAbsolutePath());
        exif.setAttribute(android.media.ExifInterface.TAG_ORIENTATION,Integer.toString(android.media.ExifInterface.ORIENTATION_ROTATE_90));exif.saveAttributes();
        byte[] rotatedBytes=read(new FileInputStream(rotated));
        Uri oriented=fixture(false,"clenova-oriented-"+UUID.randomUUID()+".jpg","image/jpeg",rotatedBytes);
        PhotoCompressionEngine.Output output=PhotoCompressionEngine.compress(c,PhotoCompressionEngine.inspect(c,oriented),PhotoCompressionEngine.Preset.HIGH,PhotoCompressionEngine.Format.ORIGINAL);
        temporary.add(output.file);require(output.width==80&&output.height==160,"EXIF orientation preserved in output pixels");
        Uri saved=PhotoCompressionEngine.save(c,output,null);owned.add(saved);output.saved=saved;
        require(PhotoCompressionEngine.matches(c,output),"orientation output saved hash");require(Arrays.equals(rotatedBytes,bytes(oriented)),"oriented original unchanged");
    }
    private void video()throws Exception{
        Context c=getTargetContext();byte[] original=read(getContext().getAssets().open("compression_fixture.mp4"));
        Uri uri=fixture(true,"clenova-compression-qa-"+UUID.randomUUID()+".mp4","video/mp4",original);
        VideoCompressionEngine.Source source=VideoCompressionEngine.inspect(c,uri);
        require(source.audio&&source.width==1280&&source.height==720,"video fixture metadata");byte[] inputHash=VideoCompressionEngine.sourceDigest(c,source);
        File target=new File(c.getCacheDir(),"clenova-qa-"+UUID.randomUUID()+".mp4");temporary.add(target);
        CountDownLatch latch=new CountDownLatch(1);Throwable[] failure={null};Transformer[] active={null};
        VideoCompressionEngine.Preset preset=VideoCompressionEngine.Preset.SMALL;
        try{
            runOnMainSync(()->{try{
                active[0]=VideoCompressionEngine.transformer(c,source,preset,new Transformer.Listener(){
                    @Override public void onCompleted(Composition composition,ExportResult result){latch.countDown();}
                    @Override public void onError(Composition composition,ExportResult result,ExportException error){failure[0]=error;latch.countDown();}
                });active[0].start(VideoCompressionEngine.edited(source,preset),target.getAbsolutePath());
            }catch(Throwable e){failure[0]=e;latch.countDown();}});
            require(latch.await(180,TimeUnit.SECONDS),"video encoder timed out");
            if(failure[0]!=null)throw new IOException("video encoder failed",failure[0]);
            VideoCompressionEngine.Output out=VideoCompressionEngine.validate(c,source,target,preset,inputHash);
            require(out.meta.audio&&out.meta.height<=482,"verified video tracks and resolution");
            Uri saved=VideoCompressionEngine.saveGallery(c,out,VideoCompressionEngine.filename(source));owned.add(saved);
            require(VideoCompressionEngine.matches(c,saved,out),"saved video hash");
            require(Arrays.equals(original,bytes(uri)),"video original unchanged");
            require(MessageDigest.isEqual(inputHash,VideoCompressionEngine.sourceDigest(c,source)),"source hash stable");
            try(RandomAccessFile file=new RandomAccessFile(target,"rw")){int first=file.read();file.seek(0);file.write(first^1);}
            boolean rejected=false;try{Uri unexpected=VideoCompressionEngine.saveGallery(c,out,VideoCompressionEngine.filename(source));owned.add(unexpected);}catch(IOException expected){rejected=true;}
            require(rejected,"same-length corrupt video rejected before save");
            require(VideoCompressionEngine.matches(c,saved,out),"existing saved video remains verified");
        }finally{runOnMainSync(()->{if(active[0]!=null)try{active[0].cancel();}catch(RuntimeException ignored){}});}
    }
    @Override public void onStart(){
        Bundle result=new Bundle();int code=Activity.RESULT_CANCELED;
        try{photos();photoEdgeCases();video();result.putString("compression_qa","PASS");code=Activity.RESULT_OK;}
        catch(Throwable e){result.putString("compression_qa","FAIL");result.putString("error",android.util.Log.getStackTraceString(e));}
        finally{for(Uri uri:owned)try{getTargetContext().getContentResolver().delete(uri,null,null);}catch(Exception ignored){}for(File f:temporary)f.delete();finish(code,result);}
    }
}
