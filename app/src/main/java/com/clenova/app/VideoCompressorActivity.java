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
    private static final int ACCESS=211, PICK=212, SAVE=213, TRASH=214, PAGE=24;
    private static final int GALLERY=0, SETTINGS=1, ENCODING=2, RESULT=3, HISTORY=4;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private final java.util.concurrent.ThreadPoolExecutor thumbs=PreviewWork.pool(1);
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final List<SmartMediaScan.Item> videos=new ArrayList<>();
    private final List<Future<?>> thumbnailJobs=new ArrayList<>();
    private final Map<String,String> galleryVersions=new HashMap<>();
    private AppPreferences prefs;private ActivityHistory history;private CleanupReceipt cleanupReceipt;
    private int verifiedSessionCopies;
    private int bg,card,ink,gray,blue,pale,green,red,phase=GALLERY,page,sort,epoch,thumbEpoch;
    private boolean dark,busy,limited,encoding,destroyed,foreground,trashPending,sourceRemoved,loadingGallery,accessPending,refreshGallery;
    private String error="",sourceVersion="";
    private SmartMediaScan galleryJob;
    private SmartMediaScan.Item original;
    private VideoCompressionEngine.Source source;
    private VideoCompressionEngine.Preset preset=VideoCompressionEngine.Preset.BALANCED;
    private VideoCompressionEngine.Output output;
    private Uri saved;
    private boolean savedLocal, outputReviewed;
    private File temp;
    private Transformer transformer;
    private Future<?> work;
    private FrameLayout compactPreview;
    private FluidCompressOverlay compressFx;
    private TextView compactOriginal,compactOutput,compactOutputLabel,compactReduction,compactHint,compactAction,compactChange,compactPlay,compactCancel,compactMeta;
    private ProgressBar compactBar;
    private LinearLayout compactExtras;
    private final List<TextView> compactQuality=new ArrayList<>();
    private boolean compactReady;
    private Dialog previewDialog;
    private VideoView player;
    private final ProgressHolder progressHolder=new ProgressHolder();
    private final Runnable progressTick=new Runnable(){public void run(){
        if(!encoding||transformer==null||destroyed)return;
        int value=transformer.getProgress(progressHolder)==Transformer.PROGRESS_STATE_AVAILABLE?Math.max(0,Math.min(99,progressHolder.progress)):-1;
        compressionProgress(value,false);
        handler.postDelayed(this,250);
    }};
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
        if(trashPending){status("Waiting for Android approval");return;}
        loadGallery();if(state!=null&&state.getBoolean("unsaved_work"))toast("Unsaved compression session reset. Original video and saved copies are safe.");
    }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt(AgentActionReceipt.SAVED_COPIES,verifiedSessionCopies);b.putBoolean("trash_pending",trashPending);b.putBoolean("unsaved_work",phase==ENCODING||phase==RESULT&&saved==null);if(cleanupReceipt!=null)b.putBundle("cleanup_receipt",cleanupReceipt.save());}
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
        add(root,h,-1,dp(UiPolish.HEADER_HEIGHT));gap(root,12);
    }
    private void foot(LinearLayout l,String s){gap(l,9);add(l,centered(s,11,gray,false),-1,-2);}
    private void primary(LinearLayout l,String title,Runnable action){gap(l,10);add(l,button(title,0xffffffff,blue,action),-1,dp(52));}
    private void rule(LinearLayout l){View line=new View(this);line.setBackgroundColor(UiPolish.palette(dark).divider);add(l,line,-1,dp(1));}
    private int theme(){return dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert;}
    private AlertDialog.Builder dialog(){return new AlertDialog.Builder(this,theme());}
    private void toast(String s){Toast.makeText(this,tr(s),Toast.LENGTH_SHORT).show();}
    private String size(long bytes){if(bytes<0)return "Unknown";return bytes>=1073741824L?String.format(Locale.getDefault(),"%.2f GB",bytes/1073741824d):bytes>=1048576?String.format(Locale.getDefault(),"%.1f MB",bytes/1048576d):String.format(Locale.getDefault(),"%.0f KB",bytes/1024d);}
    private String duration(long ms){if(ms<=0)return "Unknown duration";long s=ms/1000;return s>=3600?String.format(Locale.getDefault(),"%d:%02d:%02d",s/3600,s/60%60,s%60):String.format(Locale.getDefault(),"%02d:%02d",s/60,s%60);}
    private void status(String message){LinearLayout l=root();header(l,"Video Compressor",false);LinearLayout b=col();b.setGravity(Gravity.CENTER);ProgressBar p=new ProgressBar(this);add(b,p,dp(44),dp(44));gap(b,16);add(b,centered(message,15,gray,false),-1,-2);l.addView(b,new LinearLayout.LayoutParams(-1,0,1));setContentView(l);}
    private void cancelThumbs(){thumbEpoch++;for(Future<?> f:thumbnailJobs)f.cancel(true);thumbnailJobs.clear();thumbs.purge();}
    private void thumb(ImageView view,Uri uri,int requested){
        final int max=PreviewWork.previewEdge(requested,Runtime.getRuntime().maxMemory());
        final int token=thumbEpoch;
        thumbnailJobs.add(thumbs.submit(()->{Bitmap b=null;try{if(Build.VERSION.SDK_INT>=29)b=getContentResolver().loadThumbnail(uri,new android.util.Size(max,max),null);else b=VideoCompressionEngine.thumb(this,uri,max).bitmap;}catch(Exception|OutOfMemoryError ignored){}
            final Bitmap result=b;runOnUiThread(()->{if(destroyed||token!=thumbEpoch||!view.isAttachedToWindow()){if(result!=null)result.recycle();return;}if(result!=null)view.setImageBitmap(result);});}));
    }
    private void loadGallery(){
        if(destroyed||busy)return;epoch++;cancelThumbs();if(galleryJob!=null)galleryJob.cancel();videos.clear();galleryVersions.clear();page=0;phase=GALLERY;error="";
        if(!SmartMediaScan.hasVideoAccess(this)){limited=false;loadingGallery=false;showGallery();return;}
        loadingGallery=true;showGallery();final int token=++epoch,access=ToolAccess.mediaMask(this);galleryJob=new SmartMediaScan(this,prefs,new ProtectedFiles(this),new ProtectedFolders(this));final SmartMediaScan scan=galleryJob;
        work=io.submit(()->{try{
            Map<String,String> versions=new HashMap<>();if(Build.VERSION.SDK_INT>=30)for(String volume:MediaStore.getExternalVolumeNames(this))try{versions.put(volume,MediaStore.getVersion(this,volume));}catch(RuntimeException ignored){}
            SmartMediaScan.Gallery result=scan.videoGallery();
            if(Build.VERSION.SDK_INT>=30)for(String volume:new ArrayList<>(versions.keySet()))if(!versions.get(volume).equals(MediaStore.getVersion(this,volume)))versions.remove(volume);
            runOnUiThread(()->{if(destroyed||token!=epoch)return;galleryJob=null;loadingGallery=false;if(!AccessDecision.sameScope(access,ToolAccess.mediaMask(this),ToolAccess.VIDEOS)||!SmartMediaScan.hasVideoAccess(this)){loadGallery();return;}videos.addAll(result.items);galleryVersions.putAll(versions);limited=result.partial;sortVideos();if(phase==GALLERY)showGallery();});
        }catch(Exception e){runOnUiThread(()->{if(destroyed||token!=epoch)return;galleryJob=null;loadingGallery=false;error="Could not load videos. Browse files or refresh.";if(phase==GALLERY)showGallery();});}});
    }
    private void sortVideos(){Comparator<SmartMediaScan.Item> comparator=sort==0?Comparator.comparingLong((SmartMediaScan.Item i)->i.bytes).reversed():sort==1?Comparator.comparingLong((SmartMediaScan.Item i)->i.modified).reversed():Comparator.comparingLong((SmartMediaScan.Item i)->i.duration).reversed();videos.sort(comparator.thenComparing(i->i.uri.toString()));}
    private void requestAccess(){
        if(accessPending||busy)return;boolean reselect=ToolAccess.canReselect(this,ToolAccess.VIDEOS);if(ToolAccess.has(this,ToolAccess.VIDEOS)&&!reselect){loadGallery();return;}
        accessPending=true;if(!(reselect?ToolAccess.launchReselection(this,ToolAccess.VIDEOS,ACCESS):ToolAccess.launch(this,ToolAccess.VIDEOS,ACCESS))){accessPending=false;toast("Could not open access settings");}
    }
    private void accessReturned(){accessPending=false;refreshGallery=false;loadGallery();if(!ToolAccess.has(this,ToolAccess.VIDEOS))toast("Access not granted. Browse files instead.");}
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){super.onRequestPermissionsResult(code,permissions,results);if(code==ACCESS)accessReturned();}
    private void browse(){if(busy)return;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("video/*");i.addCategory(Intent.CATEGORY_OPENABLE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);try{startActivityForResult(i,PICK);}catch(ActivityNotFoundException e){toast("No file picker available");}}
    private void showGallery(){
        if(destroyed)return;disposeCompact();phase=GALLERY;cancelThumbs();LinearLayout l=root();header(l,"Video Compressor",true);LinearLayout b=body(l);
        add(b,text("Save more space.",28,ink,true),-1,-2);gap(b,5);add(b,text("Smaller videos. Same memories.",13,gray,false),-1,-2);gap(b,22);
        LinearLayout section=row();weight(section,text("Your videos",19,ink,true));TextView sorting=button(new String[]{"Largest first","Newest first","Longest first"}[sort]+" ▾",blue,card,()->dialog().setTitle("Sort videos").setSingleChoiceItems(new String[]{"Largest first","Newest first","Longest first"},sort,(d,w)->{sort=w;page=0;sortVideos();d.dismiss();showGallery();}).setNegativeButton("Cancel",null).show());add(section,sorting,-2,dp(40));add(b,section,-1,-2);gap(b,10);
        if(!SmartMediaScan.hasVideoAccess(this)){LinearLayout notice=block();add(notice,text("Allow video access",17,ink,true),-1,-2);gap(notice,7);add(notice,text("Choose from your gallery or browse a single file without gallery access.",13,gray,false),-1,-2);primary(notice,ToolAccess.settingsNeeded(this,ToolAccess.VIDEOS)?"Open Android settings":"Allow video access",this::requestAccess);add(b,notice,-1,-2);}
        else if(loadingGallery){LinearLayout c=block();add(c,centered("Loading your videos…",15,gray,false),-1,dp(100));add(b,c,-1,-2);}
        else if(videos.isEmpty()){LinearLayout c=block();add(c,centered(error.isEmpty()?"No accessible videos":error,15,gray,false),-1,dp(75));add(c,button("Refresh gallery",blue,pale,this::loadGallery),-1,dp(44));add(b,c,-1,-2);}
        else{
            if(limited){add(b,text("Limited video access or gallery coverage",12,gray,false),-1,-2);gap(b,8);if(ToolAccess.canReselect(this,ToolAccess.VIDEOS)){add(b,button("Manage video access",blue,pale,this::requestAccess),-1,dp(42));gap(b,8);}}
            LinearLayout list=block();list.setPadding(dp(12),dp(4),dp(12),dp(4));int start=page*PAGE,end=Math.min(videos.size(),start+PAGE);
            for(int n=start;n<end;n++){SmartMediaScan.Item item=videos.get(n);if(n>start)rule(list);LinearLayout line=row();line.setPadding(0,dp(10),0,dp(10));
                ImageView image=new ImageView(this);image.setBackground(shape(pale,12));image.setClipToOutline(true);image.setScaleType(ImageView.ScaleType.CENTER_CROP);image.setContentDescription(null);add(line,image,dp(86),dp(65));gap(line,12);
                LinearLayout info=col();TextView name=text(item.name,14,ink,true);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);add(info,name,-1,-2);gap(info,5);add(info,text((item.height>0?item.height+"p · ":"")+duration(item.duration),12,gray,false),-1,-2);gap(info,4);add(info,text(size(item.bytes),14,blue,true),-1,-2);weight(line,info);gap(line,8);add(line,text("›",23,gray,false),-2,-2);
                line.setFocusable(true);line.setClickable(true);line.setOnClickListener(v->select(item.uri,item));add(list,line,-1,-2);thumb(image,item.uri,240);
            }add(b,list,-1,-2);
            if(videos.size()>PAGE){gap(b,12);LinearLayout pages=row();TextView prev=button("Previous",blue,card,()->{if(page>0){page--;showGallery();}});prev.setEnabled(page>0);add(pages,prev,-2,dp(44));weight(pages,centered((page+1)+" / "+((videos.size()+PAGE-1)/PAGE),13,gray,false));TextView next=button("Next",blue,card,()->{if((page+1)*PAGE<videos.size()){page++;showGallery();}});next.setEnabled((page+1)*PAGE<videos.size());add(pages,next,-2,dp(44));add(b,pages,-1,-2);}
            gap(b,10);add(b,button("Refresh gallery",blue,card,this::loadGallery),-1,dp(44));
        }
        gap(l,8);add(l,button("Browse files",blue,pale,this::browse),-1,dp(50));foot(l,"Processed privately on your device.");setContentView(l);
    }
    private void select(Uri uri,SmartMediaScan.Item item){
        if(busy||destroyed)return;cancelThumbs();if(galleryJob!=null){galleryJob.cancel();galleryJob=null;loadingGallery=false;}
        clearOutput();source=null;original=item;sourceVersion=item==null||item.volume==null?"":galleryVersions.getOrDefault(item.volume,"");preset=VideoCompressionEngine.Preset.BALANCED;busy=true;status("Reading video…");final int token=++epoch;
        work=io.submit(()->{try{VideoCompressionEngine.Source value=VideoCompressionEngine.inspect(this,uri);
            runOnUiThread(()->{if(destroyed||token!=epoch)return;busy=false;source=value;showSettings();});
        }catch(Exception e){runOnUiThread(()->{if(destroyed||token!=epoch)return;busy=false;source=null;toast("Unable to read this video. Choose another file.");loadGallery();});}});
    }
    private void disposeCompact(){
        stopCompressFx();compactReady=false;compactPreview=null;compactQuality.clear();
    }
    private void stopCompressFx(){if(compressFx!=null){compressFx.dispose();compressFx=null;}}
    private void showSettings(){
        if(source==null){loadGallery();return;}
        disposeCompact();phase=SETTINGS;cancelThumbs();
        LinearLayout l=root();header(l,"Video Compressor",false);LinearLayout b=body(l);
        compactPreview=new FrameLayout(this);compactPreview.setBackground(shape(pale,16));compactPreview.setClipToOutline(true);
        ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setContentDescription(source.name);compactPreview.addView(image,new FrameLayout.LayoutParams(-1,-1));
        compactPlay=button("▶",0xffffffff,0xb3000000,()->{if(!busy&&source!=null)play(source.uri,false);});compactPlay.setContentDescription(tr("Play original video"));compactPlay.setBackground(shape(0xb3000000,28));
        compactPreview.addView(compactPlay,new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.CENTER));
        TextView time=centered(duration(source.duration),11,0xffffffff,true);time.setBackground(shape(0xb3000000,6));time.setPadding(dp(7),dp(3),dp(7),dp(3));FrameLayout.LayoutParams tp=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.RIGHT);tp.setMargins(dp(8),dp(8),dp(8),dp(8));compactPreview.addView(time,tp);
        int previewHeight=UiPolish.compressorPreviewHeight(getResources().getConfiguration().screenHeightDp);
        add(b,compactPreview,-1,dp(previewHeight));thumb(image,source.uri,640);gap(b,8);
        LinearLayout details=row(),copy=col();TextView name=text(source.name,14,ink,true);name.setMaxLines(1);name.setEllipsize(android.text.TextUtils.TruncateAt.END);add(copy,name,-1,-2);gap(copy,3);
        add(copy,text(source.width+" × "+source.height+" · "+duration(source.duration),11,gray,false),-1,-2);weight(details,copy);
        compactChange=button("Change",blue,card,this::changeVideo);add(details,compactChange,-2,dp(48));add(b,details,-1,-2);gap(b,6);
        LinearLayout qualityHeader=row();weight(qualityHeader,text("Quality",14,ink,true));add(qualityHeader,text("MP4",12,gray,false),-2,-2);add(b,qualityHeader,-1,-2);gap(b,5);
        LinearLayout choices=row();String[] shortNames={"High","Balanced","Maximum"};
        for(VideoCompressionEngine.Preset p:VideoCompressionEngine.Preset.values()){
            if(p.ordinal()>0)gap(choices,4);
            TextView chip=button(shortNames[p.ordinal()],ink,card,()->{if(!busy&&phase==SETTINGS){preset=p;bindCompact();}});
            chip.setTextSize(13);chip.setPadding(dp(4),0,dp(4),0);chip.setContentDescription(tr(p.label)+" · "+p.targetHeight(source)+"p");compactQuality.add(chip);choices.addView(chip,new LinearLayout.LayoutParams(0,dp(48),1));
        }add(b,choices,-1,-2);gap(b,5);
        compactMeta=text("",11,gray,false);add(b,compactMeta,-1,-2);gap(b,9);
        LinearLayout estimate=block(),sizes=row(),left=col(),right=col();add(left,text("Original",12,gray,false),-1,-2);gap(left,4);compactOriginal=text(size(source.bytes),23,ink,true);add(left,compactOriginal,-1,-2);weight(sizes,left);add(sizes,text("→",22,gray,false),-2,-2);gap(sizes,9);right.setGravity(Gravity.END);
        compactOutputLabel=text("Estimated",12,gray,false);add(right,compactOutputLabel,-2,-2);gap(right,4);compactOutput=text("",23,blue,true);add(right,compactOutput,-2,-2);weight(sizes,right);add(estimate,sizes,-1,-2);gap(estimate,10);
        compactBar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);compactBar.setMax(1000);compactBar.setProgressTintList(ColorStateList.valueOf(blue));compactBar.setIndeterminateTintList(ColorStateList.valueOf(blue));add(estimate,compactBar,-1,dp(6));gap(estimate,7);
        compactReduction=centered("",13,gray,true);add(estimate,compactReduction,-1,-2);gap(estimate,4);compactHint=centered("",11,gray,false);add(estimate,compactHint,-1,-2);add(b,estimate,-1,-2);
        compactExtras=col();add(b,compactExtras,-1,-2);
        compactCancel=button("Cancel",blue,card,this::confirmCancel);compactCancel.setVisibility(View.GONE);add(l,compactCancel,-1,dp(48));
        gap(l,10);compactAction=button("Compress",0xffffffff,blue,this::compactAction);add(l,compactAction,-1,dp(51));foot(l,"Original stays safe · Saved copies use additional space");
        setContentView(l);compactReady=true;bindCompact();
    }
    private void changeVideo(){
        if(busy)return;
        Runnable change=()->{clearOutput();source=null;original=null;loadGallery();};
        if(output!=null&&saved==null)dialog().setTitle("Discard unsaved copy?").setMessage("Your original remains unchanged.").setNegativeButton("Stay",null).setPositiveButton("Discard",(d,w)->change.run()).show();else change.run();
    }
    private void compactAction(){
        if(busy)return;
        if(phase==SETTINGS)startCompression();else if(phase==RESULT){if(saved==null)save();else changeVideo();}
    }
    private void bindCompact(){
        if(!compactReady||source==null)return;
        boolean result=phase==RESULT&&output!=null;
        long before=source.bytes,after=result?output.meta.bytes:preset.estimate(source);
        compactOriginal.setText(size(before));compactOutputLabel.setText(tr(result?"Actual output":"Estimated"));compactOutput.setText((result?"":"~")+size(after));
        compactBar.setIndeterminate(false);compactBar.setProgress((int)Math.min(1000,1000d*after/Math.max(1,Math.max(before,after))));
        compactReduction.setText(after<before?Math.round(100d*(before-after)/Math.max(1,before))+"% "+tr(result?"smaller":"estimated smaller"):tr(result?"Output not smaller":"May not reduce file size"));compactReduction.setTextColor(after<before?green:gray);
        compactHint.setText(tr(result?(saved==null?"Verified output · Not saved yet":"Saved copy verified"):"Estimate only · actual size varies"));
        compactMeta.setText(result?output.meta.width+" × "+output.meta.height+" · "+duration(output.meta.duration)+(output.meta.audio?" · "+tr("Audio included"):""):tr("Target height")+" "+preset.targetHeight(source)+"p");
        for(int i=0;i<compactQuality.size();i++){TextView chip=compactQuality.get(i);boolean selected=i==preset.ordinal();chip.setBackground(UiKit.ripple(this,selected?UiPolish.CTA_BLUE:card,12,dark));chip.setTextColor(selected?0xffffffff:ink);chip.setSelected(selected);chip.setEnabled(!result&&!busy);}
        compactChange.setEnabled(!busy);compactPlay.setEnabled(!busy);compactCancel.setVisibility(View.GONE);compactAction.setEnabled(!busy);compactAction.setAlpha(busy?.65f:1f);
        compactAction.setText(tr(!result?"Compress":saved==null?"Download Video":"Compress more"));
        compactExtras.removeAllViews();
        if(result){gap(compactExtras,7);LinearLayout actions=row();
            TextView preview=button("Preview output",blue,card,()->{if(!busy&&output!=null)play(saved==null?Uri.fromFile(output.file):saved,true);});preview.setTextSize(13);actions.addView(preview,new LinearLayout.LayoutParams(0,dp(48),1));gap(actions,6);
            TextView second=button(saved==null?"Try another":"Share",blue,card,()->{if(busy)return;if(saved!=null)share();else{clearOutput();phase=SETTINGS;bindCompact();}});second.setTextSize(13);actions.addView(second,new LinearLayout.LayoutParams(0,dp(48),1));add(compactExtras,actions,-1,-2);
        }
    }
    private void compressionProgress(int value,boolean verifying){
        if(!compactReady)return;
        compactAction.setEnabled(false);compactAction.setAlpha(.75f);compactAction.setText(tr(verifying?"Checking video…":"Compressing…")+(value>=0&&!verifying?" "+value+"%":""));
        compactOutputLabel.setText(tr(verifying?"Verifying":"Compressing"));compactOutput.setText("—");compactBar.setIndeterminate(value<0||verifying);if(value>=0&&!verifying)compactBar.setProgress(value*10);
        compactReduction.setText(tr(verifying?"Verifying output":"Processing on your device"));compactReduction.setTextColor(blue);compactHint.setText(tr("Original stays safe"));
        compactChange.setEnabled(false);compactPlay.setEnabled(false);for(TextView chip:compactQuality)chip.setEnabled(false);compactCancel.setVisibility(View.VISIBLE);compactCancel.setEnabled(true);
    }
    private void finishCompression(int token){
        Runnable done=()->{if(destroyed||token!=epoch)return;stopCompressFx();busy=false;phase=RESULT;bindCompact();};
        compactCancel.setEnabled(false);
        if(compressFx!=null)compressFx.finish(done);else done.run();
    }
    private void saveProgress(){
        if(!compactReady)return;
        compactAction.setEnabled(false);compactAction.setAlpha(.75f);compactAction.setText(tr("Saving video…"));compactBar.setIndeterminate(true);compactHint.setText(tr("Saving and verifying copy…"));compactChange.setEnabled(false);compactPlay.setEnabled(false);compactExtras.setVisibility(View.GONE);
    }
    private void startCompression(){
        if(busy||source==null||destroyed||!compactReady||phase!=SETTINGS)return;clearOutput();
        long estimate=preset.estimate(source),available=new StatFs(getCacheDir().getAbsolutePath()).getAvailableBytes();
        if(available<32L*1024*1024||!PreviewWork.storageBudget(available,estimate,16L*1024*1024)){dialog().setTitle("Not enough free space").setMessage("Free up some storage or choose a smaller preset. The original is safe.").setPositiveButton("Done",null).show();return;}
        busy=true;encoding=true;phase=ENCODING;temp=new File(getCacheDir(),"clenova-compress-"+UUID.randomUUID()+".mp4");final int token=++epoch;final File target=temp;final VideoCompressionEngine.Source input=source;final VideoCompressionEngine.Preset chosenPreset=preset;compressionProgress(-1,false);
        FrameLayout content=findViewById(android.R.id.content);if(content!=null){compressFx=new FluidCompressOverlay(this,compactPreview,true);compressFx.setClickable(false);compressFx.setFocusable(false);content.addView(compressFx,new FrameLayout.LayoutParams(-1,-1));compressFx.start();}
        try{
            transformer=VideoCompressionEngine.transformer(this,input,chosenPreset,new Transformer.Listener(){
                @Override public void onCompleted(Composition composition,ExportResult result){if(destroyed||token!=epoch)return;encoding=false;transformer=null;handler.removeCallbacks(progressTick);compressionProgress(-1,true);
                    work=io.submit(()->{try{VideoCompressionEngine.Output verified=VideoCompressionEngine.validate(VideoCompressorActivity.this,input,target,chosenPreset);runOnUiThread(()->{if(destroyed||token!=epoch){target.delete();return;}output=verified;finishCompression(token);});}catch(Exception|OutOfMemoryError e){runOnUiThread(()->{if(destroyed||token!=epoch)return;failCompression("Output could not be verified. Try another quality.");});}});
                }
                @Override public void onError(Composition composition,ExportResult result,ExportException e){if(!destroyed&&token==epoch)failCompression("This video could not be compressed. Try a different quality or video.");}
            });
            transformer.start(VideoCompressionEngine.edited(input,chosenPreset),target.getAbsolutePath());handler.post(progressTick);
        }catch(Exception e){failCompression("Could not start video compression on this device.");}
    }
    private void confirmCancel(){if(!busy||phase!=ENCODING)return;dialog().setTitle("Cancel compression?").setMessage("The unfinished copy will be discarded. Your original stays safe.").setNegativeButton("Continue",null).setPositiveButton("Cancel compression",(d,w)->{if(phase==ENCODING&&busy){cancelCompression();phase=SETTINGS;bindCompact();}}).show();}
    private void cancelCompression(){epoch++;handler.removeCallbacks(progressTick);stopCompressFx();if(transformer!=null){try{transformer.cancel();}catch(RuntimeException ignored){}transformer=null;}if(work!=null)work.cancel(true);busy=false;encoding=false;clearOutput();}
    private void failCompression(String message){cancelCompression();phase=SETTINGS;bindCompact();dialog().setTitle("Compression unavailable").setMessage(message).setPositiveButton("Done",null).show();}
    private void showResult(){
        if(output==null){showSettings();return;}
        if(!compactReady){showSettings();}
        phase=RESULT;compactExtras.setVisibility(View.VISIBLE);bindCompact();
    }
    private void save(){
        if(busy||output==null||saved!=null)return;
        if(Build.VERSION.SDK_INT>=29){saveTo(null);return;}
        Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("video/mp4");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,VideoCompressionEngine.filename(source));try{startActivityForResult(i,SAVE);}catch(ActivityNotFoundException e){toast("No save destination available");}
    }
    private void saveTo(Uri destination){
        if(busy||output==null||saved!=null)return;busy=true;saveProgress();final int token=++epoch;final VideoCompressionEngine.Output result=output;final String filename=VideoCompressionEngine.filename(source);
        work=io.submit(()->{try{Uri uri;if(destination==null)uri=VideoCompressionEngine.saveGallery(this,result,filename);else{VideoCompressionEngine.verifyNewDestination(this,source.uri,destination);VideoCompressionEngine.copy(this,result,destination);uri=destination;}
            long before=source.bytes;boolean logged=history.add(null,"compression","Video compressed","Saved copy · "+size(before)+" → "+size(result.meta.bytes),0,1,false);
            runOnUiThread(()->{if(destroyed||token!=epoch)return;verifiedSessionCopies=AgentActionReceipt.add(verifiedSessionCopies,1);publishAgentReceipt();busy=false;saved=uri;savedLocal=destination==null;outputReviewed=false;showResult();if(!logged)toast("Video saved, but history could not be recorded");});
        }catch(Exception e){runOnUiThread(()->{if(destroyed||token!=epoch)return;busy=false;showResult();dialog().setTitle("Could not save video").setMessage(destination==null?"The copy could not be published. Your original is safe.":"The selected provider could not verify the copy. It may contain an incomplete file; check the destination. Your original is safe.").setPositiveButton("Done",null).show();});}});
    }
    private void play(Uri uri,boolean compressed){
        stopPlayer();LinearLayout box=col();box.setPadding(dp(10),dp(8),dp(10),dp(8));VideoView v=new VideoView(this);player=v;add(box,v,-1,dp(Math.max(140,Math.min(330,getResources().getConfiguration().screenHeightDp-200))));
        TextView message=text("Loading video…",12,gray,false);add(box,message,-1,-2);MediaController controller=new MediaController(this);controller.setAnchorView(v);v.setMediaController(controller);
        previewDialog=dialog().setTitle(compressed?"Compressed preview":"Original preview").setView(box).setPositiveButton("Done",null).create();previewDialog.setOnDismissListener(d->{v.stopPlayback();if(player==v)player=null;previewDialog=null;});
        previewDialog.show();v.setOnPreparedListener(mp->{message.setText("Use playback controls to review");v.start();});v.setOnCompletionListener(mp->{if(compressed)outputReviewed=true;});v.setOnErrorListener((mp,a,b)->{message.setText("Playback unavailable on this device");return true;});
        if("file".equals(uri.getScheme()))v.setVideoPath(uri.getPath());else v.setVideoURI(uri);
    }
    private void stopPlayer(){if(previewDialog!=null){Dialog d=previewDialog;previewDialog=null;d.dismiss();}if(player!=null){player.stopPlayback();player=null;}}
    private void share(){if(saved==null){toast("Save the video first");return;}Intent i=new Intent(Intent.ACTION_SEND);i.setType("video/mp4");i.putExtra(Intent.EXTRA_STREAM,saved);i.setClipData(ClipData.newRawUri("Compressed video",saved));i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);try{startActivity(Intent.createChooser(i,"Share compressed video"));}catch(ActivityNotFoundException e){toast("No sharing app available");}}
    private void confirmOriginalRemoval(){
        if(busy||saved==null||!savedLocal||original==null||output==null||output.meta.bytes>=source.bytes||sourceRemoved||Build.VERSION.SDK_INT<30)return;
        if(!outputReviewed){dialog().setTitle("Review the saved video first").setMessage("Play the compressed video through to the end before removing its original.").setNegativeButton("Keep original",null).setPositiveButton("Preview", (d,w)->play(saved,true)).show();return;}
        dialog().setTitle("Move original to Trash?").setMessage("Make sure you are happy with the compressed copy. Protected or changed originals cannot be removed. Android will ask for separate approval.").setNegativeButton("Keep original",null).setPositiveButton("Continue",(d,w)->checkOriginal()).show();
    }
    private void checkOriginal(){
        if(Build.VERSION.SDK_INT<30){toast("Android Trash requires Android 11 or later. Original kept.");return;}
        busy=true;status("Checking saved copy and original…");final int token=++epoch;final SmartMediaScan.Item old=original;final VideoCompressionEngine.Output result=output;final Uri copy=saved;final String version=sourceVersion;
        work=io.submit(()->{try{
            if(Build.VERSION.SDK_INT<30||!VideoCompressionEngine.matches(this,copy,result)||!SmartMediaScan.hasVideoAccess(this)||old==null||old.volume==null||version.isEmpty()||!version.equals(MediaStore.getVersion(this,old.volume)))throw new IOException("Copy or source changed");
            SmartMediaScan fresh=new SmartMediaScan(this,prefs,new ProtectedFiles(this),new ProtectedFolders(this));SmartMediaScan.Item match=null;for(SmartMediaScan.Item item:fresh.videoGallery().items)if(item.uri.equals(old.uri)){match=item;break;}
            if(!SmartMediaScan.sameGalleryItem(old,match)||!version.equals(MediaStore.getVersion(this,old.volume))||old.bytes!=source.bytes)throw new IOException("Original changed");
            runOnUiThread(()->{if(destroyed||token!=epoch)return;busy=false;if(Build.VERSION.SDK_INT<30||!foreground||!SmartMediaScan.hasVideoAccess(this)){showResult();toast("Original kept");return;}try{PendingIntent intent=MediaStore.createTrashRequest(getContentResolver(),Collections.singletonList(old.uri),true);cleanupReceipt=CleanupReceipt.capture(this,"Compressed video original",Collections.singletonList(old.uri),Collections.singletonList(old));trashPending=true;startIntentSenderForResult(intent.getIntentSender(),TRASH,null,0,0,0);}catch(Exception e){trashPending=false;cleanupReceipt=null;showResult();toast("Could not request Android Trash approval");}});
        }catch(Exception e){runOnUiThread(()->{if(destroyed||token!=epoch)return;busy=false;showResult();toast("Original kept: copy, access or protection changed.");});}});
    }
    private void showHistory(){
        if(busy)return;disposeCompact();phase=HISTORY;cancelThumbs();LinearLayout l=root();header(l,"Compression history",false);LinearLayout b=body(l);int count=0;
        for(ActivityHistory.Entry entry:history.entries())if("compression".equals(entry.category)){LinearLayout r=block();add(r,text(entry.title,16,ink,true),-1,-2);gap(r,6);add(r,text(entry.detail,13,gray,false),-1,-2);gap(r,5);add(r,text(android.text.format.DateFormat.getMediumDateFormat(this).format(new Date(entry.timestamp)),12,gray,false),-1,-2);add(b,r,-1,-2);gap(b,10);count++;}
        if(count==0){LinearLayout empty=block();add(empty,centered("No compressed videos yet",18,ink,true),-1,-2);gap(empty,8);add(empty,centered("Saved copies will appear in your history.",13,gray,false),-1,-2);add(b,empty,-1,-2);}foot(l,"History records saved copies, not reclaimed storage.");setContentView(l);
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==ACCESS){accessReturned();return;}
        if(request==PICK){if(result==RESULT_OK&&data!=null&&data.getData()!=null){refreshGallery=false;select(data.getData(),null);}else if(phase==GALLERY){refreshGallery=false;loadGallery();}return;}
        if(request==SAVE&&result==RESULT_OK&&data!=null&&data.getData()!=null){saveTo(data.getData());return;}
        if(request==TRASH){final CleanupReceipt receipt=cleanupReceipt;cleanupReceipt=null;trashPending=false;busy=true;status("Checking cleanup result…");
            CleanupReceipt.verifyAsync(this,receipt,result==RESULT_OK,verified->{busy=false;sourceRemoved=verified.complete();toast(verified.detail()+(verified.logged?"":" History could not be saved."));if(output!=null)showResult();else loadGallery();});}
    }
    private void clearOutput(){stopPlayer();if(temp!=null){temp.delete();temp=null;}output=null;saved=null;savedLocal=false;sourceRemoved=false;outputReviewed=false;}
    @Override public void onBackPressed(){
        if(trashPending)return;if(busy){if(phase==ENCODING)confirmCancel();else toast("Current operation is finishing");return;}
        if(phase==HISTORY){showGallery();return;}if(phase==SETTINGS){source=null;original=null;clearOutput();loadGallery();return;}
        if(phase==RESULT){if(saved!=null){clearOutput();source=null;loadGallery();}else dialog().setTitle("Discard unsaved copy?").setMessage("The original video is unchanged.").setNegativeButton("Stay",null).setPositiveButton("Discard",(d,w)->{clearOutput();showSettings();}).show();return;}finish();
    }
    @Override protected void onResume(){super.onResume();foreground=true;
        if(refreshGallery&&!accessPending&&!busy&&!trashPending&&phase==GALLERY){refreshGallery=false;loadGallery();}
    }
    @Override protected void onPause(){foreground=false;super.onPause();}
    @Override protected void onStop(){super.onStop();stopPlayer();if(phase==ENCODING&&busy){cancelCompression();if(!isFinishing()){phase=SETTINGS;bindCompact();toast("Compression cancelled when the app left the foreground");}}if(phase==GALLERY&&!busy&&!accessPending&&!trashPending){cancelThumbs();if(galleryJob!=null){galleryJob.cancel();galleryJob=null;}epoch++;loadingGallery=false;videos.clear();galleryVersions.clear();refreshGallery=true;}}
    @Override protected void onDestroy(){destroyed=true;epoch++;disposeCompact();cancelThumbs();handler.removeCallbacks(progressTick);if(galleryJob!=null)galleryJob.cancel();if(transformer!=null)try{transformer.cancel();}catch(RuntimeException ignored){}if(work!=null)work.cancel(true);io.shutdownNow();thumbs.shutdownNow();clearOutput();super.onDestroy();}
}
