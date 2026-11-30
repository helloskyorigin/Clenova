package com.clenova.app;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;

/** Local swipe review: explicit Trash action, native Android consent, verified receipt. */
public final class SwipePhotosActivity extends Activity {
    private static final int PHOTO_ACCESS=201, TRASH=202;
    private static final int REMOVE=1, KEEP=2, SKIP=3;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final java.util.concurrent.ThreadPoolExecutor previews=PreviewWork.pool(1);
    private final Map<String,Integer> decisions=new LinkedHashMap<>();
    private final ArrayDeque<SmartMediaScan.Item> undo=new ArrayDeque<>();
    private final List<SmartMediaScan.Item> items=new ArrayList<>();
    private final Map<String,String> versions=new HashMap<>(), monthsByUri=new HashMap<>();
    private SmartMediaScan job;
    private Future<?> previewTask;
    private int epoch, imageEpoch;
    private boolean dark, partial, loading, reviewing, approvedPending, permissionPending, reload, destroyed, previewReady, animating;
    private String month="All photos";
    private int bg,card,ink,muted,blue,pale,red,green;
    private AppPreferences prefs;
    private ImageView photo;
    private TextView photoStatus, removeButton;
    private CleanupReceipt cleanupReceipt;
    private LinearLayout controls;
    private SmartMediaScan.Item shown;
    private float downX,downY;
    private boolean dragging, resumed, verifying, verificationApproved;
    private FluidCleanOverlay fluid;
    private final Handler notices=new Handler(Looper.getMainLooper());
    private FrameLayout photoCard;
    private boolean entering;
    private TextView swipeHint;
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=new AppPreferences(this);
        dark=UiKit.dark(this,prefs.appearance());
        UiPolish.Palette palette=UiPolish.palette(dark);bg=palette.background;card=palette.card;ink=palette.ink;muted=palette.muted;
        blue=palette.accent;pale=palette.tint;green=palette.success;red=palette.danger;
        UiKit.systemBars(getWindow(),bg,dark);
        approvedPending=state!=null&&state.getBoolean("trash_pending");cleanupReceipt=CleanupReceipt.restore(state==null?null:state.getBundle("cleanup_receipt"));
        if(state!=null&&state.getBoolean("verifying")){verificationApproved=state.getBoolean("verification_approved");status("Swipe Photos",null);verifyTrash(verificationApproved);return;}
        if(approvedPending){status("Waiting for Android approval",null);return;}
        open();
    }
    @Override protected void onSaveInstanceState(Bundle state){super.onSaveInstanceState(state);state.putBoolean("trash_pending",approvedPending);state.putBoolean("verifying",verifying);state.putBoolean("verification_approved",verificationApproved);if(cleanupReceipt!=null)state.putBundle("cleanup_receipt",cleanupReceipt.save());}
    private void open(){if(SmartMediaScan.hasPhotoAccess(this))load();else accessScreen();}
    private String tr(String s){return AppStrings.translate(prefs.language(),s);}
    private GradientDrawable rounded(int c,int radius){return UiKit.shape(this,c,radius);}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void add(LinearLayout p,View v,int w,int h){p.addView(v,new LinearLayout.LayoutParams(w,h));}
    private void weight(LinearLayout p,View v){p.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
    private void gap(LinearLayout p,int n){add(p,new View(this),dp(n),dp(n));}
    private TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(tr(s));UiKit.typography(t,size,color,bold?600:400);return t;}
    private TextView button(String s,int color,int fill,Runnable action){
        TextView t=label(s,15,color,true);t.setGravity(Gravity.CENTER);UiKit.buttonSurface(t,fill,color,dark);t.setPadding(dp(12),dp(8),dp(12),dp(8));
        t.setClickable(true);t.setFocusable(true);t.setOnClickListener(v->action.run());return t;
    }
    private LinearLayout root(){LinearLayout l=col();l.setBackgroundColor(bg);l.setPadding(dp(UiKit.gutter(this)),dp(10),dp(UiKit.gutter(this)),dp(10));return l;}
    private void header(LinearLayout root,String title,String detail,boolean canUndo){
        LinearLayout h=row();android.widget.ImageButton back=UiKit.headerIcon(this,"back",tr("Back"),ink,dark,this::onBackPressed);add(h,back,dp(UiPolish.ICON_TARGET),dp(UiPolish.ICON_TARGET));gap(h,8);
        LinearLayout center=col();center.setGravity(Gravity.CENTER);TextView heading=label(title,20,ink,true);heading.setGravity(Gravity.CENTER);add(center,heading,-1,-2);
        if(!detail.isEmpty()){gap(center,3);TextView sub=label(detail,12,muted,false);sub.setGravity(Gravity.CENTER);add(center,sub,-1,-2);}weight(h,center);gap(h,8);
        if(canUndo){TextView b=button("☷",ink,card,this::pickMonth);b.setContentDescription(tr("Photo filters"));add(h,b,dp(UiPolish.ICON_TARGET),dp(UiPolish.ICON_TARGET));}else add(h,new View(this),dp(UiPolish.ICON_TARGET),dp(UiPolish.ICON_TARGET));
        add(root,h,-1,dp(UiPolish.HEADER_HEIGHT));gap(root,8);
    }
    private void status(String text,Runnable retry){
        LinearLayout l=root();header(l,"Swipe Photos","",false);LinearLayout body=col();body.setGravity(Gravity.CENTER);
        TextView t=label(text,16,ink,false);t.setGravity(Gravity.CENTER);add(body,t,-1,-2);
        if(retry!=null){gap(body,18);add(body,button("Try again",0xffffffff,blue,retry),-1,dp(50));}
        l.addView(body,new LinearLayout.LayoutParams(-1,0,1));setContentView(l);
    }
    private void accessScreen(){
        LinearLayout l=root();header(l,"Swipe Photos","",false);LinearLayout body=col();body.setGravity(Gravity.CENTER);
        TextView title=label("Review your photos",24,ink,true);title.setGravity(Gravity.CENTER);add(body,title,-1,-2);gap(body,10);
        TextView detail=label("Allow photo access to review your gallery. Nothing is uploaded or removed automatically.",15,muted,false);detail.setGravity(Gravity.CENTER);add(body,detail,-1,-2);gap(body,22);
        add(body,button("Allow photo access",0xffffffff,blue,this::askPermission),-1,dp(50));gap(body,10);
        add(body,button("Open Android settings",blue,card,()->{if(permissionPending)return;permissionPending=true;if(!ToolAccess.openSettings(this,PHOTO_ACCESS)){permissionPending=false;toast("Android settings unavailable");}}),-1,dp(48));
        l.addView(body,new LinearLayout.LayoutParams(-1,0,1));setContentView(l);
    }
    private void askPermission(){
        if(permissionPending||approvedPending||verifying)return;boolean reselect=ToolAccess.canReselect(this,ToolAccess.PHOTOS);if(ToolAccess.has(this,ToolAccess.PHOTOS)&&!reselect){load();return;}
        permissionPending=true;if(!(reselect?ToolAccess.launchReselection(this,ToolAccess.PHOTOS,PHOTO_ACCESS):ToolAccess.launch(this,ToolAccess.PHOTOS,PHOTO_ACCESS))){permissionPending=false;toast("Could not open photo access");}
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
        super.onRequestPermissionsResult(request,permissions,results);if(request!=PHOTO_ACCESS)return;
        permissionPending=false;reload=false;open();
    }
    private SmartMediaScan scan(){return new SmartMediaScan(this,prefs,new ProtectedFiles(this),new ProtectedFolders(this));}
    private void cancelWork(){clearFluid();epoch++;imageEpoch++;if(job!=null){job.cancel();job=null;}if(previewTask!=null){previewTask.cancel(true);previewTask=null;}previews.purge();loading=false;animating=false;previewReady=false;}
    private void clear(){cancelWork();items.clear();decisions.clear();undo.clear();versions.clear();monthsByUri.clear();shown=null;reviewing=false;month="All photos";}
    private void load(){
        clear();loading=true;status("Loading your photos…",null);final int token=epoch,access=ToolAccess.mediaMask(this);final SmartMediaScan current=scan();job=current;
        worker.execute(()->{try{
            Map<String,String> snapshot=new HashMap<>();
            if(Build.VERSION.SDK_INT>=30)for(String volume:MediaStore.getExternalVolumeNames(this)){try{snapshot.put(volume,MediaStore.getVersion(this,volume));}catch(RuntimeException e){snapshot.put(volume,"");}}
            SmartMediaScan.Gallery result=current.gallery();
            if(Build.VERSION.SDK_INT>=30)for(String volume:new ArrayList<>(snapshot.keySet())){try{if(!snapshot.get(volume).equals(MediaStore.getVersion(this,volume)))snapshot.put(volume,"");}catch(RuntimeException e){snapshot.put(volume,"");}}
            runOnUiThread(()->{if(destroyed||token!=epoch)return;job=null;loading=false;if(!AccessDecision.sameScope(access,ToolAccess.mediaMask(this),ToolAccess.PHOTOS)||!SmartMediaScan.hasPhotoAccess(this)){open();return;}items.addAll(result.items);versions.putAll(snapshot);partial=result.partial;render();});
        }catch(Exception e){runOnUiThread(()->{if(destroyed||token!=epoch)return;job=null;loading=false;if(!SmartMediaScan.hasPhotoAccess(this))accessScreen();else status("Could not read your photos.",this::load);});}});
    }
    private String key(SmartMediaScan.Item i){return i.uri.toString();}
    private String monthOf(SmartMediaScan.Item i){return monthsByUri.computeIfAbsent(key(i),k->i.modified<=0?"Unknown date":new SimpleDateFormat("MMMM yyyy",Locale.getDefault()).format(new Date(i.modified)));}
    private String date(SmartMediaScan.Item i){return i.modified<=0?"Unknown date":new SimpleDateFormat("d MMMM · h:mm a",Locale.getDefault()).format(new Date(i.modified));}
    private String size(long bytes){return bytes>=1073741824L?String.format(Locale.getDefault(),"%.2f GB",bytes/1073741824d):bytes>=1048576?String.format(Locale.getDefault(),"%.1f MB",bytes/1048576d):String.format(Locale.getDefault(),"%.0f KB",bytes/1024d);}
    private List<SmartMediaScan.Item> group(){List<SmartMediaScan.Item> out=new ArrayList<>();for(SmartMediaScan.Item i:items)if(month.equals("All photos")||month.equals(monthOf(i)))out.add(i);return out;}
    private boolean eligible(SmartMediaScan.Item i){return Build.VERSION.SDK_INT>=30&&!i.protectedItem&&i.generation>0&&i.addedGeneration>0&&!i.storeVersion.isEmpty()&&i.volume!=null&&i.path!=null&&!versions.getOrDefault(i.volume,"").isEmpty();}
    private void pickMonth(){
        if(animating||loading||approvedPending||verifying)return;
        LinkedHashSet<String> set=new LinkedHashSet<>();set.add("All photos");for(SmartMediaScan.Item i:items)set.add(monthOf(i));
        String[] months=set.toArray(new String[0]);new AlertDialog.Builder(this,dialogTheme()).setTitle("Choose month").setSingleChoiceItems(months,Arrays.asList(months).indexOf(month),(d,w)->{month=months[w];d.dismiss();render();}).setNegativeButton("Cancel",null).show();
    }
    private int dialogTheme(){return dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert;}
    private void clearFluid(){notices.removeCallbacksAndMessages(null);if(fluid!=null){fluid.dispose();fluid=null;}}
    private void fluidStatus(String message){
        FrameLayout host=findViewById(android.R.id.content);if(host==null)return;
        if(fluid==null||fluid.getParent()!=host){clearFluid();fluid=new FluidCleanOverlay(this);host.addView(fluid,new FrameLayout.LayoutParams(-1,-1));}
        notices.removeCallbacksAndMessages(null);fluid.setClickable(true);fluid.setFocusable(true);fluid.status(tr(message));
    }
    private void fluidNotice(String message){clearFluid();FrameLayout host=findViewById(android.R.id.content);if(host==null)return;fluid=new FluidCleanOverlay(this);host.addView(fluid,new FrameLayout.LayoutParams(-1,-1));FluidCleanOverlay current=fluid;current.quietNotice(tr(message));current.setClickable(false);current.setFocusable(false);notices.postDelayed(()->{if(fluid==current)clearFluid();},2200);}
    private int countDecision(int action){int count=0;for(Integer value:decisions.values())if(value==action)count++;return count;}
    private void render(){
        if(destroyed||loading||approvedPending||verifying)return;clearFluid();reviewing=false;imageEpoch++;if(previewTask!=null)previewTask.cancel(true);previewReady=false;animating=false;shown=null;
        List<SmartMediaScan.Item> group=group();int done=0;for(SmartMediaScan.Item i:group){if(decisions.containsKey(key(i)))done++;else if(shown==null)shown=i;}
        LinearLayout l=root();header(l,"Swipe Photos","",true);final android.content.res.Configuration cfg=getResources().getConfiguration();final boolean compact=UiPolish.compactHeight(cfg.screenHeightDp,cfg.fontScale);
        LinearLayout filter=row();TextView m=button(month.equals("All photos")?"Camera Roll  ▾":month+"  ▾",ink,card,this::pickMonth);weight(filter,m);gap(filter,8);add(filter,label(Math.min(done+1,group.size())+" / "+group.size(),13,muted,true),-2,-2);add(l,filter,-1,dp(42));gap(l,6);
        ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(Math.max(1,group.size()));progress.setProgress(done);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(blue));add(l,progress,-1,dp(5));gap(l,10);
        LinearLayout metrics=row();metric(metrics,countDecision(REMOVE),"Trash",red);gap(metrics,9);metric(metrics,countDecision(KEEP),"Kept",green);add(l,metrics,-1,-2);gap(l,10);
        if(partial){add(l,label("Limited photo access or scan coverage",11,muted,false),-1,-2);gap(l,5);if(ToolAccess.canReselect(this,ToolAccess.PHOTOS)){add(l,button("Manage photo access",blue,card,()->{if(!permissionPending&&!loading&&!animating&&!reviewing){permissionPending=true;if(!ToolAccess.launchReselection(this,ToolAccess.PHOTOS,PHOTO_ACCESS)){permissionPending=false;toast("Could not open photo access");}}}),-1,dp(44));gap(l,5);}}
        if(Build.VERSION.SDK_INT<30){add(l,label("Review only on this Android version",12,muted,false),-1,-2);gap(l,5);}
        if(shown==null){
            LinearLayout empty=col();empty.setGravity(Gravity.CENTER);TextView t=label(group.isEmpty()?"No photos available":"All photos reviewed",23,ink,true);t.setGravity(Gravity.CENTER);add(empty,t,-1,-2);gap(empty,10);
            TextView detail=label(group.isEmpty()?"Try another month or change photo access.":"Choose another month or refresh your gallery.",14,muted,false);detail.setGravity(Gravity.CENTER);add(empty,detail,-1,-2);
            gap(empty,12);add(empty,button("Choose month",blue,card,this::pickMonth),-1,dp(45));gap(empty,8);add(empty,button("Refresh gallery",blue,card,this::load),-1,dp(45));
            if(compact)add(l,empty,-1,-2);else l.addView(empty,new LinearLayout.LayoutParams(-1,0,1));
        }else{
            final SmartMediaScan.Item current=shown;
            FrameLayout stack=new FrameLayout(this);stack.setClipChildren(false);stack.setClipToPadding(false);
            View backing=new View(this);backing.setBackground(rounded(card,24));FrameLayout.LayoutParams backParams=new FrameLayout.LayoutParams(-1,-1);backParams.setMargins(dp(10),dp(9),dp(10),0);stack.addView(backing,backParams);
            photoCard=new FrameLayout(this);photoCard.setBackground(rounded(card,24));photoCard.setClipToOutline(true);FluidCleanOverlay.mark(photoCard,key(current));FrameLayout.LayoutParams frontParams=new FrameLayout.LayoutParams(-1,-1);frontParams.bottomMargin=dp(9);stack.addView(photoCard,frontParams);
            photo=new ImageView(this);photo.setScaleType(ImageView.ScaleType.FIT_CENTER);photo.setContentDescription(tr("Current photo"));photoCard.addView(photo,new FrameLayout.LayoutParams(-1,-1));
            photoStatus=label("Loading photo…",15,muted,true);photoStatus.setGravity(Gravity.CENTER);photoCard.addView(photoStatus,new FrameLayout.LayoutParams(-1,-1));
            swipeHint=label("",17,0xffffffff,true);swipeHint.setGravity(Gravity.CENTER);swipeHint.setPadding(dp(16),dp(8),dp(16),dp(8));swipeHint.setVisibility(View.GONE);
            FrameLayout.LayoutParams hintParams=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);hintParams.topMargin=dp(18);photoCard.addView(swipeHint,hintParams);
            if(compact)add(l,stack,-1,dp(Math.max(160,Math.min(280,cfg.screenHeightDp/2))));else l.addView(stack,new LinearLayout.LayoutParams(-1,0,1));gap(l,6);
            LinearLayout info=row();LinearLayout copy=col();TextView name=label(current.name,14,ink,true);name.setMaxLines(1);name.setEllipsize(android.text.TextUtils.TruncateAt.END);add(copy,name,-1,-2);gap(copy,3);add(copy,label(size(current.bytes)+" · "+date(current)+(eligible(current)?"":" · Protected / read-only"),11,muted,false),-1,-2);weight(info,copy);TextView zoom=button("⤢",blue,card,()->showPreview(current));zoom.setContentDescription(tr("Expand photo"));add(info,zoom,dp(44),dp(44));add(l,info,-1,dp(48));gap(l,5);
            controls=row();controls.setGravity(Gravity.CENTER);removeButton=decisionControl(controls,"×","Trash",red,dark?0xff482529:0xffffe9ea,REMOVE);gap(controls,cfg.screenWidthDp<360?16:28);decisionControl(controls,"▧","Photo",blue,pale,SKIP);gap(controls,cfg.screenWidthDp<360?16:28);decisionControl(controls,"✓","Keep",green,dark?0xff173d2a:0xffe4f8ed,KEEP);add(l,controls,-1,-2);
            removeButton.setEnabled(false);removeButton.setAlpha(.35f);
            photo.setOnClickListener(v->{if(previewReady&&!animating)showPreview(current);});photo.setFocusable(true);photo.setOnTouchListener((v,event)->gesture(event,current));
            gap(l,7);LinearLayout hints=row();TextView left=label("← Swipe left",11,muted,false),right=label("Swipe right →",11,muted,false);weight(hints,left);right.setGravity(Gravity.END);weight(hints,right);add(l,hints,-1,-2);
        }
        if(!undo.isEmpty()){gap(l,4);TextView u=button("Undo keep",blue,card,this::undoLast);add(l,u,-1,dp(40));}
        if(compact){ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(bg);scroll.setVerticalScrollBarEnabled(false);scroll.addView(l,new ScrollView.LayoutParams(-1,-2));setContentView(scroll);}else setContentView(l);if(shown!=null){if(entering&&android.animation.ValueAnimator.areAnimatorsEnabled()){photoCard.setScaleX(.95f);photoCard.setScaleY(.95f);photoCard.setAlpha(.65f);photoCard.animate().scaleX(1).scaleY(1).alpha(1).setDuration(190).start();}entering=false;loadPhoto(shown);}
    }
    private void metric(LinearLayout parent,int count,String title,int color){
        LinearLayout tile=col();tile.setGravity(Gravity.CENTER);tile.setPadding(dp(8),dp(8),dp(8),dp(8));tile.setBackground(rounded(card,16));add(tile,label(Integer.toString(count),20,color,true),-2,-2);gap(tile,3);add(tile,label(title,12,muted,false),-2,-2);parent.addView(tile,new LinearLayout.LayoutParams(0,-2,1));
    }
    private TextView decisionControl(LinearLayout parent,String glyph,String title,int tint,int fill,int action){
        LinearLayout c=col();c.setGravity(Gravity.CENTER);TextView b=button(glyph,tint,fill,()->{if(action==SKIP){if(shown!=null&&previewReady&&!loading&&!animating)showPreview(shown);}else decide(action);});b.setBackground(rounded(fill,40));b.setTextSize(action==SKIP?24:32);b.setContentDescription(tr(title));int size=action==SKIP?44:62;add(c,b,dp(size),dp(size));gap(c,4);add(c,label(title,12,tint,true),-2,-2);add(parent,c,-2,-2);return b;
    }
    private Bitmap decode(SmartMediaScan.Item item,int requested)throws Exception{
        final int max=PreviewWork.previewEdge(requested,Runtime.getRuntime().maxMemory());
        if(Build.VERSION.SDK_INT>=28)return ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),item.uri),(decoder,info,source)->{
            int w=info.getSize().getWidth(),h=info.getSize().getHeight();float scale=Math.min(1f,max/(float)Math.max(w,h));decoder.setTargetSize(Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)));decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
        });
        BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;try(InputStream in=getContentResolver().openInputStream(item.uri)){BitmapFactory.decodeStream(in,null,o);}
        if(o.outWidth<=0||o.outHeight<=0)return null;o.inSampleSize=PreviewWork.sampleSize(o.outWidth,o.outHeight,max);o.inJustDecodeBounds=false;
        try(InputStream in=getContentResolver().openInputStream(item.uri)){return BitmapFactory.decodeStream(in,null,o);}
    }
    private void loadPhoto(SmartMediaScan.Item current){
        final int token=++imageEpoch;
        previewTask=previews.submit(()->{Bitmap b=null;try{b=decode(current,1400);}catch(Exception|OutOfMemoryError ignored){}final Bitmap bitmap=b;
            runOnUiThread(()->{if(destroyed||token!=imageEpoch||shown!=current||reviewing){if(bitmap!=null)bitmap.recycle();return;}
                previewReady=bitmap!=null;if(bitmap!=null){photo.setImageBitmap(bitmap);photoStatus.setVisibility(View.GONE);}else photoStatus.setText("Photo unavailable · Skip to continue");
                boolean enabled=previewReady&&eligible(current);removeButton.setEnabled(enabled);removeButton.setAlpha(enabled?1f:.35f);
            });});
    }
    private boolean gesture(MotionEvent e,SmartMediaScan.Item current){
        if(animating||loading||approvedPending||verifying||shown!=current||!previewReady)return false;
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:downX=e.getRawX();downY=e.getRawY();dragging=false;return true;
            case MotionEvent.ACTION_MOVE:float dx=e.getRawX()-downX;if(Math.abs(dx)>dp(12)&&Math.abs(dx)>Math.abs(e.getRawY()-downY))dragging=true;if(dragging){photoCard.setTranslationX(dx*.65f);photoCard.setRotation(Math.max(-14,Math.min(14,dx/dp(18))));photoCard.setAlpha(Math.max(.65f,1-Math.abs(dx)/(float)Math.max(1,photoCard.getWidth())));swipeHint.setText(dx>0?"KEEP":eligible(current)?"TRASH":"PROTECTED");swipeHint.setBackground(rounded(dx>0?0xff249d42:eligible(current)?0xffe23c32:0xff777777,10));swipeHint.setVisibility(View.VISIBLE);}return true;
            case MotionEvent.ACTION_UP:float delta=e.getRawX()-downX;if(dragging&&Math.abs(delta)>dp(82)){if(delta>0){decide(KEEP);return true;}if(eligible(current)){decide(REMOVE);return true;}toast("This photo is protected or read-only");}else if(!dragging)photo.performClick();
                resetDrag();return true;
            case MotionEvent.ACTION_CANCEL:resetDrag();return true;
            default:return true;
        }
    }
    private void resetDrag(){if(swipeHint!=null)swipeHint.setVisibility(View.GONE);if(photoCard!=null){photoCard.animate().cancel();photoCard.setTranslationX(0);photoCard.setRotation(0);photoCard.setAlpha(1);}dragging=false;}
    private void decide(int action){
        if(animating||reviewing||shown==null||loading||approvedPending||verifying)return;SmartMediaScan.Item current=shown;
        if(action==REMOVE){if(!previewReady||!eligible(current)){toast("Review an eligible photo first");resetDrag();return;}resetDrag();approve(current);return;}
        if(action!=KEEP)return;
        decisions.put(key(current),KEEP);undo.addLast(current);animating=true;if(swipeHint!=null){swipeHint.setText("KEEP");swipeHint.setBackground(rounded(0xff249d42,10));swipeHint.setVisibility(View.VISIBLE);}photoCard.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        final int token=imageEpoch;entering=true;
        if(!android.animation.ValueAnimator.areAnimatorsEnabled()){if(!destroyed&&token==imageEpoch)render();return;}
        photoCard.animate().translationX(photoCard.getWidth()*1.1f).rotation(14).alpha(0).setDuration(240).withEndAction(()->{if(!destroyed&&token==imageEpoch)render();}).start();
    }
    private void undoLast(){if(animating||loading||approvedPending||verifying||undo.isEmpty())return;SmartMediaScan.Item last=undo.removeLast();decisions.remove(key(last));month=monthOf(last);render();}
    private void confirmReset(){new AlertDialog.Builder(this,dialogTheme()).setTitle("Restart review?").setMessage("Your current choices will be cleared. No files will be changed.").setNegativeButton("Cancel",null).setPositiveButton("Restart",(d,w)->load()).show();}
    private void showPreview(SmartMediaScan.Item i){
        if(destroyed||loading||approvedPending||verifying||animating)return;
        LinearLayout box=col();box.setPadding(dp(12),dp(12),dp(12),dp(12));ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);add(box,image,-1,dp(Math.max(100,Math.min(420,getResources().getConfiguration().screenHeightDp-200))));
        TextView message=label(date(i)+" · "+size(i.bytes),13,muted,false);add(box,message,-1,-2);
        AlertDialog dialog=new AlertDialog.Builder(this,dialogTheme()).setTitle("Photo preview").setView(box).setPositiveButton("Done",null).create();dialog.show();
        previews.submit(()->{Bitmap b=null;try{b=decode(i,1800);}catch(Exception|OutOfMemoryError ignored){}final Bitmap bitmap=b;runOnUiThread(()->{if(!dialog.isShowing()||destroyed){if(bitmap!=null)bitmap.recycle();return;}if(bitmap!=null)image.setImageBitmap(bitmap);else message.setText("Photo unavailable");});});
    }
    private void approve(SmartMediaScan.Item request){
        if(Build.VERSION.SDK_INT<30||loading||approvedPending||verifying||!SmartMediaScan.hasPhotoAccess(this)||!eligible(request))return;
        loading=true;fluidStatus("Checking photo protection");final int token=++epoch;final SmartMediaScan current=scan();job=current;
        worker.execute(()->{try{
            SmartMediaScan.Gallery fresh=current.gallery();SmartMediaScan.Item found=null;for(SmartMediaScan.Item i:fresh.items)if(key(i).equals(key(request))){found=i;break;}
            String version=request.volume==null?"":versions.getOrDefault(request.volume,"");if(version.isEmpty()||!version.equals(MediaStore.getVersion(this,request.volume))||!SmartMediaScan.sameGalleryItem(request,found))throw new IllegalStateException("Selection changed");
            runOnUiThread(()->{if(destroyed||token!=epoch)return;job=null;loading=false;if(!resumed){clear();reload=true;return;}if(!SmartMediaScan.hasPhotoAccess(this)){clear();accessScreen();return;}
                try{PendingIntent intent=MediaStore.createTrashRequest(getContentResolver(),Collections.singletonList(request.uri),true);cleanupReceipt=CleanupReceipt.capture(this,"Swipe photos",Collections.singletonList(request.uri),Collections.singletonList(request));approvedPending=true;fluidStatus("Waiting for Android");startIntentSenderForResult(intent.getIntentSender(),TRASH,null,0,0,0);}
                catch(Exception e){approvedPending=false;cleanupReceipt=null;resetDrag();fluidNotice("Android could not open Trash approval");}
            });
        }catch(Exception e){runOnUiThread(()->{if(destroyed||token!=epoch)return;job=null;loading=false;resetDrag();fluidNotice("Photo or protection changed. Refresh gallery.");});}});
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);if(request==PHOTO_ACCESS){permissionPending=false;reload=false;open();return;}if(request!=TRASH)return;reload=false;approvedPending=false;verifyTrash(result==RESULT_OK);
    }
    private void verifyTrash(boolean approved){
        verificationApproved=approved;verifying=true;loading=true;fluidStatus("Verifying Trash");
        CleanupReceipt.verifyAsync(this,cleanupReceipt,approved,(checked,total)->{if(fluid!=null)fluid.progress(tr("Cleaning"),checked,total);},verified->{
            if(destroyed)return;
            String notice=verified.count()>0?"Photo moved to Trash":approved?"Cleanup not verified":"Trash cancelled";if(!verified.logged)notice+=" · History unavailable";final String message=notice;
            Runnable finish=()->{if(destroyed)return;cleanupReceipt=null;verificationApproved=false;clearFluid();verifying=false;loading=false;
                for(String uri:verified.confirmed)decisions.put(uri,REMOVE);
                if(items.isEmpty()||!SmartMediaScan.hasPhotoAccess(this)){open();return;}
                entering=verified.count()>0;render();fluidNotice(message);
            };
            FrameLayout host=findViewById(android.R.id.content);if(verified.count()>0&&fluid!=null&&host!=null){fluid.success(host,verified.confirmed,tr(message),verified.complete(),finish);}else finish.run();
        });
    }
    private void toast(String s){Toast.makeText(this,tr(s),Toast.LENGTH_SHORT).show();}
    @Override public void onBackPressed(){
        if(approvedPending||verifying)return;if(loading){clear();finish();return;}if(animating)return;
        if(reviewing){render();return;}if(decisions.isEmpty()){finish();return;}
        new AlertDialog.Builder(this,dialogTheme()).setTitle("Leave photo review?").setMessage("Session progress will reset. Photos already moved to Trash will stay there.").setNegativeButton("Stay",null).setPositiveButton("Leave",(d,w)->finish()).show();
    }
    @Override protected void onStop(){super.onStop();if(!permissionPending&&!approvedPending&&!verifying&&!isFinishing()){clear();reload=true;}}
    @Override protected void onPause(){resumed=false;super.onPause();}
    @Override protected void onResume(){super.onResume();resumed=true;if(reload&&!approvedPending&&!permissionPending&&!verifying){reload=false;open();}}
    @Override protected void onDestroy(){destroyed=true;cancelWork();worker.shutdownNow();previews.shutdownNow();super.onDestroy();}
}
