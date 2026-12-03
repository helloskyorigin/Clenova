package com.clenova.app;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.provider.DocumentsContract;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;

/** Foreground, read-only MediaStore scan. No file deletion or network access. */
final class SmartMediaScan {
    static final int DUPLICATES=0,VIDEOS=1,SCREENSHOTS=2,SIMILAR=3;
    static final long LARGE_VIDEO=100L*1024*1024, HASH_BUDGET=512L*1024*1024;
    static final int ROW_LIMIT=10000;
    static final String[] LABELS={"Duplicate photos","Large videos","Screenshots","Similar photos"};
    interface Progress {void update(int stage,int done,int total);}
    static final class Item {
        final Uri uri;final String name,path,volume;final long bytes,modified;final boolean image;final Boolean favorite;
        boolean protectedItem;
        long duration=-1,generation=-1,addedGeneration=-1;int width=-1,height=-1;String mime="",storeVersion="";
        Item(Uri u,String n,String p,String v,long b,long m,boolean image,Boolean f){uri=u;name=n;path=p;volume=v;bytes=b;modified=m;this.image=image;favorite=f;}
    }
    static final class DuplicateGroup {
        final String fingerprint;final List<Item> items;
        DuplicateGroup(String fingerprint,List<Item> items){this.fingerprint=fingerprint;this.items=new ArrayList<>(items);}
    }
    static final class Result {
        final List<DuplicateGroup> duplicates=new ArrayList<>();
        final List<SimilarPhotoScan.Group> similarGroups=new ArrayList<>();
        final List<List<Item>> groups=Arrays.asList(new ArrayList<>(),new ArrayList<>(),new ArrayList<>(),new ArrayList<>());
        boolean similarPartial,similarScanned;
        int examined,protectedCount,failed;boolean partial,imagesScanned,videosScanned,limited;
        long bytes(int category){long sum=0;for(Item item:groups.get(category))sum+=item.bytes;return sum;}
        long total(){return bytes(0)+bytes(1)+bytes(2)+bytes(3);}
    }
    private final Context context;private final ContentResolver resolver;private final CancellationSignal cancel=new CancellationSignal();
    private final List<ProtectedFiles.Entry> files;private final List<ProtectedFolders.Entry> folders;
    private final boolean favorite, recent,best;private final long now=System.currentTimeMillis();
    SmartMediaScan(Context c,AppPreferences prefs,ProtectedFiles protectedFiles,ProtectedFolders protectedFolders){
        context=c.getApplicationContext();resolver=context.getContentResolver();files=protectedFiles.entries();folders=protectedFolders.entries();
        favorite=prefs.protection(0);recent=prefs.protection(1);best=prefs.protection(3);
    }
    void cancel(){cancel.cancel();}
    private void check(){cancel.throwIfCanceled();}
    private boolean granted(String p){return context.checkSelfPermission(p)==android.content.pm.PackageManager.PERMISSION_GRANTED;}
    static boolean hasPhotoAccess(Context c){
        if(Build.VERSION.SDK_INT>=33)return c.checkSelfPermission(android.Manifest.permission.READ_MEDIA_IMAGES)==android.content.pm.PackageManager.PERMISSION_GRANTED||(Build.VERSION.SDK_INT>=34&&c.checkSelfPermission(android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)==android.content.pm.PackageManager.PERMISSION_GRANTED);
        return c.checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)==android.content.pm.PackageManager.PERMISSION_GRANTED;
    }
    static boolean hasAccess(Context c){
        if(Build.VERSION.SDK_INT>=33)return c.checkSelfPermission(android.Manifest.permission.READ_MEDIA_IMAGES)==android.content.pm.PackageManager.PERMISSION_GRANTED||c.checkSelfPermission(android.Manifest.permission.READ_MEDIA_VIDEO)==android.content.pm.PackageManager.PERMISSION_GRANTED||(Build.VERSION.SDK_INT>=34&&c.checkSelfPermission(android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)==android.content.pm.PackageManager.PERMISSION_GRANTED);
        return c.checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)==android.content.pm.PackageManager.PERMISSION_GRANTED;
    }
    static boolean hasVideoAccess(Context c){
        if(Build.VERSION.SDK_INT>=33)return c.checkSelfPermission(android.Manifest.permission.READ_MEDIA_VIDEO)==android.content.pm.PackageManager.PERMISSION_GRANTED||(Build.VERSION.SDK_INT>=34&&c.checkSelfPermission(android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)==android.content.pm.PackageManager.PERMISSION_GRANTED);
        return c.checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)==android.content.pm.PackageManager.PERMISSION_GRANTED;
    }
    Result runVideos(Progress progress){
        progress=boundedProgress(progress);
        Result r=new Result();List<Item> all=new ArrayList<>();r.videosScanned=hasVideoAccess(context);r.limited=!r.videosScanned||(Build.VERSION.SDK_INT>=33&&!granted(android.Manifest.permission.READ_MEDIA_VIDEO));
        progress.update(0,0,0);if(r.videosScanned)read(false,all,r,false,LARGE_VIDEO);r.examined=all.size();int done=0;
        for(Item i:all){check();i.protectedItem=explicitlyProtected(i)||(favorite&&!Boolean.FALSE.equals(i.favorite))||(recent&&(i.modified<=0||i.modified>=now-ProtectionPolicy.RECENT_WINDOW_MS));
            if(i.protectedItem)r.protectedCount++;else if(i.bytes>=LARGE_VIDEO)r.groups.get(VIDEOS).add(i);
            if(++done%128==0||done==all.size())progress.update(2,done,all.size());}
        r.groups.get(VIDEOS).sort(Comparator.comparingLong((Item i)->i.bytes).reversed().thenComparing(i->i.name));check();return r;
    }
    Result run(Progress progress)throws Exception{return run(progress,true,true,true,true,true);}
    Result runPhotos(Progress progress)throws Exception{return run(progress,true,false,true,true,true);}
    /** Exact hashing still runs to retain a copy and exclude duplicates from screenshots. */
    Result runExactAndScreenshots(Progress progress)throws Exception{return run(progress,true,false,true,false,true);}
    Result runScheduled(Progress progress,boolean photos,boolean videos,boolean exact,boolean similar)throws Exception{
        return run(progress,photos,videos,exact,similar,false);
    }
    /** Coalesce progress at the source, before any UI/Handler callbacks are queued. */
    private static Progress boundedProgress(Progress downstream){
        final int[] previousStage={-1};final long[] previousTime={0};
        return (stage,done,total)->{
            long now=android.os.SystemClock.elapsedRealtime();
            if(!PreviewWork.progressDue(stage,previousStage[0],done,total,now,previousTime[0]))return;
            previousStage[0]=stage;previousTime[0]=now;downstream.update(stage,done,total);
        };
    }
    private Result run(Progress progress,boolean includePhotos,boolean includeVideos,boolean exactEnabled,boolean similarEnabled,boolean foreground)throws Exception{
        progress=boundedProgress(progress);
        Result r=new Result();List<Item> all=new ArrayList<>();
        boolean selected=Build.VERSION.SDK_INT>=34&&granted(android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED);
        boolean photos=Build.VERSION.SDK_INT>=33?granted(android.Manifest.permission.READ_MEDIA_IMAGES):hasAccess(context);
        boolean videos=Build.VERSION.SDK_INT>=33?granted(android.Manifest.permission.READ_MEDIA_VIDEO):hasAccess(context);
        r.limited=(includePhotos&&!photos)||(includeVideos&&!videos);
        r.imagesScanned=includePhotos&&(photos||foreground&&selected);r.videosScanned=includeVideos&&(videos||foreground&&selected);
        progress.update(0,0,0);
        android.app.ActivityManager am=context.getSystemService(android.app.ActivityManager.class);
        boolean lowRam=am!=null&&am.isLowRamDevice();long heap=Runtime.getRuntime().maxMemory();
        int rowLimit=foreground?ROW_LIMIT:PreviewWork.backgroundRows(heap,lowRam);
        if(r.imagesScanned)read(true,all,r,false,0,rowLimit);if(r.videosScanned)read(false,all,r,false,LARGE_VIDEO,rowLimit);
        r.examined=all.size();check();
        Map<Long,List<Item>> bySize=new HashMap<>();for(Item i:all){check();
            i.protectedItem=explicitlyProtected(i)||(favorite&&!Boolean.FALSE.equals(i.favorite))||(recent&&(i.modified<=0||i.modified>=now-ProtectionPolicy.RECENT_WINDOW_MS));
            if(i.image)bySize.computeIfAbsent(i.bytes,k->new ArrayList<>()).add(i);
        }
        List<Item> hashItems=new ArrayList<>();for(List<Item> batch:bySize.values())if(batch.size()>1&&(exactEnabled||similarEnabled))hashItems.addAll(batch);
        hashItems.sort(Comparator.comparingLong((Item i)->i.bytes).thenComparing(i->i.uri.toString()));
        Map<String,List<Item>> exact=new HashMap<>();long remaining=foreground?HASH_BUDGET:PreviewWork.backgroundHashBudget(heap,lowRam);int done=0;byte[] hashBuffer=hashItems.isEmpty()?null:new byte[65536];
        progress.update(1,0,hashItems.size());
        for(Item i:hashItems){
            check();if(i.bytes>remaining){r.partial=true;break;}
            remaining-=i.bytes;
            try{String hash=hash(i,hashBuffer);exact.computeIfAbsent(i.bytes+":"+hash,k->new ArrayList<>()).add(i);}
            catch(OperationCanceledException e){throw e;}catch(Exception e){r.failed++;r.partial=true;}
            progress.update(1,++done,hashItems.size());
        }
        Set<String> allocated=new HashSet<>(),exactMembers=new HashSet<>();
        for(Map.Entry<String,List<Item>> entry:exact.entrySet()){
            check();List<Item> group=entry.getValue();if(group.size()<2)continue;
            group.sort(Comparator.comparing((Item i)->!i.protectedItem).thenComparingLong(i->i.modified).thenComparing(i->i.uri.toString()));
            // Always retain at least one verified matching copy, even with protection toggles off.
            Item keep=group.get(0);keep.protectedItem=true;
            r.duplicates.add(new DuplicateGroup(entry.getKey(),group));
            for(Item i:group)exactMembers.add(i.uri.toString());
            for(int k=1;k<group.size();k++){Item i=group.get(k);if(!i.protectedItem&&allocated.add(i.uri.toString()))r.groups.get(DUPLICATES).add(i);}
        }
        r.duplicates.sort(Comparator.comparingLong((DuplicateGroup g)->g.items.get(0).bytes).reversed().thenComparing(g->g.fingerprint));
        progress.update(2,0,all.size());int classified=0;
        for(Item i:all){
            check();
            if(i.protectedItem){r.protectedCount++;}
            else if(!allocated.contains(i.uri.toString())){
                if(!i.image&&i.bytes>=LARGE_VIDEO){allocated.add(i.uri.toString());r.groups.get(VIDEOS).add(i);}
                else if(foreground&&i.image&&isScreenshot(i)){
                    // Screenshot review is manual; best-shot protection applies to similar-photo groups.
                    // Exact-match group members remain reserved for the duplicate workflow.
                    if(!exactMembers.contains(i.uri.toString())&&(!r.partial||bySize.get(i.bytes).size()==1)){allocated.add(i.uri.toString());r.groups.get(SCREENSHOTS).add(i); }
                }
            }
            if(++classified%128==0||classified==all.size())progress.update(2,classified,all.size());
        }
        if(r.imagesScanned&&similarEnabled){
            List<Item> visual=new ArrayList<>();for(Item i:all)if(i.image&&!exactMembers.contains(i.uri.toString())&&(!r.partial||bySize.get(i.bytes).size()==1)&&!isScreenshot(i)&&!allocated.contains(i.uri.toString())&&i.path!=null&&i.modified>0)visual.add(i);
            r.similarScanned=true;r.similarGroups.addAll(SimilarPhotoScan.run(resolver,visual,cancel,r,progress));
            for(SimilarPhotoScan.Group g:r.similarGroups)for(Item i:g.items)if(SimilarPhotoScan.candidate(g,i)&&allocated.add(i.uri.toString()))r.groups.get(SIMILAR).add(i);
            if(r.similarPartial)r.partial=true;
        }
        for(List<Item> group:r.groups)group.sort(Comparator.comparingLong((Item i)->i.bytes).reversed().thenComparing(i->i.name));
        check();return r;
    }
    // Manual Swipe Photos uses metadata only, not duplicate hashing or similar-photo inference.
    static final class Gallery {
        final List<Item> items;
        final boolean partial;
        Gallery(List<Item> items,boolean partial){this.items=items;this.partial=partial;}
    }
    Gallery gallery(){
        List<Item> all=new ArrayList<>();Result result=new Result();
        if(!hasPhotoAccess(context))throw new SecurityException("Photo access required");
        read(true,all,result,true);
        for(Item i:all){check();i.protectedItem=explicitlyProtected(i)
            ||(favorite&&!Boolean.FALSE.equals(i.favorite))
            ||(recent&&(i.modified<=0||i.modified>=now-ProtectionPolicy.RECENT_WINDOW_MS));}
        all.sort(Comparator.comparingLong((Item i)->i.modified).reversed().thenComparing(i->i.uri.toString()));
        boolean limited=Build.VERSION.SDK_INT>=33&&!granted(android.Manifest.permission.READ_MEDIA_IMAGES);
        return new Gallery(all,limited||result.partial);
    }
    /** Video compressor includes all readable videos, including protected videos (copy only). */
    Gallery videoGallery(){
        List<Item> all=new ArrayList<>();Result result=new Result();
        if(!hasVideoAccess(context))throw new SecurityException("Video access required");
        read(false,all,result,true);
        for(Item i:all){check();i.protectedItem=explicitlyProtected(i)
            ||(favorite&&!Boolean.FALSE.equals(i.favorite))
            ||(recent&&(i.modified<=0||i.modified>=now-ProtectionPolicy.RECENT_WINDOW_MS));}
        boolean limited=Build.VERSION.SDK_INT>=33&&!granted(android.Manifest.permission.READ_MEDIA_VIDEO);
        return new Gallery(all,limited||result.partial);
    }
    // The preview and fresh candidate must refer to the same concrete MediaStore generation.
    static boolean sameGalleryItem(Item old,Item fresh){
        return old!=null&&fresh!=null&&!old.protectedItem&&!fresh.protectedItem&&sameIdentity(old,fresh);
    }
    static boolean sameIdentity(Item old,Item fresh){
        return old!=null&&fresh!=null&&CleanupSafety.sameVersion(old.storeVersion,fresh.storeVersion)
            &&CleanupSafety.sameGenerations(old.addedGeneration,old.generation,fresh.addedGeneration,fresh.generation)
            &&old.uri.equals(fresh.uri)&&old.bytes>0&&old.bytes==fresh.bytes&&old.modified>0&&old.modified==fresh.modified
            &&old.image==fresh.image&&old.width==fresh.width&&old.height==fresh.height&&old.duration==fresh.duration
            &&Objects.equals(old.name,fresh.name)&&Objects.equals(old.path,fresh.path)
            &&Objects.equals(old.volume,fresh.volume)&&Objects.equals(old.mime,fresh.mime)
            &&old.volume!=null&&old.path!=null;
    }
    private void read(boolean image,List<Item> out,Result r){read(image,out,r,false);}
    private void read(boolean image,List<Item> out,Result r,boolean newestFirst){read(image,out,r,newestFirst,0);}
    private void read(boolean image,List<Item> out,Result r,boolean newestFirst,long minBytes){read(image,out,r,newestFirst,minBytes,ROW_LIMIT);}
    private void read(boolean image,List<Item> out,Result r,boolean newestFirst,long minBytes,int rowLimit){
        final int start=out.size();Map<String,String> versions=new HashMap<>();
        if(Build.VERSION.SDK_INT>=30)try{for(String volume:MediaStore.getExternalVolumeNames(context))try{versions.put(volume,MediaStore.getVersion(context,volume));}catch(RuntimeException ignored){}}catch(RuntimeException ignored){}
        Uri base=image?MediaStore.Images.Media.EXTERNAL_CONTENT_URI:MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
        List<String> cols=new ArrayList<>(Arrays.asList("_id","_display_name","_size","date_modified"));
        if(Build.VERSION.SDK_INT>=29){cols.add("relative_path");cols.add("volume_name");}
        if(Build.VERSION.SDK_INT>=30)cols.add("is_favorite");
        if(!image)cols.add("duration");cols.addAll(Arrays.asList("width","height","mime_type"));if(Build.VERSION.SDK_INT>=30)cols.addAll(Arrays.asList("generation_modified","generation_added"));
        try(Cursor c=resolver.query(base,cols.toArray(new String[0]),minBytes>0?"_size >= ?":null,minBytes>0?new String[]{Long.toString(minBytes)}:null,minBytes>0?"_size DESC, _id ASC":newestFirst?"date_modified DESC, _id DESC":"_id ASC",cancel)){
            if(c==null){r.partial=true;r.failed++;return;}
            final int d=c.getColumnIndex("duration"),w=c.getColumnIndex("width"),h=c.getColumnIndex("height"),m=c.getColumnIndex("mime_type"),g=c.getColumnIndex("generation_modified"),ga=c.getColumnIndex("generation_added");
            int read=0;while(c.moveToNext()){
                check();if(read++>=rowLimit){r.partial=true;break;}
                long bytes=c.getLong(2);if(bytes<=0)continue;
                String name=c.getString(1);if(name==null)name="Media";
                String path=Build.VERSION.SDK_INT>=29?c.getString(4):null,volume=Build.VERSION.SDK_INT>=29?c.getString(5):null;
                Boolean fav=Build.VERSION.SDK_INT>=30&&!c.isNull(6)?c.getInt(6)!=0:null;
                Uri collection=base;
                if(Build.VERSION.SDK_INT>=29&&volume!=null)collection=image?MediaStore.Images.Media.getContentUri(volume):MediaStore.Video.Media.getContentUri(volume);
                Item item=new Item(ContentUris.withAppendedId(collection,c.getLong(0)),name,path,volume,bytes,c.getLong(3)*1000L,image,fav);
                {if(d>=0&&!c.isNull(d))item.duration=c.getLong(d);if(w>=0&&!c.isNull(w))item.width=c.getInt(w);if(h>=0&&!c.isNull(h))item.height=c.getInt(h);if(m>=0&&!c.isNull(m))item.mime=c.getString(m);if(g>=0&&!c.isNull(g))item.generation=c.getLong(g);if(ga>=0&&!c.isNull(ga))item.addedGeneration=c.getLong(ga);}
                out.add(item);
            }
        }catch(OperationCanceledException e){throw e;}catch(RuntimeException e){r.failed++;r.partial=true;}
        if(Build.VERSION.SDK_INT>=30){for(String volume:new ArrayList<>(versions.keySet()))try{if(!CleanupSafety.sameVersion(versions.get(volume),MediaStore.getVersion(context,volume)))versions.remove(volume);}catch(RuntimeException e){versions.remove(volume);}
            for(int i=start;i<out.size();i++){Item item=out.get(i);String version=versions.get(item.volume);item.storeVersion=version==null?"":version;if(item.storeVersion.isEmpty())r.partial=true;}}
    }
    private boolean explicitlyProtected(Item i){
        String external="com.android.externalstorage.documents",media="com.android.providers.media.documents";
        String id=i.volume==null||i.path==null?null:("external_primary".equals(i.volume)?"primary":i.volume)+":"+i.path+i.name;
        for(ProtectedFolders.Entry e:folders){
            // Unknown document-provider aliases or missing paths are conservatively excluded.
            if(!external.equals(e.authority)||id==null)return true;
            if(FolderExclusion.matches(e.authority,e.documentId,external,id))return true;
        }
        for(ProtectedFiles.Entry e:files){
            Uri u=Uri.parse(e.key);if(u.equals(i.uri))return true;
            if(external.equals(u.getAuthority())&&id!=null){
                try{if(DocumentsContract.getDocumentId(u).equalsIgnoreCase(id))return true;}catch(RuntimeException error){return true;}
            }else if(media.equals(u.getAuthority())){
                try{String doc=DocumentsContract.getDocumentId(u);if(doc.equals((i.image?"image:":"video:")+i.uri.getLastPathSegment()))return true;}catch(RuntimeException error){return true;}
            }else return true;
        }
        return false;
    }
    private boolean isScreenshot(Item i){
        return ScreenshotPolicy.isScreenshotFolder(i.path);
    }
    private String hash(Item i,byte[] buf)throws Exception{
        MessageDigest digest=MessageDigest.getInstance("SHA-256");long read=0;
        try(InputStream in=resolver.openInputStream(i.uri)){
            if(in==null)throw new IOException("Unreadable media");int n;
            while((n=in.read(buf))!=-1){check();read+=n;if(read>i.bytes)throw new IOException("Media changed");digest.update(buf,0,n);}
        }
        if(read!=i.bytes)throw new IOException("Media size changed");
        return android.util.Base64.encodeToString(digest.digest(),android.util.Base64.NO_WRAP);
    }
}
