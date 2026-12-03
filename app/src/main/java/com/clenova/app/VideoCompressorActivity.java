package com.clenova.app;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.transformer.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** Local video compression with a compact, in-place settings and result surface. */
@androidx.annotation.OptIn(markerClass = UnstableApi.class)
public final class VideoCompressorActivity extends Activity {
    private static final int ACCESS=211, PICK=212, SAVE=213, TRASH=214, PAGE=24, MAX_BATCH=10;
    private static final int GALLERY=0, SETTINGS=1, ENCODING=2, RESULT=3, HISTORY=4;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private final java.util.concurrent.ThreadPoolExecutor thumbs=PreviewWork.pool(1);
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final List<SmartMediaScan.Item> videos=new ArrayList<>();
    private final List<Future<?>> thumbnailJobs=new ArrayList<>();
    private final Map<String,String> galleryVersions=new HashMap<>();
    private AppPreferences prefs;private ActivityHistory history;private CleanupReceipt cleanupReceipt;
    private boolean trashVerifying,trashApproved;
    private int verifiedSessionCopies;
    private int bg,card,ink,gray,blue,pale,green,red,phase=GALLERY,page,sort,epoch,thumbEpoch;
    private boolean dark,busy,limited,encoding,destroyed,foreground,trashPending,loadingGallery,accessPending,refreshGallery;
    private String error="";
    private SmartMediaScan galleryJob;
    private static final class Clip {
        final VideoCompressionEngine.Source source;
        final int fps;
        final String format;
        VideoCompressionEngine.Output output;
        Uri saved;
        String failure="";
        Clip(VideoCompressionEngine.Source s,int fps,String format){source=s;this.fps=fps;this.format=format;}
    }
    private final LinkedHashMap<String,Clip> selected=new LinkedHashMap<>();
    private final List<Clip> batch=new ArrayList<>();
    private Clip active;
    private int batchIndex,processed,previewEpoch,exportSerial;
    private final java.util.concurrent.ThreadPoolExecutor posterDecoder=PreviewWork.pool(1);
    private int galleryAccess=-1;
    private boolean picking,muted,prepared,seeking,legacyFolderPending;
    private VideoCompressionEngine.Preset preset=VideoCompressionEngine.Preset.BALANCED;
    private File temp;
    private Transformer transformer;
    private Future<?> work,previewWork;
    private FrameLayout compactPreview,videoFrame;
    private PrismCompressOverlay compressFx;
    private TextView compactOriginal,compactOutput,compactOutputLabel,compactReduction,compactHint,compactAction,compactChange,compactPlay,compactCancel,compactMeta,compactName,compactSize,playTime,muteButton,expandButton,verifiedBadge;
    private ProgressBar compactBar;
    private SeekBar seek;
    private LinearLayout compactExtras;
    private ImageView poster;
    private final List<TextView> compactQuality=new ArrayList<>();
    private final Map<String,TextView> stripMarks=new HashMap<>();
    private boolean compactReady;
    private Dialog previewDialog;
    private VideoView player,expandedPlayer;
    private android.media.MediaPlayer preparedMedia;
    private final ProgressHolder progressHolder=new ProgressHolder();
    private final Runnable progressTick=new Runnable(){public void run(){
        if(!encoding||transformer==null||destroyed)return;
        if(!encoderDiskSafe()){if(active!=null&&temp!=null)failClip(active,temp,epoch,preset,"Not enough free space");return;}
        int value=-1;try{if(transformer.getProgress(progressHolder)==Transformer.PROGRESS_STATE_AVAILABLE)value=Math.max(0,Math.min(99,progressHolder.progress));}catch(RuntimeException ignored){}
        compressionProgress(value,false);handler.postDelayed(this,250);
    }};
    private final Runnable playbackTick=new Runnable(){public void run(){
        if(destroyed||player==null||!prepared)return;
        try{int pos=player.getCurrentPosition(),length=player.getDuration();if(seek!=null&&!seeking){seek.setMax(Math.max(1,length));seek.setProgress(pos);}if(playTime!=null)playTime.setText(clock(pos)+" / "+clock(length));if(compactPlay!=null)setPlaybackState(player.isPlaying());}catch(RuntimeException ignored){}
        handler.postDelayed(this,250);
    }};
    private static final class RotationResult {
        final LinkedHashMap<String,Clip> clips;
        final String active;
        RotationResult(VideoCompressorActivity owner){
            clips=new LinkedHashMap<>(owner.selected);active=owner.active==null?"":owner.key(owner.active);
        }
    }
    private boolean rotationOwnsOutputs, restoringDraft;
    private String restoredActive="";
    private final LinkedHashSet<Uri> deferredVideoPicks=new LinkedHashSet<>();
    @Override public Object onRetainNonConfigurationInstance(){
        // The folder picker has not started a write. Keep the verified, private
        // results if Android recreates this activity while DocumentsUI is open.
        if(phase!=RESULT||busy||trashPending||trashVerifying||outputCount()==0)return null;
        rotationOwnsOutputs=true;return new RotationResult(this);
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);prefs=new AppPreferences(this);history=new ActivityHistory(this);
        verifiedSessionCopies=state==null?0:AgentActionReceipt.validCount(state.getInt(AgentActionReceipt.SAVED_COPIES));
        publishAgentReceipt();
        dark=UiKit.dark(this,prefs.appearance());
        UiPolish.Palette palette=UiPolish.palette(dark);bg=palette.background;card=palette.card;ink=palette.ink;gray=palette.muted;
        blue=palette.accent;pale=palette.tint;green=palette.success;red=palette.danger;
        UiKit.systemBars(getWindow(),bg,dark);
        trashPending=state!=null&&state.getBoolean("trash_pending");cleanupReceipt=CleanupReceipt.restore(state==null?null:state.getBundle("cleanup_receipt"));
        // Only remove stale compressor-owned cache files, never personal files.
        File[] stale=getCacheDir().listFiles((dir,name)->name.startsWith("clenova-compress-")&&name.endsWith(".mp4"));
        if(stale!=null)for(File f:stale)if(System.currentTimeMillis()-f.lastModified()>24L*60*60*1000)f.delete();
        if(state!=null&&state.getBoolean("trash_verifying")){verifyTrashResult(state.getBoolean("trash_approved"));return;}
        if(trashPending){status("Waiting for Android approval");return;}
        if(state!=null){
            picking=state.getBoolean("input_picker_pending");
            preset=CompressionDraftPolicy.choice(VideoCompressionEngine.Preset.class,state.getString("video_preset"),preset);
            muted=state.getBoolean("video_muted");
            Object retained=getLastNonConfigurationInstance();
            if(retained instanceof RotationResult){
                RotationResult result=(RotationResult)retained;selected.putAll(result.clips);
                for(Clip clip:selected.values())if(clip.output!=null&&clip.saved==null&&!clip.output.file.isFile())clip.output=null;
                active=selected.get(result.active);
                if(outputCount()>0){legacyFolderPending=state.getBoolean("save_folder_pending");if(active==null)active=selected.values().iterator().next();showStudio(true);return;}
                selected.clear();
            }
        }
        List<String> draft=CompressionDraftPolicy.sources(state==null?null:state.getStringArrayList("video_draft"),MAX_BATCH);
        if(!draft.isEmpty()){
            ArrayList<Uri> uris=new ArrayList<>();for(String value:draft)uris.add(Uri.parse(value));
            restoredActive=state.getString("video_active","");restoringDraft=true;importVideos(uris);
        }else loadGallery();
        if(state!=null&&state.getBoolean("unsaved_work"))toast("Unsaved compression copies were not restored. Originals and saved copies are safe.");
    }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putBoolean("save_folder_pending",legacyFolderPending);b.putBoolean("input_picker_pending",picking);b.putInt(AgentActionReceipt.SAVED_COPIES,verifiedSessionCopies);b.putBoolean("trash_pending",trashPending);b.putBoolean("trash_verifying",trashVerifying);b.putBoolean("trash_approved",trashApproved);b.putBoolean("unsaved_work",phase==ENCODING||phase==RESULT&&unsavedCount()>0);if(cleanupReceipt!=null)b.putBundle("cleanup_receipt",cleanupReceipt.save());
        if(!selected.isEmpty()){
            b.putStringArrayList("video_draft",new ArrayList<>(CompressionDraftPolicy.sources(selected.keySet(),MAX_BATCH)));
            b.putString("video_preset",preset.name());b.putBoolean("video_muted",muted);
            if(active!=null)b.putString("video_active",key(active));
        }
    }
    private void publishAgentReceipt(){
        if(verifiedSessionCopies>0)setResult(RESULT_OK,new Intent().putExtra(AgentActionReceipt.SAVED_COPIES,verifiedSessionCopies));
        else setResult(RESULT_CANCELED);
    }
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private String tr(String s){return AppStrings.translate(prefs.language(),s);}
    private GradientDrawable shape(int color,int radius){return UiKit.shape(this,color,radius);}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void add(LinearLayout p,View v,int w,int h){p.addView(v,new LinearLayout.LayoutParams(w,h));}
    private void weight(LinearLayout p,View v){p.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
    private void gap(LinearLayout p,int n){add(p,new View(this),dp(n),dp(n));}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(tr(s));UiKit.typography(t,size,color,bold?600:400);return t;}
    private TextView centered(String s,int size,int color,boolean bold){TextView t=text(s,size,color,bold);t.setGravity(Gravity.CENTER);return t;}
    private TextView button(String s,int color,int fill,Runnable r){TextView t=centered(s,15,color,true);UiKit.buttonSurface(t,fill,color,dark);t.setPadding(dp(12),dp(6),dp(12),dp(6));t.setFocusable(true);t.setClickable(true);t.setOnClickListener(v->{if(!destroyed)r.run();});return t;}
    private LinearLayout block(){LinearLayout l=col();l.setBackground(UiKit.card(this,dark));l.setPadding(dp(UiPolish.CARD_PAD_X),dp(UiPolish.CARD_PAD_Y),dp(UiPolish.CARD_PAD_X),dp(UiPolish.CARD_PAD_Y));return l;}
    private LinearLayout root(){LinearLayout l=col();l.setBackgroundColor(bg);l.setPadding(dp(UiKit.gutter(this)),dp(10),dp(UiKit.gutter(this)),dp(10));return l;}
    private LinearLayout body(LinearLayout root){ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);LinearLayout b=col();scroll.addView(b,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));return b;}
    private void header(LinearLayout root,String title,boolean historyButton){
        LinearLayout h=row();android.widget.ImageButton back=UiKit.headerIcon(this,"back",tr("Back"),ink,dark,() -> {if(!destroyed)onBackPressed();});add(h,back,dp(UiPolish.ICON_TARGET),dp(UiPolish.ICON_TARGET));gap(h,8);
        weight(h,centered(title,19,ink,true));gap(h,8);
        if(historyButton){android.widget.ImageButton past=UiKit.headerIcon(this,"history",tr("Compression history"),ink,dark,() -> {if(!destroyed)showHistory();});add(h,past,dp(UiPolish.ICON_TARGET),dp(UiPolish.ICON_TARGET));}else add(h,new View(this),dp(UiPolish.ICON_TARGET),dp(UiPolish.ICON_TARGET));
        UiKit.headerRow(h);add(root,h,-1,-2);gap(root,12);
    }
    private void foot(LinearLayout l,String s){gap(l,9);add(l,centered(s,11,gray,false),-1,-2);}
    private void primary(LinearLayout l,String title,Runnable action){gap(l,10);add(l,UiKit.primaryAction(button(title,0xffffffff,blue,action)),-1,-2);}
    private void rule(LinearLayout l){View line=new View(this);line.setBackgroundColor(UiPolish.palette(dark).divider);add(l,line,-1,dp(1));}
    private int theme(){return dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert;}
    private AlertDialog.Builder dialog(){return new AlertDialog.Builder(this,theme());}
    private void toast(String s){Toast.makeText(this,tr(s),Toast.LENGTH_SHORT).show();}
    private String size(long bytes){if(bytes<0)return "Unknown";return bytes>=1073741824L?String.format(Locale.getDefault(),"%.2f GB",bytes/1073741824d):bytes>=1048576?String.format(Locale.getDefault(),"%.1f MB",bytes/1048576d):String.format(Locale.getDefault(),"%.0f KB",bytes/1024d);}
    private String duration(long ms){if(ms<=0)return "Unknown duration";long s=ms/1000;return s>=3600?String.format(Locale.getDefault(),"%d:%02d:%02d",s/3600,s/60%60,s%60):String.format(Locale.getDefault(),"%02d:%02d",s/60,s%60);}
    private void status(String message){LinearLayout l=root();header(l,"Video Compressor",false);LinearLayout b=col();b.setGravity(Gravity.CENTER);ProgressBar p=new ProgressBar(this);add(b,p,dp(44),dp(44));gap(b,16);add(b,centered(message,15,gray,false),-1,-2);l.addView(b,new LinearLayout.LayoutParams(-1,0,1));setContentView(l);}
    private volatile android.os.CancellationSignal galleryThumbSignal=new android.os.CancellationSignal();
    private void cancelThumbs(){galleryThumbSignal.cancel();galleryThumbSignal=new android.os.CancellationSignal();previewEpoch++;if(previewWork!=null){previewWork.cancel(true);previewWork=null;}posterDecoder.purge();thumbEpoch++;for(Future<?> f:thumbnailJobs)f.cancel(true);thumbnailJobs.clear();thumbs.purge();}
    private void thumb(ImageView view,Uri uri,int requested){
        final int max=adaptivePreviewEdge(requested);
        final int token=thumbEpoch;final android.os.CancellationSignal thumbCancel=galleryThumbSignal;
        thumbnailJobs.add(thumbs.submit(()->{Bitmap b=null;try{if("file".equals(uri.getScheme())){android.media.MediaMetadataRetriever m=new android.media.MediaMetadataRetriever();try{m.setDataSource(uri.getPath());if(Build.VERSION.SDK_INT>=27)b=m.getScaledFrameAtTime(0,android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC,max,max);else b=null;}finally{try{m.release();}catch(Exception ignored){}}}else if(Build.VERSION.SDK_INT>=29)b=getContentResolver().loadThumbnail(uri,new android.util.Size(max,max),thumbCancel);else b=VideoCompressionEngine.thumb(this,uri,max).bitmap;}catch(Exception|OutOfMemoryError ignored){}
            final Bitmap result=b;runOnUiThread(()->{if(thumbCancel.isCanceled()||destroyed||token!=thumbEpoch||!view.isAttachedToWindow()){if(result!=null)result.recycle();return;}if(result!=null)view.setImageBitmap(result);});}));
    }
    private void loadGallery(){loadGallery(false);}
    private void loadGallery(boolean keepPage){
        if(destroyed||busy)return;epoch++;cancelThumbs();if(galleryJob!=null)galleryJob.cancel();videos.clear();galleryVersions.clear();if(!keepPage)page=0;phase=GALLERY;error="";
        if(!SmartMediaScan.hasVideoAccess(this)){galleryAccess=ToolAccess.mediaMask(this);limited=false;loadingGallery=false;showGallery();return;}
        loadingGallery=true;showGallery();final int token=++epoch,access=ToolAccess.mediaMask(this);galleryJob=new SmartMediaScan(this,prefs,new ProtectedFiles(this),new ProtectedFolders(this));final SmartMediaScan scan=galleryJob;
        work=io.submit(()->{try{
            Map<String,String> versions=new HashMap<>();if(Build.VERSION.SDK_INT>=30)for(String volume:MediaStore.getExternalVolumeNames(this))try{versions.put(volume,MediaStore.getVersion(this,volume));}catch(RuntimeException ignored){}
            SmartMediaScan.Gallery result=scan.videoGallery();
            if(Build.VERSION.SDK_INT>=30)for(String volume:new ArrayList<>(versions.keySet()))if(!versions.get(volume).equals(MediaStore.getVersion(this,volume)))versions.remove(volume);
            runOnUiThread(()->{if(destroyed||token!=epoch)return;galleryJob=null;loadingGallery=false;if(!AccessDecision.sameScope(access,ToolAccess.mediaMask(this),ToolAccess.VIDEOS)||!SmartMediaScan.hasVideoAccess(this)){loadGallery();return;}videos.addAll(result.items);galleryAccess=access;galleryVersions.putAll(versions);limited=result.partial;sortVideos();page=Math.max(0,Math.min(page,Math.max(0,(videos.size()-1)/PAGE)));if(phase==GALLERY)showGallery();});
        }catch(Exception e){runOnUiThread(()->{if(destroyed||token!=epoch)return;galleryJob=null;loadingGallery=false;error="Could not load videos. Browse files or refresh.";if(phase==GALLERY)showGallery();});}});
    }
    private void sortVideos(){Comparator<SmartMediaScan.Item> comparator=sort==0?Comparator.comparingLong((SmartMediaScan.Item i)->i.bytes).reversed():sort==1?Comparator.comparingLong((SmartMediaScan.Item i)->i.modified).reversed():Comparator.comparingLong((SmartMediaScan.Item i)->i.duration).reversed();videos.sort(comparator.thenComparing(i->i.uri.toString()));}
    private void requestAccess(){
        if(accessPending||busy)return;boolean reselect=ToolAccess.canReselect(this,ToolAccess.VIDEOS);if(ToolAccess.has(this,ToolAccess.VIDEOS)&&!reselect){loadGallery();return;}
        accessPending=true;if(!(reselect?ToolAccess.launchReselection(this,ToolAccess.VIDEOS,ACCESS):ToolAccess.launch(this,ToolAccess.VIDEOS,ACCESS))){accessPending=false;toast("Could not open access settings");}
    }
    private void accessReturned(){accessPending=false;refreshGallery=false;loadGallery();if(!ToolAccess.has(this,ToolAccess.VIDEOS))toast("Access not granted. Browse files instead.");}
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){super.onRequestPermissionsResult(code,permissions,results);if(code==ACCESS)accessReturned();}
    private void browse(){if(busy||picking)return;if(selected.size()>=MAX_BATCH){toast("Maximum 10 videos per batch");return;}Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("video/*");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);try{picking=true;startActivityForResult(i,PICK);}catch(ActivityNotFoundException e){picking=false;toast("No file picker available");}}
    private void showGallery(){
        if(destroyed)return;disposeCompact();phase=GALLERY;cancelThumbs();LinearLayout l=root();header(l,"Video Compressor",true);LinearLayout b=body(l);
        add(b,text("Save more space.",28,ink,true),-1,-2);gap(b,5);add(b,text("Smaller videos. Same memories.",13,gray,false),-1,-2);gap(b,22);
        LinearLayout section=row();weight(section,text("Your videos",19,ink,true));TextView sorting=button(new String[]{"Largest first","Newest first","Longest first"}[sort]+" ▾",blue,card,()->dialog().setTitle("Sort videos").setSingleChoiceItems(new String[]{"Largest first","Newest first","Longest first"},sort,(d,w)->{sort=w;page=0;sortVideos();d.dismiss();showGallery();}).setNegativeButton("Cancel",null).show());add(section,sorting,-2,dp(40));add(b,section,-1,-2);gap(b,10);
        if(!SmartMediaScan.hasVideoAccess(this)){LinearLayout notice=block();add(notice,text("Allow video access",17,ink,true),-1,-2);gap(notice,7);add(notice,text("Choose videos from your gallery or browse files without gallery access.",13,gray,false),-1,-2);primary(notice,ToolAccess.settingsNeeded(this,ToolAccess.VIDEOS)?"Open Android settings":"Allow video access",this::requestAccess);add(b,notice,-1,-2);}
        else if(loadingGallery){LinearLayout c=block();add(c,centered("Loading your videos…",15,gray,false),-1,dp(100));add(b,c,-1,-2);}
        else if(videos.isEmpty()){LinearLayout c=block();add(c,centered(error.isEmpty()?"No accessible videos":error,15,gray,false),-1,dp(75));add(c,button("Refresh gallery",blue,pale,this::loadGallery),-1,dp(44));add(b,c,-1,-2);}
        else{
            if(limited){add(b,text("Limited video access or gallery coverage",12,gray,false),-1,-2);gap(b,8);if(ToolAccess.canReselect(this,ToolAccess.VIDEOS)){add(b,button("Manage video access",blue,pale,this::requestAccess),-1,dp(42));gap(b,8);}}
            LinearLayout list=block();list.setPadding(dp(12),dp(4),dp(12),dp(4));int start=page*PAGE,end=Math.min(videos.size(),start+PAGE);
            for(int n=start;n<end;n++){SmartMediaScan.Item item=videos.get(n);if(n>start)rule(list);LinearLayout line=row();line.setPadding(0,dp(10),0,dp(10));
                ImageView image=new ImageView(this);image.setBackground(shape(pale,12));image.setClipToOutline(true);image.setScaleType(ImageView.ScaleType.CENTER_CROP);image.setContentDescription(null);add(line,image,dp(86),dp(65));gap(line,12);
                LinearLayout info=col();TextView name=text(item.name,14,ink,true);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);add(info,name,-1,-2);gap(info,5);add(info,text((item.height>0?item.height+"p · ":"")+duration(item.duration),12,gray,false),-1,-2);gap(info,4);add(info,text(size(item.bytes),14,blue,true),-1,-2);weight(line,info);gap(line,8);boolean chosen=selected.containsKey(item.uri.toString());add(line,text(chosen?"✓":"›",23,chosen?blue:gray,false),-2,-2);
                line.setSelected(chosen);line.setContentDescription(item.name+" · "+size(item.bytes)+(chosen?" · "+tr("Selected"):""));line.setFocusable(true);line.setClickable(true);line.setOnClickListener(v->select(item.uri));add(list,line,-1,-2);thumb(image,item.uri,240);
            }add(b,list,-1,-2);
            if(videos.size()>PAGE){gap(b,12);LinearLayout pages=row();TextView prev=button("Previous",blue,card,()->{if(page>0){page--;showGallery();}});prev.setEnabled(page>0);add(pages,prev,-2,dp(44));weight(pages,centered((page+1)+" / "+((videos.size()+PAGE-1)/PAGE),13,gray,false));TextView next=button("Next",blue,card,()->{if((page+1)*PAGE<videos.size()){page++;showGallery();}});next.setEnabled((page+1)*PAGE<videos.size());add(pages,next,-2,dp(44));add(b,pages,-1,-2);}
            gap(b,10);add(b,button("Refresh gallery",blue,card,this::loadGallery),-1,dp(44));
        }
        gap(l,8);add(l,button("Browse files",blue,pale,this::browse),-1,dp(50));if(!selected.isEmpty()){gap(l,8);add(l,button("Continue · "+selected.size()+" videos",0xffffffff,blue,this::showSettings),-1,dp(50));}foot(l,"Processed privately on your device.");setContentView(l);
    }
    private String key(Clip clip){return clip.source.uri.toString();}
    private int unsavedCount(){int n=0;for(Clip clip:selected.values())if(clip.output!=null&&clip.saved==null)n++;return n;}
    private int outputCount(){int n=0;for(Clip clip:selected.values())if(clip.output!=null)n++;return n;}
    private int savedCount(){int n=0;for(Clip clip:selected.values())if(clip.saved!=null)n++;return n;}
    private long originalBytes(boolean successfulOnly){long n=0;for(Clip c:selected.values())if(!successfulOnly||c.output!=null)n+=c.source.bytes;return n;}
    private long outputBytes(boolean actual){long n=0;for(Clip c:selected.values())if(actual){if(c.output!=null)n+=c.output.meta.bytes;}else n+=preset.estimate(c.source);return n;}
    private String clock(long ms){if(ms<0)ms=0;long sec=ms/1000;return sec>=3600?String.format(Locale.getDefault(),"%d:%02d:%02d",sec/3600,sec/60%60,sec%60):String.format(Locale.getDefault(),"%d:%02d",sec/60,sec%60);}
    private Clip inspectClip(Uri uri)throws Exception{
        if(!"content".equals(uri.getScheme()))throw new IOException("Unsupported video URI");
        VideoCompressionEngine.Source v=VideoCompressionEngine.inspect(this,uri);int fps=0;String mime=getContentResolver().getType(uri);
        android.media.MediaMetadataRetriever reader=new android.media.MediaMetadataRetriever();try{reader.setDataSource(this,uri);if(Build.VERSION.SDK_INT>=23){String rate=reader.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE);if(rate!=null)fps=Math.max(0,Math.round(Float.parseFloat(rate)));}}catch(Exception ignored){}finally{try{reader.release();}catch(Exception ignored){}}
        return new Clip(v,fps,mime==null?"":mime.replace("video/","").toUpperCase(Locale.ROOT));
    }
    private void select(Uri uri){
        if(busy||destroyed)return;
        Clip existing=selected.get(uri.toString());
        if(existing!=null){active=existing;showSettings();return;}
        importVideos(Collections.singletonList(uri));
    }
    private void importVideos(Collection<Uri> uris){
        if(busy||destroyed||uris.isEmpty())return;stopPlayer();cancelThumbs();if(galleryJob!=null){galleryJob.cancel();galleryJob=null;loadingGallery=false;}
        final Set<String> existing=new HashSet<>(selected.keySet());final int room=MAX_BATCH-selected.size();if(room<=0){toast("Maximum 10 videos per batch");return;}
        busy=true;status("Reading selected videos…");final int token=++epoch;
        work=io.submit(()->{List<Clip> added=new ArrayList<>();int failed=0,overflow=0;for(Uri uri:new LinkedHashSet<>(uris)){if(Thread.currentThread().isInterrupted())return;if(uri==null||existing.contains(uri.toString()))continue;if(added.size()>=room){overflow++;continue;}try{added.add(inspectClip(uri));}catch(Exception|OutOfMemoryError e){failed++;}}final int bad=failed,extra=overflow;
            runOnUiThread(()->{if(destroyed||token!=epoch)return;busy=false;restoringDraft=false;for(Clip c:added)selected.put(key(c),c);
                if(!added.isEmpty())active=added.get(0);
                if(selected.containsKey(restoredActive))active=selected.get(restoredActive);restoredActive="";
                if(!deferredVideoPicks.isEmpty()){LinkedHashSet<Uri> next=new LinkedHashSet<>(deferredVideoPicks);deferredVideoPicks.clear();if(selected.size()<MAX_BATCH)importVideos(next);else showSettings();}
                else if(selected.isEmpty())loadGallery();else showSettings();if(bad>0||extra>0)toast((bad>0?bad+" unreadable. ":"")+(extra>0?extra+" beyond batch limit.":""));});});
    }
    private void disposeCompact(){stopPlayer();stopCompressFx();compactReady=false;compactPreview=null;compactQuality.clear();stripMarks.clear();}
    private void stopCompressFx(){if(compressFx!=null){compressFx.dispose();compressFx=null;}}
    private void studioHeader(LinearLayout l){
        LinearLayout h=row();add(h,UiKit.headerIcon(this,"back",tr("Back"),ink,dark,this::onBackPressed),dp(48),dp(48));weight(h,centered("Video Compressor",19,ink,true));compactChange=button("+",blue,card,this::changeVideo);compactChange.setTextSize(25);compactChange.setContentDescription(tr("Add videos"));add(h,compactChange,dp(48),dp(48));UiKit.headerRow(h);add(l,h,-1,-2);gap(l,10);
    }
    private void showSettings(){if(selected.isEmpty()){loadGallery();return;}showStudio(false);}
    private void showStudio(boolean result){
        disposeCompact();phase=result?RESULT:SETTINGS;cancelThumbs();if(active==null||!selected.containsKey(key(active)))active=selected.values().iterator().next();
        LinearLayout l=root();studioHeader(l);LinearLayout b=body(l);
        compactPreview=new FrameLayout(this);compactPreview.setBackground(shape(0xff101820,18));compactPreview.setClipToOutline(true);
        LinearLayout media=col();compactPreview.addView(media,new FrameLayout.LayoutParams(-1,-1));videoFrame=new FrameLayout(this);videoFrame.setBackgroundColor(0xff101820);media.addView(videoFrame,new LinearLayout.LayoutParams(-1,0,1));
        poster=new ImageView(this);poster.setScaleType(ImageView.ScaleType.FIT_CENTER);poster.setContentDescription(tr("Selected video preview"));videoFrame.addView(poster,new FrameLayout.LayoutParams(-1,-1));
        verifiedBadge=centered("✓",22,Color.WHITE,true);verifiedBadge.setBackground(shape(blue,22));FrameLayout.LayoutParams badge=new FrameLayout.LayoutParams(dp(42),dp(42),Gravity.BOTTOM|Gravity.END);badge.setMargins(dp(8),dp(8),dp(12),dp(8));videoFrame.addView(verifiedBadge,badge);verifiedBadge.setVisibility(View.GONE);
        LinearLayout transport=col();transport.setPadding(dp(10),dp(2),dp(10),dp(5));transport.setBackgroundColor(0xff101820);seek=new SeekBar(this);seek.setProgressTintList(ColorStateList.valueOf(Color.WHITE));seek.setThumbTintList(ColorStateList.valueOf(Color.WHITE));seek.setProgressBackgroundTintList(ColorStateList.valueOf(0xff626c76));add(transport,seek,-1,dp(28));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){seeking=true;}public void onStopTrackingTouch(SeekBar s){if(prepared&&player!=null)try{player.seekTo(s.getProgress());}catch(RuntimeException ignored){}seeking=false;}public void onProgressChanged(SeekBar s,int p,boolean user){if(user&&playTime!=null)playTime.setText(clock(p)+" / "+clock(s.getMax()));}});
        LinearLayout controls=row();playTime=text("0:00 / 0:00",11,Color.WHITE,false);weight(controls,playTime);compactPlay=button("▶",Color.WHITE,0xff24313f,this::togglePlayback);compactPlay.setContentDescription(tr("Play video"));add(controls,compactPlay,dp(44),dp(40));gap(controls,4);muteButton=button("♪",Color.WHITE,0xff24313f,()->{if(busy)return;muted=!muted;applyVolume();});muteButton.setContentDescription(tr("Mute video"));add(controls,muteButton,dp(44),dp(40));gap(controls,4);expandButton=button("⤢",Color.WHITE,0xff24313f,this::expandPlayback);expandButton.setContentDescription(tr("Expand video"));add(controls,expandButton,dp(44),dp(40));add(transport,controls,-1,dp(42));add(media,transport,-1,-2);
        Configuration cfg=getResources().getConfiguration();int previewHeight=Math.max(200,Math.min(350,(int)((cfg.screenWidthDp-2*UiKit.gutter(this))*9f/16f)+76));add(b,compactPreview,-1,dp(previewHeight));gap(b,10);
        LinearLayout details=row(),copy=col();compactName=text("",14,ink,true);compactName.setMaxLines(1);compactName.setEllipsize(android.text.TextUtils.TruncateAt.END);add(copy,compactName,-1,-2);gap(copy,4);compactMeta=text("",11,gray,false);add(copy,compactMeta,-1,-2);weight(details,copy);gap(details,6);compactSize=text("",18,ink,true);add(details,compactSize,-2,-2);add(b,details,-1,-2);gap(b,10);
        HorizontalScrollView hs=new HorizontalScrollView(this);hs.setHorizontalScrollBarEnabled(false);LinearLayout strip=row();int n=0;for(Clip c:selected.values()){if(n++>0)gap(strip,7);FrameLayout tile=new FrameLayout(this);tile.setBackground(shape(pale,10));tile.setClipToOutline(true);ImageView im=new ImageView(this);im.setScaleType(ImageView.ScaleType.CENTER_CROP);tile.addView(im,new FrameLayout.LayoutParams(-1,-1));TextView mark=centered("✓",12,Color.WHITE,true);mark.setBackground(shape(blue,10));FrameLayout.LayoutParams mp=new FrameLayout.LayoutParams(dp(21),dp(21),Gravity.TOP|Gravity.END);mp.setMargins(0,dp(3),dp(3),0);tile.addView(mark,mp);stripMarks.put(key(c),mark);tile.setContentDescription(c.source.name+", "+size(c.source.bytes));tile.setFocusable(true);tile.setClickable(true);tile.setOnClickListener(v->{if(!busy){active=c;showActive();}});tile.setOnLongClickListener(v->{if(busy||phase!=SETTINGS)return false;dialog().setTitle(tr("Remove from selection?")).setMessage(c.source.name).setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Remove"),(d,w)->{selected.remove(key(c));active=null;showSettings();}).show();return true;});add(strip,tile,dp(64),dp(64));thumb(im,clipUri(c,result),144);}
        if(!result&&selected.size()<MAX_BATCH){gap(strip,7);TextView plus=button("+",blue,pale,this::changeVideo);plus.setTextSize(25);plus.setContentDescription(tr("Add videos"));add(strip,plus,dp(64),dp(64));}hs.addView(strip,new HorizontalScrollView.LayoutParams(-2,-2));add(b,hs,-1,-2);gap(b,12);
        LinearLayout qualityHeader=row();weight(qualityHeader,text("Output quality",14,ink,true));add(qualityHeader,text("MP4 · H.264",12,gray,false),-2,-2);add(b,qualityHeader,-1,-2);gap(b,6);
        LinearLayout choices=row();VideoCompressionEngine.Preset[] ordered={VideoCompressionEngine.Preset.SMALL,VideoCompressionEngine.Preset.BALANCED,VideoCompressionEngine.Preset.HIGH};for(int k=0;k<ordered.length;k++){VideoCompressionEngine.Preset p=ordered[k];if(k>0)gap(choices,5);String name=p==VideoCompressionEngine.Preset.SMALL?"Small":p==VideoCompressionEngine.Preset.BALANCED?"Balanced":"High";TextView chip=button(p.height+"p\n"+tr(name),ink,card,()->{if(!busy&&phase==SETTINGS){preset=p;bindCompact();}});chip.setTextSize(13);chip.setPadding(dp(4),0,dp(4),0);chip.setTag(p);chip.setContentDescription(tr(p.label)+" · "+p.height+"p");compactQuality.add(chip);chip.setMinHeight(dp(56));chip.setPadding(dp(4),dp(6),dp(4),dp(6));choices.addView(chip,new LinearLayout.LayoutParams(0,-2,1));}add(b,choices,-1,-2);gap(b,9);
        LinearLayout estimate=block(),sizes=row(),left=col(),right=col();add(left,text("Original",12,gray,false),-1,-2);gap(left,4);compactOriginal=text("",23,ink,true);add(left,compactOriginal,-1,-2);weight(sizes,left);add(sizes,text("→",22,gray,false),-2,-2);gap(sizes,8);right.setGravity(Gravity.END);compactOutputLabel=text("Estimated output",12,gray,false);add(right,compactOutputLabel,-2,-2);gap(right,4);compactOutput=text("",23,blue,true);add(right,compactOutput,-2,-2);weight(sizes,right);add(estimate,sizes,-1,-2);gap(estimate,10);
        compactBar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);compactBar.setMax(1000);compactBar.setProgressTintList(ColorStateList.valueOf(blue));compactBar.setIndeterminateTintList(ColorStateList.valueOf(blue));add(estimate,compactBar,-1,dp(5));gap(estimate,7);compactReduction=centered("",13,blue,true);add(estimate,compactReduction,-1,-2);gap(estimate,4);compactHint=centered("",11,gray,false);add(estimate,compactHint,-1,-2);add(b,estimate,-1,-2);
        compactExtras=col();add(b,compactExtras,-1,-2);compactCancel=button("Cancel",blue,card,this::confirmCancel);compactCancel.setVisibility(View.GONE);add(l,compactCancel,-1,dp(44));gap(l,8);compactAction=button("Compress videos",Color.WHITE,blue,this::compactAction);compactAction.setMinHeight(dp(52));add(l,compactAction,-1,-2);foot(l,"Original stays safe · Saved copies use additional space");setContentView(l);compactReady=true;bindCompact();showActive();
    }
    private Uri clipUri(Clip c,boolean result){return result&&c.output!=null?(c.saved!=null?c.saved:Uri.fromFile(c.output.file)):c.source.uri;}
    private void showActive(){
        if(active==null||!compactReady)return;stopPlayer();final Clip c=active;boolean result=phase==RESULT&&c.output!=null;VideoCompressionEngine.Source v=result?c.output.meta:c.source;
        for(Map.Entry<String,TextView> e:stripMarks.entrySet())e.getValue().setVisibility(e.getKey().equals(key(c))?View.VISIBLE:View.GONE);
        compactName.setText(c.source.name);compactMeta.setText(v.width+" × "+v.height+" · "+duration(v.duration)+(c.fps>0&&!result?" · "+c.fps+" FPS":"")+" · "+(result?"MP4":c.format.isEmpty()?tr("Video"):c.format)+(phase==RESULT&&c.output==null?" · "+tr("Not compressed"):""));compactSize.setText(size(v.bytes));verifiedBadge.setVisibility(result?View.VISIBLE:View.GONE);verifiedBadge.setContentDescription(tr("Verified compressed output"));playTime.setText("0:00 / "+clock(v.duration));seek.setMax((int)Math.min(Integer.MAX_VALUE,v.duration));seek.setProgress(0);seek.setEnabled(false);setPlaybackState(false);poster.setImageDrawable(null);poster.setVisibility(View.VISIBLE);loadPoster(clipUri(c,result));
    }
    private void loadPoster(Uri uri){
        if(previewWork!=null)previewWork.cancel(true);posterDecoder.purge();final int token=++previewEpoch;final ImageView view=poster;final int max=adaptivePreviewEdge(960);
        try{previewWork=posterDecoder.submit(()->{Bitmap b=null;android.media.MediaMetadataRetriever reader=new android.media.MediaMetadataRetriever();try{if("file".equals(uri.getScheme()))reader.setDataSource(uri.getPath());else reader.setDataSource(this,uri);if(Build.VERSION.SDK_INT>=27)b=reader.getScaledFrameAtTime(0,android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC,max,max);else if(Build.VERSION.SDK_INT>=29)b=getContentResolver().loadThumbnail(uri,new android.util.Size(max,max),null);}catch(Exception|OutOfMemoryError ignored){}finally{try{reader.release();}catch(Exception ignored){}}final Bitmap bitmap=b;runOnUiThread(()->{if(destroyed||token!=previewEpoch||poster!=view||!view.isAttachedToWindow()){if(bitmap!=null)bitmap.recycle();return;}if(bitmap!=null)view.setImageBitmap(bitmap);});});}catch(RejectedExecutionException ignored){}
    }
    private void applyVolume(){if(preparedMedia!=null)try{preparedMedia.setVolume(muted?0:1,muted?0:1);}catch(RuntimeException ignored){}if(muteButton!=null){muteButton.setText(muted?"×":"♪");muteButton.setContentDescription(tr(muted?"Unmute video":"Mute video"));}}
    private void setPlaybackState(boolean playing){if(compactPlay!=null){compactPlay.setText(playing?"Ⅱ":"▶");compactPlay.setContentDescription(tr(playing?"Pause video":"Play video"));}}
    private void togglePlayback(){
        if(busy||!foreground||active==null||!compactReady)return;if(player!=null){if(!prepared)return;try{if(player.isPlaying())player.pause();else player.start();setPlaybackState(player.isPlaying());}catch(RuntimeException e){stopPlayer();toast("Playback unavailable");}return;}
        final Uri uri=clipUri(active,phase==RESULT);final VideoView v=new VideoView(this);player=v;prepared=false;FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER);videoFrame.addView(v,0,p);poster.setVisibility(View.GONE);verifiedBadge.setVisibility(View.GONE);
        v.setOnPreparedListener(mp->{if(destroyed||player!=v||busy||!foreground){v.stopPlayback();return;}prepared=true;preparedMedia=mp;applyVolume();seek.setEnabled(true);seek.setMax(Math.max(1,v.getDuration()));v.start();setPlaybackState(true);handler.removeCallbacks(playbackTick);handler.post(playbackTick);});
        v.setOnCompletionListener(mp->{if(player==v)setPlaybackState(false);});v.setOnErrorListener((mp,a,b)->{if(player==v){stopPlayer();toast("Playback unavailable on this device");}return true;});
        try{if("file".equals(uri.getScheme()))v.setVideoPath(uri.getPath());else v.setVideoURI(uri);}catch(RuntimeException e){stopPlayer();toast("Playback unavailable");}
    }
    private void expandPlayback(){
        if(busy||!foreground||active==null)return;Uri uri=clipUri(active,phase==RESULT);stopPlayer();LinearLayout box=col();box.setPadding(dp(8),dp(8),dp(8),dp(8));VideoView v=new VideoView(this);expandedPlayer=v;add(box,v,-1,dp(Math.max(160,Math.min(440,getResources().getConfiguration().screenHeightDp-160))));MediaController controller=new MediaController(this);controller.setAnchorView(v);v.setMediaController(controller);
        Dialog d=dialog().setTitle(active.source.name).setView(box).setPositiveButton(tr("Done"),null).create();previewDialog=d;d.setOnDismissListener(dialog->{v.stopPlayback();if(expandedPlayer==v)expandedPlayer=null;if(previewDialog==d)previewDialog=null;});d.show();v.setOnPreparedListener(mp->{if(expandedPlayer==v&&foreground&&!destroyed){mp.setVolume(muted?0:1,muted?0:1);v.start();}else v.stopPlayback();});v.setOnErrorListener((mp,a,b)->{toast("Playback unavailable");return true;});try{if("file".equals(uri.getScheme()))v.setVideoPath(uri.getPath());else v.setVideoURI(uri);}catch(RuntimeException e){d.dismiss();toast("Playback unavailable");}
    }
    private void stopPlayer(){
        handler.removeCallbacks(playbackTick);prepared=false;preparedMedia=null;seeking=false;
        if(previewDialog!=null){Dialog d=previewDialog;previewDialog=null;d.dismiss();}if(expandedPlayer!=null){expandedPlayer.stopPlayback();expandedPlayer=null;}
        if(player!=null){VideoView v=player;player=null;v.stopPlayback();if(v.getParent() instanceof ViewGroup)((ViewGroup)v.getParent()).removeView(v);}if(poster!=null)poster.setVisibility(View.VISIBLE);if(seek!=null)seek.setEnabled(false);if(compactPlay!=null)setPlaybackState(false);if(verifiedBadge!=null)verifiedBadge.setVisibility(phase==RESULT&&active!=null&&active.output!=null?View.VISIBLE:View.GONE);
    }
    private void changeVideo(){
        if(busy)return;Runnable go=()->{if(phase==RESULT)clearOutputs();loadGallery(true);};
        if(phase==RESULT&&unsavedCount()>0)dialog().setTitle(tr("Discard unsaved copies?")).setMessage(tr("Originals and saved copies stay unchanged.")).setNegativeButton(tr("Stay"),null).setPositiveButton(tr("Discard"),(d,w)->go.run()).show();else go.run();
    }
    private void compactAction(){if(busy)return;if(phase==SETTINGS)startCompression();else if(phase==RESULT){if(unsavedCount()>0)save();else if(outputCount()==0){clearOutputs();showSettings();}else{clearOutputs();selected.clear();active=null;loadGallery();}}}
    private void bindCompact(){
        if(!compactReady||active==null)return;boolean result=phase==RESULT;long before=originalBytes(result),after=outputBytes(result);
        compactOriginal.setText(result&&outputCount()==0?"—":size(before));compactOutputLabel.setText(tr(result?"Actual output":"Estimated output"));compactOutput.setText(result&&outputCount()==0?"—":(result?"":"~")+size(after));compactBar.setIndeterminate(false);compactBar.setProgress((int)Math.min(1000,1000d*after/Math.max(1,Math.max(before,after))));
        compactReduction.setText(result&&outputCount()==0?tr("No verified output"):after<before?Math.round(100d*(before-after)/Math.max(1,before))+"% "+tr(result?"smaller":"estimated smaller"):tr(result?"Output not smaller":"May not reduce file size"));compactReduction.setTextColor(after<before?blue:gray);
        compactHint.setText(tr(result?unsavedCount()>0?"Verified output · Not saved yet":outputCount()>0?"Saved copies verified":"Originals kept":"Estimate only · actual size varies"));
        for(TextView chip:compactQuality){boolean chosen=chip.getTag()==preset;chip.setBackground(UiKit.ripple(this,chosen?UiPolish.CTA_BLUE:card,12,dark));chip.setTextColor(chosen?Color.WHITE:ink);chip.setSelected(chosen);chip.setEnabled(!result&&!busy);}
        compactChange.setEnabled(!busy);compactPlay.setEnabled(!busy);muteButton.setEnabled(!busy);expandButton.setEnabled(!busy);compactCancel.setVisibility(View.GONE);compactAction.setEnabled(!busy&&!legacyFolderPending);compactAction.setAlpha(busy?.65f:1f);compactAction.setText(tr(!result?"Compress videos":unsavedCount()>0?"Save videos":outputCount()==0?"Try again":"Compress more"));
        compactExtras.setVisibility(View.VISIBLE);compactExtras.removeAllViews();if(result){gap(compactExtras,6);add(compactExtras,text(outputCount()+" / "+selected.size()+" "+tr("compressed")+" · "+savedCount()+" "+tr("saved"),12,gray,false),-1,-2);List<String> failures=new ArrayList<>();for(Clip c:selected.values())if(!c.failure.isEmpty())failures.add(c.source.name+" — "+c.failure);if(!failures.isEmpty()){gap(compactExtras,5);add(compactExtras,button(failures.size()+" "+tr("failed · Details"),red,card,()->dialog().setTitle(tr("Compression failures")).setItems(failures.toArray(new String[0]),null).setPositiveButton(tr("Done"),null).show()),-1,dp(44));}if(savedCount()>0){gap(compactExtras,5);add(compactExtras,button("Share saved videos",blue,card,this::share),-1,dp(44));}}
    }
    private void compressionProgress(int value,boolean verifying){
        if(!compactReady)return;compactAction.setEnabled(false);compactAction.setAlpha(.75f);String item=(Math.min(batchIndex+1,batch.size()))+" / "+batch.size();
        compactAction.setText(tr(verifying?"Checking video…":"Compressing…")+" "+item+(value>=0&&!verifying?" · "+value+"%":""));compactOutputLabel.setText(tr(verifying?"Verifying":"Compressing"));compactOutput.setText("—");compactBar.setIndeterminate(value<0||verifying);if(value>=0&&!verifying)compactBar.setProgress((int)(1000d*(processed+value/100d)/Math.max(1,batch.size())));
        compactReduction.setText(tr(verifying?"Verifying output":"Processing on your device"));compactReduction.setTextColor(blue);compactHint.setText(processed+" / "+batch.size()+" "+tr("videos processed")+" · "+tr("Originals stay safe"));compactChange.setEnabled(false);compactPlay.setEnabled(false);muteButton.setEnabled(false);expandButton.setEnabled(false);seek.setEnabled(false);for(TextView chip:compactQuality)chip.setEnabled(false);compactCancel.setVisibility(View.VISIBLE);compactCancel.setEnabled(true);
    }
    private void startCompression(){
        if(busy||destroyed||!foreground||!compactReady||phase!=SETTINGS||selected.isEmpty()||selected.size()>MAX_BATCH)return;cancelThumbs();clearOutputs();stopPlayer();
        long estimate=outputBytes(false),available=new StatFs(getCacheDir().getAbsolutePath()).getAvailableBytes();if(!PreviewWork.storageBudget(available,estimate,32L*1024*1024)){dialog().setTitle(tr("Not enough free space")).setMessage(tr("Free up storage or choose a smaller preset. Originals stay safe.")).setPositiveButton(tr("Done"),null).show();return;}
        batch.clear();batch.addAll(selected.values());batchIndex=processed=0;busy=true;phase=ENCODING;final int token=++epoch;compressionProgress(-1,false);
        FrameLayout content=findViewById(android.R.id.content);if(content!=null){compressFx=new PrismCompressOverlay(this,compactPreview);content.addView(compressFx,new FrameLayout.LayoutParams(-1,-1));compressFx.start();}encodeNext(token,preset);
    }
    private void encodeNext(int token,VideoCompressionEngine.Preset chosen){
        if(destroyed||token!=epoch||!busy)return;if(batchIndex>=batch.size()){finishCompression(token);return;}
        Clip c=batch.get(batchIndex);active=c;showActive();compressionProgress(-1,false);long available=new StatFs(getCacheDir().getAbsolutePath()).getAvailableBytes();if(!PreviewWork.storageBudget(available,chosen.estimate(c.source),16L*1024*1024)){c.failure=tr("Not enough free space");processed++;batchIndex++;handler.post(()->encodeNext(token,chosen));return;}
        final File target=new File(getCacheDir(),"clenova-compress-"+UUID.randomUUID()+".mp4");temp=target;final int serial=++exportSerial;
        compactAction.setText(tr("Checking source…")+" "+(batchIndex+1)+" / "+batch.size());
        work=io.submit(()->{try{
            byte[] inputHash=VideoCompressionEngine.sourceDigest(this,c.source);
            runOnUiThread(()->{if(destroyed||token!=epoch||serial!=exportSerial||temp!=target)return;launchEncoder(c,target,token,serial,chosen,inputHash);});
        }catch(Exception|OutOfMemoryError e){runOnUiThread(()->{if(!destroyed&&token==epoch&&temp==target)failClip(c,target,token,chosen,"Source changed or could not be read");});}});
    }
    private void launchEncoder(Clip c,File target,int token,int serial,VideoCompressionEngine.Preset chosen,byte[] inputHash){
        encoding=true;compressionProgress(-1,false);
        try{transformer=VideoCompressionEngine.transformer(this,c.source,chosen,new Transformer.Listener(){
            @Override public void onCompleted(Composition composition,ExportResult result){if(destroyed||token!=epoch||serial!=exportSerial||!encoding||temp!=target)return;encoding=false;transformer=null;handler.removeCallbacks(progressTick);compressionProgress(-1,true);work=io.submit(()->{try{VideoCompressionEngine.Output verified=VideoCompressionEngine.validate(VideoCompressorActivity.this,c.source,target,chosen,inputHash);runOnUiThread(()->{if(destroyed||token!=epoch||serial!=exportSerial||temp!=target){target.delete();return;}c.output=verified;temp=null;processed++;batchIndex++;handler.post(()->encodeNext(token,chosen));});}catch(Exception|OutOfMemoryError e){runOnUiThread(()->{if(destroyed||token!=epoch){target.delete();return;}failClip(c,target,token,chosen,"Output could not be verified");});}});}
            @Override public void onError(Composition composition,ExportResult result,ExportException e){if(!destroyed&&token==epoch&&serial==exportSerial&&encoding&&temp==target)failClip(c,target,token,chosen,"Video could not be compressed");}
        });transformer.start(VideoCompressionEngine.edited(c.source,chosen),target.getAbsolutePath());handler.post(progressTick);}catch(Exception|OutOfMemoryError e){failClip(c,target,token,chosen,"Could not start compression");}
    }
    private boolean encoderDiskSafe(){try{return VideoOutputPolicy.diskSafe(new StatFs(getCacheDir().getAbsolutePath()).getAvailableBytes());}catch(RuntimeException e){return false;}}
    private void failClip(Clip c,File target,int token,VideoCompressionEngine.Preset chosen,String message){if(destroyed||token!=epoch||temp!=target)return;exportSerial++;encoding=false;handler.removeCallbacks(progressTick);Transformer previous=transformer;transformer=null;temp=null;if(previous!=null)try{previous.cancel();}catch(RuntimeException ignored){}target.delete();c.failure=tr(message);processed++;batchIndex++;handler.post(()->encodeNext(token,chosen));}
    private void finishCompression(int token){
        compactCancel.setEnabled(false);Runnable done=()->{if(destroyed||token!=epoch)return;stopCompressFx();busy=false;phase=RESULT;for(Clip c:selected.values())if(c.output!=null){active=c;break;}bindCompact();showActive();toast(outputCount()==0?"No videos compressed":outputCount()==selected.size()?"Compression complete":"Compression partially complete");};if(compressFx!=null&&outputCount()>0&&foreground)compressFx.finish(done);else done.run();
    }
    private void confirmCancel(){if(!busy||phase!=ENCODING)return;dialog().setTitle(tr("Cancel compression?")).setMessage(tr("Unsaved copies will be discarded. Originals stay unchanged.")).setNegativeButton(tr("Continue"),null).setPositiveButton(tr("Cancel compression"),(d,w)->{if(phase==ENCODING&&busy){cancelCompression();phase=SETTINGS;bindCompact();showActive();}}).show();}
    private void cancelCompression(){epoch++;exportSerial++;handler.removeCallbacks(progressTick);stopCompressFx();if(transformer!=null){try{transformer.cancel();}catch(RuntimeException ignored){}transformer=null;}if(work!=null)work.cancel(true);busy=false;encoding=false;clearOutputs();}
    private void clearOutputs(){stopPlayer();if(temp!=null){temp.delete();temp=null;}for(Clip c:selected.values()){if(c.output!=null)c.output.file.delete();c.output=null;c.saved=null;c.failure="";}batch.clear();batchIndex=processed=0;}
    private void save(){if(busy||legacyFolderPending||unsavedCount()==0)return;if(Build.VERSION.SDK_INT>=29){saveTo(null);return;}Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);try{legacyFolderPending=true;compactAction.setEnabled(false);startActivityForResult(i,SAVE);}catch(ActivityNotFoundException|SecurityException e){legacyFolderPending=false;bindCompact();toast("No save folder available");}}
    private Uri saveInFolder(Clip c,Uri tree)throws Exception{
        VideoCompressionEngine.verifyTemporary(c.output);Uri parent=android.provider.DocumentsContract.buildDocumentUriUsingTree(tree,android.provider.DocumentsContract.getTreeDocumentId(tree));Uri dest=android.provider.DocumentsContract.createDocument(getContentResolver(),parent,"video/mp4",VideoCompressionEngine.filename(c.source));boolean created=false,verified=false;try{VideoCompressionEngine.verifyNewDestination(this,c.source.uri,dest);created=true;VideoCompressionEngine.copy(this,c.output,dest);verified=true;return dest;}finally{if(created&&!verified&&dest!=null)try{android.provider.DocumentsContract.deleteDocument(getContentResolver(),dest);}catch(Exception ignored){}}
    }
    private void saveTo(Uri tree){
        if(busy||destroyed||phase!=RESULT||unsavedCount()==0)return;stopPlayer();List<Clip> pending=new ArrayList<>();for(Clip c:selected.values())if(c.output!=null&&c.saved==null)pending.add(c);busy=true;final int token=++epoch;compactAction.setEnabled(false);compactChange.setEnabled(false);compactPlay.setEnabled(false);muteButton.setEnabled(false);expandButton.setEnabled(false);compactExtras.setVisibility(View.GONE);compactBar.setIndeterminate(true);compactAction.setText(tr("Saving videos…"));
        work=io.submit(()->{int ok=0,bad=0;long before=0,after=0;Map<String,Uri> copies=new LinkedHashMap<>();for(Clip c:pending){if(Thread.currentThread().isInterrupted())break;try{Uri uri=tree==null?VideoCompressionEngine.saveGallery(this,c.output,VideoCompressionEngine.filename(c.source)):saveInFolder(c,tree);copies.put(key(c),uri);ok++;before+=c.source.bytes;after+=c.output.meta.bytes;}catch(Exception|OutOfMemoryError e){bad++;}final int count=ok+bad;runOnUiThread(()->{if(!destroyed&&token==epoch){compactAction.setText(tr("Saving videos…")+" "+count+" / "+pending.size());compactBar.setIndeterminate(false);compactBar.setProgress((int)(1000L*count/pending.size()));}});}
            boolean logged=ok==0||history.add(null,"compression","Videos compressed","Saved "+ok+" copies · "+size(before)+" → "+size(after),0,ok,false);final int success=ok,failed=bad;runOnUiThread(()->{if(destroyed||token!=epoch)return;for(Clip c:pending)if(copies.containsKey(key(c)))c.saved=copies.get(key(c));verifiedSessionCopies=AgentActionReceipt.add(verifiedSessionCopies,success);publishAgentReceipt();busy=false;phase=RESULT;bindCompact();showActive();toast(success+" "+tr("saved")+(failed>0?" · "+failed+" "+tr("not saved"):"")+(!logged?" · "+tr("History unavailable"):""));});});
    }
    private void share(){if(busy)return;ArrayList<Uri> uris=new ArrayList<>();for(Clip c:selected.values())if(c.saved!=null)uris.add(c.saved);if(uris.isEmpty())return;Intent i=new Intent(uris.size()==1?Intent.ACTION_SEND:Intent.ACTION_SEND_MULTIPLE);i.setType("video/mp4");if(uris.size()==1)i.putExtra(Intent.EXTRA_STREAM,uris.get(0));else i.putParcelableArrayListExtra(Intent.EXTRA_STREAM,uris);ClipData clip=ClipData.newRawUri("Compressed video",uris.get(0));for(int n=1;n<uris.size();n++)clip.addItem(new ClipData.Item(uris.get(n)));i.setClipData(clip);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);try{startActivity(Intent.createChooser(i,tr("Share compressed videos")));}catch(ActivityNotFoundException e){toast("No sharing app available");}}
    private void showHistory(){
        if(busy)return;disposeCompact();phase=HISTORY;cancelThumbs();LinearLayout l=root();header(l,"Compression history",false);LinearLayout b=body(l);int count=0;
        for(ActivityHistory.Entry entry:history.entries())if("compression".equals(entry.category)){LinearLayout r=block();add(r,text(entry.title,16,ink,true),-1,-2);gap(r,6);add(r,text(entry.detail,13,gray,false),-1,-2);gap(r,5);add(r,text(android.text.format.DateFormat.getMediumDateFormat(this).format(new Date(entry.timestamp)),12,gray,false),-1,-2);add(b,r,-1,-2);gap(b,10);count++;}
        if(count==0){LinearLayout empty=block();add(empty,centered("No compressed videos yet",18,ink,true),-1,-2);gap(empty,8);add(empty,centered("Saved copies will appear in your history.",13,gray,false),-1,-2);add(b,empty,-1,-2);}foot(l,"History records saved copies, not reclaimed storage.");setContentView(l);
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==ACCESS){accessReturned();return;}
        if(request==PICK){picking=false;if(result==RESULT_OK&&data!=null){LinkedHashSet<Uri> uris=new LinkedHashSet<>();if(data.getData()!=null)uris.add(data.getData());ClipData clips=data.getClipData();if(clips!=null)for(int i=0;i<clips.getItemCount()&&uris.size()<MAX_BATCH*2;i++){Uri uri=clips.getItemAt(i).getUri();if(uri!=null)uris.add(uri);}refreshGallery=false;if(!uris.isEmpty()){if(restoringDraft)deferredVideoPicks.addAll(uris);else importVideos(uris);return;}}if(!restoringDraft){if(selected.isEmpty())loadGallery();else showSettings();}return;}
        if(request==SAVE){
            boolean expected=legacyFolderPending;legacyFolderPending=false;
            if(expected&&phase==RESULT){
                if(result==RESULT_OK&&data!=null&&data.getData()!=null)saveTo(data.getData());
                else bindCompact();
            }
            return;
        }
        if(request==TRASH&&trashPending&&!trashVerifying)verifyTrashResult(result==RESULT_OK);
    }
    private void verifyTrashResult(boolean approved){
        if(trashVerifying)return;trashPending=false;trashVerifying=true;trashApproved=approved;busy=true;status("Checking cleanup result…");
        CleanupReceipt.verifyAsync(this,cleanupReceipt,approved,verified->{if(destroyed)return;cleanupReceipt=null;trashVerifying=false;trashApproved=false;busy=false;toast(verified.detail()+(verified.logged?"":" History could not be saved."));loadGallery();});
    }
    @Override public void onBackPressed(){
        if(trashPending||picking||legacyFolderPending)return;if(busy){if(phase==ENCODING)confirmCancel();else toast("Current operation is finishing");return;}
        if(phase==HISTORY){showGallery();return;}if(phase==SETTINGS){stopPlayer();loadGallery(true);return;}
        if(phase==RESULT){Runnable leave=()->{clearOutputs();showSettings();};if(unsavedCount()>0)dialog().setTitle(tr("Discard unsaved copies?")).setMessage(tr("Originals and saved copies stay unchanged.")).setNegativeButton(tr("Stay"),null).setPositiveButton(tr("Discard"),(d,w)->leave.run()).show();else{clearOutputs();selected.clear();active=null;loadGallery();}return;}
        if(!selected.isEmpty()){dialog().setTitle(tr("Leave video compressor?")).setMessage(tr("Your selected videos will be cleared. Original files remain safe.")).setNegativeButton(tr("Stay"),null).setPositiveButton(tr("Leave"),(d,w)->finish()).show();return;}finish();
    }
    @Override protected void onResume(){super.onResume();foreground=true;if((refreshGallery||!AccessDecision.sameScope(galleryAccess,ToolAccess.mediaMask(this),ToolAccess.VIDEOS))&&!picking&&!accessPending&&!busy&&!trashPending&&phase==GALLERY&&!loadingGallery){refreshGallery=false;loadGallery();}}
    @Override protected void onPause(){foreground=false;stopPlayer();super.onPause();}
    @Override protected void onStop(){super.onStop();if(phase==ENCODING&&busy&&isFinishing())cancelCompression();if(phase==GALLERY&&!busy&&!accessPending&&!trashPending&&!picking){cancelThumbs();if(galleryJob!=null){galleryJob.cancel();galleryJob=null;}epoch++;loadingGallery=false;videos.clear();galleryVersions.clear();refreshGallery=true;}}
    private int adaptivePreviewEdge(int requested){Runtime heap=Runtime.getRuntime();return PreviewWork.adaptiveEdge(requested,heap.maxMemory(),PreviewWork.remainingHeap(heap.maxMemory(),heap.totalMemory(),heap.freeMemory()));}
    @Override public void onTrimMemory(int level){super.onTrimMemory(level);if(level>=android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN&&!foreground){galleryThumbSignal.cancel();PreviewWork.clear(thumbs);thumbnailJobs.removeIf(Future::isDone);}}
    @Override protected void onDestroy(){destroyed=true;epoch++;disposeCompact();cancelThumbs();handler.removeCallbacksAndMessages(null);if(galleryJob!=null)galleryJob.cancel();if(transformer!=null)try{transformer.cancel();}catch(RuntimeException ignored){}if(work!=null)work.cancel(true);io.shutdownNow();thumbs.shutdownNow();posterDecoder.shutdownNow();if(!rotationOwnsOutputs)clearOutputs();super.onDestroy();}
}
