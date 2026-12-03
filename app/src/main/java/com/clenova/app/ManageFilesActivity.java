package com.clenova.app;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.DocumentsContract;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;

/** Session-scoped SAF explorer; no broad storage access, no implicit removal. */
public final class ManageFilesActivity extends Activity {
    static final String EXTRA_SEARCH="selected_file_query";
    private static final int PICK=701,TREE=702,MOVE=703,COPY=704,PAGE=32;
    private static final String EXT=DownloadFiles.EXTERNAL;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private final LinkedHashMap<String,Entry> entries=new LinkedHashMap<>();
    private final LinkedHashSet<String> chosen=new LinkedHashSet<>();
    private final LinkedHashMap<String,Uri> roots=new LinkedHashMap<>();
    private final List<Uri> picked=new ArrayList<>();
    private final Map<String,View> visibleRows=new HashMap<>();
    private AppPreferences prefs;private DownloadFiles engine;
    private boolean dark,busy,destroyed,foreground,selectMode,grid,limited,folderTransition,pickerPending;
    private int bg,card,ink,muted,blue,pale,red,category,sort,page,epoch;
    private String query="",folderId="";
    private int restorePage=-1,restoreScroll=-1;
    private Uri visibleTree;
    private String visibleFolder="";
    private EditText searchView;
    private boolean syncingSearch;
    private ScrollView listScroll;
    private TextView folderHeading,chooseFolderButton;
    private Uri tree;
    private Entry moveEntry;
    private Uri pendingDestination;
    private boolean pendingCopy,refreshOnResume;
    private AgentSmartSheet sheet;
    private CancellationSignal signal;
    private Future<?> task;
    private LinearLayout list,footer;
    private TextView selectionLabel,deleteButton,statusLabel,browseButton;
    private PrismCompressOverlay prism;
    private static final String[] FILTERS={"All files","Images","Videos","Audio","Documents","Archives"};
    private static final String[] SORTS={"Newest first","Largest first","Name"};
    private static final class Entry{
        final String key,name,mime,id;final Uri uri;final long bytes,modified,flags;final boolean folder;final DownloadFiles.Item item;
        Entry(Uri u,String id,String name,String mime,long b,long m,long f,boolean dir,DownloadFiles.Item item){
            uri=u;this.id=id;key=LargeFilePolicy.identity(u.getAuthority(),id);this.name=name;this.mime=mime;bytes=b;modified=m;flags=f;folder=dir;this.item=item;
        }
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);prefs=new AppPreferences(this);dark=UiKit.dark(this,prefs.appearance());UiPolish.Palette p=UiPolish.palette(dark);bg=p.background;card=p.card;ink=p.ink;muted=p.muted;blue=p.accent;pale=p.tint;red=p.danger;
        engine=new DownloadFiles(this,prefs,new ProtectedFiles(this),new ProtectedFolders(this),true,false,true);
        UiKit.systemBars(getWindow(),bg,dark);
        if(state==null){
            String requested=getIntent().getStringExtra(EXTRA_SEARCH);if(SmartSearchPolicy.validText(requested))query=requested;
            Uri granted=new SetupFolderAccess(this).current();
            if(safeTree(granted)){folderId=DocumentsContract.getTreeDocumentId(granted);roots.put(folderId,granted);tree=granted;}
        }else restoreNavigation(state);
        render();
        refreshOnResume=tree!=null||!picked.isEmpty()||!roots.isEmpty();
    }
    // Reopen only still-readable entries. Never restore selection, mutation, or consent.
    private void restoreNavigation(Bundle state){
        for(String value:CompressionDraftPolicy.sources(state.getStringArrayList("files_roots"),DownloadFiles.LIMIT)){
            Uri uri=Uri.parse(value);if(safeTree(uri))roots.put(DocumentsContract.getTreeDocumentId(uri),uri);
        }
        for(String value:CompressionDraftPolicy.sources(state.getStringArrayList("files_picked"),DownloadFiles.LIMIT)){
            Uri uri=Uri.parse(value);if((EXT.equals(uri.getAuthority())||DownloadFiles.DOWNLOADS.equals(uri.getAuthority()))&&DocumentsContract.isDocumentUri(this,uri)&&grant(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION))picked.add(uri);
        }
        Uri savedTree=roots.get(state.getString("files_root",""));
        if(savedTree!=null){
            String currentId=state.getString("files_folder","");
            if(ManageFilePolicy.insideTree(DocumentsContract.getTreeDocumentId(savedTree),currentId)){tree=savedTree;folderId=currentId;}
        }
        query=state.getString("files_query","");if(query.length()>SmartSearchPolicy.MAX_QUERY)query=query.substring(0,SmartSearchPolicy.MAX_QUERY);
        category=Math.max(0,Math.min(FILTERS.length-1,state.getInt("files_category")));
        sort=Math.max(0,Math.min(SORTS.length-1,state.getInt("files_sort")));
        grid=state.getBoolean("files_grid");restorePage=Math.max(0,state.getInt("files_page"));
        restoreScroll=Math.max(0,state.getInt("files_scroll"));
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        List<String> rr=new ArrayList<>(),pp=new ArrayList<>();
        for(Uri uri:roots.values())rr.add(uri.toString());
        for(Uri uri:picked)pp.add(uri.toString());
        out.putStringArrayList("files_roots",new ArrayList<>(CompressionDraftPolicy.sources(rr,DownloadFiles.LIMIT)));
        out.putStringArrayList("files_picked",new ArrayList<>(CompressionDraftPolicy.sources(pp,DownloadFiles.LIMIT)));
        out.putString("files_root",tree==null?"":DocumentsContract.getTreeDocumentId(tree));out.putString("files_folder",folderId);
        out.putString("files_query",query);out.putInt("files_category",category);out.putInt("files_sort",sort);out.putBoolean("files_grid",grid);
        out.putInt("files_page",restorePage>=0?restorePage:page);out.putInt("files_scroll",restoreScroll>=0?restoreScroll:listScroll==null?0:listScroll.getScrollY());
    }
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private String tr(String s){return AppStrings.translate(prefs.language(),s);}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void add(LinearLayout l,View v,int w,int h){l.addView(v,new LinearLayout.LayoutParams(w,h));}
    private void weight(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
    private void gap(LinearLayout l,int n){add(l,new View(this),dp(n),dp(n));}
    private TextView text(String s,int n,int color,boolean bold){TextView t=new TextView(this);t.setText(tr(s));UiKit.typography(t,n,color,bold?600:400);return t;}
    private TextView button(String s,int color,int fill,Runnable action){TextView t=text(s,14,color,true);t.setGravity(Gravity.CENTER);UiKit.buttonSurface(t,fill,color,dark);t.setPadding(dp(9),dp(6),dp(9),dp(6));t.setFocusable(true);t.setOnClickListener(v->{if(!busy&&!destroyed)action.run();});return t;}
    private AlertDialog.Builder dialog(){return new AlertDialog.Builder(this,dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert);}
    private void toast(String s){if(!destroyed)Toast.makeText(this,tr(s),Toast.LENGTH_SHORT).show();}
    private String size(long n){if(n<0)return tr("Unknown");if(n>=1073741824L)return String.format(Locale.getDefault(),"%.1f GB",n/1073741824d);if(n>=1048576)return String.format(Locale.getDefault(),"%.1f MB",n/1048576d);if(n>=1024)return String.format(Locale.getDefault(),"%.0f KB",n/1024d);return n+" B";}
    private String date(long n){return n<=0?tr("Unknown date"):android.text.format.DateFormat.getMediumDateFormat(this).format(new Date(n));}
    private boolean motion(){android.view.accessibility.AccessibilityManager a=getSystemService(android.view.accessibility.AccessibilityManager.class);return android.animation.ValueAnimator.areAnimatorsEnabled()&&(a==null||!a.isTouchExplorationEnabled());}
    private boolean grant(Uri uri,int flag){return checkUriPermission(uri,android.os.Process.myPid(),android.os.Process.myUid(),flag)==android.content.pm.PackageManager.PERMISSION_GRANTED;}
    private boolean safeId(String id){return LargeFilePolicy.validFolder(id);}
    private boolean safeTree(Uri u){try{return u!=null&&EXT.equals(u.getAuthority())&&DocumentsContract.isTreeUri(u)&&safeId(DocumentsContract.getTreeDocumentId(u))&&grant(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception e){return false;}}
    private Entry fromItem(DownloadFiles.Item i){return new Entry(i.uri,i.id,i.name,i.mime,i.bytes,i.modified,i.flags,false,i);}
    private Entry folderEntry(Uri uri,String id,String name){return new Entry(uri,id,name,DocumentsContract.Document.MIME_TYPE_DIR,-1,-1,0,true,null);}
    private int type(Entry e){if(e.folder)return 0;if(e.mime.startsWith("image/"))return 1;if(e.mime.startsWith("video/"))return 2;if(e.mime.startsWith("audio/"))return 3;if(DownloadFiles.type(e.name,e.mime)==DownloadFiles.DOC)return 4;if(DownloadFiles.type(e.name,e.mime)==DownloadFiles.ARCHIVE)return 5;return 6;}
    private String fileType(Entry e){int dot=e.name.lastIndexOf('.');return e.folder?tr("Folder"):dot>=0&&dot+1<e.name.length()?e.name.substring(dot+1).toUpperCase(Locale.ROOT):e.mime;}
    private boolean mutable(Entry e){return e!=null&&!e.folder&&e.item!=null&&e.item.canDelete&&!DocumentsContract.isTreeUri(e.uri);}
    private boolean supports(Entry e,int flag){return mutable(e)&&(e.flags&flag)!=0;}
    private Uri sourceParentFor(Entry e){if(e==null||!EXT.equals(e.uri.getAuthority())||!safeId(e.id)||e.id.lastIndexOf('/')<0)return null;String parent=e.id.substring(0,e.id.lastIndexOf('/'));Uri direct=DocumentsContract.buildDocumentUri(EXT,parent);if(grant(direct,Intent.FLAG_GRANT_WRITE_URI_PERMISSION))return direct;for(Uri root:roots.values()){if(!safeTree(root))continue;String rootId=DocumentsContract.getTreeDocumentId(root);if(parent.equals(rootId)||parent.startsWith(rootId+"/")){Uri granted=DocumentsContract.buildDocumentUriUsingTree(root,parent);if(grant(granted,Intent.FLAG_GRANT_WRITE_URI_PERMISSION))return granted;}}return null;}
    private String location(Entry e){if(EXT.equals(e.uri.getAuthority())&&safeId(e.id)){String path=e.id.substring(e.id.indexOf(':')+1);int last=path.lastIndexOf('/');return last>0?path.substring(0,last):path;}return tr("Selected document");}
    private String folderLabel(){
        if(tree==null)return "Files";
        return folderId.substring(Math.max(folderId.lastIndexOf('/'),folderId.indexOf(':'))+1);
    }
    private void render(){
        if(destroyed)return;LinearLayout root=col();root.setBackgroundColor(bg);root.setPadding(dp(UiKit.gutter(this)),dp(8),dp(UiKit.gutter(this)),dp(10));root.setFocusableInTouchMode(true);
        LinearLayout h=row();add(h,UiKit.headerIcon(this,"back",tr("Back"),ink,dark,this::onBackPressed),dp(48),dp(48));TextView title=text("Manage Files",20,ink,true);title.setGravity(Gravity.CENTER);weight(h,title);TextView menu=button("⋮",ink,card,this::menu);menu.setTextSize(24);menu.setContentDescription(tr("File options"));add(h,menu,dp(48),dp(48));UiKit.headerRow(h);add(root,h,-1,-2);gap(root,6);
        EditText search=new EditText(this);searchView=search;search.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(SmartSearchPolicy.MAX_QUERY)});search.setSingleLine(true);search.setTextSize(14);search.setTextColor(ink);search.setHintTextColor(muted);search.setHint(tr("Search files"));UiKit.inputSurface(search,dark);search.setPadding(dp(15),0,dp(15),0);search.setText(query);add(root,search,-1,-2);gap(root,10);
        try{StatFs fs=new StatFs(Environment.getDataDirectory().getAbsolutePath());long total=fs.getTotalBytes(),free=fs.getAvailableBytes();if(total>0){LinearLayout storage=row();weight(storage,text("Internal storage",13,ink,true));add(storage,text(size(free)+" "+tr("free"),12,muted,false),-2,-2);add(root,storage,-1,-2);gap(root,6);ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(1000);bar.setProgress((int)Math.max(0,Math.min(1000,1000d*(total-free)/total)));bar.setProgressTintList(android.content.res.ColorStateList.valueOf(blue));add(root,bar,-1,dp(4));gap(root,10);}}catch(Exception ignored){}
        HorizontalScrollView scrollTabs=new HorizontalScrollView(this);scrollTabs.setHorizontalScrollBarEnabled(false);LinearLayout tabs=row();for(int n=0;n<FILTERS.length;n++){final int index=n;if(n>0)gap(tabs,6);TextView chip=button(FILTERS[n],category==n?Color.WHITE:muted,category==n?blue:card,()->{if(busy||!foreground)return;if(category!=index)chosen.clear();category=index;page=0;render();});chip.setSelected(category==n);add(tabs,chip,-2,dp(40));}scrollTabs.addView(tabs,new HorizontalScrollView.LayoutParams(-2,-2));add(root,scrollTabs,-1,dp(42));gap(root,8);
        LinearLayout toolbar=row();TextView heading=text(folderLabel(),14,ink,true);folderHeading=heading;heading.setMaxLines(1);heading.setEllipsize(android.text.TextUtils.TruncateAt.END);weight(toolbar,heading);TextView sortButton=button(SORTS[sort]+" ▾",muted,card,()->dialog().setTitle(tr("Sort files")).setSingleChoiceItems(SORTS,sort,(d,w)->{if(busy||!foreground){d.dismiss();return;}sort=w;page=0;d.dismiss();render();}).setNegativeButton(tr("Cancel"),null).show());add(toolbar,sortButton,-2,dp(42));TextView toggle=button(grid?"☷":"▦",muted,card,()->{if(busy||!foreground)return;grid=!grid;render();});toggle.setContentDescription(tr(grid?"List view":"Grid view"));add(toolbar,toggle,dp(42),dp(42));add(root,toolbar,-1,-2);
        statusLabel=text("",11,muted,false);add(root,statusLabel,-1,-2);statusLabel.setVisibility(View.GONE);
        ScrollView sc=new ScrollView(this);listScroll=sc;sc.setVerticalScrollBarEnabled(false);list=col();sc.addView(list,new ScrollView.LayoutParams(-1,-2));root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));gap(root,7);
        footer=row();selectionLabel=text("",12,muted,true);weight(footer,selectionLabel);deleteButton=button("Delete selected",Color.WHITE,blue,this::confirmSelection);deleteButton.setMinHeight(dp(48));add(footer,deleteButton,-2,-2);add(root,footer,-1,-2);browseButton=button("Browse files +",Color.WHITE,blue,this::browse);browseButton.setMinHeight(dp(52));LinearLayout sources=row();
        chooseFolderButton=button("Choose folder",blue,card,()->chooseFolder(TREE));chooseFolderButton.setMinHeight(dp(52));
        weight(sources,chooseFolderButton);gap(sources,8);weight(sources,browseButton);add(root,sources,-1,-2);
        search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){if(syncingSearch)return;String next=s.toString();if(!query.equals(next))chosen.clear();query=next;page=0;restorePage=-1;restoreScroll=-1;if(!busy)renderList();}public void afterTextChanged(android.text.Editable s){}});
        setContentView(root);root.requestFocus();renderList();
    }
    private void menu(){if(busy||!foreground)return;String[] options={tr("Choose folder"),tr("Browse files"),tr("Select files"),tr("Refresh"),tr("Clear session list")};dialog().setItems(options,(d,w)->{if(busy||!foreground)return;if(w==0)chooseFolder(TREE);else if(w==1)browse();else if(w==2){selectMode=true;renderList();}else if(w==3)refresh();else{picked.clear();roots.clear();tree=null;folderId="";entries.clear();chosen.clear();selectMode=false;render();}}).show();}
    private void browse(){if(busy||pickerPending||!foreground)return;Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.setType("*/*");intent.addCategory(Intent.CATEGORY_OPENABLE);intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);if(Build.VERSION.SDK_INT>=26){Uri start=tree!=null&&safeTree(tree)&&ManageFilePolicy.insideTree(DocumentsContract.getTreeDocumentId(tree),folderId)?DocumentsContract.buildDocumentUriUsingTree(tree,folderId):DocumentsContract.buildDocumentUri(EXT,"primary:Documents");intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI,start);}try{pickerPending=true;startActivityForResult(intent,PICK);}catch(ActivityNotFoundException e){pickerPending=false;toast("No Android file picker available");}}
    private void chooseFolder(int code){if(busy||pickerPending||!foreground)return;Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);try{pickerPending=true;startActivityForResult(intent,code);}catch(ActivityNotFoundException e){pickerPending=false;moveEntry=null;toast("No folder picker available");}}
    private void refresh(){
        if(destroyed)return;
        if(!foreground){refreshOnResume=true;return;}
        if(busy)return;
        refreshOnResume=false;closeSheet();chosen.clear();selectMode=false;
        if(!Objects.equals(visibleTree,tree)||!visibleFolder.equals(folderId)){
            visibleTree=tree;visibleFolder=folderId;entries.clear();visibleRows.clear();if(list!=null)list.removeAllViews();
            if(listScroll!=null)listScroll.scrollTo(0,0);
        }
        if(folderHeading!=null)folderHeading.setText(tr(folderLabel()));
        if(searchView!=null&&!searchView.getText().toString().equals(query)){
            syncingSearch=true;searchView.setText(query);syncingSearch=false;
        }
        busy=true;updateFooter();final int token=++epoch;final Uri currentTree=tree;final String currentId=folderId;final List<Uri> docs=new ArrayList<>(picked);final List<Uri> grantedRoots=new ArrayList<>(roots.values());CancellationSignal cancel=new CancellationSignal();signal=cancel;showBusy("Reading accessible files");
        task=io.submit(()->{engine=new DownloadFiles(this,prefs,new ProtectedFiles(this),new ProtectedFolders(this),true,false,true);Map<String,Entry> result=new LinkedHashMap<>();boolean partial=false;try{
            if(currentTree==null){for(Uri u:grantedRoots){cancel.throwIfCanceled();if(safeTree(u)){String id=DocumentsContract.getTreeDocumentId(u);String name=id.substring(Math.max(id.lastIndexOf('/'),id.indexOf(':'))+1);Entry e=folderEntry(u,id,name);result.put(e.key,e);}}
                for(DownloadFiles.Item i:engine.readAll(docs,cancel)){Entry e=fromItem(i);result.put(e.key,e);}partial=docs.size()>DownloadFiles.LIMIT||engine.partial();
            }else if(safeTree(currentTree)&&safeId(currentId)){
                String root=DocumentsContract.getTreeDocumentId(currentTree);if(!ManageFilePolicy.insideTree(root,currentId))throw new SecurityException();
                Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(currentTree,currentId);
                try(Cursor cursor=getContentResolver().query(children,new String[]{"document_id","_display_name","mime_type"},null,null,null,cancel)){
                    if(cursor==null)throw new IOExceptionLike();int inspected=0;while(cursor.moveToNext()){cancel.throwIfCanceled();if(inspected++>=DownloadFiles.LIMIT){partial=true;break;}String id=cursor.getString(0),name=cursor.getString(1),mime=cursor.getString(2);if(id==null||name==null||mime==null||!ManageFilePolicy.directChild(currentId,id)){partial=true;continue;}Uri u=DocumentsContract.buildDocumentUriUsingTree(currentTree,id);if(DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)){Entry e=folderEntry(u,id,name);result.put(e.key,e);}else{DownloadFiles.Item i=engine.read(u,cancel);if(i!=null){Entry e=fromItem(i);result.put(e.key,e);}else partial=true;}}
                }
            }else partial=true;
        }catch(Exception|OutOfMemoryError e){partial=true;}
        final boolean truncated=partial;runOnUiThread(()->{if(destroyed||token!=epoch)return;busy=false;signal=null;
            if(cancel.isCanceled()){
                entries.clear();limited=false;
                if(statusLabel!=null)statusLabel.setVisibility(View.GONE);
                if(refreshOnResume&&foreground&&!pickerPending){refresh();return;}
                renderList();
                return;
            }
            entries.clear();entries.putAll(result);limited=truncated;
            if(restorePage>=0){page=restorePage;restorePage=-1;}
            if(statusLabel!=null)statusLabel.setVisibility(View.GONE);
            renderList();
            if(restoreScroll>=0&&listScroll!=null){int y=restoreScroll;restoreScroll=-1;ScrollView sc=listScroll;sc.post(()->{if(sc==listScroll)sc.scrollTo(0,y);});}
            if(folderTransition){folderTransition=false;if(motion()&&list!=null){list.setAlpha(.55f);list.setTranslationY(dp(10));list.animate().alpha(1).translationY(0).setDuration(210).start();}}});});
    }
    private static final class IOExceptionLike extends RuntimeException{}
    private void showBusy(String message){if(statusLabel!=null){statusLabel.setText(tr(message));statusLabel.setVisibility(View.VISIBLE);}if(browseButton!=null)browseButton.setEnabled(false);if(chooseFolderButton!=null)chooseFolderButton.setEnabled(false);if(deleteButton!=null)deleteButton.setEnabled(false);}
    private void renderList(){
        if(list==null||destroyed||busy)return;list.removeAllViews();visibleRows.clear();List<Entry> shown=new ArrayList<>();String q=query.trim();for(Entry e:entries.values())if((category==0||e.folder||type(e)==category)&&SmartSearchPolicy.matches(q,e.name,e.mime))shown.add(e);
        Comparator<Entry> order=sort==1?Comparator.comparingLong((Entry e)->e.bytes).reversed():sort==2?Comparator.comparing((Entry e)->e.name,String.CASE_INSENSITIVE_ORDER):Comparator.comparingLong((Entry e)->e.modified).reversed();shown.sort(Comparator.comparing((Entry e)->!e.folder).thenComparing(order).thenComparing(e->e.key));
        if(limited){TextView warning=text("Limited file access or folder coverage",11,muted,false);add(list,warning,-1,-2);gap(list,8);}
        if(shown.isEmpty()){LinearLayout empty=col();empty.setGravity(Gravity.CENTER);empty.setPadding(dp(10),dp(28),dp(10),dp(28));TextView t=text(entries.isEmpty()?(limited?"Folder unavailable or incomplete":tree==null?"Choose files to get started":"No files found"):"No matching files",17,ink,true);t.setGravity(Gravity.CENTER);add(empty,t,-1,-2);gap(empty,8);TextView detail=text(limited?"Refresh or choose the folder again to check access.":tree==null?"Only files and folders you choose are accessible.":"No accessible files in this folder.",12,muted,false);detail.setGravity(Gravity.CENTER);add(empty,detail,-1,-2);add(list,empty,-1,-2);}
        int pages=Math.max(1,(shown.size()+PAGE-1)/PAGE);page=Math.max(0,Math.min(page,pages-1));int from=page*PAGE,to=Math.min(shown.size(),from+PAGE);
        if(grid){for(int n=from;n<to;n+=2){LinearLayout r=row();for(int k=0;k<2;k++){if(k>0)gap(r,7);if(n+k<to)r.addView(fileRow(shown.get(n+k),true),new LinearLayout.LayoutParams(0,-2,1));else r.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));}add(list,r,-1,-2);}}
        else for(int n=from;n<to;n++){add(list,fileRow(shown.get(n),false),-1,-2);View line=new View(this);line.setBackgroundColor(UiPolish.palette(dark).divider);add(list,line,-1,dp(1));}
        if(pages>1){LinearLayout p=row();TextView prev=button("Previous",blue,card,()->{page--;renderList();listScroll.scrollTo(0,0);}),next=button("Next",blue,card,()->{page++;renderList();listScroll.scrollTo(0,0);});prev.setEnabled(page>0);next.setEnabled(page+1<pages);weight(p,prev);TextView count=text((page+1)+" / "+pages,12,muted,false);count.setGravity(Gravity.CENTER);weight(p,count);weight(p,next);add(list,p,-1,dp(44));}
        updateFooter();
    }
    private View fileRow(Entry e,boolean tile){
        LinearLayout r=tile?col():row();r.setPadding(dp(4),dp(9),dp(4),dp(9));if(tile)r.setGravity(Gravity.CENTER);FileIcon icon=new FileIcon(e);add(r,icon,dp(tile?52:42),dp(tile?52:42));gap(r,8);LinearLayout copy=col();TextView name=text(e.name,14,ink,true);name.setMaxLines(tile?2:1);name.setEllipsize(android.text.TextUtils.TruncateAt.END);add(copy,name,-1,-2);gap(copy,3);add(copy,text(e.folder?tr("Folder"):size(e.bytes)+" · "+date(e.modified),11,muted,false),-1,-2);if(tile)add(r,copy,-1,-2);else weight(r,copy);
        TextView more=button(selectMode&&!e.folder?(chosen.contains(e.key)?"✓":"○"):e.folder?"›":"⋮",chosen.contains(e.key)?blue:muted,card,()->{if(selectMode&&!e.folder)toggle(e);else openEntry(e);});more.setContentDescription(tr(selectMode?"Select file":e.folder?"Open folder":"File details")+", "+e.name);add(r,more,dp(42),dp(44));r.setContentDescription(e.name+", "+(e.folder?tr("Folder"):size(e.bytes)));r.setFocusable(true);r.setClickable(true);r.setOnClickListener(v->{if(!busy){if(selectMode&&!e.folder)toggle(e);else openEntry(e);}});r.setOnLongClickListener(v->{if(busy||e.folder)return false;selectMode=true;toggle(e);return true;});visibleRows.put(e.key,r);return r;
    }
    private void toggle(Entry e){if(busy||!foreground||destroyed||entries.get(e.key)!=e)return;if(!mutable(e)){toast("This file is read-only or protected");return;}if(!chosen.remove(e.key)){if(chosen.size()>=DownloadFiles.DELETE_LIMIT){toast("Select up to 50 files");return;}chosen.add(e.key);}renderList();}
    private void updateFooter(){if(footer==null)return;footer.setVisibility(selectMode||!chosen.isEmpty()?View.VISIBLE:View.GONE);selectionLabel.setText(chosen.size()+" "+tr("selected"));deleteButton.setEnabled(!busy&&!chosen.isEmpty()&&chosen.size()<=DownloadFiles.DELETE_LIMIT);deleteButton.setAlpha(deleteButton.isEnabled()?1f:.4f);browseButton.setVisibility(selectMode?View.GONE:View.VISIBLE);chooseFolderButton.setVisibility(selectMode?View.GONE:View.VISIBLE);browseButton.setEnabled(!busy);chooseFolderButton.setEnabled(!busy);if(selectMode){selectionLabel.setText(chosen.size()+" "+tr("selected")+" · "+tr("Tap Back to finish"));}}
    private void openEntry(Entry e){if(busy||!foreground||entries.get(e.key)!=e)return;if(e.folder){folderTransition=true;if(tree==null){tree=e.uri;folderId=DocumentsContract.getTreeDocumentId(tree);}else folderId=e.id;chosen.clear();query="";page=0;refresh();}else details(e);}
    private void closeSheet(){if(sheet!=null){AgentSmartSheet old=sheet;sheet=null;old.dismiss();}}
    private void details(Entry e){
        if(busy||!foreground||entries.get(e.key)!=e)return;closeSheet();AgentSmartSheet next=new AgentSmartSheet(this,7,tr("File details"),dark,motion(),false,tr("Expand sheet"),tr("Collapse sheet"),tr("Close sheet"));sheet=next;next.setOnDismissListener(d->{if(sheet==next)sheet=null;});LinearLayout content=col();content.setPadding(dp(8),dp(8),dp(8),dp(4));LinearLayout hero=col();hero.setGravity(Gravity.CENTER);add(hero,new FileIcon(e),dp(78),dp(78));gap(hero,8);TextView name=text(e.name,18,ink,true);name.setGravity(Gravity.CENTER);add(hero,name,-1,-2);gap(hero,4);TextView desc=text(size(e.bytes)+" · "+fileType(e),12,muted,false);desc.setGravity(Gravity.CENTER);add(hero,desc,-1,-2);add(content,hero,-1,-2);gap(content,12);
        LinearLayout metadata=col();metadata.setBackground(UiKit.shape(this,dark?card:0xfff5f7fb,14));metadata.setPadding(dp(12),dp(8),dp(12),dp(8));meta(metadata,"Location",location(e));meta(metadata,"Modified",date(e.modified));meta(metadata,"File type",fileType(e));meta(metadata,"Size",size(e.bytes));add(content,metadata,-1,-2);gap(content,10);
        LinearLayout actions=row();action(actions,"Share",true,()->share(e));action(actions,"Rename",supports(e,DocumentsContract.Document.FLAG_SUPPORTS_RENAME),()->rename(e));action(actions,"Move",supports(e,DocumentsContract.Document.FLAG_SUPPORTS_MOVE),()->{if(sourceParentFor(e)==null){toast("Choose the source folder first to grant move access");return;}moveEntry=e;closeSheet();chooseFolder(MOVE);});action(actions,"Delete",mutable(e),()->confirmDelete(Collections.singletonList(e)));add(content,actions,-1,-2);gap(content,5);TextView copy=button("Copy to folder",blue,card,()->{moveEntry=e;closeSheet();chooseFolder(COPY);});copy.setEnabled(copyable(e));copy.setAlpha(copyable(e)?1f:.35f);add(content,copy,-1,dp(44));
        if(!mutable(e)){gap(content,6);add(content,text("Protected or read-only. For eligible files, choose the file directly with Browse files.",11,muted,false),-1,-2);}
        ScrollView sc=new ScrollView(this);sc.setVerticalScrollBarEnabled(false);sc.addView(content,new ScrollView.LayoutParams(-1,-2));LinearLayout wrap=col();wrap.addView(sc,new LinearLayout.LayoutParams(-1,0,1));gap(wrap,8);add(wrap,button("Open file",Color.WHITE,blue,()->openFile(e)),-1,dp(49));next.setWorkspace(tr("File details"),wrap,this::closeSheet,false);next.show();
    }
    private void meta(LinearLayout l,String name,String value){LinearLayout r=row();weight(r,text(name,12,muted,false));TextView t=text(value,12,ink,true);t.setMaxLines(2);t.setGravity(Gravity.END);r.addView(t,new LinearLayout.LayoutParams(0,-2,1));add(l,r,-1,dp(36));}
    private void action(LinearLayout r,String label,boolean enabled,Runnable op){TextView b=button(label,label.equals("Delete")?red:blue,card,op);b.setTextSize(12);b.setEnabled(enabled);b.setAlpha(enabled?1f:.35f);r.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));}
    private void openFile(Entry e){try{Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(e.uri,e.mime);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(i);}catch(Exception ex){toast("No app can open this file");}}
    private void share(Entry e){try{Intent i=new Intent(Intent.ACTION_SEND);i.setType(e.mime);i.putExtra(Intent.EXTRA_STREAM,e.uri);i.setClipData(ClipData.newRawUri(e.name,e.uri));i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,tr("Share file")));}catch(Exception ex){toast("No sharing app available");}}
    private void rename(Entry e){if(!supports(e,DocumentsContract.Document.FLAG_SUPPORTS_RENAME))return;EditText input=new EditText(this);input.setSingleLine(true);input.setText(e.name);dialog().setTitle(tr("Rename file")).setView(input).setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Rename"),(d,w)->{String name=input.getText().toString().trim();if(!ManageFilePolicy.validName(name)){toast("Invalid file name");return;}if(name.equals(e.name))return;mutate(e,name,null);}).show();}
    private boolean copyable(Entry e){return e!=null&&!e.folder&&e.item!=null&&e.item.verifiedLocation&&e.bytes>=0&&e.modified>0&&(e.flags&DocumentsContract.Document.FLAG_VIRTUAL_DOCUMENT)==0&&ManageFilePolicy.validName(e.name)&&grant(e.uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}
    private boolean destinationAllowed(String id){
        if(!(LargeFilePolicy.safeRoot(id,"Download")||LargeFilePolicy.safeRoot(id,"Documents")))return false;
        for(ProtectedFolders.Entry f:new ProtectedFolders(this).entries())if(!EXT.equals(f.authority)||FolderExclusion.matches(f.authority,f.documentId,EXT,id))return false;
        for(ProtectedFiles.Entry f:new ProtectedFiles(this).entries())try{Uri u=Uri.parse(f.key);if(!EXT.equals(u.getAuthority())||LargeFilePolicy.identity(EXT,DocumentsContract.getDocumentId(u)).equals(LargeFilePolicy.identity(EXT,id)))return false;}catch(RuntimeException ex){return false;}
        return true;
    }
    private boolean absentFromParent(Uri parent,String id,String name,CancellationSignal cancel)throws Exception{
        String parentId=DocumentsContract.getDocumentId(parent);
        Uri children=DocumentsContract.isTreeUri(parent)?DocumentsContract.buildChildDocumentsUriUsingTree(parent,parentId):DocumentsContract.buildChildDocumentsUri(EXT,parentId);
        try(Cursor cursor=getContentResolver().query(children,new String[]{"document_id","_display_name"},null,null,null,cancel)){
            if(cursor==null)return false;int count=0;
            while(cursor.moveToNext()){cancel.throwIfCanceled();if(++count>10000)return false;String existing=cursor.getString(0),label=cursor.getString(1);if(existing==null||label==null||existing.equalsIgnoreCase(id)||label.equalsIgnoreCase(name))return false;}
            return true;
        }
    }
    private byte[] digest(Uri uri,long bytes,CancellationSignal cancel)throws Exception{
        try(InputStream in=getContentResolver().openInputStream(uri)){return ManageFilePolicy.transfer(in,null,bytes,cancel::throwIfCanceled);}
    }
    private boolean verifiedDestination(Uri result,String expectedId,String name,Entry source,byte[] hash,CancellationSignal cancel)throws Exception{
        if(result==null||!EXT.equals(result.getAuthority())||!expectedId.equals(DocumentsContract.getDocumentId(result)))return false;
        try(Cursor c=getContentResolver().query(result,new String[]{"_display_name","_size","mime_type"},null,null,null,cancel)){
            if(c==null||!c.moveToFirst()||c.isNull(1)||c.getLong(1)!=source.bytes||!name.equals(c.getString(0))||!source.mime.equals(c.getString(2)))return false;
        }
        return MessageDigest.isEqual(hash,digest(result,source.bytes,cancel));
    }
    private void mutate(Entry e,String newName,Uri targetTree){
        if(busy||!foreground||!mutable(e))return;boolean moving=targetTree!=null;int flag=moving?DocumentsContract.Document.FLAG_SUPPORTS_MOVE:DocumentsContract.Document.FLAG_SUPPORTS_RENAME;if(!supports(e,flag))return;
        final Uri grantedParent=sourceParentFor(e);if(grantedParent==null){toast("Choose the source folder first to verify safe file changes");return;}
        if(moving&&(!safeTree(targetTree)||!grant(targetTree,Intent.FLAG_GRANT_WRITE_URI_PERMISSION))){toast("Choose a supported writable folder");return;}
        final String name=moving?e.name:newName;if(!ManageFilePolicy.validName(name))return;
        closeSheet();busy=true;showBusy(moving?"Moving file":"Renaming file");final int token=++epoch;CancellationSignal cancel=new CancellationSignal();signal=cancel;
        task=io.submit(()->{Uri result=null;boolean verified=false;try{
            String oldParent=e.id.substring(0,e.id.lastIndexOf('/')),targetId=moving?DocumentsContract.getTreeDocumentId(targetTree):oldParent;
            String expected=ManageFilePolicy.destination(targetId,name);Uri dest=moving?DocumentsContract.buildDocumentUriUsingTree(targetTree,targetId):grantedParent;
            if(expected==null||expected.equalsIgnoreCase(e.id)||!destinationAllowed(expected)||!grant(dest,Intent.FLAG_GRANT_WRITE_URI_PERMISSION)||!absentFromParent(dest,expected,name,cancel))throw new SecurityException();
            DownloadFiles.Item fresh=engine.read(e.uri,cancel);if(!DownloadFiles.unchanged(e.item,fresh)||(fresh.flags&flag)==0)throw new SecurityException();
            byte[] hash=digest(e.uri,e.bytes,cancel);
            if(!DownloadFiles.unchanged(e.item,engine.read(e.uri,cancel))||!destinationAllowed(expected)||!absentFromParent(dest,expected,name,cancel))throw new SecurityException();
            cancel.throwIfCanceled();result=moving?DocumentsContract.moveDocument(getContentResolver(),e.uri,grantedParent,dest):DocumentsContract.renameDocument(getContentResolver(),e.uri,name);
            verified=verifiedDestination(result,expected,name,e,hash,cancel)&&absentFromParent(grantedParent,e.id,e.name,cancel);
        }catch(Exception|OutOfMemoryError ignored){}final Uri returned=result;final boolean ok=verified;runOnUiThread(()->{if(destroyed||token!=epoch)return;busy=false;signal=null;if(returned!=null){picked.remove(e.uri);if(moving&&safeTree(targetTree))roots.put(DocumentsContract.getTreeDocumentId(targetTree),targetTree);if(grant(returned,Intent.FLAG_GRANT_READ_URI_PERMISSION)&&!picked.contains(returned))picked.add(returned);}toast(ok?(moving?"File moved":"File renamed"):"Operation not verified. Refresh and check the file.");refresh();});});
    }
    private void copyFile(Entry e,Uri targetTree){
        if(busy||!foreground||!copyable(e)||!safeTree(targetTree)||!grant(targetTree,Intent.FLAG_GRANT_WRITE_URI_PERMISSION)){toast("Choose a readable file and writable folder");return;}
        closeSheet();busy=true;showBusy("Copying file");final int token=++epoch;CancellationSignal cancel=new CancellationSignal();signal=cancel;
        task=io.submit(()->{Uri result=null;boolean created=false,ok=false;try{
            String parentId=DocumentsContract.getTreeDocumentId(targetTree),expected=ManageFilePolicy.destination(parentId,e.name);Uri parent=DocumentsContract.buildDocumentUriUsingTree(targetTree,parentId);
            if(expected==null||expected.equalsIgnoreCase(e.id)||!destinationAllowed(expected)||!grant(parent,Intent.FLAG_GRANT_WRITE_URI_PERMISSION)||!absentFromParent(parent,expected,e.name,cancel))throw new SecurityException();
            if(!sameReadable(e,engine.read(e.uri,cancel)))throw new IOException("Source changed");
            byte[] original=digest(e.uri,e.bytes,cancel);cancel.throwIfCanceled();
            if(!destinationAllowed(expected)||!absentFromParent(parent,expected,e.name,cancel))throw new SecurityException();
            result=DocumentsContract.createDocument(getContentResolver(),parent,e.mime,e.name);
            if(result==null||!EXT.equals(result.getAuthority())||!expected.equals(DocumentsContract.getDocumentId(result))||result.equals(e.uri))throw new IOException("Unexpected destination");
            try(Cursor c=getContentResolver().query(result,new String[]{"_size"},null,null,null,cancel)){if(c==null||!c.moveToFirst()||c.isNull(0)||c.getLong(0)!=0)throw new IOException("Destination not empty");}
            created=true;byte[] written;
            try(InputStream in=getContentResolver().openInputStream(e.uri);OutputStream out=getContentResolver().openOutputStream(result,"w")){if(out==null)throw new IOException("Cannot write copy");written=ManageFilePolicy.transfer(in,out,e.bytes,cancel::throwIfCanceled);out.flush();}
            ok=MessageDigest.isEqual(original,written)&&sameReadable(e,engine.read(e.uri,cancel))&&MessageDigest.isEqual(original,digest(e.uri,e.bytes,cancel))&&verifiedDestination(result,expected,e.name,e,original,cancel);
        }catch(Exception|OutOfMemoryError ignored){}finally{if(created&&!ok&&result!=null)try{DocumentsContract.deleteDocument(getContentResolver(),result);}catch(Exception ignored){}}
        final Uri returned=result;final boolean verified=ok;runOnUiThread(()->{if(destroyed||token!=epoch)return;busy=false;signal=null;if(verified){roots.put(DocumentsContract.getTreeDocumentId(targetTree),targetTree);if(!picked.contains(returned)&&grant(returned,Intent.FLAG_GRANT_READ_URI_PERMISSION))picked.add(returned);}toast(verified?"File copied and verified":"Copy not verified. Check the destination folder.");refresh();});});
    }
    private boolean sameReadable(Entry e,DownloadFiles.Item now){return now!=null&&now.verifiedLocation&&e.uri.equals(now.uri)&&e.id.equals(now.id)&&e.name.equals(now.name)&&e.mime.equals(now.mime)&&e.bytes==now.bytes&&e.modified==now.modified;}
    private void confirmSelection(){List<Entry> files=new ArrayList<>();for(String id:chosen){Entry e=entries.get(id);if(mutable(e))files.add(e);}if(files.size()!=chosen.size()||files.isEmpty()){toast("Selection changed. Review again.");return;}confirmDelete(files);}
    private void confirmDelete(List<Entry> selected){
        if(busy||!foreground||selected.isEmpty()||selected.size()>DownloadFiles.DELETE_LIMIT)return;for(Entry e:selected)if(!mutable(e)){toast("Protected or read-only file");return;}
        final List<Entry> approved=new ArrayList<>(selected);StringBuilder message=new StringBuilder().append(approved.size()).append(" ").append(tr("files will be permanently removed. This cannot be undone."));for(Entry e:approved)message.append("\n• ").append(e.name).append(" · ").append(location(e)).append(" · ").append(size(e.bytes));dialog().setTitle(tr("Delete selected files?")).setMessage(message.toString()).setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Delete"),(d,w)->remove(approved)).show();
    }
    private void remove(List<Entry> selected){
        if(busy||!foreground||destroyed)return;for(Entry e:selected)if(entries.get(e.key)!=e||!mutable(e)){toast("Selection changed. Review again.");return;}closeSheet();busy=true;final int token=++epoch;CancellationSignal cancel=new CancellationSignal();signal=cancel;List<DownloadFiles.Item> files=new ArrayList<>();for(Entry e:selected)files.add(e.item);showBusy("Checking file protection");
        View target=deleteButton!=null&&footer!=null&&footer.getVisibility()==View.VISIBLE?deleteButton:visibleRows.get(selected.get(0).key);if(target==null)target=browseButton;if(motion()&&target!=null){FrameLayout host=findViewById(android.R.id.content);if(host!=null){prism=new PrismCompressOverlay(this,target);host.addView(prism,new FrameLayout.LayoutParams(-1,-1));prism.start();}}
        task=io.submit(()->{Set<String> providerAccepted=new HashSet<>(),removed=new HashSet<>();try{engine.remove(files,cancel,providerAccepted,(checked,total)->runOnUiThread(()->{if(!destroyed&&token==epoch)showBusy(tr("Checking removal")+" "+checked+" / "+total);}));}catch(Exception|OutOfMemoryError ignored){}for(Entry e:selected)if(providerAccepted.contains(e.uri.toString())&&confirmedAbsent(e))removed.add(e.uri.toString());
            // The SAF provider must confirm the deletion; no storage-reclaimed estimate.
            runOnUiThread(()->{if(destroyed||token!=epoch)return;signal=null;Runnable done=()->{if(destroyed||token!=epoch)return;clearPrism();for(Entry e:selected)if(removed.contains(e.uri.toString())){entries.remove(e.key);picked.remove(e.uri);chosen.remove(e.key);}busy=false;selectMode=false;chosen.clear();render();toast(removed.size()+" / "+selected.size()+" "+tr("files confirmed removed")+(providerAccepted.size()>removed.size()?" · "+tr("Some removals could not be verified"):""));refresh();};
                Runnable dissolve=()->{if(destroyed||token!=epoch)return;if(removed.isEmpty()||!motion()){done.run();return;}int animated=0;for(Entry e:selected)if(removed.contains(e.uri.toString())){View row=visibleRows.get(e.key);if(row!=null){animated++;row.animate().alpha(0).scaleX(.96f).scaleY(.85f).setDuration(260).start();}}if(animated>0)list.postDelayed(done,280);else done.run();};
                if(prism!=null&&removed.size()>0)prism.finish(dissolve);else dissolve.run();
            });});
    }
    private boolean confirmedAbsent(Entry e){
        if(EXT.equals(e.uri.getAuthority())&&safeId(e.id)&&e.id.lastIndexOf('/')>0){
            String parent=e.id.substring(0,e.id.lastIndexOf('/'));
            for(Uri root:roots.values())try{
                if(!safeTree(root))continue;String rootId=DocumentsContract.getTreeDocumentId(root);
                if(parent.equals(rootId)||LargeFilePolicy.childOf(rootId,parent)){
                    Uri parentUri=DocumentsContract.buildDocumentUriUsingTree(root,parent);
                    if(grant(parentUri,Intent.FLAG_GRANT_READ_URI_PERMISSION)&&absentFromParent(parentUri,e.id,e.name,new CancellationSignal()))return true;
                }
            }catch(Exception ignored){}
        }
        try(Cursor c=getContentResolver().query(e.uri,new String[]{"document_id"},null,null,null)){return c!=null&&!c.moveToFirst();}catch(Exception ex){return false;}
    }
    private void clearPrism(){if(prism!=null){prism.dispose();prism=null;}}
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);if(request==MOVE||request==COPY||request==PICK||request==TREE)pickerPending=false;
        if(request==MOVE||request==COPY){
            if(result==RESULT_OK&&data!=null&&data.getData()!=null){
                if(moveEntry!=null){pendingDestination=data.getData();pendingCopy=request==COPY;offerDestination();}
                else toast("Open the file again to choose a destination.");
            }else{moveEntry=null;pendingDestination=null;}
            return;
        }
        if(result!=RESULT_OK||data==null)return;if(request==TREE){Uri u=data.getData();if(!safeTree(u)){toast("Choose an accessible device folder, not the storage root");return;}roots.put(DocumentsContract.getTreeDocumentId(u),u);tree=u;folderId=DocumentsContract.getTreeDocumentId(u);chosen.clear();selectMode=false;query="";category=0;page=0;refresh();}
        else if(request==PICK){LinkedHashSet<Uri> uris=new LinkedHashSet<>();if(data.getData()!=null)uris.add(data.getData());ClipData clips=data.getClipData();if(clips!=null)for(int n=0;n<clips.getItemCount()&&uris.size()<DownloadFiles.LIMIT;n++){Uri u=clips.getItemAt(n).getUri();if(u!=null)uris.add(u);}for(Uri u:uris)if(picked.size()<DownloadFiles.LIMIT&&!picked.contains(u))picked.add(u);tree=null;folderId="";chosen.clear();selectMode=false;query="";category=0;page=0;refresh();}
    }
    @Override public void onBackPressed(){if(pickerPending)return;if(busy){toast("Current operation is finishing");return;}if(sheet!=null){closeSheet();return;}if(selectMode){selectMode=false;chosen.clear();renderList();return;}if(tree!=null){String root=DocumentsContract.getTreeDocumentId(tree);if(!folderId.equals(root)){folderId=folderId.substring(0,folderId.lastIndexOf('/'));}else{tree=null;folderId="";}query="";page=0;refresh();return;}finish();}
    private void offerDestination(){if(!foreground||destroyed||pendingDestination==null||moveEntry==null)return;Entry e=moveEntry;Uri dest=pendingDestination;boolean copy=pendingCopy;moveEntry=null;pendingDestination=null;if(!safeTree(dest)){toast("Choose an accessible device folder");return;}dialog().setTitle(tr(copy?"Copy file?":"Move file?")).setMessage(e.name+"\n"+DocumentsContract.getTreeDocumentId(dest)+"\n"+tr(copy?"Original stays unchanged. Existing files are not overwritten.":"Existing files are not overwritten.")).setNegativeButton(tr("Cancel"),null).setPositiveButton(tr(copy?"Copy":"Move"),(d,w)->{if(copy)copyFile(e,dest);else mutate(e,null,dest);}).show();}
    @Override protected void onResume(){super.onResume();foreground=true;if(pendingDestination!=null&&moveEntry!=null){offerDestination();}else if(refreshOnResume&&!busy&&!pickerPending){refresh();}}
    @Override protected void onPause(){
        foreground=false;
        if(signal!=null&&busy){signal.cancel();refreshOnResume=true;}
        if(!pickerPending&&(tree!=null||!picked.isEmpty()||!roots.isEmpty()))refreshOnResume=true;
        super.onPause();
    }
    @Override protected void onDestroy(){destroyed=true;epoch++;closeSheet();clearPrism();if(signal!=null)signal.cancel();if(task!=null)task.cancel(true);io.shutdownNow();super.onDestroy();}
    private final class FileIcon extends View{
        final Entry entry;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        FileIcon(Entry e){super(ManageFilesActivity.this);entry=e;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onDraw(Canvas c){super.onDraw(c);c.save();c.scale(getWidth()/48f,getHeight()/48f);int t=type(entry);int color=t==0?blue:t==1?0xff168dca:t==2?0xff8056df:t==3?0xffcb629b:t==4?0xffe45454:t==5?0xffb78633:muted;p.setColor(color);
            if(entry.folder){c.drawRoundRect(4,9,43,39,5,5,p);p.setColor(0xffa9c5ff);c.drawRoundRect(4,5,22,18,4,4,p);p.setColor(color);c.drawRoundRect(4,13,43,39,5,5,p);}
            else{c.drawRoundRect(8,4,40,44,5,5,p);p.setColor(Color.WHITE);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(10);p.setTextAlign(Paint.Align.CENTER);String label=fileType(entry);if(label.length()>4)label=label.substring(0,4);c.drawText(label,24,29,p);}c.restore();}
    }
}
