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
    private final Set<String> queued=new LinkedHashSet<>();
    private final Set<String> verifiedRemoved=new HashSet<>();
    private final Map<String,SmartMediaScan.Item> byUri=new HashMap<>();
    private final int violet=0xff8056df;
    private int scanAccess,reviewPage,restoredReviewPage,restoredAccess=-1;
    private ScrollView reviewScroll;
    private int restoredReviewScroll;
    private boolean restoredState,backgrounded;
    private AlertDialog detailDialog;
    private Future<?> detailTask;
    private boolean undoEntering,multiTouch,panReanchor,previewSettled;
    private final Map<String,String> restoredChoices=new LinkedHashMap<>();
    private String restoredMonth="All photos";
    private boolean restoreReview;
    private final List<Future<?>> reviewPreviews=new ArrayList<>();
    private float zoom=1f,panX,panY,lastTouchX,lastTouchY;
    private ScaleGestureDetector scaleDetector;
    private PrismGlow prismGlow;
    private View backCard,deepCard;
    private TextView keepButton,undoButton,reviewButton;
    private android.animation.ValueAnimator swipeAnimator;
    private FrameLayout busyShield;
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
    private LinearLayout busyBar;
    private TextView busyMessage;
    private ProgressBar busyProgress;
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
        if(state!=null){
            ArrayList<String> keys=state.getStringArrayList("choice_keys"),values=state.getStringArrayList("choice_values");
            if(keys!=null&&values!=null&&keys.size()==values.size()&&keys.size()<=SwipeReviewPolicy.MAX_RESTORED)
                for(int n=0;n<keys.size();n++)if(keys.get(n)!=null&&values.get(n)!=null)restoredChoices.put(keys.get(n),values.get(n));
            restoredMonth=state.getString("choice_month","All photos");restoreReview=state.getBoolean("choice_review");restoredReviewPage=Math.max(0,state.getInt("choice_review_page"));restoredReviewScroll=Math.max(0,state.getInt("choice_review_scroll"));
            restoredAccess=state.getInt("choice_access",-1);restoredState=state.getBoolean("choice_state",false);
        }
        if(state!=null&&state.getBoolean("verifying")){verificationApproved=state.getBoolean("verification_approved");status("Swipe Photos",null);verifyTrash(verificationApproved);return;}
        if(approvedPending){status("Waiting for Android approval",null);return;}
        open();
    }
    private void rememberChoices(){
        if(items.isEmpty()&&restoredState)return;
        restoredChoices.clear();
        List<String> recent=new ArrayList<>(decisions.keySet());
        for(String id:SwipeReviewPolicy.restoreOrder(recent,queued)){
            SmartMediaScan.Item item=byUri.get(id);Integer choice=decisions.get(id);
            if(item!=null&&choice!=null)restoredChoices.put(id,choice+"|"+identity(item));
        }
        restoredMonth=month;restoreReview=reviewing;restoredAccess=scanAccess;restoredState=true;
        restoredReviewPage=reviewPage;restoredReviewScroll=reviewScroll==null?0:reviewScroll.getScrollY();
    }
    private void discardRestored(){restoredChoices.clear();restoredMonth="All photos";restoreReview=false;restoredReviewPage=0;restoredReviewScroll=0;restoredState=false;restoredAccess=-1;}
    @Override protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);state.putBoolean("trash_pending",approvedPending);state.putBoolean("verifying",verifying);state.putBoolean("verification_approved",verificationApproved);
        if(cleanupReceipt!=null)state.putBundle("cleanup_receipt",cleanupReceipt.save());
        rememberChoices();state.putStringArrayList("choice_keys",new ArrayList<>(restoredChoices.keySet()));state.putStringArrayList("choice_values",new ArrayList<>(restoredChoices.values()));
        state.putString("choice_month",restoredMonth);state.putBoolean("choice_review",restoreReview);state.putInt("choice_review_page",restoredReviewPage);state.putInt("choice_review_scroll",restoredReviewScroll);state.putInt("choice_access",restoredAccess);state.putBoolean("choice_state",restoredState);
    }
    private void open(){if(SmartMediaScan.hasPhotoAccess(this))load();else{discardRestored();clear();accessScreen();}}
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
        permissionPending=false;reload=false;discardRestored();open();
    }
    private SmartMediaScan scan(){return new SmartMediaScan(this,prefs,new ProtectedFiles(this),new ProtectedFolders(this));}
    private void cancelReviewPreviews(){for(Future<?> f:reviewPreviews)f.cancel(true);reviewPreviews.clear();previews.purge();}
    private String identity(SmartMediaScan.Item i){return SwipeReviewPolicy.identity(i.bytes,i.modified,i.generation,i.addedGeneration,i.storeVersion,i.name,i.path,i.volume,i.mime,i.width,i.height); }
    private void restoreChoices(){if(!restoredState)return;if(restoredAccess<0||!AccessDecision.sameScope(restoredAccess,scanAccess,ToolAccess.PHOTOS)){discardRestored();return;}for(Map.Entry<String,String> e:restoredChoices.entrySet()){SmartMediaScan.Item i=byUri.get(e.getKey());if(i==null)continue;String v=e.getValue();if(v.equals(KEEP+"|"+identity(i))){decisions.put(e.getKey(),KEEP);undo.addLast(i);}else if(v.equals(REMOVE+"|"+identity(i))&&eligible(i)&&queued.size()<HomePlanPolicy.MAX_BATCH){decisions.put(e.getKey(),REMOVE);queued.add(e.getKey());undo.addLast(i);}}month=restoredMonth;restoredChoices.clear();restoredMonth="All photos";restoredState=false;restoredAccess=-1;}
    private void closeDetail(){if(detailTask!=null){detailTask.cancel(true);detailTask=null;}AlertDialog dialog=detailDialog;detailDialog=null;if(dialog!=null)dialog.dismiss();previews.purge();}
    private void cancelWork(){closeDetail();cancelReviewPreviews();clearPrismStatus();epoch++;imageEpoch++;if(swipeAnimator!=null){swipeAnimator.removeAllListeners();swipeAnimator.removeAllUpdateListeners();swipeAnimator.cancel();swipeAnimator=null;}if(job!=null){job.cancel();job=null;}if(previewTask!=null){previewTask.cancel(true);previewTask=null;}if(photo!=null)photo.setImageDrawable(null);previews.purge();loading=false;animating=false;previewReady=false;previewSettled=false;entering=false;undoEntering=false;}
    private void clear(){cancelWork();items.clear();byUri.clear();decisions.clear();queued.clear();verifiedRemoved.clear();undo.clear();versions.clear();monthsByUri.clear();shown=null;reviewing=false;reviewScroll=null;month="All photos";reviewPage=0;}
    private void load(){
        clear();loading=true;status("Loading your photos…",null);final int token=epoch,access=ToolAccess.mediaMask(this);final SmartMediaScan current=scan();job=current;
        worker.execute(()->{try{
            Map<String,String> snapshot=new HashMap<>();
            if(Build.VERSION.SDK_INT>=30)for(String volume:MediaStore.getExternalVolumeNames(this)){try{snapshot.put(volume,MediaStore.getVersion(this,volume));}catch(RuntimeException e){snapshot.put(volume,"");}}
            SmartMediaScan.Gallery result=current.gallery();
            if(Build.VERSION.SDK_INT>=30)for(String volume:new ArrayList<>(snapshot.keySet())){try{if(!snapshot.get(volume).equals(MediaStore.getVersion(this,volume)))snapshot.put(volume,"");}catch(RuntimeException e){snapshot.put(volume,"");}}
            runOnUiThread(()->{if(destroyed||token!=epoch)return;job=null;loading=false;if(!AccessDecision.sameScope(access,ToolAccess.mediaMask(this),ToolAccess.PHOTOS)||!SmartMediaScan.hasPhotoAccess(this)){open();return;}for(SmartMediaScan.Item item:result.items)if(!byUri.containsKey(key(item))){byUri.put(key(item),item);items.add(item);}versions.putAll(snapshot);scanAccess=access;partial=result.partial||items.size()!=result.items.size();restoreChoices();if(restoreReview&&!queued.isEmpty()){
                        reviewPage=restoredReviewPage;int y=restoredReviewScroll;restoreReview=false;showReview(y);
                    }else{restoreReview=false;render();}});
        }catch(Exception|OutOfMemoryError e){runOnUiThread(()->{if(destroyed||token!=epoch)return;job=null;loading=false;if(!SmartMediaScan.hasPhotoAccess(this))accessScreen();else status("Could not read your photos.",this::load);});}});
    }
    private String key(SmartMediaScan.Item i){return i.uri.toString();}
    private String monthOf(SmartMediaScan.Item i){return monthsByUri.computeIfAbsent(key(i),k->i.modified<=0?"Unknown date":new SimpleDateFormat("MMMM yyyy",Locale.getDefault()).format(new Date(i.modified)));}
    private String date(SmartMediaScan.Item i){return i.modified<=0?"Unknown date":new SimpleDateFormat("d MMMM · h:mm a",Locale.getDefault()).format(new Date(i.modified));}
    private String size(long bytes){return bytes>=1073741824L?String.format(Locale.getDefault(),"%.2f GB",bytes/1073741824d):bytes>=1048576?String.format(Locale.getDefault(),"%.1f MB",bytes/1048576d):String.format(Locale.getDefault(),"%.0f KB",bytes/1024d);}
    private List<SmartMediaScan.Item> group(){List<SmartMediaScan.Item> out=new ArrayList<>();for(SmartMediaScan.Item i:items)if(!verifiedRemoved.contains(key(i))&&(month.equals("All photos")||month.equals(monthOf(i))))out.add(i);return out;}
    private boolean eligible(SmartMediaScan.Item i){return i!=null&&i.image&&Build.VERSION.SDK_INT>=30&&!i.protectedItem&&i.bytes>0&&i.modified>0&&i.generation>0&&i.addedGeneration>0&&i.storeVersion!=null&&!i.storeVersion.isEmpty()&&i.volume!=null&&i.path!=null&&i.storeVersion.equals(versions.get(i.volume));}
    private void pickMonth(){
        if(animating||loading||approvedPending||verifying||reviewing)return;
        LinkedHashSet<String> set=new LinkedHashSet<>();set.add("All photos");for(SmartMediaScan.Item i:items)set.add(monthOf(i));
        String[] months=set.toArray(new String[0]);new AlertDialog.Builder(this,dialogTheme()).setTitle("Choose month").setSingleChoiceItems(months,Arrays.asList(months).indexOf(month),(d,w)->{month=months[w];d.dismiss();render();}).setNegativeButton("Cancel",null).show();
    }
    private int dialogTheme(){return dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert;}
    private void clearPrismStatus(){notices.removeCallbacksAndMessages(null);if(busyShield!=null&&busyShield.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)busyShield.getParent()).removeView(busyShield);busyShield=null;busyBar=null;busyMessage=null;busyProgress=null;}
    private void prismStatus(String message){
        FrameLayout host=findViewById(android.R.id.content);if(host==null)return;
        if(busyShield==null||busyShield.getParent()!=host){clearPrismStatus();busyShield=new FrameLayout(this);busyShield.setClickable(true);busyShield.setFocusable(true);host.addView(busyShield,new FrameLayout.LayoutParams(-1,-1));busyBar=col();busyBar.setGravity(Gravity.CENTER);busyBar.setBackground(rounded(card,18));busyBar.setElevation(dp(8));busyBar.setClickable(true);busyBar.setPadding(dp(16),dp(12),dp(16),dp(12));busyMessage=label(message,14,ink,true);busyMessage.setGravity(Gravity.CENTER);add(busyBar,busyMessage,-1,-2);gap(busyBar,8);busyProgress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);busyProgress.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(violet));busyProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(blue));busyProgress.setIndeterminate(true);add(busyBar,busyProgress,-1,dp(5));FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);lp.setMargins(dp(16),0,dp(16),dp(16));busyShield.addView(busyBar,lp);}
        busyMessage.setText(tr(message));busyProgress.setIndeterminate(true);
    }
    private void prismProgress(int checked,int total){if(busyProgress==null||total<=0)return;busyProgress.setIndeterminate(false);busyProgress.setMax(total);busyProgress.setProgress(checked);busyMessage.setText(tr("Verifying Trash")+" "+checked+" / "+total);}
    private void prismNotice(String message){clearPrismStatus();toast(message);}
    private boolean motion(){android.view.accessibility.AccessibilityManager am=getSystemService(android.view.accessibility.AccessibilityManager.class);return android.animation.ValueAnimator.areAnimatorsEnabled()&&(am==null||!am.isTouchExplorationEnabled());}
    private long queuedBytes(){long bytes=0;for(String id:queued){SmartMediaScan.Item item=byUri.get(id);if(item!=null&&item.bytes>0)bytes+=item.bytes;}return bytes;}
    private void syncControls(){if(removeButton!=null){boolean enabled=shown!=null&&previewReady&&eligible(shown)&&queued.size()<HomePlanPolicy.MAX_BATCH&&!animating&&!loading;removeButton.setEnabled(enabled);removeButton.setAlpha(enabled?1f:.35f);}if(keepButton!=null){keepButton.setEnabled(shown!=null&&previewSettled&&!animating&&!loading);keepButton.setAlpha(keepButton.isEnabled()?1f:.45f);}if(undoButton!=null){undoButton.setEnabled(!undo.isEmpty()&&!animating&&!loading);undoButton.setAlpha(undoButton.isEnabled()?1f:.4f);}if(reviewButton!=null){reviewButton.setEnabled(!queued.isEmpty()&&!animating&&!loading);reviewButton.setAlpha(reviewButton.isEnabled()?1f:.45f);}}
    private int countDecision(int action){int count=0;for(Integer value:decisions.values())if(value==action)count++;return count;}
    private void render(){
        if(destroyed||loading||approvedPending||verifying)return;closeDetail();cancelReviewPreviews();clearPrismStatus();reviewing=false;imageEpoch++;if(previewTask!=null)previewTask.cancel(true);previews.purge();if(photo!=null)photo.setImageDrawable(null);previewReady=false;previewSettled=false;reviewScroll=null;animating=false;shown=null;zoom=1f;panX=panY=0;photoCard=null;prismGlow=null;removeButton=keepButton=undoButton=reviewButton=null;
        List<SmartMediaScan.Item> group=group();int done=0;for(SmartMediaScan.Item item:group){if(decisions.containsKey(key(item)))done++;else if(shown==null)shown=item;}
        LinearLayout l=root();header(l,"Swipe Photos",month.equals("All photos")?"Camera roll":month,true);Configuration cfg=getResources().getConfiguration();boolean compact=UiPolish.compactHeight(cfg.screenHeightDp,cfg.fontScale);
        LinearLayout progressRow=row();weight(progressRow,label(Math.min(done+1,group.size())+" of "+group.size()+" "+tr("photos"),12,muted,false));int pct=group.isEmpty()?0:(int)(100L*done/group.size());add(progressRow,label(pct+"%",13,blue,true),-2,-2);add(l,progressRow,-1,-2);gap(l,7);
        ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(Math.max(1,group.size()));progress.setProgress(done);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(blue));add(l,progress,-1,dp(4));gap(l,10);
        if(partial||Build.VERSION.SDK_INT<30){LinearLayout note=row();weight(note,label(Build.VERSION.SDK_INT<30?"Review only on this Android version":"Limited photo access or scan coverage",11,muted,false));if(ToolAccess.canReselect(this,ToolAccess.PHOTOS)){TextView access=button("Manage access",blue,card,()->{if(!permissionPending&&!loading&&!animating){confirmAccessChange();}});add(note,access,-2,dp(40));}add(l,note,-1,-2);}
        if(shown==null){
            LinearLayout empty=col();empty.setGravity(Gravity.CENTER);TextView t=label(group.isEmpty()?"No photos available":"All photos reviewed",23,ink,true);t.setGravity(Gravity.CENTER);add(empty,t,-1,-2);gap(empty,8);TextView hint=label(group.isEmpty()?"Try another month or change photo access.":"Review your choices or choose another month.",13,muted,false);hint.setGravity(Gravity.CENTER);add(empty,hint,-1,-2);gap(empty,14);add(empty,button("Choose month",blue,card,this::pickMonth),-1,dp(45));gap(empty,8);add(empty,button("Refresh gallery",blue,card,this::confirmReset),-1,dp(45));if(compact)add(l,empty,-1,-2);else l.addView(empty,new LinearLayout.LayoutParams(-1,0,1));
        }else{
            SmartMediaScan.Item current=shown;FrameLayout stack=new FrameLayout(this);stack.setClipChildren(false);stack.setClipToPadding(false);
            deepCard=new View(this);deepCard.setBackground(rounded(dark?0xff263755:0xffe4ecf9,22));FrameLayout.LayoutParams deep=new FrameLayout.LayoutParams(-1,-1);deep.setMargins(dp(16),dp(18),dp(16),0);stack.addView(deepCard,deep);
            backCard=new View(this);backCard.setBackground(rounded(dark?0xff385078:0xffc6d8f9,22));FrameLayout.LayoutParams back=new FrameLayout.LayoutParams(-1,-1);back.setMargins(dp(8),dp(9),dp(8),dp(5));stack.addView(backCard,back);
            prismGlow=new PrismGlow(this);stack.addView(prismGlow,new FrameLayout.LayoutParams(-1,-1));
            photoCard=new FrameLayout(this);photoCard.setBackground(rounded(card,22));photoCard.setClipToOutline(true);FrameLayout.LayoutParams front=new FrameLayout.LayoutParams(-1,-1);front.bottomMargin=dp(12);stack.addView(photoCard,front);
            photo=new ImageView(this);photo.setScaleType(ImageView.ScaleType.FIT_CENTER);photo.setContentDescription(tr("Current photo")+", "+current.name);photoCard.addView(photo,new FrameLayout.LayoutParams(-1,-1));
            photoStatus=label("Loading photo…",14,muted,true);photoStatus.setGravity(Gravity.CENTER);photoCard.addView(photoStatus,new FrameLayout.LayoutParams(-1,-1));
            swipeHint=label("",17,0xffffffff,true);swipeHint.setGravity(Gravity.CENTER);swipeHint.setPadding(dp(16),dp(8),dp(16),dp(8));swipeHint.setVisibility(View.GONE);FrameLayout.LayoutParams hp=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);hp.topMargin=dp(18);photoCard.addView(swipeHint,hp);
            if(compact)add(l,stack,-1,dp(Math.max(180,Math.min(330,cfg.screenHeightDp/2))));else l.addView(stack,new LinearLayout.LayoutParams(-1,0,1));gap(l,7);
            LinearLayout info=row(),copy=col();TextView name=label(current.name,14,ink,true);name.setMaxLines(1);name.setEllipsize(android.text.TextUtils.TruncateAt.END);add(copy,name,-1,-2);gap(copy,3);add(copy,label(size(current.bytes)+" · "+(current.width>0&&current.height>0?current.width+" × "+current.height:tr("Unknown resolution"))+(eligible(current)?"":" · "+tr("Protected / read-only")),11,muted,false),-1,-2);weight(info,copy);TextView details=button("ⓘ",blue,card,()->showPreview(current));details.setContentDescription(tr("Photo details"));add(info,details,dp(44),dp(44));info.setMinimumHeight(dp(48));add(l,info,-1,-2);
            controls=row();controls.setGravity(Gravity.CENTER);removeButton=decisionControl(controls,"×","Review",violet,dark?0xff35284b:0xfff0ebff,REMOVE);undoButton=decisionControl(controls,"↶","Undo",muted,dark?0xff263244:0xfff1f4f9,SKIP);keepButton=decisionControl(controls,"✓","Keep",0xffffffff,blue,KEEP);add(l,controls,-1,-2);
            photo.setOnClickListener(v->{if(previewReady&&!animating)showPreview(current);});
            photoStatus.setOnClickListener(v->{
                if(resumed&&shown==current&&previewSettled&&!previewReady&&!animating){loadPhoto(current);}
            });photoStatus.setClickable(false);photo.setFocusable(true);
            scaleDetector=new ScaleGestureDetector(this,new ScaleGestureDetector.SimpleOnScaleGestureListener(){@Override public boolean onScale(ScaleGestureDetector d){multiTouch=true;dragging=false;resetCardMotion();zoom=Math.max(1f,Math.min(4f,zoom*d.getScaleFactor()));applyZoom();return true;}});
            photo.setOnTouchListener((v,e)->gesture(e,current));
        }
        if(shown==null&&!undo.isEmpty()){undoButton=button("Undo",blue,card,this::undoLast);add(l,undoButton,-1,dp(44));}
        gap(l,8);LinearLayout footer=row();footer.setBackground(rounded(dark?card:0xfff4f7fc,18));footer.setPadding(dp(12),dp(9),dp(12),dp(9));LinearLayout summary=col();add(summary,label(queued.size()+" "+tr("photos to review")+" · "+countDecision(KEEP)+" "+tr("kept"),11,muted,false),-1,-2);gap(summary,3);add(summary,label(size(queuedBytes()),19,ink,true),-1,-2);weight(footer,summary);reviewButton=button("Review photos",0xffffffff,blue,this::showReview);reviewButton.setMinHeight(dp(48));add(footer,reviewButton,-2,-2);add(l,footer,-1,-2);
        if(compact){ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);scroll.addView(l,new ScrollView.LayoutParams(-1,-2));setContentView(scroll);}else setContentView(l);
        syncControls();if(shown!=null){loadPhoto(shown);}
    }
    private TextView decisionControl(LinearLayout parent,String glyph,String title,int tint,int fill,int action){
        LinearLayout c=col();c.setGravity(Gravity.CENTER);TextView b=button(glyph,tint,fill,()->{if(action==SKIP)undoLast();else decide(action);});b.setBackground(rounded(fill,40));b.setTextSize(action==SKIP?24:32);b.setContentDescription(tr(title));int n=action==SKIP?48:62;add(c,b,dp(n),dp(n));gap(c,4);add(c,label(title,12,action==KEEP?blue:tint,true),-2,-2);parent.addView(c,new LinearLayout.LayoutParams(0,-2,1));return b;
    }
    private void confirmAccessChange(){new AlertDialog.Builder(this,dialogTheme()).setTitle(tr("Change photo access?")).setMessage(tr("Current choices will be cleared. No files will be changed.")).setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Continue"),(d,w)->{permissionPending=true;if(!ToolAccess.launchReselection(this,ToolAccess.PHOTOS,PHOTO_ACCESS)){permissionPending=false;toast("Could not open photo access");}}).show();}
    private Bitmap decode(SmartMediaScan.Item item,int requested)throws Exception{
        final int max=adaptivePreviewEdge(requested);
        if(Build.VERSION.SDK_INT>=28)return ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),item.uri),(decoder,info,source)->{
            int w=info.getSize().getWidth(),h=info.getSize().getHeight();float scale=Math.min(1f,max/(float)Math.max(w,h));decoder.setTargetSize(Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)));decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
        });
        BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;try(InputStream in=getContentResolver().openInputStream(item.uri)){BitmapFactory.decodeStream(in,null,o);}
        if(o.outWidth<=0||o.outHeight<=0)return null;o.inSampleSize=PreviewWork.sampleSize(o.outWidth,o.outHeight,max);o.inJustDecodeBounds=false;
        try(InputStream in=getContentResolver().openInputStream(item.uri)){return BitmapFactory.decodeStream(in,null,o);}
    }
    private void loadPhoto(SmartMediaScan.Item current){
        previewReady=false;previewSettled=false;photoStatus.setClickable(false);
        photoStatus.setText(tr("Loading photo…"));photoStatus.setVisibility(View.VISIBLE);syncControls();
        final int token=++imageEpoch;
        previewTask=previews.submit(()->{Bitmap b=null;try{b=decode(current,1400);}catch(Exception|OutOfMemoryError ignored){}final Bitmap bitmap=b;
            runOnUiThread(()->{if(destroyed||token!=imageEpoch||shown!=current||reviewing){if(bitmap!=null)bitmap.recycle();return;}
                previewReady=bitmap!=null;previewSettled=true;if(bitmap!=null){photo.setImageBitmap(bitmap);photoStatus.setVisibility(View.GONE);if((entering||undoEntering)&&motion()){float offset=undoEntering?-dp(24):0;photoCard.setTranslationX(offset);photoCard.setTranslationY(dp(12));photoCard.setScaleX(.94f);photoCard.setScaleY(.94f);photoCard.setAlpha(.6f);photoCard.animate().translationX(0).translationY(0).scaleX(1).scaleY(1).alpha(1).setDuration(215).setInterpolator(new android.view.animation.DecelerateInterpolator(1.2f)).start();}}else{photoStatus.setText(tr("Photo unavailable · Keep to continue")+"\n"+tr("Try again"));photoStatus.setClickable(true);}entering=false;undoEntering=false;syncControls();
            });});
    }
    private void applyZoom(){if(photo==null)return;float maxX=Math.max(0,(zoom-1)*photo.getWidth()/2),maxY=Math.max(0,(zoom-1)*photo.getHeight()/2);panX=Math.max(-maxX,Math.min(maxX,panX));panY=Math.max(-maxY,Math.min(maxY,panY));photo.setScaleX(zoom);photo.setScaleY(zoom);photo.setTranslationX(panX);photo.setTranslationY(panY);}
    private void resetCardMotion(){if(photoCard!=null){photoCard.animate().cancel();photoCard.setTranslationX(0);photoCard.setTranslationY(0);photoCard.setRotation(0);photoCard.setScaleX(1);photoCard.setScaleY(1);photoCard.setAlpha(1);}if(backCard!=null){backCard.setScaleX(1);backCard.setScaleY(1);backCard.setTranslationY(0);}if(swipeHint!=null)swipeHint.setVisibility(View.GONE);if(prismGlow!=null)prismGlow.set(blue,0,0);}
    private boolean gesture(MotionEvent e,SmartMediaScan.Item current){
        if(!resumed||animating||loading||approvedPending||verifying||shown!=current||!previewReady)return false;
        if(scaleDetector!=null)scaleDetector.onTouchEvent(e);
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:downX=e.getRawX();downY=e.getRawY();lastTouchX=e.getRawX();lastTouchY=e.getRawY();dragging=false;multiTouch=false;panReanchor=false;photo.getParent().requestDisallowInterceptTouchEvent(true);return true;
            case MotionEvent.ACTION_POINTER_DOWN:multiTouch=true;dragging=false;resetCardMotion();return true;
            case MotionEvent.ACTION_POINTER_UP:
                multiTouch=true;dragging=false;panReanchor=true;return true;
            case MotionEvent.ACTION_MOVE:
                if(e.getPointerCount()>1)return true;
                if(zoom>1.01f){if(panReanchor){lastTouchX=e.getRawX();lastTouchY=e.getRawY();panReanchor=false;return true;}panX+=e.getRawX()-lastTouchX;panY+=e.getRawY()-lastTouchY;lastTouchX=e.getRawX();lastTouchY=e.getRawY();applyZoom();return true;}
                if(multiTouch)return true;
                float dx=e.getRawX()-downX,dy=e.getRawY()-downY;if(SwipeReviewPolicy.horizontal(dx,dy,dp(12)))dragging=true;
                if(dragging){float strength=Math.min(1f,Math.abs(dx)/dp(110));int tint=dx>=0?blue:eligible(current)?violet:muted;if(motion()){photoCard.setTranslationX(dx*.72f);photoCard.setRotation(Math.max(-13,Math.min(13,dx/dp(18))));photoCard.setAlpha(1-.10f*strength);backCard.setScaleX(1+.018f*strength);backCard.setScaleY(1+.018f*strength);prismGlow.set(tint,strength,dx>0?1:-1);}swipeHint.setText(tr(dx>0?"KEEP":eligible(current)?"REVIEW":"PROTECTED"));swipeHint.setBackground(rounded(tint,12));swipeHint.setVisibility(View.VISIBLE);}return true;
            case MotionEvent.ACTION_UP:
                photo.getParent().requestDisallowInterceptTouchEvent(false);float delta=e.getRawX()-downX;
                if(!multiTouch&&zoom<=1.01f&&dragging&&SwipeReviewPolicy.horizontal(delta,e.getRawY()-downY,dp(82))){if(delta>0){decide(KEEP);return true;}if(eligible(current)){decide(REMOVE);return true;}toast("This photo is protected or read-only");}
                else if(!multiTouch&&zoom<=1.01f&&!dragging&&Math.abs(delta)<dp(12)&&Math.abs(e.getRawY()-downY)<dp(12))photo.performClick();
                resetDrag();return true;
            case MotionEvent.ACTION_CANCEL:photo.getParent().requestDisallowInterceptTouchEvent(false);resetDrag();return true;
            default:return true;
        }
    }
    private void resetDrag(){dragging=false;resetCardMotion();}
    private void decide(int action){
        if(!resumed||animating||reviewing||shown==null||!previewSettled||loading||approvedPending||verifying||!SmartMediaScan.hasPhotoAccess(this))return;SmartMediaScan.Item current=shown;
        if(action==REMOVE){if(!previewReady||!eligible(current)||queued.size()>=HomePlanPolicy.MAX_BATCH){toast("Review up to 100 eligible photos at a time");resetDrag();return;}queued.add(key(current));}
        else if(action!=KEEP)return;
        decisions.put(key(current),action);undo.addLast(current);animating=true;syncControls();dragging=false;float sign=action==KEEP?1:-1;int tint=action==KEEP?blue:violet;
        if(swipeHint!=null){swipeHint.setText(tr(action==KEEP?"KEEP":"REVIEW"));swipeHint.setBackground(rounded(tint,12));swipeHint.setVisibility(View.VISIBLE);}
        photoCard.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);final int token=imageEpoch;entering=true;
        if(!motion()){render();return;}final FrameLayout outgoing=photoCard;final PrismGlow glow=prismGlow;float start=outgoing.getTranslationX(),rotation=outgoing.getRotation();android.animation.ValueAnimator a=android.animation.ValueAnimator.ofFloat(0,1);swipeAnimator=a;a.setDuration(250);a.setInterpolator(new android.view.animation.DecelerateInterpolator(1.4f));
        a.addUpdateListener(v->{if(destroyed||token!=imageEpoch)return;float t=(float)v.getAnimatedValue();outgoing.setTranslationX(start+(sign*Math.max(dp(360),outgoing.getWidth()*1.2f)-start)*t);outgoing.setRotation(rotation+(sign*17-rotation)*t);outgoing.setScaleX(1-.12f*t);outgoing.setScaleY(1-.12f*t);outgoing.setAlpha(1-t);if(glow!=null)glow.set(tint,(float)Math.sin(Math.PI*t),sign);});
        a.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator v){if(swipeAnimator==v)swipeAnimator=null;if(!destroyed&&token==imageEpoch)render();}});a.start();
    }
    private void undoLast(){if(!resumed||animating||loading||approvedPending||verifying||undo.isEmpty())return;SmartMediaScan.Item last=undo.removeLast();if(verifiedRemoved.contains(key(last)))return;decisions.remove(key(last));queued.remove(key(last));if(!month.equals("All photos")&&!month.equals(monthOf(last)))month=monthOf(last);undoEntering=true;render();}
    private static final class PrismGlow extends View{
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private int tint;private float strength,side;
        PrismGlow(Context c){super(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        void set(int c,float s,float direction){tint=c;strength=Math.max(0,Math.min(1,s));side=direction;invalidate();}
        @Override protected void onDraw(Canvas canvas){if(strength<=0||getWidth()==0||getHeight()==0)return;float w=getWidth(),h=getHeight(),x=side>0?w*.8f:w*.2f;int center=(Math.round(strength*112)<<24)|(tint&0x00ffffff);paint.setShader(new RadialGradient(x,h*.48f,Math.max(w,h)*.68f,new int[]{center,tint&0x00ffffff},null,Shader.TileMode.CLAMP));canvas.drawRect(0,0,w,h,paint);paint.setShader(null);}
    }
    private void confirmReset(){if(loading||animating||approvedPending||verifying)return;new AlertDialog.Builder(this,dialogTheme()).setTitle("Restart review?").setMessage("Your current choices will be cleared. No files will be changed.").setNegativeButton("Cancel",null).setPositiveButton("Restart",(d,w)->{discardRestored();load();}).show();}
    private void showPreview(SmartMediaScan.Item i){
        if(destroyed||!resumed||loading||approvedPending||verifying||animating)return;
        closeDetail();LinearLayout box=col();box.setPadding(dp(12),dp(12),dp(12),dp(12));ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);add(box,image,-1,dp(Math.max(100,Math.min(420,getResources().getConfiguration().screenHeightDp-200))));
        TextView message=label(date(i)+" · "+size(i.bytes),13,muted,false);add(box,message,-1,-2);
        AlertDialog dialog=new AlertDialog.Builder(this,dialogTheme()).setTitle("Photo preview").setView(box).setPositiveButton("Done",null).create();detailDialog=dialog;dialog.setOnDismissListener(d->{if(detailDialog==dialog){detailDialog=null;if(detailTask!=null){detailTask.cancel(true);detailTask=null;}previews.purge();}});dialog.show();
        detailTask=previews.submit(()->{Bitmap b=null;try{b=decode(i,1800);}catch(Exception|OutOfMemoryError ignored){}final Bitmap bitmap=b;runOnUiThread(()->{if(detailDialog!=dialog||!dialog.isShowing()||destroyed){if(bitmap!=null)bitmap.recycle();return;}if(bitmap!=null)image.setImageBitmap(bitmap);else message.setText("Photo unavailable");});});
    }
    private void showReview(){showReview(0);}
    private void showReview(int restoreScrollY){
        if(loading||animating||approvedPending||verifying||destroyed)return;closeDetail();cancelReviewPreviews();clearPrismStatus();reviewing=true;imageEpoch++;if(previewTask!=null)previewTask.cancel(true);previews.purge();if(photo!=null)photo.setImageDrawable(null);
        LinearLayout l=root();header(l,"Review photos",queued.size()+" "+tr("selected"),false);add(l,label(size(queuedBytes()),30,ink,true),-1,-2);gap(l,4);add(l,label("Only these photos will be moved to Android Trash after your approval.",13,muted,false),-1,-2);gap(l,10);
        ScrollView scroll=new ScrollView(this);reviewScroll=scroll;scroll.setVerticalScrollBarEnabled(false);LinearLayout list=col();List<String> ids=new ArrayList<>(queued);int pages=Math.max(1,(ids.size()+11)/12);reviewPage=Math.max(0,Math.min(reviewPage,pages-1));int token=imageEpoch;
        if(ids.isEmpty())add(list,label("No photos selected",16,muted,true),-1,-2);
        for(int n=reviewPage*12;n<Math.min(ids.size(),(reviewPage+1)*12);n++){String id=ids.get(n);SmartMediaScan.Item item=byUri.get(id);if(item==null)continue;LinearLayout line=row();line.setPadding(0,dp(6),0,dp(6));ImageView thumb=new ImageView(this);thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);thumb.setBackground(rounded(pale,10));thumb.setClipToOutline(true);thumb.setContentDescription(item.name);add(line,thumb,dp(64),dp(64));gap(line,10);LinearLayout copy=col();TextView name=label(item.name,13,ink,true);name.setMaxLines(2);add(copy,name,-1,-2);gap(copy,3);add(copy,label(size(item.bytes),12,muted,false),-1,-2);weight(line,copy);TextView keep=button("Keep",blue,card,()->{if(loading||approvedPending||verifying)return;int y=scroll.getScrollY();queued.remove(id);decisions.put(id,KEEP);showReview(y);});add(line,keep,-2,dp(44));add(list,line,-1,-2);
            try{reviewPreviews.add(previews.submit(()->{Bitmap b=null;try{b=decode(item,192);}catch(Exception|OutOfMemoryError ignored){}Bitmap result=b;runOnUiThread(()->{if(destroyed||token!=imageEpoch||!reviewing){if(result!=null)result.recycle();return;}if(result!=null)thumb.setImageBitmap(result);});}));}catch(RejectedExecutionException ignored){}
        }
        scroll.addView(list,new ScrollView.LayoutParams(-1,-2));l.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));if(pages>1){LinearLayout pager=row();TextView prev=button("Previous",blue,card,()->{reviewPage--;showReview();}),next=button("Next",blue,card,()->{reviewPage++;showReview();});prev.setEnabled(reviewPage>0);next.setEnabled(reviewPage+1<pages);weight(pager,prev);TextView p=label((reviewPage+1)+" / "+pages,12,muted,false);p.setGravity(Gravity.CENTER);weight(pager,p);weight(pager,next);add(l,pager,-1,dp(44));}
        TextView trash=button("Move to Trash",0xffffffff,blue,this::approveQueued);trash.setEnabled(!queued.isEmpty()&&queued.size()<=HomePlanPolicy.MAX_BATCH&&Build.VERSION.SDK_INT>=30&&SmartMediaScan.hasPhotoAccess(this));trash.setAlpha(trash.isEnabled()?1f:.45f);gap(l,8);add(l,trash,-1,dp(52));gap(l,8);add(l,button("Continue reviewing",blue,card,this::render),-1,dp(44));setContentView(l);if(restoreScrollY>0)scroll.post(()->{if(reviewScroll==scroll)scroll.scrollTo(0,restoreScrollY);});
    }
    private void approveQueued(){
        if(!reviewing||!resumed||Build.VERSION.SDK_INT<30||loading||approvedPending||verifying||!SmartMediaScan.hasPhotoAccess(this)||!HomePlanPolicy.validCount(queued.size()))return;
        final Set<String> snapshot=new LinkedHashSet<>(queued);final Map<String,SmartMediaScan.Item> originals=new HashMap<>();for(String id:snapshot){SmartMediaScan.Item item=byUri.get(id);if(item==null||!eligible(item)){toast("Photo or protection changed. Refresh gallery.");return;}originals.put(id,item);}
        final Map<String,String> storeVersions=new HashMap<>(versions);final int access=ToolAccess.mediaMask(this);loading=true;prismStatus("Checking photo protection");final int token=++epoch;final SmartMediaScan current=scan();job=current;
        worker.execute(()->{try{
            SmartMediaScan.Gallery fresh=current.gallery();Map<String,SmartMediaScan.Item> found=new HashMap<>();for(SmartMediaScan.Item item:fresh.items)if(snapshot.contains(key(item))&&found.put(key(item),item)!=null)throw new IllegalStateException("Ambiguous identity");
            List<Uri> uris=new ArrayList<>();List<SmartMediaScan.Item> approved=new ArrayList<>();for(String id:snapshot){SmartMediaScan.Item before=originals.get(id),after=found.get(id);String version=storeVersions.getOrDefault(before.volume,"");if(after==null||after.protectedItem||version.isEmpty()||!version.equals(MediaStore.getVersion(this,before.volume))||!SmartMediaScan.sameGalleryItem(before,after))throw new IllegalStateException("Selection changed");uris.add(after.uri);approved.add(after);}
            if(!HomePlanPolicy.completeBatch(snapshot.size(),uris.size(),new HashSet<>(uris).size()))throw new IllegalStateException("Incomplete batch");
            runOnUiThread(()->{if(destroyed||token!=epoch)return;job=null;loading=false;if(!resumed||!snapshot.equals(queued)||!AccessDecision.sameScope(access,ToolAccess.mediaMask(this),ToolAccess.PHOTOS)||!SmartMediaScan.hasPhotoAccess(this)){clearPrismStatus();toast("Photo access or selection changed. Review again.");if(!SmartMediaScan.hasPhotoAccess(this)){clear();accessScreen();}else{rememberChoices();open();}return;}
                try{PendingIntent intent=MediaStore.createTrashRequest(getContentResolver(),uris,true);cleanupReceipt=CleanupReceipt.capture(this,"Swipe photos",uris,approved);approvedPending=true;prismStatus("Waiting for Android");startIntentSenderForResult(intent.getIntentSender(),TRASH,null,0,0,0);}
                catch(Exception e){approvedPending=false;cleanupReceipt=null;showReview();toast("Android could not open Trash approval");}
            });
        }catch(Exception|OutOfMemoryError e){runOnUiThread(()->{if(destroyed||token!=epoch)return;job=null;loading=false;rememberChoices();open();toast("Photo or protection changed. Review refreshed.");});}});
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);if(request==PHOTO_ACCESS){permissionPending=false;reload=false;discardRestored();open();return;}if(request!=TRASH||!approvedPending||verifying)return;reload=false;approvedPending=false;verifyTrash(result==RESULT_OK);
    }
    private void verifyTrash(boolean approved){
        verificationApproved=approved;verifying=true;loading=true;prismStatus("Verifying Trash");
        CleanupReceipt.verifyAsync(this,cleanupReceipt,approved,this::prismProgress,verified->{
            if(destroyed)return;String notice=!approved?"Trash cancelled":verified.count()==0?"Cleanup not verified":verified.count()+" / "+verified.requested+" "+tr("photos confirmed in Trash");if(!verified.logged)notice+=" · History unavailable";
            cleanupReceipt=null;verificationApproved=false;clearPrismStatus();verifying=false;loading=false;
            for(String uri:verified.confirmed){verifiedRemoved.add(uri);queued.remove(uri);decisions.remove(uri);byUri.remove(uri);}undo.removeIf(item->verifiedRemoved.contains(key(item)));items.removeIf(item->verifiedRemoved.contains(key(item)));
            for(String uri:verified.confirmed)restoredChoices.remove(uri);
            rememberChoices();open();toast(notice);
        });
    }
    private void toast(String s){Toast.makeText(this,tr(s),Toast.LENGTH_SHORT).show();}
    @Override public void onBackPressed(){
        if(approvedPending||verifying)return;if(loading){if(reviewing){cancelWork();showReview();return;}clear();finish();return;}if(animating)return;
        if(reviewing){render();return;}if(decisions.isEmpty()){finish();return;}
        new AlertDialog.Builder(this,dialogTheme()).setTitle("Leave photo review?").setMessage("Session choices will reset. Photos already confirmed in Android Trash stay there.").setNegativeButton("Stay",null).setPositiveButton("Leave",(d,w)->finish()).show();
    }
    @Override protected void onStop(){super.onStop();if(!permissionPending&&!approvedPending&&!verifying&&!isFinishing()){backgrounded=true;if(loading){rememberChoices();cancelWork();reload=true;}}}
    @Override protected void onPause(){resumed=false;resetDrag();closeDetail();super.onPause();}
    @Override protected void onResume(){super.onResume();resumed=true;if(!approvedPending&&!permissionPending&&!verifying&&(reload||backgrounded)){if(!AccessDecision.sameScope(scanAccess,ToolAccess.mediaMask(this),ToolAccess.PHOTOS)||(ToolAccess.mediaMask(this)&4)!=0)discardRestored();else rememberChoices();reload=false;open();}backgrounded=false;}
    private int adaptivePreviewEdge(int requested){Runtime heap=Runtime.getRuntime();return PreviewWork.adaptiveEdge(requested,heap.maxMemory(),PreviewWork.remainingHeap(heap.maxMemory(),heap.totalMemory(),heap.freeMemory()));}
    @Override protected void onDestroy(){destroyed=true;cancelWork();worker.shutdownNow();previews.shutdownNow();super.onDestroy();}
}
