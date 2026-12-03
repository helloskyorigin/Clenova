package com.clenova.app;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;

/** Compact photo compressor. Explicit selection, local encoding and verified copy saving. */
public final class PhotoCompressorActivity extends Activity {
    private static final int ACCESS=221,PICK=222,FOLDER=223,TRASH=224,PAGE=60,MAX=PhotoCompressionEngine.MAX_SELECTION;
    private static final int GALLERY=0,SETTINGS=1,ENCODING=2,RESULT=3,HISTORY=4;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private final java.util.concurrent.ThreadPoolExecutor thumbnails=PreviewWork.pool(1);
    private final List<Future<?>> thumbJobs=new ArrayList<>();
    private final List<PhotoCompressionEngine.Source> gallery=new ArrayList<>();
    private final LinkedHashMap<String,PhotoCompressionEngine.Source> selected=new LinkedHashMap<>();
    private final List<PhotoCompressionEngine.Output> outputs=new ArrayList<>();
    private final List<String> failures=new ArrayList<>();
    private final List<Uri> pendingTrash=new ArrayList<>();
    private final Map<String,TextView> marks=new HashMap<>();
    private final Map<String,String> months=new HashMap<>();
    private List<PhotoCompressionEngine.Source> currentFilter=Collections.emptyList();
    private AppPreferences prefs;private ActivityHistory history;private CleanupReceipt cleanupReceipt;
    private boolean trashVerifying,trashApproved;
    private int verifiedSessionCopies;
    private PhotoCompressionEngine.Preset preset=PhotoCompressionEngine.Preset.BALANCED;
    private PhotoCompressionEngine.Format format=PhotoCompressionEngine.Format.ORIGINAL;
    private SmartMediaScan scanner;private Future<?> task;
    private int bg,card,ink,gray,blue,pale,green,red,phase=GALLERY,page,sort,epoch,thumbEpoch,batchCount,completedCount;
    private boolean dark,destroyed,foreground,busy,loading,limited,trashPending,accessPending,refreshGallery;
    private String month="All photos",error="";
    private TextView countLabel,sizeLabel,nextButton,progressTitle,progressDetail,selectAllButton;
    private LinearLayout progressRows;
    private ProgressBar progressBar;
    private Ring ring;
    private String previewKey="";
    private ImageView studioImage;
    private FrameLayout studioFrame;
    private TextView studioName,studioMeta,studioSize,studioBadge,studioAdd;
    private final Map<String,TextView> studioMarks=new LinkedHashMap<>();
    private Future<?> studioPreviewTask;
    private int studioEpoch;
    private final Handler notices=new Handler(Looper.getMainLooper());
    private boolean resultAnimating,pickerPending,folderPending;
    private int galleryAccess;
    private final java.util.concurrent.ThreadPoolExecutor studioDecoder=PreviewWork.pool(1);
    private PrismCompressOverlay compressFx;
    private View compactPreview;
    private LinearLayout compactExtras;
    private TextView compactOriginal,compactOutput,compactOutputLabel,compactReduction,compactEstimateHint,compactAction,compactFormat,compactCancel;
    private ProgressBar compactBar;
    private final List<TextView> compactQuality=new ArrayList<>();
    private static final class RotationResult {
        final LinkedHashMap<String,PhotoCompressionEngine.Source> selected;
        final List<PhotoCompressionEngine.Output> outputs;
        final List<String> failures;
        RotationResult(PhotoCompressorActivity owner){
            selected=new LinkedHashMap<>(owner.selected);outputs=new ArrayList<>(owner.outputs);failures=new ArrayList<>(owner.failures);
        }
    }
    private boolean rotationOwnsOutputs, restoringDraft;
    private final LinkedHashSet<Uri> deferredPhotoPicks=new LinkedHashSet<>();
    @Override public Object onRetainNonConfigurationInstance(){
        if(phase!=RESULT||busy||resultAnimating||trashPending||trashVerifying||outputs.isEmpty())return null;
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
        File[] stale=getCacheDir().listFiles((d,n)->n.startsWith("clenova-photo-"));
        if(stale!=null)for(File f:stale)if(System.currentTimeMillis()-f.lastModified()>24L*60*60*1000)f.delete();
        trashPending=state!=null&&state.getBoolean("trash_pending");cleanupReceipt=CleanupReceipt.restore(state==null?null:state.getBundle("cleanup_receipt"));
        if(state!=null&&state.getBoolean("trash_verifying")){verifyTrashResult(state.getBoolean("trash_approved"));return;}
        if(trashPending){status("Waiting for Android approval");return;}
        if(state!=null){
            pickerPending=state.getBoolean("input_picker_pending");
            preset=CompressionDraftPolicy.choice(PhotoCompressionEngine.Preset.class,state.getString("photo_preset"),preset);
            format=CompressionDraftPolicy.choice(PhotoCompressionEngine.Format.class,state.getString("photo_format"),format);
            previewKey=state.getString("photo_preview","");
            Object retained=getLastNonConfigurationInstance();
            if(retained instanceof RotationResult){
                RotationResult result=(RotationResult)retained;selected.putAll(result.selected);
                for(PhotoCompressionEngine.Output out:result.outputs)if(out.saved!=null||out.file.isFile())outputs.add(out);
                failures.addAll(result.failures);batchCount=selected.size();
                if(!outputs.isEmpty()){folderPending=state.getBoolean("save_folder_pending");showCompact(true);return;}
                selected.clear();
            }
            List<String> draft=CompressionDraftPolicy.sources(state.getStringArrayList("photo_draft"),MAX);
            if(!draft.isEmpty()){
                LinkedHashSet<Uri> uris=new LinkedHashSet<>();for(String value:draft)uris.add(Uri.parse(value));
                importPhotoUris(uris,state.getBoolean("photo_studio"),true);
            }else loadGallery();
            if(state.getBoolean("unsaved_work"))toast("Unsaved compression copies were not restored. Original photos and saved copies are safe.");
        }else loadGallery();
    }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putBoolean("save_folder_pending",folderPending);b.putBoolean("input_picker_pending",pickerPending);b.putInt(AgentActionReceipt.SAVED_COPIES,verifiedSessionCopies);b.putBoolean("trash_pending",trashPending);b.putBoolean("trash_verifying",trashVerifying);b.putBoolean("trash_approved",trashApproved);b.putBoolean("unsaved_work",phase==ENCODING||phase==RESULT&&!unsaved().isEmpty());if(cleanupReceipt!=null)b.putBundle("cleanup_receipt",cleanupReceipt.save());
        if(!selected.isEmpty()){
            b.putStringArrayList("photo_draft",new ArrayList<>(CompressionDraftPolicy.sources(selected.keySet(),MAX)));
            b.putString("photo_preset",preset.name());b.putString("photo_format",format.name());
            b.putString("photo_preview",previewKey);b.putBoolean("photo_studio",phase!=GALLERY);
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
    private TextView text(String s,int size,int tint,boolean bold){TextView t=new TextView(this);t.setText(tr(s));UiKit.typography(t,size,tint,bold?600:400);return t;}
    private TextView center(String s,int size,int tint,boolean bold){TextView t=text(s,size,tint,bold);t.setGravity(Gravity.CENTER);return t;}
    private TextView button(String s,int tint,int fill,Runnable action){TextView t=center(s,14,tint,true);UiKit.buttonSurface(t,fill,tint,dark);t.setPadding(dp(10),dp(7),dp(10),dp(7));t.setFocusable(true);t.setClickable(true);t.setOnClickListener(v->{if(!destroyed)action.run();});return t;}
    private LinearLayout block(){LinearLayout l=col();l.setBackground(UiKit.card(this,dark));l.setPadding(dp(UiPolish.CARD_PAD_X),dp(UiPolish.CARD_PAD_Y),dp(UiPolish.CARD_PAD_X),dp(UiPolish.CARD_PAD_Y));return l;}
    private LinearLayout root(){LinearLayout l=col();l.setBackgroundColor(bg);l.setPadding(dp(UiKit.gutter(this)),dp(10),dp(UiKit.gutter(this)),dp(10));return l;}
    private LinearLayout body(LinearLayout l){ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);LinearLayout b=col();scroll.addView(b,new ScrollView.LayoutParams(-1,-2));l.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));return b;}
    private void header(LinearLayout l,String title,boolean past){LinearLayout h=row();android.widget.ImageButton back=UiKit.headerIcon(this,"back",tr("Back"),ink,dark,() -> {if(!destroyed)onBackPressed();});add(h,back,dp(UiPolish.ICON_TARGET),dp(UiPolish.ICON_TARGET));gap(h,8);weight(h,center(title,19,ink,true));gap(h,8);
        if(past){android.widget.ImageButton b=UiKit.headerIcon(this,"history",tr("Photo compression history"),ink,dark,() -> {if(!destroyed)showHistory();});add(h,b,dp(UiPolish.ICON_TARGET),dp(UiPolish.ICON_TARGET));}else add(h,new View(this),dp(UiPolish.ICON_TARGET),dp(UiPolish.ICON_TARGET));UiKit.headerRow(h);add(l,h,-1,-2);gap(l,10);}
    private void primary(LinearLayout l,String s,Runnable r){gap(l,10);add(l,UiKit.primaryAction(button(s,0xffffffff,blue,r)),-1,-2);}
    private void foot(LinearLayout l,String s){gap(l,8);add(l,center(s,11,gray,false),-1,-2);}
    private AlertDialog.Builder dialog(){return new AlertDialog.Builder(this,dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert);}
    private void toast(String s){Toast.makeText(this,tr(s),Toast.LENGTH_SHORT).show();}
    private String size(long b){return b>=1073741824L?String.format(Locale.getDefault(),"%.2f GB",b/1073741824d):b>=1048576?String.format(Locale.getDefault(),"%.1f MB",b/1048576d):b>=1024?String.format(Locale.getDefault(),"%.0f KB",b/1024d):b+" B";}
    private long total(){long sum=0;for(PhotoCompressionEngine.Source s:selected.values())sum+=s.bytes;return sum;}
    private String key(PhotoCompressionEngine.Source s){return s.uri.toString();}
    private String monthOf(PhotoCompressionEngine.Source s){return months.computeIfAbsent(key(s),k->s.original==null?"Picked files":s.original.modified<=0?"Unknown date":new java.text.SimpleDateFormat("MMMM yyyy",Locale.getDefault()).format(new Date(s.original.modified)));}
    private void status(String msg){LinearLayout l=root();header(l,"Photo Compressor",false);LinearLayout c=col();c.setGravity(Gravity.CENTER);ProgressBar p=new ProgressBar(this);add(c,p,dp(42),dp(42));gap(c,15);add(c,center(msg,14,gray,false),-1,-2);l.addView(c,new LinearLayout.LayoutParams(-1,0,1));setContentView(l);}
    private volatile android.os.CancellationSignal galleryThumbSignal=new android.os.CancellationSignal();
    private void cancelThumbs(){galleryThumbSignal.cancel();galleryThumbSignal=new android.os.CancellationSignal();studioEpoch++;if(studioPreviewTask!=null){studioPreviewTask.cancel(true);studioPreviewTask=null;}studioDecoder.purge();thumbEpoch++;for(Future<?> f:thumbJobs)f.cancel(true);thumbJobs.clear();thumbnails.purge();}
    private void thumbnail(ImageView view,Uri uri,int requested){final int max=adaptivePreviewEdge(requested);final int token=thumbEpoch;final android.os.CancellationSignal thumbCancel=galleryThumbSignal;
        thumbJobs.add(thumbnails.submit(()->{Bitmap b=null;try{
            if(Build.VERSION.SDK_INT>=29)b=getContentResolver().loadThumbnail(uri,new android.util.Size(max,max),thumbCancel);
            else {BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;try(InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,o);}if(o.outWidth<=0||o.outHeight<=0)return;o.inSampleSize=PreviewWork.sampleSize(o.outWidth,o.outHeight,max);o.inJustDecodeBounds=false;try(InputStream in=getContentResolver().openInputStream(uri)){b=BitmapFactory.decodeStream(in,null,o);}}
        }catch(Exception|OutOfMemoryError ignored){}final Bitmap result=b;runOnUiThread(()->{if(thumbCancel.isCanceled()||destroyed||token!=thumbEpoch||!view.isAttachedToWindow()){if(result!=null)result.recycle();return;}if(result!=null)view.setImageBitmap(result);});}));
    }
    private void loadGallery(){
        if(destroyed||busy)return;epoch++;cancelThumbs();if(scanner!=null)scanner.cancel();gallery.clear();months.clear();page=0;phase=GALLERY;error="";
        if(!SmartMediaScan.hasPhotoAccess(this)){selected.entrySet().removeIf(e->e.getValue().original!=null);loading=false;limited=false;showGallery();return;}
        loading=true;showGallery();final int token=++epoch,access=ToolAccess.mediaMask(this);scanner=new SmartMediaScan(this,prefs,new ProtectedFiles(this),new ProtectedFolders(this));final SmartMediaScan scan=scanner;
        task=io.submit(()->{try{
            Map<String,String> versions=new HashMap<>();if(Build.VERSION.SDK_INT>=30)for(String volume:MediaStore.getExternalVolumeNames(this))try{versions.put(volume,MediaStore.getVersion(this,volume));}catch(RuntimeException ignored){}
            SmartMediaScan.Gallery found=scan.gallery();if(Build.VERSION.SDK_INT>=30)for(String v:new ArrayList<>(versions.keySet()))if(!versions.get(v).equals(MediaStore.getVersion(this,v)))versions.remove(v);
            List<PhotoCompressionEngine.Source> result=new ArrayList<>();for(SmartMediaScan.Item i:found.items)result.add(new PhotoCompressionEngine.Source(i.uri,i.name,i.mime,i.bytes,i,i.volume==null?"":versions.getOrDefault(i.volume,"")));
            runOnUiThread(()->{if(destroyed||token!=epoch)return;scanner=null;loading=false;if(!AccessDecision.sameScope(access,ToolAccess.mediaMask(this),ToolAccess.PHOTOS)||!SmartMediaScan.hasPhotoAccess(this)){loadGallery();return;}gallery.addAll(result);galleryAccess=access;limited=found.partial;
                Map<String,PhotoCompressionEngine.Source> current=new HashMap<>();for(PhotoCompressionEngine.Source s:gallery)current.put(key(s),s);
                // Refresh removes stale gallery selections; explicit picker grants remain separate.
                selected.entrySet().removeIf(e->e.getValue().original!=null&&!current.containsKey(e.getKey()));
                for(String k:new ArrayList<>(selected.keySet()))if(selected.get(k).original!=null){PhotoCompressionEngine.Source old=selected.get(k),now=current.get(k);if(now==null||!sameReadOnlySource(old,now))selected.remove(k);else selected.put(k,now);}
                if(phase==GALLERY)showGallery();});
        }catch(Exception|OutOfMemoryError e){runOnUiThread(()->{if(destroyed||token!=epoch)return;scanner=null;loading=false;error="Could not load photos. Browse files or refresh.";if(phase==GALLERY)showGallery();});}});
    }
    private boolean sameReadOnlySource(PhotoCompressionEngine.Source old,PhotoCompressionEngine.Source now){
        if(old.original==null||now.original==null)return false;
        if(Build.VERSION.SDK_INT>=30)return SmartMediaScan.sameIdentity(old.original,now.original)&&old.version.equals(now.version);
        // API 26–29 lacks generation/version identity. These are copy-only selections.
        return old.uri.equals(now.uri)&&old.bytes>0&&old.bytes==now.bytes&&old.original.modified>0&&old.original.modified==now.original.modified&&old.original.width==now.original.width&&old.original.height==now.original.height&&Objects.equals(old.name,now.name)&&Objects.equals(old.mime,now.mime);
    }
    private List<PhotoCompressionEngine.Source> visible(){
        LinkedHashMap<String,PhotoCompressionEngine.Source> map=new LinkedHashMap<>();for(PhotoCompressionEngine.Source s:gallery)map.put(key(s),s);for(PhotoCompressionEngine.Source s:selected.values())map.put(key(s),s);
        List<PhotoCompressionEngine.Source> list=new ArrayList<>();for(PhotoCompressionEngine.Source s:map.values())if(month.equals("All photos")||month.equals(monthOf(s)))list.add(s);
        Comparator<PhotoCompressionEngine.Source> c=sort==0?Comparator.comparingLong((PhotoCompressionEngine.Source s)->s.original==null?Long.MAX_VALUE:s.original.modified).reversed():Comparator.comparingLong((PhotoCompressionEngine.Source s)->s.bytes).reversed();
        list.sort(c.thenComparing(this::key));return list;
    }
    private void access(){
        if(accessPending||busy)return;boolean reselect=ToolAccess.canReselect(this,ToolAccess.PHOTOS);if(ToolAccess.has(this,ToolAccess.PHOTOS)&&!reselect){loadGallery();return;}
        accessPending=true;if(!(reselect?ToolAccess.launchReselection(this,ToolAccess.PHOTOS,ACCESS):ToolAccess.launch(this,ToolAccess.PHOTOS,ACCESS))){accessPending=false;toast("Could not open access settings");}
    }
    private void accessReturned(){accessPending=false;refreshGallery=false;loadGallery();if(!ToolAccess.has(this,ToolAccess.PHOTOS))toast("Access not granted. Browse files instead.");}
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){super.onRequestPermissionsResult(code,permissions,results);if(code==ACCESS)accessReturned();}
    private void pick(){if(busy||pickerPending)return;if(selected.size()>=MAX){toast("Maximum 100 photos");return;}Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);try{pickerPending=true;startActivityForResult(i,PICK);}catch(ActivityNotFoundException e){pickerPending=false;toast("No file picker available");}}
    private void importPhotos(Intent data){
        LinkedHashSet<Uri> uris=new LinkedHashSet<>();if(data.getData()!=null)uris.add(data.getData());ClipData clips=data.getClipData();if(clips!=null)for(int i=0;i<clips.getItemCount()&&uris.size()<MAX*2;i++){Uri u=clips.getItemAt(i).getUri();if(u!=null)uris.add(u);}
        if(restoringDraft){deferredPhotoPicks.addAll(uris);return;}
        importPhotoUris(uris,false,false);
    }
    private void importPhotoUris(LinkedHashSet<Uri> uris,boolean studio,boolean restoration){
        if(uris.isEmpty()){loadGallery();return;}if(scanner!=null){scanner.cancel();scanner=null;loading=false;}
        restoringDraft=restoration;busy=true;status("Reading selected photos…");final int token=++epoch;final int room=MAX-selected.size();final Set<String> existing=new HashSet<>(selected.keySet());
        task=io.submit(()->{List<PhotoCompressionEngine.Source> added=new ArrayList<>();int failed=0,overflow=0;for(Uri u:uris){if(Thread.currentThread().isInterrupted())return;if(existing.contains(u.toString()))continue;if(added.size()>=room){overflow++;continue;}try{added.add(PhotoCompressionEngine.inspect(this,u));}catch(Exception|OutOfMemoryError e){failed++;}}
            final int bad=failed,extra=overflow;runOnUiThread(()->{if(destroyed||token!=epoch)return;busy=false;restoringDraft=false;for(PhotoCompressionEngine.Source s:added)selected.put(key(s),s);
                month="All photos";page=0;refreshGallery=false;
                if(!deferredPhotoPicks.isEmpty()){LinkedHashSet<Uri> next=new LinkedHashSet<>(deferredPhotoPicks);deferredPhotoPicks.clear();importPhotoUris(next,studio,false);}
                else if(studio&&!selected.isEmpty())showSettings();else loadGallery();
                if(bad>0||extra>0)toast((bad>0?bad+" unreadable. ":"")+(extra>0?"Maximum 100 photos; "+extra+" not added.":""));});});
    }
    private void showGallery(){
        if(destroyed)return;clearPrism();phase=GALLERY;cancelThumbs();marks.clear();LinearLayout l=root();header(l,"Photo Compressor",true);LinearLayout b=body(l);
        add(b,text("Choose photos",20,ink,true),-1,-2);gap(b,8);
        if(!SmartMediaScan.hasPhotoAccess(this)){LinearLayout notice=block();add(notice,text("Allow photo access",16,ink,true),-1,-2);gap(notice,6);add(notice,text("Choose from your gallery or browse selected files.",13,gray,false),-1,-2);primary(notice,ToolAccess.settingsNeeded(this,ToolAccess.PHOTOS)?"Open Android settings":"Allow photo access",this::access);add(b,notice,-1,-2);gap(b,10);}
        if(loading){add(b,center("Loading your photos…",13,gray,false),-1,dp(42));}
        if(limited){add(b,text("Limited photo access or gallery coverage",12,gray,false),-1,-2);if(ToolAccess.canReselect(this,ToolAccess.PHOTOS)){gap(b,5);add(b,button("Manage photo access",blue,pale,this::access),-1,dp(40));}gap(b,8);}
        if(!error.isEmpty()){add(b,text(error,12,red,false),-1,-2);gap(b,8);}
        LinearLayout filters=row();TextView monthButton=button(month+" ▾",ink,card,this::chooseMonth);weight(filters,monthButton);gap(filters,6);TextView sortButton=button(sort==0?"Newest":"Largest",blue,card,()->{sort=1-sort;page=0;showGallery();});add(filters,sortButton,-2,dp(42));add(b,filters,-1,dp(42));gap(b,8);
        List<PhotoCompressionEngine.Source> list=visible();currentFilter=list;page=Math.min(page,Math.max(0,(list.size()-1)/PAGE));int start=page*PAGE,end=Math.min(list.size(),start+PAGE);
        LinearLayout section=row();weight(section,text(list.size()+" photos",13,gray,false));selectAllButton=button("Select all",blue,card,()->selectVisible(list));add(section,selectAllButton,-2,dp(38));add(b,section,-1,-2);gap(b,8);
        if(list.isEmpty()&&!loading){LinearLayout empty=block();add(empty,center("No photos available",16,ink,true),-1,dp(42));add(empty,center("Browse files or refresh your gallery.",12,gray,false),-1,dp(34));add(b,empty,-1,-2);}
        int tileHeight=Math.max(76,Math.min(145,(getResources().getConfiguration().screenWidthDp-52)/3));
        for(int n=start;n<end;n+=3){LinearLayout line=row();line.setGravity(Gravity.TOP);for(int k=0;k<3;k++){if(k>0)gap(line,7);int index=n+k;
            if(index>=end){line.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));continue;}
            PhotoCompressionEngine.Source s=list.get(index);LinearLayout tile=col();tile.setBackground(shape(card,12));tile.setClipToOutline(true);
            FrameLayout imageBox=new FrameLayout(this);imageBox.setBackground(shape(pale,10));ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.CENTER_CROP);imageBox.addView(image,new FrameLayout.LayoutParams(-1,-1));
            TextView check=center("",18,0xffffffff,true);FrameLayout.LayoutParams checkParams=new FrameLayout.LayoutParams(dp(27),dp(27),Gravity.TOP|Gravity.END);checkParams.topMargin=dp(6);checkParams.rightMargin=dp(6);imageBox.addView(check,checkParams);marks.put(key(s),check);updateMark(s,check);
            add(tile,imageBox,-1,dp(tileHeight));add(tile,center(size(s.bytes),11,ink,true),-1,dp(28));tile.setContentDescription(s.name+", "+size(s.bytes));tile.setClickable(true);tile.setFocusable(true);tile.setOnClickListener(v->toggle(s));line.addView(tile,new LinearLayout.LayoutParams(0,-2,1));thumbnail(image,s.uri,300);
        }add(b,line,-1,-2);gap(b,7);}
        if(list.size()>PAGE){LinearLayout p=row();TextView prev=button("Previous",blue,card,()->{if(page>0){page--;showGallery();}});prev.setEnabled(page>0);add(p,prev,-2,dp(42));weight(p,center((page+1)+" / "+((list.size()+PAGE-1)/PAGE),12,gray,false));TextView next=button("Next",blue,card,()->{if((page+1)*PAGE<list.size()){page++;showGallery();}});next.setEnabled((page+1)*PAGE<list.size());add(p,next,-2,dp(42));add(b,p,-1,-2);gap(b,8);}
        LinearLayout links=row();weight(links,button("Browse files",blue,pale,this::pick));gap(links,8);weight(links,button("Refresh",blue,card,this::loadGallery));add(b,links,-1,-2);gap(b,10);
        LinearLayout bottom=block();LinearLayout summary=row();LinearLayout counts=col();countLabel=text("",15,ink,true);sizeLabel=text("",12,gray,false);add(counts,countLabel,-1,-2);gap(counts,4);add(counts,sizeLabel,-1,-2);weight(summary,counts);add(summary,button("Clear",blue,card,()->{selected.clear();refreshGalleryMarks();}),-2,dp(38));add(bottom,summary,-1,-2);gap(bottom,9);nextButton=button("Continue →",0xffffffff,blue,this::showSettings);nextButton.setMinHeight(dp(52));add(bottom,nextButton,-1,-2);add(l,bottom,-1,-2);foot(l,"Photos stay on your device during compression.");setContentView(l);refreshSelection();
    }
    private void chooseMonth(){LinkedHashSet<String> all=new LinkedHashSet<>();all.add("All photos");for(PhotoCompressionEngine.Source s:gallery)all.add(monthOf(s));for(PhotoCompressionEngine.Source s:selected.values())all.add(monthOf(s));String[] a=all.toArray(new String[0]);dialog().setTitle("Choose album or month").setSingleChoiceItems(a,Arrays.asList(a).indexOf(month),(d,w)->{month=a[w];page=0;d.dismiss();showGallery();}).setNegativeButton("Cancel",null).show();}
    private void updateMark(PhotoCompressionEngine.Source s,TextView t){boolean on=selected.containsKey(key(s));t.setText(on?"✓":"○");t.setBackground(shape(on?blue:0x88000000,15));t.setContentDescription(on?"Selected":"Not selected");if(t.getParent() instanceof View){View container=(View)t.getParent();if(container.getParent() instanceof View)((View)container.getParent()).setSelected(on);}}
    private void toggle(PhotoCompressionEngine.Source s){String k=key(s);if(selected.containsKey(k))selected.remove(k);else{if(selected.size()>=MAX){toast("Maximum 100 photos");return;}selected.put(k,s);}TextView t=marks.get(k);if(t!=null){updateMark(s,t);t.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);}refreshSelection();}
    private void selectVisible(List<PhotoCompressionEngine.Source> list){if(list.isEmpty())return;boolean all=true;for(PhotoCompressionEngine.Source s:list)if(!selected.containsKey(key(s))){all=false;break;}if(all){for(PhotoCompressionEngine.Source s:list)selected.remove(key(s));}else{for(PhotoCompressionEngine.Source s:list){if(selected.size()>=MAX)break;selected.putIfAbsent(key(s),s);}if(list.size()>MAX||selected.size()==MAX)toast("Up to 100 photos selected");}refreshGalleryMarks();}
    private void refreshGalleryMarks(){for(int i=page*PAGE;i<Math.min(currentFilter.size(),(page+1)*PAGE);i++){PhotoCompressionEngine.Source item=currentFilter.get(i);TextView mark=marks.get(key(item));if(mark!=null)updateMark(item,mark);}refreshSelection();}
    private void refreshSelection(){int n=selected.size();countLabel.setText(n+" / "+MAX+" photos selected");sizeLabel.setText(size(total())+" total");nextButton.setEnabled(n>=1&&n<=MAX&&!busy);nextButton.setAlpha(n>=1&&n<=MAX?1f:.45f);if(selectAllButton!=null){boolean all=!currentFilter.isEmpty();for(PhotoCompressionEngine.Source item:currentFilter)if(!selected.containsKey(key(item))){all=false;break;}selectAllButton.setText(all?"Deselect all":"Select all");selectAllButton.setEnabled(!currentFilter.isEmpty());}}
    private long estimated(){double ratio=preset==PhotoCompressionEngine.Preset.HIGH?.70:preset==PhotoCompressionEngine.Preset.BALANCED?.42:.23;return Math.max(1,Math.round(total()*ratio));}
    private void bar(LinearLayout l,long value,long total,int tint){ProgressBar p=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);p.setMax(1000);p.setProgress((int)Math.min(1000,Math.max(0,1000d*value/Math.max(1,total))));p.setProgressTintList(ColorStateList.valueOf(tint));add(l,p,-1,dp(8));}
    private void clearPrism(){stopCompressFx();notices.removeCallbacksAndMessages(null);resultAnimating=false;}
    private void prismNotice(String message){toast(message);}
    private void stopCompressFx(){if(compressFx!=null){compressFx.dispose();compressFx=null;}}
    private void chooseStudioPhotos(){
        if(busy||resultAnimating)return;
        if(phase==RESULT&&!unsaved().isEmpty()){dialog().setTitle(tr("Discard unsaved copies?")).setMessage(tr("Originals and saved copies remain unchanged.")).setNegativeButton(tr("Stay"),null).setPositiveButton(tr("Discard"),(a,w)->{clearOutputs();showGallery();}).show();return;}
        if(phase==RESULT)clearOutputs();showGallery();
    }
    private PhotoCompressionEngine.Output studioOutput(String id){for(PhotoCompressionEngine.Output o:outputs)if(key(o.source).equals(id))return o;return null;}
    private void studioThumbnail(ImageView view,PhotoCompressionEngine.Source source,boolean result,int requested){
        PhotoCompressionEngine.Output out=result?studioOutput(key(source)):null;
        if(out==null){thumbnail(view,source.uri,requested);return;}if(out.saved!=null){thumbnail(view,out.saved,requested);return;}
        final int max=adaptivePreviewEdge(requested),token=thumbEpoch;final File file=out.file;
        try{thumbJobs.add(thumbnails.submit(()->{Bitmap image=null;try{BitmapFactory.Options b=new BitmapFactory.Options();b.inJustDecodeBounds=true;BitmapFactory.decodeFile(file.getAbsolutePath(),b);if(b.outWidth>0&&b.outHeight>0){b.inSampleSize=PreviewWork.sampleSize(b.outWidth,b.outHeight,max);b.inJustDecodeBounds=false;image=BitmapFactory.decodeFile(file.getAbsolutePath(),b);}}catch(Exception|OutOfMemoryError ignored){}final Bitmap bitmap=image;runOnUiThread(()->{if(destroyed||token!=thumbEpoch||!view.isAttachedToWindow()){if(bitmap!=null)bitmap.recycle();return;}if(bitmap!=null)view.setImageBitmap(bitmap);});}));}catch(RejectedExecutionException ignored){}
    }
    private void showStudioImage(String id,boolean result){
        PhotoCompressionEngine.Source source=selected.get(id);if(source==null||studioImage==null)return;previewKey=id;
        if(studioPreviewTask!=null)studioPreviewTask.cancel(true);studioDecoder.purge();final int token=++studioEpoch;
        for(Map.Entry<String,TextView> e:studioMarks.entrySet()){boolean current=e.getKey().equals(id);e.getValue().setVisibility(current?View.VISIBLE:View.GONE);}
        PhotoCompressionEngine.Output out=result?studioOutput(id):null;studioName.setText(source.name);studioSize.setText(size(out==null?source.bytes:out.bytes));
        int width=out!=null?out.width:source.original==null?0:source.original.width,height=out!=null?out.height:source.original==null?0:source.original.height;
        String mime=out==null?source.mime:out.mime;String type=mime==null?tr("Image"):mime.replace("image/","").toUpperCase(Locale.ROOT);studioMeta.setText((width>0&&height>0?width+" × "+height+" · ":"")+type+(result&&out==null?" · "+tr("Not compressed"):""));
        studioBadge.setVisibility(result&&out!=null?View.VISIBLE:View.GONE);studioBadge.setContentDescription(tr("Verified compressed output"));studioImage.setImageDrawable(null);
        final ImageView view=studioImage;final File file=out==null?null:out.file;final Uri uri=out!=null&&out.saved!=null?out.saved:source.uri;final boolean useFile=out!=null&&out.saved==null;final int max=adaptivePreviewEdge(1200);
        try{studioPreviewTask=studioDecoder.submit(()->{Bitmap b=null;try{
            if(useFile){BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;BitmapFactory.decodeFile(file.getAbsolutePath(),opts);if(opts.outWidth>0&&opts.outHeight>0){opts.inSampleSize=PreviewWork.sampleSize(opts.outWidth,opts.outHeight,max);opts.inJustDecodeBounds=false;b=BitmapFactory.decodeFile(file.getAbsolutePath(),opts);}}
            else if(Build.VERSION.SDK_INT>=28){b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),uri),(decoder,info,src)->{int w=info.getSize().getWidth(),h=info.getSize().getHeight();float ratio=Math.min(1f,max/(float)Math.max(w,h));decoder.setTargetSize(Math.max(1,Math.round(w*ratio)),Math.max(1,Math.round(h*ratio)));decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);});}
            else{BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;try(InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,opts);}if(opts.outWidth>0&&opts.outHeight>0){opts.inSampleSize=PreviewWork.sampleSize(opts.outWidth,opts.outHeight,max);opts.inJustDecodeBounds=false;try(InputStream in=getContentResolver().openInputStream(uri)){b=BitmapFactory.decodeStream(in,null,opts);}}}
        }catch(Exception|OutOfMemoryError ignored){}final Bitmap bitmap=b;runOnUiThread(()->{if(destroyed||token!=studioEpoch||view!=studioImage||!view.isAttachedToWindow()){if(bitmap!=null)bitmap.recycle();return;}if(bitmap!=null){view.setImageBitmap(bitmap);if(out==null&&(width<=0||height<=0))studioMeta.setText(type+" · "+tr("Preview"));}else studioMeta.setText(type+" · "+tr("Preview unavailable"));});});}catch(RejectedExecutionException ignored){}
    }
    private void studioHeader(LinearLayout l,boolean result){
        LinearLayout h=row();add(h,UiKit.headerIcon(this,"back",tr("Back"),ink,dark,this::onBackPressed),dp(48),dp(48));weight(h,center("Photo Compressor",19,ink,true));studioAdd=button("+",blue,card,this::chooseStudioPhotos);studioAdd.setTextSize(25);studioAdd.setContentDescription(tr("Add photos"));add(h,studioAdd,dp(48),dp(48));UiKit.headerRow(h);add(l,h,-1,-2);gap(l,8);
    }
    private void showSettings(){if(busy||resultAnimating)return;if(selected.isEmpty()){showGallery();return;}showCompact(false);}
    private void showCompact(boolean result){
        clearPrism();phase=result?RESULT:SETTINGS;cancelThumbs();LinearLayout l=root();studioHeader(l,result);LinearLayout b=body(l);
        compactQuality.clear();studioMarks.clear();
        if(!selected.containsKey(previewKey))previewKey=selected.isEmpty()?"":key(selected.values().iterator().next());
        studioFrame=new FrameLayout(this);studioFrame.setBackground(shape(card,22));studioFrame.setClipToOutline(true);compactPreview=studioFrame;
        studioImage=new ImageView(this);studioImage.setScaleType(ImageView.ScaleType.FIT_CENTER);studioImage.setContentDescription(tr("Selected photo preview"));studioFrame.addView(studioImage,new FrameLayout.LayoutParams(-1,-1));
        studioBadge=center("✓",23,0xffffffff,true);studioBadge.setBackground(shape(blue,22));FrameLayout.LayoutParams badge=new FrameLayout.LayoutParams(dp(42),dp(42),Gravity.BOTTOM|Gravity.END);badge.setMargins(dp(10),dp(10),dp(12),dp(12));studioFrame.addView(studioBadge,badge);studioBadge.setVisibility(View.GONE);
        Configuration cfg=getResources().getConfiguration();int previewHeight=Math.max(150,Math.min(320,(int)(cfg.screenHeightDp*.35f)));add(b,studioFrame,-1,dp(previewHeight));gap(b,10);
        LinearLayout details=row(),copy=col();studioName=text("",14,ink,true);studioName.setMaxLines(1);studioName.setEllipsize(android.text.TextUtils.TruncateAt.END);add(copy,studioName,-1,-2);gap(copy,4);studioMeta=text("",11,gray,false);add(copy,studioMeta,-1,-2);weight(details,copy);gap(details,8);studioSize=text("",18,ink,true);add(details,studioSize,-2,-2);add(b,details,-1,-2);gap(b,10);
        HorizontalScrollView stripScroll=new HorizontalScrollView(this);stripScroll.setHorizontalScrollBarEnabled(false);LinearLayout strip=row();int n=0;for(PhotoCompressionEngine.Source source:selected.values()){
            if(n++>=MAX)break;if(n>1)gap(strip,7);String id=key(source);FrameLayout tile=new FrameLayout(this);tile.setBackground(shape(pale,10));tile.setClipToOutline(true);ImageView im=new ImageView(this);im.setScaleType(ImageView.ScaleType.CENTER_CROP);tile.addView(im,new FrameLayout.LayoutParams(-1,-1));
            TextView mark=center("✓",12,0xffffffff,true);mark.setBackground(shape(blue,10));FrameLayout.LayoutParams mp=new FrameLayout.LayoutParams(dp(21),dp(21),Gravity.TOP|Gravity.END);mp.setMargins(0,dp(3),dp(3),0);tile.addView(mark,mp);studioMarks.put(id,mark);tile.setContentDescription(source.name+", "+size(source.bytes));tile.setClickable(true);tile.setFocusable(true);tile.setOnClickListener(v->{if(!busy&&!resultAnimating)showStudioImage(id,phase==RESULT);});add(strip,tile,dp(62),dp(62));studioThumbnail(im,source,result,144);
        }
        if(!result&&selected.size()<MAX){gap(strip,7);TextView plus=button("+",blue,pale,this::chooseStudioPhotos);plus.setTextSize(25);plus.setContentDescription(tr("Add photos"));add(strip,plus,dp(62),dp(62));}
        stripScroll.addView(strip,new HorizontalScrollView.LayoutParams(-2,-2));add(b,stripScroll,-1,-2);gap(b,12);
        LinearLayout qualityHeader=row();weight(qualityHeader,text("Compression quality",14,ink,true));TextView outputFormat=button(format.label+" ▾",blue,card,()->{if(phase!=SETTINGS||busy||resultAnimating)return;PhotoCompressionEngine.Format[] fs=PhotoCompressionEngine.Format.values();String[] labels=new String[fs.length];for(int k=0;k<fs.length;k++)labels[k]=fs[k].label;dialog().setTitle("Output format").setSingleChoiceItems(labels,format.ordinal(),(a,w)->{format=fs[w];a.dismiss();showSettings();}).setNegativeButton("Cancel",null).show();});compactFormat=outputFormat;outputFormat.setEnabled(!result);add(qualityHeader,outputFormat,-2,dp(36));add(b,qualityHeader,-1,-2);gap(b,4);
        LinearLayout options=row();PhotoCompressionEngine.Preset[] ordered={PhotoCompressionEngine.Preset.SMALL,PhotoCompressionEngine.Preset.BALANCED,PhotoCompressionEngine.Preset.HIGH};String[] shortNames={"High","Balanced","Small"};int optionIndex=0;for(PhotoCompressionEngine.Preset q:ordered){if(optionIndex++>0)gap(options,4);boolean chosen=preset==q;TextView chip=button(shortNames[q.ordinal()],chosen?0xffffffff:ink,chosen?blue:card,()->{if(phase==SETTINGS&&!busy&&!resultAnimating){preset=q;showSettings();}});chip.setBackground(UiKit.ripple(this,chosen?UiPolish.CTA_BLUE:card,12,dark));chip.setPadding(dp(4),dp(4),dp(4),dp(4));chip.setTextSize(13);chip.setSelected(chosen);chip.setEnabled(!result);chip.setContentDescription(tr(q.label));compactQuality.add(chip);chip.setMinHeight(dp(48));options.addView(chip,new LinearLayout.LayoutParams(0,-2,1));}add(b,options,-1,-2);gap(b,6);add(b,text(preset==PhotoCompressionEngine.Preset.SMALL?"Maximum size reduction":preset==PhotoCompressionEngine.Preset.BALANCED?"Balanced quality and storage savings":"Prioritize image detail",11,gray,false),-1,-2);gap(b,10);
        long before=total(),after=estimated();if(result){before=0;after=0;for(PhotoCompressionEngine.Output o:outputs){before+=o.source.bytes;after+=o.bytes;}}
        LinearLayout estimate=block(),sizes=row(),left=col(),right=col();add(left,text("Original",12,gray,false),-1,-2);gap(left,4);compactOriginal=text(result&&outputs.isEmpty()?"—":size(before),23,ink,true);add(left,compactOriginal,-1,-2);weight(sizes,left);add(sizes,text("→",22,gray,false),-2,-2);gap(sizes,9);right.setGravity(Gravity.END);compactOutputLabel=text(result?"Actual output":"Estimated",12,gray,false);add(right,compactOutputLabel,-2,-2);gap(right,4);compactOutput=text(result&&outputs.isEmpty()?"—":(result?"":"~")+size(after),23,blue,true);add(right,compactOutput,-2,-2);weight(sizes,right);add(estimate,sizes,-1,-2);gap(estimate,10);compactBar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);compactBar.setMax(1000);compactBar.setProgress((int)Math.min(1000,1000d*after/Math.max(1,Math.max(before,after))));compactBar.setProgressTintList(ColorStateList.valueOf(blue));add(estimate,compactBar,-1,dp(6));gap(estimate,7);
        String reduction=result&&outputs.isEmpty()?"No output created":after<before?Math.round(100d*(before-after)/Math.max(1,before))+"% "+(result?"smaller":"estimated smaller"):"Output not smaller";compactReduction=center(reduction,13,after<before?green:gray,true);add(estimate,compactReduction,-1,-2);gap(estimate,4);compactEstimateHint=center("Estimate only · actual size varies",11,gray,false);compactEstimateHint.setVisibility(result?View.GONE:View.VISIBLE);add(estimate,compactEstimateHint,-1,-2);add(b,estimate,-1,-2);
        compactExtras=col();add(b,compactExtras,-1,-2);gap(l,10);compactAction=button("Compress photos",0xffffffff,blue,this::compactAction);compactAction.setMinHeight(dp(52));add(l,compactAction,-1,-2);compactCancel=button("Cancel",blue,card,this::confirmCancel);compactCancel.setVisibility(View.GONE);add(l,compactCancel,-1,dp(48));bindCompact(result);
        foot(l,"Original stays safe · Saved copies use additional space");setContentView(l);if(!previewKey.isEmpty())showStudioImage(previewKey,result);
    }
    private void compactAction(){
        if(busy||resultAnimating)return;
        if(phase==SETTINGS)startCompression();else if(phase==RESULT){if(!unsaved().isEmpty())save();else if(outputs.isEmpty())showSettings();else newBatch();}
    }
    private void bindCompact(boolean result){
        if(compactAction==null||compactExtras==null)return;
        long before=total(),after=estimated();if(result){before=0;after=0;for(PhotoCompressionEngine.Output o:outputs){before+=o.source.bytes;after+=o.bytes;}}
        compactOriginal.setText(result&&outputs.isEmpty()?"—":size(before));compactOutputLabel.setText(tr(result?"Actual output":"Estimated"));compactOutput.setText(result&&outputs.isEmpty()?"—":(result?"":"~")+size(after));
        compactBar.setIndeterminate(false);compactBar.setProgress((int)Math.min(1000,1000d*after/Math.max(1,Math.max(before,after))));
        compactReduction.setText(result&&outputs.isEmpty()?tr("No output created"):after<before?Math.round(100d*(before-after)/Math.max(1,before))+"% "+tr(result?"smaller":"estimated smaller"):tr("Output not smaller"));compactReduction.setTextColor(after<before?green:gray);compactEstimateHint.setVisibility(result?View.GONE:View.VISIBLE);
        for(TextView chip:compactQuality)chip.setEnabled(!result);if(compactFormat!=null)compactFormat.setEnabled(!result);
        compactExtras.removeAllViews();if(result){gap(compactExtras,7);add(compactExtras,text(outputs.size()+" of "+batchCount+" compressed"+(savedCount()>0?" · "+savedCount()+" saved":""),12,gray,false),-1,-2);
            if(!failures.isEmpty()){gap(compactExtras,4);add(compactExtras,button(failures.size()+" failed · Details",red,card,()->dialog().setTitle("Compression failures").setItems(failures.toArray(new String[0]),null).setPositiveButton("Done",null).show()),-1,dp(40));}
            if(savedCount()>0){gap(compactExtras,5);add(compactExtras,button("Share saved photos",blue,card,this::share),-1,dp(40));}
        }else{gap(compactExtras,6);add(compactExtras,text("Copies re-encoded without original metadata. Animated images unsupported.",11,gray,false),-1,-2);if(format==PhotoCompressionEngine.Format.JPEG)add(compactExtras,text("Transparent areas become white.",11,gray,false),-1,-2);}
        compactAction.setText(tr(!result?"Compress photos":!unsaved().isEmpty()?unsaved().size()==1?"Save Photo":"Save "+unsaved().size()+" Photos":outputs.isEmpty()?"Try again":"Compress more"));compactAction.setEnabled(!busy&&!resultAnimating&&!folderPending);compactAction.setAlpha(busy?.65f:1f);if(studioAdd!=null)studioAdd.setEnabled(!busy&&!resultAnimating);if(compactCancel!=null)compactCancel.setVisibility(View.GONE);
    }
    private void compressProgress(int done){
        if(compactAction==null)return;if(studioAdd!=null)studioAdd.setEnabled(false);for(TextView chip:compactQuality)chip.setEnabled(false);if(compactFormat!=null)compactFormat.setEnabled(false);if(compactCancel!=null){compactCancel.setVisibility(View.VISIBLE);compactCancel.setEnabled(true);}compactAction.setEnabled(false);compactAction.setText(tr("Compressing…")+(batchCount>1?" "+done+" / "+batchCount:""));compactOutputLabel.setText(tr("Compressing"));compactOutput.setText("—");compactBar.setIndeterminate(done==0);if(done>0)compactBar.setProgress((int)(1000L*done/Math.max(1,batchCount)));
        compactReduction.setText(tr("Processing on your device"));compactReduction.setTextColor(blue);compactEstimateHint.setVisibility(View.GONE);
    }
    private void startCompression(){
        if(busy||resultAnimating||!foreground||selected.size()<1||selected.size()>MAX)return;if(selected.values().stream().anyMatch(x->x.original!=null)&&!AccessDecision.sameScope(galleryAccess,ToolAccess.mediaMask(this),ToolAccess.PHOTOS)){toast("Photo access changed. Select photos again.");loadGallery();return;}cancelThumbs();clearPrism();clearOutputs();batchCount=selected.size();completedCount=0;busy=true;phase=ENCODING;final int token=++epoch;List<PhotoCompressionEngine.Source> input=new ArrayList<>(selected.values());PhotoCompressionEngine.Preset q=preset;PhotoCompressionEngine.Format f=format;compressProgress(0);FrameLayout content=findViewById(android.R.id.content);if(content!=null){compressFx=new PrismCompressOverlay(this,compactPreview);content.addView(compressFx,new FrameLayout.LayoutParams(-1,-1));compressFx.start();}
        task=io.submit(()->{
            for(int index=0;index<input.size();index++){if(Thread.currentThread().isInterrupted())return;PhotoCompressionEngine.Source s=input.get(index);final int pos=index;
                runOnUiThread(()->{if(!destroyed&&token==epoch)compressProgress(pos);});
                PhotoCompressionEngine.Output out=null;String errorText=null;
                try{if(!PreviewWork.storageBudget(new StatFs(getCacheDir().getAbsolutePath()).getAvailableBytes(),0,16L*1024*1024))throw new IOException("Not enough free space");out=PhotoCompressionEngine.compress(this,s,q,f);}
                catch(Exception|OutOfMemoryError e){errorText=e instanceof IOException&&e.getMessage()!=null?e.getMessage():"Unsupported or unreadable photo";}
                final PhotoCompressionEngine.Output result=out;final String failure=errorText;
                if(Thread.currentThread().isInterrupted()){if(result!=null)result.file.delete();return;}
                runOnUiThread(()->{if(destroyed||token!=epoch){if(result!=null)result.file.delete();return;}if(result!=null)outputs.add(result);else failures.add(s.name+" — "+failure);completedCount=pos+1;compressProgress(completedCount);});
            }
            runOnUiThread(()->{if(destroyed||token!=epoch)return;busy=false;resultAnimating=true;if(compactCancel!=null)compactCancel.setEnabled(false);Runnable done=()->{if(destroyed||token!=epoch)return;stopCompressFx();resultAnimating=false;phase=RESULT;bindCompact(true);if(!outputs.isEmpty()){if(studioOutput(previewKey)==null)previewKey=key(outputs.get(0).source);showStudioImage(previewKey,true);if(studioBadge!=null&&android.animation.ValueAnimator.areAnimatorsEnabled()){studioBadge.setScaleX(.7f);studioBadge.setScaleY(.7f);studioBadge.animate().scaleX(1).scaleY(1).setDuration(240).setInterpolator(new android.view.animation.OvershootInterpolator(.65f)).start();}}prismNotice(outputs.isEmpty()?"No photos compressed":failures.isEmpty()?"Compression complete":"Compression partially complete");};if(outputs.isEmpty()||compressFx==null||!foreground)done.run();else compressFx.finish(done);});
        });
    }
    private void showProgress(){LinearLayout l=root();header(l,"Compressing photos",false);LinearLayout b=body(l);ring=new Ring();add(b,ring,-1,dp(220));gap(b,9);add(b,center("Making memories lighter.",24,ink,true),-1,-2);gap(b,7);progressTitle=center("Preparing photos…",14,gray,false);progressDetail=center("0 of "+batchCount+" photos",12,gray,false);add(b,progressTitle,-1,-2);gap(b,4);add(b,progressDetail,-1,-2);gap(b,12);
        progressBar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progressBar.setMax(batchCount);progressBar.setProgressTintList(ColorStateList.valueOf(blue));add(b,progressBar,-1,dp(6));gap(b,14);progressRows=block();add(b,progressRows,-1,-2);gap(l,8);add(l,button("Cancel",ink,card,this::confirmCancel),-1,dp(50));foot(l,"Processing privately on your device.");setContentView(l);}
    private void updateProgress(int done,String title,String detail){if(phase!=ENCODING)return;progressTitle.setText(detail==null?title:"Processed "+done+" of "+batchCount);progressDetail.setText(done+" of "+batchCount+" photos");progressBar.setProgress(done);ring.set(done,batchCount);
        if(detail!=null){LinearLayout line=col();add(line,text(title,13,ink,true),-1,-2);gap(line,4);add(line,text(detail,12,detail.startsWith("Skipped")?red:green,false),-1,-2);gap(line,10);progressRows.addView(line,0);while(progressRows.getChildCount()>5)progressRows.removeViewAt(progressRows.getChildCount()-1);}}
    private final class Ring extends View{private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);int done=0,total=1;Ring(){super(PhotoCompressorActivity.this);}void set(int d,int t){done=d;total=Math.max(1,t);setContentDescription(done+" of "+total+" processed");invalidate();}
        @Override protected void onDraw(Canvas c){super.onDraw(c);float x=getWidth()/2f,y=getHeight()/2f,r=Math.max(1,Math.min(x,y)-dp(15));p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(10));p.setStrokeCap(Paint.Cap.ROUND);p.setColor(dark?0xff38383c:0xffe2e5eb);c.drawCircle(x,y,r,p);p.setColor(blue);c.drawArc(x-r,y-r,x+r,y+r,-90,360f*done/total,false,p);p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(dp(43));p.setColor(ink);c.drawText(Math.round(100f*done/total)+"%",x,y+dp(14),p);p.setTypeface(Typeface.DEFAULT);p.setTextSize(dp(12));p.setColor(gray);c.drawText("Optimizing",x,y-dp(32),p);}}
    private void confirmCancel(){dialog().setTitle("Cancel compression?").setMessage("Unsaved copies will be discarded. Original photos stay unchanged.").setNegativeButton("Continue",null).setPositiveButton("Cancel compression",(d,w)->{if(phase==ENCODING&&busy){cancelBatch();showSettings();}}).show();}
    private void cancelBatch(){clearPrism();epoch++;if(task!=null)task.cancel(true);busy=false;clearOutputs();}
    private void clearOutputs(){for(PhotoCompressionEngine.Output o:outputs)o.file.delete();outputs.clear();failures.clear();pendingTrash.clear();batchCount=0;completedCount=0;}
    private List<PhotoCompressionEngine.Output> unsaved(){List<PhotoCompressionEngine.Output> list=new ArrayList<>();for(PhotoCompressionEngine.Output o:outputs)if(o.saved==null)list.add(o);return list;}
    private int savedCount(){int n=0;for(PhotoCompressionEngine.Output o:outputs)if(o.saved!=null)n++;return n;}
    private void showResult(){showCompact(true);}
    private void sizeRow(LinearLayout l,String s,long value,long max,int tint){LinearLayout r=row();weight(r,text(s,13,gray,false));add(r,text(size(value),15,ink,true),-2,-2);add(l,r,-1,-2);gap(l,6);bar(l,value,max,tint);}
    private void save(){if(busy||folderPending||unsaved().isEmpty())return;if(Build.VERSION.SDK_INT>=29){saveTo(null);return;}Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);try{folderPending=true;compactAction.setEnabled(false);startActivityForResult(i,FOLDER);}catch(ActivityNotFoundException|SecurityException e){folderPending=false;bindCompact(true);toast("No save folder available");}}
    private void saveTo(Uri tree){
        if(busy||destroyed||phase!=RESULT)return;List<PhotoCompressionEngine.Output> batch=unsaved();if(batch.isEmpty())return;busy=true;final int token=++epoch;if(compactAction!=null){compactAction.setText(tr("Saving photos…"));compactAction.setEnabled(false);}if(studioAdd!=null)studioAdd.setEnabled(false);if(compactBar!=null)compactBar.setIndeterminate(true);
        task=io.submit(()->{int success=0,failed=0;long before=0,after=0;Map<PhotoCompressionEngine.Output,Uri> copies=new LinkedHashMap<>();
            for(PhotoCompressionEngine.Output o:batch){if(Thread.currentThread().isInterrupted())break;try{Uri uri=PhotoCompressionEngine.save(this,o,tree);copies.put(o,uri);success++;before+=o.source.bytes;after+=o.bytes;}catch(Exception|OutOfMemoryError e){failed++;}final int processed=success+failed;runOnUiThread(()->{if(!destroyed&&token==epoch&&compactAction!=null){compactAction.setText(tr("Saving photos…")+" "+processed+" / "+batch.size());if(compactBar!=null){compactBar.setIndeterminate(false);compactBar.setProgress((int)(1000L*processed/batch.size()));}}});}
            boolean logged=success==0||history.add(null,"photo_compression","Photos compressed","Saved "+success+" copies · "+size(before)+" → "+size(after),0,success,false);final int ok=success,bad=failed;runOnUiThread(()->{if(destroyed||token!=epoch)return;for(Map.Entry<PhotoCompressionEngine.Output,Uri> copy:copies.entrySet()){copy.getKey().saved=copy.getValue();copy.getKey().gallerySaved=tree==null;}verifiedSessionCopies=AgentActionReceipt.add(verifiedSessionCopies,ok);publishAgentReceipt();busy=false;clearPrism();phase=RESULT;bindCompact(true);if(!previewKey.isEmpty())showStudioImage(previewKey,true);prismNotice(ok+" saved"+(bad>0?" · "+bad+" not saved":"")+(!logged?" · History unavailable":""));});
        });
    }
    private List<PhotoCompressionEngine.Output> eligibleOutputs(){List<PhotoCompressionEngine.Output> list=new ArrayList<>();if(Build.VERSION.SDK_INT<30)return list;for(PhotoCompressionEngine.Output o:outputs){SmartMediaScan.Item i=o.source.original;if(o.saved!=null&&o.gallerySaved&&!o.trashed&&o.bytes<o.source.bytes&&i!=null&&!i.protectedItem&&!o.source.version.isEmpty())list.add(o);}return list;}
    private void confirmRemoval(){
        if(busy)return;List<PhotoCompressionEngine.Output> list=eligibleOutputs();if(list.isEmpty())return;
        String[] names=new String[list.size()];boolean[] checked=new boolean[list.size()];for(int i=0;i<list.size();i++){PhotoCompressionEngine.Output o=list.get(i);names[i]=o.source.name+" · "+size(o.source.bytes)+" → "+size(o.bytes);}
        dialog().setTitle("Select originals to move to Trash").setMultiChoiceItems(names,checked,(d,w,c)->checked[w]=c).setNegativeButton("Keep originals",null).setPositiveButton("Continue",(d,w)->{List<PhotoCompressionEngine.Output> chosen=new ArrayList<>();for(int i=0;i<list.size();i++)if(checked[i])chosen.add(list.get(i));if(chosen.isEmpty()){toast("No originals selected");return;}dialog().setTitle("Keep your compressed copies?").setMessage("You are choosing to move "+chosen.size()+" original photos to Android Trash. Compressed copies may have less detail or metadata. Android will ask for separate approval.").setNegativeButton("Cancel",null).setPositiveButton("Verify and continue",(a,b)->verifyRemoval(chosen)).show();}).show();
    }
    private void verifyRemoval(List<PhotoCompressionEngine.Output> chosen){
        if(busy||Build.VERSION.SDK_INT<30)return;busy=true;status("Verifying saved copies and protection…");final int token=++epoch;
        task=io.submit(()->{List<Uri> approved=new ArrayList<>();try{
            if(!SmartMediaScan.hasPhotoAccess(this))throw new IOException("Photo access changed");SmartMediaScan.Gallery fresh=new SmartMediaScan(this,prefs,new ProtectedFiles(this),new ProtectedFolders(this)).gallery();Map<String,SmartMediaScan.Item> current=new HashMap<>();for(SmartMediaScan.Item i:fresh.items)current.put(i.uri.toString(),i);
            for(PhotoCompressionEngine.Output o:chosen){SmartMediaScan.Item old=o.source.original,now=current.get(o.source.uri.toString());if(old==null||old.volume==null||!o.source.version.equals(MediaStore.getVersion(this,old.volume))||!SmartMediaScan.sameGalleryItem(old,now)||!PhotoCompressionEngine.matches(this,o)||!MessageDigest.isEqual(o.inputHash,PhotoCompressionEngine.hash(this,o.source.uri)))continue;approved.add(old.uri);}
        }catch(Exception e){approved.clear();}
        if(approved.size()==chosen.size())try{SmartMediaScan.Gallery last=new SmartMediaScan(this,prefs,new ProtectedFiles(this),new ProtectedFolders(this)).gallery();Map<String,SmartMediaScan.Item> finalItems=new HashMap<>();for(SmartMediaScan.Item i:last.items)finalItems.put(i.uri.toString(),i);for(PhotoCompressionEngine.Output o:chosen)if(!SmartMediaScan.sameGalleryItem(o.source.original,finalItems.get(o.source.uri.toString()))||!o.source.version.equals(MediaStore.getVersion(this,o.source.original.volume)))throw new IOException("Original changed");}catch(Exception e){approved.clear();}
        final List<Uri> verified=approved;runOnUiThread(()->{if(destroyed||token!=epoch)return;busy=false;if(!foreground||verified.size()!=chosen.size()||!SmartMediaScan.hasPhotoAccess(this)){showResult();toast("Originals kept: a copy, source or protection changed.");return;}try{PendingIntent request=MediaStore.createTrashRequest(getContentResolver(),verified,true);pendingTrash.clear();pendingTrash.addAll(verified);List<SmartMediaScan.Item> originals=new ArrayList<>();for(PhotoCompressionEngine.Output o:chosen)originals.add(o.source.original);cleanupReceipt=CleanupReceipt.capture(this,"Compressed photo originals",verified,originals);trashPending=true;startIntentSenderForResult(request.getIntentSender(),TRASH,null,0,0,0);}catch(Exception e){trashPending=false;cleanupReceipt=null;pendingTrash.clear();showResult();toast("Android Trash approval unavailable");}});
        });
    }
    private void share(){if(busy||folderPending||resultAnimating)return;ArrayList<Uri> uris=new ArrayList<>();for(PhotoCompressionEngine.Output o:outputs)if(o.saved!=null)uris.add(o.saved);if(uris.isEmpty())return;Intent i=new Intent(uris.size()==1?Intent.ACTION_SEND:Intent.ACTION_SEND_MULTIPLE);i.setType("image/*");if(uris.size()==1)i.putExtra(Intent.EXTRA_STREAM,uris.get(0));else i.putParcelableArrayListExtra(Intent.EXTRA_STREAM,uris);ClipData clip=ClipData.newRawUri("Compressed photo",uris.get(0));for(int n=1;n<uris.size();n++)clip.addItem(new ClipData.Item(uris.get(n)));i.setClipData(clip);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);try{startActivity(Intent.createChooser(i,"Share compressed photos"));}catch(ActivityNotFoundException e){toast("No sharing app available");}}
    private void showHistory(){if(busy)return;phase=HISTORY;cancelThumbs();LinearLayout l=root();header(l,"Compression history",false);LinearLayout b=body(l);int n=0;for(ActivityHistory.Entry e:history.entries())if("photo_compression".equals(e.category)){LinearLayout box=block();add(box,text(e.title,15,ink,true),-1,-2);gap(box,6);add(box,text(e.detail,12,gray,false),-1,-2);gap(box,5);add(box,text(android.text.format.DateFormat.getMediumDateFormat(this).format(new Date(e.timestamp)),12,gray,false),-1,-2);add(b,box,-1,-2);gap(b,9);n++;}if(n==0){LinearLayout box=block();add(box,center("No compressed photos yet",17,ink,true),-1,dp(46));add(box,center("Successful saves appear here.",13,gray,false),-1,dp(40));add(b,box,-1,-2);}foot(l,"History records saved copies, not reclaimed storage.");setContentView(l);}
    private void newBatch(){clearOutputs();selected.clear();previewKey="";month="All photos";preset=PhotoCompressionEngine.Preset.BALANCED;format=PhotoCompressionEngine.Format.ORIGINAL;loadGallery();}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);
        if(request==ACCESS){accessReturned();return;}
        if(request==PICK){pickerPending=false;if(result==RESULT_OK&&data!=null){importPhotos(data);}else if(phase==GALLERY){refreshGallery=false;loadGallery();}return;}
        if(request==FOLDER){
            boolean expected=folderPending;folderPending=false;
            if(expected&&phase==RESULT){
                if(result==RESULT_OK&&data!=null&&data.getData()!=null)saveTo(data.getData());
                else bindCompact(true);
            }
            return;
        }
        if(request==TRASH&&trashPending&&!trashVerifying)verifyTrashResult(result==RESULT_OK);
    }
    private void verifyTrashResult(boolean approved){
        if(trashVerifying)return;trashPending=false;trashVerifying=true;trashApproved=approved;busy=true;status("Checking cleanup result…");
        CleanupReceipt.verifyAsync(this,cleanupReceipt,approved,verified->{if(destroyed)return;cleanupReceipt=null;trashVerifying=false;trashApproved=false;busy=false;for(PhotoCompressionEngine.Output o:outputs)if(verified.confirmed.contains(o.source.uri.toString()))o.trashed=true;pendingTrash.clear();toast(verified.detail()+(verified.logged?"":" History could not be saved."));if(outputs.isEmpty())loadGallery();else showResult();});
    }
    @Override public void onBackPressed(){if(trashPending||resultAnimating||folderPending||pickerPending)return;if(busy){if(phase==ENCODING)confirmCancel();else toast("Current operation is finishing");return;}if(phase==HISTORY||phase==SETTINGS){showGallery();return;}if(phase==RESULT){if(unsaved().isEmpty()){newBatch();return;}dialog().setTitle("Discard unsaved copies?").setMessage("Saved copies and originals stay unchanged.").setNegativeButton("Stay",null).setPositiveButton("Discard",(d,w)->{clearOutputs();showSettings();}).show();return;}finish();}
    @Override protected void onResume(){super.onResume();foreground=true;
        if((refreshGallery||!AccessDecision.sameScope(galleryAccess,ToolAccess.mediaMask(this),ToolAccess.PHOTOS))&&!pickerPending&&!accessPending&&!busy&&!trashPending&&phase==GALLERY&&!loading){refreshGallery=false;loadGallery();}
    }
    @Override protected void onPause(){foreground=false;super.onPause();}
    @Override protected void onStop(){super.onStop();if(phase==ENCODING&&isFinishing())cancelBatch();if(phase==GALLERY&&!busy&&!accessPending&&!trashPending&&!pickerPending){cancelThumbs();if(scanner!=null){scanner.cancel();scanner=null;}epoch++;loading=false;gallery.clear();months.clear();currentFilter=Collections.emptyList();refreshGallery=true;}}
    private int adaptivePreviewEdge(int requested){Runtime heap=Runtime.getRuntime();return PreviewWork.adaptiveEdge(requested,heap.maxMemory(),PreviewWork.remainingHeap(heap.maxMemory(),heap.totalMemory(),heap.freeMemory()));}
    @Override public void onTrimMemory(int level){super.onTrimMemory(level);if(level>=android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN&&!foreground){galleryThumbSignal.cancel();PreviewWork.clear(thumbnails);thumbJobs.removeIf(Future::isDone);}}
    @Override protected void onDestroy(){destroyed=true;clearPrism();epoch++;cancelThumbs();if(scanner!=null)scanner.cancel();if(task!=null)task.cancel(true);io.shutdownNow();thumbnails.shutdownNow();studioDecoder.shutdownNow();if(!rotationOwnsOutputs)clearOutputs();super.onDestroy();}
}
