package com.clenova.app;

import android.app.Activity;
import android.content.ContentUris;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.OperationCanceledException;
import android.provider.MediaStore;
import android.util.Size;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;

/** Permission-scoped, bounded local metadata search. No upload, mutation or persisted index. */
public final class GallerySearchActivity extends Activity {
    static final String EXTRA_QUERY="gallery_query", EXTRA_KIND="gallery_kind";
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private CancellationSignal signal;
    private Future<?> future;
    private int generation,kind=SmartSearchPolicy.ALL;
    private boolean foreground,destroyed,dark,large,permissionPending;
    private AppPreferences prefs;
    private UiPolish.Palette palette;
    private EditText query;
    private LinearLayout results,tabs;
    private TextView status,access,largeButton;
    private static final class Item {
        final Uri uri;final String name,mime;final long bytes,modified;final boolean image;
        Bitmap thumbnail;
        Item(Uri uri,String name,String mime,long bytes,long modified,boolean image){this.uri=uri;this.name=name;this.mime=mime;this.bytes=bytes;this.modified=modified;this.image=image;}
    }
    private static final class Found {
        final List<Item> items=new ArrayList<>();
        boolean partial,available;
    }
    private int dp(float x){return UiKit.dp(this,x);}
    private String tr(String s){return AppStrings.translate(prefs.language(),s);}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void add(LinearLayout l,View v,int w,int h){l.addView(v,new LinearLayout.LayoutParams(w,h));}
    private void space(LinearLayout l,int n){add(l,new View(this),dp(n),dp(n));}
    private TextView text(String s,int size,int color,int weight){TextView t=new TextView(this);t.setText(tr(s));UiKit.typography(t,size,color,weight);return t;}
    private TextView button(String s,boolean selected,Runnable action){
        TextView t=text(s,14,selected?Color.WHITE:palette.ink,600);
        UiKit.buttonSurface(t,selected?UiPolish.CTA_BLUE:palette.card,selected?Color.WHITE:palette.ink,dark);
        t.setGravity(Gravity.CENTER);t.setPadding(dp(12),dp(8),dp(12),dp(8));t.setMinHeight(dp(48));
        t.setOnClickListener(v->{if(foreground&&!destroyed)action.run();});return t;
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);prefs=new AppPreferences(this);dark=UiKit.dark(this,prefs.appearance());palette=UiPolish.palette(dark);
        UiKit.systemBars(getWindow(),palette.background,dark);
        int initial=getIntent().getIntExtra(EXTRA_KIND,0);kind=initial>=0&&initial<=2?initial:0;
        String initialQuery=getIntent().getStringExtra(EXTRA_QUERY);if(!SmartSearchPolicy.validText(initialQuery))initialQuery="";
        LinearLayout root=col();root.setBackgroundColor(palette.background);int gutter=dp(UiKit.gutter(this));root.setPadding(gutter,dp(8),gutter,dp(12));root.setFocusableInTouchMode(true);
        LinearLayout head=row();add(head,UiKit.headerIcon(this,"back",tr("Back"),palette.ink,dark,this::finish),dp(48),dp(48));space(head,10);
        LinearLayout heading=col();add(heading,text("Smart gallery",23,palette.ink,700),-1,-2);add(heading,text("On-device search",12,palette.muted,500),-1,-2);head.addView(heading,new LinearLayout.LayoutParams(0,-2,1));add(head,new LivingAgentOrb(this,AgentOrbState.IDLE,false),dp(54),dp(54));add(root,head,-1,-2);space(root,12);
        query=new EditText(this);query.setSingleLine(true);query.setTextColor(palette.ink);query.setHintTextColor(palette.muted);query.setTextSize(15);query.setHint(tr("Search filename"));query.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(SmartSearchPolicy.MAX_QUERY)});query.setText(initialQuery);query.setSaveEnabled(false);query.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);UiKit.inputSurface(query,dark);query.setPadding(dp(16),dp(8),dp(16),dp(8));add(root,query,-1,-2);space(root,8);
        query.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){cancel();if(results!=null)results.removeAllViews();if(status!=null)status.setText(tr("Search to update results"));}public void afterTextChanged(android.text.Editable e){}});
        query.setOnEditorActionListener((v,id,event)->{if(id==android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH){search();return true;}return false;});
        tabs=row();add(root,tabs,-1,-2);bindTabs();space(root,8);
        LinearLayout actions=row();largeButton=button("100 MB or more",false,()->{large=!large;bindLarge();search();});actions.addView(largeButton,new LinearLayout.LayoutParams(0,-2,1));space(actions,8);actions.addView(button("Search",true,this::search),new LinearLayout.LayoutParams(0,-2,1));add(root,actions,-1,-2);space(root,8);
        access=button("Allow access",false,this::requestAccess);add(root,access,-1,-2);space(root,7);
        status=text("",12,palette.muted,500);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);add(root,status,-1,-2);space(root,8);
        ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);results=col();scroll.addView(results,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        TextView files=button("Browse selected folders and files",false,()->startActivity(new Intent(this,ManageFilesActivity.class)));add(root,files,-1,-2);
        space(root,6);add(root,text("Filename and size only. Nothing is changed.",11,palette.muted,400),-1,-2);setContentView(root);root.requestFocus();
    }
    private void bindTabs(){
        tabs.removeAllViews();String[] names={"All media","Photos","Videos"};
        for(int i=0;i<3;i++){final int n=i;if(i>0)space(tabs,6);TextView t=button(names[i],kind==i,()->{kind=n;bindTabs();search();});t.setSelected(kind==i);tabs.addView(t,new LinearLayout.LayoutParams(0,-2,1));}
    }
    private void bindLarge(){largeButton.setSelected(large);largeButton.setTextColor(large?Color.WHITE:palette.ink);UiKit.buttonSurface(largeButton,large?UiPolish.CTA_BLUE:palette.card,large?Color.WHITE:palette.ink,dark);}
    private int scope(){return kind==SmartSearchPolicy.PHOTOS?ToolAccess.PHOTOS:kind==SmartSearchPolicy.VIDEOS?ToolAccess.VIDEOS:ToolAccess.MEDIA;}
    private void requestAccess(){
        if(permissionPending)return;
        boolean launched=ToolAccess.canReselect(this,scope())?ToolAccess.launchReselection(this,scope(),901):ToolAccess.launch(this,scope(),901);
        permissionPending=launched;if(!launched)search();
    }
    private void cancel(){
        generation++;if(signal!=null){signal.cancel();signal=null;}if(future!=null){future.cancel(true);future=null;}
    }
    @Override protected void onResume(){super.onResume();foreground=true;permissionPending=false;search();}
    @Override protected void onPause(){foreground=false;cancel();if(results!=null)results.removeAllViews();super.onPause();}
    @Override protected void onDestroy(){destroyed=true;cancel();worker.shutdownNow();super.onDestroy();}
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] grants){super.onRequestPermissionsResult(request,permissions,grants);if(request==901){permissionPending=false;if(foreground)search();}}
    private void search(){
        if(!foreground||destroyed||query==null)return;
        cancel();results.removeAllViews();String q=query.getText().toString();
        android.view.inputmethod.InputMethodManager ime=(android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
        if(ime!=null)ime.hideSoftInputFromWindow(query.getWindowToken(),0);query.clearFocus();
        boolean photos=kind!=SmartSearchPolicy.VIDEOS&&ToolAccess.has(this,ToolAccess.PHOTOS),videos=kind!=SmartSearchPolicy.PHOTOS&&ToolAccess.has(this,ToolAccess.VIDEOS);
        access.setVisibility(ToolAccess.full(this,scope())?View.GONE:View.VISIBLE);
        access.setText(tr(ToolAccess.has(this,scope())?"Manage media access":ToolAccess.action(this,scope())));
        if(!SmartSearchPolicy.validText(q)){status.setText(tr("Invalid search"));return;}
        if(!photos&&!videos){status.setText(tr("Media access needed"));return;}
        status.setText(tr("Searching accessible media"));final int token=generation,mask=ToolAccess.mediaMask(this),target=kind;final boolean big=large;
        final CancellationSignal stop=new CancellationSignal();signal=stop;
        future=worker.submit(()->{
            Found found=new Found();
            try{
                if(target!=SmartSearchPolicy.VIDEOS){if(photos)read(true,q,big,stop,found);else found.partial=true;}
                if(target!=SmartSearchPolicy.PHOTOS){if(videos)read(false,q,big,stop,found);else found.partial=true;}
                found.items.sort(Comparator.comparingLong((Item item)->item.modified).reversed().thenComparing(item->item.name));
                if(found.items.size()>SmartSearchPolicy.MAX_RESULTS){found.partial=true;found.items.subList(SmartSearchPolicy.MAX_RESULTS,found.items.size()).clear();}
                if(Build.VERSION.SDK_INT>=29)for(Item item:found.items){
                    stop.throwIfCanceled();try{item.thumbnail=getContentResolver().loadThumbnail(item.uri,new Size(144,144),stop);}catch(OperationCanceledException e){throw e;}catch(Exception|OutOfMemoryError ignored){}
                }
                stop.throwIfCanceled();
            }catch(OperationCanceledException e){return;}catch(Exception|OutOfMemoryError e){found.partial=true;}
            runOnUiThread(()->{
                if(!foreground||destroyed||token!=generation||stop.isCanceled())return;
                signal=null;future=null;
                if(mask!=ToolAccess.mediaMask(this)){status.setText(tr("Media access changed. Search again."));return;}
                renderFound(found);
            });
        });
    }
    private void read(boolean image,String q,boolean big,CancellationSignal stop,Found out){
        int scope=image?ToolAccess.PHOTOS:ToolAccess.VIDEOS;if(!ToolAccess.full(this,scope))out.partial=true;
        Uri collection=image?MediaStore.Images.Media.EXTERNAL_CONTENT_URI:MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
        if(Build.VERSION.SDK_INT>=29)collection=image?MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL):MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL);
        int seen=0,matched=0;
        String[] projection=Build.VERSION.SDK_INT>=29?new String[]{"_id","_display_name","mime_type","_size","date_modified","volume_name"}:new String[]{"_id","_display_name","mime_type","_size","date_modified"};
        try(Cursor c=getContentResolver().query(collection,projection,null,null,"date_modified DESC, _id DESC",stop)){
            if(c==null){out.partial=true;return;}out.available=true;
            while(c.moveToNext()){
                stop.throwIfCanceled();if(++seen>SmartSearchPolicy.MAX_ROWS){out.partial=true;break;}
                String name=c.getString(1),mime=c.getString(2);long bytes=c.isNull(3)?-1:c.getLong(3);
                if(name==null||!SmartSearchPolicy.matches(q,name,mime)||!SmartSearchPolicy.sizeMatches(big,bytes))continue;
                if(++matched>SmartSearchPolicy.MAX_RESULTS){out.partial=true;break;}
                Uri source=collection;if(Build.VERSION.SDK_INT>=29){String volume=c.getString(5);if(volume==null||volume.isEmpty()){out.partial=true;continue;}source=image?MediaStore.Images.Media.getContentUri(volume):MediaStore.Video.Media.getContentUri(volume);}
                out.items.add(new Item(ContentUris.withAppendedId(source,c.getLong(0)),name,mime==null?(image?"image/*":"video/*"):mime,bytes,c.isNull(4)?0:c.getLong(4),image));
            }
        }catch(OperationCanceledException e){throw e;}catch(RuntimeException e){out.partial=true;}
    }
    private void renderFound(Found found){
        results.removeAllViews();status.setText(!found.available?tr("Check incomplete"):found.items.size()+" "+tr("matches shown")+(found.partial?" · "+tr("Partial check"):""));
        if(found.items.isEmpty()){add(results,text(found.available?"No matching media":"Media access needed",16,palette.ink,600),-1,-2);return;}
        for(Item item:found.items){
            LinearLayout tile=row();tile.setBackground(UiKit.card(this,dark));tile.setPadding(dp(10),dp(10),dp(10),dp(10));tile.setMinimumHeight(dp(68));
            ImageView picture=new ImageView(this);picture.setScaleType(ImageView.ScaleType.CENTER_CROP);picture.setBackground(UiKit.shape(this,palette.tint,12));picture.setClipToOutline(true);
            if(item.thumbnail!=null)picture.setImageBitmap(item.thumbnail);else picture.setImageResource(android.R.drawable.ic_menu_gallery);
            picture.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);add(tile,picture,dp(54),dp(54));space(tile,10);
            LinearLayout info=col();TextView name=text("",14,palette.ink,600);name.setText(item.name);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);add(info,name,-1,-2);space(info,4);
            add(info,text((item.bytes<0?tr("Unknown"):DeviceOverview.format(item.bytes))+" · "+(item.image?tr("Photos"):tr("Videos")),12,palette.muted,400),-1,-2);
            tile.addView(info,new LinearLayout.LayoutParams(0,-2,1));tile.setContentDescription(item.name);tile.setFocusable(true);tile.setOnClickListener(v->preview(item));add(results,tile,-1,-2);space(results,7);
        }
    }
    private void preview(Item item){
        if(!foreground||destroyed)return;
        int scope=item.image?ToolAccess.PHOTOS:ToolAccess.VIDEOS;
        if(!ToolAccess.has(this,scope)){search();return;}
        // Reopen the URI before showing the thumbnail, not a retained write grant.
        try(android.os.ParcelFileDescriptor p=getContentResolver().openFileDescriptor(item.uri,"r")){if(p==null){search();return;}}
        catch(Exception e){search();return;}
        LinearLayout body=col();body.setPadding(dp(18),dp(12),dp(18),dp(16));
        if(item.thumbnail!=null){ImageView image=new ImageView(this);image.setImageBitmap(item.thumbnail);image.setScaleType(ImageView.ScaleType.FIT_CENTER);add(body,image,-1,dp(190));space(body,8);}
        TextView name=text("",17,palette.ink,600);name.setText(item.name);add(body,name,-1,-2);
        add(body,text(item.bytes<0?"Unknown":DeviceOverview.format(item.bytes),13,palette.muted,500),-1,-2);
        add(body,text("Read-only preview",12,palette.muted,400),-1,-2);
        new android.app.AlertDialog.Builder(this,dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert).setView(body).setPositiveButton(tr("Close"),null).show();
    }
}
