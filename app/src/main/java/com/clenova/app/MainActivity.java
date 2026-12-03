package com.clenova.app;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class MainActivity extends Activity {
    private int BG = Color.rgb(245,245,247);
    private int WHITE = Color.WHITE;
    private int INK = Color.rgb(17,17,17);
    private int GRAY = Color.rgb(134,134,139);
    private int BLUE = Color.rgb(0,122,255);
    private int PALE = Color.rgb(230,240,255);
    private int GREEN = Color.rgb(39,152,77);
    private float density;
    private float compact = 1f;
    private boolean toolsVisible,manualDuplicates,manualSimilar,manualVideos,manualShots,manualLargeFiles,manualUnused;
    private final java.util.ArrayDeque<UnusedAppScan.Item> manualUninstallQueue=new java.util.ArrayDeque<>();
    private int manualUninstallRequested,manualUninstallConfirmed;
    private boolean manualUninstallActive,manualUninstallLogged=true;
    private FluidCleanOverlay fluidOverlay;
    private boolean fluidRefreshing,fluidAnimating;
    private final android.os.Handler fluidHandler=new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean manualLargeScanned,manualManageFiles,manualLargePartial;
    private android.net.Uri manualLargeFolder;
    // Restore navigation only. Media, selections and destructive consent are never carried forward.
    private Bundle pendingManualPosition, applyingManualPosition;
    private String manualDetailAnchor="";
    private int manualDetailKind, manualDetailPage;
    private boolean manualDetailFromGroup;
    private ScrollView toolsScroll;
    private int toolsScrollY;
    private int homeScrollY;
    private boolean restoreHomeScroll;
    private ScrollView settingsListScroll;
    private int settingsListY;
    private boolean cleanVisible,agentVisible,agentTaskVisible,agentTaskOrigin,agentShortcut,homeReviewOrigin,agentPreferencesFromHome,homePlanVisible;
    private String agentCommand="";
    private int agentTask=-1;
    private android.widget.EditText agentInput;
    private String agentDraft=""; // Unsaved instruction, memory only.
    private static final int REQUEST_AGENT_MEDIA=104;
    private AgentChatStore agentChats;
    private AgentChatStore.Chat activeChat;
    private final android.os.Handler agentSessionHandler=new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable agentExpiry=this::handleAgentExpiry;
    private void handleAgentExpiry(){boolean expired=expireAgentSession();if(expired&&agentVisible&&!settingsVisible){if(agentDrawer!=null)agentDrawer.dismiss();showAgent();}else scheduleAgentExpiry();}
    private SmartMediaScan agentScan;
    private AgentDeviceAwareness agentDeviceJob;
    private int agentPlanDone,agentPlanSteps;
    private Runnable agentDeviceDeadline,agentScanDeadline;
    private int agentRecoveryKind,agentRecoveryTarget=-1;
    private long agentRecoveryAt;
    private String agentRecoveryChat="";
    private SmartMediaScan.Result agentLiveResult;
    private String agentResultChat="",agentStage="",relayEndpoint="",relayToken="";
    private boolean agentCloudBusy,agentPermissionPending,agentPermissionReady,agentForeground,agentTransition;
    private String agentPermissionChat="";
    private final java.util.concurrent.ThreadPoolExecutor relayWorker=new java.util.concurrent.ThreadPoolExecutor(1,1,15,java.util.concurrent.TimeUnit.SECONDS,new java.util.concurrent.ArrayBlockingQueue<>(1));
    private java.util.concurrent.Future<?> relayRequest;
    private Runnable agentRelayDeadline;
    private void cancelRelayRequest(){if(agentRelayDeadline!=null){agentSessionHandler.removeCallbacks(agentRelayDeadline);agentRelayDeadline=null;}if(relayRequest!=null){relayRequest.cancel(true);relayRequest=null;}relayWorker.purge();}
    private int agentGeneration,agentScanTask,agentResultTask=-1,agentResultAccess=-1;
    private long agentResultChecked,agentResultBytes;
    private String agentResultRevision="";
    private Runnable agentPermissionReturnGuard;
    private int agentResultCount;
    private android.content.Intent pendingAutopilotReview;
    private TextView agentProgressText;
    private int agentProgressDone,agentProgressTotal;
    private ScrollView agentTaskScroll;
    private LinearLayout agentRoot,agentTaskBody,agentHeader;
    private TextView agentHeaderStatus,agentComposerAssurance;
    private FrameLayout agentSend;
    private boolean agentHeaderHasSession;
    private String agentScrollChat="";
    private AgentChatStore.Message agentScrollRequest;
    private boolean agentScrollContext;
    private LivingAgentOrb agentWorkOrb;
    private int agentWorkState=AgentOrbState.SCANNING;
    private boolean agentVerifiedSuccess,agentContextExpanded;
    private android.widget.ProgressBar agentProgressBar;
    private android.app.Dialog agentDrawer;
    private AgentSmartSheet agentDecisionsSheet,agentApprovalSheet;
    private static final int REQUEST_SCAN_MEDIA=96;
    private static final int REQUEST_APP_UNINSTALL=103;
    private boolean unusedVisible,unusedReview,unusedExternal,unusedUninstallPending;
    private int unusedGeneration,unusedDays=30,unusedSort,unusedPage;
    private UnusedAppScan.Result unusedResult;
    private final java.util.Set<String> unusedSelected=new java.util.LinkedHashSet<>(),unusedKeep=new java.util.HashSet<>();
    private android.os.CancellationSignal unusedSignal;
    private android.app.Dialog unusedSheet;
    private static final int PICK_DOWNLOAD_FILES=101, PICK_LARGE_FOLDER=102;
    private boolean largeFilesMode,clutterMode;
    private int largeFileThreshold=0;
    private long largeMinimum(){return new long[]{100L*1024*1024,500L*1024*1024,1024L*1024*1024}[largeFileThreshold];}
    private String fileManagerTitle(){return manualManageFiles?"Manage Files":clutterMode?"Unnecessary files":largeFilesMode?"Large files":"Downloads";}
    private boolean downloadsVisible,downloadsReview,downloadsBusy,downloadsPicking,downloadsOpening;
    private int downloadsFilter,downloadsSort,downloadsPage,downloadsGeneration;
    private String downloadsQuery="";
    private final java.util.List<DownloadFiles.Item> downloadItems=new java.util.ArrayList<>();
    private final java.util.Set<String> downloadSelected=new java.util.LinkedHashSet<>(),downloadKeep=new java.util.HashSet<>();
    private android.os.CancellationSignal downloadsSignal;
    private android.app.Dialog downloadSheet;
    private SmartMediaScan runningScan;
    private static final int REQUEST_DUP_TRASH=97, REQUEST_SIMILAR_TRASH=98, REQUEST_VIDEO_TRASH=99, REQUEST_SCREENSHOT_TRASH=100, REQUEST_HOME_PLAN_TRASH=105;
    private int pendingTrashRequest=-1;
    private int receiptRequest(CleanupReceipt receipt){if(receipt==null)return -1;switch(receipt.label){case "Duplicate photos":return REQUEST_DUP_TRASH;case "Similar photos":return REQUEST_SIMILAR_TRASH;case "Large videos":return REQUEST_VIDEO_TRASH;case "Screenshots":return REQUEST_SCREENSHOT_TRASH;case "Agent cleanup plan":return REQUEST_HOME_PLAN_TRASH;default:return -1;}}
    private boolean isTrashRequest(int code){return code==REQUEST_DUP_TRASH||code==REQUEST_SIMILAR_TRASH||code==REQUEST_VIDEO_TRASH||code==REQUEST_SCREENSHOT_TRASH||code==REQUEST_HOME_PLAN_TRASH;}
    private static final int REQUEST_AGENT_COMPRESS=106;
    private String agentCompressionChat="",agentNativeChat="";
    private boolean realShotVisible,realShotReview,realShotPreview,shotAfterScan,shotFromResults;
    private int shotPage,shotFilter,shotSort;
    private final java.util.Set<String> shotSelected=new java.util.LinkedHashSet<>(),shotKeep=new java.util.HashSet<>();
    private boolean realVideoVisible,realVideoReview,realVideoPreview,videoAfterScan,videoFromResults;
    private int realVideoPage,realVideoSort;
    private final java.util.Set<String> realVideoSelected=new java.util.LinkedHashSet<>(),realVideoKeep=new java.util.HashSet<>();
    private android.widget.VideoView activeVideoPlayer;
    private Runnable activeVideoTick;
    private android.widget.SeekBar activeVideoSeek;
    private TextView activeVideoPlay;
    private boolean activeVideoPrepared,activeVideoSeeking;
    private boolean realSimilarVisible,realSimilarReview,similarAfterScan,similarFromResults,similarAll;
    private int realSimilarPage;
    private final java.util.Set<String> realSimilarSelected=new java.util.LinkedHashSet<>(), realSimilarKeep=new java.util.HashSet<>();
    private boolean realDupVisible,realDupReview,dupAfterScan,dupFromResults,dupAll,dupTrashPending;
    private CleanupReceipt cleanupReceipt;
    private boolean homePlanRechecking;
    private HomeSafetyOverlay homeSafetyOverlay;
    private boolean duplicateRechecking;
    private AgentSmartSheet duplicateSheet;
    private ScrollView manualWorkspaceScroll;
    private String manualWorkspaceKey;
    private final java.util.LinkedHashMap<String,Integer> manualScrollPositions=new java.util.LinkedHashMap<>();
    private AgentSmartSheet similarPreviewSheet,videoPreviewSheet,shotPreviewSheet,largeDetailSheet,unusedDetailSheet;
    private final java.util.Set<String> duplicateSessionKeep=new java.util.HashSet<>();
    private HomeCleaningSurface homeCleaningSurface;
    private HomeCleanupSummary homeCleanupSummary;
    private boolean verifyingCleanup;
    private String pendingUninstallPackage="",pendingUninstallName="",pendingUninstallId="";
    private int dupPage;
    private volatile int dupThumbGeneration;
    private final java.util.Set<String> realDupSelected=new java.util.LinkedHashSet<>();
    private final java.util.concurrent.ThreadPoolExecutor dupThumbs=PreviewWork.pool(2);
    private final android.util.LruCache<String,android.graphics.Bitmap> dupCache=new android.util.LruCache<String,android.graphics.Bitmap>(PreviewWork.cacheBytes(Runtime.getRuntime().maxMemory())){@Override protected int sizeOf(String key,android.graphics.Bitmap value){return value.getByteCount();}};
    private SmartMediaScan.Result scanResult,homePhotoResult,homeVideoResult;
    private int homePhotoCategory; // 1 exact duplicates, 2 similar photos, 3 large videos; selection only
    private int homePhotoMask,homeVideoMask;
    private final java.util.Set<String> planVideos=new java.util.LinkedHashSet<>(),planVideoKeep=new java.util.HashSet<>();
    private final java.util.Set<String> planDuplicates=new java.util.LinkedHashSet<>(),planSimilar=new java.util.LinkedHashSet<>(),planSimilarKeep=new java.util.HashSet<>();
    private boolean scanVisible, scanReviewVisible, requestingScan;
    private final boolean[] scanSelected=new boolean[4];
    private TextView scanStatus,scanProgress;
    private android.widget.ProgressBar scanBar;
    private ScrollView cleanScroll;
    private int cleanScrollY;
    private boolean completionVisible;
    private boolean mediaVerificationPending,mediaVerificationApproved;
    private boolean agentSettingsVisible;
    private AgentSmartSheet agentSmartSheet,storageSheet,autopilotSheet,homePlanSheet;
    private boolean homePlanExpanded;
    private int pendingHomeReviewCategory;
    private boolean homePlanClosing,homePhotoPreview,homeFinalReview;
    private StorageSheetContent storageSheetContent;
    private int agentSheetKind=-1;
    private TextView agentLanguageSubtitle;
    private boolean sheetPickerPending;
    private static final String[] AGENT_SHEET_TITLES={"Agent language","Notifications","Cleanup protection","Agent permissions","Conversation privacy"};
    private boolean storageVisible, settingsVisible, agentPrefsVisible, protectionVisible, foldersVisible, filesVisible, historyVisible, permissionsVisible, privacyVisible, helpVisible, feedbackVisible, policyVisible, termsVisible, aboutVisible;
    private ScrollView aboutScroll;
    private int aboutScrollY;
    private static final String PUBLIC_LISTING_URL=""; // Set only after publication.
    private ScrollView policyScroll;
    private int policyScrollY;
    private int feedbackCategory=0;
    private String feedbackText="";
    private boolean feedbackAppInfo=true;
    private android.app.Dialog ratingDialog;
    private int ratingStars;
    private String helpQuery="";
    private int expandedFaq=-1;
    private static final String SUPPORT_EMAIL="hello.skyorigin@gmail.com";
    private static final int EXPORT_ACTIVITY_HISTORY=95;
    private DevicePermissions devicePermissions;
    private static final int REQUEST_NOTIFICATION_ACCESS=94;
    private ActivityHistory history;
    private int historyFilter;
    private String historyDetailId;
    private ScrollView historyScroll;
    private int historyScrollY;
    private ProtectedFiles protectedFiles;
    private static final int PICK_PROTECTED_FILES=93;
    private ProtectedFolders protectedFolders;
    private static final int PICK_PROTECTED_FOLDER=92;
    private AppPreferences prefs;
    private android.widget.PopupWindow preferencePopup;
    private boolean dark;
    private LaunchSplashView launchSplash;
    private AgentOnboardingView onboardingIntro;
    private UnifiedOnboardingView onboardingUnified;
    private AutopilotOnboardingView onboardingAutopilot;
    private PermissionSetup onboardingAccess;
    private AgentSetupView onboardingAgent;
    private boolean agentSetupFromTab;
    private PreparingPhoneView preparingPhone;
    private DeviceOverview overviewJob;
    private Runnable overviewDeadline;
    private DeviceOverview.Snapshot deviceOverview;
    // Presentation-only capacity; never contains media candidates or permissions.
    private DeviceOverview.Snapshot overviewCapacity;
    private boolean overviewRefreshing;
    private View dashboardView;
    private boolean dashboardStorage,renderingOverview,preparationReady;
    private final android.os.Handler overviewHandler=new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean overviewForeground,overviewObserverRegistered,overviewDirty;
    private final Runnable refreshVisibleOverview=()->{
        if(!overviewForeground||preparingPhone!=null||dashboardView==null||!dashboardView.isAttachedToWindow())return;
        if(overviewJob!=null){overviewDirty=true;return;}
        overviewDirty=false;deviceOverview=null;beginOverview(false);
    };
    private final android.database.ContentObserver overviewObserver=new android.database.ContentObserver(overviewHandler){
        @Override public void onChange(boolean selfChange){queueOverviewRefresh();}
        @Override public void onChange(boolean selfChange,android.net.Uri uri){queueOverviewRefresh();}
    };
    private void queueOverviewRefresh(){
        if(!overviewForeground||dashboardView==null||!dashboardView.isAttachedToWindow()||preparingPhone!=null)return;
        if(overviewJob!=null){overviewDirty=true;return;}
        overviewHandler.removeCallbacks(refreshVisibleOverview);
        overviewHandler.postDelayed(refreshVisibleOverview,750);
    }
    private void observeOverview(){
        if(overviewObserverRegistered)return;
        try{
            getContentResolver().registerContentObserver(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,true,overviewObserver);
            getContentResolver().registerContentObserver(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,true,overviewObserver);
            overviewObserverRegistered=true;
        }catch(RuntimeException e){try{getContentResolver().unregisterContentObserver(overviewObserver);}catch(RuntimeException ignored){}}
    }
    private void stopOverviewObserver(){
        overviewHandler.removeCallbacks(refreshVisibleOverview);overviewDirty=false;
        if(overviewObserverRegistered){try{getContentResolver().unregisterContentObserver(overviewObserver);}catch(RuntimeException ignored){}overviewObserverRegistered=false;}
    }
    private final Runnable finishPreparation=()->{
        if(preparingPhone==null||!preparationReady||isFinishing()||isDestroyed())return;
        if(!prefs.finishOnboarding()){preparationReady=false;preparingPhone.error("Could not save setup. Try again.");return;}
        preparingPhone=null;preparationReady=false;applyPalette();
        showAgent();
    };
    private final android.os.Handler splashHandler=new android.os.Handler(android.os.Looper.getMainLooper());
    private long splashDeadline;
    private final Runnable finishSplash=()->{if(launchSplash==null||isFinishing()||isDestroyed())return;launchSplash=null;if(prefs.onboardingComplete())showAgent();else showOnboardingAccess(null);};

    private void showOnboardingIntro(){
        applyPalette();
        onboardingIntro=new AgentOnboardingView(this,dark,()->{
            if(onboardingIntro==null||isFinishing()||isDestroyed())return;
            onboardingIntro.setActive(false);onboardingIntro=null;showOnboardingUnified();
        });
        setContentView(onboardingIntro);onboardingIntro.playEntrance();onboardingIntro.setActive(true);
    }

    private void showOnboardingUnified(){
        applyPalette();
        onboardingUnified=new UnifiedOnboardingView(this,dark,()->{
            if(onboardingUnified==null||isFinishing()||isDestroyed())return;
            onboardingUnified.setActive(false);onboardingUnified=null;showOnboardingAutopilot();
        });
        setContentView(onboardingUnified);onboardingUnified.playEntrance();onboardingUnified.setActive(true);
    }

    private void showOnboardingAutopilot(){
        applyPalette();
        onboardingAutopilot=new AutopilotOnboardingView(this,dark,()->{
            if(onboardingAutopilot==null||isFinishing()||isDestroyed())return;
            onboardingAutopilot.setActive(false);onboardingAutopilot=null;showOnboardingAccess(null);
        });
        setContentView(onboardingAutopilot);onboardingAutopilot.playEntrance();onboardingAutopilot.setActive(true);
    }

    private void showOnboardingAccess(Bundle state){
        applyPalette();
        onboardingAccess=new PermissionSetup(this,state,dark,()->{
            if(onboardingAccess==null||isFinishing()||isDestroyed())return;
            if(!prefs.finishOnboarding()){folderToast("Could not save setup. Please try again.");return;}
            onboardingAccess=null;cancelOverview();deviceOverview=null;applyPalette();showAgent();
        });
        setContentView(onboardingAccess.view());
    }

    private void showAgentSetup(boolean fromTab,boolean confirmed){
        agentSetupFromTab=fromTab;
        applyPalette();
        onboardingAgent=new AgentSetupView(this,prefs,confirmed,()->{
            if(onboardingAgent==null||isFinishing()||isDestroyed())return;
            onboardingAgent.setActive(false);onboardingAgent=null;applyPalette();
            if(agentSetupFromTab){agentSetupFromTab=false;showAgent();}
            else showPreparingPhone();
        });
        setContentView(onboardingAgent);onboardingAgent.setActive(true);
    }

    private void showPreparingPhone(){
        cancelOverview();overviewHandler.removeCallbacks(finishPreparation);preparationReady=false;
        applyPalette();
        preparingPhone=new PreparingPhoneView(this,dark,this::showPreparingPhone);setContentView(preparingPhone);beginOverview(true);
    }
    private void cancelOverview(){if(overviewDeadline!=null){overviewHandler.removeCallbacks(overviewDeadline);overviewDeadline=null;}if(overviewJob!=null){overviewJob.cancel();overviewJob=null;}}
    private void beginOverview(boolean initial){
        if(overviewJob!=null||isFinishing()||isDestroyed()||!overviewForeground)return;
        final DeviceOverview job=new DeviceOverview(this,prefs);overviewJob=job;
        if(!initial){if(deviceOverview!=null&&deviceOverview.storageKnown())rememberOverviewCapacity(deviceOverview);deviceOverview=null;overviewRefreshing=true;if(dashboardView instanceof HomeDashboard)((HomeDashboard)dashboardView).clearPreviews();renderOverviewDashboard();}
        overviewDeadline=()->{if(overviewJob!=job)return;cancelOverview();overviewRefreshing=false;overviewCapacity=null;deviceOverview=new DeviceOverview.Snapshot();deviceOverview.finished=true;if(initial&&preparingPhone!=null)preparingPhone.error("Device check timed out. Please try again.");else if(dashboardView!=null&&dashboardView.isAttachedToWindow()){renderOverviewDashboard();if(overviewDirty){overviewDirty=false;queueOverviewRefresh();}}};
        overviewHandler.postDelayed(overviewDeadline,30000L);
        new Thread(()->{
            // Automatic inventory must not compete with touch, layout and animation work.
            if(!initial)try{android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);}catch(RuntimeException ignored){}
            try{
                DeviceOverview.Snapshot result=job.run((stage,snapshot)->{if(initial&&stage<DeviceOverview.STAGES)runOnUiThread(()->{if(overviewJob==job&&preparingPhone!=null)preparingPhone.update(stage,snapshot);});else if(!initial&&stage==2&&snapshot.storageKnown())runOnUiThread(()->{if(overviewJob==job&&overviewForeground){rememberOverviewCapacity(snapshot);renderOverviewDashboard();}});});
                runOnUiThread(()->{
                    if(overviewJob!=job||isFinishing()||isDestroyed()||!overviewForeground)return;cancelOverview();if(!initial&&overviewDirty){overviewDirty=false;deviceOverview=null;queueOverviewRefresh();return;}overviewRefreshing=false;deviceOverview=result;rememberOverviewCapacity(result);
                    if(initial&&preparingPhone!=null){
                        preparationReady=true;preparingPhone.update(DeviceOverview.STAGES,result);
                        // Only the completed visual confirmation has a short presentation delay.
                        overviewHandler.postDelayed(finishPreparation,ValueAnimator.areAnimatorsEnabled()?PreparationPolicy.COMPLETE_DWELL_MS:0);
                    }else if(dashboardView!=null&&dashboardView.isAttachedToWindow()){renderOverviewDashboard();if(overviewDirty){overviewDirty=false;queueOverviewRefresh();}}
                });
            }catch(Exception|OutOfMemoryError e){runOnUiThread(()->{if(overviewJob!=job||isDestroyed())return;cancelOverview();
                if(initial&&preparingPhone!=null)preparingPhone.error("Please try again. No files were changed.");
                else if(dashboardView!=null&&dashboardView.isAttachedToWindow()){overviewRefreshing=false;overviewCapacity=null;deviceOverview=new DeviceOverview.Snapshot();deviceOverview.finished=true;renderOverviewDashboard();if(overviewDirty){overviewDirty=false;queueOverviewRefresh();}}
            });}
        },"Clenova-device-overview").start();
    }
    private void attachOverviewDashboard(View root,boolean storage){
        dashboardView=root;dashboardStorage=storage;
        root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View v){}
            public void onViewDetachedFromWindow(View v){
                if(dashboardView==v){dashboardView=null;overviewRefreshing=false;overviewCapacity=null;overviewHandler.removeCallbacks(refreshVisibleOverview);overviewDirty=false;if(preparingPhone==null)cancelOverview();}
                v.removeOnAttachStateChangeListener(this);
            }
        });
        if(!renderingOverview)root.post(()->{if(dashboardView==root&&root.isAttachedToWindow()&&preparingPhone==null)beginOverview(false);});
    }
    private void renderOverviewDashboard(){
        if(dashboardView==null||!dashboardView.isAttachedToWindow())return;
        if(dashboardView instanceof HomeDashboard){((HomeDashboard)dashboardView).refresh();if(storageSheetContent!=null)storageSheetContent.refresh(overview());return;}
        int y=overviewScroll(dashboardView);
        renderingOverview=true;try{setContentView(home());}finally{renderingOverview=false;}
        final View next=dashboardView;if(next!=null)next.post(()->{if(dashboardView==next)restoreOverviewScroll(next,y);});
    }
    private int overviewScroll(View v){
        if(v instanceof ScrollView)return v.getScrollY();
        if(v instanceof android.view.ViewGroup){android.view.ViewGroup g=(android.view.ViewGroup)v;for(int i=0;i<g.getChildCount();i++){int y=overviewScroll(g.getChildAt(i));if(y>0)return y;}}return 0;
    }
    private boolean restoreOverviewScroll(View v,int y){
        if(v instanceof ScrollView){v.scrollTo(0,y);return true;}
        if(v instanceof android.view.ViewGroup){android.view.ViewGroup g=(android.view.ViewGroup)v;for(int i=0;i<g.getChildCount();i++)if(restoreOverviewScroll(g.getChildAt(i),y))return true;}return false;
    }
    private DeviceOverview.Snapshot overview(){return deviceOverview==null?new DeviceOverview.Snapshot():deviceOverview;}
    private void rememberOverviewCapacity(DeviceOverview.Snapshot data){
        overviewCapacity=null;if(data.storageKnown()){DeviceOverview.Snapshot copy=new DeviceOverview.Snapshot();copy.total=data.total;copy.free=data.free;overviewCapacity=copy;}
    }
    private DeviceOverview.Snapshot displayedCapacity(DeviceOverview.Snapshot data){return overviewRefreshing&&overviewCapacity!=null?overviewCapacity:data;}
    private String overviewStatus(DeviceOverview.Snapshot data){return HomePresentation.refreshStatus(overviewRefreshing,data.storageKnown(),data.finished,data.partial());}
    @Override public void onCreate(Bundle state) {
        setTheme(R.style.ClenovaTheme);
        super.onCreate(state);
        prefs=new AppPreferences(this);
        captureAutopilotReview(getIntent());
        agentChats=new AgentChatStore(this);activeChat=agentChats.current();
        if(state!=null&&activeChat!=null){int kind=state.getInt("agent_recovery_kind"),target=state.getInt("agent_recovery_target",-1);long at=state.getLong("agent_recovery_at");String chat=state.getString("agent_recovery_chat","");
            if(AgentSessionPolicy.canRetry(kind,target,chat,activeChat.id,at,System.currentTimeMillis())){agentRecoveryKind=kind;agentRecoveryTarget=target;agentRecoveryAt=at;agentRecoveryChat=chat;}
        }
        if(state!=null){agentCompressionChat=state.getString("agent_compression_chat","");agentNativeChat=state.getString("agent_native_chat","");}
        protectedFolders=new ProtectedFolders(this);
        protectedFiles=new ProtectedFiles(this);
        history=new ActivityHistory(this);
        devicePermissions=new DevicePermissions(this);
        if(state!=null){manualDuplicates=state.getBoolean("manual_duplicates");manualSimilar=state.getBoolean("manual_similar");manualVideos=state.getBoolean("manual_videos");manualShots=state.getBoolean("manual_shots");manualLargeFiles=state.getBoolean("manual_large_files");manualManageFiles=state.getBoolean("manual_manage_files")&&manualLargeFiles;manualUnused=state.getBoolean("manual_unused");manualUninstallRequested=state.getInt("manual_uninstall_requested");manualUninstallConfirmed=state.getInt("manual_uninstall_confirmed");manualUninstallLogged=state.getBoolean("manual_uninstall_logged",true);homeReviewOrigin=state.getBoolean("home_review_origin");agentPreferencesFromHome=state.getBoolean("agent_prefs_from_home");toolsVisible=state.getBoolean("tools_visible");toolsScrollY=state.getInt("tools_scroll_y");homeScrollY=NavigationPresentation.scroll(state.getInt("home_scroll_y"));restoreHomeScroll=!state.getBoolean("tools_visible")&&!state.getBoolean("agent_visible")&&!state.getBoolean("clean_visible");agentVisible=state.getBoolean("agent_visible");agentShortcut=state.getBoolean("agent_shortcut");largeFilesMode=state.getBoolean("large_files_mode");clutterMode=state.getBoolean("clutter_mode");dupTrashPending=state.getBoolean("dup_trash_pending");cleanVisible=state.getBoolean("clean_visible");cleanScrollY=state.getInt("clean_scroll_y");historyFilter=state.getInt("history_filter");historyDetailId=state.getString("history_detail_id");historyScrollY=state.getInt("history_scroll_y");}
        applyPalette();
        density = getResources().getDisplayMetrics().density;
        UiKit.systemBars(getWindow(),BG,dark);
        int height = getResources().getConfiguration().screenHeightDp;
        compact = height < 740 ? .88f : 1f;
        if(state!=null){cleanupReceipt=CleanupReceipt.restore(state.getBundle("cleanup_receipt"));pendingTrashRequest=state.getInt("pending_trash_request",receiptRequest(cleanupReceipt));unusedUninstallPending=state.getBoolean("unused_uninstall_pending");
            pendingUninstallPackage=state.getString("uninstall_pkg","");pendingUninstallName=state.getString("uninstall_name","");pendingUninstallId=state.getString("uninstall_id","");
            if(dupTrashPending||unusedUninstallPending||state.getBoolean("media_verification_pending"))agentTaskOrigin=state.getBoolean("cleanup_agent_origin");}
        if(state!=null&&state.getBoolean("media_verification_pending")){if(manualMedia()&&!manualDuplicates)restoreFluidMediaSurface();finishMediaCleanup(state.getBoolean("media_verification_approved"));return;}
        if(dupTrashPending&&!isTrashRequest(pendingTrashRequest)){
            dupTrashPending=false;cleanupReceipt=null;pendingTrashRequest=-1;
            showCleanupOutcome("Cleanup not verified","The pending Android approval could not be restored. No cleanup result is claimed.",0,0,false,true);return;
        }
        if(dupTrashPending&&manualMedia()){showDuplicateWaiting();return;}
        if(unusedUninstallPending&&manualUnused){unusedVisible=true;unusedResult=new UnusedAppScan.Result();unusedResult.partial=true;unusedResult.allowed=UnusedAppScan.allowed(this);showManualUnusedApps(new java.util.ArrayList<>());if(duplicateSheet!=null)duplicateSheet.setWorkspaceLocked(true);fluidStatus("Waiting for Android");return;}
        if(dupTrashPending&&homeReviewOrigin){showHomeWaitingForConsent();return;}
        if(dupTrashPending||unusedUninstallPending){LinearLayout root=scanShell("Waiting for Android",()->{}),body=scanBody(root);add(body,centered("Waiting for your approval",20,INK,600),-1,-2);setContentView(root);return;}
        if(state!=null&&state.getBundle("home_cleanup_summary")!=null){HomeCleanupSummary summary=HomeCleanupSummary.restore(state.getBundle("home_cleanup_summary"));if(summary!=null){showHomeCleanupCompletion(summary);return;}}
        // Old unfinished setups migrate directly to the permissions-only entry.
        if(!prefs.onboardingComplete()){showOnboardingAccess(state!=null&&state.getBoolean("onboarding_access_visible")?state:null);return;}
        if(state!=null&&state.getBoolean("onboarding_agent_visible")&&state.getBoolean("agent_setup_from_tab")){showAgentSetup(true,state.getBoolean("agent_setup_confirmed"));return;}
        if(state!=null&&state.getBoolean("tool_agent_pending")&&activeChat!=null){
            int task=state.getInt("tool_agent_task",-1);String chat=state.getString("tool_agent_chat","");
            if(AgentIntelligence.resumesMediaScan(chat,activeChat.id,task,latestAgentProposal(),agentVisible,true)){
                agentPermissionPending=true;agentPermissionReady=state.getBoolean("tool_agent_permission_ready");agentPermissionChat=chat;agentScanTask=task;showAgent();return;
            }
        }
        // Reattach to the existing Android picker/settings request; never relaunch it on recreation.
        if(state!=null&&activeChat!=null&&AgentIntelligence.sameNativeSession(agentNativeChat,activeChat.id)&&state.getBoolean("tool_agent_origin")){
            if(state.getBoolean("agent_native_picker")){
                agentTaskOrigin=true;showClean();downloadsVisible=true;downloadsPicking=true;largeFileThreshold=0;downloadsFilter=-1;downloadsSort=largeFilesMode?1:0;downloadsQuery="";downloadsPage=0;showDownloads();return;
            }
            if(state.getBoolean("agent_native_usage")){
                agentTaskOrigin=true;showClean();unusedVisible=true;unusedExternal=true;showUnusedPermission();return;
            }
        }
        if(state!=null&&state.getBoolean("manual_native_picker")&&manualLargeFiles){downloadsVisible=true;downloadsPicking=true;largeFileThreshold=0;downloadsFilter=-1;downloadsSort=largeFilesMode?1:0;downloadsQuery="";downloadsPage=0;showDownloads();return;}
        if(state!=null&&state.getBoolean("manual_native_usage")&&manualUnused){unusedVisible=true;unusedExternal=true;showUnusedPermission();return;}
        if(state!=null&&state.getBoolean("tool_scan_pending")){homePlanExpanded=state.getBoolean("home_plan_expanded");
            int pendingCategory=HomePlanPolicy.restoredCategory(state.getInt("home_photo_category"));if(pendingCategory!=0){showHomePlan();homePhotoCategory=pendingCategory;homePlanVisible=false;}else if(manualMedia()){boolean similar=manualSimilar,videos=manualVideos,shots=manualShots;showTools();manualSimilar=similar;manualVideos=videos;manualShots=shots;manualDuplicates=!similar&&!videos&&!shots;}else showClean();requestingScan=true;agentTaskOrigin=state.getBoolean("tool_agent_origin");
            int route=state.getInt("tool_scan_route");dupAfterScan=route==1;videoAfterScan=route==2;similarAfterScan=route==3;shotAfterScan=route==4;return;
        }
        if(state!=null && state.getBoolean("about_visible")){aboutScrollY=state.getInt("about_scroll_y");openAbout();return;}
        if(state!=null && state.getBoolean("terms_visible")){policyScrollY=state.getInt("policy_scroll_y");openTerms();return;}
        if(state!=null && state.getBoolean("policy_visible")){policyScrollY=state.getInt("policy_scroll_y");openPrivacyPolicy();return;}
        if(state!=null && state.getBoolean("feedback_visible")){feedbackCategory=FeedbackDraft.category(state.getInt("feedback_category"));feedbackText=state.getString("feedback_text","");feedbackAppInfo=state.getBoolean("feedback_app_info",true);openFeedback();return;}
        if(state!=null && state.getBoolean("help_visible")){helpQuery=state.getString("help_query","");expandedFaq=state.getInt("expanded_faq",-1);openHelpSupport();return;}
        if(state!=null && state.getBoolean("privacy_visible")){openPrivacyData();return;}
        if(state!=null && state.getBoolean("permissions_visible")){openAppPermissions();return;}
        if(state!=null && state.getBoolean("history_visible")){if(historyDetailId!=null){openHistoryDetails(historyDetailId);}else openHistory();return;}
        if(state!=null && state.getBoolean("files_visible")){openProtectedFiles();return;}
        if(state!=null && state.getBoolean("folders_visible")){openProtectedFolders();return;}
        if(state!=null && state.getBoolean("protection_visible")){openProtection();return;}
        if(state!=null&&state.getBoolean("autopilot_sheet")){showHome();final View restored=dashboardView;final boolean expanded=state.getBoolean("autopilot_expanded");if(restored!=null)restored.post(()->{if(restored==dashboardView&&!isFinishing()&&!isDestroyed())openHomeAutopilot(expanded);});return;}
        if(state!=null && state.getBoolean("agent_prefs_visible")){openAgentPreferences();return;}
        if(state!=null && state.getBoolean("agent_settings_visible")&&agentVisible){openAgentSettings();int kind=state.getInt("agent_sheet_kind",-1);sheetPickerPending=state.getBoolean("agent_sheet_picker");if(kind>=0&&kind<5)openAgentSmartSheet(kind,state.getBoolean("agent_sheet_expanded"));return;}
        if(state!=null && state.getBoolean("settings_visible")){openSettings();if(state.getBoolean("rating_open")){ratingStars=Math.max(0,Math.min(5,state.getInt("rating_stars")));showRatingSheet();}return;}
        if(state!=null && (state.getBoolean("home_plan_visible")||state.getInt("home_photo_category")!=0)){
            homePhotoCategory=0;homePlanExpanded=state.getBoolean("home_plan_expanded");
            pendingHomeReviewCategory=Math.max(0,Math.min(3,state.getInt("home_review_resume")));
            showHomePlan();return;
        }
        if(state!=null && state.getBoolean("storage_visible")){showHome();final boolean expanded=state.getBoolean("storage_expanded");final View restored=dashboardView;if(restored!=null)restored.post(()->{if(dashboardView==restored&&!isFinishing()&&!isDestroyed())openStorage(expanded);});return;}
        if(state!=null&&state.getBundle("manual_position")!=null){
            showTools();pendingManualPosition=state.getBundle("manual_position");return;
        }
        if(manualUnused||manualLargeFiles||manualMedia()){showTools();return;}
        if(toolsVisible){showTools();return;}
        if(agentVisible){showAgent();return;}
        if(cleanVisible){showClean();return;}
        if(state==null&&pendingAutopilotReview!=null){showAgent();return;}
        if(state==null){
            UiKit.systemBars(getWindow(),LaunchSplashView.BACKGROUND,false);
            launchSplash=new LaunchSplashView(this);setContentView(launchSplash);
        }else setContentView(home());
    }
    @Override protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);
        Bundle manualPosition=captureManualPosition();
        if(manualPosition!=null)state.putBundle("manual_position",manualPosition);
        state.putString("agent_compression_chat",agentCompressionChat);state.putString("agent_native_chat",agentNativeChat);
        state.putInt("agent_recovery_kind",agentRecoveryKind);state.putInt("agent_recovery_target",agentRecoveryTarget);state.putLong("agent_recovery_at",agentRecoveryAt);state.putString("agent_recovery_chat",agentRecoveryChat);
        state.putBoolean("agent_native_picker",agentTaskOrigin&&downloadsVisible&&downloadsPicking);state.putBoolean("agent_native_usage",agentTaskOrigin&&unusedVisible&&unusedExternal);
        state.putBoolean("manual_native_picker",manualLargeFiles&&downloadsVisible&&downloadsPicking);state.putBoolean("manual_native_usage",manualUnused&&unusedVisible&&unusedExternal);
        state.putBoolean("onboarding_intro_visible",onboardingIntro!=null||(launchSplash!=null&&!prefs.onboardingComplete()));
        state.putBoolean("onboarding_unified_visible",onboardingUnified!=null);
        state.putBoolean("onboarding_autopilot_visible",onboardingAutopilot!=null);
        state.putBoolean("preparing_phone_visible",preparingPhone!=null);
        state.putBoolean("onboarding_agent_visible",onboardingAgent!=null);
        if(onboardingAgent!=null){state.putBoolean("agent_setup_from_tab",agentSetupFromTab);state.putBoolean("agent_setup_confirmed",onboardingAgent.confirmed());}
        state.putBoolean("onboarding_access_visible",onboardingAccess!=null);
        if(onboardingAccess!=null)onboardingAccess.save(state);
        if(onboardingIntro!=null)state.putFloat("onboarding_story_position",onboardingIntro.storyPosition());
        else if(onboardingUnified!=null)state.putFloat("onboarding_story_position",onboardingUnified.storyPosition());
        else if(onboardingAutopilot!=null)state.putFloat("onboarding_story_position",onboardingAutopilot.storyPosition());
        state.putBoolean("storage_visible",storageSheet!=null&&storageSheet.isShowing());state.putBoolean("storage_expanded",storageSheet!=null&&storageSheet.expanded());
        state.putBoolean("tools_visible",toolsVisible);state.putBoolean("manual_duplicates",manualDuplicates);state.putBoolean("manual_similar",manualSimilar);state.putBoolean("manual_videos",manualVideos);state.putBoolean("manual_shots",manualShots);state.putBoolean("manual_large_files",manualLargeFiles);state.putBoolean("manual_manage_files",manualManageFiles);state.putBoolean("manual_unused",manualUnused);state.putInt("manual_uninstall_requested",manualUninstallRequested);state.putInt("manual_uninstall_confirmed",manualUninstallConfirmed);state.putBoolean("manual_uninstall_logged",manualUninstallLogged);
        state.putInt("tools_scroll_y",toolsScroll==null?toolsScrollY:toolsScroll.getScrollY());
        state.putInt("home_scroll_y",dashboardView instanceof HomeDashboard?overviewScroll(dashboardView):homeScrollY);
        state.putBoolean("clean_visible",cleanVisible);state.putBoolean("agent_visible",agentVisible);state.putBoolean("agent_shortcut",agentShortcut);
        state.putBoolean("large_files_mode",largeFilesMode);state.putBoolean("clutter_mode",clutterMode);
        state.putBoolean("dup_trash_pending",dupTrashPending);state.putInt("pending_trash_request",pendingTrashRequest);
        if(cleanupReceipt!=null)state.putBundle("cleanup_receipt",cleanupReceipt.save());
        if(homeCleanupSummary!=null&&completionVisible)state.putBundle("home_cleanup_summary",homeCleanupSummary.save());
        state.putBoolean("media_verification_pending",mediaVerificationPending);state.putBoolean("media_verification_approved",mediaVerificationApproved);
        state.putBoolean("unused_uninstall_pending",unusedUninstallPending);
        state.putString("uninstall_pkg",pendingUninstallPackage);state.putString("uninstall_name",pendingUninstallName);state.putString("uninstall_id",pendingUninstallId);state.putBoolean("cleanup_agent_origin",agentTaskOrigin);
        state.putInt("home_photo_category",homePhotoCategory);state.putInt("home_review_resume",pendingHomeReviewCategory!=0?pendingHomeReviewCategory:homePhotoCategory>=1&&homePhotoCategory<=3?homePhotoCategory:0);state.putBoolean("home_plan_visible",homePlanVisible||homePlanRechecking||homePlanSheet!=null);state.putBoolean("home_plan_expanded",homePlanSheet!=null&&homePlanSheet.expanded());state.putBoolean("home_review_origin",homeReviewOrigin);state.putBoolean("tool_scan_pending",requestingScan);state.putBoolean("tool_agent_pending",agentPermissionPending);
        state.putInt("tool_scan_route",videoAfterScan?2:dupAfterScan?1:similarAfterScan?3:shotAfterScan?4:0);
        state.putInt("tool_agent_task",agentScanTask);state.putString("tool_agent_chat",agentPermissionChat);state.putBoolean("tool_agent_permission_ready",agentPermissionReady);state.putBoolean("tool_agent_origin",agentTaskOrigin);
        state.putInt("clean_scroll_y",cleanScroll==null?cleanScrollY:cleanScroll.getScrollY());
        state.putBoolean("settings_visible",settingsVisible);state.putBoolean("agent_settings_visible",agentSettingsVisible&&settingsVisible&&agentVisible);state.putInt("agent_sheet_kind",agentSmartSheet!=null?agentSheetKind:-1);state.putBoolean("agent_sheet_expanded",agentSmartSheet!=null&&agentSmartSheet.expanded());state.putBoolean("agent_sheet_picker",sheetPickerPending);
        state.putBoolean("rating_open",ratingDialog!=null&&ratingDialog.isShowing());
        state.putInt("rating_stars",ratingStars);
        state.putBoolean("autopilot_sheet",autopilotSheet!=null&&autopilotSheet.isShowing());state.putBoolean("autopilot_expanded",autopilotSheet!=null&&autopilotSheet.expanded());state.putBoolean("agent_prefs_visible",agentPrefsVisible);state.putBoolean("agent_prefs_from_home",agentPreferencesFromHome);
        state.putBoolean("protection_visible",protectionVisible);
        state.putBoolean("folders_visible",foldersVisible);
        state.putBoolean("files_visible",filesVisible);
        state.putBoolean("history_visible",historyVisible);
        state.putBoolean("permissions_visible",permissionsVisible);
        state.putBoolean("privacy_visible",privacyVisible);
        state.putBoolean("help_visible",helpVisible);
        state.putBoolean("policy_visible",policyVisible);
        state.putBoolean("terms_visible",termsVisible);
        state.putBoolean("about_visible",aboutVisible);
        if(aboutVisible)state.putInt("about_scroll_y",aboutScroll==null?aboutScrollY:aboutScroll.getScrollY());
        if(policyVisible||termsVisible)state.putInt("policy_scroll_y",policyScroll==null?policyScrollY:policyScroll.getScrollY());
        if(feedbackVisible){state.putBoolean("feedback_visible",true);state.putInt("feedback_category",feedbackCategory);state.putString("feedback_text",feedbackText);state.putBoolean("feedback_app_info",feedbackAppInfo);}
        state.putString("help_query",helpQuery);
        state.putInt("expanded_faq",expandedFaq);
        state.putInt("history_filter",historyFilter);
        state.putString("history_detail_id",historyDetailId);
        state.putInt("history_scroll_y",historyDetailId==null&&historyScroll!=null?historyScroll.getScrollY():historyScrollY);

    }
    /** A paused Activity cannot authorize a new Agent task or retain a live media review.
     * Preserve the separate permission and native approval callback state. */
    private void suspendAgentForeground(){
        rememberAgentResultForFreshCheck();
        agentForeground=false;agentSessionHandler.removeCallbacks(agentExpiry);if(agentPermissionReturnGuard!=null){agentSessionHandler.removeCallbacks(agentPermissionReturnGuard);agentPermissionReturnGuard=null;}
        dismissAgentApproval();if(agentDecisionsSheet!=null)agentDecisionsSheet.dismiss();
        agentLiveResult=null;agentResultChat="";
        if(agentVisible&&!agentTaskOrigin)scanResult=null;
        if(agentDeviceJob!=null){cancelAgentDeviceJob();appendAgent(false,"Device check interrupted. Ask again for fresh information.",-1);}
        if(agentScan!=null){cancelAgentScanJob();appendAgent(false,"Analysis interrupted. Retry to run a fresh scan.",-1);}
        if(agentCloudBusy){agentCloudBusy=false;agentGeneration++;cancelRelayRequest();appendAgent(false,"Request interrupted. Please send it again.",-1);}
    }
    private int currentManualTool(){
        if(manualDuplicates)return 0;
        if(manualSimilar)return 1;
        if(manualVideos)return 2;
        if(manualShots)return 3;
        if(manualLargeFiles&&!manualManageFiles)return 4;
        return manualUnused?5:-1;
    }
    private Bundle captureManualPosition(){
        if(pendingManualPosition!=null)return new Bundle(pendingManualPosition);
        int route=currentManualTool();
        if(route<0||requestingScan||downloadsPicking||downloadsOpening||unusedExternal||downloadsBusy||
            dupTrashPending||verifyingCleanup||unusedUninstallPending||manualUninstallActive)return null;
        if(applyingManualPosition!=null&&applyingManualPosition.getInt("route",-1)==route)return new Bundle(applyingManualPosition);
        Bundle out=new Bundle();out.putInt("route",route);
        int[] pages={dupPage,realSimilarPage,realVideoPage,shotPage,downloadsPage,unusedPage};
        out.putInt("page",pages[route]);
        out.putInt("sort",route==2?realVideoSort:route==3?shotSort:route==4?downloadsSort:route==5?unusedSort:0);
        out.putInt("filter",route==3?shotFilter:route==4?downloadsFilter:route==5?unusedDays:0);
        out.putBoolean("expanded",duplicateSheet!=null&&duplicateSheet.expanded());
        out.putInt("scroll",manualDetailKind==0&&manualWorkspaceScroll!=null?manualWorkspaceScroll.getScrollY():0);
        out.putString("detail_anchor",manualDetailAnchor);out.putInt("detail_kind",manualDetailKind);
        out.putInt("detail_page",manualDetailPage);out.putBoolean("detail_group",manualDetailFromGroup);
        if(route==4){
            if(manualLargeFolder!=null)out.putString("folder",manualLargeFolder.toString());
            java.util.List<String> picked=new java.util.ArrayList<>();
            for(DownloadFiles.Item item:downloadItems)if(!android.provider.DocumentsContract.isTreeUri(item.uri))picked.add(item.uri.toString());
            out.putStringArrayList("picked",new java.util.ArrayList<>(CompressionDraftPolicy.sources(picked,DownloadFiles.LIMIT)));
        }
        return out;
    }
    private void resumeManualPosition(){
        Bundle saved=pendingManualPosition;pendingManualPosition=null;
        if(saved==null||!toolsVisible||settingsVisible||agentVisible||isFinishing()||isDestroyed())return;
        int route=saved.getInt("route",-1);if(route<0||route>5)return;
        applyingManualPosition=saved;
        if(route!=4){openExistingCleanTool(route);return;}
        if(toolsScroll!=null)toolsScrollY=toolsScroll.getScrollY();
        manualLargeFiles=true;largeFilesMode=true;clutterMode=false;downloadsVisible=true;
        java.util.List<android.net.Uri> picked=new java.util.ArrayList<>();
        for(String value:CompressionDraftPolicy.sources(saved.getStringArrayList("picked"),DownloadFiles.LIMIT)){
            android.net.Uri uri=android.net.Uri.parse(value);
            if(!android.provider.DocumentsContract.isTreeUri(uri)&&hasManualReadGrant(uri))picked.add(uri);
        }
        String folder=saved.getString("folder","");
        if(folder.startsWith("content://")){
            android.net.Uri tree=android.net.Uri.parse(folder);
            if(android.provider.DocumentsContract.isTreeUri(tree)&&hasManualReadGrant(tree)){
                loadLargeFolder(tree,picked);return;
            }
        }
        if(!picked.isEmpty()){readDownloads(picked);return;}
        applyManualPosition(4);showDownloads();
    }
    private boolean hasManualReadGrant(android.net.Uri uri){
        return checkUriPermission(uri,android.os.Process.myPid(),android.os.Process.myUid(),android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)==android.content.pm.PackageManager.PERMISSION_GRANTED;
    }
    private String mediaNavigationAnchor(SmartMediaScan.Item item){
        if(item==null||item.uri==null||item.generation<=0||item.addedGeneration<=0||item.storeVersion==null||item.storeVersion.isEmpty())return "";
        return item.uri.toString()+"|"+item.generation+"|"+item.addedGeneration+"|"+item.storeVersion;
    }
    private void markManualDetail(int kind,String anchor,int page,boolean fromGroup){
        manualDetailKind=kind;manualDetailAnchor=anchor!=null&&anchor.length()<=4096?anchor:"";
        manualDetailPage=Math.max(0,page);manualDetailFromGroup=fromGroup;
    }
    private void applyManualPosition(int route){
        Bundle saved=applyingManualPosition;
        if(saved==null||saved.getInt("route",-1)!=route)return;
        int page=Math.max(0,saved.getInt("page")),sort=saved.getInt("sort"),filter=saved.getInt("filter");
        if(route==0)dupPage=page;
        else if(route==1)realSimilarPage=page;
        else if(route==2){realVideoPage=page;realVideoSort=Math.max(0,Math.min(2,sort));}
        else if(route==3){shotPage=page;shotSort=Math.max(0,Math.min(2,sort));shotFilter=Math.max(0,Math.min(2,filter));}
        else if(route==4){downloadsPage=page;downloadsSort=Math.max(0,Math.min(2,sort));downloadsFilter=Math.max(-1,Math.min(4,filter));}
        else if(route==5){unusedPage=page;unusedSort=Math.max(0,Math.min(2,sort));unusedDays=filter==60||filter==90?filter:30;}
    }
    @Override protected void onStop(){
        super.onStop();suspendAgentForeground();if(agentVisible)clearFluid();nextThumbGeneration();dupCache.evictAll();overviewHandler.removeCallbacks(finishPreparation);cancelOverview();deviceOverview=null;preparationReady=false;
        stopRealVideo();
        if(verifyingCleanup||completionVisible)return;
        if(unusedVisible){if(unusedExternal||unusedUninstallPending||manualUninstallActive)return;if(manualUnused){Bundle position=captureManualPosition();showTools();pendingManualPosition=position;}else if(agentTaskOrigin)showAgent();else showClean();}
        if(downloadsVisible){if(downloadsBusy){if(downloadsSignal!=null)downloadsSignal.cancel();return;}if(downloadsPicking||downloadsOpening)return;if(manualLargeFiles){Bundle position=captureManualPosition();showTools();pendingManualPosition=position;}else if(agentTaskOrigin)showAgent();else showClean();}
        // Do not retain visible media results across backgrounding; selected-photo access may change.
        if(dupTrashPending||verifyingCleanup||requestingScan||agentPermissionPending)return;
        if(homePlanSheet!=null){if(homePhotoCategory>=1&&homePhotoCategory<=3)pendingHomeReviewCategory=homePhotoCategory;clearHomeSafetyOverlay();if(runningScan!=null){runningScan.cancel();runningScan=null;}stopRealVideo();clearScanRequest();clearHomePhotoPlan();scanResult=null;homePlanRechecking=false;realDupVisible=false;realSimilarVisible=false;realVideoVisible=false;realVideoPreview=false;scanVisible=false;showHomePlan();return;}
        if(manualMedia()){Bundle position=captureManualPosition();if(runningScan!=null){runningScan.cancel();runningScan=null;}clearScanRequest();scanResult=null;showTools();pendingManualPosition=position;return;}
        if(runningScan!=null){runningScan.cancel();runningScan=null;scanVisible=false;scanReviewVisible=false;scanResult=null;if(agentTaskOrigin)showAgent();else showClean();}
        else if(scanResult!=null){scanResult=null;if(cleanVisible&&!settingsVisible){if(agentTaskOrigin)showAgent();else showClean();}}
    }
    @Override protected void onDestroy(){
        cancelAgentDeviceJob();dismissAgentApproval();
        if(storageSheet!=null)storageSheet.dismiss();
        if(autopilotSheet!=null)autopilotSheet.dismiss();
        dismissHomePlanSheet();dismissDuplicateSheet();
        if(agentSmartSheet!=null)agentSmartSheet.dismiss();agentLanguageSubtitle=null;
        clearFluid();fluidHandler.removeCallbacksAndMessages(null);
        splashHandler.removeCallbacks(finishSplash);launchSplash=null;
        overviewForeground=false;stopOverviewObserver();overviewHandler.removeCallbacks(finishPreparation);cancelOverview();preparingPhone=null;dashboardView=null;deviceOverview=null;
        if(onboardingIntro!=null){onboardingIntro.setActive(false);onboardingIntro=null;}
        if(onboardingUnified!=null){onboardingUnified.setActive(false);onboardingUnified=null;}
        if(onboardingAutopilot!=null){onboardingAutopilot.setActive(false);onboardingAutopilot=null;}
        onboardingAccess=null;
        if(onboardingAgent!=null){onboardingAgent.setActive(false);onboardingAgent=null;}
        agentSessionHandler.removeCallbacks(agentExpiry);
        cancelAgentScanJob();agentGeneration++;cancelRelayRequest();relayWorker.shutdownNow();if(agentDrawer!=null)agentDrawer.dismiss();if(agentDecisionsSheet!=null)agentDecisionsSheet.dismiss();relayToken="";
        if(runningScan!=null){runningScan.cancel();runningScan=null;}
        if(unusedSignal!=null)unusedSignal.cancel();unusedGeneration++;if(unusedSheet!=null)unusedSheet.dismiss();
        if(downloadsSignal!=null)downloadsSignal.cancel();downloadsGeneration++;if(downloadSheet!=null)downloadSheet.dismiss();
        stopRealVideo();thumbnailSignal.cancel();PreviewWork.clear(dupThumbs);dupThumbs.shutdownNow();dupCache.evictAll();
        if(preferencePopup!=null)preferencePopup.dismiss();
        if(ratingDialog!=null)ratingDialog.dismiss();
        super.onDestroy();
    }
    private void applyPalette(){
        dark=UiKit.dark(this,prefs.appearance());
        UiPolish.Palette palette=UiPolish.palette(dark);
        BG=palette.background;WHITE=palette.card;INK=palette.ink;GRAY=palette.muted;
        BLUE=palette.accent;PALE=palette.tint;GREEN=palette.success;
        UiKit.systemBars(getWindow(),BG,dark);
    }
    private int surface(int c){
        if(!dark)return c;
        switch(c){
            case 0xffeeeef0:case 0xffe6e6eb:case 0xffe5e5ea:case 0xffdfe2e8:case 0xffdcdce1:return UiPolish.DARK.divider;
            case 0xffe7e7ec:case 0xfff0f0f3:case 0xffe4e8ee:return UiPolish.DARK.border;
            case 0xfff0f4fa:return UiPolish.DARK.tint;
            case 0xffe8f6ec:case 0xffeaf7ee:case 0xffe5f5e9:return 0xff203d2b;
            case 0xffc7c7cc:return 0xff72727a;
            default:return c;
        }
    }
    private String tr(String value){return AppStrings.translate(prefs.language(),value);}
    private String gbNumber(double mb){return ReviewPlan.gb(mb).replace(" GB","");}

    private int dp(float n) { return Math.round(n * density); }
    private int v(float n) { return dp(n * compact); }
    private GradientDrawable round(int color, float radius) {
        return UiKit.shape(this,surface(color),radius);
    }
    private void tap(View view, int color, float radius, Runnable action) {
        view.setBackground(UiKit.ripple(this,surface(UiPolish.actionFill(color)),radius,dark));
        view.setClickable(true); view.setFocusable(true);
        view.setOnClickListener(w -> {
            w.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            action.run();
        });
    }
    private TextView txt(String s, float size, int color, int weight) {
        TextView t = new TextView(this);
        t.setText(tr(s));UiKit.typography(t,size,color,weight);return t;
    }
    private TextView centered(String s, float size, int color, int weight) {
        TextView t = txt(s,size,color,weight); t.setGravity(Gravity.CENTER); return t;
    }
    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l;
    }
    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL); return l;
    }
    private void add(LinearLayout l, View child, int width, int height) {
        l.addView(child, new LinearLayout.LayoutParams(width,height));
    }
    private void weight(LinearLayout l, View child) {
        l.addView(child,new LinearLayout.LayoutParams(0,-2,1f));
    }
    private void space(LinearLayout l,float size) { add(l,new View(this),1,v(size)); }
    private void gap(LinearLayout l,float size) { add(l,new View(this),dp(size),1); }
    private void stretch(LinearLayout l) { l.addView(new View(this),new LinearLayout.LayoutParams(0,1,1f)); }
    private void pad(View w,int h,int vert) { w.setPadding(dp(h),v(vert),dp(h),v(vert)); }
    private LinearLayout card() {
        LinearLayout l=column();l.setBackground(UiKit.card(this,dark));pad(l,UiPolish.CARD_PAD_X,UiPolish.CARD_PAD_Y);return l;
    }
    private LinearLayout home() {
        HomeDashboard root=new HomeDashboard();attachOverviewDashboard(root,false);
        if(restoreHomeScroll){restoreHomeScroll=false;final int y=homeScrollY;root.post(()->{if(dashboardView==root)restoreOverviewScroll(root,y);});}return root;
    }
    /** Approved premium Home: storage first, inline Autopilot and real review evidence. */
    private final class HomeDashboard extends LinearLayout {
        private final TextView mode,used,total,free,lastChecked,amount,detail,action,recommendation,agentShortcutLabel;
        private final View dot;
        private final HomeStorageVisual ring;
        private final TextView[] counts=new TextView[3],sizes=new TextView[3];
        private final FrameLayout[] previews=new FrameLayout[3];
        private final android.widget.ImageView[] images=new android.widget.ImageView[3];
        private final String[] glyphs={"copy","images","video"};
        private final int[] categories={SmartMediaScan.DUPLICATES,SmartMediaScan.SIMILAR,SmartMediaScan.VIDEOS};
        private final android.os.Handler previewHandler=new android.os.Handler(android.os.Looper.getMainLooper());
        private SmartMediaScan previewJob;
        private Runnable previewDeadline;
        private String previewKey="";
        private int previewMask=-1;
        private long previewOverviewChecked=-1;
        private SmartMediaScan.Result liveCandidates;
        private boolean liveAttempted,liveFailed;
        private int liveMask=-1;
        private long liveChecked=-1;
        private String liveRevision="";
        private final android.content.SharedPreferences.OnSharedPreferenceChangeListener autoListener=(store,key)->post(()->{if(isAttachedToWindow())refresh();});
        HomeDashboard(){
            super(MainActivity.this);setOrientation(VERTICAL);setBackgroundColor(BG);
            UiKit.systemBars(getWindow(),BG,dark);
            int gutter=dp(UiKit.gutter(MainActivity.this));
            setPadding(gutter,v(8),gutter,v(8));
            LinearLayout top=row(),identity=column();top.setMinimumHeight(dp(64));
            add(identity,txt("Clenova",UiPolish.TITLE_SP,INK,700),-1,-2);
            LinearLayout auto=row();auto.setMinimumHeight(dp(UiPolish.ICON_TARGET));
            dot=new View(MainActivity.this);dot.setBackground(round(GRAY,5));add(auto,dot,dp(7),dp(7));gap(auto,5);
            mode=txt("",12,GRAY,600);mode.setMaxLines(2);add(auto,mode,0,-2);((LinearLayout.LayoutParams)mode.getLayoutParams()).weight=1f;gap(auto,3);add(auto,new Glyph(MainActivity.this,"chevron",GRAY),dp(12),dp(12));
            tap(auto,BG,10,()->openHomeAutopilot(false));auto.setContentDescription(tr("Autopilot settings"));markNavigationRole(auto);add(identity,auto,-1,-2);
            weight(top,identity);add(top,headerControl("settings",tr("Settings"),INK,MainActivity.this::openSettings),dp(48),dp(48));add(this,top,-1,-2);space(this,6);
            ScrollView scroll=new ScrollView(MainActivity.this);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
            LinearLayout body=column();body.setPadding(0,v(4),0,v(8));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));

            final int heroBlue=UiPolish.CTA_BLUE,soft=0xffe8efff;
            LinearLayout storage=column();pad(storage,16,15);tap(storage,heroBlue,UiPolish.CARD_RADIUS,MainActivity.this::openStorage);storage.setContentDescription(tr("Storage details"));
            LinearLayout header=row();weight(header,txt("Device storage",14,soft,600));add(header,new Glyph(MainActivity.this,"chevron",Color.WHITE),dp(20),dp(20));add(storage,header,-1,-2);space(storage,10);
            LinearLayout figures=row(),left=column();
            used=txt("",32,Color.WHITE,700);used.setMaxLines(2);add(left,used,-1,-2);space(left,3);
            total=txt("",13,soft,400);add(left,total,-1,-2);space(left,10);
            free=txt("",13,Color.WHITE,600);add(left,free,-1,-2);weight(figures,left);gap(figures,8);
            ring=new HomeStorageVisual(MainActivity.this,true);
            int ringSize=getResources().getConfiguration().screenWidthDp<350||getResources().getConfiguration().fontScale>=1.3f?76:104;
            add(figures,ring,dp(ringSize),dp(ringSize));add(storage,figures,-1,-2);space(storage,12);
            lastChecked=txt("",11,soft,400);add(storage,lastChecked,-1,-2);add(body,storage,-1,-2);space(body,16);

            LinearLayout heading=row(),headingCopy=column();add(headingCopy,txt("Reclaim your space.",21,INK,700),-1,-2);space(headingCopy,3);
            recommendation=txt("Recommended by your Agent",12,GRAY,500);add(headingCopy,recommendation,-1,-2);weight(heading,headingCopy);
            add(heading,new LivingAgentOrb(MainActivity.this,AgentOrbState.IDLE,true),dp(46),dp(46));add(body,heading,-1,-2);space(body,10);
            LinearLayout plan=card();pad(plan,13,12);
            LinearLayout summary=row(),summaryCopy=column();amount=txt("",30,INK,700);add(summaryCopy,amount,-1,-2);space(summaryCopy,3);
            detail=txt("",12,GRAY,400);add(summaryCopy,detail,-1,-2);weight(summary,summaryCopy);add(summary,new Glyph(MainActivity.this,"sparkles",UiPolish.palette(dark).signature),dp(24),dp(24));add(plan,summary,-1,-2);space(plan,8);
            String[] names={"Duplicates","Similar photos","Large videos"};
            for(int i=0;i<3;i++){
                LinearLayout line=row();line.setMinimumHeight(dp(54));pad(line,0,4);
                FrameLayout preview=new FrameLayout(MainActivity.this);preview.setBackground(round(PALE,12));preview.setClipToOutline(true);
                preview.addView(new Glyph(MainActivity.this,glyphs[i],BLUE),new FrameLayout.LayoutParams(dp(25),dp(25),Gravity.CENTER));
                android.widget.ImageView image=new android.widget.ImageView(MainActivity.this);image.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
                image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);preview.addView(image,new FrameLayout.LayoutParams(-1,-1));previews[i]=preview;images[i]=image;add(line,preview,dp(44),dp(44));gap(line,10);
                LinearLayout copy=column();add(copy,txt(names[i],14,INK,600),-1,-2);space(copy,3);
                counts[i]=txt("",12,GRAY,400);add(copy,counts[i],-1,-2);weight(line,copy);gap(line,5);
                sizes[i]=txt("",13,INK,700);sizes[i].setGravity(Gravity.END);add(line,sizes[i],-2,-2);
                line.setBackground(round(WHITE,12));add(plan,line,-1,-2);
            }
            space(plan,8);LinearLayout agentLink=row();agentLink.setMinimumHeight(dp(UiPolish.ICON_TARGET));agentLink.setPadding(dp(10),dp(7),dp(10),dp(7));
            add(agentLink,new Glyph(MainActivity.this,"sparkles",BLUE),dp(21),dp(21));gap(agentLink,9);
            agentShortcutLabel=txt("Ask Agent",14,BLUE,600);weight(agentLink,agentShortcutLabel);add(agentLink,new Glyph(MainActivity.this,"chevron",BLUE),dp(17),dp(17));
            tap(agentLink,PALE,UiPolish.CARD_RADIUS,this::openRecommendedAgent);markNavigationRole(agentLink);add(plan,agentLink,-1,-2);
            add(body,plan,-1,-2);
            space(body,9);LinearLayout privacy=row();privacy.setGravity(Gravity.CENTER);add(privacy,new Glyph(MainActivity.this,"shield",GRAY),dp(14),dp(14));gap(privacy,5);
            TextView assurance=txt("Nothing removed without your approval.",12,GRAY,400);assurance.setGravity(Gravity.CENTER);weight(privacy,assurance);add(body,privacy,-1,-2);
            space(this,6);action=homeAction(this,"Review cleanup plan",true,MainActivity.this::openReview);
            action.setContentDescription(tr("Review plan"));
            space(this,6);add(this,navigation(),-1,navHeight());refresh();
        }
        @Override protected void onAttachedToWindow(){super.onAttachedToWindow();AutopilotScheduler.state(MainActivity.this).registerOnSharedPreferenceChangeListener(autoListener);post(()->{if(isAttachedToWindow())refresh();});}
        @Override protected void onDetachedFromWindow(){AutopilotScheduler.state(MainActivity.this).unregisterOnSharedPreferenceChangeListener(autoListener);clearPreviews(false);super.onDetachedFromWindow();}
        private void clearPreviews(){clearPreviews(true);}
        private void clearPreviews(boolean invalidateThumbnails){
            if(previewDeadline!=null){previewHandler.removeCallbacks(previewDeadline);previewDeadline=null;}
            if(previewJob!=null){previewJob.cancel();previewJob=null;}
            previewKey="";previewMask=-1;previewOverviewChecked=-1;liveCandidates=null;liveAttempted=false;liveFailed=false;liveMask=-1;liveChecked=-1;liveRevision="";
            for(android.widget.ImageView image:images)if(image!=null)image.setImageDrawable(null);
            if(invalidateThumbnails)nextThumbGeneration();
        }
        /** Foreground-only read-only inventory, independent of the optional Autopilot schedule. */
        private void refreshLiveCandidates(DeviceOverview.Snapshot data){
            if(homePlanSheet!=null||!isAttachedToWindow()||!overviewForeground||!data.finished)return;
            final int mask=ToolAccess.mediaMask(MainActivity.this);
            final String revision=AutopilotScheduler.revision(MainActivity.this);
            final boolean photos=SmartMediaScan.hasPhotoAccess(MainActivity.this),videos=SmartMediaScan.hasVideoAccess(MainActivity.this);
            if(!photos&&!videos){if(liveAttempted||previewJob!=null)clearPreviews();return;}
            if(liveAttempted&&liveMask==mask&&liveChecked==data.checked&&liveRevision.equals(revision))return;
            clearPreviews();liveAttempted=true;liveMask=mask;liveChecked=data.checked;liveRevision=revision;
            final SmartMediaScan job=new SmartMediaScan(MainActivity.this,prefs,protectedFiles,protectedFolders);previewJob=job;
            final long checked=data.checked;
            previewDeadline=()->{if(previewJob==job){job.cancel();previewJob=null;liveFailed=true;refresh();}previewDeadline=null;};
            previewHandler.postDelayed(previewDeadline,60000);
            new Thread(()->{try{android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);}catch(RuntimeException ignored){}SmartMediaScan.Result found=null;try{
                found=photos&&videos?job.run((a,b,c)->{}):photos?job.runPhotos((a,b,c)->{}):job.runVideos((a,b,c)->{});
            }catch(Exception|OutOfMemoryError ignored){}
                final SmartMediaScan.Result result=found;
                post(()->{if(previewJob!=job)return;previewJob=null;if(previewDeadline!=null){previewHandler.removeCallbacks(previewDeadline);previewDeadline=null;}
                    if(!isAttachedToWindow()||!overviewForeground||homePlanSheet!=null||liveMask!=ToolAccess.mediaMask(MainActivity.this)||checked!=overview().checked||!revision.equals(AutopilotScheduler.revision(MainActivity.this))){clearPreviews();return;}
                    liveCandidates=result;liveFailed=result==null;
                    if(result!=null){int generation=dupThumbGeneration;for(int i=0;i<3;i++){java.util.List<SmartMediaScan.Item> items=result.groups.get(categories[i]);if(!items.isEmpty()&&!items.get(0).protectedItem)loadDupThumb(images[i],items.get(0),128,generation);}}
                    refresh();
                });
            },"Clenova-home-live-inventory").start();
        }
        private boolean currentCandidates(DeviceOverview.Snapshot data){
            return HomePresentation.freshCandidates(overviewRefreshing,data.finished,overviewForeground,liveCandidates!=null,liveMask,ToolAccess.mediaMask(MainActivity.this),liveChecked,data.checked,liveRevision,AutopilotScheduler.revision(MainActivity.this));
        }
        private int recommendedAgentTask(DeviceOverview.Snapshot data){
            SmartMediaScan.Result found=currentCandidates(data)?liveCandidates:null;
            return HomePresentation.recommendedTask(!overviewRefreshing&&data.finished&&overviewForeground,data.storageKnown(),data.total,data.free,found!=null&&found.imagesScanned,found!=null&&found.similarScanned,found!=null&&found.videosScanned,found==null?0:found.bytes(SmartMediaScan.DUPLICATES),found==null?0:found.bytes(SmartMediaScan.SIMILAR),found==null?0:found.bytes(SmartMediaScan.VIDEOS));
        }
        private void openRecommendedAgent(){
            if(!isAttachedToWindow()||dashboardView!=this||!overviewForeground||homePlanSheet!=null||storageSheet!=null||autopilotSheet!=null)return;
            final int task=recommendedAgentTask(overview());
            switchDashboard(NavigationPresentation.AGENT);
            if(!agentVisible||!agentForeground||agentBusy())return;
            if(task==HomePresentation.AGENT_STORAGE)submitAgentCommand("Check my storage");
            else if(task>=0){openAgentTask(task,AgentActions.TITLES[task]);startAgentTask(task);}
        }
        void refresh(){
            int autoStatus=DeviceOverview.autopilotStatus(MainActivity.this,prefs);boolean scheduled=autoStatus==DeviceEvidencePolicy.SCHEDULED;
            mode.setText(tr(autoStatus==DeviceEvidencePolicy.PAUSED?"Autopilot paused":scheduled?"Autopilot active":"Autopilot pending"));mode.setTextColor(scheduled?GREEN:GRAY);dot.setBackground(round(scheduled?GREEN:GRAY,5));
            DeviceOverview.Snapshot data=overview(),capacity=displayedCapacity(data);boolean known=capacity.storageKnown();
            used.setText(known?DeviceOverview.format(capacity.used()):tr(data.finished?"Unavailable":"Checking…"));
            total.setText(known?tr("of")+" "+DeviceOverview.format(capacity.total)+" "+tr("used"):"");
            free.setText(known?DeviceOverview.format(capacity.free)+" "+tr("available"):"");
            lastChecked.setText(tr(overviewStatus(data))+(!overviewRefreshing&&data.finished&&data.checked>0?" · "+java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(new java.util.Date(data.checked)):""));
            ring.update(capacity);
            if(!overviewRefreshing)refreshLiveCandidates(data);
            boolean current=currentCandidates(data);
            SmartMediaScan.Result candidates=current?liveCandidates:null;
            if(candidates!=null){
                long potential=HomePresentation.sumCandidateBytes(candidates.bytes(0),candidates.bytes(3),candidates.bytes(1));
                boolean partial=candidates.partial||candidates.limited||!candidates.imagesScanned||!candidates.similarScanned||!candidates.videosScanned;
                amount.setText(potential>0?scanBytes(potential):tr(partial?"No items in checked media":"No cleanup candidates"));
                detail.setText(tr(potential>0?(partial?"Observed candidates · Partial check":"Potential cleanup · Review required"):(partial?"Partial check":"Checked media has no cleanup candidates.")));
            }else{
                boolean access=SmartMediaScan.hasPhotoAccess(MainActivity.this)||SmartMediaScan.hasVideoAccess(MainActivity.this);
                amount.setText(tr(!access?"Media access needed":liveFailed?"Check incomplete":"Checking…"));
                detail.setText(tr(!access?"Allow media access to find cleanup candidates.":liveFailed?"Automatic check incomplete. Start a fresh review.":"Checking accessible media on your device."));
            }
            int task=recommendedAgentTask(data);
            String reason=task==1?"Start with duplicate photos":task==7?"Start with similar photos":task==5?"Start with large videos":task==HomePresentation.AGENT_STORAGE?"Storage is running low":"Recommended by your Agent";
            String shortcut=task==1?"Review duplicates with Agent":task==7?"Review similar photos with Agent":task==5?"Review large videos with Agent":task==HomePresentation.AGENT_STORAGE?"Check storage with Agent":"Ask Agent";
            recommendation.setText(tr(reason));agentShortcutLabel.setText(tr(shortcut));
            for(int i=0;i<3;i++){
                images[i].setVisibility(current?View.VISIBLE:View.INVISIBLE);
                boolean checked=candidates!=null&&(i==2?candidates.videosScanned:i==1?candidates.similarScanned:candidates.imagesScanned);
                boolean access=i==2?SmartMediaScan.hasVideoAccess(MainActivity.this):SmartMediaScan.hasPhotoAccess(MainActivity.this);
                int count=checked?candidates.groups.get(categories[i]).size():0;
                counts[i].setText(count>0?count+" "+tr(i==2?(count==1?"video":"videos"):(count==1?"photo":"photos")):tr(HomePresentation.candidateStatus(access,candidates!=null,checked,checked&&(candidates.partial||candidates.limited),liveFailed)));
                sizes[i].setText(checked?scanBytes(candidates.bytes(categories[i])):"—");
            }

        }
    }
    /** Draw only real capacity segments. Unknown storage never receives a fabricated percentage. */
    private final class HomeStorageVisual extends View {
        private final boolean circular;private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF bounds=new RectF();private long[] segments={0,0,0,0};private long total=-1;private int percent=-1;private float drawnPercent=-1;private ValueAnimator ringMotion;
        private final android.graphics.Path barClip=new android.graphics.Path();
        private final int[] colors={0xffffffff,0xff77dcff,0xffb5aeff,0x40ffffff};
        HomeStorageVisual(Context c,boolean circle){super(c);circular=circle;setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
        void update(DeviceOverview.Snapshot data){
            long nextTotal=data.storageKnown()?data.total:-1;int next=data.usedPercent();long[] nextSegments=data.segments();
            boolean changed=total!=nextTotal||!java.util.Arrays.equals(segments,nextSegments)||next!=percent;
            total=nextTotal;segments=nextSegments;
            if(next!=percent||(!isAttachedToWindow()&&drawnPercent!=next)){
                if(ringMotion!=null){ringMotion.cancel();ringMotion=null;}
                percent=next;
                if(circular&&next>=0&&drawnPercent>=0&&isAttachedToWindow()&&hasWindowFocus()&&navigationMotion()){
                    ringMotion=ValueAnimator.ofFloat(Math.max(0,drawnPercent),next);
                    ringMotion.setDuration(UiPolish.STANDARD_MOTION_MS);
                    ringMotion.setInterpolator(new android.view.animation.DecelerateInterpolator());
                    ringMotion.addUpdateListener(a->{drawnPercent=(Float)a.getAnimatedValue();invalidate();});ringMotion.start();
                }else drawnPercent=next;
            }if(changed)invalidate();
        }
        @Override protected void onDetachedFromWindow(){if(ringMotion!=null){ringMotion.cancel();ringMotion=null;}drawnPercent=percent;super.onDetachedFromWindow();}
        @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;
            if(circular){float stroke=dp(8),r=Math.min(w,h)/2-stroke;if(r<=0)return;float x=w/2,y=h/2;bounds.set(x-r,y-r,x+r,y+r);
                paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeWidth(stroke);paint.setColor(0x40ffffff);canvas.drawCircle(x,y,r,paint);
                if(total>0&&drawnPercent>0){paint.setColor(Color.WHITE);canvas.drawArc(bounds,-90,360f*drawnPercent/100f,false,paint);}
                paint.setStyle(Paint.Style.FILL);paint.setTextAlign(Paint.Align.CENTER);paint.setTypeface(UiKit.font(700));paint.setColor(Color.WHITE);paint.setTextSize(dp(22));canvas.drawText(percent<0?"—":percent+"%",x,y+dp(2),paint);
                paint.setTypeface(UiKit.font(400));paint.setTextSize(dp(10));paint.setColor(0xffe8efff);canvas.drawText(percent<0?"":tr("Used"),x,y+dp(17),paint);
            }else{paint.setStyle(Paint.Style.FILL);paint.setColor(0x40ffffff);bounds.set(0,0,w,h);canvas.drawRoundRect(bounds,h/2,h/2,paint);if(total<=0)return;
                canvas.save();barClip.reset();barClip.addRoundRect(bounds,h/2,h/2,android.graphics.Path.Direction.CW);canvas.clipPath(barClip);float x=0;for(int i=0;i<segments.length;i++){float width=(float)(w*(double)segments[i]/total);if(width>0){paint.setColor(colors[i]);canvas.drawRect(x,0,Math.min(w,x+width),h,paint);x+=width;}}canvas.restore();
            }
        }
    }
    private android.widget.ProgressBar storageProgress(){
        android.widget.ProgressBar bar=new android.widget.ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        bar.setMax(HomePresentation.BAR_MAX);bar.setProgressTintList(ColorStateList.valueOf(BLUE));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(UiPolish.palette(dark).divider));
        bar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);return bar;
    }
    private TextView homeAction(LinearLayout parent,String label,boolean primary,Runnable action){
        android.widget.Button button=new android.widget.Button(this);button.setText(tr(label));button.setAllCaps(false);button.setLetterSpacing(0);button.setStateListAnimator(null);
        UiKit.typography(button,UiPolish.ACTION_SP,primary?Color.WHITE:BLUE,600);button.setGravity(Gravity.CENTER);
        button.setMinHeight(dp(primary?UiPolish.PRIMARY_HEIGHT:UiPolish.SECONDARY_HEIGHT));button.setMinimumHeight(dp(primary?UiPolish.PRIMARY_HEIGHT:UiPolish.SECONDARY_HEIGHT));button.setMinWidth(0);button.setMinimumWidth(0);button.setPadding(dp(14),dp(10),dp(14),dp(10));
        tap(button,primary?BLUE:PALE,UiPolish.BUTTON_RADIUS,action);add(parent,button,-1,-2);return button;
    }
    private LinearLayout homeShortcut(String label,String glyph,Runnable action){
        LinearLayout tile=row();tile.setMinimumHeight(dp(66));tile.setPadding(dp(10),dp(10),dp(10),dp(10));
        FrameLayout icon=new FrameLayout(this);icon.setBackground(round(PALE,10));icon.addView(new Glyph(this,glyph,BLUE),new FrameLayout.LayoutParams(dp(21),dp(21),Gravity.CENTER));
        add(tile,icon,dp(32),dp(32));gap(tile,8);weight(tile,txt(label,13,INK,600));
        tap(tile,WHITE,UiPolish.CARD_RADIUS,action);tile.setBackground(UiKit.cardRipple(this,dark));tile.setContentDescription(tr(label));return tile;
    }
    private void returnToDashboard(){
        if(toolsVisible)showTools();else if(agentVisible)showAgent();else if(cleanVisible)showClean();else{restoreHomeScroll=settingsVisible||storageVisible;showHome();}
    }
    private void restoreAgentWindow(){
        if(agentInput!=null){
            android.view.inputmethod.InputMethodManager ime=(android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
            if(ime!=null)ime.hideSoftInputFromWindow(agentInput.getWindowToken(),0);
            agentInput=null;
        }
        UiKit.systemBars(getWindow(),BG,dark);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_UNSPECIFIED);
    }
    private boolean agentBusy(){return agentDeviceJob!=null||agentScan!=null||agentCloudBusy||agentPermissionPending;}
    private void rememberAgentRecovery(int kind,int target){
        if(activeChat==null||!AgentSessionPolicy.recoverable(kind,target)){clearAgentRecovery();return;}
        agentRecoveryKind=kind;agentRecoveryTarget=target;agentRecoveryChat=activeChat.id;agentRecoveryAt=System.currentTimeMillis();
    }
    private void clearAgentRecovery(){agentRecoveryKind=0;agentRecoveryTarget=-1;agentRecoveryChat="";agentRecoveryAt=0;}
    private boolean agentCanRetry(){return !agentBusy()&&activeChat!=null&&AgentSessionPolicy.canRetry(agentRecoveryKind,agentRecoveryTarget,agentRecoveryChat,activeChat.id,agentRecoveryAt,System.currentTimeMillis());}
    private void cancelAgentScanJob(){if(agentScanDeadline!=null){agentSessionHandler.removeCallbacks(agentScanDeadline);agentScanDeadline=null;}if(agentScan!=null){agentScan.cancel();agentScan=null;}}
    private void retryAgentReadOnly(){
        if(!agentVisible||!agentForeground||settingsVisible||!agentCanRetry()||isFinishing()||isDestroyed())return;
        int kind=agentRecoveryKind,target=agentRecoveryTarget;clearAgentRecovery();agentLiveResult=null;agentResultChat="";scanResult=null;agentVerifiedSuccess=false;
        if(kind==AgentSessionPolicy.RECOVERY_SCAN){appendAgent(true,tr("Retry last scan"),-1);appendAgent(false,AgentReplyLanguage.plan(prefs.resolvedAgentLanguage(),target),target);if(!agentHasAccess(target))showAgent();startAgentTask(target);}
        else if(kind==AgentSessionPolicy.RECOVERY_FACT){appendAgent(true,tr("Retry device check"),-1);beginAgentDeviceCheck(target,prefs.resolvedAgentLanguage());}
    }
    private boolean expireAgentSession(){
        if(activeChat==null||agentChats==null||!AgentSessionPolicy.expired(activeChat.lastActivity,System.currentTimeMillis()))return false;
        clearAgentSession();return true;
    }
    private void clearAgentSession(){
        agentTaskScroll=null;agentScrollChat="";agentScrollRequest=null;
        agentDraft="";agentSessionHandler.removeCallbacks(agentExpiry);cancelAgentDeviceJob();cancelAgentScanJob();clearAgentRecovery();
        agentCloudBusy=false;agentGeneration++;cancelRelayRequest();clearAgentPermission();
        agentLiveResult=null;agentResultChat="";agentCompressionChat="";agentNativeChat="";agentVerifiedSuccess=false;agentContextExpanded=false;if(agentVisible&&!agentTaskOrigin)scanResult=null;agentTaskVisible=false;
        if(agentChats!=null&&!agentChats.clear())folderToast("Could not clear saved conversation");
        activeChat=null;
    }
    private void scheduleAgentExpiry(){
        agentSessionHandler.removeCallbacks(agentExpiry);
        if(agentForeground&&activeChat!=null)agentSessionHandler.postDelayed(agentExpiry,Math.max(1,AgentSessionPolicy.remaining(activeChat.lastActivity,System.currentTimeMillis())));
    }
    private void appendAgent(boolean user,String message,int action){
        expireAgentSession();
        if(activeChat==null){if(!user)return;activeChat=agentChats.create();}
        if(!agentChats.add(activeChat,user,message,action))folderToast("Could not save temporary conversation");
        scheduleAgentExpiry();
    }
    private void showAgent(){
        // Never inherit a previous manual tool workspace or its selection into the Agent.
        if(dupTrashPending||verifyingCleanup||unusedUninstallPending||downloadsBusy)return;
        final boolean reuse=agentVisible&&!settingsVisible&&!agentTaskOrigin&&!agentShortcut
            &&agentRoot!=null&&agentRoot.isAttachedToWindow()
            &&agentTaskScroll!=null&&agentTaskBody!=null&&agentInput!=null&&agentInput.isAttachedToWindow();
        final AgentChatStore.Message currentRequest=latestAgentRequest();
        final String currentChat=activeChat==null?"":activeChat.id;
        final int previousScroll=agentTaskScroll!=null&&agentTaskScroll.isAttachedToWindow()&&currentChat.equals(agentScrollChat)&&currentRequest==agentScrollRequest&&agentContextExpanded==agentScrollContext?agentTaskScroll.getScrollY():0;
        dismissAgentApproval();dismissDuplicateSheet();dismissHomePlanSheet();clearFluid();
        manualDuplicates=false;manualSimilar=false;manualVideos=false;manualShots=false;manualLargeFiles=false;manualManageFiles=false;manualUnused=false;
        manualUninstallActive=false;manualUninstallQueue.clear();manualLargeFolder=null;manualLargeScanned=false;manualLargePartial=false;
        duplicateSessionKeep.clear();realDupSelected.clear();realSimilarSelected.clear();realSimilarKeep.clear();realVideoSelected.clear();realVideoKeep.clear();shotSelected.clear();shotKeep.clear();clearHomePhotoPlan();homePlanVisible=false;homePlanRechecking=false;
        downloadsPicking=false;downloadsOpening=false;unusedExternal=false;
        if(agentDrawer!=null)agentDrawer.dismiss();if(agentDecisionsSheet!=null)agentDecisionsSheet.dismiss();
        if(agentSmartSheet!=null)agentSmartSheet.dismiss();agentLanguageSubtitle=null;
        homeReviewOrigin=false;
        toolsVisible=false;toolsScroll=null;toolsScrollY=0;
        expireAgentSession();scheduleAgentExpiry();
        if(runningScan!=null){runningScan.cancel();runningScan=null;}
        if(downloadsSignal!=null){downloadsSignal.cancel();downloadsSignal=null;}downloadsGeneration++;
        if(unusedSignal!=null){unusedSignal.cancel();unusedSignal=null;}unusedGeneration++;
        downloadsVisible=false;downloadsReview=false;downloadItems.clear();downloadSelected.clear();downloadKeep.clear();
        unusedVisible=false;unusedReview=false;unusedResult=null;unusedSelected.clear();unusedKeep.clear();
        stopRealVideo();realShotVisible=false;realShotReview=false;realShotPreview=false;realVideoVisible=false;realVideoReview=false;realVideoPreview=false;
        realSimilarVisible=false;realSimilarReview=false;realDupVisible=false;realDupReview=false;scanVisible=false;scanReviewVisible=false;
        dupAfterScan=false;similarAfterScan=false;videoAfterScan=false;shotAfterScan=false;nextThumbGeneration();
        settingsVisible=false;agentSettingsVisible=false;agentPrefsVisible=false;historyVisible=false;protectionVisible=false;filesVisible=false;foldersVisible=false;permissionsVisible=false;privacyVisible=false;helpVisible=false;feedbackVisible=false;aboutVisible=false;termsVisible=false;policyVisible=false;
        storageVisible=false;cleanVisible=false;agentVisible=true;agentTaskVisible=activeChat!=null;agentTaskOrigin=false;agentNativeChat="";agentShortcut=false;completionVisible=false;cleanScroll=null;
        if(reuse&&agentTaskScroll!=null){
            bindAgentSurface(agentTaskScroll,agentTaskBody,previousScroll);
            updateAgentComposer();
            agentTransition=false;
            return;
        }
        restoreAgentWindow();
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        LinearLayout root=column();agentRoot=root;root.setBackgroundColor(BG);root.setPadding(dp(UiKit.gutter(this)),v(10),dp(UiKit.gutter(this)),v(10));
        LinearLayout header=row();
        LinearLayout identity=column();identity.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);identity.setMinimumHeight(dp(48));
        LinearLayout brand=row();add(brand,txt("clenova",28,INK,700),-2,-2);add(brand,txt(".",28,BLUE,700),-2,-2);add(identity,brand,-1,-2);
        agentHeaderStatus=txt("",11,GRAY,500);add(identity,agentHeaderStatus,-1,-2);
        identity.setContentDescription(tr("Agent menu"));tap(identity,BG,12,this::showAgentDrawer);markNavigationRole(identity);weight(header,identity);gap(header,8);
        add(header,agentHeaderButton("settings","Agent settings",this::openAgentSettings),dp(48),dp(48));
        agentHeader=header;add(root,header,-1,-2);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body=column();body.setPadding(0,v(8),0,v(12));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        agentTaskScroll=scroll;agentTaskBody=body;bindAgentSurface(scroll,body,previousScroll);
        space(root,8);addAgentComposer(root);
        space(root,8);LinearLayout nav=navigation();add(root,nav,-1,navHeight());
        // Keep tabs available in the task workspace, but give the keyboard room.
        final android.graphics.Rect visible=new android.graphics.Rect();root.getViewTreeObserver().addOnGlobalLayoutListener(()->{if(!root.isAttachedToWindow())return;root.getWindowVisibleDisplayFrame(visible);boolean keyboard;if(android.os.Build.VERSION.SDK_INT>=30&&root.getRootWindowInsets()!=null)keyboard=root.getRootWindowInsets().isVisible(android.view.WindowInsets.Type.ime());else keyboard=root.getRootView().getHeight()-visible.height()>dp(180);int desired=keyboard?View.GONE:View.VISIBLE;if(nav.getVisibility()!=desired)nav.setVisibility(desired);});
        root.setFocusableInTouchMode(true);root.requestFocus();setContentView(root);
        if(agentTransition){agentTransition=false;animateDashboardBody(body);}
    }
    private void bindAgentSurface(ScrollView scroll,LinearLayout body,int previousScroll){
        boolean hasSession=activeChat!=null;
        agentHeaderStatus.setText(tr(agentBusy()?(agentPermissionPending?"Waiting for access":"Task in progress"):agentVerifiedSuccess?"Task verified":agentResultCurrent(agentLiveResult)?"Review available":agentCanRetry()?"Fresh check available":"Your phone, in your control"));
        agentHeaderStatus.setVisibility(hasSession?View.VISIBLE:View.GONE);
        if(hasSession&&agentHeader.getChildCount()==2)add(agentHeader,agentHeaderButton("new_chat","New conversation",this::newAgentChat),dp(48),dp(48));
        else if(!hasSession&&agentHeader.getChildCount()>2)agentHeader.removeViewAt(2);
        agentHeaderHasSession=hasSession;
        body.removeAllViews();body.setGravity(hasSession?Gravity.TOP:Gravity.CENTER_VERTICAL);
        agentScrollChat=hasSession?activeChat.id:"";agentScrollRequest=latestAgentRequest();agentScrollContext=agentContextExpanded;
        if(hasSession)renderAgentConversation(body);else showAgentWelcome(body);
        final int y=agentBusy()||agentResultCurrent(agentLiveResult)||agentVerifiedSuccess?0:previousScroll;
        final AgentChatStore.Message displayed=agentScrollRequest;
        scroll.post(()->{if(agentTaskScroll==scroll&&agentScrollRequest==displayed&&scroll.isAttachedToWindow())scroll.scrollTo(0,y);});
    }
    private void captureAutopilotReview(android.content.Intent intent){
        if(intent!=null&&AutopilotScheduler.ACTION_REVIEW.equals(intent.getAction())){
            pendingAutopilotReview=new android.content.Intent(intent);intent.setAction(null);
            intent.removeExtra(AutopilotScheduler.EXTRA_REVISION);intent.removeExtra(AutopilotScheduler.EXTRA_CHECKED);intent.removeExtra(AutopilotScheduler.EXTRA_TASK);
        }
    }
    @Override protected void onNewIntent(android.content.Intent intent){
        super.onNewIntent(intent);setIntent(intent);captureAutopilotReview(intent);if(agentForeground)openPendingAutopilotReview();
    }
    /** Notification navigation is advisory and cannot interrupt a native approval or start a scan. */
    private void openPendingAutopilotReview(){
        android.content.Intent request=pendingAutopilotReview;if(request==null)return;pendingAutopilotReview=null;
        if(!prefs.onboardingComplete()||isDestroyed()||isFinishing())return;
        if(agentBusy()||agentTaskOrigin||verifyingCleanup||dupTrashPending||unusedUninstallPending||downloadsBusy||downloadsPicking||requestingScan||runningScan!=null||homePlanSheet!=null||duplicateSheet!=null||agentApprovalSheet!=null||agentDecisionsSheet!=null||agentSmartSheet!=null||storageSheet!=null||autopilotSheet!=null||settingsVisible||cleanVisible||completionVisible||launchSplash!=null){folderToast("Finish your current task to check Autopilot findings in Agent.");return;}
        if(!AutopilotScheduler.matchesIntent(request,AutopilotScheduler.evidence(this,prefs))){folderToast("Autopilot findings have changed. Open Agent for a fresh review.");return;}
        if(!agentVisible)showAgent();showAgentDecisions();
    }
    private void addProactiveAgentCard(LinearLayout body){
        final AutopilotScheduler.Evidence evidence=AutopilotScheduler.evidence(this,prefs);
        if(evidence!=null&&evidence.count>0&&evidence.recommendedTask()>=0){
            LinearLayout insight=card(),header=row();add(header,new Glyph(this,"bolt",BLUE),dp(24),dp(24));gap(header,8);weight(header,txt("Autopilot found something",15,INK,700));add(insight,header,-1,-2);space(insight,6);
            add(insight,txt(AutopilotScheduler.breakdown(this,prefs),13,INK,500),-1,-2);space(insight,5);
            String checked=java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(new java.util.Date(evidence.checked));
            add(insight,txt(tr("Last checked")+" "+checked+(evidence.partial?" · "+tr("Partial check"):""),11,GRAY,400),-1,-2);space(insight,8);
            String storage=AutopilotScheduler.storageSummary(this,prefs);if(!storage.isEmpty()){add(insight,txt(storage,12,GRAY,500),-1,-2);space(insight,8);}
            scanButton(insight,"Review findings",true,()->{if(agentBusy()||!agentVisible||!agentForeground)return;if(!AutopilotScheduler.sameFinding(evidence,AutopilotScheduler.evidence(this,prefs))){folderToast("Findings changed. Check again.");showAgent();return;}showAgentDecisions();});add(body,insight,-1,-2);space(body,10);return;
        }
        // Low-storage findings without cleanup candidates are still useful, but are not live readings.
        AutopilotScheduler.StorageInsight previous=AutopilotScheduler.storageInsight(this,prefs);
        if(previous!=null&&previous.low()){LinearLayout insight=card();add(insight,txt("Storage was low",15,INK,700),-1,-2);space(insight,5);add(insight,txt(AutopilotScheduler.storageSummary(this,prefs),12,GRAY,500),-1,-2);space(insight,8);scanButton(insight,"Check storage",true,()->submitAgentCommand("Check my storage"));add(body,insight,-1,-2);space(body,10);return;}
        // A tiny read-only StatFs observation, independent of background discovery permissions.
        try{android.os.StatFs fs=new android.os.StatFs(android.os.Environment.getDataDirectory().getAbsolutePath());long total=fs.getTotalBytes(),free=fs.getAvailableBytes();
            if(AutopilotPolicy.lowStorage(total,free)){LinearLayout insight=card();add(insight,txt("Storage is running low",15,INK,700),-1,-2);space(insight,5);add(insight,txt(tr("Available")+" · "+scanBytes(free)+" / "+scanBytes(total),13,GRAY,500),-1,-2);space(insight,8);scanButton(insight,"Check storage",true,()->submitAgentCommand("Check my storage"));add(body,insight,-1,-2);space(body,10);}
        }catch(RuntimeException ignored){}
    }
    private void showAgentWelcome(LinearLayout body){
        android.content.res.Configuration cfg=getResources().getConfiguration();
        boolean compact=UiPolish.compactHeight(cfg.screenHeightDp,cfg.fontScale);
        LinearLayout hero=column();hero.setGravity(Gravity.CENTER_HORIZONTAL);
        int orbSize=Math.min(cfg.screenWidthDp-48,compact?152:218);
        add(hero,new LivingAgentOrb(this,AgentOrbState.IDLE,true),dp(orbSize),dp(orbSize));
        LinearLayout ready=row();ready.setGravity(Gravity.CENTER);pad(ready,12,5);ready.setBackground(round(dark?0xff13243a:PALE,20));
        View dot=new View(this);dot.setBackground(round(BLUE,8));add(ready,dot,dp(7),dp(7));gap(ready,7);
        add(ready,txt("Agent ready",12,INK,500),-2,-2);add(hero,ready,-2,-2);space(hero,10);
        add(hero,centered("Your Phone Agent",compact?24:28,INK,700),-1,-2);
        add(body,hero,-1,-2);space(body,compact?14:22);
        add(body,agentSuggestion("scan","Analyze my phone",-1),-1,-2);space(body,8);
        add(body,agentSuggestion("storage_drive","Free up space",0),-1,-2);space(body,8);
        add(body,agentSuggestion("images","Review my gallery",7),-1,-2);space(body,8);
        add(body,agentSuggestion("bolt",prefs.autopilot()?"Review Autopilot":"Activate Autopilot",-3),-1,-2);
        space(body,10);addProactiveAgentCard(body);
    }
    private void addAgentComposer(LinearLayout root){
        LinearLayout composer=row();GradientDrawable inputShell=agentGlass(28,true);composer.setBackground(inputShell);pad(composer,11,5);add(composer,new Glyph(this,"sparkles",BLUE),dp(24),dp(24));gap(composer,7);View divider=new View(this);divider.setBackgroundColor(dark?0xff43546b:0xffcbd6e7);add(composer,divider,dp(1),dp(24));gap(composer,7);
        android.widget.EditText input=new android.widget.EditText(this);agentInput=input;input.setSingleLine(false);input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);input.setMinLines(1);input.setMaxLines(UiPolish.agentComposerLines(getResources().getConfiguration().screenHeightDp,getResources().getConfiguration().fontScale));input.setGravity(Gravity.CENTER_VERTICAL);input.setTextSize(UiPolish.ACTION_SP);input.setTextColor(INK);input.setHintTextColor(GRAY);input.setHint(tr(agentBusy()?"Working…":"Tell your Agent..."));input.setContentDescription(tr("Phone task instruction"));input.setSaveEnabled(false);input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);input.setEnabled(!agentBusy());input.setBackgroundColor(Color.TRANSPARENT);input.setPadding(dp(5),0,dp(5),0);input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(600)});input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND|android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI|android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);input.setMinHeight(dp(48));input.setText(agentDraft);input.setSelection(input.length());composer.addView(input,new LinearLayout.LayoutParams(0,-2,1f));input.setOnFocusChangeListener((v,focused)->{inputShell.setStroke(dp(focused?2:1),focused?UiPolish.agentFocusStroke(dark):UiPolish.palette(dark).border);});gap(composer,6);
        FrameLayout send=new FrameLayout(this);send.addView(new Glyph(this,"arrow_up",Color.WHITE),new FrameLayout.LayoutParams(dp(22),dp(22),Gravity.CENTER));send.setContentDescription(tr("Send"));tap(send,UiPolish.CTA_BLUE,24,()->submitAgentCommand(input.getText().toString()));send.setEnabled(!agentBusy()&&!agentDraft.trim().isEmpty());send.setAlpha(send.isEnabled()?1f:.45f);
        input.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence q,int st,int c,int a){}public void onTextChanged(CharSequence q,int st,int before,int count){if(agentInput==input)agentDraft=q.toString();boolean enabled=!agentBusy()&&!q.toString().trim().isEmpty();send.setEnabled(enabled);send.setAlpha(enabled?1f:.45f);}public void afterTextChanged(android.text.Editable e){}});
        input.setOnEditorActionListener((v,id,event)->{if(id==android.view.inputmethod.EditorInfo.IME_ACTION_SEND){submitAgentCommand(input.getText().toString());return true;}return false;});add(composer,send,dp(48),dp(48));add(root,composer,-1,-2);agentSend=send;
        agentComposerAssurance=centered("Nothing is removed without your approval.",10,GRAY,400);agentComposerAssurance.setPadding(0,dp(5),0,0);add(root,agentComposerAssurance,-1,-2);updateAgentComposer();
    }
    private void updateAgentComposer(){
        if(agentInput==null||agentSend==null)return;
        String draft=agentDraft;
        if(!draft.contentEquals(agentInput.getText())){agentInput.setText(draft);agentInput.setSelection(agentInput.length());}
        agentInput.setHint(tr(agentBusy()?"Working…":"Tell your Agent..."));
        agentInput.setEnabled(!agentBusy());agentSend.setEnabled(!agentBusy()&&!draft.trim().isEmpty());agentSend.setAlpha(agentSend.isEnabled()?1f:.45f);
        agentComposerAssurance.setVisibility(View.GONE);
    }
    private FrameLayout agentHeaderButton(String glyph,String label,Runnable action){return headerControl(glyph,tr(label),INK,action);}
    private GradientDrawable agentGlass(float radius,boolean focused){
        GradientDrawable glass=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            dark?new int[]{0xff162435,0xff101721}:new int[]{0xffffffff,0xffeff4fc});
        glass.setCornerRadius(dp(radius));glass.setStroke(dp(1),dark?(focused?0xff537eaf:0xff303f52):0xffd3dfef);return glass;
    }
    private LinearLayout agentSuggestion(String icon,String title,int task){
        LinearLayout line=row();float scale=getResources().getConfiguration().fontScale;line.setMinimumHeight(dp(scale>=1.3f?62:54));pad(line,14,8);
        add(line,new Glyph(this,icon,BLUE),dp(25),dp(25));gap(line,12);
        View divider=new View(this);divider.setBackgroundColor(dark?0xff34475e:0xffd7e1ef);add(line,divider,dp(1),dp(24));gap(line,12);
        TextView label=txt(title,15,INK,600);weight(line,label);gap(line,6);add(line,new Glyph(this,"chevron",GRAY),dp(16),dp(16));
        tap(line,WHITE,20,()->{if(!agentForeground||!agentVisible||settingsVisible||agentBusy())return;if(task==-3)openAgentSchedule();else if(task==-1)submitAgentCommand("Check my storage");else{openAgentTask(task,title);startAgentTask(task);}});
        line.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(dark?0x22ffffff:0x160055ff),agentGlass(20,false),null));line.setContentDescription(tr(title));markNavigationRole(line);return line;
    }
    private AgentChatStore.Message latestAgentRequest(){
        if(activeChat!=null)for(int i=activeChat.messages.size()-1;i>=0;i--)if(activeChat.messages.get(i).user)return activeChat.messages.get(i);
        return null;
    }
    private void renderAgentConversation(LinearLayout body){
        int n=activeChat.messages.size();int start=n;
        while(start>0){start--;if(activeChat.messages.get(start).user)break;}
        final int earlierCount=start;
        LinearLayout requestCard=card(),label=row();add(label,new Glyph(this,"sparkles",BLUE),dp(20),dp(20));gap(label,8);weight(label,txt("Current request",12,GRAY,600));add(requestCard,label,-1,-2);space(requestCard,6);
        AgentChatStore.Message request=latestAgentRequest();
        if(request!=null){TextView instruction=txt(request.text,UiPolish.agentInstructionSize(getResources().getConfiguration().fontScale),INK,700);instruction.setTextIsSelectable(true);add(requestCard,instruction,-1,-2);}
        add(body,requestCard,-1,-2);space(body,10);
        LinearLayout current=column();add(requestCard,current,-1,-2);space(current,10);
        LinearLayout task=column();
        for(int i=start;i<n;i++){
            AgentChatStore.Message message=activeChat.messages.get(i);
            if(!message.user){if(task.getChildCount()>0){space(task,12);thinRule(task);space(task,10);}TextView reply=txt(message.text,15,INK,400);reply.setLineSpacing(dp(3),1f);reply.setTextIsSelectable(true);add(task,reply,-1,-2);
                if(i==n-1&&message.action>=0&&message.action<AgentActions.TITLES.length&&!agentBusy()){
                    space(task,12);LinearLayout action=column();action.setBackground(round(BG,14));pad(action,12,12);add(action,txt(AgentActions.TITLES[message.action],15,INK,600),-1,-2);space(action,8);
                    scanButton(action,AgentActions.BUTTONS[message.action],true,()->startAgentTask(message.action));add(task,action,-1,-2);
                }
            }
        }
        agentWorkOrb=null;agentProgressText=null;agentProgressBar=null;
        if(agentPermissionPending||agentDeviceJob!=null||agentScan!=null||agentCloudBusy){
            renderAgentWorkingSurface(current);
        }
        boolean liveResult=agentResultCurrent(agentLiveResult);
        boolean retryAvailable=!agentVerifiedSuccess&&!liveResult&&agentCanRetry()&&latestAgentProposal()<0;
        if(retryAvailable){
            LinearLayout retry=column();retry.setGravity(Gravity.CENTER_HORIZONTAL);
            add(retry,new LivingAgentOrb(this,AgentOrbState.UNAVAILABLE,true),dp(100),dp(100));
            add(retry,centered("Continue with a fresh check",20,INK,700),-1,-2);space(retry,6);
            add(retry,centered("The previous check may have been interrupted. No old selection will be reused.",13,GRAY,400),-1,-2);
            space(retry,12);scanButton(retry,"Retry check",true,this::retryAgentReadOnly);add(current,retry,-1,-2);
        }
        if(liveResult&&!agentBusy()){renderAgentResults(current);}else if(agentVerifiedSuccess&&!agentBusy()){
            LinearLayout receiptCard=column();receiptCard.setGravity(Gravity.CENTER_HORIZONTAL);
            int orb=UiPolish.compactHeight(getResources().getConfiguration().screenHeightDp,getResources().getConfiguration().fontScale)?96:132;
            add(receiptCard,new LivingAgentOrb(this,AgentOrbState.COMPLETE,true),dp(orb),dp(orb));
            add(receiptCard,centered("Task complete · Verified",22,GREEN,700),-1,-2);space(receiptCard,6);
            add(receiptCard,centered("Result confirmed on this device",13,GRAY,400),-1,-2);add(current,receiptCard,-1,-2);space(current,10);
        }
        if(!agentBusy()&&!liveResult&&!agentVerifiedSuccess&&!retryAvailable){
            LinearLayout response=column();response.setGravity(Gravity.CENTER_HORIZONTAL);
            boolean proposal=latestAgentProposal()>=0;
            int size=UiPolish.compactHeight(getResources().getConfiguration().screenHeightDp,getResources().getConfiguration().fontScale)?84:120;
            add(response,new LivingAgentOrb(this,proposal?AgentOrbState.APPROVAL:AgentOrbState.IDLE,true),dp(size),dp(size));
            add(response,centered(proposal?"Suggested action":"Agent response",18,INK,700),-1,-2);
            add(current,response,-1,-2);space(current,10);
        }
        if(task.getChildCount()>0&&!agentBusy()){if(liveResult||retryAvailable)space(current,10);add(current,task,-1,-2);}
        // Earlier requests expand inline without rebuilding the task, hiding the keyboard or resetting scroll.
        if(earlierCount>0){
            final AgentChatStore.Chat chat=activeChat;
            LinearLayout context=column(),historyHost=column();
            TextView toggle=txt("",13,BLUE,600);toggle.setGravity(Gravity.CENTER_VERTICAL);toggle.setMinimumHeight(dp(48));
            Runnable bind=()->{
                String title=tr(agentContextExpanded?"Hide earlier requests":"Earlier requests");toggle.setText(title);toggle.setContentDescription(title);
                historyHost.removeAllViews();historyHost.setVisibility(agentContextExpanded?View.VISIBLE:View.GONE);
                if(agentContextExpanded&&activeChat==chat)for(int i=0;i<Math.min(earlierCount,chat.messages.size());i++){AgentChatStore.Message m=chat.messages.get(i);TextView history=txt(m.text,13,m.user?INK:GRAY,m.user?600:400);history.setTextIsSelectable(true);add(historyHost,history,-1,-2);space(historyHost,9);}
            };
            tap(toggle,BG,12,()->{if(activeChat!=chat)return;agentContextExpanded=!agentContextExpanded;agentScrollContext=agentContextExpanded;bind.run();});add(context,toggle,-1,-2);add(context,historyHost,-1,-2);bind.run();add(body,context,-1,-2);
        }
    }
    /** One living task surface; percentages describe the actual current stage, not the whole job. */
    private void renderAgentWorkingSurface(LinearLayout body){
        android.content.res.Configuration cfg=getResources().getConfiguration();
        boolean compact=UiPolish.compactHeight(cfg.screenHeightDp,cfg.fontScale);
        boolean access=agentPermissionPending,scan=agentScan!=null;
        int state=AgentOrbState.work(access,agentDeviceJob!=null,scan,agentCloudBusy,agentWorkState);
        LinearLayout work=column();work.setGravity(Gravity.CENTER_HORIZONTAL);pad(work,0,compact?6:10);
        agentWorkOrb=new LivingAgentOrb(this,state,true);
        int orb=compact?120:184;add(work,agentWorkOrb,dp(orb),dp(orb));
        TextView status=centered(access?"Waiting for Android access":agentDeviceJob!=null?"Checking your phone":scan?"Analyzing your media":"Understanding your request",compact?20:24,INK,700);
        if(android.os.Build.VERSION.SDK_INT>=28)status.setAccessibilityHeading(true);
        add(work,status,-1,-2);space(work,8);
        agentProgressText=centered(access?"Your task continues after you grant access.":scan?agentStage:"Reading your request",14,GRAY,500);
        agentProgressText.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(work,agentProgressText,-1,-2);
        if(access){
            space(work,12);add(work,centered("Return to Clenova after choosing Android access.",12,GRAY,400),-1,-2);
            space(work,12);scanButton(work,"Cancel",false,this::cancelAgentWork);
        }else{
            space(work,14);agentProgressBar=new android.widget.ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
            agentProgressBar.setProgressTintList(ColorStateList.valueOf(BLUE));agentProgressBar.setIndeterminateTintList(ColorStateList.valueOf(BLUE));
            agentProgressBar.setProgressBackgroundTintList(ColorStateList.valueOf(UiPolish.palette(dark).divider));
            agentProgressBar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            add(work,agentProgressBar,-1,dp(7));bindAgentStage();
            space(work,12);add(work,centered(scan||agentDeviceJob!=null?"Read-only check · Nothing is removed":"No changes without your approval",12,GRAY,400),-1,-2);
            space(work,12);scanButton(work,"Cancel",false,this::cancelAgentWork);
        }
        add(body,work,-1,-2);
    }
    private void bindAgentStage(){
        if(agentDeviceJob!=null&&agentPlanSteps>0){
            if(agentProgressText!=null)agentProgressText.setText(tr("Checking your phone")+" · "+agentPlanDone+" / "+agentPlanSteps);
            if(agentProgressBar!=null){agentProgressBar.setIndeterminate(false);agentProgressBar.setMax(agentPlanSteps);agentProgressBar.setProgress(agentPlanDone);}return;
        }
        if(agentScan==null){if(agentProgressBar!=null)agentProgressBar.setIndeterminate(true);return;}
        int total=Math.max(0,agentProgressTotal),done=Math.max(0,Math.min(agentProgressDone,total));
        if(agentProgressText!=null)agentProgressText.setText(agentStage+(total>0?" · "+done+" / "+total:""));
        if(agentProgressBar!=null){agentProgressBar.setIndeterminate(total<=0);if(total>0){agentProgressBar.setMax(total);agentProgressBar.setProgress(done);}}
    }
    private boolean agentResultCurrent(SmartMediaScan.Result result){
        return result!=null&&result==agentLiveResult&&activeChat!=null&&activeChat.id.equals(agentResultChat)
            &&agentForeground&&agentVisible&&agentResultTask>=0&&agentHasAccess(agentResultTask)&&agentResultAccess==ToolAccess.mediaMask(this)
            &&AgentSessionPolicy.freshReview(agentResultChecked,android.os.SystemClock.elapsedRealtime(),agentResultRevision,AutopilotScheduler.revision(this));
    }
    private boolean ensureAgentReview(SmartMediaScan.Result result){
        if(agentBusy())return false;
        if(agentResultCurrent(result))return true;
        if(result==null||result!=agentLiveResult||activeChat==null||!activeChat.id.equals(agentResultChat)||!agentForeground||!agentVisible)return false;
        rememberAgentRecovery(AgentSessionPolicy.RECOVERY_SCAN,agentResultTask);
        dismissAgentApproval();agentLiveResult=null;agentResultChat="";scanResult=null;
        appendAgent(false,tr("Review expired or changed. Run a fresh check before selecting files."),-1);
        showAgent();return false;
    }
    private boolean agentCategoryScanned(SmartMediaScan.Result result,int category){
        return category==1?result.videosScanned:category==3?result.similarScanned:result.imagesScanned;
    }
    /** Aggregate distinct eligible identities within the requested scope; categories can overlap. */
    private java.util.Map<String,Long> agentCandidateSizes(SmartMediaScan.Result result,int task){
        java.util.Map<String,Long> sizes=new java.util.LinkedHashMap<>();if(result==null)return sizes;
        for(int i=0;i<4;i++)if(AgentActions.allowsMediaCategory(task,i)&&agentCategoryScanned(result,i))for(SmartMediaScan.Item item:result.groups.get(i)){
            if(item==null||item.uri==null||item.protectedItem||item.bytes<=0)continue;String id=item.uri.toString();Long old=sizes.get(id);if(old==null||item.bytes<old)sizes.put(id,item.bytes);
        }return sizes;
    }
    private long agentCandidateBytes(java.util.Map<String,Long> sizes){long bytes=0;for(long size:sizes.values())bytes=AgentDevicePolicy.addNonnegative(bytes,size);return bytes;}
    private String agentContextAnswer(int question,String language){
        SmartMediaScan.Result result=agentLiveResult;
        if(!agentResultCurrent(result)||!AgentIntelligence.freshContext(agentResultChecked,android.os.SystemClock.elapsedRealtime()))return AgentReplyLanguage.contextUnavailable(language);
        boolean covered=false;for(int i=0;i<4;i++)if(AgentActions.allowsMediaCategory(agentResultTask,i)&&agentCategoryScanned(result,i))covered=true;
        if(!covered)return AgentReplyLanguage.contextUnavailable(language);
        String reply=question==AgentIntelligence.CONTEXT_COUNT?AgentReplyLanguage.contextCount(language,agentResultCount):question==AgentIntelligence.CONTEXT_SIZE?AgentReplyLanguage.contextSize(language,scanBytes(agentResultBytes)):AgentReplyLanguage.contextWhy(language);
        return reply+(result.partial||result.limited?AgentReplyLanguage.contextPartial(language):"");
    }
    private void renderAgentResults(LinearLayout body){
        final SmartMediaScan.Result result=agentLiveResult;final int task=agentResultTask;
        LinearLayout card=card();long bytes=agentResultBytes;int count=agentResultCount;boolean covered=false;
        for(int i=0;i<4;i++)if(AgentActions.allowsMediaCategory(task,i)&&agentCategoryScanned(result,i))covered=true;
        android.content.res.Configuration cfg=getResources().getConfiguration();
        boolean compact=UiPolish.compactHeight(cfg.screenHeightDp,cfg.fontScale);
        LinearLayout hero=column();hero.setGravity(Gravity.CENTER_HORIZONTAL);
        int orb=compact?96:132;add(hero,new LivingAgentOrb(this,AgentOrbState.result(covered,count),true),dp(orb),dp(orb));
        TextView state=centered(!covered?"Check incomplete":count==0?"No eligible candidates":task==0?"Cleanup plan · Review required":AgentActions.TITLES[task],20,INK,700);
        if(android.os.Build.VERSION.SDK_INT>=28)state.setAccessibilityHeading(true);
        add(hero,state,-1,-2);space(hero,10);
        add(hero,centered("Candidate file size",12,GRAY,500),-1,-2);space(hero,4);
        add(hero,centered(covered?scanBytes(bytes):"Unavailable",compact?30:36,INK,700),-1,-2);
        if(covered){space(hero,4);add(hero,centered(count+" "+tr("review candidates"),13,GRAY,500),-1,-2);}
        space(hero,8);add(hero,centered(!covered?"Requested category could not be checked":result.partial||result.limited?"Partial scan · Accessible media only":"Accessible media reviewed",12,GRAY,400),-1,-2);
        add(card,hero,-1,-2);space(card,16);
        for(int i=0;i<4;i++){
            final int category=i;if(!AgentActions.allowsMediaCategory(task,i)||!agentCategoryScanned(result,i))continue;
            thinRule(card);LinearLayout line=row();line.setMinimumHeight(dp(53));add(line,new Glyph(this,new String[]{"copy","video","screenshot","images"}[i],BLUE),dp(22),dp(22));gap(line,10);
            if(UiPolish.stackMetric(cfg.screenWidthDp,cfg.fontScale)){LinearLayout metric=column();add(metric,txt(SmartMediaScan.LABELS[i],14,INK,500),-1,-2);space(metric,3);add(metric,txt(scanBytes(result.bytes(i)),12,GRAY,600),-1,-2);weight(line,metric);}else{weight(line,txt(SmartMediaScan.LABELS[i],14,INK,500));add(line,txt(scanBytes(result.bytes(i)),12,GRAY,600),-2,-2);}gap(line,7);
            if(!result.groups.get(i).isEmpty()){add(line,new Glyph(this,"chevron",GRAY),dp(14),dp(14));tap(line,WHITE,10,()->openAgentMediaReview(result,category));}
            add(card,line,-1,-2);
        }
        space(card,10);
        if(count>0){
            if(task==0)scanButton(card,"Review & approve",true,()->openAgentCategoryApproval(result));
            else scanButton(card,task==1?"Review & approve":AgentActions.BUTTONS[task],true,()->openAgentMediaReview(result,AgentActions.mediaCategory(task)));
        }else add(card,txt(covered?"No eligible candidates found in this scan.":"Try again with the required access.",13,GRAY,500),-1,-2);
        space(card,7);add(card,txt("Nothing removed. Trash may still occupy storage.",12,GRAY,500),-1,-2);add(body,card,-1,-2);
    }
    private void rememberAgentResultForFreshCheck(){
        if(agentResultCurrent(agentLiveResult)&&AgentSessionPolicy.recoverable(AgentSessionPolicy.RECOVERY_SCAN,agentResultTask))
            rememberAgentRecovery(AgentSessionPolicy.RECOVERY_SCAN,agentResultTask);
    }
    private void leaveAgentForTool(){rememberAgentResultForFreshCheck();agentNativeChat=activeChat==null?"":activeChat.id;agentLiveResult=null;agentResultChat="";agentVisible=false;agentTaskVisible=false;agentTaskOrigin=true;showClean();}
    private boolean liveNativeAgentSession(){return agentTaskOrigin&&!expireAgentSession()&&activeChat!=null&&AgentIntelligence.sameNativeSession(agentNativeChat,activeChat.id);}
    private void dismissAgentApproval(){if(agentApprovalSheet!=null){AgentSmartSheet sheet=agentApprovalSheet;agentApprovalSheet=null;sheet.dismiss();}}
    private AgentSmartSheet newAgentApproval(String title){
        dismissAgentApproval();android.content.res.Configuration config=getResources().getConfiguration();AgentSmartSheet sheet=new AgentSmartSheet(this,7,tr(title),dark,navigationMotion(),UiPolish.agentExpandedApproval(config.screenHeightDp,config.fontScale),tr("Expand sheet"),tr("Collapse sheet"),tr("Close sheet"));agentApprovalSheet=sheet;
        sheet.setOnDismissListener(d->{if(agentApprovalSheet==sheet)agentApprovalSheet=null;});return sheet;
    }
    private void showAgentApproval(AgentSmartSheet sheet){sheet.show();if(sheet.getWindow()!=null)UiKit.systemBars(sheet.getWindow(),WHITE,dark);}
    private void presentAgentFinalApproval(LinearLayout root,String title,Runnable back){
        if(!agentTaskOrigin){setContentView(root);return;}
        if(!overviewForeground||!liveNativeAgentSession()){showAgent();return;}
        AgentSmartSheet sheet=newAgentApproval(title);if(root.getChildCount()>0)root.removeViewAt(0);root.setPadding(0,0,0,0);root.setBackgroundColor(WHITE);
        sheet.setWorkspace(tr(title),root,()->{dismissAgentApproval();back.run();},false);showAgentApproval(sheet);
    }
    private void openAgentCategoryApproval(SmartMediaScan.Result result){
        if(!ensureAgentReview(result))return;
        AgentSmartSheet sheet=newAgentApproval("Choose what to clean");LinearLayout body=sheet.body();
        add(body,txt("Choose a category to approve. Nothing is selected automatically.",13,GRAY,400),-1,-2);space(body,12);
        for(int i=0;i<4;i++){final int category=i;if(!AgentActions.allowsMediaCategory(agentResultTask,i)||!agentCategoryScanned(result,i)||result.groups.get(i).isEmpty())continue;
            scanButton(body,SmartMediaScan.LABELS[i]+" · "+scanBytes(result.bytes(i)),false,()->{if(agentApprovalSheet==sheet&&ensureAgentReview(result)){dismissAgentApproval();openAgentMediaReview(result,category);}});space(body,8);
        }showAgentApproval(sheet);
    }
    private void openAgentDuplicateApproval(SmartMediaScan.Result result){
        if(!ensureAgentReview(result)||!AgentActions.allowsMediaCategory(agentResultTask,0)||!result.imagesScanned)return;
        if(android.os.Build.VERSION.SDK_INT<30){folderToast("Android 11 or later is required for Trash approval");return;}
        AgentSmartSheet sheet=newAgentApproval("Approve duplicate cleanup");LinearLayout body=sheet.body();
        add(body,txt("Only exact duplicate copies are listed. Choose the files to move to Android Trash; at least one verified copy stays protected.",13,GRAY,400),-1,-2);space(body,10);
        final java.util.Set<String> selected=new java.util.LinkedHashSet<>();final java.util.Map<String,Long> sizes=new java.util.LinkedHashMap<>();
        LinearLayout footer=column();footer.setPadding(0,dp(6),0,0);thinRule(footer);space(footer,6);TextView summary=txt("0 "+tr("selected"),15,INK,600);summary.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);add(footer,summary,-1,-2);space(footer,8);
        TextView approve=centered("Move to Trash",15,Color.WHITE,600);approve.setEnabled(false);approve.setAlpha(.45f);
        Runnable update=()->{long bytes=0;for(String id:selected){Long size=sizes.get(id);if(size!=null)bytes=AgentDevicePolicy.addNonnegative(bytes,size);}summary.setText(selected.size()+" "+tr("selected")+" · "+scanBytes(bytes));approve.setEnabled(!selected.isEmpty());approve.setAlpha(selected.isEmpty()?.45f:1f);};
        int shown=0;for(SmartMediaScan.Item item:result.groups.get(0)){if(shown>=DuplicateApproval.MAX_BATCH)break;if(item.protectedItem||item.uri==null||item.bytes<=0||sizes.containsKey(item.uri.toString()))continue;
            final String id=item.uri.toString();sizes.put(id,item.bytes);shown++;android.widget.CheckBox check=new android.widget.CheckBox(this);check.setText(item.name+" · "+scanBytes(item.bytes));check.setTextColor(INK);check.setButtonTintList(ColorStateList.valueOf(BLUE));check.setMinHeight(dp(48));check.setPadding(dp(4),dp(5),dp(4),dp(5));check.setChecked(false);check.setOnCheckedChangeListener((v,on)->{if(on)selected.add(id);else selected.remove(id);update.run();});add(body,check,-1,-2);
        }
        if(shown<result.groups.get(0).size()){space(body,6);add(body,txt("Showing up to 100 eligible copies. Open the full review to inspect other candidates.",12,GRAY,400),-1,-2);}
        space(body,8);tap(approve,BLUE,UiPolish.BUTTON_RADIUS,()->{
            if(agentApprovalSheet!=sheet||!ensureAgentReview(result)||!AgentIntelligence.approvalBatch(selected.size(),sizes.size(),true,!agentBusy()))return;
            java.util.Set<String> approved=new java.util.HashSet<>(selected);dismissAgentApproval();scanResult=result;leaveAgentForTool();realDupSelected.clear();realDupSelected.addAll(approved);recheckDuplicateTrash();
        });approve.setEnabled(false);approve.setAlpha(.45f);approve.setMinHeight(dp(52));approve.setPadding(dp(10),dp(8),dp(10),dp(8));add(footer,approve,-1,-2);sheet.setBodyFooter(footer);space(body,7);
        scanButton(body,"Full photo review",false,()->{if(agentApprovalSheet!=sheet||!ensureAgentReview(result))return;dismissAgentApproval();scanResult=result;leaveAgentForTool();openRealDuplicates(false);});showAgentApproval(sheet);
    }
    private void openAgentMediaReview(SmartMediaScan.Result result,int category){
        if(!ensureAgentReview(result)||!AgentActions.allowsMediaCategory(agentResultTask,category)||!agentCategoryScanned(result,category)||result.groups.get(category).isEmpty())return;
        if(category==0&&android.os.Build.VERSION.SDK_INT>=30){openAgentDuplicateApproval(result);return;}
        scanResult=result;leaveAgentForTool();if(category==0)openRealDuplicates(false);else if(category==1)openRealVideos(false);else if(category==2)openRealScreenshots(false);else openRealSimilar(false);
    }
    private int latestAgentProposal(){
        if(activeChat==null||activeChat.messages.isEmpty())return -1;
        AgentChatStore.Message last=activeChat.messages.get(activeChat.messages.size()-1);
        return last.user?-1:last.action;
    }
    private void cancelAgentDeviceJob(){
        if(agentDeviceDeadline!=null){agentSessionHandler.removeCallbacks(agentDeviceDeadline);agentDeviceDeadline=null;}
        if(agentDeviceJob!=null){agentDeviceJob.cancel();agentDeviceJob=null;}
        agentPlanDone=0;agentPlanSteps=0;
    }
    private void beginAgentDeviceCheck(int kind,String language){
        if(agentBusy()||activeChat==null)return;
        final AgentDeviceAwareness job=new AgentDeviceAwareness(this,prefs);
        final String chat=activeChat.id;final int accessAtStart=ToolAccess.mediaMask(this);agentDeviceJob=job;rememberAgentRecovery(AgentSessionPolicy.RECOVERY_FACT,kind);showAgent();
        agentDeviceDeadline=()->{if(agentDeviceJob==job){cancelAgentDeviceJob();appendAgent(false,AgentDeviceAwareness.failure(language),-1);if(agentVisible&&agentForeground)showAgent();}};
        agentSessionHandler.postDelayed(agentDeviceDeadline,20000);
        new Thread(()->{
            AgentIntelligence.Reply reply;
            try{reply=job.run(kind,language);}catch(Exception|OutOfMemoryError e){reply=new AgentIntelligence.Reply(AgentDeviceAwareness.failure(language),-1);}
            final AgentIntelligence.Reply result=reply;
            runOnUiThread(()->{
                if(!AgentSessionPolicy.validCallback(chat,activeChat==null?"":activeChat.id,agentDeviceJob==job,agentForeground,isDestroyed()))return;
                cancelAgentDeviceJob();if((kind==AgentDevicePolicy.PHOTOS||kind==AgentDevicePolicy.VIDEOS||kind==AgentDevicePolicy.MEDIA||kind==AgentDevicePolicy.ACCESS)&&accessAtStart!=ToolAccess.mediaMask(this))appendAgent(false,AgentDeviceAwareness.failure(language),-1);else{if(!AgentDeviceAwareness.failure(language).equals(result.text))clearAgentRecovery();appendAgent(false,result.text,result.action);}if(agentVisible)showAgent();
            });
        },"Clenova-agent-device-awareness").start();
    }
    private void beginAgentPlan(int[] steps,String language){
        if(!AgentDevicePolicy.validPlan(steps)||agentBusy()||activeChat==null||!agentVisible||!agentForeground)return;
        final AgentDeviceAwareness job=new AgentDeviceAwareness(this,prefs);
        final String chat=activeChat.id;final int mask=ToolAccess.mediaMask(this);
        agentDeviceJob=job;agentPlanDone=0;agentPlanSteps=steps.length;clearAgentRecovery();showAgent();
        agentDeviceDeadline=()->{if(agentDeviceJob==job){cancelAgentDeviceJob();appendAgent(false,AgentDeviceAwareness.failure(language),-1);if(agentVisible&&agentForeground)showAgent();}};
        agentSessionHandler.postDelayed(agentDeviceDeadline,AgentSessionPolicy.SCAN_TIMEOUT_MS);
        new Thread(()->{
            AgentIntelligence.Reply reply;
            try{reply=job.runPlan(steps,language,protectedFiles,protectedFolders,(done,total)->runOnUiThread(()->{
                if(agentDeviceJob!=job||!agentForeground||isDestroyed()||isFinishing())return;
                agentPlanDone=done;agentPlanSteps=total;bindAgentStage();
            }));}catch(Exception|OutOfMemoryError error){reply=new AgentIntelligence.Reply(AgentDeviceAwareness.failure(language),-1);}
            final AgentIntelligence.Reply result=reply;
            runOnUiThread(()->{
                if(!AgentSessionPolicy.validCallback(chat,activeChat==null?"":activeChat.id,agentDeviceJob==job,agentForeground,isDestroyed()||isFinishing()))return;
                cancelAgentDeviceJob();
                appendAgent(false,mask==ToolAccess.mediaMask(this)?result.text:AgentDeviceAwareness.failure(language),-1);
                if(agentVisible)showAgent();
            });
        },"Clenova-agent-plan").start();
    }
    private void submitAgentCommand(String text){
        if(!agentForeground||!agentVisible||settingsVisible||isFinishing()||isDestroyed())return;
        expireAgentSession();if(agentBusy())return;String request=text.trim();if(request.isEmpty()||request.length()>600)return;
        // Reused task surface does not rebuild the window. Dismiss IME explicitly on a valid submission.
        if(agentInput!=null){
            android.view.inputmethod.InputMethodManager ime=(android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
            if(ime!=null)ime.hideSoftInputFromWindow(agentInput.getWindowToken(),0);
            if(agentRoot!=null){agentRoot.setFocusableInTouchMode(true);agentRoot.requestFocus();}
            agentInput.clearFocus();
        }
        agentDraft="";clearAgentRecovery();
        final String language=prefs.resolvedAgentLanguage();final int contextual=AgentIntelligence.contextQuestion(request);
        SmartSearchPolicy.Query search=SmartSearchPolicy.command(request);
        if(search!=null){
            if(toolsActivityLaunching||!overviewForeground)return;
            boolean fresh=activeChat==null;appendAgent(true,request,-1);agentTransition=fresh;agentVerifiedSuccess=false;agentContextExpanded=false;
            agentLiveResult=null;agentResultChat="";scanResult=null;
            appendAgent(false,tr(search.kind==SmartSearchPolicy.FILES?"Search in selected folders and files.":"Search accessible media by filename and size."),-1);showAgent();
            android.content.Intent intent=search.kind==SmartSearchPolicy.FILES?new android.content.Intent(this,ManageFilesActivity.class).putExtra(ManageFilesActivity.EXTRA_SEARCH,search.text):new android.content.Intent(this,GallerySearchActivity.class).putExtra(GallerySearchActivity.EXTRA_QUERY,search.text).putExtra(GallerySearchActivity.EXTRA_KIND,search.kind);
            toolsActivityLaunching=true;try{startActivity(intent);}catch(RuntimeException e){toolsActivityLaunching=false;appendAgent(false,tr("Tool unavailable"),-1);showAgent();}return;
        }
        if(AgentIntelligence.contextReview(request)){
            boolean retain=agentResultCurrent(agentLiveResult)&&AgentIntelligence.freshContext(agentResultChecked,android.os.SystemClock.elapsedRealtime());
            SmartMediaScan.Result result=retain?agentLiveResult:null;boolean fresh=activeChat==null;agentContextExpanded=false;agentVerifiedSuccess=false;
            appendAgent(true,request,-1);appendAgent(false,retain?AgentReplyLanguage.contextReview(language):AgentReplyLanguage.contextUnavailable(language),-1);agentTransition=fresh;
            if(!retain){agentLiveResult=null;agentResultChat="";scanResult=null;}showAgent();
            if(retain&&agentResultCurrent(result)&&currentAgentCandidates()>0){if(agentResultTask==0)openAgentCategoryApproval(result);else openAgentMediaReview(result,AgentActions.mediaCategory(agentResultTask));}return;
        }
        if(contextual!=AgentIntelligence.CONTEXT_NONE){
            String answer=agentContextAnswer(contextual,language);boolean fresh=activeChat==null;boolean retain=agentResultCurrent(agentLiveResult)&&AgentIntelligence.freshContext(agentResultChecked,android.os.SystemClock.elapsedRealtime());
            agentContextExpanded=false;agentVerifiedSuccess=false;appendAgent(true,request,-1);appendAgent(false,answer,-1);agentTransition=fresh;
            if(!retain){agentLiveResult=null;agentResultChat="";scanResult=null;}showAgent();return;
        }
        agentVerifiedSuccess=false;agentContextExpanded=false;final int previous=latestAgentProposal();
        if(AgentDevicePolicy.looksLikePlan(request)){
            int[] steps=AgentDevicePolicy.plan(request);boolean fresh=activeChat==null;
            appendAgent(true,request,-1);agentTransition=fresh;agentLiveResult=null;agentResultChat="";scanResult=null;
            if(steps!=null)beginAgentPlan(steps,language);
            else{appendAgent(false,AgentReplyLanguage.fallback(language),-1);showAgent();}
            return;
        }
        int deviceKind=AgentDevicePolicy.route(request);
        AgentIntelligence.Reply local=deviceKind==AgentDevicePolicy.NONE?AgentIntelligence.local(request,language,previous):null;
        boolean fresh=activeChat==null;appendAgent(true,request,-1);agentTransition=fresh;agentLiveResult=null;agentResultChat="";scanResult=null;
        if(deviceKind!=AgentDevicePolicy.NONE){beginAgentDeviceCheck(deviceKind,language);return;}
        if(local!=null){
            appendAgent(false,local.text,local.action);
            if(AgentIntelligence.startsMediaScan(request,local.action,previous)||AgentIntelligence.startsNativeTool(request,local.action,previous)){
                prefs.recordAgentPreference(local.action);
                if(AgentActions.isMediaScan(local.action)){if(!agentHasAccess(local.action))showAgent();startAgentTask(local.action);}
                else{showAgent();startAgentTask(local.action);}
            }else showAgent();
            return;
        }
        final boolean cloudAllowed=(getApplicationInfo().flags&android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0&&AgentRelay.validEndpoint(relayEndpoint)&&AgentRelay.validToken(relayToken)&&AgentIntelligence.relayTextAllowed(request);
        final boolean nanoAllowed=AgentHybridPolicy.canTry(NanoAgentBridge.enabled()&&(getApplicationInfo().flags&android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0,request);
        if(cloudAllowed||nanoAllowed){
            agentCloudBusy=true;final int generation=++agentGeneration;final String endpoint=relayEndpoint,token=relayToken;
            final String chat=activeChat.id;final org.json.JSONArray context=new org.json.JSONArray();
            // Never transmit earlier local conversation messages to the optional developer relay.
            showAgent();
            agentRelayDeadline=()->{if(agentCloudBusy&&generation==agentGeneration&&activeChat!=null&&chat.equals(activeChat.id)){agentCloudBusy=false;agentGeneration++;cancelRelayRequest();AgentIntelligence.Reply fallback=AgentIntelligence.offline(request,language,previous);appendAgent(false,fallback.text,fallback.action);if(agentVisible&&agentForeground)showAgent();}};
            agentSessionHandler.postDelayed(agentRelayDeadline,nanoAllowed&&cloudAllowed?47000L:35000L);
            relayWorker.allowCoreThreadTimeOut(true);
            try{relayRequest=relayWorker.submit(()->{
                AgentIntelligence.Reply nano=null;
                if(nanoAllowed)try{nano=NanoAgentBridge.ask(request,language);}catch(InterruptedException stopped){Thread.currentThread().interrupt();return;}catch(Exception|LinkageError|OutOfMemoryError ignored){}
                if(Thread.currentThread().isInterrupted())return;
                AgentRelay.Reply reply=null;
                if(nano==null&&cloudAllowed)try{reply=AgentRelay.ask(endpoint,token,request,context,language);}catch(Exception|OutOfMemoryError ignored){}
                if(Thread.currentThread().isInterrupted())return;
                final AgentIntelligence.Reply localModel=nano;
                final AgentRelay.Reply response=reply;
                runOnUiThread(()->{
                    if(!AgentSessionPolicy.validCallback(chat,activeChat==null?"":activeChat.id,generation==agentGeneration&&agentCloudBusy,agentForeground,isDestroyed()||isFinishing()))return;
                    relayRequest=null;cancelRelayRequest();agentCloudBusy=false;
                    if(localModel!=null&&localModel.action==-1){appendAgent(false,localModel.text,-1);}
                    else if(response==null){AgentIntelligence.Reply fallback=AgentIntelligence.offline(request,language,previous);appendAgent(false,fallback.text,fallback.action);}
                    else if(response.action>=0&&AgentIntelligence.maySuggest(request,response.action,previous)){
                        // Use the local canonical plan, not a model-authored execution claim.
                        appendAgent(false,AgentReplyLanguage.plan(language,response.action),response.action);
                    }else if(response.action>=0){AgentIntelligence.Reply fallback=AgentIntelligence.offline(request,language,previous);appendAgent(false,fallback.text,fallback.action);}
                    else if(AgentIntelligence.cloudAdviceAllowed(response.text)){appendAgent(false,response.text,-1);}
                    else{AgentIntelligence.Reply fallback=AgentIntelligence.offline(request,language,previous);appendAgent(false,fallback.text,fallback.action);}
                    if(agentVisible&&agentForeground)showAgent();
                });
            });}catch(java.util.concurrent.RejectedExecutionException e){agentCloudBusy=false;cancelRelayRequest();AgentIntelligence.Reply fallback=AgentIntelligence.offline(request,language,previous);appendAgent(false,fallback.text,fallback.action);showAgent();}return;
        }
        AgentIntelligence.Reply fallback=AgentIntelligence.offline(request,language,previous);appendAgent(false,fallback.text,fallback.action);showAgent();
    }
    private void openAgentTask(int task,String request){
        if(AgentActions.capability(task)==null||!agentForeground||!agentVisible||settingsVisible||isFinishing()||isDestroyed())return;
        expireAgentSession();if(agentBusy())return;prefs.recordAgentPreference(task);agentDraft="";clearAgentRecovery();agentVerifiedSuccess=false;agentContextExpanded=false;boolean fresh=activeChat==null;appendAgent(true,request,-1);agentLiveResult=null;agentResultChat="";appendAgent(false,AgentReplyLanguage.plan(prefs.resolvedAgentLanguage(),task),task);agentTransition=fresh;
        if(!AgentActions.isMediaScan(task)||!agentHasAccess(task))showAgent();
    }
    private int agentScope(int task){
        AgentActions.Capability c=AgentActions.capability(task);
        if(c==null)return -1;
        switch(c.scope){case PHOTOS:return ToolAccess.PHOTOS;case VIDEOS:return ToolAccess.VIDEOS;case MEDIA:return ToolAccess.MEDIA;default:return -1;}
    }
    private boolean agentHasAccess(int task){int scope=agentScope(task);return scope>=0&&ToolAccess.has(this,scope);}
    private void startAgentTask(int task){
        if(expireAgentSession()){showAgent();return;}
        if(activeChat==null||!AgentActions.canStart(task,latestAgentProposal(),agentForeground,agentVisible,agentBusy(),settingsVisible,isFinishing()||isDestroyed()))return;
        final AgentActions.Capability capability=AgentActions.capability(task);
        if(capability.execution==AgentActions.Execution.PHOTO_COPY||capability.execution==AgentActions.Execution.VIDEO_COPY){
            if(!agentCompressionChat.isEmpty())return;
            // Open the existing copy-only tool; neither a chat reply nor a relay can save or delete a file.
            try{
                agentCompressionChat=activeChat.id;
                startActivityForResult(new android.content.Intent(this,capability.execution==AgentActions.Execution.PHOTO_COPY?PhotoCompressorActivity.class:VideoCompressorActivity.class),REQUEST_AGENT_COMPRESS);
            }catch(RuntimeException e){agentCompressionChat="";folderToast("Compressor unavailable");}
            return;
        }
        if(capability.execution==AgentActions.Execution.MEDIA_SCAN){
            agentScanTask=task;if(agentHasAccess(task)){beginAgentScan(task);return;}
            final int scope=agentScope(task);final String requestedChat=activeChat.id;final AgentChatStore.Message requestedProposal=activeChat.messages.get(activeChat.messages.size()-1);
            privacyDialog().setTitle(tr("Media access needed")).setMessage(tr("Clenova only scans media you allow. Nothing is removed."))
                .setNegativeButton(tr("Cancel"),null).setPositiveButton(tr(ToolAccess.action(this,scope)),(d,w)->{
                    if(expireAgentSession()){showAgent();return;}
                    if(agentBusy()||activeChat==null||activeChat.messages.isEmpty()||activeChat.messages.get(activeChat.messages.size()-1)!=requestedProposal||settingsVisible||isFinishing()||isDestroyed()||!AgentIntelligence.resumesMediaScan(requestedChat,activeChat.id,task,latestAgentProposal(),agentVisible,agentForeground))return;
                    if(agentHasAccess(task)){beginAgentScan(task);return;}
                    rememberAgentRecovery(AgentSessionPolicy.RECOVERY_SCAN,task);agentPermissionPending=true;agentPermissionReady=false;agentPermissionChat=requestedChat;agentScanTask=task;showAgent();
                    if(!ToolAccess.launch(this,scope,REQUEST_AGENT_MEDIA)){clearAgentPermission();appendAgent(false,"Could not open access settings. Retry when ready.",-1);showAgent();}
                }).show();return;
        }
        // Only known native routes can leave Agent. Native review owns all mutation authority.
        switch(capability.execution){
            case PROTECTION:agentTaskVisible=false;agentShortcut=true;agentLiveResult=null;scanResult=null;restoreAgentWindow();openProtection();break;
            case UNUSED_APPS:leaveAgentForTool();openUnusedApps();break;
            case DOWNLOADS:leaveAgentForTool();openDownloads();pickDownloads();break;
            case LARGE_FILES:leaveAgentForTool();openLargeFiles();android.net.Uri saved=new SetupFolderAccess(this).current();if(saved!=null)loadLargeFolder(saved);else chooseLargeFolder();break;
            case CLUTTER:leaveAgentForTool();openClutter();pickDownloads();break;
            default:break;
        }
    }
    private void beginAgentScan(int task){
        if(!AgentActions.isMediaScan(task)||activeChat==null||!AgentActions.canStart(task,latestAgentProposal(),agentForeground,agentVisible,agentBusy(),settingsVisible,isFinishing()||isDestroyed())||!agentHasAccess(task))return;final AgentActions.Capability capability=AgentActions.capability(task);agentLiveResult=null;agentResultChat="";agentStage=tr("Reading media library");agentWorkState=AgentOrbState.SCANNING;agentProgressDone=0;agentProgressTotal=0;
        final int accessAtStart=ToolAccess.mediaMask(this);final String revisionAtStart=AutopilotScheduler.revision(this);
        final SmartMediaScan job=new SmartMediaScan(this,prefs,protectedFiles,protectedFolders);agentScan=job;final String chat=activeChat.id;rememberAgentRecovery(AgentSessionPolicy.RECOVERY_SCAN,task);showAgent();
        agentScanDeadline=()->{if(agentScan==job){cancelAgentScanJob();appendAgent(false,"The scan did not finish in time. Retry to check again; nothing was removed.",-1);if(agentVisible&&agentForeground)showAgent();}};
        agentSessionHandler.postDelayed(agentScanDeadline,AgentSessionPolicy.SCAN_TIMEOUT_MS);
        new Thread(()->{try{final long[] lastProgress={0};final int[] lastStage={-1};SmartMediaScan.Progress callback=(stage,done,total)->{long now=android.os.SystemClock.elapsedRealtime();if(!PreviewWork.progressDue(stage,lastStage[0],done,total,now,lastProgress[0]))return;lastProgress[0]=now;lastStage[0]=stage;runOnUiThread(()->{if(agentScan!=job||isDestroyed()||!agentForeground)return;agentWorkState=AgentOrbState.scanStage(stage);if(agentWorkOrb!=null)agentWorkOrb.setState(agentWorkState);agentStage=tr(stage>=0&&stage<4?new String[]{"Reading media library","Checking exact duplicates","Classifying media","Comparing similar photos"}[stage]:"Checking your phone");agentProgressDone=Math.max(0,done);agentProgressTotal=Math.max(0,total);bindAgentStage();});};
            SmartMediaScan.Result result;
            switch(capability.scan){
                case VIDEOS:result=job.runVideos(callback);break;
                case ALL:result=job.run(callback);break;
                case EXACT_AND_SCREENSHOTS:result=job.runExactAndScreenshots(callback);break;
                case PHOTOS:result=job.runPhotos(callback);break;
                default:throw new IllegalStateException("Invalid Agent scan");
            }
            final java.util.Map<String,Long> sizes=agentCandidateSizes(result,task);final int candidateCount=sizes.size();final long candidateBytes=agentCandidateBytes(sizes);
            runOnUiThread(()->{if(!AgentSessionPolicy.validCallback(chat,activeChat==null?"":activeChat.id,agentScan==job,agentForeground,isDestroyed()))return;cancelAgentScanJob();if(accessAtStart!=ToolAccess.mediaMask(this)||!agentHasAccess(task)||!revisionAtStart.equals(AutopilotScheduler.revision(this))){appendAgent(false,"Media access or cleanup settings changed. No results are available.",-1);showAgent();return;}clearAgentRecovery();agentLiveResult=result;agentResultChat=chat;agentResultTask=task;agentResultAccess=accessAtStart;agentResultRevision=revisionAtStart;agentResultChecked=android.os.SystemClock.elapsedRealtime();agentResultCount=candidateCount;agentResultBytes=candidateBytes;scanResult=result;if(result.imagesScanned||result.videosScanned)recordHistory(null,"agent_scan","Agent scan finished",(result.partial||result.limited?"Partial coverage · ":"")+"Accessible media checked. No files removed.",0,result.examined,false);appendAgent(false,AgentReplyLanguage.scan(prefs.resolvedAgentLanguage(),result.examined,result.partial||result.limited),-1);showAgent();});
        }catch(Exception|OutOfMemoryError ex){runOnUiThread(()->{if(agentScan!=job||isDestroyed())return;cancelAgentScanJob();appendAgent(false,"Analysis could not finish. No files were removed.",-1);showAgent();});}},"Clenova-agent-scan").start();
    }
    private void cancelAgentWork(){if(!agentForeground||isDestroyed()||isFinishing())return;clearAgentRecovery();if(agentPermissionPending){clearAgentPermission();appendAgent(false,tr("Access request cancelled. No files were scanned."),-1);}if(agentDeviceJob!=null){cancelAgentDeviceJob();appendAgent(false,"Device check cancelled. Nothing was changed.",-1);}if(agentScan!=null){cancelAgentScanJob();appendAgent(false,"Analysis cancelled. Nothing was removed.",-1);}if(agentCloudBusy){agentCloudBusy=false;agentGeneration++;cancelRelayRequest();appendAgent(false,"Request cancelled.",-1);}if(agentVisible&&!isDestroyed())showAgent();}
    private void newAgentChat(){if(agentBusy()){folderToast("Cancel the current task first");return;}clearAgentSession();agentTransition=true;showAgent();}
    private int currentAgentCandidates(){
        SmartMediaScan.Result result=agentLiveResult;if(!agentResultCurrent(result))return 0;
        return agentResultCount;
    }
    private String agentControlStatus(){
        int status=AgentControlPolicy.task(agentPermissionPending,agentBusy(),currentAgentCandidates(),latestAgentProposal()>=0,agentVerifiedSuccess,activeChat!=null);
        return new String[]{"Ready for you","Working on your phone","Waiting for access","Review available","Action suggested","Task complete","Request available"}[status];
    }
    private void openAgentSchedule(){
        if(agentBusy()||!agentVisible)return;restoreAgentWindow();agentShortcut=true;agentPreferencesFromHome=false;openAgentPreferences();
    }
    private void showAgentDecisions(){
        if(isDestroyed()||isFinishing()||!agentVisible||!agentForeground||settingsVisible||agentBusy())return;
        if(agentDecisionsSheet!=null)agentDecisionsSheet.dismiss();
        final AgentSmartSheet sheet=new AgentSmartSheet(this,7,tr("Pending decisions"),dark,navigationMotion(),false,tr("Expand sheet"),tr("Collapse sheet"),tr("Close sheet"));agentDecisionsSheet=sheet;
        sheet.setOnDismissListener(d->{if(agentDecisionsSheet==sheet)agentDecisionsSheet=null;});
        LinearLayout body=sheet.body();int candidates=currentAgentCandidates();boolean proposal=latestAgentProposal()>=0;
        if(candidates>0||proposal){
            LinearLayout current=card();add(current,txt(candidates>0?"Current review":"Suggested action",16,INK,700),-1,-2);space(current,6);
            add(current,txt(candidates>0?candidates+" "+tr("review candidates"):tr(AgentActions.TITLES[latestAgentProposal()]),13,GRAY,500),-1,-2);space(current,8);
            scanButton(current,"Return to task",true,()->{sheet.dismiss();showAgent();});add(body,current,-1,-2);space(body,10);
        }
        final AutopilotScheduler.Evidence evidence=AutopilotScheduler.evidence(this,prefs);
        if(evidence!=null&&evidence.count>0){
            LinearLayout auto=card();add(auto,txt("Autopilot findings",16,INK,700),-1,-2);space(auto,5);
            add(auto,txt(evidence.count+" "+tr("category candidates"),23,INK,700),-1,-2);space(auto,5);
            add(auto,txt(AutopilotScheduler.breakdown(this,prefs),12,GRAY,400),-1,-2);space(auto,5);
            add(auto,txt("Background findings are not an approved cleanup plan. A fresh check is required.",12,GRAY,400),-1,-2);space(auto,10);
            scanButton(auto,"Check findings",true,()->{
                if(agentBusy()||!agentVisible||agentDecisionsSheet!=sheet)return;
                AutopilotScheduler.Evidence fresh=AutopilotScheduler.evidence(this,prefs);
                if(!AutopilotScheduler.sameFinding(evidence,fresh)||fresh.count<=0||fresh.recommendedTask()<0){sheet.dismiss();folderToast("Findings changed. Check again.");return;}
                Runnable start=()->{AutopilotScheduler.Evidence latest=AutopilotScheduler.evidence(this,prefs);if(agentBusy()||!agentVisible||!agentForeground||agentDecisionsSheet!=sheet||!AutopilotScheduler.sameFinding(evidence,latest)||latest.recommendedTask()<0){sheet.dismiss();folderToast("Findings changed. Check again.");return;}int task=latest.recommendedTask();sheet.dismiss();openAgentTask(task,"Check Autopilot findings");startAgentTask(task);};
                if(currentAgentCandidates()>0||latestAgentProposal()>=0)privacyDialog().setTitle(tr("Start a new task?")).setMessage(tr("The current review will be replaced. Nothing will be removed.")).setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Continue"),(d,w)->start.run()).show();else start.run();
            });add(body,auto,-1,-2);
        }else if(candidates==0&&!proposal){add(body,centered("No pending decisions",19,INK,700),-1,-2);space(body,8);add(body,centered("Your next review will appear here when available.",13,GRAY,400),-1,-2);}
        space(body,12);add(body,txt("Nothing is removed without your approval.",12,GREEN,500),-1,-2);sheet.show();if(sheet.getWindow()!=null)UiKit.systemBars(sheet.getWindow(),WHITE,dark);
    }
    private void showAgentDrawer(){
        if(isFinishing()||isDestroyed()||!agentVisible||settingsVisible)return;
        if(agentDrawer!=null){agentDrawer.dismiss();return;}
        if(agentInput!=null){android.view.inputmethod.InputMethodManager ime=(android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);if(ime!=null)ime.hideSoftInputFromWindow(agentInput.getWindowToken(),0);}
        final android.app.Dialog dialog=new android.app.Dialog(this);agentDrawer=dialog;dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root=column();root.setBackgroundColor(BG);root.setPadding(dp(14),dp(8),dp(14),dp(10));
        LinearLayout header=row();add(header,new LivingAgentOrb(this,AgentOrbState.work(agentPermissionPending,agentDeviceJob!=null,agentScan!=null,agentCloudBusy,agentWorkState),false),dp(48),dp(48));gap(header,8);
        LinearLayout heading=column();add(heading,txt("Your Agent",20,INK,700),-1,-2);space(heading,3);add(heading,txt("Control center",12,GRAY,500),-1,-2);weight(header,heading);
        add(header,agentHeaderButton("close","Close",dialog::dismiss),dp(48),dp(48));add(root,header,-1,-2);space(root,8);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout layout=column();scroll.addView(layout,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        LinearLayout status=card();add(status,txt("Current task",11,GRAY,600),-1,-2);space(status,5);add(status,txt(agentControlStatus(),16,INK,700),-1,-2);
        if(activeChat!=null){for(int i=activeChat.messages.size()-1;i>=0;i--){AgentChatStore.Message m=activeChat.messages.get(i);if(m.user){TextView request=txt(m.text,12,GRAY,400);request.setMaxLines(2);request.setEllipsize(android.text.TextUtils.TruncateAt.END);space(status,4);add(status,request,-1,-2);break;}}}
        if(agentBusy()){space(status,7);scanButton(status,"Cancel",false,()->{dialog.dismiss();cancelAgentWork();});}else{tap(status,WHITE,14,dialog::dismiss);status.setContentDescription(tr("Current task"));}
        add(layout,status,-1,-2);space(layout,8);
        LinearLayout auto=card();LinearLayout autoHeader=row();add(autoHeader,new Glyph(this,"bolt",BLUE),dp(22),dp(22));gap(autoHeader,7);weight(autoHeader,txt("Autopilot",16,INK,700));
        TextView autoMode=txt("",12,GRAY,600);add(autoHeader,autoMode,-2,-2);add(auto,autoHeader,-1,-2);space(auto,7);TextView autoDetail=txt("",12,GRAY,400);add(auto,autoDetail,-1,-2);space(auto,4);TextView autoLast=txt("",11,GRAY,400);add(auto,autoLast,-1,-2);
        Runnable refresh=()->{boolean enabled=prefs.autopilot(),scheduled=AutopilotScheduler.scheduled(this);int wanted=AutopilotScheduler.requested(prefs),eligible=AutopilotScheduler.eligible(this,prefs);int mode=AgentControlPolicy.schedule(enabled,scheduled,wanted,eligible);
            autoMode.setText(tr(new String[]{"Paused","Active","Access needed","Not scheduled","No categories"}[mode]));autoMode.setTextColor(mode==1?GREEN:GRAY);
            autoDetail.setText(tr(scanLabel(prefs.scanDays()))+" · "+tr(mode==1?"When charging":"Check settings"));AutopilotScheduler.Evidence e=AutopilotScheduler.evidence(this,prefs);
            autoLast.setText(e==null?tr("No current background findings"):e.count+" "+tr("review candidates")+(e.partial?" · "+tr("Partial check"):""));};
        refresh.run();tap(auto,WHITE,14,()->{if(agentBusy()){folderToast("Cancel the current task first");return;}dialog.dismiss();openAgentSchedule();});auto.setContentDescription(tr("Autopilot"));markNavigationRole(auto);add(layout,auto,-1,-2);space(layout,10);
        LinearLayout newTask=agentDrawerRow("plus","New task",true,false,()->{dialog.dismiss();newAgentChat();});newTask.setContentDescription(tr("New conversation"));add(layout,newTask,-1,-2);space(layout,12);
        add(layout,txt("WORKSPACE",11,GRAY,600),-1,-2);space(layout,5);
        add(layout,agentDrawerRow("storage_drive","Phone overview",false,false,()->{dialog.dismiss();showHome();}),-1,-2);space(layout,5);
        add(layout,agentDrawerRow("shield","Pending decisions",false,false,()->{dialog.dismiss();showAgentDecisions();}),-1,-2);space(layout,5);
        add(layout,agentDrawerRow("history","Activity history",false,false,()->{dialog.dismiss();restoreAgentWindow();agentShortcut=true;historyFilter=0;historyScrollY=0;openHistory();}),-1,-2);space(layout,5);
        add(layout,agentDrawerRow("clock","Scheduled tasks",false,false,()->{dialog.dismiss();openAgentSchedule();}),-1,-2);space(layout,5);
        add(layout,agentDrawerRow("shield","Agent access",false,false,()->{dialog.dismiss();openAgentSettings();openAgentSmartSheet(3,false);}),-1,-2);space(layout,5);
        add(layout,agentDrawerRow("settings","Agent settings",false,false,()->{dialog.dismiss();openAgentSettings();}),-1,-2);space(layout,10);
        add(layout,agentDrawerRow("trash","Clear conversation",false,true,()->{
            dialog.dismiss();if(activeChat==null){folderToast("No conversation to clear");return;}
            privacyDialog().setTitle(tr("Clear conversation?")).setMessage(tr("This clears your current chat on this device. Your activity history is kept.")).setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Clear"),(d,w)->{if(!agentBusy()){clearAgentSession();agentTransition=true;showAgent();}}).show();
        }),-1,-2);space(layout,8);
        LinearLayout privacy=column();privacy.setBackground(round(PALE,14));pad(privacy,11,10);add(privacy,txt("Temporary conversation",12,BLUE,600),-1,-2);space(privacy,4);add(privacy,txt("Expires after 24 hours of inactivity.",11,GRAY,400),-1,-2);space(privacy,3);add(privacy,txt("Connected AI requests may be processed online.",11,GRAY,400),-1,-2);add(layout,privacy,-1,-2);
        android.content.SharedPreferences store=AutopilotScheduler.state(this);android.content.SharedPreferences.OnSharedPreferenceChangeListener listener=(sp,key)->root.post(()->{if(agentDrawer==dialog&&root.isAttachedToWindow())refresh.run();});
        dialog.setContentView(root);dialog.setCanceledOnTouchOutside(true);dialog.setOnDismissListener(v->{store.unregisterOnSharedPreferenceChangeListener(listener);root.animate().cancel();if(agentDrawer==dialog)agentDrawer=null;});
        Window window=dialog.getWindow();
        if(window!=null){window.setBackgroundDrawableResource(android.R.color.transparent);window.setGravity(Gravity.START|Gravity.TOP);window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);window.setDimAmount(.32f);window.setWindowAnimations(0);window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);}
        dialog.show();store.registerOnSharedPreferenceChangeListener(listener);
        int width=Math.min(dp(380),Math.round(getResources().getDisplayMetrics().widthPixels*.90f));
        if(window!=null){window.setLayout(width,-1);UiKit.systemBars(window,BG,dark);}
        if(navigationMotion()){root.setTranslationX(getResources().getConfiguration().getLayoutDirection()==View.LAYOUT_DIRECTION_RTL?width:-width);root.animate().translationX(0).setDuration(220).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();}
    }
    private LinearLayout agentDrawerRow(String icon,String title,boolean primary,boolean destructive,Runnable action){
        LinearLayout line=row();line.setMinimumHeight(dp(primary?50:48));line.setPadding(dp(10),dp(5),dp(10),dp(5));int tint=primary?Color.WHITE:destructive?UiPolish.palette(dark).danger:BLUE;
        FrameLayout mark=new FrameLayout(this);if(!primary&&!destructive)mark.setBackground(round(PALE,9));
        mark.addView(new Glyph(this,icon,tint),new FrameLayout.LayoutParams(dp(20),dp(20),Gravity.CENTER));add(line,mark,dp(32),dp(32));gap(line,9);
        weight(line,txt(title,14,primary?Color.WHITE:destructive?tint:INK,primary?600:500));if(!primary&&!destructive){gap(line,4);add(line,new Glyph(this,"chevron",GRAY),dp(14),dp(14));}
        tap(line,primary?UiPolish.CTA_BLUE:WHITE,12,()->{if(agentBusy()){folderToast("Cancel the current task first");return;}action.run();});line.setContentDescription(tr(title));markNavigationRole(line);return line;
    }
    private void configureAgentRelay(){
        if((getApplicationInfo().flags&android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)==0)return;
        LinearLayout body=column();pad(body,18,12);add(body,txt("Private developer test only. Only your current eligible typed request is sent to your HTTPS relay and Groq. Previous conversation messages stay on this device. No photos, file lists or scan results are sent automatically. Do not enter sensitive information. Connection is cleared when the app restarts.",13,GRAY,400),-1,-2);space(body,10);
        android.widget.EditText endpoint=new android.widget.EditText(this);endpoint.setSingleLine();endpoint.setHint("https://your-relay.example/agent");endpoint.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);add(body,endpoint,-1,-2);
        android.widget.EditText token=new android.widget.EditText(this);token.setSingleLine();token.setHint("Private relay token (not Groq API key)");token.setSaveEnabled(false);token.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);token.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);token.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);add(body,token,-1,-2);
        privacyDialog().setTitle("Connect AI").setView(body).setNegativeButton(tr("Cancel"),null).setPositiveButton("Connect & consent",(d,w)->{String url=endpoint.getText().toString().trim(),secret=token.getText().toString().trim();if(!AgentRelay.validEndpoint(url)||!AgentRelay.validToken(secret)){folderToast("Valid HTTPS endpoint and private token required");return;}relayEndpoint=url;relayToken=secret;folderToast("AI relay configured. Connection checked on next request.");}).show();
    }
    private void leaveAgentTool(){if(manualUnused){if(unusedUninstallPending||verifyingCleanup)return;if(manualUninstallActive)stopManualUninstall();else showTools();return;}if(manualLargeFiles){if(downloadsBusy){if(downloadsSignal!=null)downloadsSignal.cancel();return;}showTools();return;}if(agentTaskOrigin)showAgent();else showClean();}

    private void showClean(){
        toolsVisible=false;toolsScroll=null;toolsScrollY=0;
        agentVisible=false;agentTaskVisible=false;agentShortcut=false;restoreAgentWindow();
        unusedVisible=false;unusedReview=false;unusedExternal=false;unusedGeneration++;if(unusedSignal!=null){unusedSignal.cancel();unusedSignal=null;}unusedResult=null;unusedSelected.clear();unusedKeep.clear();if(unusedSheet!=null)unusedSheet.dismiss();
        downloadsVisible=false;downloadsReview=false;downloadsGeneration++;if(downloadsSignal!=null){downloadsSignal.cancel();downloadsSignal=null;}if(!downloadsBusy){downloadItems.clear();downloadSelected.clear();downloadKeep.clear();}
        realShotVisible=false;realShotReview=false;realShotPreview=false;shotAfterScan=false;shotSelected.clear();shotKeep.clear();
        stopRealVideo();realVideoVisible=false;realVideoReview=false;realVideoPreview=false;videoAfterScan=false;realVideoSelected.clear();realVideoKeep.clear();
        realSimilarVisible=false;realSimilarReview=false;similarAfterScan=false;realSimilarSelected.clear();realSimilarKeep.clear();
        realDupVisible=false;realDupReview=false;dupAfterScan=false;realDupSelected.clear();nextThumbGeneration();dupCache.evictAll();
        scanVisible=false;scanReviewVisible=false;cleanVisible=true;settingsVisible=false;storageVisible=false;
        aboutVisible=false;policyVisible=false;termsVisible=false;feedbackVisible=false;helpVisible=false;
        permissionsVisible=false;privacyVisible=false;historyVisible=false;agentPrefsVisible=false;protectionVisible=false;foldersVisible=false;filesVisible=false;
        setContentView(cleanScreen());
        final ScrollView scroll=cleanScroll;if(scroll!=null)scroll.post(()->scroll.scrollTo(0,cleanScrollY));
    }
    // Phase 38: landing interface only. No utility actions or permissions are requested.
    private void showTools(){
        if(agentBusy()||unusedUninstallPending||verifyingCleanup||dupTrashPending||downloadsBusy||downloadsPicking)return;
        pendingManualPosition=null;applyingManualPosition=null;markManualDetail(0,"",0,false);
        if(runningScan!=null){runningScan.cancel();runningScan=null;}
        dismissDuplicateSheet();duplicateSessionKeep.clear();homeCleanupSummary=null;
        clearFluid();
        manualUnused=false;manualUninstallActive=false;manualUninstallQueue.clear();unusedVisible=false;unusedReview=false;unusedExternal=false;unusedGeneration++;if(unusedSignal!=null){unusedSignal.cancel();unusedSignal=null;}unusedResult=null;unusedSelected.clear();unusedKeep.clear();if(unusedSheet!=null)unusedSheet.dismiss();
        manualLargeFiles=false;manualManageFiles=false;manualLargeScanned=false;manualLargePartial=false;manualLargeFolder=null;downloadsVisible=false;downloadsReview=false;downloadsGeneration++;if(downloadsSignal!=null&&!downloadsBusy){downloadsSignal.cancel();downloadsSignal=null;}downloadItems.clear();downloadSelected.clear();downloadKeep.clear();
        manualDuplicates=false;manualSimilar=false;manualVideos=false;manualShots=false;realShotVisible=false;realShotReview=false;realShotPreview=false;shotSelected.clear();shotKeep.clear();stopRealVideo();realVideoVisible=false;realVideoReview=false;realVideoPreview=false;realVideoSelected.clear();realVideoKeep.clear();realDupVisible=false;realDupReview=false;realDupSelected.clear();realSimilarVisible=false;realSimilarReview=false;realSimilarSelected.clear();realSimilarKeep.clear();nextThumbGeneration();
        homeReviewOrigin=false;
        restoreAgentWindow();
        agentVisible=false;agentTaskVisible=false;agentTaskOrigin=false;agentShortcut=false;
        cleanVisible=false;cleanScroll=null;cleanScrollY=0;
        scanResult=null;scanVisible=false;scanReviewVisible=false;
        settingsVisible=false;storageVisible=false;completionVisible=false;
        aboutVisible=false;policyVisible=false;termsVisible=false;feedbackVisible=false;helpVisible=false;
        permissionsVisible=false;privacyVisible=false;historyVisible=false;agentPrefsVisible=false;
        protectionVisible=false;foldersVisible=false;filesVisible=false;
        toolsVisible=true;
        setContentView(toolsScreen());
        final ScrollView scroll=toolsScroll;
        if(scroll!=null)scroll.post(()->scroll.scrollTo(0,toolsScrollY));
    }
    private LinearLayout toolsScreen(){
        LinearLayout root=column();root.setBackgroundColor(BG);
        root.setPadding(dp(UiKit.gutter(this)),v(8),dp(UiKit.gutter(this)),v(8));
        LinearLayout top=row();top.setMinimumHeight(dp(48));weight(top,txt("Tools",UiPolish.TITLE_SP,INK,700));
        add(top,headerControl("settings",tr("Settings"),INK,this::openSettings),dp(48),dp(48));add(root,top,-1,-2);space(root,6);
        ScrollView scroll=new ScrollView(this);toolsScroll=scroll;scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body=column();body.setPadding(0,dp(4),0,dp(10));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        add(body,txt("Clean",UiPolish.SECTION_SP,INK,700),-1,-2);space(body,8);
        String[][] clean={{"copy","Duplicates","Find exact copies"},{"images","Similar photos","Review look-alike photos"},{"video","Large videos","Find videos taking the most space"},{"screenshot","Screenshots","Review saved captures"},{"document","Large files","Find heavy files in a folder"},{"apps","Unused apps","Review rarely opened apps"}};
        int[] cleanTones={0,1,0,2,3,4};
        int columns=UiPolish.toolColumns(getResources().getConfiguration().screenWidthDp,getResources().getConfiguration().fontScale);
        for(int i=0;i<clean.length;i+=columns){
            if(i>0)space(body,8);LinearLayout line=row();line.setGravity(Gravity.TOP);
            for(int j=0;j<columns;j++){
                if(j>0)gap(line,UiPolish.TOOL_GRID_GAP);int n=i+j;
                if(n>=clean.length){line.addView(new View(this),new LinearLayout.LayoutParams(0,1,1f));continue;}
                final int category=n;LinearLayout tile=column();tile.setPadding(dp(13),dp(12),dp(13),dp(12));tile.setMinimumHeight(dp(98));
                LinearLayout head=row();add(head,toolsBadge(clean[n][0],cleanTones[n],42),dp(42),dp(42));head.addView(new View(this),new LinearLayout.LayoutParams(0,1,1f));add(head,new Glyph(this,"chevron",GRAY),dp(16),dp(16));add(tile,head,-1,-2);space(tile,9);
                add(tile,txt(clean[n][1],14,INK,600),-1,-2);space(tile,3);add(tile,txt(clean[n][2],12,GRAY,400),-1,-2);styleToolsAction(tile,clean[n][1],()->openExistingCleanTool(category));
                // A wrap-content row in a ScrollView must not ask weighted children to match its unresolved height.
                line.addView(tile,new LinearLayout.LayoutParams(0,android.view.ViewGroup.LayoutParams.WRAP_CONTENT,1f));
            }add(body,line,-1,-2);
        }
        space(body,17);add(body,txt("Optimize",UiPolish.SECTION_SP,INK,700),-1,-2);space(body,8);
        String[][] optimize={{"tool_swipe","Swipe photos","Keep what matters"},{"images","Photo compressor","Smaller photos, more space"},{"compress","Video compressor","Make a smaller video copy"}};
        int[] optimizeTones={2,1,0};
        Runnable[] routes={
            ()->launchToolsActivity(SwipePhotosActivity.class),
            ()->launchToolsActivity(PhotoCompressorActivity.class),
            ()->launchToolsActivity(VideoCompressorActivity.class)};
        for(int i=0;i<optimize.length;i++){
            if(i>0)space(body,8);LinearLayout tile=row();tile.setPadding(dp(12),dp(12),dp(12),dp(12));tile.setMinimumHeight(dp(74));
            add(tile,toolsBadge(optimize[i][0],optimizeTones[i],44),dp(44),dp(44));gap(tile,12);
            LinearLayout copy=column();add(copy,txt(optimize[i][1],14,INK,600),-1,-2);space(copy,4);add(copy,txt(optimize[i][2],12,GRAY,400),-1,-2);weight(tile,copy);gap(tile,8);
            add(tile,new Glyph(this,"chevron",GRAY),dp(17),dp(17));styleToolsAction(tile,optimize[i][1],routes[i]);add(body,tile,-1,-2);
        }
        space(body,17);add(body,txt("Browse",UiPolish.SECTION_SP,INK,700),-1,-2);space(body,8);
        LinearLayout files=row();files.setPadding(dp(12),dp(12),dp(12),dp(12));files.setMinimumHeight(dp(74));
        add(files,toolsBadge("folder",4,44),dp(44),dp(44));gap(files,12);
        LinearLayout fileCopy=column();add(fileCopy,txt("Manage files",14,INK,600),-1,-2);space(fileCopy,4);
        add(fileCopy,txt("Browse folders and files",12,GRAY,400),-1,-2);weight(files,fileCopy);gap(files,8);
        add(files,new Glyph(this,"chevron",GRAY),dp(17),dp(17));styleToolsAction(files,"Manage files",()->launchToolsActivity(ManageFilesActivity.class));add(body,files,-1,-2);
        space(body,8);LinearLayout gallery=row();gallery.setPadding(dp(12),dp(12),dp(12),dp(12));gallery.setMinimumHeight(dp(74));add(gallery,toolsBadge("images",0,44),dp(44),dp(44));gap(gallery,12);LinearLayout galleryCopy=column();add(galleryCopy,txt("Smart gallery",14,INK,600),-1,-2);space(galleryCopy,4);add(galleryCopy,txt("Search accessible media by filename and size.",12,GRAY,400),-1,-2);weight(gallery,galleryCopy);add(gallery,new Glyph(this,"chevron",GRAY),dp(17),dp(17));styleToolsAction(gallery,"Smart gallery",()->launchToolsActivity(GallerySearchActivity.class));add(body,gallery,-1,-2);
        space(root,6);add(root,navigation(),-1,navHeight());return root;
    }
    private FrameLayout toolsBadge(String glyph,int tone,int size){
        FrameLayout badge=new FrameLayout(this);badge.setBackground(round(UiPolish.toolTint(dark,tone),12));
        badge.addView(new Glyph(this,glyph,UiPolish.toolInk(dark,tone)),new FrameLayout.LayoutParams(dp(24),dp(24),Gravity.CENTER));return badge;
    }
    private void styleToolsAction(View tile,String label,Runnable action){
        tap(tile,WHITE,UiPolish.CARD_RADIUS,action);tile.setContentDescription(tr(label));markNavigationRole(tile);
        // Native ripple plus a brief press scale; no delayed action, respects reduced motion.
        if(navigationMotion()){
            android.animation.StateListAnimator states=new android.animation.StateListAnimator();
            states.addState(new int[]{android.R.attr.state_pressed,android.R.attr.state_enabled},toolsScale(tile,.98f,90));
            states.addState(new int[]{},toolsScale(tile,1f,UiPolish.FAST_MOTION_MS));tile.setStateListAnimator(states);
        }
    }
    private android.animation.AnimatorSet toolsScale(View tile,float scale,long duration){
        android.animation.AnimatorSet animation=new android.animation.AnimatorSet();
        animation.playTogether(android.animation.ObjectAnimator.ofFloat(tile,"scaleX",scale),android.animation.ObjectAnimator.ofFloat(tile,"scaleY",scale));animation.setDuration(duration);return animation;
    }
    private boolean toolsActivityLaunching;
    private void launchToolsActivity(Class<? extends android.app.Activity> target){
        if(toolsActivityLaunching||!overviewForeground||isFinishing()||isDestroyed()||requestingScan||runningScan!=null||downloadsBusy||unusedUninstallPending||dupTrashPending||verifyingCleanup)return;
        if(toolsScroll!=null)toolsScrollY=toolsScroll.getScrollY();
        toolsActivityLaunching=true;
        try{startActivity(new android.content.Intent(this,target));}catch(android.content.ActivityNotFoundException|SecurityException e){toolsActivityLaunching=false;folderToast("Tool unavailable");}
    }
    // Landing-only phase: retain the working legacy cleanup entry and existing feature internals.
    private void openExistingCleanTool(int category){
        if(requestingScan||runningScan!=null||downloadsBusy||unusedUninstallPending||dupTrashPending||verifyingCleanup)return;
        if(category==0){if(toolsScroll!=null)toolsScrollY=toolsScroll.getScrollY();manualDuplicates=true;duplicateSessionKeep.clear();scanResult=null;openRealDuplicates(false);return;}
        if(category==1){if(toolsScroll!=null)toolsScrollY=toolsScroll.getScrollY();manualSimilar=true;scanResult=null;openRealSimilar(false);return;}
        if(category==2){if(toolsScroll!=null)toolsScrollY=toolsScroll.getScrollY();manualVideos=true;scanResult=null;openRealVideos(false);return;}
        if(category==3){if(toolsScroll!=null)toolsScrollY=toolsScroll.getScrollY();manualShots=true;scanResult=null;openRealScreenshots(false);return;}
        if(category==4){if(toolsScroll!=null)toolsScrollY=toolsScroll.getScrollY();manualLargeFiles=true;openLargeFiles();return;}
        if(category==5){if(toolsScroll!=null)toolsScrollY=toolsScroll.getScrollY();manualUnused=true;openUnusedApps();return;}
        int previousScroll=toolsScroll==null?toolsScrollY:toolsScroll.getScrollY();showClean();toolsScrollY=previousScroll;
        switch(category){
            case 0:manualDuplicates=true;openRealDuplicates(false);break;
            case 1:manualSimilar=true;openRealSimilar(false);break;
            case 2:manualVideos=true;openRealVideos(false);break;
            case 3:manualShots=true;openRealScreenshots(false);break;
            case 4:manualLargeFiles=true;openLargeFiles();break;
            case 5:manualUnused=true;openUnusedApps();break;
            case 6:manualLargeFiles=true;manualManageFiles=true;openFileManager(true,false);break;
            default:break;
        }
    }

    private LinearLayout cleanScreen(){
        LinearLayout root=column();root.setBackgroundColor(BG);root.setPadding(dp(UiKit.gutter(this)),v(12),dp(UiKit.gutter(this)),v(10));
        LinearLayout header=row();LinearLayout heading=column();add(heading,txt("Clean",29,INK,700),-1,-2);space(heading,4);
        add(heading,txt("Make room for what matters.",12,GRAY,400),-1,-2);weight(header,heading);gap(header,10);
        add(header,headerControl("settings",tr("Settings"),INK,this::openSettings),dp(48),dp(48));
        add(root,header,-1,-2);space(root,14);
        ScrollView scroll=new ScrollView(this);cleanScroll=scroll;scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body=column();body.setPadding(0,0,0,v(10));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        LinearLayout hero=card();pad(hero,17,16);
        LinearLayout top=row();LinearLayout copy=column();
        LinearLayout kicker=row();add(kicker,new Glyph(this,"sparkles",BLUE),dp(15),dp(15));gap(kicker,5);weight(kicker,txt("SMART CLEANUP",11,BLUE,600));add(copy,kicker,-1,-2);space(copy,11);
        add(copy,txt(scanResult==null?"—":scanBytes(scanResult.total()),35,INK,700),-1,-2);space(copy,5);add(copy,txt("Space you could recover",13,GRAY,400),-1,-2);
        space(copy,5);add(copy,txt(scanResult==null?"Not scanned yet":scanResult.limited||scanResult.partial?"Partial scan results":"Last scan · Review candidates",12,GRAY,500),-1,-2);weight(top,copy);gap(top,10);
        FrameLayout ring=new FrameLayout(this);ring.addView(new CleanScanMark(this),new FrameLayout.LayoutParams(-1,-1));add(top,ring,dp(92),dp(92));add(hero,top,-1,-2);space(hero,17);
        LinearLayout scan=row();scan.setGravity(Gravity.CENTER);add(scan,new Glyph(this,"scan",Color.WHITE),dp(21),dp(21));gap(scan,8);add(scan,txt("Smart Scan",16,Color.WHITE,600),-2,-2);
        tap(scan,BLUE,26,()->{dupAfterScan=false;similarAfterScan=false;videoAfterScan=false;shotAfterScan=false;requestSmartScan();});add(hero,scan,-1,dp(50));
        add(body,hero,-1,-2);space(body,20);
        LinearLayout section=row();weight(section,txt("Media cleanup",20,INK,700));add(section,txt("Gallery",12,GRAY,400),-2,-2);add(body,section,-1,-2);space(body,10);
        String[][] media={{"copy","Duplicates"},{"images","Similar photos"},{"video","Large videos"},{"screenshot","Screenshots"}};
        for(int pair=0;pair<2;pair++){
            if(pair>0)space(body,9);
            LinearLayout tiles=row();tiles.setGravity(Gravity.TOP);
            for(int j=0;j<2;j++){
                if(j>0)gap(tiles,9);
                String[] item=media[pair*2+j];
                LinearLayout tile=column();pad(tile,13,12);tile.setMinimumHeight(dp(132));
                LinearLayout title=row();FrameLayout icon=new FrameLayout(this);icon.setBackground(round(PALE,11));
                icon.addView(new Glyph(this,item[0],BLUE),new FrameLayout.LayoutParams(dp(21),dp(21),Gravity.CENTER));add(title,icon,dp(36),dp(36));stretch(title);
                add(title,new Glyph(this,"up",GRAY),dp(15),dp(15));add(tile,title,-1,-2);space(tile,9);
                int category=new int[]{0,3,1,2}[pair*2+j];
                boolean scanned=scanResult!=null&&category>=0&&(category==1?scanResult.videosScanned:category==3?scanResult.similarScanned:scanResult.imagesScanned);
                add(tile,txt(scanned?scanBytes(scanResult.bytes(category)):"—",23,INK,700),-1,-2);space(tile,5);add(tile,txt(item[1],14,INK,600),-1,-2);space(tile,4);
                add(tile,txt(scanned?scanResult.groups.get(category).size()+" "+tr("items"):tr("Scan to find"),12,GRAY,400),-1,-2);
                tap(tile,WHITE,18,()->{if(category==0){openRealDuplicates(false);}else if(category==3){openRealSimilar(false);}else if(category==1){openRealVideos(false);}else if(category==2){openRealScreenshots(false);}else if(scanned)showScanResults();else cleanPending(item[1]);});tile.setContentDescription(tr(item[1])+", "+(scanned?scanBytes(scanResult.bytes(category)):tr("Not scanned yet")));
                tiles.addView(tile,new LinearLayout.LayoutParams(0,-2,1f));
            }
            add(body,tiles,-1,-2);
        }
        space(body,21);add(body,txt("Files & apps",20,INK,700),-1,-2);space(body,10);
        LinearLayout files=card();pad(files,13,4);
        String[][] options={{"folder_down","Downloads","Review downloaded files"},{"document","Large files","Find files taking up space"},{"apps","Unused apps","Review rarely used apps"},{"file_x","Unnecessary files","Find removable clutter"}};
        for(int i=0;i<options.length;i++){
            String[] item=options[i];if(i>0)thinRule(files);
            LinearLayout line=row();line.setMinimumHeight(dp(63));line.setPadding(0,dp(9),0,dp(9));
            FrameLayout icon=new FrameLayout(this);icon.setBackground(round(PALE,11));icon.addView(new Glyph(this,item[0],BLUE),new FrameLayout.LayoutParams(dp(22),dp(22),Gravity.CENTER));
            add(line,icon,dp(38),dp(38));gap(line,12);LinearLayout labels=column();add(labels,txt(item[1],15,INK,600),-1,-2);space(labels,4);add(labels,txt(item[2],12,GRAY,400),-1,-2);
            weight(line,labels);gap(line,8);add(line,new Glyph(this,"chevron",GRAY),dp(14),dp(14));tap(line,WHITE,10,()->{if(item[1].equals("Downloads"))openDownloads();else if(item[1].equals("Large files"))openLargeFiles();else if(item[1].equals("Unused apps"))openUnusedApps();else if(item[1].equals("Unnecessary files"))openClutter();else cleanPending(item[1]);});add(files,line,-1,-2);
        }
        add(body,files,-1,-2);space(body,17);
        LinearLayout footer=row();footer.setGravity(Gravity.CENTER);
        add(footer,new Glyph(this,"shield",GREEN),dp(16),dp(16));gap(footer,6);add(footer,txt("Always protected. Always your choice.",12,GRAY,400),-2,-2);add(body,footer,-1,-2);
        space(root,6);add(root,navigation(),-1,navHeight());return root;
    }
    private String scanBytes(long bytes){
        if(bytes>=1024L*1024*1024)return String.format(java.util.Locale.US,"%.2f GB",bytes/(1024d*1024*1024));
        if(bytes>=1024L*1024)return String.format(java.util.Locale.US,"%.1f MB",bytes/(1024d*1024));
        if(bytes>=1024)return String.format(java.util.Locale.US,"%.1f KB",bytes/1024d);
        return bytes+" B";
    }
    private int scanScope(){return videoAfterScan?ToolAccess.VIDEOS:dupAfterScan||similarAfterScan||shotAfterScan?ToolAccess.PHOTOS:ToolAccess.MEDIA;}
    private void clearScanRequest(){requestingScan=false;dupAfterScan=false;similarAfterScan=false;videoAfterScan=false;shotAfterScan=false;}
    private void requestSmartScan(){
        if(requestingScan||runningScan!=null)return;
        final int scope=scanScope();
        if(ToolAccess.has(this,scope)){startSmartScan();return;}
        privacyDialog().setTitle(tr("Media access needed"))
            .setMessage(tr(scope==ToolAccess.PHOTOS?"Allow access to photos to use this tool.":scope==ToolAccess.VIDEOS?"Allow access to videos to use this tool.":"Smart Scan reads only the photos and videos you allow. Nothing is deleted."))
            .setNegativeButton(tr("Cancel"),(d,w)->{clearScanRequest();if(homePhotoCategory!=0||agentTaskOrigin||homeReviewOrigin||manualDuplicates||manualSimilar||manualVideos||manualShots)returnFromScan();}).setOnCancelListener(d->{clearScanRequest();if(homePhotoCategory!=0)leaveHomePhotos(false);else if(homeReviewOrigin)returnFromHomeReview();else if(manualDuplicates||manualSimilar||manualVideos||manualShots)showTools();})
            .setPositiveButton(tr(ToolAccess.action(this,scope)),(d,w)->{if(requestingScan||runningScan!=null)return;requestingScan=true;
                if(!ToolAccess.launch(this,scope,REQUEST_SCAN_MEDIA)){clearScanRequest();folderToast("Could not open access settings");if(homePhotoCategory!=0)leaveHomePhotos(false);else if(homeReviewOrigin)returnFromHomeReview();else if(manualDuplicates||manualSimilar||manualVideos||manualShots)showTools();}}).show();
    }
    private void clearAgentPermission(){
        if(agentPermissionReturnGuard!=null){agentSessionHandler.removeCallbacks(agentPermissionReturnGuard);agentPermissionReturnGuard=null;}
        agentPermissionPending=false;agentPermissionReady=false;agentPermissionChat="";
    }
    private void guardAgentPermissionReturn(){
        if(agentPermissionReturnGuard!=null)agentSessionHandler.removeCallbacks(agentPermissionReturnGuard);
        if(!agentPermissionPending||agentPermissionReady||!agentForeground)return;
        final String chat=agentPermissionChat;final int task=agentScanTask;final long at=agentRecoveryAt;
        agentPermissionReturnGuard=()->{
            agentPermissionReturnGuard=null;
            if(!AgentSessionPolicy.permissionReturn(agentPermissionPending,agentPermissionReady,agentForeground,chat.equals(agentPermissionChat)&&task==agentScanTask&&at==agentRecoveryAt)||isDestroyed()||isFinishing())return;
            clearAgentPermission();
            if(activeChat!=null&&chat.equals(activeChat.id)){
                rememberAgentRecovery(AgentSessionPolicy.RECOVERY_SCAN,task);
                appendAgent(false,tr("Access request did not finish. Run a fresh check when ready."),-1);
            }
            if(agentVisible&&!settingsVisible)showAgent();
        };
        agentSessionHandler.postDelayed(agentPermissionReturnGuard,AgentSessionPolicy.PERMISSION_RETURN_GRACE_MS);
    }
    private void finishAgentPermission(){
        if(!agentPermissionPending||!agentPermissionReady||!agentForeground||isFinishing()||isDestroyed())return;
        if(expireAgentSession()){showAgent();return;}
        final int task=agentScanTask;final String chat=agentPermissionChat;clearAgentPermission();
        if(activeChat==null||settingsVisible||!AgentIntelligence.resumesMediaScan(chat,activeChat.id,task,latestAgentProposal(),agentVisible,agentForeground)){if(agentVisible&&!settingsVisible)showAgent();return;}
        if(!AgentSessionPolicy.canRetry(agentRecoveryKind,task,agentRecoveryChat,chat,agentRecoveryAt,System.currentTimeMillis())){rememberAgentRecovery(AgentSessionPolicy.RECOVERY_SCAN,task);appendAgent(false,tr("Access request did not finish. Run a fresh check when ready."),-1);showAgent();return;}
        if(agentHasAccess(task))beginAgentScan(task);else{rememberAgentRecovery(AgentSessionPolicy.RECOVERY_SCAN,task);appendAgent(false,"Media access was not granted. No files were scanned.",-1);showAgent();}
    }
    private boolean handleToolPermission(int code){
        if(code==REQUEST_AGENT_MEDIA){
            if(agentPermissionPending){agentPermissionReady=true;finishAgentPermission();}return true;
        }
        if(code==REQUEST_SCAN_MEDIA){
            if(!requestingScan)return true;requestingScan=false;
            if(ToolAccess.has(this,scanScope()))startSmartScan();
            else{clearScanRequest();folderToast("Media access not granted. You can try again anytime.");if(homePhotoCategory!=0||agentTaskOrigin||homeReviewOrigin||manualDuplicates||manualSimilar||manualVideos||manualShots)returnFromScan();}
            return true;
        }return false;
    }
    private LinearLayout scanShell(String title,Runnable back){
        LinearLayout root=column();root.setBackgroundColor(BG);root.setPadding(dp(UiKit.gutter(this)),v(12),dp(UiKit.gutter(this)),v(12));
        add(root,pageHeader(title,tr("Back"),back,null,null,null),-1,-2);return root;
    }
    private LinearLayout scanBody(LinearLayout root){
        ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body=column();body.setPadding(0,v(18),0,v(12));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));return body;
    }
    private void scanButton(LinearLayout root,String label,boolean primary,Runnable action){
        TextView button=centered(label,UiPolish.ACTION_SP,primary?Color.WHITE:INK,600);tap(button,primary?BLUE:WHITE,UiPolish.BUTTON_RADIUS,action);button.setMinHeight(dp(UiPolish.PRIMARY_HEIGHT));button.setPadding(dp(10),dp(8),dp(10),dp(8));add(root,button,-1,-2);
    }
    private void startSmartScan(){
        if(runningScan!=null)return;
        if(cleanScroll!=null){cleanScrollY=cleanScroll.getScrollY();cleanScroll=null;}
        scanVisible=true;scanReviewVisible=false;scanResult=null;
        final boolean quickHome=homePhotoCategory==HomePlanPolicy.QUICK_SCAN;
        final boolean videoOnly=!quickHome&&videoAfterScan,photoOnly=!quickHome&&(dupAfterScan||similarAfterScan||shotAfterScan);
        // Home combines photo selections across categories, so keep its shared full photo scan.
        final boolean exactOnly=homePhotoCategory==0&&(dupAfterScan||shotAfterScan);
        final int accessAtStart=ToolAccess.mediaMask(this);
        final SmartMediaScan job=new SmartMediaScan(this,prefs,protectedFiles,protectedFolders);runningScan=job;
        LinearLayout root=scanShell(manualDuplicates?"Duplicates":manualSimilar?"Similar photos":manualShots?"Screenshots":videoOnly?"Large videos":"Smart Scan",this::cancelSmartScan),body=scanBody(root);
        LinearLayout hero=column();hero.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout ring=new FrameLayout(this);ring.addView(new CleanScanMark(this),new FrameLayout.LayoutParams(-1,-1));add(hero,ring,dp(164),dp(164));space(hero,18);
        scanProgress=centered("Scanning",23,INK,700);add(hero,scanProgress,-1,-2);space(hero,8);
        add(hero,centered("Finding what you don't need.",18,INK,600),-1,-2);space(hero,6);
        add(hero,centered(videoOnly?"Analyzing accessible videos.":photoOnly?"Analyzing accessible photos.":"Analyzing accessible photos and videos.",13,GRAY,400),-1,-2);add(body,hero,-1,-2);space(body,20);
        LinearLayout status=card();scanStatus=txt("Reading media library",15,INK,600);add(status,scanStatus,-1,-2);space(status,13);
        scanBar=new android.widget.ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        scanBar.setIndeterminate(true);scanBar.setIndeterminateTintList(ColorStateList.valueOf(BLUE));scanBar.setProgressTintList(ColorStateList.valueOf(BLUE));add(status,scanBar,-1,dp(8));space(status,12);
        add(status,txt(videoOnly?"Large videos":exactOnly?"Duplicate photos · Screenshots":photoOnly?"Duplicate photos · Similar photos · Screenshots":"Duplicate photos · Similar photos · Large videos · Screenshots",12,GRAY,400),-1,-2);add(body,status,-1,-2);space(body,16);
        add(body,centered("Your files are safe during scanning.",12,GREEN,500),-1,-2);
        scanButton(root,"Cancel scan",false,this::cancelSmartScan);if(homePhotoCategory!=0)presentHomeWorkspace(root,quickHome?"Quick scan":homePhotoCategory==1?"Duplicate photos":homePhotoCategory==2?"Similar photos":"Large videos",true,true);else if(manualMedia())presentDuplicateWorkspace(root,manualDuplicates?"Duplicates":manualSimilar?"Similar photos":manualVideos?"Large videos":"Screenshots",false,true,this::cancelSmartScan);else setContentView(root);
        new Thread(()->{
            try{
                SmartMediaScan.Progress callback=(stage,done,total)->{
                    if(done!=total&&done%16!=0)return;
                    runOnUiThread(()->{if(runningScan!=job||isFinishing()||isDestroyed())return;
                        scanStatus.setText(tr(new String[]{"Reading media library","Checking exact duplicates","Classifying media","Comparing similar photos"}[stage]));
                        scanBar.setIndeterminate(total<=0);if(total>0){scanBar.setMax(total);scanBar.setProgress(done);scanProgress.setText(done+" / "+total);}else scanProgress.setText(tr("Scanning"));
                    });
                };
                SmartMediaScan.Result result=videoOnly?job.runVideos(callback):exactOnly?job.runExactAndScreenshots(callback):photoOnly?job.runPhotos(callback):job.run(callback);
                runOnUiThread(()->{if(runningScan!=job||isFinishing()||isDestroyed())return;runningScan=null;
                    if((homePhotoCategory!=0&&!quickHome?!HomePlanPolicy.sameAccess(accessAtStart,ToolAccess.mediaMask(this),homePhotoCategory==3?2:1):accessAtStart!=ToolAccess.mediaMask(this))||!ToolAccess.has(this,scanScope())){scanResult=null;returnFromScan();folderToast("Media access changed. Scan again.");return;}
                    scanResult=result;
                    if(result.examined>0||result.imagesScanned||result.videosScanned)recordHistory(null,"scan","Media scan finished",(result.limited||result.partial?"Partial coverage · ":"")+"Accessible media checked. No files removed.",0,result.examined,false);
                    if(quickHome){clearScanRequest();clearHomePhotoPlan();homePhotoResult=result.imagesScanned?result:null;homePhotoMask=accessAtStart;homeVideoResult=result.videosScanned?result:null;homeVideoMask=accessAtStart;scanResult=null;scanVisible=false;scanReviewVisible=false;showHomePlan();return;}
                    if(homePhotoCategory!=0){if(homePhotoCategory==3){homeVideoResult=result.videosScanned?result:null;homeVideoMask=accessAtStart;}else{homePhotoResult=result.imagesScanned?result:null;homePhotoMask=accessAtStart;}clearScanRequest();populateHomePhotoSelection();return;}
                    java.util.Arrays.fill(scanSelected,false);if(manualMedia())applyManualPosition(currentManualTool());if(dupAfterScan){dupAfterScan=false;showRealDuplicates();}else if(similarAfterScan){similarAfterScan=false;showRealSimilar();}else if(videoAfterScan){videoAfterScan=false;showRealVideos();}else if(shotAfterScan){shotAfterScan=false;showRealScreenshots();}else showScanResults();});
            }catch(Exception|OutOfMemoryError e){runOnUiThread(()->{if(runningScan!=job||isFinishing()||isDestroyed())return;runningScan=null;scanVisible=false;scanReviewVisible=false;returnFromScan();folderToast("Scan could not finish");});}
        },"Clenova-media-scan").start();
    }
    private void cancelSmartScan(){
        if(runningScan!=null){runningScan.cancel();runningScan=null;}
        scanVisible=false;scanReviewVisible=false;returnFromScan();
    }
    private void showScanResults(){
        if(scanResult==null){showClean();return;}
        realShotVisible=false;realShotReview=false;realShotPreview=false;
        stopRealVideo();realVideoVisible=false;realVideoReview=false;realVideoPreview=false;
        realSimilarVisible=false;realSimilarReview=false;
        realDupVisible=false;realDupReview=false;nextThumbGeneration();
        scanVisible=true;scanReviewVisible=false;
        LinearLayout root=scanShell("Scan results",this::cancelSmartScan),body=scanBody(root);
        LinearLayout hero=column();hero.setGravity(Gravity.CENTER_HORIZONTAL);add(hero,new Glyph(this,"selected",BLUE),dp(62),dp(62));space(hero,12);
        add(hero,centered(scanResult.partial||scanResult.limited?"Partial scan results":"Scan complete",15,BLUE,600),-1,-2);space(hero,8);
        add(hero,centered(scanBytes(scanResult.total()),35,INK,700),-1,-2);space(hero,5);add(hero,centered("Potential space to recover",14,GRAY,400),-1,-2);
        space(hero,7);add(hero,centered(scanResult.examined+" "+tr("media items checked"),12,GRAY,400),-1,-2);add(body,hero,-1,-2);space(body,20);
        add(body,txt("Cleanup opportunities",18,INK,700),-1,-2);space(body,10);
        LinearLayout list=card();pad(list,13,4);TextView review=centered("Review cleanup",16,Color.WHITE,600);
        for(int i=0;i<4;i++){
            if(i>0)thinRule(list);final int index=i;LinearLayout line=row();line.setMinimumHeight(dp(65));line.setPadding(0,dp(9),0,dp(9));
            add(line,new Glyph(this,new String[]{"copy","video","screenshot","images"}[i],BLUE),dp(25),dp(25));gap(line,12);
            LinearLayout labels=column();add(labels,txt(SmartMediaScan.LABELS[i],15,INK,600),-1,-2);space(labels,5);
            boolean scanned=i==1?scanResult.videosScanned:i==3?scanResult.similarScanned:scanResult.imagesScanned;
            add(labels,txt(scanned?scanResult.groups.get(i).size()+" · "+scanBytes(scanResult.bytes(i)):tr("Not scanned"),12,GRAY,400),-1,-2);weight(line,labels);
            {tap(labels,WHITE,8,()->{if(index==0)openRealDuplicates(true);else if(index==1)openRealVideos(true);else if(index==2)openRealScreenshots(true);else openRealSimilar(true);});add(line,new Glyph(this,"chevron",GRAY),dp(14),dp(14));}
            android.widget.CheckBox check=new android.widget.CheckBox(this);check.setButtonTintList(ColorStateList.valueOf(BLUE));check.setChecked(scanSelected[i]);check.setEnabled(!scanResult.groups.get(i).isEmpty());check.setContentDescription(tr(SmartMediaScan.LABELS[i]));check.setOnCheckedChangeListener((v,checked)->{scanSelected[index]=checked;updateScanReview(review);});add(line,check,dp(44),dp(44));add(list,line,-1,-2);
        }
        add(body,list,-1,-2);space(body,14);
        LinearLayout scope=card();add(scope,txt("Scan coverage",15,INK,600),-1,-2);space(scope,8);
        add(scope,txt("Downloads, Large files and Unnecessary files use separate user-selected file access and are not added to Smart Scan totals. Unused apps uses separate optional Usage Access and is not added to media totals. Similar-photo suggestions require visual review.",13,GRAY,400),-1,-2);
        if(scanResult.limited){space(scope,7);add(scope,txt("Limited media access. Only accessible items were checked.",13,GRAY,400),-1,-2);}
        if(scanResult.partial){space(scope,7);add(scope,txt("Some media could not be checked or the scan limit was reached.",13,GRAY,400),-1,-2);}
        space(scope,7);add(scope,txt("Large videos: 100 MiB or more. Screenshots: folder-based detection.",12,GRAY,400),-1,-2);
        add(body,scope,-1,-2);space(body,12);
        LinearLayout protection=card();add(protection,txt("Protection enabled",15,GREEN,600),-1,-2);space(protection,6);add(protection,txt("Protected or uncertain items are excluded. At least one exact duplicate is retained.",13,GRAY,400),-1,-2);add(body,protection,-1,-2);
        tap(review,BLUE,26,this::showScanReview);updateScanReview(review);add(root,review,-1,dp(52));space(root,7);
        add(root,centered("Nothing is deleted without your approval.",12,GRAY,400),-1,-2);setContentView(root);
    }
    private void updateScanReview(TextView button){
        long bytes=0;for(int i=0;i<4;i++)if(scanSelected[i])bytes+=scanResult.bytes(i);
        button.setEnabled(bytes>0);button.setAlpha(bytes>0?1f:.45f);button.setText(tr("Review cleanup")+" · "+scanBytes(bytes));
    }
    private void showScanReview(){
        if(scanResult==null){showClean();return;}
        scanReviewVisible=true;scanVisible=true;LinearLayout root=scanShell("Review cleanup",this::showScanResults),body=scanBody(root);
        add(body,txt("Review selected media",21,INK,700),-1,-2);space(body,8);
        add(body,txt("This combined review is read-only. Open the individual media categories for their separate Android trash workflows.",13,GRAY,400),-1,-2);space(body,14);
        for(int i=0;i<4;i++)if(scanSelected[i]){
            add(body,txt(SmartMediaScan.LABELS[i],15,INK,600),-1,-2);space(body,8);
            LinearLayout group=card();int shown=0;
            for(SmartMediaScan.Item item:scanResult.groups.get(i)){
                if(shown==100)break;if(shown++>0)thinRule(group);LinearLayout line=row();line.setMinimumHeight(dp(48));
                TextView name=txt(item.name,13,INK,500);name.setMaxLines(2);weight(line,name);gap(line,8);add(line,txt(scanBytes(item.bytes),12,GRAY,400),-2,-2);add(group,line,-1,-2);
            }
            int remaining=scanResult.groups.get(i).size()-shown;if(remaining>0){space(group,8);add(group,txt(remaining+" "+tr("more items not shown"),12,GRAY,400),-1,-2);}
            add(body,group,-1,-2);space(body,8);final int category=i;scanButton(body,"Open "+SmartMediaScan.LABELS[i],false,()->{if(category==0)openRealDuplicates(true);else if(category==1)openRealVideos(true);else if(category==2)openRealScreenshots(true);else openRealSimilar(true);});space(body,15);
        }
        scanButton(root,"Done",true,this::showScanResults);setContentView(root);
    }

    private void openRealDuplicates(boolean fromResults){
        dupFromResults=fromResults;dupPage=0;dupAll=manualDuplicates;similarAfterScan=false;videoAfterScan=false;shotAfterScan=false;realDupSelected.clear();
        if(scanResult!=null&&scanResult.imagesScanned){showRealDuplicates();return;}
        dupAfterScan=true;requestSmartScan();
    }
    private void leaveRealDuplicates(){
        if(homePhotoCategory!=0){leaveHomePhotos(false);return;}
        realDupVisible=false;realDupReview=false;nextThumbGeneration();realDupSelected.clear();
        if(manualDuplicates||manualSimilar||manualVideos||manualShots){showTools();return;}
        if(dupFromResults&&scanResult!=null)showScanResults();else if(agentTaskOrigin)showAgent();else showClean();
    }
    private long duplicateSelectedBytes(){
        long size=0;if(scanResult!=null)for(SmartMediaScan.Item i:scanResult.groups.get(0))if(realDupSelected.contains(i.uri.toString()))size+=i.bytes;return size;
    }
    private void showRealDuplicates(){
        dismissSimilarPreviewSheet();clearFluid();
        if(scanResult==null){if(manualDuplicates)showTools();else showClean();return;}
        realDupVisible=true;realDupReview=false;scanVisible=false;scanReviewVisible=false;
        final int generation=nextThumbGeneration();
        if(manualDuplicates&&homePhotoCategory==0){showManualDuplicates(generation);return;}
        LinearLayout root=scanShell("Duplicate photos",this::leaveRealDuplicates),body=scanBody(root);
        if(homePhotoCategory==1){showHomePhotoGroups(root,body,generation,false);return;}
        LinearLayout hero=card(),summary=row(),copy=column();add(copy,txt("Recoverable space",13,GRAY,400),-1,-2);space(copy,6);
        add(copy,txt(scanBytes(scanResult.bytes(0)),32,INK,700),-1,-2);space(copy,6);
        add(copy,txt(scanResult.groups.get(0).size()+" "+tr("duplicates")+" · "+scanResult.duplicates.size()+" "+tr("groups"),12,GRAY,400),-1,-2);weight(summary,copy);
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,18));mark.addView(new Glyph(this,"copy",BLUE),new FrameLayout.LayoutParams(dp(33),dp(33),Gravity.CENTER));add(summary,mark,dp(64),dp(64));add(hero,summary,-1,-2);space(hero,12);thinRule(hero);space(hero,10);
        LinearLayout safe=row();add(safe,new Glyph(this,"shield",GREEN),dp(20),dp(20));gap(safe,8);weight(safe,txt(tr("At least one copy kept")+" · "+scanResult.duplicates.size()+" "+tr("groups"),13,GREEN,600));add(hero,safe,-1,-2);add(body,hero,-1,-2);space(body,14);
        LinearLayout tabs=row();tabs.setBackground(round(surface(0xffe7e7ec),15));pad(tabs,4,4);
        String[] names={"Smart picks","All photos"};for(int j=0;j<2;j++){final boolean all=j==1;TextView tab=centered(names[j],14,dupAll==all?INK:GRAY,600);tap(tab,dupAll==all?WHITE:surface(0xffe7e7ec),12,()->{dupAll=all;dupPage=0;showRealDuplicates();});tabs.addView(tab,new LinearLayout.LayoutParams(0,dp(40),1f));}
        add(body,tabs,-1,-2);space(body,15);
        java.util.List<SmartMediaScan.DuplicateGroup> groups=new java.util.ArrayList<>();
        for(SmartMediaScan.DuplicateGroup g:scanResult.duplicates){boolean candidate=false;for(SmartMediaScan.Item i:g.items)if(!i.protectedItem)candidate=true;if(dupAll||candidate)groups.add(g);}
        // Bound UI work: paginate groups, and each group can reveal its remaining photos by a separate dialog.
        int pages=Math.max(1,(groups.size()+5)/6);dupPage=Math.max(0,Math.min(dupPage,pages-1));
        LinearLayout section=row();weight(section,txt("Duplicate groups",17,INK,600));
        TextView select=txt(realDupSelected.isEmpty()?(scanResult.groups.get(0).size()>DuplicateApproval.MAX_BATCH?"Select 100":"Select all"):"Deselect all",13,BLUE,600);
        tap(select,BG,8,()->{if(!realDupSelected.isEmpty())realDupSelected.clear();else for(SmartMediaScan.Item i:scanResult.groups.get(0)){if(realDupSelected.size()>=DuplicateApproval.MAX_BATCH)break;realDupSelected.add(i.uri.toString());}showRealDuplicates();});add(section,select,-2,dp(44));add(body,section,-1,-2);
        TextView count=txt("",12,GRAY,400),amount=txt("",22,INK,700),review=centered("Review & clean",14,Color.WHITE,600);
        if(groups.isEmpty()){
            LinearLayout empty=card();add(empty,centered(scanResult.imagesScanned?"No removable duplicates found":"Photo access needed",17,INK,600),-1,-2);space(empty,8);add(empty,centered("Only verified identical copies are suggested.",13,GRAY,400),-1,-2);add(body,empty,-1,-2);
        }
        for(int g=dupPage*6;g<Math.min(groups.size(),(dupPage+1)*6);g++){
            SmartMediaScan.DuplicateGroup group=groups.get(g);LinearLayout card=card();pad(card,12,12);
            add(card,txt(tr("Group")+" "+(g+1),15,INK,600),-1,-2);space(card,5);add(card,txt(group.items.size()+" "+tr("identical photos"),12,GRAY,400),-1,-2);space(card,11);
            int shown=Math.min(18,group.items.size());
            for(int start=0;start<shown;start+=3){
                LinearLayout row=row();row.setGravity(Gravity.TOP);for(int col=0;col<3;col++){
                    if(col>0)gap(row,7);int index=start+col;
                    if(index>=shown){row.addView(new View(this),new LinearLayout.LayoutParams(0,1,1f));continue;}
                    SmartMediaScan.Item item=group.items.get(index);
                    row.addView(duplicateTile(item,generation,()->updateDuplicateFooter(count,amount,review)),new LinearLayout.LayoutParams(0,-2,1f));
                }add(card,row,-1,-2);space(card,7);
            }
            if(group.items.size()>shown){TextView more=centered(tr("View all in group")+" ("+group.items.size()+")",13,BLUE,600);tap(more,PALE,10,()->showDuplicateGroup(group));add(card,more,-1,dp(42));}
            add(body,card,-1,-2);space(body,11);
        }
        if(pages>1){LinearLayout pager=row();TextView prev=centered("Previous",13,BLUE,600),next=centered("Next",13,BLUE,600);
            tap(prev,WHITE,12,()->{dupPage--;showRealDuplicates();});prev.setEnabled(dupPage>0);prev.setAlpha(dupPage>0?1:.4f);
            tap(next,WHITE,12,()->{dupPage++;showRealDuplicates();});next.setEnabled(dupPage+1<pages);next.setAlpha(dupPage+1<pages?1:.4f);
            weight(pager,prev);weight(pager,centered((dupPage+1)+" / "+pages,13,GRAY,400));weight(pager,next);add(body,pager,-1,dp(48));}
        if(scanResult.partial||scanResult.limited){space(body,8);add(body,txt("Partial scan results",12,GRAY,500),-1,-2);}
        LinearLayout footer=row();footer.setBackground(round(WHITE,18));pad(footer,13,10);LinearLayout selected=column();add(selected,count,-1,-2);space(selected,4);add(selected,amount,-1,-2);weight(footer,selected);gap(footer,8);
        tap(review,BLUE,24,this::showRealDuplicateReview);review.setPadding(dp(13),0,dp(13),0);add(footer,review,-2,dp(46));add(root,footer,-1,-2);
        space(root,7);add(root,centered("Your originals stay safe.",12,GRAY,400),-1,-2);updateDuplicateFooter(count,amount,review);setContentView(root);
    }
    private void dismissSimilarPreviewSheet(){
        AgentSmartSheet sheet=similarPreviewSheet;similarPreviewSheet=null;if(sheet!=null)sheet.dismiss();
    }
    private void dismissVideoPreviewSheet(){
        stopRealVideo();AgentSmartSheet sheet=videoPreviewSheet;videoPreviewSheet=null;if(sheet!=null)sheet.dismiss();
    }
    private void dismissShotPreviewSheet(){AgentSmartSheet sheet=shotPreviewSheet;shotPreviewSheet=null;if(sheet!=null)sheet.dismiss();}
    private void dismissLargeDetailSheet(){AgentSmartSheet sheet=largeDetailSheet;largeDetailSheet=null;if(sheet!=null)sheet.dismiss();}
    private boolean manualLargeWorkspace(){return manualLargeFiles&&largeFilesMode&&!manualManageFiles&&!clutterMode;}
    private void dismissUnusedDetailSheet(){AgentSmartSheet sheet=unusedDetailSheet;unusedDetailSheet=null;if(sheet!=null)sheet.dismiss();}
    private void dismissDuplicateSheet(){
        manualWorkspaceScroll=null;manualWorkspaceKey=null;manualScrollPositions.clear();
        dismissUnusedDetailSheet();dismissLargeDetailSheet();dismissShotPreviewSheet();dismissSimilarPreviewSheet();if(videoPreviewSheet!=null)dismissVideoPreviewSheet();
        if(duplicateSheet!=null)clearFluid();duplicateRechecking=false;AgentSmartSheet sheet=duplicateSheet;duplicateSheet=null;if(sheet!=null)sheet.dismiss();
    }
    private void presentDuplicateWorkspace(LinearLayout root,String title,boolean full,boolean oldHeader,Runnable back){
        presentManualWorkspace(root,title,full,oldHeader,back,null);
    }
    private void presentManualWorkspace(LinearLayout root,String title,boolean full,boolean oldHeader,Runnable back,String scrollKey){
        if(isDestroyed()||isFinishing())return;
        if(manualWorkspaceScroll!=null&&manualWorkspaceKey!=null&&manualWorkspaceScroll.isAttachedToWindow()){
            manualScrollPositions.put(manualWorkspaceKey,manualWorkspaceScroll.getScrollY());
            if(manualScrollPositions.size()>48)manualScrollPositions.remove(manualScrollPositions.keySet().iterator().next());
        }
        manualWorkspaceScroll=null;manualWorkspaceKey=scrollKey;
        if(duplicateSheet==null){
            if(!toolsVisible||toolsScroll==null||!toolsScroll.isAttachedToWindow()){toolsVisible=true;cleanVisible=false;agentVisible=false;setContentView(toolsScreen());final ScrollView scroll=toolsScroll;scroll.post(()->scroll.scrollTo(0,toolsScrollY));}
            AgentSmartSheet sheet=new AgentSmartSheet(this,7,tr(title),dark,navigationMotion(),full,tr("Expand sheet"),tr("Collapse sheet"),tr("Close sheet"));
            duplicateSheet=sheet;sheet.setWorkspaceBackLabel(tr("Back"));sheet.useVisibleExpandControl();sheet.useManualToolPeek();
        }
        if(oldHeader&&root.getChildCount()>0)root.removeViewAt(0);
        final boolean list=scrollKey!=null&&!scrollKey.startsWith("duplicate-group:")&&!scrollKey.startsWith("similar-group:");
        final Bundle restoring=list?applyingManualPosition:null;
        if(list)markManualDetail(0,"",0,false);
        if(restoring!=null)applyingManualPosition=null;
        root.setBackgroundColor(WHITE);root.setPadding(0,0,0,0);
        duplicateSheet.setWorkspace(tr(title),root,back,restoring==null?full:restoring.getBoolean("expanded"));
        if(restoring!=null)duplicateSheet.restoreExpanded(restoring.getBoolean("expanded"));
        if(scrollKey!=null){
            for(int i=0;i<root.getChildCount();i++)if(root.getChildAt(i) instanceof ScrollView){
                final ScrollView scroll=(ScrollView)root.getChildAt(i);manualWorkspaceScroll=scroll;
                final int saved=restoring==null?manualScrollPositions.getOrDefault(scrollKey,0):Math.max(0,restoring.getInt("scroll"));
                if(saved>0)scroll.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){@Override public void onLayoutChange(View v,int l,int t,int r,int b,int ol,int ot,int or,int ob){
                    if(b<=t)return;scroll.removeOnLayoutChangeListener(this);
                    if(manualWorkspaceScroll==scroll&&scrollKey.equals(manualWorkspaceKey))scroll.scrollTo(0,saved);
                }});
                break;
            }
        }
        if(!duplicateSheet.isShowing()){duplicateSheet.show();if(duplicateSheet.getWindow()!=null)UiKit.systemBars(duplicateSheet.getWindow(),WHITE,dark);}
        if(restoring!=null&&!restoring.getString("detail_anchor","").isEmpty()){
            AgentSmartSheet sheet=duplicateSheet;
            root.post(()->{if(duplicateSheet==sheet&&sheet.isShowing()&&root.isAttachedToWindow()&&overviewForeground&&!isFinishing()&&!isDestroyed())restoreManualDetail(restoring);});
        }
    }
    private void restoreManualDetail(Bundle position){
        String anchor=position.getString("detail_anchor","");
        int route=position.getInt("route",-1),kind=position.getInt("detail_kind"),page=position.getInt("detail_page");
        boolean fromGroup=position.getBoolean("detail_group");
        if(anchor.isEmpty()||route!=currentManualTool()||runningScan!=null||verifyingCleanup||dupTrashPending)return;
        if(route==4&&kind==2){
            for(DownloadFiles.Item item:downloadItems)if(anchor.equals(largeNavigationAnchor(item))){showManualLargeDetails(item);return;}
        }else if(route==5&&kind==2){
            if(!UnusedAppScan.allowed(this))return;
            for(UnusedAppScan.Item item:visibleUnused())if(anchor.equals(unusedNavigationAnchor(item))){showManualUnusedDetails(item);return;}
        }else if(scanResult!=null&&ToolAccess.has(this,route==2?ToolAccess.VIDEOS:ToolAccess.PHOTOS)){
            if(route==0){
                for(int g=0;g<scanResult.duplicates.size();g++){
                    SmartMediaScan.DuplicateGroup group=scanResult.duplicates.get(g);
                    for(int i=0;i<group.items.size();i++)if(anchor.equals(mediaNavigationAnchor(group.items.get(i)))){
                        if(kind==1)showManualDuplicateGroup(group,g+1,page);
                        else if(kind==2){if(fromGroup)showManualDuplicateGroup(group,g+1,i/12);showManualDuplicatePreview(group,g+1,i,fromGroup);}
                        return;
                    }
                }
            }else if(route==1){
                for(int g=0;g<scanResult.similarGroups.size();g++){
                    SimilarPhotoScan.Group group=scanResult.similarGroups.get(g);
                    for(int i=0;i<group.items.size();i++)if(anchor.equals(mediaNavigationAnchor(group.items.get(i)))){
                        if(kind==1)showManualSimilarGroup(group,g+1,page);
                        else if(kind==2){if(fromGroup)showManualSimilarGroup(group,g+1,i/12);showManualSimilarPreview(group,g+1,i,fromGroup);}
                        return;
                    }
                }
            }else if(route==2&&kind==2){
                for(SmartMediaScan.Item item:scanResult.groups.get(1))if(anchor.equals(mediaNavigationAnchor(item))){showManualVideoPreview(item);return;}
            }else if(route==3&&kind==2){
                java.util.List<SmartMediaScan.Item> items=manualShotOrder();
                for(int i=0;i<items.size();i++)if(anchor.equals(mediaNavigationAnchor(items.get(i)))){showManualShotPreview(items,i);return;}
            }
        }
    }
    private void closeDuplicateTool(){if(dupTrashPending||verifyingCleanup)return;if(duplicateRechecking){cancelDuplicateSafety();return;}if(runningScan!=null){runningScan.cancel();runningScan=null;}clearScanRequest();showTools();}
    private void refreshDuplicates(){if(runningScan!=null||dupTrashPending||verifyingCleanup)return;scanResult=null;realDupVisible=false;openRealDuplicates(false);}
    private boolean manualPhotoIdentity(SmartMediaScan.Item item){return item!=null&&item.image&&item.bytes>0&&item.modified>0&&item.generation>0&&item.addedGeneration>0&&item.storeVersion!=null&&!item.storeVersion.isEmpty()&&item.path!=null&&item.volume!=null&&android.os.Build.VERSION.SDK_INT>=30;}
    private boolean duplicateSelectable(SmartMediaScan.Item item){return manualPhotoIdentity(item)&&!item.protectedItem&&!duplicateSessionKeep.contains(item.uri.toString());}
    private void pruneManualDuplicateSelection(){if(scanResult==null){realDupSelected.clear();return;}java.util.Set<String> eligible=new java.util.HashSet<>();for(SmartMediaScan.Item item:scanResult.groups.get(0))if(duplicateSelectable(item))eligible.add(item.uri.toString());realDupSelected.retainAll(eligible);}
    private long manualDuplicateBytes(){long bytes=0;for(SmartMediaScan.Item item:scanResult.groups.get(0))if(duplicateSelectable(item))bytes+=Math.max(0,item.bytes);return bytes;}
    private int manualDuplicateCount(){int count=0;for(SmartMediaScan.Item item:scanResult.groups.get(0))if(duplicateSelectable(item))count++;return count;}
    private void toggleDuplicate(SmartMediaScan.Item item){
        if(!duplicateSelectable(item)||dupTrashPending||verifyingCleanup||runningScan!=null)return;String id=item.uri.toString();
        if(!realDupSelected.remove(id)){if(realDupSelected.size()>=DuplicateApproval.MAX_BATCH){folderToast("Select up to 100 photos at a time");return;}realDupSelected.add(id);}
    }
    private void showManualDuplicates(int generation){
        pruneManualDuplicateSelection();final int available=manualDuplicateCount();
        LinearLayout root=column(),body=scanBody(root);body.setPadding(0,dp(4),0,dp(8));LinearLayout hero=column();hero.setBackground(round(BG,UiPolish.CARD_RADIUS));pad(hero,14,13);
        LinearLayout top=row(),copy=column();add(copy,txt(scanBytes(manualDuplicateBytes()),manualSummarySize(),INK,700),-1,-2);space(copy,4);add(copy,txt(available+" "+tr("removable duplicates"),12,GRAY,500),-1,-2);weight(top,copy);add(top,toolsBadge("copy",0,42),dp(50),dp(50));add(hero,top,-1,-2);add(body,hero,-1,-2);space(body,10);
        LinearLayout controls=row();weight(controls,txt(scanResult.duplicates.size()+" "+tr("groups"),15,INK,600));
        add(controls,UiKit.headerIcon(this,"refresh",tr("Refresh duplicates"),BLUE,dark,this::refreshDuplicates),dp(48),dp(48));gap(controls,4);
        java.util.List<Runnable> visibleMarks=new java.util.ArrayList<>();
        TextView select=txt("",13,BLUE,600);select.setGravity(Gravity.CENTER);tap(select,WHITE,12,()->{if(!realDupSelected.isEmpty())realDupSelected.clear();else for(SmartMediaScan.Item item:scanResult.groups.get(0)){if(realDupSelected.size()>=DuplicateApproval.MAX_BATCH)break;if(duplicateSelectable(item))realDupSelected.add(item.uri.toString());}refreshManualSelection(visibleMarks);});add(controls,select,-2,dp(48));add(body,controls,-1,-2);
        TextView count=txt("",12,GRAY,500),amount=txt("",24,INK,700),clean=centered("Clean",16,Color.WHITE,600);
        Runnable update=()->{count.setText(realDupSelected.size()+" "+tr("selected"));amount.setText(scanBytes(duplicateSelectedBytes()));select.setText(tr(realDupSelected.isEmpty()?(available>DuplicateApproval.MAX_BATCH?"Select 100":"Select recommended"):"Deselect all"));select.setEnabled(available>0);select.setAlpha(available>0?1f:.45f);boolean enabled=HomePlanPolicy.validCount(realDupSelected.size())&&android.os.Build.VERSION.SDK_INT>=30&&ToolAccess.has(this,ToolAccess.PHOTOS);clean.setEnabled(enabled);clean.setAlpha(enabled?1f:.45f);};
        java.util.List<SmartMediaScan.DuplicateGroup> groups=scanResult.duplicates;int perPage=6,pages=Math.max(1,(groups.size()+perPage-1)/perPage);dupPage=Math.max(0,Math.min(dupPage,pages-1));
        if(groups.isEmpty()){space(body,12);add(body,centered(scanResult.imagesScanned&&!scanResult.partial&&!scanResult.limited?"No removable duplicates found":"Scan incomplete · Refresh to check",17,INK,600),-1,-2);space(body,7);add(body,centered("Only verified identical copies are suggested.",12,GRAY,400),-1,-2);}
        for(int g=dupPage*perPage;g<Math.min(groups.size(),(dupPage+1)*perPage);g++){
            final int number=g+1;SmartMediaScan.DuplicateGroup group=groups.get(g);LinearLayout card=column();card.setBackground(round(BG,UiPolish.CARD_RADIUS));pad(card,10,10);LinearLayout heading=row();weight(heading,txt(tr("Group")+" "+number,14,INK,600));
            TextView open=centered("View group",12,BLUE,600);tap(open,BG,10,()->showManualDuplicateGroup(group,number,0));open.setContentDescription(tr("View group")+" "+number);add(heading,open,-2,dp(44));add(card,heading,-1,-2);
            int columns=UiPolish.mediaGridColumns(getResources().getConfiguration().screenWidthDp,getResources().getConfiguration().fontScale);int shown=Math.min(columns,group.items.size());LinearLayout tiles=row();tiles.setGravity(Gravity.TOP);
            for(int i=0;i<columns;i++){if(i>0)gap(tiles,5);if(i>=shown){tiles.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));continue;}final int index=i;SmartMediaScan.Item item=group.items.get(i);tiles.addView(premiumDuplicateTile(item,generation,update,visibleMarks,()->showManualDuplicatePreview(group,number,index,false)),new LinearLayout.LayoutParams(0,-2,1));}
            add(card,tiles,-1,-2);if(group.items.size()>shown){space(card,5);add(card,txt("+"+(group.items.size()-shown)+" "+tr("photos"),12,GRAY,500),-1,-2);}add(body,card,-1,-2);space(body,8);
        }
        if(pages>1)duplicatePager(body,dupPage,pages,()->{dupPage--;showRealDuplicates();},()->{dupPage++;showRealDuplicates();});
        if(scanResult.partial||scanResult.limited)add(body,txt("Partial scan results",12,GRAY,500),-1,-2);
        if(available==0&&!groups.isEmpty()){space(body,6);add(body,txt("All matching copies are kept or protected.",12,GRAY,500),-1,-2);}
        if(android.os.Build.VERSION.SDK_INT<30)add(body,txt("Android 11 or later is required to move files to Trash.",12,GRAY,500),-1,-2);
        thinRule(root);space(root,8);LinearLayout footer=row(),metric=column();add(metric,count,-1,-2);space(metric,3);add(metric,amount,-1,-2);weight(footer,metric);gap(footer,10);
        tap(clean,BLUE,UiPolish.BUTTON_RADIUS,this::recheckDuplicateTrash);FluidCleanOverlay.markAction(clean);clean.setContentDescription(tr("Clean"));footer.addView(clean,new LinearLayout.LayoutParams(0,dp(52),1));addManualActionFooter(root,footer,metric,clean);space(root,5);add(root,centered("Selected copies move to Android Trash.",11,GRAY,400),-1,-2);
        visibleMarks.add(update);update.run();presentManualWorkspace(root,"Duplicates",false,false,this::closeDuplicateTool,"duplicates:"+dupPage);
    }
    private int manualSummarySize(){
        android.content.res.Configuration cfg=getResources().getConfiguration();
        return cfg.screenHeightDp<720||cfg.fontScale>=1.3f?26:32;
    }
    private void addManualActionFooter(LinearLayout root,LinearLayout footer,LinearLayout metric,TextView action){
        android.content.res.Configuration cfg=getResources().getConfiguration();
        action.setMinHeight(dp(52));action.setPadding(dp(12),dp(8),dp(12),dp(8));
        if(UiPolish.stackToolFooter(cfg.screenWidthDp,cfg.screenHeightDp,cfg.fontScale)){
            footer.removeAllViews();footer.setOrientation(LinearLayout.VERTICAL);
            add(footer,metric,-1,-2);space(footer,6);add(footer,action,-1,-2);
        }else{action.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));footer.setGravity(Gravity.CENTER_VERTICAL);}
        add(root,footer,-1,-2);
    }
    private void addManualToolbar(LinearLayout body,LinearLayout toolbar,TextView sort,TextView select){
        android.content.res.Configuration cfg=getResources().getConfiguration();
        sort.setMinHeight(dp(48));select.setMinHeight(dp(48));select.setPadding(dp(8),dp(6),dp(8),dp(6));
        if(UiPolish.stackToolActions(cfg.screenWidthDp,cfg.fontScale)){
            toolbar.removeView(select);sort.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));
            // The stretch spacer must not compete with the sort label on a narrow screen.
            for(int i=toolbar.getChildCount()-1;i>=0;i--){View child=toolbar.getChildAt(i);if(child.getClass()==View.class)toolbar.removeViewAt(i);}
            add(body,toolbar,-1,-2);space(body,4);add(body,select,-1,-2);
        }else{sort.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));select.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));for(int i=toolbar.getChildCount()-1;i>=0;i--){View child=toolbar.getChildAt(i);if(child.getClass()==View.class)toolbar.removeViewAt(i);}add(body,toolbar,-1,-2);}
    }
    private void refreshManualSelection(java.util.List<Runnable> visibleMarks){for(Runnable update:visibleMarks)update.run();}
    private void duplicatePager(LinearLayout body,int page,int pages,Runnable previous,Runnable next){
        LinearLayout pager=row();TextView prev=centered("Previous",13,BLUE,600),forward=centered("Next",13,BLUE,600);
        tap(prev,WHITE,12,previous);prev.setEnabled(page>0);prev.setAlpha(page>0?1:.45f);tap(forward,WHITE,12,next);forward.setEnabled(page+1<pages);forward.setAlpha(page+1<pages?1:.45f);
        weight(pager,prev);weight(pager,centered((page+1)+" / "+pages,12,GRAY,500));weight(pager,forward);add(body,pager,-1,dp(48));
    }
    private LinearLayout premiumDuplicateTile(SmartMediaScan.Item item,int generation,Runnable changed,java.util.List<Runnable> visibleMarks,Runnable preview){
        LinearLayout tile=column();FluidCleanOverlay.mark(tile,item.uri.toString());FrameLayout frame=new FrameLayout(this);frame.setBackground(round(PALE,10));frame.setClipToOutline(true);
        android.widget.ImageView image=new android.widget.ImageView(this);image.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);image.setContentDescription(item.name);image.setOnClickListener(v->preview.run());frame.addView(image,new FrameLayout.LayoutParams(-1,-1));loadDupThumb(image,item,256,generation);
        FrameLayout hit=new FrameLayout(this);FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.TOP|Gravity.END);frame.addView(hit,p);TextView check=centered("",12,BLUE,700);FrameLayout.LayoutParams mark=new FrameLayout.LayoutParams(dp(32),dp(32),Gravity.CENTER);hit.addView(check,mark);check.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);hit.setFocusable(true);markNavigationRole(hit);
        Runnable update=()->{boolean chosen=realDupSelected.contains(item.uri.toString()),locked=!duplicateSelectable(item);check.setText(locked?"–":chosen?"✓":"○");check.setTextSize(18);check.setTextColor(locked?GREEN:chosen?Color.WHITE:BLUE);check.setBackground(UiKit.ripple(this,chosen?UiPolish.CTA_BLUE:WHITE,10,dark));hit.setSelected(chosen);hit.setEnabled(!locked);hit.setContentDescription(item.name+", "+tr(item.protectedItem?"Protected":locked?"Keep":chosen?"Selected":"Not selected"));};
        hit.setOnClickListener(v->{toggleDuplicate(item);update.run();changed.run();});update.run();if(visibleMarks!=null)visibleMarks.add(update);add(tile,frame,-1,dp(100));space(tile,4);add(tile,centered(scanBytes(item.bytes),11,GRAY,500),-1,-2);return tile;
    }
    private void showManualDuplicateGroup(SmartMediaScan.DuplicateGroup group,int number,int page){
        if(!group.items.isEmpty())markManualDetail(1,mediaNavigationAnchor(group.items.get(0)),page,false);
        int gen=nextThumbGeneration(),size=12,pages=Math.max(1,(group.items.size()+size-1)/size),p=Math.max(0,Math.min(page,pages-1));LinearLayout root=column(),body=scanBody(root);
        add(body,txt(group.items.size()+" "+tr("identical photos"),15,INK,600),-1,-2);space(body,9);
        TextView done=centered("Done",15,Color.WHITE,600);Runnable update=()->done.setText(tr("Done")+" · "+realDupSelected.size()+" "+tr("selected"));
        for(int n=p*size;n<Math.min(group.items.size(),(p+1)*size);n++){final int index=n;SmartMediaScan.Item item=group.items.get(n);LinearLayout line=row();line.setBackground(round(BG,UiPolish.CARD_RADIUS));pad(line,10,9);
            android.widget.ImageView image=new android.widget.ImageView(this);image.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);image.setBackground(round(PALE,10));image.setClipToOutline(true);image.setContentDescription(item.name);image.setOnClickListener(v->showManualDuplicatePreview(group,number,index,true));add(line,image,dp(76),dp(76));loadDupThumb(image,item,256,gen);gap(line,10);
            LinearLayout copy=column();add(copy,txt(item.name,13,INK,600),-1,-2);space(copy,4);add(copy,txt(scanBytes(item.bytes)+" · "+duplicateResolution(item),12,GRAY,400),-1,-2);space(copy,4);add(copy,txt(item.protectedItem?"Retained or protected copy":duplicateSessionKeep.contains(item.uri.toString())?"Marked to keep":"Identical copy",11,item.protectedItem?GREEN:GRAY,500),-1,-2);copy.setOnClickListener(v->showManualDuplicatePreview(group,number,index,true));weight(line,copy);
            TextView mark=centered("",19,BLUE,600);Runnable sync=()->{boolean locked=!duplicateSelectable(item),selected=realDupSelected.contains(item.uri.toString());mark.setText(locked?"–":selected?"✓":"○");mark.setTextColor(locked?GREEN:selected?Color.WHITE:BLUE);mark.setBackground(round(selected?UiPolish.CTA_BLUE:WHITE,12));mark.setEnabled(!locked);mark.setContentDescription(item.name+", "+tr(item.protectedItem?"Protected":locked?"Keep":selected?"Selected":"Not selected"));};mark.setOnClickListener(v->{toggleDuplicate(item);sync.run();update.run();});sync.run();add(line,mark,dp(48),dp(48));add(body,line,-1,-2);space(body,7);
        }
        if(pages>1)duplicatePager(body,p,pages,()->showManualDuplicateGroup(group,number,p-1),()->showManualDuplicateGroup(group,number,p+1));
        tap(done,BLUE,UiPolish.BUTTON_RADIUS,this::showRealDuplicates);update.run();add(root,done,-1,dp(52));presentManualWorkspace(root,tr("Group")+" "+number,true,false,this::showRealDuplicates,"duplicate-group:"+number+":"+p);
    }
    private String duplicateResolution(SmartMediaScan.Item item){return item.width>0&&item.height>0?item.width+" × "+item.height:tr("Unknown");}
    private void showManualDuplicatePreview(SmartMediaScan.DuplicateGroup group,int number,int index,boolean fromGroup){
        if(scanResult==null||index<0||index>=group.items.size())return;SmartMediaScan.Item item=group.items.get(index);
        markManualDetail(2,mediaNavigationAnchor(item),0,fromGroup);int gen=nextThumbGeneration();LinearLayout root=column(),body=scanBody(root);
        Runnable back=()->{dismissSimilarPreviewSheet();if(fromGroup)showManualDuplicateGroup(group,number,index/12);else showRealDuplicates();};
        FrameLayout frame=new FrameLayout(this);frame.setBackground(round(BG,14));frame.setClipToOutline(true);android.widget.ImageView image=new android.widget.ImageView(this);image.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);image.setContentDescription(item.name);frame.addView(image,new FrameLayout.LayoutParams(-1,-1));loadDupThumb(image,item,1024,gen);add(body,frame,-1,dp(previewHeightDp(false)));
        final float[] pan={0,0},last={0,0},start={0,0};final boolean[] multi={false};
        Runnable clamp=()->{float scale=image.getScaleX(),maxX=Math.max(0,(scale-1)*image.getWidth()/2f),maxY=Math.max(0,(scale-1)*image.getHeight()/2f);pan[0]=Math.max(-maxX,Math.min(maxX,pan[0]));pan[1]=Math.max(-maxY,Math.min(maxY,pan[1]));image.setTranslationX(pan[0]);image.setTranslationY(pan[1]);};
        android.view.ScaleGestureDetector detector=new android.view.ScaleGestureDetector(this,new android.view.ScaleGestureDetector.SimpleOnScaleGestureListener(){@Override public boolean onScale(android.view.ScaleGestureDetector d){multi[0]=true;float scale=Math.max(1f,Math.min(3f,image.getScaleX()*d.getScaleFactor()));image.setScaleX(scale);image.setScaleY(scale);clamp.run();return true;}});
        image.setOnTouchListener((v,e)->{detector.onTouchEvent(e);switch(e.getActionMasked()){
            case android.view.MotionEvent.ACTION_DOWN:start[0]=last[0]=e.getRawX();start[1]=last[1]=e.getRawY();multi[0]=false;v.getParent().requestDisallowInterceptTouchEvent(image.getScaleX()>1.01f);return true;
            case android.view.MotionEvent.ACTION_POINTER_DOWN:multi[0]=true;v.getParent().requestDisallowInterceptTouchEvent(true);return true;
            case android.view.MotionEvent.ACTION_POINTER_UP:last[0]=e.getRawX();last[1]=e.getRawY();return true;
            case android.view.MotionEvent.ACTION_MOVE:if(e.getPointerCount()==1&&image.getScaleX()>1.01f&&!detector.isInProgress()){pan[0]+=e.getRawX()-last[0];pan[1]+=e.getRawY()-last[1];clamp.run();}last[0]=e.getRawX();last[1]=e.getRawY();return true;
            case android.view.MotionEvent.ACTION_UP:v.getParent().requestDisallowInterceptTouchEvent(false);float dx=e.getRawX()-start[0],dy=e.getRawY()-start[1];if(!multi[0]&&image.getScaleX()<=1.01f&&Math.abs(dx)>dp(65)&&Math.abs(dx)>Math.abs(dy)*1.5f){int target=index+(dx<0?1:-1);if(target>=0&&target<group.items.size())showManualDuplicatePreview(group,number,target,fromGroup);}else if(!multi[0]&&Math.abs(dx)<dp(8)&&Math.abs(dy)<dp(8))v.performClick();return true;
            case android.view.MotionEvent.ACTION_CANCEL:v.getParent().requestDisallowInterceptTouchEvent(false);return true;default:return true;}});
        duplicatePager(body,index,group.items.size(),()->showManualDuplicatePreview(group,number,index-1,fromGroup),()->showManualDuplicatePreview(group,number,index+1,fromGroup));add(body,txt(item.name,17,INK,700),-1,-2);space(body,8);
        LinearLayout details=column();details.setBackground(round(BG,14));pad(details,12,8);String[][] data={{"Size",scanBytes(item.bytes)},{"Resolution",duplicateResolution(item)},{"Format",item.mime==null||item.mime.isEmpty()?tr("Unknown"):item.mime},{"Folder",item.path==null?tr("Unknown"):item.path}};
        for(int n=0;n<data.length;n++){if(n>0)thinRule(details);LinearLayout line=row();line.setMinimumHeight(dp(42));weight(line,txt(data[n][0],12,GRAY,500));TextView value=txt(data[n][1],12,INK,600);value.setMaxWidth(dp(170));add(line,value,-2,-2);add(details,line,-1,-2);}add(body,details,-1,-2);space(body,9);
        if(item.protectedItem)add(body,txt("Retained or protected copy — cannot be selected.",12,GREEN,500),-1,-2);
        else{
            String id=item.uri.toString();LinearLayout actions=row();TextView keep=centered("",13,BLUE,600),choose=centered("",13,Color.WHITE,600);
            Runnable sync=()->{keep.setText(tr(duplicateSessionKeep.contains(id)?"Remove keep mark":"Keep photo"));choose.setText(tr(realDupSelected.contains(id)?"Deselect":"Select"));choose.setEnabled(duplicateSelectable(item));choose.setAlpha(choose.isEnabled()?1f:.45f);};
            tap(keep,PALE,12,()->{if(!duplicateSessionKeep.remove(id)){duplicateSessionKeep.add(id);realDupSelected.remove(id);}sync.run();});
            tap(choose,BLUE,12,()->{toggleDuplicate(item);sync.run();});
            addPreviewActions(root,actions,keep,choose);sync.run();
        }
        homeAction(root,"Done",true,back);presentManualPhotoPreview(root,back);
    }

    private FrameLayout manualDuplicateTile(SmartMediaScan.Item item,int generation,boolean original,Runnable changed){
        FrameLayout tile=new FrameLayout(this){
            @Override protected void onMeasure(int widthSpec,int heightSpec){int w=View.MeasureSpec.getSize(widthSpec);super.onMeasure(widthSpec,View.MeasureSpec.makeMeasureSpec(Math.max(dp(78),Math.round(w*.92f)),View.MeasureSpec.EXACTLY));}
        };
        tile.setBackground(round(PALE,9));FluidCleanOverlay.mark(tile,item.uri.toString());tile.setClipToOutline(true);android.widget.ImageView image=new android.widget.ImageView(this);image.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);image.setContentDescription(item.name+", "+tr("Photo preview"));image.setOnClickListener(v->showRealPhoto(item));tile.addView(image,new FrameLayout.LayoutParams(-1,-1));loadDupThumb(image,item,256,generation);
        FrameLayout hit=new FrameLayout(this);FrameLayout.LayoutParams hp=new FrameLayout.LayoutParams(dp(44),dp(44),Gravity.TOP|Gravity.END);tile.addView(hit,hp);
        FrameLayout badge=new FrameLayout(this);FrameLayout.LayoutParams bp=new FrameLayout.LayoutParams(dp(24),dp(24),Gravity.TOP|Gravity.END);bp.topMargin=dp(5);bp.rightMargin=dp(5);hit.addView(badge,bp);
        if(item.protectedItem){badge.setBackground(round(Color.WHITE,12));badge.addView(new Glyph(this,"lock",0xff555555),new FrameLayout.LayoutParams(dp(15),dp(15),Gravity.CENTER));hit.setContentDescription(item.name+", "+tr("Protected"));
            TextView keep=centered(original?"Keep original":"Protected",10,Color.WHITE,600);keep.setBackground(round(0xdd172b24,5));FrameLayout.LayoutParams label=new FrameLayout.LayoutParams(-1,dp(20),Gravity.BOTTOM);label.setMargins(dp(4),0,dp(4),dp(4));tile.addView(keep,label);
        }else{
            Runnable render=()->{boolean chosen=realDupSelected.contains(item.uri.toString());badge.removeAllViews();badge.setBackground(round(chosen?BLUE:Color.WHITE,12));badge.addView(new Glyph(this,chosen?"selected":"unselected",chosen?BLUE:0xff929292),new FrameLayout.LayoutParams(dp(22),dp(22),Gravity.CENTER));hit.setSelected(chosen);hit.setContentDescription(item.name+", "+tr(chosen?"Selected":"Not selected"));};
            hit.setOnClickListener(v->{String id=item.uri.toString();if(!realDupSelected.remove(id)){if(realDupSelected.size()>=DuplicateApproval.MAX_BATCH){folderToast("Select up to 100 photos at a time");return;}realDupSelected.add(id);}render.run();changed.run();});markNavigationRole(hit);render.run();
        }return tile;
    }
    private LinearLayout duplicateTile(SmartMediaScan.Item item,int generation,Runnable changed){
        LinearLayout tile=column();tile.setBackground(round(WHITE,10));tile.setClipToOutline(true);
        android.widget.ImageView image=new android.widget.ImageView(this);image.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);image.setBackgroundColor(PALE);
        image.setContentDescription(item.name);image.setOnClickListener(v->showRealPhoto(item));add(tile,image,-1,dp(86));loadDupThumb(image,item,256,generation);
        TextView select=centered("",11,GRAY,600);add(tile,select,-1,dp(36));
        Runnable refresh=()->{boolean chosen=realDupSelected.contains(item.uri.toString());select.setText(item.protectedItem?tr("Keep"):((chosen?"✓ ":"")+scanBytes(item.bytes)));
            select.setTextColor(item.protectedItem?GREEN:chosen?Color.WHITE:GRAY);select.setBackground(round(item.protectedItem?surface(0xffe8f6ec):chosen?BLUE:BG,8));
            select.setContentDescription(item.name+", "+tr(item.protectedItem?"Keep":chosen?"Selected":"Not selected"));};
        select.setClickable(!item.protectedItem);select.setEnabled(!item.protectedItem);select.setOnClickListener(v->{
            String id=item.uri.toString();if(!realDupSelected.remove(id)){if(realDupSelected.size()>=DuplicateApproval.MAX_BATCH){folderToast("Select up to 100 photos at a time");return;}realDupSelected.add(id);}refresh.run();changed.run();});
        refresh.run();return tile;
    }
    private void updateDuplicateFooter(TextView count,TextView amount,TextView review){
        count.setText(realDupSelected.size()+" "+tr("photos selected"));amount.setText(scanBytes(duplicateSelectedBytes()));
        review.setEnabled(!realDupSelected.isEmpty());review.setAlpha(realDupSelected.isEmpty()?.45f:1f);
    }
    private volatile android.os.CancellationSignal thumbnailSignal=new android.os.CancellationSignal();
    private int nextThumbGeneration(){++dupThumbGeneration;thumbnailSignal.cancel();thumbnailSignal=new android.os.CancellationSignal();PreviewWork.clear(dupThumbs);return dupThumbGeneration;}
    @Override public void onTrimMemory(int level){super.onTrimMemory(level);if(level>=android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW){dupCache.evictAll();nextThumbGeneration();}}
    @Override public void onLowMemory(){super.onLowMemory();dupCache.evictAll();nextThumbGeneration();}
    private boolean thumbAccess(SmartMediaScan.Item item){return item.image?SmartMediaScan.hasPhotoAccess(this):SmartMediaScan.hasVideoAccess(this);}
    private void loadDupThumb(android.widget.ImageView image,SmartMediaScan.Item item,int requestedSize,int generation){
        if(!image.isAttachedToWindow()){image.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){public void onViewAttachedToWindow(View v){image.removeOnAttachStateChangeListener(this);loadDupThumb(image,item,requestedSize,generation);}public void onViewDetachedFromWindow(View v){}});return;}
        final Runtime heap=Runtime.getRuntime();final int size=PreviewWork.adaptiveEdge(requestedSize,heap.maxMemory(),PreviewWork.remainingHeap(heap.maxMemory(),heap.totalMemory(),heap.freeMemory()));final android.os.CancellationSignal cancellation=thumbnailSignal;
        if(generation!=dupThumbGeneration||!thumbAccess(item))return;
        String key=item.uri.toString()+":"+item.storeVersion+":"+item.addedGeneration+":"+item.modified+":"+item.bytes+":"+item.generation+":"+size;android.graphics.Bitmap cached=dupCache.get(key);if(cached!=null){image.setImageBitmap(cached);return;}
        try{dupThumbs.execute(()->{
            if(cancellation.isCanceled()||generation!=dupThumbGeneration||!thumbAccess(item))return;
            // Earlier queued work may already have decoded this exact media revision.
            final android.graphics.Bitmap ready=dupCache.get(key);
            if(ready!=null){runOnUiThread(()->{if(!cancellation.isCanceled()&&generation==dupThumbGeneration&&!isDestroyed()&&thumbAccess(item)&&image.isAttachedToWindow())image.setImageBitmap(ready);});return;}
            if(!PreviewWork.canDecode(PreviewWork.remainingHeap(heap.maxMemory(),heap.totalMemory(),heap.freeMemory())))return;android.graphics.Bitmap bitmap=null;
            try{
                if(android.os.Build.VERSION.SDK_INT>=29)bitmap=getContentResolver().loadThumbnail(item.uri,new android.util.Size(size,size),cancellation);
                else if(!item.image){
                    if(android.os.Build.VERSION.SDK_INT>=27){android.media.MediaMetadataRetriever retriever=new android.media.MediaMetadataRetriever();try{retriever.setDataSource(this,item.uri);bitmap=retriever.getScaledFrameAtTime(-1,android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC,size,size);}finally{retriever.release();}}
                }else{
                    android.graphics.BitmapFactory.Options opts=new android.graphics.BitmapFactory.Options();opts.inJustDecodeBounds=true;
                    try(java.io.InputStream in=getContentResolver().openInputStream(item.uri)){android.graphics.BitmapFactory.decodeStream(in,null,opts);}
                    if(!PreviewWork.bitmapBudget(opts.outWidth,opts.outHeight,size,PreviewWork.remainingHeap(heap.maxMemory(),heap.totalMemory(),heap.freeMemory()))||cancellation.isCanceled())return;int factor=PreviewWork.sampleSize(opts.outWidth,opts.outHeight,size);
                    opts.inSampleSize=factor;opts.inJustDecodeBounds=false;try(java.io.InputStream in=getContentResolver().openInputStream(item.uri)){bitmap=android.graphics.BitmapFactory.decodeStream(in,null,opts);}
                }
            }catch(Exception|OutOfMemoryError ignored){}
            if(bitmap==null)return;if(cancellation.isCanceled()){bitmap.recycle();return;}final android.graphics.Bitmap loaded=bitmap;
            runOnUiThread(()->{if(cancellation.isCanceled()||generation!=dupThumbGeneration||isDestroyed()||!thumbAccess(item)||!image.isAttachedToWindow()){loaded.recycle();return;}if(loaded.getByteCount()<=dupCache.maxSize()/2)dupCache.put(key,loaded);image.setImageBitmap(loaded);});
        });}catch(java.util.concurrent.RejectedExecutionException ignored){}
    }
    private void showRealPhoto(SmartMediaScan.Item item){
        LinearLayout content=column();pad(content,12,12);android.widget.ImageView image=new android.widget.ImageView(this);image.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);image.setBackgroundColor(BG);
        add(content,image,-1,dp(300));space(content,8);add(content,txt(item.name+" · "+scanBytes(item.bytes),13,INK,500),-1,-2);
        loadDupThumb(image,item,1024,dupThumbGeneration);
        if(homePhotoCategory!=0&&homePlanSheet!=null){homePhotoPreview=true;LinearLayout page=column();LinearLayout body=scanBody(page);add(body,content,-1,-2);scanButton(page,"Done",true,this::populateHomeGallery);presentHomeWorkspace(page,"Photo preview",true,false);}else privacyDialog().setTitle(tr(item.protectedItem?"Keep":"Photo preview")).setView(content).setPositiveButton(tr("Done"),null).show();
    }
    private void showDuplicateGroup(SmartMediaScan.DuplicateGroup group){
        if(homePhotoCategory==1&&homePlanSheet!=null){showHomeDuplicateGroup(group,0);return;}
        // Native multi-choice dialog exposes every member without unbounded thumbnail allocations.
        String[] labels=new String[group.items.size()];boolean[] checked=new boolean[labels.length];
        for(int i=0;i<labels.length;i++){SmartMediaScan.Item item=group.items.get(i);labels[i]=(item.protectedItem?tr("Keep")+" · ":"")+item.name+" · "+scanBytes(item.bytes);checked[i]=realDupSelected.contains(item.uri.toString());}
        AlertDialog dialog=privacyDialog().setTitle(tr("Duplicate group")).setMultiChoiceItems(labels,checked,(d,index,value)->{
            SmartMediaScan.Item item=group.items.get(index);String key=item.uri.toString();
            if(item.protectedItem||(value&&!realDupSelected.contains(key)&&realDupSelected.size()>=DuplicateApproval.MAX_BATCH)){
                ((AlertDialog)d).getListView().setItemChecked(index,false);return;
            }
            if(value)realDupSelected.add(key);else realDupSelected.remove(key);
        }).setPositiveButton(tr("Done"),null).create();dialog.setOnDismissListener(d->showRealDuplicates());dialog.show();
    }
    private void showRealDuplicateReview(){
        if(homePhotoCategory!=0){leaveHomePhotos(true);return;}
        if(scanResult==null||realDupSelected.isEmpty()){showRealDuplicates();return;}
        realDupReview=true;LinearLayout root=scanShell("Review cleanup",this::showRealDuplicates),body=scanBody(root);
        add(body,txt(realDupSelected.size()+" "+tr("photos selected"),22,INK,700),-1,-2);space(body,6);add(body,txt(scanBytes(duplicateSelectedBytes()),24,BLUE,600),-1,-2);space(body,12);
        add(body,txt("Move only verified duplicate copies to the system trash. Space may not be freed until trash is emptied.",14,GRAY,400),-1,-2);space(body,14);
        LinearLayout items=card();int n=0;for(SmartMediaScan.Item i:scanResult.groups.get(0))if(realDupSelected.contains(i.uri.toString())){
            if(n++>0)thinRule(items);LinearLayout line=row();line.setMinimumHeight(dp(48));TextView name=txt(i.name,13,INK,500);name.setMaxLines(2);weight(line,name);gap(line,6);add(line,txt(scanBytes(i.bytes),12,GRAY,400),-2,-2);add(items,line,-1,-2);
        }add(body,items,-1,-2);
        if(android.os.Build.VERSION.SDK_INT>=30)scanButton(root,"Move to trash",true,this::recheckDuplicateTrash);
        else{space(body,12);add(body,txt("System trash approval requires Android 11 or later. Review only on this device.",13,GRAY,400),-1,-2);scanButton(root,"Done",true,this::showRealDuplicates);}
        presentAgentFinalApproval(root,"Approve duplicate cleanup",this::showRealDuplicates);
    }
    private boolean manualMedia(){return manualDuplicates||manualSimilar||manualVideos||manualShots;}
    private void clearFluid(){fluidHandler.removeCallbacksAndMessages(null);fluidAnimating=false;if(fluidOverlay!=null){fluidOverlay.dispose();fluidOverlay=null;}}
    private void lockCleanWorkspace(){if(duplicateSheet!=null)duplicateSheet.setWorkspaceLocked(true);}
    private void unlockCleanWorkspace(){if(duplicateSheet!=null)duplicateSheet.setWorkspaceLocked(false);}
    private FrameLayout fluidHost(){return duplicateSheet!=null&&(manualMedia()||manualLargeWorkspace()||manualUnused)?duplicateSheet.effectHost():findViewById(android.R.id.content);}
    private void fluidStatus(String message){
        FrameLayout content=fluidHost();
        if(content==null)return;
        if(fluidOverlay==null||fluidOverlay.getParent()!=content){clearFluid();fluidOverlay=new FluidCleanOverlay(this,manualManageFiles);content.addView(fluidOverlay,new FrameLayout.LayoutParams(-1,-1));}
        fluidHandler.removeCallbacksAndMessages(null);fluidOverlay.setClickable(true);fluidOverlay.setFocusable(true);fluidOverlay.status(tr(message));
    }
    private void fluidSuccess(java.util.Set<String> ids,String message,Runnable next){fluidSuccess(ids,message,false,next);}
    private void fluidSuccess(java.util.Set<String> ids,String message,boolean complete,Runnable next){
        fluidStatus(message);FrameLayout content=fluidHost();
        if(fluidOverlay==null||content==null||ids.isEmpty()){next.run();return;}
        fluidAnimating=true;fluidOverlay.success(content,ids,tr(message),complete,()->{fluidAnimating=false;next.run();});
    }
    private void fluidNotice(String message){clearFluid();FrameLayout host=fluidHost();if(host==null)return;fluidOverlay=new FluidCleanOverlay(this);host.addView(fluidOverlay,new FrameLayout.LayoutParams(-1,-1));final FluidCleanOverlay current=fluidOverlay;current.quietNotice(tr(message));current.setClickable(false);current.setFocusable(false);fluidHandler.postDelayed(()->{if(fluidOverlay==current)clearFluid();},2300);}
    private void renderManualMedia(){
        clearFluid();if(manualDuplicates)showRealDuplicates();else if(manualSimilar)showRealSimilar();else if(manualVideos)showRealVideos();else if(manualShots)showRealScreenshots();
    }
    private void restoreFluidMediaSurface(){
        if(scanResult!=null)return;scanResult=new SmartMediaScan.Result();scanResult.partial=true;scanResult.limited=true;renderManualMedia();
    }
    private void refreshFluidMedia(String message){
        fluidRefreshing=true;fluidStatus("Refreshing results");final boolean videos=manualVideos;
        final SmartMediaScan job=new SmartMediaScan(this,prefs,protectedFiles,protectedFolders);runningScan=job;
        final boolean exactOnly=manualDuplicates||manualShots;
        new Thread(()->{SmartMediaScan.Result fresh;try{fresh=videos?job.runVideos((stage,done,total)->{}):exactOnly?job.runExactAndScreenshots((stage,done,total)->{}):job.runPhotos((stage,done,total)->{});}catch(Exception|OutOfMemoryError e){fresh=new SmartMediaScan.Result();fresh.partial=true;fresh.limited=true;}final SmartMediaScan.Result updated=fresh;
            runOnUiThread(()->{if(isDestroyed()||isFinishing()||runningScan!=job)return;runningScan=null;fluidRefreshing=false;verifyingCleanup=false;mediaVerificationPending=false;cleanupReceipt=null;scanResult=updated;realDupSelected.clear();realSimilarSelected.clear();realVideoSelected.clear();shotSelected.clear();if(!overviewForeground){showTools();return;}renderManualMedia();fluidNotice(message);});
        },"Clenova-fluid-refresh").start();
    }
    private void cancelDuplicateSafety(){if(!duplicateRechecking)return;if(runningScan!=null){runningScan.cancel();runningScan=null;}duplicateRechecking=false;realDupReview=false;clearFluid();showRealDuplicates();}
    private void showDuplicateWaiting(){
        duplicateRechecking=false;
        if(duplicateSheet==null)restoreFluidMediaSurface();
        if(duplicateSheet!=null)duplicateSheet.setWorkspaceLocked(true);
        fluidStatus("Waiting for Android");
    }
    private void recheckManualDuplicateSheet(){
        if(duplicateSheet==null||scanResult==null||runningScan!=null||dupTrashPending||verifyingCleanup||!overviewForeground||android.os.Build.VERSION.SDK_INT<30||!HomePlanPolicy.validCount(realDupSelected.size())||!ToolAccess.has(this,ToolAccess.PHOTOS))return;
        final int mask=ToolAccess.mediaMask(this);final SmartMediaScan.Result before=scanResult;final java.util.Set<String> selected=new java.util.HashSet<>(realDupSelected);
        if(!java.util.Collections.disjoint(selected,duplicateSessionKeep)){pruneManualDuplicateSelection();showRealDuplicates();folderToast("Selection changed. Review again.");return;}
        final SmartMediaScan job=new SmartMediaScan(this,prefs,protectedFiles,protectedFolders);runningScan=job;realDupReview=true;duplicateRechecking=true;lockCleanWorkspace();fluidStatus("Checking safety");
        new Thread(()->{try{
            SmartMediaScan.Result fresh=job.runExactAndScreenshots((stage,done,total)->{if(done!=total&&done%64!=0)return;runOnUiThread(()->{if(runningScan==job&&duplicateRechecking&&!isDestroyed()&&fluidOverlay!=null)fluidOverlay.status(tr("Checking safety"));});});
            runOnUiThread(()->{if(runningScan==job&&duplicateRechecking&&!isDestroyed()&&fluidOverlay!=null)fluidOverlay.status(tr("Verifying selection"));});
            java.util.List<android.net.Uri> approved=DuplicateApproval.verified(before,fresh,selected);
            runOnUiThread(()->{if(runningScan!=job||isFinishing()||isDestroyed())return;runningScan=null;duplicateRechecking=false;
                if(!overviewForeground){unlockCleanWorkspace();showTools();return;}
                if(!ToolAccess.has(this,ToolAccess.PHOTOS)||!AccessDecision.sameScope(mask,ToolAccess.mediaMask(this),ToolAccess.PHOTOS)||!HomePlanPolicy.completeBatch(selected.size(),approved.size(),new java.util.HashSet<>(approved).size())||!selected.equals(realDupSelected)||!java.util.Collections.disjoint(selected,duplicateSessionKeep)){unlockCleanWorkspace();clearFluid();realDupSelected.clear();scanResult=null;openRealDuplicates(false);folderToast("Files or access changed. Review again.");return;}
                try{java.util.Map<String,Integer> categories=new java.util.HashMap<>();for(android.net.Uri uri:approved)categories.put(uri.toString(),0);
                    cleanupReceipt=CleanupReceipt.capture(this,"Duplicate photos",approved,fresh.groups.get(0),categories);
                    android.app.PendingIntent pending=android.provider.MediaStore.createTrashRequest(getContentResolver(),approved,true);dupTrashPending=true;showDuplicateWaiting();pendingTrashRequest=REQUEST_DUP_TRASH;startIntentSenderForResult(pending.getIntentSender(),REQUEST_DUP_TRASH,null,0,0,0);
                }catch(Exception e){dupTrashPending=false;cleanupReceipt=null;showRealDuplicates();folderToast("Could not open Android trash approval");}
            });
        }catch(Exception|OutOfMemoryError e){runOnUiThread(()->{if(runningScan!=job||isDestroyed()||isFinishing())return;runningScan=null;duplicateRechecking=false;showRealDuplicates();folderToast("Safety recheck failed. No files removed.");});}},"Clenova-duplicate-sheet-recheck").start();
    }
    private void recheckDuplicateTrash(){
        if(agentTaskOrigin){if(!overviewForeground||!liveNativeAgentSession()){dismissAgentApproval();showAgent();return;}dismissAgentApproval();}
        if(manualDuplicates&&homePhotoCategory==0){recheckManualDuplicateSheet();return;}
        if(homePhotoCategory!=0)return;
        if(android.os.Build.VERSION.SDK_INT<30||runningScan!=null||dupTrashPending||verifyingCleanup||scanResult==null||realDupSelected.isEmpty()||!overviewForeground)return;
        final int accessAtStart=ToolAccess.mediaMask(this);final SmartMediaScan.Result before=scanResult;final java.util.Set<String> selected=new java.util.HashSet<>(realDupSelected);
        final SmartMediaScan job=new SmartMediaScan(this,prefs,protectedFiles,protectedFolders);runningScan=job;
        realDupReview=true;
        if(manualDuplicates)fluidStatus("Checking selected photos");else{
        LinearLayout root=scanShell("Review cleanup",()->{job.cancel();runningScan=null;showRealDuplicates();}),body=scanBody(root);
        add(body,centered("Rechecking duplicate safety",20,INK,600),-1,-2);space(body,12);
        android.widget.ProgressBar spinner=new android.widget.ProgressBar(this);add(body,spinner,dp(42),dp(42));
        scanButton(root,"Cancel",false,()->{job.cancel();runningScan=null;showRealDuplicates();});setContentView(root);}
        new Thread(()->{
            try{
                SmartMediaScan.Result fresh=job.runExactAndScreenshots((stage,done,total)->{});java.util.List<android.net.Uri> approved=DuplicateApproval.verified(before,fresh,selected);
                runOnUiThread(()->{
                    if(runningScan!=job||isDestroyed()||isFinishing())return;runningScan=null;
                    if(agentTaskOrigin&&(!overviewForeground||!liveNativeAgentSession())){showAgent();return;}
                    if(!ToolAccess.has(this,ToolAccess.PHOTOS)||!AccessDecision.sameScope(accessAtStart,ToolAccess.mediaMask(this),ToolAccess.PHOTOS)){scanResult=null;realDupSelected.clear();openRealDuplicates(false);folderToast("Media access changed. Review again.");return;}
                if(!HomePlanPolicy.completeBatch(selected.size(),approved.size(),new java.util.HashSet<>(approved).size())||!selected.equals(realDupSelected)){java.util.Arrays.fill(scanSelected,false);dupCache.evictAll();scanResult=fresh;realDupSelected.clear();showRealDuplicates();folderToast("Files or protection changed. Review again.");return;}
                    try{
                        android.app.PendingIntent pending=android.provider.MediaStore.createTrashRequest(getContentResolver(),approved,true);
                        cleanupReceipt=CleanupReceipt.capture(this,"Duplicate photos",approved,fresh.groups.get(0));dupTrashPending=true;pendingTrashRequest=REQUEST_DUP_TRASH;startIntentSenderForResult(pending.getIntentSender(),REQUEST_DUP_TRASH,null,0,0,0);
                    }catch(Exception e){dupTrashPending=false;cleanupReceipt=null;showRealDuplicates();folderToast("Could not open Android trash approval");}
                });
            }catch(Exception|OutOfMemoryError e){runOnUiThread(()->{if(runningScan!=job||isDestroyed())return;runningScan=null;showRealDuplicates();folderToast("Safety recheck failed");});}
        },"Clenova-duplicate-recheck").start();
    }

    private void openRealSimilar(boolean fromResults){
        similarFromResults=fromResults;realSimilarPage=0;similarAll=manualSimilar;realSimilarSelected.clear();if(!manualSimilar)realSimilarKeep.clear();
        if(scanResult!=null&&scanResult.similarScanned){showRealSimilar();return;}
        similarAfterScan=true;dupAfterScan=false;videoAfterScan=false;shotAfterScan=false;requestSmartScan();
    }
    private void leaveRealSimilar(){
        if(manualSimilar){if(dupTrashPending||verifyingCleanup)return;if(runningScan!=null){runningScan.cancel();runningScan=null;}clearScanRequest();}
        if(homePhotoCategory!=0){leaveHomePhotos(false);return;}
        realSimilarVisible=false;realSimilarReview=false;nextThumbGeneration();realSimilarSelected.clear();realSimilarKeep.clear();
        if(manualSimilar){showTools();return;}
        if(similarFromResults&&scanResult!=null)showScanResults();else if(agentTaskOrigin)showAgent();else showClean();
    }
    private long similarBytes(){long bytes=0;if(scanResult!=null)for(SmartMediaScan.Item item:scanResult.groups.get(3))if(realSimilarSelected.contains(item.uri.toString()))bytes+=item.bytes;return bytes;}
    private void similarFooter(TextView count,TextView amount,TextView action){
        count.setText(realSimilarSelected.size()+" "+tr("photos selected"));amount.setText(scanBytes(similarBytes()));
        action.setEnabled(!realSimilarSelected.isEmpty());action.setAlpha(realSimilarSelected.isEmpty()?.45f:1f);
    }
    private void showRealSimilar(){
        dismissSimilarPreviewSheet();clearFluid();
        if(scanResult==null){if(manualSimilar)showTools();else showClean();return;}
        realSimilarVisible=true;realSimilarReview=false;realDupVisible=false;scanVisible=false;scanReviewVisible=false;int generation=nextThumbGeneration();
        if(manualSimilar&&homePhotoCategory==0){showManualSimilar(generation);return;}
        LinearLayout root=scanShell("Similar photos",this::leaveRealSimilar),body=scanBody(root);
        if(homePhotoCategory==2){showHomePhotoGroups(root,body,generation,true);return;}
        LinearLayout hero=card(),summary=row(),labels=column();add(labels,txt("Potential space to recover",13,GRAY,400),-1,-2);space(labels,6);
        add(labels,txt(scanBytes(scanResult.bytes(3)),32,INK,700),-1,-2);space(labels,5);add(labels,txt(scanResult.groups.get(3).size()+" "+tr("similar photos")+" · "+scanResult.similarGroups.size()+" "+tr("groups"),12,GRAY,400),-1,-2);weight(summary,labels);
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,18));mark.addView(new Glyph(this,"images",BLUE),new FrameLayout.LayoutParams(dp(33),dp(33),Gravity.CENTER));add(summary,mark,dp(64),dp(64));add(hero,summary,-1,-2);space(hero,12);thinRule(hero);space(hero,10);
        add(hero,txt(scanResult.similarGroups.size()+" "+tr("best shots recommended"),13,BLUE,600),-1,-2);add(body,hero,-1,-2);space(body,13);
        LinearLayout tabs=row();tabs.setBackground(round(surface(0xffe7e7ec),15));pad(tabs,4,4);
        for(int j=0;j<2;j++){final boolean all=j==1;TextView tab=centered(all?"All photos":"Smart picks",14,similarAll==all?INK:GRAY,600);tap(tab,similarAll==all?WHITE:surface(0xffe7e7ec),12,()->{similarAll=all;realSimilarPage=0;showRealSimilar();});tabs.addView(tab,new LinearLayout.LayoutParams(0,dp(40),1f));}add(body,tabs,-1,-2);space(body,12);
        add(body,txt("Similar groups",18,INK,600),-1,-2);space(body,7);
        add(body,txt("Similar photos are not identical. Review each one before selecting it.",12,GRAY,400),-1,-2);space(body,9);
        java.util.List<SimilarPhotoScan.Group> groups=new java.util.ArrayList<>();
        for(SimilarPhotoScan.Group g:scanResult.similarGroups){boolean candidate=false;for(SmartMediaScan.Item i:g.items)if(SimilarPhotoScan.candidate(g,i)&&!realSimilarKeep.contains(i.uri.toString()))candidate=true;if(similarAll||candidate)groups.add(g);}
        int pages=Math.max(1,(groups.size()+3)/4);realSimilarPage=Math.max(0,Math.min(realSimilarPage,pages-1));
        TextView count=txt("",12,GRAY,400),amount=txt("",22,INK,700),review=centered("Review & clean",14,Color.WHITE,600);
        TextView clear=centered("Deselect all",13,BLUE,600);tap(clear,BG,8,()->{realSimilarSelected.clear();showRealSimilar();});add(body,clear,-1,dp(40));
        if(groups.isEmpty()){LinearLayout empty=card();add(empty,centered(scanResult.similarScanned?"No similar photo suggestions":"Photo access needed",17,INK,600),-1,-2);space(empty,7);add(empty,centered("Only visually close photos in the same folder and time window are grouped.",13,GRAY,400),-1,-2);add(body,empty,-1,-2);}
        for(int n=realSimilarPage*4;n<Math.min(groups.size(),(realSimilarPage+1)*4);n++){
            SimilarPhotoScan.Group g=groups.get(n);LinearLayout group=card();pad(group,12,12);
            add(group,txt(tr("Group")+" "+(n+1)+" · "+g.items.size()+" "+tr("photos"),15,INK,600),-1,-2);space(group,10);
            add(group,similarImage(g,g.best,generation,dp(160),true,()->similarFooter(count,amount,review)), -1,-2);space(group,8);
            add(group,txt("Suggested using sharpness, lighting and resolution estimates.",12,GRAY,400),-1,-2);space(group,10);
            java.util.List<SmartMediaScan.Item> others=new java.util.ArrayList<>();for(SmartMediaScan.Item i:g.items)if(i!=g.best)others.add(i);
            for(int start=0;start<others.size();start+=2){LinearLayout row=row();row.setGravity(Gravity.TOP);for(int col=0;col<2;col++){if(col>0)gap(row,8);int index=start+col;
                if(index>=others.size()){row.addView(new View(this),new LinearLayout.LayoutParams(0,1,1f));continue;}
                row.addView(similarImage(g,others.get(index),generation,dp(106),false,()->similarFooter(count,amount,review)),new LinearLayout.LayoutParams(0,-2,1f));
            }add(group,row,-1,-2);space(group,8);}
            TextView compare=centered("Compare photos",14,BLUE,600);tap(compare,PALE,12,()->compareSimilar(g,0));add(group,compare,-1,dp(44));add(body,group,-1,-2);space(body,12);
        }
        if(pages>1){LinearLayout pager=row();TextView prev=centered("Previous",13,BLUE,600),next=centered("Next",13,BLUE,600);
            tap(prev,WHITE,12,()->{realSimilarPage--;showRealSimilar();});prev.setEnabled(realSimilarPage>0);prev.setAlpha(realSimilarPage>0?1:.4f);
            tap(next,WHITE,12,()->{realSimilarPage++;showRealSimilar();});next.setEnabled(realSimilarPage+1<pages);next.setAlpha(realSimilarPage+1<pages?1:.4f);
            weight(pager,prev);weight(pager,centered((realSimilarPage+1)+" / "+pages,13,GRAY,400));weight(pager,next);add(body,pager,-1,dp(48));}
        if(scanResult.partial||scanResult.limited){space(body,8);add(body,txt("Partial scan results",12,GRAY,500),-1,-2);}
        LinearLayout footer=row();footer.setBackground(round(WHITE,18));pad(footer,13,10);LinearLayout selected=column();add(selected,count,-1,-2);space(selected,4);add(selected,amount,-1,-2);weight(footer,selected);gap(footer,8);tap(review,BLUE,24,this::showRealSimilarReview);review.setPadding(dp(13),0,dp(13),0);add(footer,review,-2,dp(46));add(root,footer,-1,-2);space(root,7);add(root,centered("Your memories. Your choice.",12,GRAY,400),-1,-2);similarFooter(count,amount,review);setContentView(root);
    }
    private java.util.List<SmartMediaScan.Item> similarOrdered(SimilarPhotoScan.Group group){
        java.util.List<SmartMediaScan.Item> ordered=new java.util.ArrayList<>();if(group.best!=null)ordered.add(group.best);for(SmartMediaScan.Item item:group.items)if(item!=group.best)ordered.add(item);return ordered;
    }
    private boolean similarSelectable(SimilarPhotoScan.Group group,SmartMediaScan.Item item){return manualPhotoIdentity(item)&&SimilarPhotoScan.candidate(group,item)&&!realSimilarKeep.contains(item.uri.toString());}
    private boolean similarSelectable(SmartMediaScan.Item item){return manualPhotoIdentity(item)&&!item.protectedItem&&!realSimilarKeep.contains(item.uri.toString())&&scanResult!=null&&scanResult.groups.get(3).contains(item);}
    private int manualSimilarCount(){int count=0;for(SmartMediaScan.Item item:scanResult.groups.get(3))if(similarSelectable(item))count++;return count;}
    private long manualSimilarBytes(){long bytes=0;for(SmartMediaScan.Item item:scanResult.groups.get(3))if(similarSelectable(item))bytes+=Math.max(0,item.bytes);return bytes;}
    private void pruneManualSimilarSelection(){if(scanResult==null){realSimilarSelected.clear();return;}java.util.Set<String> eligible=new java.util.HashSet<>();for(SmartMediaScan.Item item:scanResult.groups.get(3))if(similarSelectable(item))eligible.add(item.uri.toString());realSimilarSelected.retainAll(eligible);}
    private void toggleSimilar(SimilarPhotoScan.Group group,SmartMediaScan.Item item){
        if(!similarSelectable(group,item)||dupTrashPending||verifyingCleanup||runningScan!=null)return;String id=item.uri.toString();
        if(!realSimilarSelected.remove(id)){if(realSimilarSelected.size()>=DuplicateApproval.MAX_BATCH){folderToast("Select up to 100 photos at a time");return;}realSimilarSelected.add(id);}
    }
    private void refreshSimilarPhotos(){if(runningScan!=null||dupTrashPending||verifyingCleanup)return;scanResult=null;realSimilarVisible=false;openRealSimilar(false);}
    private void showManualSimilar(int generation){
        pruneManualSimilarSelection();final int available=manualSimilarCount();LinearLayout root=column(),body=scanBody(root);body.setPadding(0,dp(4),0,dp(8));LinearLayout hero=column();hero.setBackground(round(BG,UiPolish.CARD_RADIUS));pad(hero,14,13);
        LinearLayout top=row(),copy=column();add(copy,txt(scanBytes(manualSimilarBytes()),manualSummarySize(),INK,700),-1,-2);space(copy,4);add(copy,txt(available+" "+tr("similar photos"),12,GRAY,500),-1,-2);weight(top,copy);add(top,toolsBadge("images",1,42),dp(50),dp(50));add(hero,top,-1,-2);add(body,hero,-1,-2);space(body,10);
        LinearLayout controls=row();weight(controls,txt(scanResult.similarGroups.size()+" "+tr("groups"),15,INK,600));
        add(controls,UiKit.headerIcon(this,"refresh",tr("Refresh similar photos"),BLUE,dark,this::refreshSimilarPhotos),dp(48),dp(48));gap(controls,4);
        java.util.List<Runnable> visibleMarks=new java.util.ArrayList<>();
        TextView select=txt("",13,BLUE,600);select.setGravity(Gravity.CENTER);tap(select,WHITE,12,()->{if(!realSimilarSelected.isEmpty())realSimilarSelected.clear();else for(SmartMediaScan.Item item:scanResult.groups.get(3)){if(realSimilarSelected.size()>=DuplicateApproval.MAX_BATCH)break;if(similarSelectable(item))realSimilarSelected.add(item.uri.toString());}refreshManualSelection(visibleMarks);});add(controls,select,-2,dp(48));add(body,controls,-1,-2);
        TextView count=txt("",12,GRAY,500),amount=txt("",24,INK,700),clean=centered("Clean",16,Color.WHITE,600);
        Runnable update=()->{count.setText(realSimilarSelected.size()+" "+tr("selected"));amount.setText(scanBytes(similarBytes()));int eligible=available;select.setText(tr(realSimilarSelected.isEmpty()?(eligible>DuplicateApproval.MAX_BATCH?"Select 100":"Select all"):"Deselect all"));select.setEnabled(eligible>0||!realSimilarSelected.isEmpty());select.setAlpha(select.isEnabled()?1f:.45f);boolean enabled=HomePlanPolicy.validCount(realSimilarSelected.size())&&android.os.Build.VERSION.SDK_INT>=30&&ToolAccess.has(this,ToolAccess.PHOTOS);clean.setEnabled(enabled);clean.setAlpha(enabled?1f:.45f);};
        java.util.List<SimilarPhotoScan.Group> groups=scanResult.similarGroups;int perPage=6,pages=Math.max(1,(groups.size()+perPage-1)/perPage);realSimilarPage=Math.max(0,Math.min(realSimilarPage,pages-1));
        if(groups.isEmpty()){space(body,12);add(body,centered(scanResult.similarScanned&&!scanResult.partial&&!scanResult.limited?"No similar photos found":"Scan incomplete · Refresh to check",17,INK,600),-1,-2);space(body,7);add(body,centered("Only visually close photos are grouped.",12,GRAY,400),-1,-2);}
        for(int g=realSimilarPage*perPage;g<Math.min(groups.size(),(realSimilarPage+1)*perPage);g++){
            final int number=g+1;SimilarPhotoScan.Group group=groups.get(g);LinearLayout card=column();card.setBackground(round(BG,UiPolish.CARD_RADIUS));pad(card,10,10);LinearLayout heading=row();weight(heading,txt(tr("Group")+" "+number,14,INK,600));
            TextView open=centered("View group",12,BLUE,600);tap(open,BG,10,()->showManualSimilarGroup(group,number,0));open.setContentDescription(tr("View group")+" "+number);add(heading,open,-2,dp(44));add(card,heading,-1,-2);
            java.util.List<SmartMediaScan.Item> ordered=similarOrdered(group);int shown=Math.min(3,ordered.size());LinearLayout tiles=row();tiles.setGravity(Gravity.TOP);
            for(int i=0;i<3;i++){if(i>0)gap(tiles,5);if(i>=shown){tiles.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));continue;}final int index=i;SmartMediaScan.Item item=ordered.get(i);tiles.addView(premiumSimilarTile(group,item,generation,update,visibleMarks,()->showManualSimilarPreview(group,number,group.items.indexOf(item),false)),new LinearLayout.LayoutParams(0,-2,1));}
            add(card,tiles,-1,-2);if(group.items.size()>shown){space(card,5);add(card,txt("+"+(group.items.size()-shown)+" "+tr("photos"),12,GRAY,500),-1,-2);}add(body,card,-1,-2);space(body,8);
        }
        if(pages>1)duplicatePager(body,realSimilarPage,pages,()->{realSimilarPage--;showRealSimilar();},()->{realSimilarPage++;showRealSimilar();});
        if(scanResult.partial||scanResult.limited)add(body,txt("Partial scan results",12,GRAY,500),-1,-2);
        if(available==0&&!groups.isEmpty()){space(body,6);add(body,txt("All suggestions are kept or protected.",12,GRAY,500),-1,-2);}
        if(android.os.Build.VERSION.SDK_INT<30)add(body,txt("Android 11 or later is required to move files to Trash.",12,GRAY,500),-1,-2);
        thinRule(root);space(root,8);LinearLayout footer=row(),metric=column();add(metric,count,-1,-2);space(metric,3);add(metric,amount,-1,-2);weight(footer,metric);gap(footer,10);
        tap(clean,BLUE,UiPolish.BUTTON_RADIUS,()->showManualSimilarApproval(0));FluidCleanOverlay.markAction(clean);clean.setContentDescription(tr("Clean"));footer.addView(clean,new LinearLayout.LayoutParams(0,dp(52),1));addManualActionFooter(root,footer,metric,clean);space(root,5);add(root,centered("Similar photos are not identical. Review your selection.",11,GRAY,400),-1,-2);
        visibleMarks.add(update);update.run();presentManualWorkspace(root,"Similar photos",false,false,this::leaveRealSimilar,"similar:"+realSimilarPage);
    }
    private LinearLayout premiumSimilarTile(SimilarPhotoScan.Group group,SmartMediaScan.Item item,int generation,Runnable changed,java.util.List<Runnable> visibleMarks,Runnable preview){
        LinearLayout tile=column();FluidCleanOverlay.mark(tile,item.uri.toString());FrameLayout frame=new FrameLayout(this);frame.setBackground(round(PALE,10));frame.setClipToOutline(true);
        android.widget.ImageView image=new android.widget.ImageView(this);image.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);image.setContentDescription(item.name);image.setOnClickListener(v->preview.run());frame.addView(image,new FrameLayout.LayoutParams(-1,-1));loadDupThumb(image,item,256,generation);
        FrameLayout hit=new FrameLayout(this);FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.TOP|Gravity.END);frame.addView(hit,p);TextView check=centered("",12,BLUE,700);FrameLayout.LayoutParams mark=new FrameLayout.LayoutParams(dp(32),dp(32),Gravity.CENTER);hit.addView(check,mark);check.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);hit.setFocusable(true);markNavigationRole(hit);
        Runnable update=()->{boolean chosen=realSimilarSelected.contains(item.uri.toString()),locked=!similarSelectable(group,item);check.setText(locked?"–":chosen?"✓":"○");check.setTextSize(18);check.setTextColor(locked?GREEN:chosen?Color.WHITE:BLUE);check.setBackground(UiKit.ripple(this,chosen?UiPolish.CTA_BLUE:WHITE,10,dark));hit.setSelected(chosen);hit.setEnabled(!locked);hit.setContentDescription(item.name+", "+tr(item.protectedItem?"Protected":locked?"Keep":chosen?"Selected":"Not selected"));};
        hit.setOnClickListener(v->{toggleSimilar(group,item);update.run();changed.run();});update.run();if(visibleMarks!=null)visibleMarks.add(update);add(tile,frame,-1,dp(100));space(tile,4);add(tile,centered(scanBytes(item.bytes),11,GRAY,500),-1,-2);return tile;
    }
    private void showManualSimilarGroup(SimilarPhotoScan.Group group,int number,int page){
        if(!group.items.isEmpty())markManualDetail(1,mediaNavigationAnchor(group.items.get(0)),page,false);
        int gen=nextThumbGeneration(),size=12,pages=Math.max(1,(group.items.size()+size-1)/size),p=Math.max(0,Math.min(page,pages-1));LinearLayout root=column(),body=scanBody(root);
        add(body,txt(group.items.size()+" "+tr("similar photos"),15,INK,600),-1,-2);space(body,9);
        TextView done=centered("Done",15,Color.WHITE,600);Runnable update=()->done.setText(tr("Done")+" · "+realSimilarSelected.size()+" "+tr("selected"));
        for(int n=p*size;n<Math.min(group.items.size(),(p+1)*size);n++){final int index=n;SmartMediaScan.Item item=group.items.get(n);LinearLayout line=row();line.setBackground(round(BG,UiPolish.CARD_RADIUS));pad(line,10,9);
            android.widget.ImageView image=new android.widget.ImageView(this);image.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);image.setBackground(round(PALE,10));image.setClipToOutline(true);image.setContentDescription(item.name);image.setOnClickListener(v->showManualSimilarPreview(group,number,index,true));add(line,image,dp(76),dp(76));loadDupThumb(image,item,256,gen);gap(line,10);
            LinearLayout copy=column();add(copy,txt(item.name,13,INK,600),-1,-2);space(copy,4);add(copy,txt(scanBytes(item.bytes)+" · "+duplicateResolution(item),12,GRAY,400),-1,-2);space(copy,4);add(copy,txt(item==group.best?"Recommended to keep":item.protectedItem?"Protected photo":realSimilarKeep.contains(item.uri.toString())?"Marked to keep":"Similar photo",11,item.protectedItem?GREEN:GRAY,500),-1,-2);copy.setOnClickListener(v->showManualSimilarPreview(group,number,index,true));weight(line,copy);
            TextView mark=centered("",19,BLUE,600);Runnable sync=()->{boolean locked=!similarSelectable(group,item),selected=realSimilarSelected.contains(item.uri.toString());mark.setText(locked?"–":selected?"✓":"○");mark.setTextColor(locked?GREEN:selected?Color.WHITE:BLUE);mark.setBackground(round(selected?UiPolish.CTA_BLUE:WHITE,12));mark.setEnabled(!locked);mark.setContentDescription(item.name+", "+tr(item.protectedItem?"Protected":locked?"Keep":selected?"Selected":"Not selected"));};mark.setOnClickListener(v->{toggleSimilar(group,item);sync.run();update.run();});sync.run();add(line,mark,dp(48),dp(48));add(body,line,-1,-2);space(body,7);
        }
        if(pages>1)duplicatePager(body,p,pages,()->showManualSimilarGroup(group,number,p-1),()->showManualSimilarGroup(group,number,p+1));
        tap(done,BLUE,UiPolish.BUTTON_RADIUS,this::showRealSimilar);update.run();add(root,done,-1,dp(52));presentManualWorkspace(root,tr("Group")+" "+number,true,false,this::showRealSimilar,"similar-group:"+number+":"+p);
    }
    private int previewHeightDp(boolean video){
        android.content.res.Configuration c=getResources().getConfiguration();
        return UiPolish.mediaPreviewHeight(c.screenWidthDp,c.screenHeightDp,c.fontScale,video);
    }
    private void addPreviewActions(LinearLayout root,LinearLayout actions,TextView first,TextView second){
        for(TextView button:new TextView[]{first,second}){button.setMinHeight(dp(48));button.setPadding(dp(8),dp(8),dp(8),dp(8));}
        android.content.res.Configuration cfg=getResources().getConfiguration();
        if(UiPolish.stackToolActions(cfg.screenWidthDp,cfg.fontScale)&&cfg.screenHeightDp>=460){actions.setOrientation(LinearLayout.VERTICAL);add(actions,first,-1,-2);space(actions,5);add(actions,second,-1,-2);}else{weight(actions,first);gap(actions,8);weight(actions,second);}
        space(root,6);add(root,actions,-1,-2);
    }
    private void presentManualPhotoPreview(LinearLayout content,Runnable back){
        if(isDestroyed()||isFinishing()||duplicateSheet==null||!duplicateSheet.isShowing())return;
        if(similarPreviewSheet==null){
            AgentSmartSheet sheet=new AgentSmartSheet(this,7,tr("Photo preview"),dark,navigationMotion(),false,tr("Expand sheet"),tr("Collapse sheet"),tr("Close sheet"));
            similarPreviewSheet=sheet;sheet.useFullScreen(tr("Back"));sheet.setOnDismissListener(d->{if(similarPreviewSheet==sheet){similarPreviewSheet=null;if(!isDestroyed()&&!isFinishing()&&duplicateSheet!=null&&overviewForeground){if(manualSimilar)showRealSimilar();else if(manualDuplicates)showRealDuplicates();}}});
        }
        content.setBackgroundColor(WHITE);content.setPadding(0,0,0,0);
        // Install the first page before showing; subsequent paging stays in the same full-screen window.
        similarPreviewSheet.setWorkspace(tr("Photo preview"),content,back,false);
        if(!similarPreviewSheet.isShowing()){similarPreviewSheet.show();if(similarPreviewSheet.getWindow()!=null)UiKit.systemBars(similarPreviewSheet.getWindow(),WHITE,dark);}
    }
    private void showManualSimilarPreview(SimilarPhotoScan.Group group,int number,int index,boolean fromGroup){
        if(scanResult==null||index<0||index>=group.items.size())return;SmartMediaScan.Item item=group.items.get(index);
        markManualDetail(2,mediaNavigationAnchor(item),0,fromGroup);int gen=nextThumbGeneration();LinearLayout root=column(),body=scanBody(root);
        Runnable back=()->{dismissSimilarPreviewSheet();if(fromGroup)showManualSimilarGroup(group,number,index/12);else showRealSimilar();};
        FrameLayout frame=new FrameLayout(this);frame.setBackground(round(BG,14));frame.setClipToOutline(true);android.widget.ImageView image=new android.widget.ImageView(this);image.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);image.setContentDescription(item.name);frame.addView(image,new FrameLayout.LayoutParams(-1,-1));loadDupThumb(image,item,1024,gen);add(body,frame,-1,dp(previewHeightDp(false)));
        final float[] pan={0,0},last={0,0},start={0,0};final boolean[] multi={false};
        Runnable clamp=()->{float scale=image.getScaleX(),maxX=Math.max(0,(scale-1)*image.getWidth()/2f),maxY=Math.max(0,(scale-1)*image.getHeight()/2f);pan[0]=Math.max(-maxX,Math.min(maxX,pan[0]));pan[1]=Math.max(-maxY,Math.min(maxY,pan[1]));image.setTranslationX(pan[0]);image.setTranslationY(pan[1]);};
        android.view.ScaleGestureDetector detector=new android.view.ScaleGestureDetector(this,new android.view.ScaleGestureDetector.SimpleOnScaleGestureListener(){@Override public boolean onScale(android.view.ScaleGestureDetector d){multi[0]=true;float scale=Math.max(1f,Math.min(3f,image.getScaleX()*d.getScaleFactor()));image.setScaleX(scale);image.setScaleY(scale);clamp.run();return true;}});
        image.setOnTouchListener((v,e)->{detector.onTouchEvent(e);switch(e.getActionMasked()){
            case android.view.MotionEvent.ACTION_DOWN:start[0]=last[0]=e.getRawX();start[1]=last[1]=e.getRawY();multi[0]=false;v.getParent().requestDisallowInterceptTouchEvent(image.getScaleX()>1.01f);return true;
            case android.view.MotionEvent.ACTION_POINTER_DOWN:multi[0]=true;v.getParent().requestDisallowInterceptTouchEvent(true);return true;
            case android.view.MotionEvent.ACTION_POINTER_UP:last[0]=e.getRawX();last[1]=e.getRawY();return true;
            case android.view.MotionEvent.ACTION_MOVE:if(e.getPointerCount()==1&&image.getScaleX()>1.01f&&!detector.isInProgress()){pan[0]+=e.getRawX()-last[0];pan[1]+=e.getRawY()-last[1];clamp.run();}last[0]=e.getRawX();last[1]=e.getRawY();return true;
            case android.view.MotionEvent.ACTION_UP:v.getParent().requestDisallowInterceptTouchEvent(false);float dx=e.getRawX()-start[0],dy=e.getRawY()-start[1];if(!multi[0]&&image.getScaleX()<=1.01f&&Math.abs(dx)>dp(65)&&Math.abs(dx)>Math.abs(dy)*1.5f){int target=index+(dx<0?1:-1);if(target>=0&&target<group.items.size())showManualSimilarPreview(group,number,target,fromGroup);}else if(!multi[0]&&Math.abs(dx)<dp(8)&&Math.abs(dy)<dp(8))v.performClick();return true;
            case android.view.MotionEvent.ACTION_CANCEL:v.getParent().requestDisallowInterceptTouchEvent(false);return true;default:return true;}});
        duplicatePager(body,index,group.items.size(),()->showManualSimilarPreview(group,number,index-1,fromGroup),()->showManualSimilarPreview(group,number,index+1,fromGroup));add(body,txt(item.name,17,INK,700),-1,-2);space(body,8);
        LinearLayout details=column();details.setBackground(round(BG,14));pad(details,12,8);String[][] data={{"Size",scanBytes(item.bytes)},{"Resolution",duplicateResolution(item)},{"Format",item.mime==null||item.mime.isEmpty()?tr("Unknown"):item.mime},{"Folder",item.path==null?tr("Unknown"):item.path}};
        for(int n=0;n<data.length;n++){if(n>0)thinRule(details);LinearLayout line=row();line.setMinimumHeight(dp(42));weight(line,txt(data[n][0],12,GRAY,500));TextView value=txt(data[n][1],12,INK,600);value.setMaxWidth(dp(170));add(line,value,-2,-2);add(details,line,-1,-2);}add(body,details,-1,-2);space(body,9);
        if(item==group.best||item.protectedItem)add(body,txt(item==group.best?"Recommended photo — kept for safety.":"Protected photo — cannot be selected.",12,GREEN,500),-1,-2);
        else{
            String id=item.uri.toString();LinearLayout actions=row();TextView keep=centered("",13,BLUE,600),choose=centered("",13,Color.WHITE,600);
            Runnable sync=()->{keep.setText(tr(realSimilarKeep.contains(id)?"Remove keep mark":"Keep photo"));choose.setText(tr(realSimilarSelected.contains(id)?"Deselect":"Select"));choose.setEnabled(similarSelectable(group,item));choose.setAlpha(choose.isEnabled()?1f:.45f);};
            tap(keep,PALE,12,()->{if(!realSimilarKeep.remove(id)){realSimilarKeep.add(id);realSimilarSelected.remove(id);}sync.run();});
            tap(choose,BLUE,12,()->{toggleSimilar(group,item);sync.run();});
            addPreviewActions(root,actions,keep,choose);sync.run();
        }
        homeAction(root,"Done",true,back);presentManualPhotoPreview(root,back);
    }

    private LinearLayout similarImage(SimilarPhotoScan.Group group,SmartMediaScan.Item item,int generation,int height,boolean best,Runnable changed){
        LinearLayout tile=column();tile.setBackground(round(BG,12));tile.setClipToOutline(true);
        android.widget.ImageView image=new android.widget.ImageView(this);image.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);image.setBackgroundColor(PALE);image.setContentDescription(item.name);image.setOnClickListener(v->showRealPhoto(item));add(tile,image,-1,height);loadDupThumb(image,item,best?512:256,generation);
        String id=item.uri.toString();TextView select=centered("",12,GRAY,600);add(tile,select,-1,dp(40));
        boolean locked=best||item.protectedItem||realSimilarKeep.contains(id);
        Runnable refresh=()->{boolean chosen=realSimilarSelected.contains(id);select.setText(best?tr("Best shot")+" · "+tr("Keep"):locked?tr("Keep"):((chosen?"✓ ":"")+scanBytes(item.bytes)));select.setTextColor(locked?GREEN:chosen?Color.WHITE:INK);select.setBackground(round(locked?surface(0xffe8f6ec):chosen?BLUE:BG,8));};
        select.setEnabled(!locked);select.setOnClickListener(v->{if(locked)return;if(!realSimilarSelected.remove(id)){if(realSimilarSelected.size()>=100){folderToast("Select up to 100 photos at a time");return;}realSimilarSelected.add(id);}refresh.run();changed.run();});refresh.run();
        if(!best&&!item.protectedItem){TextView keep=centered(realSimilarKeep.contains(id)?"Remove keep mark":"Mark to keep",11,BLUE,500);tap(keep,BG,8,()->{if(!realSimilarKeep.remove(id)){realSimilarKeep.add(id);realSimilarSelected.remove(id);}showRealSimilar();});add(tile,keep,-1,dp(40));}
        return tile;
    }
    private void compareSimilar(SimilarPhotoScan.Group group,int index){
        if(homePhotoCategory==2&&homePlanSheet!=null){showHomeComparison(group,index);return;}
        java.util.List<SmartMediaScan.Item> others=new java.util.ArrayList<>();for(SmartMediaScan.Item i:group.items)if(i!=group.best)others.add(i);if(others.isEmpty())return;
        int pos=Math.max(0,Math.min(index,others.size()-1));SmartMediaScan.Item other=others.get(pos);
        LinearLayout content=column();pad(content,12,12);LinearLayout pair=row();for(SmartMediaScan.Item i:new SmartMediaScan.Item[]{group.best,other}){
            if(i==other)gap(pair,6);LinearLayout col=column();android.widget.ImageView view=new android.widget.ImageView(this);view.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);view.setBackgroundColor(BG);add(col,view,-1,dp(200));loadDupThumb(view,i,768,dupThumbGeneration);space(col,6);add(col,centered(i==group.best?"Best shot":scanBytes(i.bytes),12,GRAY,500),-1,-2);weight(pair,col);
        }add(content,pair,-1,-2);space(content,8);add(content,centered((pos+1)+" / "+others.size(),12,GRAY,400),-1,-2);
        AlertDialog.Builder dialog=privacyDialog().setTitle(tr("Compare photos")).setView(content).setPositiveButton(tr("Done"),null);
        if(pos+1<others.size())dialog.setNeutralButton(tr("Next"),(d,w)->compareSimilar(group,pos+1));if(pos>0)dialog.setNegativeButton(tr("Previous"),(d,w)->compareSimilar(group,pos-1));dialog.show();
    }
    private void showRealSimilarReview(){
        if(homePhotoCategory!=0){leaveHomePhotos(true);return;}
        if(scanResult==null||realSimilarSelected.isEmpty()){showRealSimilar();return;}realSimilarReview=true;
        LinearLayout root=scanShell("Review cleanup",this::showRealSimilar),body=scanBody(root);
        add(body,txt(realSimilarSelected.size()+" "+tr("photos selected"),22,INK,700),-1,-2);space(body,6);add(body,txt(scanBytes(similarBytes()),24,BLUE,600),-1,-2);space(body,12);
        add(body,txt("These are different photos. Review each one before moving it to trash.",14,GRAY,400),-1,-2);space(body,12);
        LinearLayout items=card();int n=0;for(SmartMediaScan.Item i:scanResult.groups.get(3))if(realSimilarSelected.contains(i.uri.toString())){
            if(n++>0)thinRule(items);LinearLayout line=row();line.setMinimumHeight(dp(64));android.widget.ImageView thumb=new android.widget.ImageView(this);thumb.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);loadDupThumb(thumb,i,128,dupThumbGeneration);add(line,thumb,dp(48),dp(48));gap(line,9);TextView name=txt(i.name,13,INK,500);name.setMaxLines(2);weight(line,name);add(line,txt(scanBytes(i.bytes),12,GRAY,400),-2,-2);add(items,line,-1,-2);
        }add(body,items,-1,-2);space(body,12);add(body,txt("Space may not be freed until trash is emptied.",12,GRAY,400),-1,-2);
        if(android.os.Build.VERSION.SDK_INT>=30)scanButton(root,"Move to trash",true,this::recheckSimilarTrash);else{add(body,txt("System trash approval requires Android 11 or later. Review only on this device.",13,GRAY,400),-1,-2);scanButton(root,"Done",true,this::showRealSimilar);}presentAgentFinalApproval(root,"Approve similar photos",this::showRealSimilar);
    }
    // Similar photos are not exact copies. Keep a separate, reversible review inside the existing sheet.
    private void showManualSimilarApproval(int page){
        if(!manualSimilar||duplicateSheet==null||scanResult==null||runningScan!=null||dupTrashPending||verifyingCleanup||!overviewForeground)return;
        pruneManualSimilarSelection();if(realSimilarSelected.isEmpty()){showRealSimilar();return;}
        java.util.List<SmartMediaScan.Item> chosen=new java.util.ArrayList<>();for(SmartMediaScan.Item i:scanResult.groups.get(3))if(realSimilarSelected.contains(i.uri.toString()))chosen.add(i);
        if(chosen.size()!=realSimilarSelected.size()){showRealSimilar();return;}
        int generation=nextThumbGeneration(),pages=Math.max(1,(chosen.size()+11)/12),pos=Math.max(0,Math.min(page,pages-1));
        LinearLayout root=column(),body=scanBody(root);add(body,txt(chosen.size()+" "+tr("photos selected"),20,INK,700),-1,-2);space(body,5);add(body,txt(scanBytes(similarBytes()),22,BLUE,600),-1,-2);space(body,8);
        add(body,txt("These photos are similar, not identical. Check the selected photos before moving them to Android Trash. Recommended and protected photos are kept.",13,GRAY,400),-1,-2);space(body,10);
        for(int n=pos*12;n<Math.min(chosen.size(),(pos+1)*12);n++){SmartMediaScan.Item item=chosen.get(n);LinearLayout line=row();line.setBackground(round(BG,12));pad(line,8,7);android.widget.ImageView image=new android.widget.ImageView(this);image.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);image.setContentDescription(item.name);image.setBackground(round(PALE,8));image.setClipToOutline(true);add(line,image,dp(64),dp(64));loadDupThumb(image,item,192,generation);gap(line,9);LinearLayout copy=column();TextView title=txt(item.name,13,INK,600);title.setMaxLines(2);add(copy,title,-1,-2);space(copy,3);add(copy,txt(scanBytes(item.bytes)+" · "+duplicateResolution(item),11,GRAY,400),-1,-2);weight(line,copy);TextView keep=centered("Keep",12,BLUE,600);tap(keep,WHITE,10,()->{realSimilarSelected.remove(item.uri.toString());realSimilarKeep.add(item.uri.toString());showManualSimilarApproval(pos);});add(line,keep,dp(54),dp(48));add(body,line,-1,-2);space(body,6);}
        if(pages>1)duplicatePager(body,pos,pages,()->showManualSimilarApproval(pos-1),()->showManualSimilarApproval(pos+1));
        TextView confirm=centered("Move to Trash",15,Color.WHITE,600);tap(confirm,BLUE,UiPolish.BUTTON_RADIUS,()->{showRealSimilar();recheckSimilarTrash();});confirm.setEnabled(android.os.Build.VERSION.SDK_INT>=30&&ToolAccess.has(this,ToolAccess.PHOTOS));confirm.setAlpha(confirm.isEnabled()?1f:.45f);confirm.setMinHeight(dp(52));confirm.setPadding(dp(10),dp(8),dp(10),dp(8));add(root,confirm,-1,-2);space(root,5);add(root,centered("Android will ask for your approval.",11,GRAY,400),-1,-2);
        presentDuplicateWorkspace(root,"Review similar photos",false,false,this::showRealSimilar);
    }
    private void recheckSimilarTrash(){
        if(agentTaskOrigin){if(!overviewForeground||!liveNativeAgentSession()){dismissAgentApproval();showAgent();return;}dismissAgentApproval();}
        if(homePhotoCategory!=0)return;
        if(android.os.Build.VERSION.SDK_INT<30||runningScan!=null||dupTrashPending||verifyingCleanup||scanResult==null||!overviewForeground||!HomePlanPolicy.validCount(realSimilarSelected.size())||!ToolAccess.has(this,ToolAccess.PHOTOS))return;
        final int accessAtStart=ToolAccess.mediaMask(this);final SmartMediaScan.Result before=scanResult;final java.util.Set<String> selected=new java.util.HashSet<>(realSimilarSelected),keep=new java.util.HashSet<>(realSimilarKeep);
        final SmartMediaScan job=new SmartMediaScan(this,prefs,protectedFiles,protectedFolders);runningScan=job;
        realSimilarReview=true;Runnable cancel=()->{job.cancel();runningScan=null;showRealSimilar();};if(manualSimilar){lockCleanWorkspace();fluidStatus("Checking selected photos");}else{LinearLayout root=scanShell("Review cleanup",cancel),body=scanBody(root);
        add(body,centered("Rechecking similar photos",20,INK,600),-1,-2);space(body,12);add(body,new android.widget.ProgressBar(this),dp(42),dp(42));scanButton(root,"Cancel",false,cancel);setContentView(root);}
        new Thread(()->{try{
            SmartMediaScan.Result fresh=job.runPhotos((stage,done,total)->{});java.util.List<android.net.Uri> approved=SimilarPhotoScan.verify(before,fresh,selected,keep);
            runOnUiThread(()->{if(runningScan!=job||isDestroyed()||isFinishing())return;runningScan=null;
                if(agentTaskOrigin&&(!overviewForeground||!liveNativeAgentSession())){showAgent();return;}
                if(manualSimilar&&!overviewForeground){unlockCleanWorkspace();showTools();return;}
                if(!ToolAccess.has(this,ToolAccess.PHOTOS)||!AccessDecision.sameScope(accessAtStart,ToolAccess.mediaMask(this),ToolAccess.PHOTOS)){unlockCleanWorkspace();clearFluid();scanResult=null;realSimilarSelected.clear();openRealSimilar(false);folderToast("Media access changed. Review again.");return;}
                if(!HomePlanPolicy.completeBatch(selected.size(),approved.size(),new java.util.HashSet<>(approved).size())||!selected.equals(realSimilarSelected)||!java.util.Collections.disjoint(selected,realSimilarKeep)){java.util.Arrays.fill(scanSelected,false);dupCache.evictAll();scanResult=fresh;realSimilarSelected.clear();showRealSimilar();folderToast("Files or protection changed. Review again.");return;}
                try{android.app.PendingIntent pending=android.provider.MediaStore.createTrashRequest(getContentResolver(),approved,true);cleanupReceipt=CleanupReceipt.capture(this,"Similar photos",approved,fresh.groups.get(3));dupTrashPending=true;if(manualSimilar&&duplicateSheet!=null)duplicateSheet.setWorkspaceLocked(true);if(manualSimilar)fluidStatus("Waiting for Android");pendingTrashRequest=REQUEST_SIMILAR_TRASH;startIntentSenderForResult(pending.getIntentSender(),REQUEST_SIMILAR_TRASH,null,0,0,0);}
                catch(Exception|OutOfMemoryError e){dupTrashPending=false;pendingTrashRequest=-1;cleanupReceipt=null;unlockCleanWorkspace();clearFluid();showRealSimilar();folderToast("Could not open Android trash approval");}
            });
        }catch(Exception|OutOfMemoryError e){runOnUiThread(()->{if(runningScan!=job||isDestroyed())return;runningScan=null;unlockCleanWorkspace();clearFluid();showRealSimilar();folderToast("Safety recheck failed");});}},"Clenova-similar-recheck").start();
    }

    private void openRealVideos(boolean fromResults){
        videoFromResults=fromResults;realVideoSort=0;realVideoPage=0;realVideoSelected.clear();if(!manualVideos)realVideoKeep.clear();
        if(scanResult!=null&&scanResult.videosScanned){showRealVideos();return;}
        videoAfterScan=true;dupAfterScan=false;similarAfterScan=false;shotAfterScan=false;requestSmartScan();
    }
    private void stopRealVideo(){
        if(activeVideoSeek!=null&&activeVideoTick!=null)activeVideoSeek.removeCallbacks(activeVideoTick);
        activeVideoTick=null;activeVideoSeek=null;activeVideoPlay=null;activeVideoPrepared=false;activeVideoSeeking=false;
        android.widget.VideoView player=activeVideoPlayer;activeVideoPlayer=null;if(player!=null){player.setOnPreparedListener(null);player.setOnCompletionListener(null);player.setOnErrorListener(null);try{player.stopPlayback();}catch(RuntimeException ignored){}}
    }
    private void leaveRealVideos(){
        if(manualVideos){if(dupTrashPending||verifyingCleanup)return;if(runningScan!=null){runningScan.cancel();runningScan=null;}clearScanRequest();dismissVideoPreviewSheet();}
        if(homePhotoCategory==3){leaveHomePhotos(false);return;}
        stopRealVideo();realVideoVisible=false;realVideoPreview=false;realVideoReview=false;nextThumbGeneration();realVideoSelected.clear();realVideoKeep.clear();
        if(manualVideos){showTools();return;}
        if(videoFromResults&&scanResult!=null)showScanResults();else if(agentTaskOrigin)showAgent();else showClean();
    }
    private String videoDuration(long millis){
        if(millis<=0)return tr("Unknown");long sec=millis/1000;
        return sec>=3600?String.format(java.util.Locale.ROOT,"%d:%02d:%02d",sec/3600,(sec/60)%60,sec%60):String.format(java.util.Locale.ROOT,"%02d:%02d",sec/60,sec%60);
    }
    private String videoClock(long millis){return millis>=0&&millis<1000?"00:00":videoDuration(millis);}
    private String videoResolution(SmartMediaScan.Item item){
        return item.width>0&&item.height>0?item.width+" × "+item.height:tr("Unknown");
    }
    private long selectedVideoBytes(){
        long bytes=0;if(scanResult!=null)for(SmartMediaScan.Item item:scanResult.groups.get(1))if(realVideoSelected.contains(item.uri.toString()))bytes+=item.bytes;return bytes;
    }
    private void videoFooter(TextView count,TextView amount,TextView action){
        count.setText(realVideoSelected.size()+" "+tr("videos selected"));amount.setText(scanBytes(selectedVideoBytes()));
        action.setEnabled(!realVideoSelected.isEmpty());action.setAlpha(realVideoSelected.isEmpty()?.45f:1f);
    }
    private void showRealVideos(){
        if(videoPreviewSheet!=null)dismissVideoPreviewSheet();clearFluid();
        stopRealVideo();if(scanResult==null){if(manualVideos)showTools();else showClean();return;}
        realVideoVisible=true;realVideoReview=false;realVideoPreview=false;realDupVisible=false;realSimilarVisible=false;scanVisible=false;scanReviewVisible=false;
        final int generation=nextThumbGeneration();
        if(manualVideos&&homePhotoCategory==0){showManualVideos(generation);return;}
        LinearLayout root=scanShell("Large videos",this::leaveRealVideos),body=scanBody(root);
        if(homePhotoCategory==3){showHomeVideoGallery(root,body,generation);return;}
        LinearLayout hero=card(),summary=row(),labels=column();
        add(labels,txt("Potential space to recover",13,GRAY,400),-1,-2);space(labels,6);
        add(labels,txt(scanBytes(scanResult.bytes(1)),32,INK,700),-1,-2);space(labels,5);
        add(labels,txt(scanResult.groups.get(1).size()+" "+tr("large videos found"),12,GRAY,400),-1,-2);weight(summary,labels);gap(summary,10);
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,18));mark.addView(new Glyph(this,"video",BLUE),new FrameLayout.LayoutParams(dp(33),dp(33),Gravity.CENTER));add(summary,mark,dp(64),dp(64));add(hero,summary,-1,-2);space(hero,12);thinRule(hero);space(hero,10);
        add(hero,txt("Videos at least 100 MiB · Protected items excluded",12,GRAY,500),-1,-2);add(body,hero,-1,-2);space(body,16);
        java.util.List<SmartMediaScan.Item> videos=new java.util.ArrayList<>(scanResult.groups.get(1));
        java.util.Comparator<SmartMediaScan.Item> comparator=realVideoSort==1?java.util.Comparator.comparingLong((SmartMediaScan.Item i)->i.duration):realVideoSort==2?java.util.Comparator.comparingLong((SmartMediaScan.Item i)->i.modified):java.util.Comparator.comparingLong((SmartMediaScan.Item i)->i.bytes);
        videos.sort(comparator.reversed().thenComparing(i->i.uri.toString()));
        LinearLayout heading=row();weight(heading,txt("Your videos",18,INK,600));
        TextView select=txt(realVideoSelected.isEmpty()?(videos.size()>100?"Select 100":"Select all"):"Deselect all",13,BLUE,600);
        tap(select,BG,8,()->{if(!realVideoSelected.isEmpty())realVideoSelected.clear();else for(SmartMediaScan.Item i:videos){if(realVideoSelected.size()>=VideoApproval.MAX_BATCH)break;if(!realVideoKeep.contains(i.uri.toString()))realVideoSelected.add(i.uri.toString());}showRealVideos();});add(heading,select,-2,dp(44));add(body,heading,-1,-2);
        String[] sorting={"Largest first","Longest first","Newest first"};TextView sort=centered(tr(sorting[realVideoSort])+"  ▾",14,BLUE,600);
        sort.setContentDescription(tr("Sort videos")+", "+tr(sorting[realVideoSort]));
        tap(sort,WHITE,12,()->privacyDialog().setTitle(tr("Sort videos")).setSingleChoiceItems(new String[]{tr(sorting[0]),tr(sorting[1]),tr(sorting[2])},realVideoSort,(d,i)->{realVideoSort=i;realVideoPage=0;d.dismiss();showRealVideos();}).setNegativeButton(tr("Cancel"),null).show());add(body,sort,-1,dp(44));space(body,11);
        TextView count=txt("",12,GRAY,400),amount=txt("",22,INK,700),review=centered("Review & clean",14,Color.WHITE,600);
        int pages=Math.max(1,(videos.size()+14)/15);realVideoPage=Math.max(0,Math.min(realVideoPage,pages-1));
        if(videos.isEmpty()){LinearLayout empty=card();add(empty,centered(scanResult.videosScanned?"No removable large videos found":"Video access needed",17,INK,600),-1,-2);space(empty,8);add(empty,centered("Only accessible videos that pass protection rules are shown.",13,GRAY,400),-1,-2);add(body,empty,-1,-2);}
        for(int n=realVideoPage*15;n<Math.min(videos.size(),(realVideoPage+1)*15);n++){
            SmartMediaScan.Item item=videos.get(n);String id=item.uri.toString();LinearLayout tile=card();pad(tile,12,12);LinearLayout line=row();
            LinearLayout visual=column();visual.setBackground(round(0xff18181b,11));visual.setClipToOutline(true);
            FrameLayout preview=new FrameLayout(this);preview.setBackgroundColor(PALE);android.widget.ImageView thumb=new android.widget.ImageView(this);thumb.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);preview.addView(thumb,new FrameLayout.LayoutParams(-1,-1));loadDupThumb(thumb,item,256,generation);
            FrameLayout play=new FrameLayout(this);play.setBackground(round(0x99000000,20));play.addView(new Glyph(this,"play",Color.WHITE),new FrameLayout.LayoutParams(dp(20),dp(20),Gravity.CENTER));preview.addView(play,new FrameLayout.LayoutParams(dp(34),dp(34),Gravity.CENTER));add(visual,preview,-1,dp(68));add(visual,centered(videoDuration(item.duration),11,Color.WHITE,500),-1,dp(24));visual.setContentDescription(tr("Preview video")+", "+item.name);visual.setOnClickListener(v->showRealVideoPreview(item));add(line,visual,dp(102),-2);gap(line,11);
            LinearLayout details=column();TextView name=txt(item.name,13,INK,500);name.setMaxLines(1);name.setEllipsize(android.text.TextUtils.TruncateAt.END);add(details,name,-1,-2);space(details,5);add(details,txt(scanBytes(item.bytes),20,INK,700),-1,-2);space(details,4);add(details,txt(videoResolution(item),11,GRAY,400),-1,-2);space(details,5);TextView open=txt("Preview video",12,BLUE,600);open.setOnClickListener(v->showRealVideoPreview(item));add(details,open,-1,dp(30));weight(line,details);
            boolean locked=realVideoKeep.contains(id);android.widget.CheckBox check=new android.widget.CheckBox(this);check.setButtonTintList(ColorStateList.valueOf(BLUE));check.setChecked(realVideoSelected.contains(id));check.setEnabled(!locked);check.setContentDescription(item.name);
            check.setOnCheckedChangeListener((v,checked)->{if(checked&&realVideoSelected.size()>=VideoApproval.MAX_BATCH&&!realVideoSelected.contains(id)){v.setChecked(false);folderToast("Select up to 100 videos at a time");return;}if(checked)realVideoSelected.add(id);else realVideoSelected.remove(id);videoFooter(count,amount,review);});
            add(line,check,dp(44),dp(44));add(tile,line,-1,-2);
            if(locked){space(tile,5);add(tile,txt("Keep",12,GREEN,600),-1,-2);}add(body,tile,-1,-2);space(body,9);
        }
        if(pages>1){LinearLayout pager=row();TextView prev=centered("Previous",13,BLUE,600),next=centered("Next",13,BLUE,600);tap(prev,WHITE,12,()->{realVideoPage--;showRealVideos();});prev.setEnabled(realVideoPage>0);prev.setAlpha(realVideoPage>0?1:.4f);tap(next,WHITE,12,()->{realVideoPage++;showRealVideos();});next.setEnabled(realVideoPage+1<pages);next.setAlpha(realVideoPage+1<pages?1:.4f);weight(pager,prev);weight(pager,centered((realVideoPage+1)+" / "+pages,13,GRAY,400));weight(pager,next);add(body,pager,-1,dp(48));}
        if(scanResult.partial||scanResult.limited){space(body,8);add(body,txt("Only scanned, accessible videos are listed.",12,GRAY,500),-1,-2);}
        LinearLayout footer=row();footer.setBackground(round(WHITE,18));pad(footer,13,10);LinearLayout selected=column();add(selected,count,-1,-2);space(selected,4);add(selected,amount,-1,-2);weight(footer,selected);gap(footer,8);
        tap(review,BLUE,24,this::showRealVideoReview);review.setPadding(dp(13),0,dp(13),0);add(footer,review,-2,dp(46));add(root,footer,-1,-2);space(root,7);add(root,centered("You decide what stays.",12,GRAY,400),-1,-2);videoFooter(count,amount,review);setContentView(root);
    }
    private void showManualVideos(int generation){
        pruneManualVideoSelection();final int eligible=manualVideoCount();LinearLayout root=column(),body=scanBody(root);body.setPadding(0,dp(4),0,dp(8));
        LinearLayout hero=column();hero.setBackground(round(BG,UiPolish.CARD_RADIUS));pad(hero,14,13);LinearLayout top=row(),copy=column();
        add(copy,txt(scanBytes(manualVideoBytes()),manualSummarySize(),INK,700),-1,-2);space(copy,4);add(copy,txt(eligible+" "+tr("large videos"),12,GRAY,500),-1,-2);weight(top,copy);add(top,toolsBadge("video",2,42),dp(50),dp(50));add(hero,top,-1,-2);add(body,hero,-1,-2);space(body,10);
        java.util.List<SmartMediaScan.Item> videos=new java.util.ArrayList<>(scanResult.groups.get(1));
        java.util.Comparator<SmartMediaScan.Item> comparator=realVideoSort==0?java.util.Comparator.comparingLong((SmartMediaScan.Item i)->i.bytes):java.util.Comparator.comparingLong((SmartMediaScan.Item i)->i.modified);
        if(realVideoSort!=2)comparator=comparator.reversed();videos.sort(comparator.thenComparing(i->i.uri.toString()));
        String[] sorts={"Largest first","Newest first","Oldest first"};LinearLayout toolbar=row();TextView sort=centered(tr(sorts[realVideoSort])+"  ▾",13,INK,500);sort.setPadding(dp(12),0,dp(12),0);sort.setContentDescription(tr("Sort videos")+", "+tr(sorts[realVideoSort]));
        tap(sort,WHITE,20,()->privacyDialog().setTitle(tr("Sort videos")).setSingleChoiceItems(new String[]{tr(sorts[0]),tr(sorts[1]),tr(sorts[2])},realVideoSort,(dialog,which)->{realVideoSort=which;realVideoPage=0;dialog.dismiss();showRealVideos();}).setNegativeButton(tr("Cancel"),null).show());add(toolbar,sort,-2,dp(44));stretch(toolbar);add(toolbar,UiKit.headerIcon(this,"refresh",tr("Refresh large videos"),BLUE,dark,()->{if(runningScan!=null||dupTrashPending||verifyingCleanup)return;scanResult=null;realVideoVisible=false;openRealVideos(false);}),dp(44),dp(44));
        java.util.List<Runnable> visibleMarks=new java.util.ArrayList<>();
        TextView select=centered("",13,BLUE,600);tap(select,BG,10,()->{if(!realVideoSelected.isEmpty())realVideoSelected.clear();else for(SmartMediaScan.Item item:videos){if(realVideoSelected.size()>=VideoApproval.MAX_BATCH)break;if(manualVideoSelectable(item))realVideoSelected.add(item.uri.toString());}refreshManualSelection(visibleMarks);});add(toolbar,select,-2,dp(44));addManualToolbar(body,toolbar,sort,select);space(body,9);
        TextView amount=txt("",24,INK,700),count=txt("",12,GRAY,400),delete=centered("Clean",16,Color.WHITE,600);
        Runnable update=()->{amount.setText(scanBytes(selectedVideoBytes()));count.setText(realVideoSelected.size()+" "+tr("videos selected"));int available=eligible;select.setText(tr(realVideoSelected.isEmpty()?(available>VideoApproval.MAX_BATCH?"Select 100":"Select all"):"Deselect all"));select.setEnabled(available>0);select.setAlpha(available>0?1f:.45f);boolean enabled=HomePlanPolicy.validCount(realVideoSelected.size())&&android.os.Build.VERSION.SDK_INT>=30&&ToolAccess.has(this,ToolAccess.VIDEOS);delete.setEnabled(enabled);delete.setAlpha(enabled?1f:.45f);};
        int perPage=12,pages=Math.max(1,(videos.size()+perPage-1)/perPage);realVideoPage=Math.max(0,Math.min(realVideoPage,pages-1));
        if(videos.isEmpty()){LinearLayout empty=card();add(empty,centered(scanResult.videosScanned&&!scanResult.partial&&!scanResult.limited?"No removable large videos found":scanResult.videosScanned?"Scan incomplete · Refresh to check":"Video access needed",17,INK,600),-1,-2);space(empty,7);add(empty,centered("Only accessible videos of at least 100 MiB are checked. Protected videos stay safe.",12,GRAY,400),-1,-2);add(body,empty,-1,-2);}
        int end=Math.min(videos.size(),(realVideoPage+1)*perPage);
        for(int n=realVideoPage*perPage;n<end;n++){add(body,manualVideoTile(videos.get(n),generation,update,visibleMarks),-1,-2);space(body,8);}
        if(pages>1){LinearLayout pager=row();TextView prev=centered("Previous",13,BLUE,600),next=centered("Next",13,BLUE,600);tap(prev,WHITE,10,()->{realVideoPage--;showRealVideos();});prev.setEnabled(realVideoPage>0);tap(next,WHITE,10,()->{realVideoPage++;showRealVideos();});next.setEnabled(realVideoPage+1<pages);weight(pager,prev);weight(pager,centered((realVideoPage+1)+" / "+pages,12,GRAY,400));weight(pager,next);add(body,pager,-1,dp(44));}
        if(eligible==0&&!videos.isEmpty()){space(body,6);add(body,txt("All listed videos are kept or protected.",12,GRAY,500),-1,-2);}
        if(scanResult.partial||scanResult.limited)add(body,txt("Only scanned, accessible videos are listed.",12,GRAY,500),-1,-2);
        if(android.os.Build.VERSION.SDK_INT<30)add(body,txt("Android 11 or later is required to move files to Trash.",12,GRAY,500),-1,-2);
        thinRule(root);space(root,8);LinearLayout footer=row(),metric=column();add(metric,amount,-1,-2);space(metric,3);add(metric,count,-1,-2);weight(footer,metric);gap(footer,10);
        tap(delete,BLUE,UiPolish.BUTTON_RADIUS,()->showManualVideoApproval(0));delete.setContentDescription(tr("Clean"));FluidCleanOverlay.markAction(delete);footer.addView(delete,new LinearLayout.LayoutParams(0,dp(52),1f));addManualActionFooter(root,footer,metric,delete);space(root,5);add(root,centered("Selected videos move to Android Trash.",11,GRAY,400),-1,-2);visibleMarks.add(update);update.run();presentManualWorkspace(root,"Large videos",false,false,this::leaveRealVideos,"videos:"+realVideoSort+":"+realVideoPage);
    }
    private String manualVideoFormat(SmartMediaScan.Item item){
        String format=item.mime==null?"":item.mime;int slash=format.indexOf('/');format=slash>=0?format.substring(slash+1):format;if(format.isEmpty())return tr("Video");if(format.equals("quicktime"))return "MOV";if(format.equals("x-matroska"))return "MKV";return format.toUpperCase(java.util.Locale.ROOT);
    }
    private boolean manualVideoSelectable(SmartMediaScan.Item item){return item!=null&&!item.image&&item.bytes>=SmartMediaScan.LARGE_VIDEO&&!item.protectedItem&&!realVideoKeep.contains(item.uri.toString());}
    private void pruneManualVideoSelection(){if(scanResult==null){realVideoSelected.clear();return;}java.util.Set<String> ids=new java.util.HashSet<>();for(SmartMediaScan.Item item:scanResult.groups.get(1))if(manualVideoSelectable(item))ids.add(item.uri.toString());realVideoSelected.retainAll(ids);}
    private int manualVideoCount(){int count=0;for(SmartMediaScan.Item i:scanResult.groups.get(1))if(manualVideoSelectable(i))count++;return count;}
    private long manualVideoBytes(){long bytes=0;for(SmartMediaScan.Item i:scanResult.groups.get(1))if(manualVideoSelectable(i))bytes+=Math.max(0,i.bytes);return bytes;}
    private void toggleManualVideo(SmartMediaScan.Item item){
        if(!manualVideoSelectable(item)||runningScan!=null||dupTrashPending||verifyingCleanup)return;String id=item.uri.toString();if(!realVideoSelected.remove(id)){if(realVideoSelected.size()>=VideoApproval.MAX_BATCH){folderToast("Select up to 100 videos at a time");return;}realVideoSelected.add(id);}
    }
    private LinearLayout manualVideoTile(SmartMediaScan.Item item,int generation,Runnable changed,java.util.List<Runnable> visibleMarks){
        LinearLayout tile=row();pad(tile,9,8);tile.setBackground(round(BG,UiPolish.CARD_RADIUS));FluidCleanOverlay.mark(tile,item.uri.toString());
        FrameLayout visual=new FrameLayout(this);visual.setBackground(round(PALE,10));visual.setClipToOutline(true);
        android.widget.ImageView thumb=new android.widget.ImageView(this);thumb.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);visual.addView(thumb,new FrameLayout.LayoutParams(-1,-1));loadDupThumb(thumb,item,384,generation);
        FrameLayout play=new FrameLayout(this);play.setBackground(round(0x77000000,20));play.addView(new Glyph(this,"play",Color.WHITE),new FrameLayout.LayoutParams(dp(18),dp(18),Gravity.CENTER));visual.addView(play,new FrameLayout.LayoutParams(dp(32),dp(32),Gravity.CENTER));
        TextView duration=centered(videoDuration(item.duration),10,Color.WHITE,600);duration.setBackground(round(0xaa000000,5));duration.setPadding(dp(5),0,dp(5),0);FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-2,dp(19),Gravity.BOTTOM|Gravity.END);p.setMargins(0,0,dp(4),dp(4));visual.addView(duration,p);
        visual.setContentDescription(tr("Preview video")+", "+item.name);visual.setOnClickListener(v->showRealVideoPreview(item));add(tile,visual,dp(104),dp(76));gap(tile,10);
        LinearLayout details=column();TextView name=txt(item.name,13,INK,600);name.setMaxLines(1);name.setEllipsize(android.text.TextUtils.TruncateAt.END);add(details,name,-1,-2);space(details,4);add(details,txt(scanBytes(item.bytes),18,INK,700),-1,-2);space(details,3);add(details,txt(manualVideoSelectable(item)?manualVideoFormat(item):tr("Keep"),11,GRAY,500),-1,-2);details.setOnClickListener(v->showRealVideoPreview(item));weight(tile,details);gap(tile,5);
        TextView check=centered("",19,BLUE,600);Runnable render=()->{boolean locked=!manualVideoSelectable(item),chosen=realVideoSelected.contains(item.uri.toString());check.setText(locked?tr("Keep"):chosen?"✓":"○");check.setTextSize(locked?11:19);check.setTextColor(locked?GREEN:chosen?Color.WHITE:BLUE);check.setBackground(UiKit.ripple(this,chosen?UiPolish.CTA_BLUE:WHITE,12,dark));check.setSelected(chosen);check.setEnabled(!locked);check.setContentDescription(item.name+", "+tr(locked?"Keep":chosen?"Selected":"Not selected"));};
        check.setOnClickListener(v->{toggleManualVideo(item);render.run();changed.run();});render.run();if(visibleMarks!=null)visibleMarks.add(render);add(tile,check,dp(48),dp(48));check.setFocusable(true);markNavigationRole(check);return tile;
    }
    private void showManualVideoPreview(SmartMediaScan.Item item){
        if(duplicateSheet==null||!duplicateSheet.isShowing()||isFinishing()||isDestroyed()||dupTrashPending||verifyingCleanup||!overviewForeground||!ToolAccess.has(this,ToolAccess.VIDEOS))return;
        dismissVideoPreviewSheet();markManualDetail(2,mediaNavigationAnchor(item),0,false);realVideoPreview=true;realVideoReview=false;LinearLayout root=column(),body=scanBody(root);body.setPadding(0,dp(4),0,dp(8));root.setBackgroundColor(WHITE);
        AgentSmartSheet sheet=new AgentSmartSheet(this,7,tr("Video preview"),dark,navigationMotion(),false,tr("Expand sheet"),tr("Collapse sheet"),tr("Close sheet"));videoPreviewSheet=sheet;sheet.useFullScreen(tr("Back"));
        android.widget.VideoView player=new android.widget.VideoView(this);activeVideoPlayer=player;sheet.setOnDismissListener(d->{if(videoPreviewSheet==sheet){videoPreviewSheet=null;stopRealVideo();realVideoPreview=false;if(!isDestroyed()&&!isFinishing()&&manualVideos&&duplicateSheet!=null&&overviewForeground)showRealVideos();}});
        FrameLayout frame=new FrameLayout(this);frame.setBackground(round(Color.BLACK,12));frame.setClipToOutline(true);frame.addView(player,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));add(body,frame,-1,dp(previewHeightDp(true)));space(body,6);
        LinearLayout controls=row();TextView play=centered("Play",13,BLUE,600);play.setEnabled(false);play.setMinHeight(dp(48));add(controls,play,dp(76),-2);android.widget.SeekBar seek=new android.widget.SeekBar(this);seek.setProgressTintList(ColorStateList.valueOf(BLUE));seek.setThumbTintList(ColorStateList.valueOf(BLUE));seek.setEnabled(false);seek.setContentDescription(tr("Video position"));weight(controls,seek);TextView elapsed=txt("00:00 / "+videoDuration(item.duration),11,GRAY,500);add(controls,elapsed,-2,-2);activeVideoSeek=seek;activeVideoPlay=play;add(body,controls,-1,-2);
        Runnable updatePosition=new Runnable(){public void run(){
            if(activeVideoPlayer!=player||videoPreviewSheet!=sheet||!sheet.isShowing()||!overviewForeground||!activeVideoPrepared)return;
            try{int duration=player.getDuration(),position=player.getCurrentPosition();if(duration>0){seek.setMax(duration);if(!activeVideoSeeking&&(Math.abs((long)seek.getProgress()-position)>=1000||!player.isPlaying()))seek.setProgress(position);if(!activeVideoSeeking){String time=videoClock(position)+" / "+videoClock(duration);if(!time.contentEquals(elapsed.getText()))elapsed.setText(time);}}String label=tr(player.isPlaying()?"Pause":"Play");if(!label.contentEquals(play.getText()))play.setText(label);}catch(RuntimeException ignored){}
            try{if(player.isPlaying())seek.postDelayed(this,1000);}catch(RuntimeException ignored){}
        }};activeVideoTick=updatePosition;
        seek.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(android.widget.SeekBar bar,int progress,boolean user){if(user)elapsed.setText(videoClock(progress)+" / "+videoClock(bar.getMax()));}
            public void onStartTrackingTouch(android.widget.SeekBar bar){activeVideoSeeking=true;}
            public void onStopTrackingTouch(android.widget.SeekBar bar){if(activeVideoPlayer==player&&activeVideoPrepared&&overviewForeground)try{player.seekTo(bar.getProgress());}catch(RuntimeException ignored){}activeVideoSeeking=false;if(activeVideoPlayer==player){seek.removeCallbacks(updatePosition);seek.postDelayed(updatePosition,250);}}
        });
        tap(play,WHITE,12,()->{if(activeVideoPlayer!=player||!activeVideoPrepared||!overviewForeground)return;try{if(player.isPlaying())player.pause();else{if(player.getDuration()>0&&player.getCurrentPosition()>=player.getDuration()-100)player.seekTo(0);player.start();}play.setText(tr(player.isPlaying()?"Pause":"Play"));seek.removeCallbacks(updatePosition);seek.post(updatePosition);}catch(RuntimeException e){folderToast("Video playback unavailable");}});play.setEnabled(false);
        player.setOnPreparedListener(mp->{if(activeVideoPlayer!=player||videoPreviewSheet!=sheet){try{player.stopPlayback();}catch(RuntimeException ignored){}return;}if(!overviewForeground){try{player.pause();}catch(RuntimeException ignored){}}activeVideoPrepared=true;play.setEnabled(true);int length=player.getDuration();seek.setEnabled(length>0);seek.setMax(Math.max(1,length));player.seekTo(1);seek.removeCallbacks(updatePosition);seek.post(updatePosition);});
        player.setOnCompletionListener(mp->{if(activeVideoPlayer==player){seek.removeCallbacks(updatePosition);play.setText(tr("Play"));activeVideoSeeking=false;int length=seek.getMax();if(length>0){seek.setProgress(length);elapsed.setText(videoClock(length)+" / "+videoClock(length));}}});
        player.setOnErrorListener((mp,what,extra)->{if(activeVideoPlayer==player){stopRealVideo();play.setText(tr("Unavailable"));play.setEnabled(false);seek.setEnabled(false);folderToast("Video playback unavailable");}return true;});
        space(body,8);add(body,txt(item.name,16,INK,700),-1,-2);space(body,7);
        LinearLayout info=column();info.setBackground(round(BG,12));pad(info,10,5);String[][] data={{"Size",scanBytes(item.bytes)},{"Resolution",videoResolution(item)},{"Duration",videoDuration(item.duration)},{"Format",manualVideoFormat(item)},{"Modified",item.modified>0?java.text.DateFormat.getDateInstance().format(new java.util.Date(item.modified)):tr("Unknown")}};
        for(int i=0;i<data.length;i++){if(i>0)thinRule(info);LinearLayout line=row();line.setMinimumHeight(dp(34));weight(line,txt(data[i][0],12,GRAY,500));add(line,txt(data[i][1],12,INK,600),-2,-2);add(info,line,-1,-2);}add(body,info,-1,-2);space(body,8);
        Runnable back=()->{dismissVideoPreviewSheet();showRealVideos();};String id=item.uri.toString();LinearLayout actions=row();TextView keep=centered("",13,BLUE,600),select=centered("",13,Color.WHITE,600);
        Runnable sync=()->{keep.setText(tr(item.protectedItem?"Protected":realVideoKeep.contains(id)?"Remove keep mark":"Keep"));keep.setEnabled(!item.protectedItem);select.setText(tr(realVideoSelected.contains(id)?"Deselect":"Select"));select.setEnabled(manualVideoSelectable(item));select.setAlpha(manualVideoSelectable(item)?1:.45f);};
        tap(keep,PALE,12,()->{if(item.protectedItem)return;if(!realVideoKeep.remove(id)){realVideoKeep.add(id);realVideoSelected.remove(id);}sync.run();});tap(select,BLUE,12,()->{toggleManualVideo(item);sync.run();});addPreviewActions(root,actions,keep,select);sync.run();
        sheet.setWorkspace(tr("Video preview"),root,back,false);sheet.show();if(sheet.getWindow()!=null)UiKit.systemBars(sheet.getWindow(),WHITE,dark);try{player.setVideoURI(item.uri);}catch(RuntimeException e){play.setText(tr("Unavailable"));play.setEnabled(false);seek.setEnabled(false);}
    }
    private void showRealVideoPreview(SmartMediaScan.Item item){
        if(manualVideos&&homePhotoCategory==0){showManualVideoPreview(item);return;}
        if(scanResult==null){showClean();return;}stopRealVideo();realVideoPreview=true;realVideoReview=false;
        LinearLayout root=scanShell("Video preview",this::showRealVideos),body=scanBody(root);
        android.widget.VideoView player=new android.widget.VideoView(this);activeVideoPlayer=player;
        FrameLayout frame=new FrameLayout(this);frame.setBackgroundColor(Color.BLACK);frame.addView(player,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));add(body,frame,-1,dp(230));
        android.widget.MediaController controls=new android.widget.MediaController(this);controls.setAnchorView(player);player.setMediaController(controls);
        TextView play=centered("Play video",14,BLUE,600);tap(play,WHITE,12,()->{try{if(player.isPlaying()){player.pause();play.setText(tr("Play video"));}else{player.start();play.setText(tr("Pause video"));controls.show();}}catch(RuntimeException e){folderToast("Video playback unavailable");}});space(body,8);add(body,play,-1,dp(44));
        player.setOnPreparedListener(mp->{player.seekTo(1);play.setEnabled(true);});play.setEnabled(false);
        player.setOnCompletionListener(mp->{play.setText(tr("Play video"));});
        player.setOnErrorListener((mp,what,extra)->{play.setText(tr("Video playback unavailable"));play.setEnabled(false);return true;});
        space(body,15);add(body,txt(item.name,19,INK,700),-1,-2);space(body,12);
        String format=item.mime==null||item.mime.isEmpty()?tr("Unknown"):item.mime;
        String date=item.modified>0?java.text.DateFormat.getDateInstance().format(new java.util.Date(item.modified)):tr("Unknown");
        LinearLayout info=card();String[][] data={{"File size",scanBytes(item.bytes)},{"Resolution",videoResolution(item)},{"Duration",videoDuration(item.duration)},{"Format",format},{"Last modified",date}};
        for(int i=0;i<data.length;i++){if(i>0)thinRule(info);LinearLayout line=row();line.setMinimumHeight(dp(48));weight(line,txt(data[i][0],13,GRAY,400));add(line,txt(data[i][1],13,INK,600),-2,-2);add(info,line,-1,-2);}add(body,info,-1,-2);space(body,15);
        String id=item.uri.toString();scanButton(body,realVideoKeep.contains(id)?"Remove keep mark":"Keep video",false,()->{if(!realVideoKeep.remove(id)){realVideoKeep.add(id);realVideoSelected.remove(id);}showRealVideos();});space(body,8);
        if(!item.protectedItem&&!realVideoKeep.contains(id))scanButton(body,realVideoSelected.contains(id)?"Deselect video":"Select for cleanup",true,()->{if(!realVideoSelected.remove(id)){if(realVideoSelected.size()>=100){folderToast("Select up to 100 videos at a time");return;}realVideoSelected.add(id);}showRealVideos();});
        if(homePhotoCategory==3)presentHomeWorkspace(root,"Video preview",true,true);else setContentView(root);try{player.setVideoURI(item.uri);}catch(RuntimeException e){play.setText(tr("Video playback unavailable"));play.setEnabled(false);}
    }
    private void showRealVideoReview(){
        if(homePhotoCategory==3){leaveHomePhotos(true);return;}
        stopRealVideo();if(scanResult==null||realVideoSelected.isEmpty()){showRealVideos();return;}realVideoReview=true;realVideoPreview=false;
        LinearLayout root=scanShell("Review cleanup",this::showRealVideos),body=scanBody(root);add(body,txt(realVideoSelected.size()+" "+tr("videos selected"),22,INK,700),-1,-2);space(body,6);add(body,txt(scanBytes(selectedVideoBytes()),24,BLUE,600),-1,-2);space(body,12);
        add(body,txt("Large videos may be important memories. Review each video before moving it to trash.",14,GRAY,400),-1,-2);space(body,12);
        LinearLayout items=card();int n=0;for(SmartMediaScan.Item i:scanResult.groups.get(1))if(realVideoSelected.contains(i.uri.toString())){
            if(n++>0)thinRule(items);LinearLayout line=row();line.setMinimumHeight(dp(64));android.widget.ImageView thumb=new android.widget.ImageView(this);thumb.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);loadDupThumb(thumb,i,128,dupThumbGeneration);add(line,thumb,dp(56),dp(48));gap(line,9);LinearLayout label=column();TextView name=txt(i.name,13,INK,500);name.setMaxLines(2);add(label,name,-1,-2);space(label,4);add(label,txt(videoDuration(i.duration),11,GRAY,400),-1,-2);weight(line,label);add(line,txt(scanBytes(i.bytes),12,GRAY,400),-2,-2);add(items,line,-1,-2);
        }add(body,items,-1,-2);space(body,12);add(body,txt("Space may not be freed until trash is emptied.",12,GRAY,400),-1,-2);
        if(android.os.Build.VERSION.SDK_INT>=30)scanButton(root,"Move to trash",true,this::recheckVideoTrash);else{add(body,txt("System trash approval requires Android 11 or later. Review only on this device.",13,GRAY,400),-1,-2);scanButton(root,"Done",true,this::showRealVideos);}presentAgentFinalApproval(root,"Approve videos",this::showRealVideos);
    }
    private void showManualVideoApproval(int page){
        if(!manualVideos||duplicateSheet==null||scanResult==null||runningScan!=null||dupTrashPending||verifyingCleanup||!overviewForeground)return;
        pruneManualVideoSelection();if(realVideoSelected.isEmpty()){showRealVideos();return;}
        java.util.List<SmartMediaScan.Item> chosen=new java.util.ArrayList<>();for(SmartMediaScan.Item i:scanResult.groups.get(1))if(realVideoSelected.contains(i.uri.toString()))chosen.add(i);
        if(chosen.size()!=realVideoSelected.size()){showRealVideos();return;}
        int generation=nextThumbGeneration(),pages=Math.max(1,(chosen.size()+11)/12),pos=Math.max(0,Math.min(page,pages-1));
        LinearLayout root=column(),body=scanBody(root);add(body,txt(chosen.size()+" "+tr("videos selected"),20,INK,700),-1,-2);space(body,5);add(body,txt(scanBytes(selectedVideoBytes()),22,BLUE,600),-1,-2);space(body,8);
        add(body,txt("Check your selected videos before moving them to Android Trash. Space may not be freed until Trash is emptied.",13,GRAY,400),-1,-2);space(body,10);
        for(int n=pos*12;n<Math.min(chosen.size(),(pos+1)*12);n++){SmartMediaScan.Item item=chosen.get(n);LinearLayout line=row();line.setBackground(round(BG,12));pad(line,8,7);android.widget.ImageView image=new android.widget.ImageView(this);image.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);image.setContentDescription(item.name);image.setBackground(round(PALE,8));image.setClipToOutline(true);add(line,image,dp(76),dp(58));loadDupThumb(image,item,192,generation);gap(line,9);LinearLayout copy=column();TextView title=txt(item.name,13,INK,600);title.setMaxLines(2);add(copy,title,-1,-2);space(copy,3);add(copy,txt(scanBytes(item.bytes)+" · "+videoDuration(item.duration),11,GRAY,400),-1,-2);weight(line,copy);TextView keep=centered("Keep",12,BLUE,600);tap(keep,WHITE,10,()->{realVideoSelected.remove(item.uri.toString());realVideoKeep.add(item.uri.toString());showManualVideoApproval(pos);});add(line,keep,dp(54),dp(48));add(body,line,-1,-2);space(body,6);}
        if(pages>1)duplicatePager(body,pos,pages,()->showManualVideoApproval(pos-1),()->showManualVideoApproval(pos+1));
        TextView confirm=centered("Move to Trash",15,Color.WHITE,600);tap(confirm,BLUE,UiPolish.BUTTON_RADIUS,()->{showRealVideos();recheckVideoTrash();});confirm.setEnabled(android.os.Build.VERSION.SDK_INT>=30&&ToolAccess.has(this,ToolAccess.VIDEOS));confirm.setAlpha(confirm.isEnabled()?1f:.45f);confirm.setMinHeight(dp(52));confirm.setPadding(dp(10),dp(8),dp(10),dp(8));add(root,confirm,-1,-2);space(root,5);add(root,centered("Android will ask for your approval.",11,GRAY,400),-1,-2);
        presentDuplicateWorkspace(root,"Review large videos",false,false,this::showRealVideos);
    }
    private void recheckVideoTrash(){
        if(agentTaskOrigin){if(!overviewForeground||!liveNativeAgentSession()){dismissAgentApproval();showAgent();return;}dismissAgentApproval();}
        if(homePhotoCategory!=0)return;
        if(android.os.Build.VERSION.SDK_INT<30||runningScan!=null||dupTrashPending||verifyingCleanup||scanResult==null||!overviewForeground||!HomePlanPolicy.validCount(realVideoSelected.size())||!ToolAccess.has(this,ToolAccess.VIDEOS))return;
        final int accessAtStart=ToolAccess.mediaMask(this);final SmartMediaScan.Result before=scanResult;final java.util.Set<String> selected=new java.util.HashSet<>(realVideoSelected),keep=new java.util.HashSet<>(realVideoKeep);
        final SmartMediaScan job=new SmartMediaScan(this,prefs,protectedFiles,protectedFolders);runningScan=job;
        realVideoReview=true;Runnable cancel=()->{job.cancel();runningScan=null;showRealVideos();};if(manualVideos){lockCleanWorkspace();fluidStatus("Checking selected videos");}else{LinearLayout root=scanShell("Review cleanup",cancel),body=scanBody(root);add(body,centered("Rechecking video safety",20,INK,600),-1,-2);space(body,12);add(body,new android.widget.ProgressBar(this),dp(42),dp(42));scanButton(root,"Cancel",false,cancel);setContentView(root);}
        new Thread(()->{try{
            SmartMediaScan.Result fresh=job.runVideos((stage,done,total)->{});java.util.List<android.net.Uri> approved=VideoApproval.verify(before,fresh,selected,keep);
            runOnUiThread(()->{if(runningScan!=job||isDestroyed()||isFinishing())return;runningScan=null;
                if(agentTaskOrigin&&(!overviewForeground||!liveNativeAgentSession())){showAgent();return;}
                if(manualVideos&&!overviewForeground){unlockCleanWorkspace();showTools();return;}
                if(!ToolAccess.has(this,ToolAccess.VIDEOS)||!AccessDecision.sameScope(accessAtStart,ToolAccess.mediaMask(this),ToolAccess.VIDEOS)){unlockCleanWorkspace();clearFluid();scanResult=null;realVideoSelected.clear();openRealVideos(false);folderToast("Media access changed. Review again.");return;}
                if(!HomePlanPolicy.completeBatch(selected.size(),approved.size(),new java.util.HashSet<>(approved).size())||!selected.equals(realVideoSelected)||!java.util.Collections.disjoint(selected,realVideoKeep)){java.util.Arrays.fill(scanSelected,false);dupCache.evictAll();scanResult=fresh;realVideoSelected.clear();showRealVideos();folderToast("Files or protection changed. Review again.");return;}
                try{android.app.PendingIntent pending=android.provider.MediaStore.createTrashRequest(getContentResolver(),approved,true);cleanupReceipt=CleanupReceipt.capture(this,"Large videos",approved,fresh.groups.get(1));dupTrashPending=true;if(manualVideos&&duplicateSheet!=null)duplicateSheet.setWorkspaceLocked(true);if(manualVideos)fluidStatus("Waiting for Android");pendingTrashRequest=REQUEST_VIDEO_TRASH;startIntentSenderForResult(pending.getIntentSender(),REQUEST_VIDEO_TRASH,null,0,0,0);}
                catch(Exception|OutOfMemoryError e){dupTrashPending=false;pendingTrashRequest=-1;cleanupReceipt=null;unlockCleanWorkspace();clearFluid();showRealVideos();folderToast("Could not open Android trash approval");}
            });
        }catch(Exception|OutOfMemoryError e){runOnUiThread(()->{if(runningScan!=job||isDestroyed())return;runningScan=null;unlockCleanWorkspace();clearFluid();showRealVideos();folderToast("Safety recheck failed");});}},"Clenova-video-recheck").start();
    }

    private void openRealScreenshots(boolean fromResults){
        shotFromResults=fromResults;shotPage=0;shotFilter=0;shotSort=0;shotSelected.clear();if(!manualShots)shotKeep.clear();
        if(scanResult!=null&&scanResult.imagesScanned){showRealScreenshots();return;}
        shotAfterScan=true;dupAfterScan=false;similarAfterScan=false;videoAfterScan=false;requestSmartScan();
    }
    private void leaveRealScreenshots(){
        if(manualShots){if(dupTrashPending||verifyingCleanup)return;if(runningScan!=null){runningScan.cancel();runningScan=null;}clearScanRequest();dismissShotPreviewSheet();}
        realShotVisible=false;realShotReview=false;realShotPreview=false;nextThumbGeneration();shotSelected.clear();shotKeep.clear();
        if(manualShots){showTools();return;}
        if(shotFromResults&&scanResult!=null)showScanResults();else if(agentTaskOrigin)showAgent();else showClean();
    }
    private long selectedShotBytes(){long bytes=0;if(scanResult!=null)for(SmartMediaScan.Item i:scanResult.groups.get(2))if(shotSelected.contains(i.uri.toString()))bytes+=i.bytes;return bytes;}
    private void shotFooter(TextView count,TextView amount,TextView action){
        count.setText(shotSelected.size()+" "+tr("screenshots selected"));amount.setText(scanBytes(selectedShotBytes()));
        action.setEnabled(!shotSelected.isEmpty());action.setAlpha(shotSelected.isEmpty()?.45f:1f);
    }
    private String shotMonth(SmartMediaScan.Item item){
        if(item.modified<=0)return tr("Unknown date");
        return new java.text.SimpleDateFormat("MMMM yyyy",java.util.Locale.forLanguageTag(prefs.language())).format(new java.util.Date(item.modified));
    }
    private void showRealScreenshots(){
        dismissShotPreviewSheet();clearFluid();
        if(scanResult==null){if(manualShots)showTools();else showClean();return;}
        realShotVisible=true;realShotReview=false;realShotPreview=false;realVideoVisible=false;realSimilarVisible=false;realDupVisible=false;scanVisible=false;scanReviewVisible=false;
        final int generation=nextThumbGeneration();
        if(manualShots){showManualScreenshots(generation);return;}
        LinearLayout root=scanShell("Screenshots",this::leaveRealScreenshots),body=scanBody(root);
        LinearLayout hero=card(),summary=row(),labels=column();
        add(labels,txt("Screenshot storage",13,GRAY,400),-1,-2);space(labels,6);add(labels,txt(scanBytes(scanResult.bytes(2)),32,INK,700),-1,-2);space(labels,5);
        add(labels,txt(scanResult.groups.get(2).size()+" "+tr("screenshots available for review"),12,GRAY,400),-1,-2);weight(summary,labels);gap(summary,10);
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,18));mark.addView(new Glyph(this,"screenshot",BLUE),new FrameLayout.LayoutParams(dp(33),dp(33),Gravity.CENTER));add(summary,mark,dp(64),dp(64));add(hero,summary,-1,-2);space(hero,12);thinRule(hero);space(hero,10);
        LinearLayout safe=row();add(safe,new Glyph(this,"shield",GREEN),dp(19),dp(19));gap(safe,8);weight(safe,txt("Protected items excluded",13,GREEN,600));add(hero,safe,-1,-2);add(body,hero,-1,-2);space(body,12);
        add(body,txt("Screenshots may contain important information. Review before selecting.",12,GRAY,400),-1,-2);space(body,12);
        LinearLayout filters=row();String[] names={"All","Older than 30d","Older than 90d"};
        for(int j=0;j<3;j++){final int index=j;if(j>0)gap(filters,5);TextView chip=centered(names[j],11,shotFilter==j?Color.WHITE:INK,600);chip.setPadding(dp(3),0,dp(3),0);
            tap(chip,shotFilter==j?BLUE:WHITE,18,()->{if(shotFilter!=index){shotFilter=index;shotPage=0;shotSelected.clear();showRealScreenshots();}});filters.addView(chip,new LinearLayout.LayoutParams(0,dp(42),1f));}
        add(body,filters,-1,-2);space(body,12);
        java.util.List<SmartMediaScan.Item> visible=new java.util.ArrayList<>();
        long threshold=System.currentTimeMillis()-(shotFilter==2?90L:30L)*86400000L;
        for(SmartMediaScan.Item item:scanResult.groups.get(2))if(shotFilter==0||(item.modified>0&&item.modified<threshold))visible.add(item);
        java.util.Comparator<SmartMediaScan.Item> cmp=shotSort==1?java.util.Comparator.comparingLong((SmartMediaScan.Item i)->i.modified<=0?Long.MAX_VALUE:i.modified):
            shotSort==2?java.util.Comparator.comparingLong((SmartMediaScan.Item i)->i.bytes).reversed():java.util.Comparator.comparingLong((SmartMediaScan.Item i)->i.modified).reversed();
        visible.sort(cmp.thenComparing(i->i.uri.toString()));
        LinearLayout heading=row();weight(heading,txt("Your screenshots",17,INK,600));
        int eligible=0;for(SmartMediaScan.Item i:visible)if(!shotKeep.contains(i.uri.toString()))eligible++;
        TextView select=txt(shotSelected.isEmpty()?(eligible>100?"Select 100":"Select all"):"Deselect all",12,BLUE,600);
        tap(select,BG,8,()->{if(!shotSelected.isEmpty())shotSelected.clear();else for(SmartMediaScan.Item i:visible){if(shotSelected.size()>=ScreenshotApproval.MAX_BATCH)break;if(!shotKeep.contains(i.uri.toString()))shotSelected.add(i.uri.toString());}showRealScreenshots();});add(heading,select,-2,dp(44));add(body,heading,-1,-2);
        String[] sorts={"Newest first","Oldest first","Largest first"};TextView sort=centered(tr(sorts[shotSort])+"  ▾",13,BLUE,600);
        tap(sort,WHITE,12,()->privacyDialog().setTitle(tr("Sort screenshots")).setSingleChoiceItems(new String[]{tr(sorts[0]),tr(sorts[1]),tr(sorts[2])},shotSort,(d,i)->{shotSort=i;shotPage=0;d.dismiss();showRealScreenshots();}).setNegativeButton(tr("Cancel"),null).show());add(body,sort,-1,dp(42));space(body,12);
        TextView count=txt("",12,GRAY,400),amount=txt("",22,INK,700),review=centered("Review & clean",14,Color.WHITE,600);
        int pages=Math.max(1,(visible.size()+23)/24);shotPage=Math.max(0,Math.min(shotPage,pages-1));
        if(visible.isEmpty()){LinearLayout empty=card();add(empty,centered(scanResult.imagesScanned?"No screenshots to review":"Photo access needed",17,INK,600),-1,-2);space(empty,8);add(empty,centered("Only accessible screenshot folders are checked. Protected photos and known duplicate groups are excluded.",13,GRAY,400),-1,-2);add(body,empty,-1,-2);}
        int start=shotPage*24,end=Math.min(visible.size(),start+24);
        while(start<end){
            String month=shotMonth(visible.get(start));int groupEnd=start+1;
            if(shotSort==2){groupEnd=end;}else while(groupEnd<end&&shotMonth(visible.get(groupEnd)).equals(month))groupEnd++;
            add(body,txt(shotSort==2?"Sorted by size":month,12,GRAY,600),-1,-2);space(body,8);
            for(int n=start;n<groupEnd;n+=3){LinearLayout row=row();row.setGravity(Gravity.TOP);
                for(int col=0;col<3;col++){if(col>0)gap(row,7);int i=n+col;
                    if(i>=groupEnd){row.addView(new View(this),new LinearLayout.LayoutParams(0,1,1f));continue;}
                    row.addView(shotTile(visible.get(i),generation,()->shotFooter(count,amount,review)),new LinearLayout.LayoutParams(0,-2,1f));}
                add(body,row,-1,-2);space(body,8);
            }start=groupEnd;space(body,8);
        }
        if(pages>1){LinearLayout pager=row();TextView prev=centered("Previous",13,BLUE,600),next=centered("Next",13,BLUE,600);tap(prev,WHITE,12,()->{shotPage--;showRealScreenshots();});prev.setEnabled(shotPage>0);prev.setAlpha(shotPage>0?1:.4f);tap(next,WHITE,12,()->{shotPage++;showRealScreenshots();});next.setEnabled(shotPage+1<pages);next.setAlpha(shotPage+1<pages?1:.4f);weight(pager,prev);weight(pager,centered((shotPage+1)+" / "+pages,13,GRAY,400));weight(pager,next);add(body,pager,-1,dp(48));}
        if(scanResult.partial||scanResult.limited){space(body,8);add(body,txt("Partial scan results",12,GRAY,500),-1,-2);}
        LinearLayout footer=row();footer.setBackground(round(WHITE,18));pad(footer,13,10);LinearLayout selected=column();add(selected,count,-1,-2);space(selected,4);add(selected,amount,-1,-2);weight(footer,selected);gap(footer,8);tap(review,BLUE,24,this::showShotReview);review.setPadding(dp(13),0,dp(13),0);add(footer,review,-2,dp(46));add(root,footer,-1,-2);space(root,7);add(root,centered("Keep what's important. Clear the rest.",12,GRAY,400),-1,-2);shotFooter(count,amount,review);setContentView(root);
    }
    private String manualShotDateKey(SmartMediaScan.Item item){return item.modified<=0?"unknown":new java.text.SimpleDateFormat("yyyy-MM-dd",java.util.Locale.ROOT).format(new java.util.Date(item.modified));}
    private String manualShotDateLabel(SmartMediaScan.Item item,long today,long yesterday){if(item.modified<=0)return tr("Unknown date");if(item.modified>=today)return tr("Today");if(item.modified>=yesterday)return tr("Yesterday");return new java.text.SimpleDateFormat("d MMMM yyyy",java.util.Locale.forLanguageTag(prefs.language())).format(new java.util.Date(item.modified));}
    private java.util.List<SmartMediaScan.Item> manualShotOrder(){
        java.util.List<SmartMediaScan.Item> visible=new java.util.ArrayList<>(scanResult.groups.get(2));
        java.util.Comparator<SmartMediaScan.Item> cmp=shotSort==2?java.util.Comparator.comparingLong((SmartMediaScan.Item i)->i.bytes).reversed():shotSort==1?java.util.Comparator.comparingLong((SmartMediaScan.Item i)->i.modified<=0?Long.MAX_VALUE:i.modified):java.util.Comparator.comparingLong((SmartMediaScan.Item i)->i.modified).reversed();visible.sort(cmp.thenComparing(i->i.uri.toString()));return visible;
    }
    private boolean manualShotEligible(SmartMediaScan.Item item){return item!=null&&item.image&&item.bytes>0&&!item.protectedItem&&!shotKeep.contains(item.uri.toString())&&item.generation>0&&item.addedGeneration>0&&item.modified>0&&item.storeVersion!=null&&!item.storeVersion.isEmpty()&&item.path!=null&&item.volume!=null;}
    private void toggleManualShot(SmartMediaScan.Item item){if(!manualShotEligible(item)||runningScan!=null||dupTrashPending||verifyingCleanup)return;String id=item.uri.toString();if(!shotSelected.remove(id)){if(shotSelected.size()>=ScreenshotApproval.MAX_BATCH){folderToast("Select up to 100 screenshots at a time");return;}shotSelected.add(id);}}
    private void pruneManualShotSelection(){java.util.Set<String> ids=new java.util.HashSet<>();if(scanResult!=null)for(SmartMediaScan.Item item:scanResult.groups.get(2))if(manualShotEligible(item))ids.add(item.uri.toString());shotSelected.retainAll(ids);}
    private void showManualScreenshots(int generation){
        pruneManualShotSelection();
        LinearLayout root=column(),body=scanBody(root);body.setPadding(0,dp(4),0,dp(8));LinearLayout hero=column();hero.setBackground(round(BG,UiPolish.CARD_RADIUS));pad(hero,14,13);
        LinearLayout top=row(),copy=column();long eligibleBytes=0;int eligibleCount=0;for(SmartMediaScan.Item item:scanResult.groups.get(2))if(manualShotEligible(item)){eligibleBytes+=item.bytes;eligibleCount++;}add(copy,txt(scanBytes(eligibleBytes),manualSummarySize(),INK,700),-1,-2);space(copy,4);add(copy,txt(eligibleCount+" "+tr("screenshots"),12,GRAY,500),-1,-2);weight(top,copy);add(top,toolsBadge("screenshot",3,42),dp(50),dp(50));add(hero,top,-1,-2);add(body,hero,-1,-2);space(body,10);
        java.util.Calendar midnight=java.util.Calendar.getInstance();midnight.set(java.util.Calendar.HOUR_OF_DAY,0);midnight.set(java.util.Calendar.MINUTE,0);midnight.set(java.util.Calendar.SECOND,0);midnight.set(java.util.Calendar.MILLISECOND,0);long today=midnight.getTimeInMillis();midnight.add(java.util.Calendar.DAY_OF_YEAR,-1);long yesterday=midnight.getTimeInMillis();
        java.util.List<SmartMediaScan.Item> visible=manualShotOrder();
        java.util.Map<String,java.util.List<SmartMediaScan.Item>> dateBuckets=new java.util.HashMap<>();java.util.Map<String,String> dateKeys=new java.util.HashMap<>();if(shotSort!=2){java.text.SimpleDateFormat dayFormat=new java.text.SimpleDateFormat("yyyy-MM-dd",java.util.Locale.ROOT);for(SmartMediaScan.Item item:visible){String key=item.modified<=0?"unknown":dayFormat.format(new java.util.Date(item.modified));dateKeys.put(item.uri.toString(),key);dateBuckets.computeIfAbsent(key,k->new java.util.ArrayList<>()).add(item);}}
        String[] sorts={"Newest first","Oldest first","Largest first"};LinearLayout toolbar=row();TextView sort=centered(tr(sorts[shotSort])+"  ▾",13,INK,500);sort.setPadding(dp(12),0,dp(12),0);sort.setContentDescription(tr("Sort screenshots")+", "+tr(sorts[shotSort]));
        tap(sort,WHITE,20,()->privacyDialog().setTitle(tr("Sort screenshots")).setSingleChoiceItems(new String[]{tr(sorts[0]),tr(sorts[1]),tr(sorts[2])},shotSort,(dialog,which)->{shotSort=which;shotPage=0;dialog.dismiss();showRealScreenshots();}).setNegativeButton(tr("Cancel"),null).show());add(toolbar,sort,-2,dp(44));stretch(toolbar);add(toolbar,UiKit.headerIcon(this,"refresh",tr("Refresh screenshots"),BLUE,dark,()->{if(runningScan!=null||dupTrashPending||verifyingCleanup)return;scanResult=null;realShotVisible=false;openRealScreenshots(false);}),dp(44),dp(44));
        java.util.List<Runnable> visibleMarks=new java.util.ArrayList<>();
        TextView select=centered("",13,BLUE,600);tap(select,BG,10,()->{if(!shotSelected.isEmpty())shotSelected.clear();else for(SmartMediaScan.Item item:visible){if(shotSelected.size()>=ScreenshotApproval.MAX_BATCH)break;if(manualShotEligible(item))shotSelected.add(item.uri.toString());}refreshManualSelection(visibleMarks);});add(toolbar,select,-2,dp(44));addManualToolbar(body,toolbar,sort,select);space(body,9);
        TextView amount=txt("",24,INK,700),count=txt("",12,GRAY,400),delete=centered("Clean",16,Color.WHITE,600);
        java.util.List<Runnable> groupUpdates=new java.util.ArrayList<>();
        Runnable update=()->{amount.setText(scanBytes(selectedShotBytes()));count.setText(shotSelected.size()+" "+tr("selected"));int available=0;for(SmartMediaScan.Item item:visible)if(manualShotEligible(item))available++;select.setText(tr(shotSelected.isEmpty()?(available>ScreenshotApproval.MAX_BATCH?"Select 100":"Select all"):"Deselect all"));select.setEnabled(available>0);select.setAlpha(available>0?1f:.45f);boolean enabled=HomePlanPolicy.validCount(shotSelected.size())&&android.os.Build.VERSION.SDK_INT>=30&&ToolAccess.has(this,ToolAccess.PHOTOS);delete.setEnabled(enabled);delete.setAlpha(enabled?1f:.45f);for(Runnable callback:groupUpdates)callback.run();};
        int perPage=24,pages=Math.max(1,(visible.size()+perPage-1)/perPage);shotPage=Math.max(0,Math.min(shotPage,pages-1));
        if(visible.isEmpty()){LinearLayout empty=card();add(empty,centered(scanResult.imagesScanned&&!scanResult.partial&&!scanResult.limited?"No screenshots to review":scanResult.imagesScanned?"Scan incomplete · Refresh to check":"Photo access needed",17,INK,600),-1,-2);space(empty,7);add(empty,centered("Protected screenshots and known duplicate groups are excluded.",12,GRAY,400),-1,-2);add(body,empty,-1,-2);}
        int start=shotPage*perPage,end=Math.min(visible.size(),start+perPage);
        while(start<end){
            final String bucket=shotSort==2?null:dateKeys.get(visible.get(start).uri.toString());int groupEnd=start+1;
            if(shotSort==2)groupEnd=end;else while(groupEnd<end&&bucket.equals(dateKeys.get(visible.get(groupEnd).uri.toString())))groupEnd++;
            // Date-group actions cover the full date bucket, including other pages. Size order uses the current page.
            java.util.List<SmartMediaScan.Item> members=new java.util.ArrayList<>();if(bucket==null)members.addAll(visible.subList(start,groupEnd));else members.addAll(dateBuckets.get(bucket));
            final String groupLabel=bucket==null?tr("Sorted by size"):manualShotDateLabel(visible.get(start),today,yesterday);LinearLayout heading=row();LinearLayout groupCopy=column();add(groupCopy,txt(groupLabel,15,INK,600),-1,-2);add(groupCopy,txt(members.size()+" "+tr("screenshots"),11,GRAY,400),-1,-2);weight(heading,groupCopy);TextView groupSelect=centered("",12,BLUE,600);groupSelect.setPadding(dp(6),0,dp(4),0);
            Runnable groupUpdate=()->{int eligible=0,chosen=0;for(SmartMediaScan.Item item:members)if(manualShotEligible(item)){eligible++;if(shotSelected.contains(item.uri.toString()))chosen++;}groupSelect.setText(tr(chosen>0?"Deselect":eligible>ScreenshotApproval.MAX_BATCH?"Select 100":"Select"));groupSelect.setContentDescription(tr(groupLabel)+", "+groupSelect.getText()+", "+eligible+" "+tr("screenshots"));groupSelect.setEnabled(eligible>0);};groupUpdates.add(groupUpdate);
            tap(groupSelect,BG,8,()->{boolean any=false;for(SmartMediaScan.Item item:members)if(shotSelected.contains(item.uri.toString()))any=true;
                if(any){for(SmartMediaScan.Item item:members)shotSelected.remove(item.uri.toString());}
                else{for(SmartMediaScan.Item item:members){if(shotSelected.size()>=ScreenshotApproval.MAX_BATCH)break;if(manualShotEligible(item))shotSelected.add(item.uri.toString());}if(shotSelected.size()>=ScreenshotApproval.MAX_BATCH)folderToast("Select up to 100 screenshots at a time");}refreshManualSelection(visibleMarks);});add(heading,groupSelect,-2,dp(44));add(body,heading,-1,-2);
            int gridColumns=UiPolish.mediaGridColumns(getResources().getConfiguration().screenWidthDp,getResources().getConfiguration().fontScale);
            for(int n=start;n<groupEnd;n+=gridColumns){LinearLayout tiles=row();tiles.setGravity(Gravity.TOP);
                for(int col=0;col<gridColumns;col++){if(col>0)gap(tiles,5);int index=n+col;if(index>=groupEnd){tiles.addView(new View(this),new LinearLayout.LayoutParams(0,1,1f));continue;}tiles.addView(manualShotTile(visible.get(index),generation,update,visibleMarks),new LinearLayout.LayoutParams(0,-2,1f));}
                add(body,tiles,-1,-2);space(body,5);}
            start=groupEnd;space(body,8);
        }
        if(pages>1){LinearLayout pager=row();TextView prev=centered("Previous",13,BLUE,600),next=centered("Next",13,BLUE,600);tap(prev,WHITE,10,()->{shotPage--;showRealScreenshots();});prev.setEnabled(shotPage>0);tap(next,WHITE,10,()->{shotPage++;showRealScreenshots();});next.setEnabled(shotPage+1<pages);weight(pager,prev);weight(pager,centered((shotPage+1)+" / "+pages,12,GRAY,400));weight(pager,next);add(body,pager,-1,dp(44));}
        if(scanResult.partial||scanResult.limited)add(body,txt("Partial scan results",12,GRAY,500),-1,-2);
        if(android.os.Build.VERSION.SDK_INT<30)add(body,txt("Android 11 or later is required to move files to Trash.",12,GRAY,500),-1,-2);
        thinRule(root);space(root,8);LinearLayout footer=row(),metric=column();add(metric,amount,-1,-2);space(metric,3);add(metric,count,-1,-2);weight(footer,metric);gap(footer,10);
        tap(delete,BLUE,UiPolish.BUTTON_RADIUS,()->showManualShotApproval(0));delete.setContentDescription(tr("Clean"));FluidCleanOverlay.markAction(delete);footer.addView(delete,new LinearLayout.LayoutParams(0,dp(52),1f));addManualActionFooter(root,footer,metric,delete);space(root,5);add(root,centered("Selected screenshots move to Android Trash.",11,GRAY,400),-1,-2);visibleMarks.add(update);update.run();presentManualWorkspace(root,"Screenshots",false,false,this::leaveRealScreenshots,"screenshots:"+shotSort+":"+shotPage);
    }
    private LinearLayout manualShotTile(SmartMediaScan.Item item,int generation,Runnable changed,java.util.List<Runnable> visibleMarks){
        LinearLayout wrapper=column();FluidCleanOverlay.mark(wrapper,item.uri.toString());FrameLayout tile=new FrameLayout(this){
            @Override protected void onMeasure(int widthSpec,int heightSpec){int w=View.MeasureSpec.getSize(widthSpec);super.onMeasure(widthSpec,View.MeasureSpec.makeMeasureSpec(Math.max(dp(90),Math.round(w*1.26f)),View.MeasureSpec.EXACTLY));}
        };tile.setBackground(round(PALE,9));tile.setClipToOutline(true);
        android.widget.ImageView image=new android.widget.ImageView(this);image.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);image.setContentDescription(item.name+", "+tr("Screenshot preview"));image.setOnClickListener(v->showShotPreview(item));tile.addView(image,new FrameLayout.LayoutParams(-1,-1));loadDupThumb(image,item,384,generation);
        FrameLayout hit=new FrameLayout(this);tile.addView(hit,new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.TOP|Gravity.END));FrameLayout badge=new FrameLayout(this);FrameLayout.LayoutParams bp=new FrameLayout.LayoutParams(dp(24),dp(24),Gravity.TOP|Gravity.END);bp.topMargin=dp(5);bp.rightMargin=dp(5);hit.addView(badge,bp);
        String id=item.uri.toString();if(!manualShotEligible(item)){hit.setEnabled(false);badge.setBackground(round(Color.WHITE,12));badge.addView(new Glyph(this,"lock",0xff555555),new FrameLayout.LayoutParams(dp(15),dp(15),Gravity.CENTER));hit.setContentDescription(item.name+", "+tr("Protected"));}
        else{Runnable render=()->{boolean chosen=shotSelected.contains(id);badge.removeAllViews();badge.setBackground(round(Color.WHITE,12));badge.addView(new Glyph(this,chosen?"selected":"unselected",chosen?UiPolish.CTA_BLUE:0xff526078),new FrameLayout.LayoutParams(dp(22),dp(22),Gravity.CENTER));hit.setSelected(chosen);hit.setContentDescription(item.name+", "+tr(chosen?"Selected":"Not selected"));};
            hit.setFocusable(true);hit.setOnClickListener(v->{toggleManualShot(item);render.run();changed.run();});markNavigationRole(hit);render.run();if(visibleMarks!=null)visibleMarks.add(render);}
        add(wrapper,tile,-1,-2);space(wrapper,4);add(wrapper,centered(scanBytes(item.bytes),11,GRAY,500),-1,-2);return wrapper;
    }
    private void showManualShotPreview(java.util.List<SmartMediaScan.Item> items,int index){
        if(scanResult==null||index<0||index>=items.size()||duplicateSheet==null||!duplicateSheet.isShowing()||isFinishing()||isDestroyed()||runningScan!=null||dupTrashPending||verifyingCleanup||!overviewForeground||!ToolAccess.has(this,ToolAccess.PHOTOS))return;
        SmartMediaScan.Item item=items.get(index);markManualDetail(2,mediaNavigationAnchor(item),0,false);realShotPreview=true;realShotReview=false;int generation=nextThumbGeneration();LinearLayout root=column();root.setBackgroundColor(WHITE);
        if(shotPreviewSheet==null){shotPreviewSheet=new AgentSmartSheet(this,7,tr("Screenshot preview"),dark,navigationMotion(),false,tr("Expand sheet"),tr("Collapse sheet"),tr("Close sheet"));final AgentSmartSheet sheet=shotPreviewSheet;sheet.useFullScreen(tr("Back"));sheet.setOnDismissListener(d->{if(shotPreviewSheet==sheet){shotPreviewSheet=null;realShotPreview=false;if(!isDestroyed()&&!isFinishing()&&manualShots&&duplicateSheet!=null&&overviewForeground)showRealScreenshots();}});}
        FrameLayout viewer=new FrameLayout(this);viewer.setBackground(round(BG,12));viewer.setClipToOutline(true);android.widget.ImageView image=new android.widget.ImageView(this);image.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);image.setContentDescription(item.name);viewer.addView(image,new FrameLayout.LayoutParams(-1,-1));root.addView(viewer,new LinearLayout.LayoutParams(-1,0,1f));loadDupThumb(image,item,1536,generation);
        final float[] zoom={1f},last={0,0},start={0,0};final boolean[] multi={false};
        android.view.ScaleGestureDetector pinch=new android.view.ScaleGestureDetector(this,new android.view.ScaleGestureDetector.SimpleOnScaleGestureListener(){@Override public boolean onScale(android.view.ScaleGestureDetector d){zoom[0]=Math.max(1f,Math.min(4f,zoom[0]*d.getScaleFactor()));image.setScaleX(zoom[0]);image.setScaleY(zoom[0]);if(zoom[0]<=1.01f){image.setTranslationX(0);image.setTranslationY(0);}return true;}});
        viewer.setOnTouchListener((v,e)->{pinch.onTouchEvent(e);int action=e.getActionMasked();if(action==android.view.MotionEvent.ACTION_DOWN){start[0]=last[0]=e.getX();start[1]=last[1]=e.getY();multi[0]=false;}if(e.getPointerCount()>1)multi[0]=true;
            if(action==android.view.MotionEvent.ACTION_MOVE&&e.getPointerCount()==1&&!pinch.isInProgress()&&zoom[0]>1.01f&&!multi[0]){float maxX=viewer.getWidth()*(zoom[0]-1)/2,maxY=viewer.getHeight()*(zoom[0]-1)/2;image.setTranslationX(Math.max(-maxX,Math.min(maxX,image.getTranslationX()+e.getX()-last[0])));image.setTranslationY(Math.max(-maxY,Math.min(maxY,image.getTranslationY()+e.getY()-last[1])));}
            last[0]=e.getX();last[1]=e.getY();if(action==android.view.MotionEvent.ACTION_UP&&!multi[0]&&zoom[0]<=1.01f){float dx=e.getX()-start[0],dy=e.getY()-start[1];if(Math.abs(dx)>dp(55)&&Math.abs(dx)>1.5f*Math.abs(dy))showManualShotPreview(items,index+(dx<0?1:-1));else if(Math.abs(dx)<dp(8)&&Math.abs(dy)<dp(8))v.performClick();}return true;});
        LinearLayout pager=row();TextView prev=centered("‹",23,BLUE,600),next=centered("›",23,BLUE,600);tap(prev,WHITE,12,()->showManualShotPreview(items,index-1));tap(next,WHITE,12,()->showManualShotPreview(items,index+1));prev.setEnabled(index>0);next.setEnabled(index+1<items.size());prev.setContentDescription(tr("Previous"));next.setContentDescription(tr("Next"));prev.setAlpha(index>0?1:.4f);next.setAlpha(index+1<items.size()?1:.4f);add(pager,prev,dp(44),dp(42));weight(pager,centered((index+1)+" / "+items.size(),12,GRAY,500));add(pager,next,dp(44),dp(42));add(root,pager,-1,-2);
        TextView name=txt(item.name,14,INK,600);name.setMaxLines(1);name.setEllipsize(android.text.TextUtils.TruncateAt.END);add(root,name,-1,-2);space(root,4);add(root,txt(scanBytes(item.bytes)+" · "+duplicateResolution(item)+" · "+(item.modified>0?java.text.DateFormat.getDateInstance().format(new java.util.Date(item.modified)):tr("Unknown date")),11,GRAY,400),-1,-2);space(root,8);
        String id=item.uri.toString();LinearLayout actions=row();TextView keep=centered("",13,BLUE,600),select=centered("",13,Color.WHITE,600);Runnable sync=()->{keep.setText(tr(item.protectedItem?"Protected":shotKeep.contains(id)?"Remove keep mark":"Keep"));keep.setEnabled(!item.protectedItem);select.setText(tr(shotSelected.contains(id)?"Deselect":"Select"));select.setEnabled(manualShotEligible(item));select.setAlpha(manualShotEligible(item)?1:.45f);};
        tap(keep,PALE,12,()->{if(item.protectedItem)return;if(!shotKeep.remove(id)){shotKeep.add(id);shotSelected.remove(id);}sync.run();});tap(select,BLUE,12,()->{toggleManualShot(item);sync.run();});addPreviewActions(root,actions,keep,select);sync.run();
        shotPage=index/24;shotPreviewSheet.setWorkspace(tr("Screenshot preview"),root,()->{dismissShotPreviewSheet();showRealScreenshots();},false);
        if(!shotPreviewSheet.isShowing()){shotPreviewSheet.show();if(shotPreviewSheet.getWindow()!=null)UiKit.systemBars(shotPreviewSheet.getWindow(),WHITE,dark);}
    }
    private LinearLayout shotTile(SmartMediaScan.Item item,int generation,Runnable changed){
        LinearLayout tile=column();tile.setBackground(round(WHITE,12));tile.setClipToOutline(true);String id=item.uri.toString();
        android.widget.ImageView image=new android.widget.ImageView(this);image.setBackgroundColor(PALE);image.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);image.setContentDescription(item.name);image.setOnClickListener(v->showShotPreview(item));add(tile,image,-1,dp(128));loadDupThumb(image,item,384,generation);
        TextView select=centered("",11,GRAY,600);add(tile,select,-1,dp(44));boolean locked=shotKeep.contains(id);
        Runnable refresh=()->{boolean picked=shotSelected.contains(id);select.setText(locked?tr("Keep"):(picked?"✓ ":"○ ")+scanBytes(item.bytes));select.setTextColor(locked?GREEN:picked?Color.WHITE:INK);select.setBackground(round(locked?surface(0xffe8f6ec):picked?BLUE:WHITE,8));select.setContentDescription(item.name+", "+tr(locked?"Keep":picked?"Selected":"Not selected"));};
        select.setOnClickListener(v->{if(locked)return;if(!shotSelected.remove(id)){if(shotSelected.size()>=100){folderToast("Select up to 100 screenshots at a time");return;}shotSelected.add(id);}refresh.run();changed.run();});select.setEnabled(!locked);refresh.run();return tile;
    }
    private void showShotPreview(SmartMediaScan.Item item){
        if(manualShots&&scanResult!=null){java.util.List<SmartMediaScan.Item> items=manualShotOrder();int index=items.indexOf(item);if(index>=0)showManualShotPreview(items,index);return;}
        if(scanResult==null){showClean();return;}realShotPreview=true;realShotReview=false;final int generation=nextThumbGeneration();
        LinearLayout root=scanShell("Screenshot preview",this::showRealScreenshots);
        FrameLayout viewer=new FrameLayout(this);viewer.setBackgroundColor(dark?0xff09090b:0xffe7e7ec);viewer.setClipChildren(true);
        android.widget.ImageView image=new android.widget.ImageView(this);image.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);image.setContentDescription(item.name);
        viewer.addView(image,new FrameLayout.LayoutParams(-1,-1));root.addView(viewer,new LinearLayout.LayoutParams(-1,0,1f));loadDupThumb(image,item,1536,generation);
        final float[] zoom={1f},last={0,0};
        android.view.ScaleGestureDetector pinch=new android.view.ScaleGestureDetector(this,new android.view.ScaleGestureDetector.SimpleOnScaleGestureListener(){
            @Override public boolean onScale(android.view.ScaleGestureDetector d){zoom[0]=Math.max(1f,Math.min(4f,zoom[0]*d.getScaleFactor()));image.setScaleX(zoom[0]);image.setScaleY(zoom[0]);if(zoom[0]==1){image.setTranslationX(0);image.setTranslationY(0);}return true;}
        });
        viewer.setOnTouchListener((v,event)->{pinch.onTouchEvent(event);if(event.getPointerCount()==1){if(event.getActionMasked()==android.view.MotionEvent.ACTION_DOWN){last[0]=event.getX();last[1]=event.getY();}
            else if(event.getActionMasked()==android.view.MotionEvent.ACTION_MOVE&&!pinch.isInProgress()&&zoom[0]>1){float maxX=viewer.getWidth()*(zoom[0]-1)/2,maxY=viewer.getHeight()*(zoom[0]-1)/2;image.setTranslationX(Math.max(-maxX,Math.min(maxX,image.getTranslationX()+event.getX()-last[0])));image.setTranslationY(Math.max(-maxY,Math.min(maxY,image.getTranslationY()+event.getY()-last[1])));last[0]=event.getX();last[1]=event.getY();}}return true;});
        space(root,8);LinearLayout controls=row();for(String label:new String[]{"Zoom out","Reset zoom","Zoom in"}){TextView control=centered(label,12,BLUE,600);tap(control,WHITE,12,()->{zoom[0]=label.equals("Reset zoom")?1:Math.max(1f,Math.min(4f,zoom[0]+(label.equals("Zoom in")?.5f:-.5f)));image.setScaleX(zoom[0]);image.setScaleY(zoom[0]);image.setTranslationX(0);image.setTranslationY(0);});controls.addView(control,new LinearLayout.LayoutParams(0,dp(44),1f));}add(root,controls,-1,-2);
        space(root,8);TextView name=txt(item.name,14,INK,600);name.setMaxLines(2);add(root,name,-1,-2);space(root,5);
        add(root,txt(scanBytes(item.bytes)+" · "+shotMonth(item),12,GRAY,400),-1,-2);space(root,8);
        String id=item.uri.toString();scanButton(root,shotKeep.contains(id)?"Remove keep mark":"Keep screenshot",false,()->{if(!shotKeep.remove(id)){shotKeep.add(id);shotSelected.remove(id);}showRealScreenshots();});space(root,6);
        if(!shotKeep.contains(id))scanButton(root,shotSelected.contains(id)?"Deselect screenshot":"Select for cleanup",true,()->{if(!shotSelected.remove(id)){if(shotSelected.size()>=100){folderToast("Select up to 100 screenshots at a time");return;}shotSelected.add(id);}showRealScreenshots();});
        setContentView(root);
    }
    private void showShotReview(){
        if(scanResult==null||shotSelected.isEmpty()){showRealScreenshots();return;}realShotReview=true;realShotPreview=false;
        LinearLayout root=scanShell("Review cleanup",this::showRealScreenshots),body=scanBody(root);
        add(body,txt(shotSelected.size()+" "+tr("screenshots selected"),22,INK,700),-1,-2);space(body,6);add(body,txt(scanBytes(selectedShotBytes()),24,BLUE,600),-1,-2);space(body,12);
        add(body,txt("Check receipts, documents and other important information before moving screenshots to trash.",14,GRAY,400),-1,-2);space(body,12);
        LinearLayout items=card();int n=0;for(SmartMediaScan.Item i:scanResult.groups.get(2))if(shotSelected.contains(i.uri.toString())){
            if(n++>0)thinRule(items);LinearLayout line=row();line.setMinimumHeight(dp(64));android.widget.ImageView thumb=new android.widget.ImageView(this);thumb.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);loadDupThumb(thumb,i,128,dupThumbGeneration);add(line,thumb,dp(48),dp(56));gap(line,9);TextView name=txt(i.name,13,INK,500);name.setMaxLines(2);weight(line,name);gap(line,6);add(line,txt(scanBytes(i.bytes),12,GRAY,400),-2,-2);add(items,line,-1,-2);
        }add(body,items,-1,-2);space(body,12);add(body,txt("Space may not be freed until trash is emptied.",12,GRAY,400),-1,-2);
        if(android.os.Build.VERSION.SDK_INT>=30)scanButton(root,"Move to trash",true,this::recheckShotTrash);else{add(body,txt("System trash approval requires Android 11 or later. Review only on this device.",13,GRAY,400),-1,-2);scanButton(root,"Done",true,this::showRealScreenshots);}presentAgentFinalApproval(root,"Approve screenshots",this::showRealScreenshots);
    }
    private void showManualShotApproval(int page){
        if(!manualShots||duplicateSheet==null||scanResult==null||runningScan!=null||dupTrashPending||verifyingCleanup||!overviewForeground)return;
        pruneManualShotSelection();if(shotSelected.isEmpty()){showRealScreenshots();return;}
        java.util.List<SmartMediaScan.Item> chosen=new java.util.ArrayList<>();for(SmartMediaScan.Item i:scanResult.groups.get(2))if(shotSelected.contains(i.uri.toString()))chosen.add(i);
        if(chosen.size()!=shotSelected.size()){showRealScreenshots();return;}
        int generation=nextThumbGeneration(),pages=Math.max(1,(chosen.size()+11)/12),pos=Math.max(0,Math.min(page,pages-1));
        LinearLayout root=column(),body=scanBody(root);add(body,txt(chosen.size()+" "+tr("screenshots selected"),20,INK,700),-1,-2);space(body,5);add(body,txt(scanBytes(selectedShotBytes()),22,BLUE,600),-1,-2);space(body,8);
        add(body,txt("Check your selected screenshots before moving them to Android Trash. Space may not be freed until Trash is emptied.",13,GRAY,400),-1,-2);space(body,10);
        for(int n=pos*12;n<Math.min(chosen.size(),(pos+1)*12);n++){SmartMediaScan.Item item=chosen.get(n);LinearLayout line=row();line.setBackground(round(BG,12));pad(line,8,7);android.widget.ImageView image=new android.widget.ImageView(this);image.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);image.setContentDescription(item.name);image.setBackground(round(PALE,8));image.setClipToOutline(true);add(line,image,dp(76),dp(58));loadDupThumb(image,item,192,generation);gap(line,9);LinearLayout copy=column();TextView title=txt(item.name,13,INK,600);title.setMaxLines(2);add(copy,title,-1,-2);space(copy,3);add(copy,txt(scanBytes(item.bytes)+" · "+duplicateResolution(item),11,GRAY,400),-1,-2);weight(line,copy);TextView keep=centered("Keep",12,BLUE,600);tap(keep,WHITE,10,()->{shotSelected.remove(item.uri.toString());shotKeep.add(item.uri.toString());showManualShotApproval(pos);});add(line,keep,dp(54),dp(48));add(body,line,-1,-2);space(body,6);}
        if(pages>1)duplicatePager(body,pos,pages,()->showManualShotApproval(pos-1),()->showManualShotApproval(pos+1));
        TextView confirm=centered("Move to Trash",15,Color.WHITE,600);tap(confirm,BLUE,UiPolish.BUTTON_RADIUS,()->{showRealScreenshots();recheckShotTrash();});confirm.setEnabled(android.os.Build.VERSION.SDK_INT>=30&&ToolAccess.has(this,ToolAccess.PHOTOS));confirm.setAlpha(confirm.isEnabled()?1f:.45f);confirm.setMinHeight(dp(52));confirm.setPadding(dp(10),dp(8),dp(10),dp(8));add(root,confirm,-1,-2);space(root,5);add(root,centered("Android will ask for your approval.",11,GRAY,400),-1,-2);
        presentDuplicateWorkspace(root,"Review screenshots",false,false,this::showRealScreenshots);
    }
    private void recheckShotTrash(){
        if(agentTaskOrigin){if(!overviewForeground||!liveNativeAgentSession()){dismissAgentApproval();showAgent();return;}dismissAgentApproval();}
        if(android.os.Build.VERSION.SDK_INT<30||runningScan!=null||dupTrashPending||verifyingCleanup||scanResult==null||!overviewForeground||!HomePlanPolicy.validCount(shotSelected.size())||!ToolAccess.has(this,ToolAccess.PHOTOS))return;
        final int accessAtStart=ToolAccess.mediaMask(this);final SmartMediaScan.Result before=scanResult;final java.util.Set<String> selected=new java.util.HashSet<>(shotSelected),keep=new java.util.HashSet<>(shotKeep);
        final SmartMediaScan job=new SmartMediaScan(this,prefs,protectedFiles,protectedFolders);runningScan=job;
        realShotReview=true;Runnable cancel=()->{job.cancel();runningScan=null;showRealScreenshots();};if(manualShots){lockCleanWorkspace();fluidStatus("Checking selected screenshots");}else{LinearLayout root=scanShell("Review cleanup",cancel),body=scanBody(root);add(body,centered("Rechecking screenshot safety",20,INK,600),-1,-2);space(body,12);add(body,new android.widget.ProgressBar(this),dp(42),dp(42));scanButton(root,"Cancel",false,cancel);setContentView(root);}
        new Thread(()->{try{
            SmartMediaScan.Result fresh=job.runExactAndScreenshots((stage,done,total)->{});java.util.List<android.net.Uri> approved=ScreenshotApproval.verify(before,fresh,selected,keep);
            runOnUiThread(()->{if(runningScan!=job||isDestroyed()||isFinishing())return;runningScan=null;
                if(agentTaskOrigin&&(!overviewForeground||!liveNativeAgentSession())){showAgent();return;}
                if(manualShots&&!overviewForeground){unlockCleanWorkspace();showTools();return;}
                if(!ToolAccess.has(this,ToolAccess.PHOTOS)||!AccessDecision.sameScope(accessAtStart,ToolAccess.mediaMask(this),ToolAccess.PHOTOS)){unlockCleanWorkspace();clearFluid();scanResult=null;shotSelected.clear();openRealScreenshots(false);folderToast("Media access changed. Review again.");return;}
                if(!HomePlanPolicy.completeBatch(selected.size(),approved.size(),new java.util.HashSet<>(approved).size())||!selected.equals(shotSelected)||!java.util.Collections.disjoint(selected,shotKeep)){java.util.Arrays.fill(scanSelected,false);dupCache.evictAll();scanResult=fresh;shotSelected.clear();showRealScreenshots();folderToast("Files or protection changed. Review again.");return;}
                try{android.app.PendingIntent pending=android.provider.MediaStore.createTrashRequest(getContentResolver(),approved,true);cleanupReceipt=CleanupReceipt.capture(this,"Screenshots",approved,fresh.groups.get(2));dupTrashPending=true;if(manualShots&&duplicateSheet!=null)duplicateSheet.setWorkspaceLocked(true);if(manualShots)fluidStatus("Waiting for Android");pendingTrashRequest=REQUEST_SCREENSHOT_TRASH;startIntentSenderForResult(pending.getIntentSender(),REQUEST_SCREENSHOT_TRASH,null,0,0,0);}
                catch(Exception|OutOfMemoryError e){dupTrashPending=false;pendingTrashRequest=-1;cleanupReceipt=null;unlockCleanWorkspace();clearFluid();showRealScreenshots();folderToast("Could not open Android trash approval");}
            });
        }catch(Exception|OutOfMemoryError e){runOnUiThread(()->{if(runningScan!=job||isDestroyed())return;runningScan=null;unlockCleanWorkspace();clearFluid();showRealScreenshots();folderToast("Safety recheck failed");});}},"Clenova-screenshot-recheck").start();
    }

    private DownloadFiles downloadEngine(){return new DownloadFiles(this,prefs,protectedFiles,protectedFolders,largeFilesMode,clutterMode,manualManageFiles);}
    private void openLargeFiles(){openFileManager(true,false);}
    private void openDownloads(){openFileManager(false,false);}
    private void openClutter(){openFileManager(false,true);}
    private void openFileManager(boolean large,boolean clutter){
        clutterMode=clutter;largeFilesMode=large;largeFileThreshold=0;
        if(cleanScroll!=null){cleanScrollY=cleanScroll.getScrollY();cleanScroll=null;}
        downloadsVisible=true;downloadsReview=false;downloadsFilter=-1;downloadsSort=large?1:0;downloadsPage=0;downloadsQuery="";downloadSelected.clear();downloadKeep.clear();downloadItems.clear();scanResult=null;if(manualLargeFiles&&large){manualLargeScanned=false;manualLargePartial=false;manualLargeFolder=new SetupFolderAccess(this).current();if(manualLargeFolder!=null){loadLargeFolder(manualLargeFolder);return;}}showDownloads();
    }
    private void pickDownloads(){
        if(downloadsBusy||downloadsPicking)return;
        android.content.Intent intent=new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);intent.setType("*/*");
        intent.putExtra(android.content.Intent.EXTRA_ALLOW_MULTIPLE,true);
        intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION|android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        if(!largeFilesMode&&android.os.Build.VERSION.SDK_INT>=26)intent.putExtra(android.provider.DocumentsContract.EXTRA_INITIAL_URI,android.net.Uri.parse("content://com.android.externalstorage.documents/document/primary%3ADownload"));
        try{downloadsPicking=true;startActivityForResult(intent,PICK_DOWNLOAD_FILES);}catch(RuntimeException e){downloadsPicking=false;folderToast("File picker unavailable");}
    }
    private void pickLargeFolder(){
        if(downloadsBusy||downloadsPicking)return;
        android.net.Uri saved=new SetupFolderAccess(this).current();
        if(saved!=null){
            privacyDialog().setTitle("Scan a folder").setItems(new String[]{"Use saved folder","Choose another folder"},(dialog,which)->{
                if(which==0){android.net.Uri fresh=new SetupFolderAccess(this).current();if(fresh!=null)loadLargeFolder(fresh);else chooseLargeFolder();}
                else chooseLargeFolder();
            }).setNegativeButton("Cancel",null).show();return;
        }
        chooseLargeFolder();
    }
    private void chooseLargeFolder(){
        if(downloadsBusy||downloadsPicking)return;
        android.content.Intent intent=new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try{downloadsPicking=true;startActivityForResult(intent,PICK_LARGE_FOLDER);}catch(RuntimeException e){downloadsPicking=false;folderToast("File picker unavailable");}
    }
    private void loadLargeFolder(android.net.Uri tree){loadLargeFolder(tree,java.util.Collections.emptyList());}
    private void loadLargeFolder(android.net.Uri tree,java.util.Collection<android.net.Uri> restored){
        if(manualLargeFiles)manualLargeFolder=tree;
        if(downloadsSignal!=null)downloadsSignal.cancel();
        final android.os.CancellationSignal signal=new android.os.CancellationSignal();downloadsSignal=signal;
        final int generation=++downloadsGeneration;final DownloadFiles engine=downloadEngine();
        final java.util.List<android.net.Uri> existing=new java.util.ArrayList<>(restored);for(DownloadFiles.Item i:downloadItems)existing.add(i.uri);
        LinearLayout root=scanShell(fileManagerTitle(),this::leaveAgentTool),body=scanBody(root);add(body,centered("Scanning selected folder",20,INK,600),-1,-2);space(body,12);add(body,new android.widget.ProgressBar(this),dp(40),dp(40));if(manualLargeWorkspace())presentDuplicateWorkspace(root,"Large files",false,true,this::leaveAgentTool);else setContentView(root);
        new Thread(()->{try{
            java.util.LinkedHashSet<android.net.Uri> uris=new java.util.LinkedHashSet<>();for(android.net.Uri uri:existing)if(!android.provider.DocumentsContract.isTreeUri(uri))uris.add(uri);uris.addAll(engine.largeFolderUris(tree,signal));
            java.util.List<DownloadFiles.Item> result=engine.readAll(uris,signal);
            runOnUiThread(()->{if(generation!=downloadsGeneration||isDestroyed())return;downloadsSignal=null;downloadItems.clear();downloadItems.addAll(result);downloadSelected.clear();downloadsPage=0;if(manualLargeFiles){manualLargeScanned=true;manualLargePartial=engine.partial();applyManualPosition(4);}showDownloads();folderToast("Folder scan limited to accessible files");});
        }catch(Exception|OutOfMemoryError e){runOnUiThread(()->{if(generation!=downloadsGeneration||isDestroyed())return;downloadsSignal=null;if(manualLargeFiles){manualLargePartial=true;applyManualPosition(4);}showDownloads();folderToast("Could not read selected folder");});}},"Clenova-large-folder").start();
    }
    private void loadPickedDownloads(android.content.Intent data){
        java.util.LinkedHashSet<android.net.Uri> uris=new java.util.LinkedHashSet<>();
        if(data.getData()!=null)uris.add(data.getData());
        android.content.ClipData clip=data.getClipData();if(clip!=null)for(int i=0;i<clip.getItemCount()&&i<DownloadFiles.LIMIT;i++){android.net.Uri uri=clip.getItemAt(i).getUri();if(uri!=null)uris.add(uri);}
        for(DownloadFiles.Item item:downloadItems)uris.add(item.uri);
        readDownloads(uris);
    }
    private void refreshDownloads(){
        java.util.List<android.net.Uri> uris=new java.util.ArrayList<>();for(DownloadFiles.Item i:downloadItems)uris.add(i.uri);readDownloads(uris);
    }
    private void readDownloads(java.util.Collection<android.net.Uri> uris){
        if(downloadsSignal!=null)downloadsSignal.cancel();final android.os.CancellationSignal signal=new android.os.CancellationSignal();downloadsSignal=signal;
        final int generation=++downloadsGeneration;downloadsVisible=true;downloadsReview=false;downloadSelected.clear();downloadsPage=0;
        LinearLayout root=scanShell(fileManagerTitle(),this::leaveAgentTool),body=scanBody(root);add(body,centered("Reading selected files",20,INK,600),-1,-2);space(body,12);add(body,new android.widget.ProgressBar(this),dp(40),dp(40));if(manualLargeWorkspace())presentDuplicateWorkspace(root,"Large files",false,true,this::leaveAgentTool);else setContentView(root);
        final DownloadFiles engine=downloadEngine();
        new Thread(()->{try{
            java.util.List<DownloadFiles.Item> result=engine.readAll(uris,signal);
            runOnUiThread(()->{if(generation!=downloadsGeneration||isDestroyed())return;downloadsSignal=null;downloadItems.clear();downloadItems.addAll(result);if(manualLargeFiles){manualLargeScanned=true;manualLargePartial=manualLargePartial||engine.partial();applyManualPosition(4);}showDownloads();if(result.size()<uris.size())folderToast(clutterMode?"Some selected files did not match review categories":manualManageFiles?"Some files were unavailable or outside supported locations":largeFilesMode?"Some files were unavailable, too small or outside supported locations":"Some files were unavailable or outside supported Downloads locations");});
        }catch(Exception|OutOfMemoryError e){runOnUiThread(()->{if(generation!=downloadsGeneration||isDestroyed())return;downloadsSignal=null;if(manualLargeFiles){manualLargePartial=true;applyManualPosition(4);}showDownloads();folderToast("Could not read selected files");});}},"Clenova-downloads-read").start();
    }
    private long downloadBytes(int category){long bytes=0;for(DownloadFiles.Item i:downloadItems)if((category<0||i.type==category)&&i.bytes>0)bytes+=i.bytes;return bytes;}
    private String downloadSize(DownloadFiles.Item i){return i.bytes>=0?scanBytes(i.bytes):tr("Unknown");}
    private String downloadType(DownloadFiles.Item i){int dot=i.name.lastIndexOf('.');return dot>=0&&dot+1<i.name.length()?i.name.substring(dot+1).toUpperCase(java.util.Locale.ROOT):i.mime;}
    private String downloadDate(DownloadFiles.Item i){return i.modified>0?java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM,java.util.Locale.forLanguageTag(prefs.language())).format(new java.util.Date(i.modified)):tr("Unknown date");}
    private int downloadColor(int type){return type==0?GREEN:type==1?0xffff9500:type==2?BLUE:GRAY;}
    private String downloadGlyph(int type){return type==0?"apps":type==1?"folder":"document";}
    private String downloadKeepKey(DownloadFiles.Item i){return manualLargeWorkspace()?DownloadFiles.identity(i):i.uri.toString();}
    private boolean downloadEligible(DownloadFiles.Item i){return i!=null&&i.canDelete&&!downloadKeep.contains(downloadKeepKey(i));}
    private void pruneLargeSelection(){java.util.Set<String> eligible=new java.util.HashSet<>();for(DownloadFiles.Item i:downloadItems)if(downloadEligible(i))eligible.add(i.uri.toString());downloadSelected.retainAll(eligible);}
    private void downloadFooter(TextView count,TextView amount,TextView action){
        long bytes=0;for(DownloadFiles.Item i:downloadItems)if(downloadSelected.contains(i.uri.toString())&&i.bytes>0)bytes+=i.bytes;
        count.setText(downloadSelected.size()+" "+tr("selected"));amount.setText(scanBytes(bytes));action.setEnabled(!downloadSelected.isEmpty());action.setAlpha(downloadSelected.isEmpty()?.45f:1f);
    }
    private void showDownloads(){
        dismissLargeDetailSheet();clearFluid();
        downloadsVisible=true;downloadsReview=false;
        if(clutterMode){showClutterScreen();return;}
        if(manualManageFiles){showManualManageFiles();return;}
        if(manualLargeFiles&&largeFilesMode){showManualLargeFiles();return;}
        LinearLayout root=scanShell(fileManagerTitle(),this::leaveAgentTool),body=scanBody(root);
        LinearLayout hero=card(),summary=row(),labels=column();add(labels,txt(largeFilesMode?"Storage occupied":"Accessible downloads storage",13,GRAY,400),-1,-2);space(labels,6);
        add(labels,txt(downloadItems.isEmpty()?"—":scanBytes(downloadBytes(-1)),32,INK,700),-1,-2);space(labels,5);add(labels,txt(downloadItems.size()+" "+tr("files available for review"),12,GRAY,400),-1,-2);weight(summary,labels);
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,32));mark.addView(new Glyph(this,largeFilesMode?"document":"folder_down",BLUE),new FrameLayout.LayoutParams(dp(36),dp(36),Gravity.CENTER));add(summary,mark,dp(76),dp(76));add(hero,summary,-1,-2);space(hero,12);
        scanButton(hero,largeFilesMode?"Choose files":downloadItems.isEmpty()?"Choose downloaded files":"Add downloaded files",true,this::pickDownloads);
        if(largeFilesMode){space(hero,7);scanButton(hero,"Scan selected folder",false,this::pickLargeFolder);}
        add(body,hero,-1,-2);space(body,10);
        add(body,txt(largeFilesMode?"Only selected files and accessible folders are checked. Folder scan results are read-only.":"Only files you choose in Android Files are listed. Some files may be read-only.",12,GRAY,400),-1,-2);space(body,13);
        if(largeFilesMode){
            LinearLayout filters=row();String[] sizes={"100 MiB+","500 MiB+","1 GiB+"};
            for(int j=0;j<3;j++){final int index=j;if(j>0)gap(filters,7);TextView chip=centered(sizes[j],12,largeFileThreshold==j?Color.WHITE:INK,600);
                tap(chip,largeFileThreshold==j?BLUE:WHITE,20,()->{if(largeFileThreshold!=index){largeFileThreshold=index;downloadSelected.clear();downloadsPage=0;showDownloads();}});filters.addView(chip,new LinearLayout.LayoutParams(0,dp(44),1f));}
            add(body,filters,-1,-2);space(body,12);
        }else{
        LinearLayout cats=row();String[] categories={"APK","Archives","Docs"};for(int i=0;i<3;i++){final int category=i;if(i>0)gap(cats,7);LinearLayout tile=column();pad(tile,10,12);add(tile,new Glyph(this,downloadGlyph(i),downloadColor(i)),dp(24),dp(24));space(tile,8);add(tile,txt(categories[i],13,INK,600),-1,-2);space(tile,4);add(tile,txt(scanBytes(downloadBytes(i)),11,GRAY,400),-1,-2);tap(tile,downloadsFilter==i?PALE:WHITE,15,()->{downloadsFilter=downloadsFilter==category?-1:category;downloadsPage=0;downloadSelected.clear();showDownloads();});cats.addView(tile,new LinearLayout.LayoutParams(0,-2,1f));}add(body,cats,-1,-2);space(body,13);}
        LinearLayout search=row();search.setBackground(round(surface(0xffe8e8ed),12));pad(search,10,3);add(search,new Glyph(this,"search",GRAY),dp(20),dp(20));gap(search,8);
        android.widget.EditText input=new android.widget.EditText(this);input.setSingleLine(true);input.setTextSize(14);input.setTextColor(INK);input.setHintTextColor(GRAY);input.setHint(tr(largeFilesMode?"Search files":"Search downloads"));input.setBackgroundColor(Color.TRANSPARENT);input.setText(downloadsQuery);input.setPadding(0,0,0,0);search.addView(input,new LinearLayout.LayoutParams(0,dp(42),1f));add(body,search,-1,-2);space(body,12);
        LinearLayout listHost=column();add(body,listHost,-1,-2);
        TextView count=txt("",12,GRAY,400),amount=txt("",22,INK,700),review=centered("Review & clean",14,Color.WHITE,600);
        LinearLayout footer=row();footer.setBackground(round(WHITE,18));pad(footer,13,10);LinearLayout selected=column();add(selected,count,-1,-2);space(selected,4);add(selected,amount,-1,-2);weight(footer,selected);gap(footer,8);tap(review,BLUE,24,this::showDownloadReview);review.setPadding(dp(13),0,dp(13),0);add(footer,review,-2,dp(46));add(root,footer,-1,-2);space(root,7);add(root,centered("Nothing removed without your approval.",12,GRAY,400),-1,-2);
        Runnable render=()->renderDownloadList(listHost,count,amount,review);
        input.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence q,int start,int n,int after){}public void onTextChanged(CharSequence q,int start,int before,int n){downloadsQuery=q.toString();downloadsPage=0;downloadSelected.clear();render.run();}public void afterTextChanged(android.text.Editable e){}});
        render.run();root.setFocusableInTouchMode(true);root.requestFocus();setContentView(root);
    }
    private int manualLargeType(DownloadFiles.Item item){
        String extension=downloadType(item);
        if("ZIP".equalsIgnoreCase(extension)||"application/zip".equalsIgnoreCase(item.mime))return 0;
        if(item.type==DownloadFiles.APK)return 1;
        if("PDF".equalsIgnoreCase(extension)||"application/pdf".equalsIgnoreCase(item.mime))return 2;
        return 3;
    }
    private void refreshManualLarge(){
        if(downloadsBusy||downloadsPicking)return;
        if(manualLargeFolder!=null){loadLargeFolder(manualLargeFolder);return;}
        if(!downloadItems.isEmpty()){refreshDownloads();return;}
        pickLargeFolder();
    }
    // Dedicated manual Manage Files surface. All operations reuse scoped SAF access and
    // the existing fail-closed file engine; folder results remain read-only.
    private void showManualManageFiles(){
        LinearLayout root=column();root.setBackgroundColor(BG);root.setPadding(dp(UiKit.gutter(this)),v(10),dp(UiKit.gutter(this)),v(10));UiKit.systemBars(getWindow(),BG,dark);
        add(root,pageHeader("Manage Files",tr("Back to Tools"),this::leaveAgentTool,"refresh",tr("Refresh files"),this::refreshManualLarge),-1,-2);
        LinearLayout body=scanBody(root);
        LinearLayout hero=row(),metrics=column();hero.setBackground(round(PALE,16));pad(hero,14,12);
        add(metrics,txt("Accessible files",12,BLUE,500),-1,-2);space(metrics,4);
        add(metrics,txt(manualLargeScanned||!downloadItems.isEmpty()?scanBytes(downloadBytes(-1)):"—",28,BLUE,700),-1,-2);space(metrics,4);
        int unknown=0;for(DownloadFiles.Item item:downloadItems)if(item.bytes<0)unknown++;
        add(metrics,txt(downloadItems.size()+" "+tr("files")+(unknown>0?" · "+unknown+" "+tr("unknown size"):""),12,GRAY,400),-1,-2);weight(hero,metrics);
        add(hero,new Glyph(this,"folder",BLUE),dp(38),dp(38));add(body,hero,-1,-2);space(body,9);
        LinearLayout search=row();search.setBackground(round(WHITE,12));pad(search,10,2);add(search,new Glyph(this,"search",GRAY),dp(20),dp(20));gap(search,8);
        android.widget.EditText input=new android.widget.EditText(this);input.setSingleLine(true);input.setTextSize(14);input.setTextColor(INK);input.setHintTextColor(GRAY);input.setHint(tr("Search files"));input.setBackgroundColor(Color.TRANSPARENT);input.setText(downloadsQuery);input.setPadding(0,0,0,0);search.addView(input,new LinearLayout.LayoutParams(0,dp(46),1f));add(body,search,-1,-2);space(body,8);
        LinearLayout filters=row();String[] names={"All","PDF","ZIP","APK","Other"};int[] cats={-1,2,0,1,3};
        for(int i=0;i<names.length;i++){final int category=cats[i];if(i>0)gap(filters,4);boolean chosen=downloadsFilter==category;TextView chip=centered(names[i],12,chosen?Color.WHITE:INK,600);tap(chip,chosen?BLUE:WHITE,10,()->{downloadsFilter=category;downloadsPage=0;downloadSelected.clear();showDownloads();});chip.setSelected(chosen);markNavigationRole(chip);chip.setPadding(dp(2),0,dp(2),0);filters.addView(chip,new LinearLayout.LayoutParams(0,dp(48),1f));}
        if(getResources().getConfiguration().screenWidthDp<360||getResources().getConfiguration().fontScale>=1.3f){android.widget.HorizontalScrollView strip=new android.widget.HorizontalScrollView(this);strip.setHorizontalScrollBarEnabled(false);for(int i=0;i<filters.getChildCount();i++){View child=filters.getChildAt(i);if(child instanceof TextView)child.setLayoutParams(new LinearLayout.LayoutParams(dp(64),dp(48)));}strip.addView(filters,new android.widget.FrameLayout.LayoutParams(-2,-2));add(body,strip,-1,-2);}else add(body,filters,-1,-2);space(body,6);
        LinearLayout host=column();add(body,host,-1,-2);
        TextView count=txt("",12,GRAY,500),amount=txt("",12,INK,600),delete=centered("Delete selected",15,Color.WHITE,600);
        LinearLayout footer=row(),selection=column();add(selection,count,-1,-2);add(selection,amount,-1,-2);weight(footer,selection);
        TextView browse=centered("Browse files +",13,BLUE,600);tap(browse,BG,10,this::pickDownloads);add(footer,browse,-2,dp(48));add(root,footer,-1,-2);
        tap(delete,BLUE,14,this::removeDownloads);FluidCleanOverlay.markAction(delete);delete.setContentDescription(tr("Delete selected files permanently"));add(root,delete,-1,dp(52));space(root,5);
        add(root,centered("Delete may permanently remove selected files.",11,dark?0xffffb4a8:0xffb42318,600),-1,-2);
        Runnable update=()->downloadFooter(count,amount,delete);
        Runnable render=()->renderManageFiles(host,update);
        input.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence q,int start,int n,int after){}public void onTextChanged(CharSequence q,int start,int before,int n){downloadsQuery=q.toString();downloadsPage=0;downloadSelected.clear();render.run();}public void afterTextChanged(android.text.Editable q){}});
        render.run();root.setFocusableInTouchMode(true);root.requestFocus();setContentView(root);
    }
    private void renderManageFiles(LinearLayout host,Runnable update){
        host.removeAllViews();String query=downloadsQuery.trim().toLowerCase(java.util.Locale.ROOT);java.util.List<DownloadFiles.Item> visible=new java.util.ArrayList<>();
        for(DownloadFiles.Item item:downloadItems)if((downloadsFilter<0||manualLargeType(item)==downloadsFilter)&&(item.name+" "+item.mime).toLowerCase(java.util.Locale.ROOT).contains(query))visible.add(item);
        java.util.Comparator<DownloadFiles.Item> cmp=downloadsSort==1?java.util.Comparator.comparingLong((DownloadFiles.Item i)->i.bytes).reversed():downloadsSort==2?java.util.Comparator.comparing((DownloadFiles.Item i)->i.name,String.CASE_INSENSITIVE_ORDER):java.util.Comparator.comparingLong((DownloadFiles.Item i)->i.modified).reversed();visible.sort(cmp.thenComparing(i->i.id));
        String[] sorts={"Newest first","Largest first","Name"};LinearLayout toolbar=row();weight(toolbar,txt("Your files",14,INK,600));TextView sort=centered(tr(sorts[downloadsSort])+" ▾",12,BLUE,600);tap(sort,BG,10,()->privacyDialog().setTitle(tr("Sort files")).setSingleChoiceItems(new String[]{tr(sorts[0]),tr(sorts[1]),tr(sorts[2])},downloadsSort,(dialog,index)->{downloadsSort=index;downloadsPage=0;dialog.dismiss();showDownloads();}).setNegativeButton(tr("Cancel"),null).show());add(toolbar,sort,-2,dp(48));add(host,toolbar,-1,-2);
        LinearLayout list=card();pad(list,10,4);int pages=Math.max(1,(visible.size()+19)/20);downloadsPage=Math.max(0,Math.min(downloadsPage,pages-1));
        if(visible.isEmpty()){pad(list,12,14);add(list,centered(downloadItems.isEmpty()?"Choose files to get started":"No matching files",15,INK,600),-1,-2);space(list,7);add(list,centered(downloadItems.isEmpty()?"Browse files or scan an accessible folder.":"Try another search or filter.",12,GRAY,400),-1,-2);}
        for(int n=downloadsPage*20;n<Math.min(visible.size(),(downloadsPage+1)*20);n++){if(n>downloadsPage*20)thinRule(list);add(list,manualLargeRow(visible.get(n),update,null),-1,-2);}add(host,list,-1,-2);
        if(pages>1){space(host,7);LinearLayout pager=row();TextView prev=centered("Previous",12,BLUE,600),next=centered("Next",12,BLUE,600);tap(prev,WHITE,10,()->{downloadsPage--;showDownloads();});tap(next,WHITE,10,()->{downloadsPage++;showDownloads();});prev.setEnabled(downloadsPage>0);next.setEnabled(downloadsPage+1<pages);weight(pager,prev);weight(pager,centered((downloadsPage+1)+" / "+pages,12,GRAY,400));weight(pager,next);add(host,pager,-1,dp(48));}
        space(host,6);TextView folder=centered("Scan folder",12,BLUE,600);tap(folder,WHITE,12,this::pickLargeFolder);add(host,folder,-1,dp(48));space(host,5);add(host,txt("Folder results are read-only. Choose files to enable removal where supported.",11,GRAY,400),-1,-2);update.run();
    }
    private int largeCategory(DownloadFiles.Item item){
        if(item.type==DownloadFiles.APK)return 0;if("ZIP".equalsIgnoreCase(downloadType(item))||"application/zip".equalsIgnoreCase(item.mime))return 1;if("PDF".equalsIgnoreCase(downloadType(item))||"application/pdf".equalsIgnoreCase(item.mime))return 2;
        String ext=downloadType(item).toLowerCase(java.util.Locale.ROOT);if(item.mime.startsWith("audio/")||java.util.Arrays.asList("mp3","wav","flac","m4a","ogg","aac","opus","wma").contains(ext))return 3;return 4;
    }
    private void confirmManualLargeClean(){showManualLargeReview(0);}
    private void showManualLargeReview(int page){
        if(!manualLargeWorkspace()||duplicateSheet==null||downloadsBusy||downloadsPicking||downloadsSignal!=null||!overviewForeground)return;
        pruneLargeSelection();if(downloadSelected.isEmpty()){showDownloads();return;}
        final java.util.Set<String> snapshot=new java.util.HashSet<>(downloadSelected);
        java.util.List<DownloadFiles.Item> chosen=new java.util.ArrayList<>();long bytes=0;
        for(DownloadFiles.Item item:downloadItems)if(snapshot.contains(item.uri.toString())&&downloadEligible(item)){chosen.add(item);bytes+=Math.max(0,item.bytes);}
        if(chosen.size()!=snapshot.size()||chosen.size()>DownloadFiles.DELETE_LIMIT){downloadSelected.clear();showDownloads();return;}
        int pages=Math.max(1,(chosen.size()+9)/10),pos=Math.max(0,Math.min(page,pages-1));
        LinearLayout root=column(),body=scanBody(root);add(body,txt(chosen.size()+" "+tr("files selected"),20,INK,700),-1,-2);space(body,5);add(body,txt(scanBytes(bytes),22,BLUE,600),-1,-2);space(body,8);
        add(body,txt("Removing documents may be permanent. Review the exact files and back up anything important.",13,GRAY,400),-1,-2);space(body,10);
        for(int n=pos*10;n<Math.min(chosen.size(),(pos+1)*10);n++){DownloadFiles.Item item=chosen.get(n);LinearLayout line=row();line.setBackground(round(BG,12));pad(line,10,8);LinearLayout copy=column();TextView title=txt(item.name,13,INK,600);title.setMaxLines(3);add(copy,title,-1,-2);space(copy,3);TextView path=txt(item.id,11,GRAY,400);path.setMaxLines(3);add(copy,path,-1,-2);add(copy,txt(downloadSize(item),12,GRAY,500),-1,-2);weight(line,copy);TextView keep=centered("Keep",12,BLUE,600);tap(keep,WHITE,10,()->{downloadSelected.remove(item.uri.toString());downloadKeep.add(downloadKeepKey(item));showManualLargeReview(pos);});add(line,keep,dp(54),dp(48));add(body,line,-1,-2);space(body,6);}
        if(pages>1)duplicatePager(body,pos,pages,()->showManualLargeReview(pos-1),()->showManualLargeReview(pos+1));
        final StringBuilder names=new StringBuilder();for(DownloadFiles.Item item:chosen)names.append("\n• ").append(item.name);
        TextView confirm=centered("Remove permanently",15,Color.WHITE,600);tap(confirm,0xffd92d20,UiPolish.BUTTON_RADIUS,()->privacyDialog().setTitle(tr("Permanently remove files?")).setMessage(tr("The selected files may not be recoverable.")+"\n"+names).setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Remove permanently"),(d,w)->{if(manualLargeWorkspace()&&overviewForeground&&downloadSelected.equals(snapshot)&&!downloadsBusy&&downloadsSignal==null){showDownloads();removeDownloads();}}).show());confirm.setMinHeight(dp(52));confirm.setPadding(dp(10),dp(8),dp(10),dp(8));add(root,confirm,-1,-2);space(root,5);add(root,centered("This does not uninstall any apps.",11,GRAY,400),-1,-2);
        presentDuplicateWorkspace(root,"Review large files",false,false,this::showDownloads);
    }
    private void showManualLargeFiles(){
        pruneLargeSelection();
        LinearLayout root=column(),body=scanBody(root);body.setPadding(0,dp(4),0,dp(8));
        java.util.List<DownloadFiles.Item> visible=new java.util.ArrayList<>();long visibleBytes=0;for(DownloadFiles.Item item:downloadItems)if(downloadsFilter<0||largeCategory(item)==downloadsFilter){visible.add(item);visibleBytes+=Math.max(0,item.bytes);}
        add(body,txt(manualLargeScanned||!downloadItems.isEmpty()?scanBytes(visibleBytes):"—",manualSummarySize(),INK,700),-1,-2);space(body,4);add(body,txt(visible.size()+" "+tr("large files"),13,GRAY,400),-1,-2);space(body,4);if(manualLargePartial)add(body,txt("Partial scan results · Only accessible files are listed.",11,GRAY,500),-1,-2);space(body,6);
        LinearLayout access=row();TextView folder=centered("Scan folder",13,BLUE,600),files=centered("Choose files",13,BLUE,600);
        tap(folder,WHITE,14,this::pickLargeFolder);tap(files,WHITE,14,this::pickDownloads);access.addView(folder,new LinearLayout.LayoutParams(0,dp(44),1f));gap(access,8);access.addView(files,new LinearLayout.LayoutParams(0,dp(44),1f));add(body,access,-1,-2);space(body,5);
        add(body,txt("100 MiB+ · Folder results are read-only. Choose files to enable removal where supported.",11,GRAY,400),-1,-2);space(body,10);
        String[] labels={"All","APK","ZIP","PDF","Audio","Others"};LinearLayout filters=row();android.widget.HorizontalScrollView strip=new android.widget.HorizontalScrollView(this);strip.setHorizontalScrollBarEnabled(false);
        for(int j=0;j<labels.length;j++){final int category=j-1;if(j>0)gap(filters,5);boolean chosen=downloadsFilter==category;TextView chip=centered(labels[j],13,chosen?Color.WHITE:GRAY,600);tap(chip,chosen?BLUE:BG,12,()->{downloadsFilter=category;downloadsPage=0;showDownloads();});chip.setSelected(chosen);markNavigationRole(chip);chip.setPadding(dp(13),0,dp(13),0);add(filters,chip,-2,dp(42));}strip.addView(filters,new android.widget.FrameLayout.LayoutParams(-2,-2));add(body,strip,-1,-2);strip.post(()->{int index=(downloadsFilter+1)*2;if(index>=0&&index<filters.getChildCount())strip.smoothScrollTo(filters.getChildAt(index).getLeft(),0);});space(body,8);
        java.util.Comparator<DownloadFiles.Item> cmp=downloadsSort==1?java.util.Comparator.comparingLong((DownloadFiles.Item i)->i.bytes).reversed():downloadsSort==2?java.util.Comparator.comparing((DownloadFiles.Item i)->i.name,String.CASE_INSENSITIVE_ORDER):java.util.Comparator.comparingLong((DownloadFiles.Item i)->i.modified).reversed();visible.sort(cmp.thenComparing(i->i.id));
        String[] sorts={"Newest first","Largest first","Name"};LinearLayout toolbar=row();TextView sort=centered(tr(sorts[downloadsSort])+"  ▾",13,INK,500);sort.setPadding(dp(8),0,dp(8),0);sort.setContentDescription(tr("Sort files")+", "+tr(sorts[downloadsSort]));tap(sort,WHITE,16,()->privacyDialog().setTitle(tr("Sort files")).setSingleChoiceItems(new String[]{tr(sorts[0]),tr(sorts[1]),tr(sorts[2])},downloadsSort,(dialog,index)->{downloadsSort=index;downloadsPage=0;dialog.dismiss();showDownloads();}).setNegativeButton(tr("Cancel"),null).show());add(toolbar,sort,-2,dp(44));stretch(toolbar);add(toolbar,UiKit.headerIcon(this,"refresh",tr("Refresh large files"),BLUE,dark,this::refreshManualLarge),dp(44),dp(44));
        java.util.List<Runnable> visibleMarks=new java.util.ArrayList<>();
        TextView select=centered("",13,BLUE,600);tap(select,BG,8,()->{boolean any=false;for(DownloadFiles.Item item:visible)if(downloadSelected.contains(item.uri.toString()))any=true;if(any){for(DownloadFiles.Item item:visible)downloadSelected.remove(item.uri.toString());}else for(DownloadFiles.Item item:visible){if(downloadSelected.size()>=DownloadFiles.DELETE_LIMIT)break;if(downloadEligible(item))downloadSelected.add(item.uri.toString());}refreshManualSelection(visibleMarks);});add(toolbar,select,-2,dp(44));addManualToolbar(body,toolbar,sort,select);space(body,8);
        TextView amount=txt("",24,INK,700),count=txt("",12,GRAY,400),delete=centered("Clean",16,Color.WHITE,600);
        Runnable update=()->{long bytes=0;for(DownloadFiles.Item item:downloadItems)if(downloadSelected.contains(item.uri.toString())&&downloadEligible(item))bytes+=Math.max(0,item.bytes);amount.setText(scanBytes(bytes));count.setText(downloadSelected.size()+" "+tr("files selected"));int eligible=0,chosen=0;for(DownloadFiles.Item item:visible)if(downloadEligible(item)){eligible++;if(downloadSelected.contains(item.uri.toString()))chosen++;}select.setText(tr(chosen>0?"Deselect all":eligible>DownloadFiles.DELETE_LIMIT?"Select 50":"Select all"));select.setEnabled(eligible>0);delete.setEnabled(!downloadSelected.isEmpty()&&downloadSelected.size()<=DownloadFiles.DELETE_LIMIT&&downloadsSignal==null);delete.setAlpha(delete.isEnabled()?1f:.45f);};
        LinearLayout list=column();pad(list,0,3);int perPage=20,pages=Math.max(1,(visible.size()+perPage-1)/perPage);downloadsPage=Math.max(0,Math.min(downloadsPage,pages-1));
        if(visible.isEmpty()){pad(list,14,18);add(list,centered(!manualLargeScanned?"Choose files or a folder":manualLargePartial?"Scan incomplete · Refresh to check":"No matching large files",16,INK,600),-1,-2);space(list,6);add(list,centered("Only accessible, supported files are listed.",12,GRAY,400),-1,-2);}
        for(int n=downloadsPage*perPage;n<Math.min(visible.size(),(downloadsPage+1)*perPage);n++){if(n>downloadsPage*perPage)thinRule(list);add(list,manualLargeRow(visible.get(n),update,visibleMarks),-1,-2);}add(body,list,-1,-2);
        if(pages>1){space(body,8);LinearLayout pager=row();TextView prev=centered("Previous",13,BLUE,600),next=centered("Next",13,BLUE,600);tap(prev,WHITE,10,()->{downloadsPage--;showDownloads();});prev.setEnabled(downloadsPage>0);tap(next,WHITE,10,()->{downloadsPage++;showDownloads();});next.setEnabled(downloadsPage+1<pages);weight(pager,prev);weight(pager,centered((downloadsPage+1)+" / "+pages,12,GRAY,400));weight(pager,next);add(body,pager,-1,dp(44));}
        thinRule(root);space(root,8);LinearLayout footer=row(),metric=column();add(metric,amount,-1,-2);space(metric,3);add(metric,count,-1,-2);weight(footer,metric);gap(footer,10);
        tap(delete,BLUE,UiPolish.BUTTON_RADIUS,this::confirmManualLargeClean);FluidCleanOverlay.markAction(delete);delete.setContentDescription(tr("Delete selected files permanently"));footer.addView(delete,new LinearLayout.LayoutParams(0,dp(52),1f));addManualActionFooter(root,footer,metric,delete);space(root,5);add(root,centered("Delete may permanently remove selected files.",12,dark?0xffffb4a8:0xffb42318,600),-1,-2);
        visibleMarks.add(update);update.run();presentManualWorkspace(root,"Large files",false,false,this::leaveAgentTool,"files:"+downloadsFilter+":"+downloadsSort+":"+downloadsPage);
    }
    private LinearLayout manualLargeRow(DownloadFiles.Item item,Runnable changed,java.util.List<Runnable> visibleMarks){
        LinearLayout line=row();FluidCleanOverlay.mark(line,item.uri.toString());line.setMinimumHeight(dp(60));line.setPadding(0,dp(7),0,dp(7));
        int category=manualLargeType(item);int tint=category==0?0xffd38a19:category==1?GREEN:category==2?(dark?0xffff8d8d:0xffd64848):item.type==DownloadFiles.ARCHIVE?(dark?0xffb6a5ff:0xff7564cd):BLUE;
        int background=category==0?surface(0xfffff4df):category==1?surface(0xffe8f6ed):category==2?surface(0xffffeeee):PALE;
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(background,10));mark.addView(new Glyph(this,item.type==DownloadFiles.APK?"apps":item.type==DownloadFiles.ARCHIVE?"folder":"document",tint),new FrameLayout.LayoutParams(dp(23),dp(23),Gravity.CENTER));add(line,mark,dp(42),dp(42));gap(line,10);
        LinearLayout details=column();TextView name=txt(item.name,14,INK,600);name.setMaxLines(1);name.setEllipsize(android.text.TextUtils.TruncateAt.END);add(details,name,-1,-2);space(details,4);
        TextView info=txt(downloadSize(item)+" · "+downloadType(item)+(!downloadEligible(item)?item.protectedItem||downloadKeep.contains(downloadKeepKey(item))?" · Keep":" · Read-only":""),11,GRAY,400);info.setMaxLines(2);add(details,info,-1,-2);tap(details,WHITE,8,()->showDownloadSheet(item));weight(line,details);gap(line,5);
        FrameLayout hit=new FrameLayout(this);String id=item.uri.toString();boolean eligible=downloadEligible(item);
        Runnable render=()->{boolean chosen=downloadSelected.contains(id);hit.removeAllViews();hit.addView(new Glyph(this,!eligible?"lock":chosen?"selected":"unselected",!eligible?GRAY:chosen?BLUE:GRAY),new FrameLayout.LayoutParams(dp(24),dp(24),Gravity.CENTER));hit.setSelected(chosen);hit.setContentDescription(item.name+", "+tr(!eligible?"Read-only":chosen?"Selected":"Not selected"));};
        if(eligible){hit.setOnClickListener(v->{if(!downloadSelected.remove(id)){if(downloadSelected.size()>=DownloadFiles.DELETE_LIMIT){folderToast("Select up to 50 files at a time");return;}downloadSelected.add(id);}render.run();changed.run();});hit.setFocusable(true);markNavigationRole(hit);}else hit.setEnabled(false);render.run();if(visibleMarks!=null)visibleMarks.add(render);add(line,hit,dp(48),dp(48));return line;
    }
    private void renderDownloadList(LinearLayout host,TextView count,TextView amount,TextView action){
        host.removeAllViews();java.util.List<DownloadFiles.Item> visible=new java.util.ArrayList<>();String query=downloadsQuery.trim().toLowerCase(java.util.Locale.ROOT);
        for(DownloadFiles.Item i:downloadItems)if((!largeFilesMode||i.bytes>=largeMinimum())&&(downloadsFilter<0||(clutterMode?ClutterRules.category(i.name,i.mime):i.type)==downloadsFilter)&&(i.name+" "+i.mime).toLowerCase(java.util.Locale.ROOT).contains(query))visible.add(i);
        java.util.Comparator<DownloadFiles.Item> cmp=downloadsSort==1?java.util.Comparator.comparingLong((DownloadFiles.Item i)->i.bytes).reversed():downloadsSort==2?java.util.Comparator.comparing((DownloadFiles.Item i)->i.name,String.CASE_INSENSITIVE_ORDER):java.util.Comparator.comparingLong((DownloadFiles.Item i)->i.modified).reversed();visible.sort(cmp.thenComparing(i->i.id));
        LinearLayout heading=row(),label=column();add(label,txt(clutterMode?(downloadsFilter<0?"All review files":ClutterRules.LABELS[downloadsFilter]):largeFilesMode?"Large files":downloadsFilter<0?"All files":new String[]{"APK","Archives","Docs"}[downloadsFilter],17,INK,600),-1,-2);space(label,4);long visibleBytes=0,maxBytes=1;for(DownloadFiles.Item file:visible){visibleBytes+=Math.max(0,file.bytes);maxBytes=Math.max(maxBytes,file.bytes);}final long barMax=maxBytes;
        add(label,txt(visible.size()+" "+tr("files")+(largeFilesMode?" · "+scanBytes(visibleBytes):""),12,GRAY,400),-1,-2);weight(heading,label);
        int eligible=0;for(DownloadFiles.Item i:visible)if(downloadEligible(i))eligible++;
        TextView select=txt(downloadSelected.isEmpty()?(eligible>DownloadFiles.DELETE_LIMIT?"Select 50":"Select all"):"Deselect all",12,BLUE,600);tap(select,BG,8,()->{if(!downloadSelected.isEmpty())downloadSelected.clear();else for(DownloadFiles.Item i:visible){if(downloadSelected.size()>=DownloadFiles.DELETE_LIMIT)break;if(downloadEligible(i))downloadSelected.add(i.uri.toString());}renderDownloadList(host,count,amount,action);});select.setEnabled(eligible>0||!downloadSelected.isEmpty());add(heading,select,-2,dp(44));gap(heading,8);
        FrameLayout sort=new FrameLayout(this);sort.addView(new Glyph(this,"more",BLUE),new FrameLayout.LayoutParams(dp(20),dp(20),Gravity.CENTER));sort.setContentDescription(tr("Sort files"));tap(sort,WHITE,18,()->privacyDialog().setTitle(tr("Sort files")).setSingleChoiceItems(new String[]{tr("Newest first"),tr("Largest first"),tr("Name")},downloadsSort,(d,i)->{downloadsSort=i;downloadsPage=0;d.dismiss();renderDownloadList(host,count,amount,action);}).setNegativeButton(tr("Cancel"),null).show());add(heading,sort,dp(38),dp(38));add(host,heading,-1,-2);space(host,7);
        LinearLayout list=card();pad(list,12,5);int pages=Math.max(1,(visible.size()+19)/20);downloadsPage=Math.max(0,Math.min(downloadsPage,pages-1));
        if(visible.isEmpty()){pad(list,14,20);add(list,centered(downloadItems.isEmpty()?"Choose files to get started":"No matching files",15,INK,600),-1,-2);space(list,6);add(list,centered(downloadItems.isEmpty()?((largeFilesMode||clutterMode)?"Choose files or scan an accessible folder.":"Choose files from Downloads in the system picker."):"Try a different search or filter.",12,GRAY,400),-1,-2);}
        for(int n=downloadsPage*20;n<Math.min(visible.size(),(downloadsPage+1)*20);n++){
            DownloadFiles.Item i=visible.get(n);if(n>downloadsPage*20)thinRule(list);LinearLayout line=row();line.setMinimumHeight(dp(66));line.setPadding(0,dp(8),0,dp(8));
            FrameLayout icon=new FrameLayout(this);icon.setBackground(round(BG,10));icon.addView(new Glyph(this,downloadGlyph(i.type),downloadColor(i.type)),new FrameLayout.LayoutParams(dp(22),dp(22),Gravity.CENTER));add(line,icon,dp(40),dp(40));gap(line,9);
            LinearLayout details=column();TextView name=txt(i.name,13,INK,600);name.setMaxLines(1);name.setEllipsize(android.text.TextUtils.TruncateAt.END);add(details,name,-1,-2);space(details,4);add(details,txt((clutterMode?tr(ClutterRules.REASONS[ClutterRules.category(i.name,i.mime)]):downloadType(i))+" · "+downloadDate(i),11,GRAY,400),-1,-2);
            if(!downloadEligible(i)){space(details,3);add(details,txt(i.protectedItem||downloadKeep.contains(i.uri.toString())?"Keep":"Read-only",10,GREEN,500),-1,-2);}
            tap(details,WHITE,8,()->showDownloadSheet(i));weight(line,details);gap(line,5);add(line,txt(downloadSize(i),11,INK,600),-2,-2);
            android.widget.CheckBox check=new android.widget.CheckBox(this);check.setButtonTintList(ColorStateList.valueOf(BLUE));check.setChecked(downloadSelected.contains(i.uri.toString()));check.setEnabled(downloadEligible(i));check.setContentDescription(i.name);check.setOnCheckedChangeListener((v,checked)->{String id=i.uri.toString();if(checked&&downloadSelected.size()>=DownloadFiles.DELETE_LIMIT&&!downloadSelected.contains(id)){v.setChecked(false);folderToast("Select up to 50 files at a time");return;}if(checked)downloadSelected.add(id);else downloadSelected.remove(id);downloadFooter(count,amount,action);});add(line,check,dp(42),dp(42));add(list,line,-1,-2);
            if(largeFilesMode){android.widget.ProgressBar progress=new android.widget.ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(1000);progress.setProgress((int)Math.max(0,Math.min(1000,i.bytes*1000d/barMax)));progress.setProgressTintList(ColorStateList.valueOf(downloadColor(i.type)));progress.setProgressBackgroundTintList(ColorStateList.valueOf(surface(0xffededf1)));progress.setContentDescription(downloadSize(i));add(list,progress,-1,dp(5));space(list,8);}
        }add(host,list,-1,-2);
        if(pages>1){space(host,8);LinearLayout pager=row();TextView prev=centered("Previous",13,BLUE,600),next=centered("Next",13,BLUE,600);tap(prev,WHITE,12,()->{downloadsPage--;renderDownloadList(host,count,amount,action);});prev.setEnabled(downloadsPage>0);prev.setAlpha(downloadsPage>0?1:.4f);tap(next,WHITE,12,()->{downloadsPage++;renderDownloadList(host,count,amount,action);});next.setEnabled(downloadsPage+1<pages);next.setAlpha(downloadsPage+1<pages?1:.4f);weight(pager,prev);weight(pager,centered((downloadsPage+1)+" / "+pages,13,GRAY,400));weight(pager,next);add(host,pager,-1,dp(48));}
        downloadFooter(count,amount,action);
    }
    private String largeNavigationAnchor(DownloadFiles.Item item){return item.uri+"|"+item.bytes+"|"+item.modified;}
    private void showManualLargeDetails(DownloadFiles.Item item){
        if(duplicateSheet==null||!duplicateSheet.isShowing()||isDestroyed()||isFinishing()||downloadsBusy)return;
        dismissLargeDetailSheet();markManualDetail(2,largeNavigationAnchor(item),0,false);AgentSmartSheet sheet=new AgentSmartSheet(this,7,tr("File details"),dark,navigationMotion(),false,tr("Expand sheet"),tr("Collapse sheet"),tr("Close sheet"));largeDetailSheet=sheet;
        LinearLayout root=column(),body=scanBody(root);root.setBackgroundColor(WHITE);body.setPadding(0,dp(4),0,dp(8));
        int category=largeCategory(item);int tint=category==0?GREEN:category==1?0xffd38a19:category==2?0xffd64848:category==3?0xff7564cd:BLUE;int bg=category==0?surface(0xffe8f6ed):category==1?surface(0xfffff4df):category==2?surface(0xffffeeee):category==3?surface(0xfff0ebff):PALE;
        LinearLayout hero=column();hero.setGravity(Gravity.CENTER_HORIZONTAL);FrameLayout mark=new FrameLayout(this);mark.setBackground(round(bg,20));mark.addView(new Glyph(this,category==0?"apps":category==1?"folder":"document",tint),new FrameLayout.LayoutParams(dp(40),dp(40),Gravity.CENTER));add(hero,mark,dp(76),dp(76));space(hero,7);TextView name=centered(item.name,16,INK,700);name.setMaxLines(2);add(hero,name,-1,-2);space(hero,5);add(hero,centered(downloadSize(item),26,INK,700),-1,-2);add(body,hero,-1,-2);space(body,10);
        LinearLayout info=column();info.setBackground(round(BG,14));pad(info,12,6);String location=item.verifiedLocation?item.id:tr("Downloads provider · location unverified");
        String[][] data={{"Type",downloadType(item)},{"Location",location},{"Modified",downloadDate(item)},{"Size",downloadSize(item)},{"Access",item.canDelete?tr("Read and remove"):tr("Read-only")}};
        for(int i=0;i<data.length;i++){if(i>0)thinRule(info);LinearLayout line=row();line.setMinimumHeight(dp(38));weight(line,txt(data[i][0],12,GRAY,500));TextView value=txt(data[i][1],12,INK,600);value.setMaxLines(3);line.addView(value,new LinearLayout.LayoutParams(0,-2,1f));add(info,line,-1,-2);}add(body,info,-1,-2);space(body,8);
        Runnable back=()->{dismissLargeDetailSheet();showDownloads();};if(item.type!=DownloadFiles.APK){TextView open=centered("Open file",14,BLUE,600);tap(open,BG,12,()->{dismissLargeDetailSheet();openDownloadFile(item);});add(body,open,-1,dp(44));}
        String id=item.uri.toString();LinearLayout actions=row();TextView keep=centered("",13,BLUE,600),select=centered("",13,Color.WHITE,600);Runnable sync=()->{keep.setText(tr(item.protectedItem?"Protected":downloadKeep.contains(downloadKeepKey(item))?"Remove keep mark":"Keep"));keep.setEnabled(!item.protectedItem);select.setText(tr(!item.canDelete?"Read-only":downloadSelected.contains(id)?"Deselect":"Select"));select.setEnabled(downloadEligible(item));select.setAlpha(downloadEligible(item)?1:.45f);};
        tap(keep,PALE,12,()->{if(item.protectedItem)return;if(!downloadKeep.remove(downloadKeepKey(item))){downloadKeep.add(downloadKeepKey(item));downloadSelected.remove(id);}sync.run();});tap(select,BLUE,12,()->{if(!downloadEligible(item)||downloadsBusy)return;if(!downloadSelected.remove(id)){if(downloadSelected.size()>=DownloadFiles.DELETE_LIMIT){folderToast("Select up to 50 files at a time");return;}downloadSelected.add(id);}sync.run();});weight(actions,keep);gap(actions,8);weight(actions,select);add(root,actions,-1,dp(48));sync.run();
        sheet.setOnDismissListener(d->{if(largeDetailSheet==sheet){largeDetailSheet=null;if(!isDestroyed()&&!isFinishing()&&manualLargeWorkspace()&&duplicateSheet!=null&&overviewForeground)showDownloads();}});sheet.setWorkspace(tr("File details"),root,back,false);sheet.show();if(sheet.getWindow()!=null)UiKit.systemBars(sheet.getWindow(),WHITE,dark);
    }
    private void showDownloadSheet(DownloadFiles.Item item){
        if(manualLargeWorkspace()){showManualLargeDetails(item);return;}
        if(downloadSheet!=null)downloadSheet.dismiss();android.app.Dialog dialog=new android.app.Dialog(this);downloadSheet=dialog;dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout sheet=column();GradientDrawable bg=new GradientDrawable();bg.setColor(WHITE);float r=dp(26);bg.setCornerRadii(new float[]{r,r,r,r,0,0,0,0});sheet.setBackground(bg);pad(sheet,20,12);
        FrameLayout handle=new FrameLayout(this);View bar=new View(this);bar.setBackground(round(0xffc7c7cc,4));handle.addView(bar,new FrameLayout.LayoutParams(dp(36),dp(4),Gravity.CENTER));add(sheet,handle,-1,dp(22));space(sheet,7);
        LinearLayout title=row();FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,15));mark.addView(new Glyph(this,downloadGlyph(item.type),downloadColor(item.type)),new FrameLayout.LayoutParams(dp(28),dp(28),Gravity.CENTER));add(title,mark,dp(58),dp(58));gap(title,12);LinearLayout labels=column();TextView name=txt(item.name,17,INK,700);name.setMaxLines(3);add(labels,name,-1,-2);space(labels,5);add(labels,txt(downloadSize(item)+" · "+downloadType(item),13,GRAY,400),-1,-2);weight(title,labels);add(sheet,title,-1,-2);space(sheet,14);thinRule(sheet);
        for(String[] data:new String[][]{{"Location",item.verifiedLocation?((largeFilesMode||clutterMode)?item.id:tr("Downloads")):tr("Downloads provider · location unverified")},{"Modified",downloadDate(item)},{"Access",item.canDelete?tr("Read and remove"):tr("Read-only")}}){LinearLayout line=row();line.setMinimumHeight(dp(42));weight(line,txt(data[0],13,GRAY,400));TextView value=txt(data[1],12,INK,500);value.setMaxLines(2);line.addView(value,new LinearLayout.LayoutParams(0,-2,1f));add(sheet,line,-1,-2);}thinRule(sheet);space(sheet,10);
        if(clutterMode){space(sheet,8);add(sheet,txt(ClutterRules.REASONS[ClutterRules.category(item.name,item.mime)],13,GRAY,400),-1,-2);space(sheet,6);add(sheet,txt("Filename hints do not prove a file is unnecessary.",12,GRAY,400),-1,-2);space(sheet,8);}
        // Never launch APK installers from a cleanup manager.
        if(!clutterMode&&item.type!=DownloadFiles.APK)scanButton(sheet,"Open file",false,()->{dialog.dismiss();openDownloadFile(item);});
        String id=item.uri.toString();scanButton(sheet,downloadKeep.contains(id)?"Remove keep mark":"Keep this file",false,()->{if(!downloadKeep.remove(id)){downloadKeep.add(id);downloadSelected.remove(id);}dialog.dismiss();showDownloads();});space(sheet,6);
        if(downloadEligible(item))scanButton(sheet,downloadSelected.contains(id)?"Deselect file":"Select for cleanup",true,()->{if(!downloadSelected.remove(id)){if(downloadSelected.size()>=DownloadFiles.DELETE_LIMIT){folderToast("Select up to 50 files at a time");return;}downloadSelected.add(id);}dialog.dismiss();showDownloads();});
        else add(sheet,txt("Protected or read-only files cannot be removed here.",12,GRAY,400),-1,-2);
        space(sheet,7);scanButton(sheet,"Done",false,dialog::dismiss);dialog.setContentView(sheet);dialog.setOnDismissListener(d->{if(downloadSheet==dialog)downloadSheet=null;});
        android.view.Window window=dialog.getWindow();if(window!=null){window.setBackgroundDrawableResource(android.R.color.transparent);window.setGravity(Gravity.BOTTOM);window.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);}
        dialog.show();if(window!=null)window.setLayout(-1,-2);
    }
    private void openDownloadFile(DownloadFiles.Item item){
        if(item.type==DownloadFiles.APK)return;
        android.content.Intent intent=new android.content.Intent(android.content.Intent.ACTION_VIEW);intent.setDataAndType(item.uri,item.mime);intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try{downloadsOpening=true;startActivity(intent);}catch(RuntimeException e){downloadsOpening=false;folderToast("No app available to open this file");}
    }
    private void showDownloadReview(){
        if(downloadSelected.isEmpty()){showDownloads();return;}downloadsReview=true;
        LinearLayout root=scanShell("Review cleanup",this::showDownloads),body=scanBody(root);add(body,txt(downloadSelected.size()+" "+tr("files selected"),22,INK,700),-1,-2);space(body,8);
        add(body,txt("These documents do not support Android media Trash. Removing them may be permanent. Review every file and keep a backup.",14,GRAY,400),-1,-2);space(body,12);
        LinearLayout list=card();int n=0;long size=0;for(DownloadFiles.Item item:downloadItems)if(downloadSelected.contains(item.uri.toString())&&downloadEligible(item)){if(n++>0)thinRule(list);LinearLayout line=row();line.setMinimumHeight(dp(52));TextView name=txt(item.name,13,INK,500);name.setMaxLines(2);weight(line,name);gap(line,7);add(line,txt(downloadSize(item),12,GRAY,500),-2,-2);add(list,line,-1,-2);size+=Math.max(0,item.bytes);}add(body,list,-1,-2);space(body,10);add(body,txt(scanBytes(size)+" · "+tr("Selected size"),15,INK,600),-1,-2);
        TextView remove=centered("Permanently remove files",15,Color.WHITE,600);tap(remove,0xffd92d20,25,()->privacyDialog().setTitle(tr("Permanently remove files?")).setMessage(tr("The selected files may not be recoverable. This does not uninstall any apps. Continue only after reviewing and backing up important files.")).setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Remove permanently"),(d,w)->removeDownloads()).show());add(root,remove,-1,dp(52));presentAgentFinalApproval(root,"Approve file removal",this::showDownloads);
    }
    private void removeDownloads(){
        if(agentTaskOrigin){if(!overviewForeground||!liveNativeAgentSession()){dismissAgentApproval();showAgent();return;}dismissAgentApproval();}
        if(downloadsBusy||downloadsPicking||downloadsSignal!=null||downloadSelected.isEmpty()||!overviewForeground)return;
        java.util.List<DownloadFiles.Item> selected=new java.util.ArrayList<>();for(DownloadFiles.Item i:downloadItems)if(downloadSelected.contains(i.uri.toString())&&downloadEligible(i))selected.add(i);
        if(selected.size()!=downloadSelected.size()||selected.size()>DownloadFiles.DELETE_LIMIT){downloadSelected.clear();refreshDownloads();return;}
        final DownloadFiles engine=downloadEngine();final android.os.CancellationSignal removalSignal=new android.os.CancellationSignal();downloadsSignal=removalSignal;
        downloadsBusy=true;if(manualLargeWorkspace()&&duplicateSheet!=null)duplicateSheet.setWorkspaceLocked(true);if(manualLargeFiles)fluidStatus("Removing selected files");else{LinearLayout root=scanShell("Removing files",removalSignal::cancel),body=scanBody(root);add(body,centered("Checking and removing approved files",18,INK,600),-1,-2);space(body,12);add(body,new android.widget.ProgressBar(this),dp(40),dp(40));space(body,12);scanButton(body,"Cancel remaining",false,removalSignal::cancel);setContentView(root);}
        new Thread(()->{java.util.Set<String> removedIds=new java.util.HashSet<>();int[] result;try{result=engine.remove(selected,removalSignal,removedIds,(examined,total)->runOnUiThread(()->{if(!isDestroyed()&&!isFinishing()&&downloadsBusy&&downloadsSignal==removalSignal&&manualLargeFiles&&fluidOverlay!=null)fluidOverlay.progress(tr("Cleaning"),examined,total);}));}catch(Exception|OutOfMemoryError e){result=new int[]{removedIds.size(),selected.size()-removedIds.size()};}final int removed=result[0],failed=result[1];
            final String detail=removed+" removals reported by the document provider; "+failed+" not removed. Recovered storage has not been measured.";
            final boolean logged=removed==0||history.add(null,"document_cleanup","Document removal reported",detail,0,removed,false);
            runOnUiThread(()->{if(isDestroyed())return;downloadsBusy=false;downloadsSignal=null;deviceOverview=null;if(liveNativeAgentSession()){agentVerifiedSuccess=false;appendAgent(false,detail+(logged?"":" Activity could not be saved."),-1);showAgent();return;}if(manualLargeFiles){downloadsBusy=true;String notice=removed+" "+tr("removals reported by provider")+(failed>0?" · "+failed+" "+tr("not removed"):"")+(!logged?" · "+tr("History unavailable"):"");fluidSuccess(removedIds,notice,()->{downloadsBusy=false;downloadItems.removeIf(item->removedIds.contains(item.uri.toString()));downloadSelected.clear();showDownloads();fluidNotice(notice);});}else{downloadSelected.clear();downloadItems.clear();showCleanupOutcome(removed==0?"No removals reported":failed==0?"File cleanup complete":"File cleanup partial",detail,removed,0,removed>0&&failed==0,logged);}});
        },"Clenova-downloads-remove").start();
    }

    private void showManualLargeCompletion(int removed,int failed,boolean logged){
        completionVisible=true;downloadsVisible=false;downloadsReview=false;
        LinearLayout root=column();root.setBackgroundColor(BG);root.setPadding(dp(UiKit.gutter(this)),v(12),dp(UiKit.gutter(this)),v(14));UiKit.systemBars(getWindow(),BG,dark);
        add(root,centered("Cleanup result",17,INK,600),-1,dp(48));LinearLayout body=scanBody(root),hero=column();hero.setGravity(Gravity.CENTER_HORIZONTAL);space(body,24);
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,64));mark.addView(new Glyph(this,removed>0&&failed==0?"selected":"shield",BLUE),new FrameLayout.LayoutParams(dp(66),dp(66),Gravity.CENTER));add(hero,mark,dp(126),dp(126));space(hero,18);
        add(hero,centered(removed==0?"No files removed":failed==0?"All done.":"Cleanup partial",26,INK,700),-1,-2);space(hero,12);add(hero,centered(Integer.toString(removed),36,INK,700),-1,-2);space(hero,5);add(hero,centered("Files reported removed · "+failed+" not removed",14,GRAY,400),-1,-2);space(hero,10);add(hero,centered("Actual recovered storage has not been measured.",12,GRAY,400),-1,-2);if(!logged){space(hero,7);add(hero,centered("Activity could not be saved.",12,GRAY,400),-1,-2);}add(body,hero,-1,-2);scanButton(root,"Done",true,this::showTools);setContentView(root);
    }
    private void openUsageSettings(){
        if(unusedVisible)unusedExternal=true;
        try{startActivity(new android.content.Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS));}
        catch(RuntimeException e){unusedExternal=false;folderToast("Usage access settings unavailable");}
    }
    private void openUnusedApps(){
        if(cleanScroll!=null){cleanScrollY=cleanScroll.getScrollY();cleanScroll=null;}
        scanResult=null;unusedVisible=true;unusedReview=false;unusedDays=30;unusedSort=0;unusedPage=0;unusedSelected.clear();unusedKeep.clear();refreshUnusedApps();
    }
    private void refreshUnusedApps(){
        if(unusedUninstallPending||manualUninstallActive||verifyingCleanup)return;if(unusedSignal!=null)unusedSignal.cancel();unusedSignal=null;unusedGeneration++;unusedSelected.clear();unusedReview=false;unusedPage=0;unusedResult=null;
        if(!UnusedAppScan.allowed(this)){showUnusedPermission();return;}
        final android.os.CancellationSignal signal=new android.os.CancellationSignal();unusedSignal=signal;final int generation=++unusedGeneration;
        LinearLayout root=scanShell("Unused apps",this::leaveAgentTool),body=scanBody(root);add(body,centered("Checking app usage",20,INK,600),-1,-2);space(body,12);add(body,new android.widget.ProgressBar(this),dp(42),dp(42));space(body,12);add(body,centered("Your apps stay installed during scanning.",13,GRAY,400),-1,-2);if(manualUnused)presentDuplicateWorkspace(root,"Unused apps",false,true,this::leaveAgentTool);else setContentView(root);
        new Thread(()->{try{
            UnusedAppScan.Result result=new UnusedAppScan(this).run(signal);
            runOnUiThread(()->{if(generation!=unusedGeneration||isDestroyed()||!unusedVisible)return;unusedSignal=null;unusedResult=result;if(result.allowed){applyManualPosition(5);showUnusedApps();}else{applyingManualPosition=null;showUnusedPermission();}});
        }catch(Exception|OutOfMemoryError e){runOnUiThread(()->{if(generation!=unusedGeneration||isDestroyed()||!unusedVisible)return;unusedSignal=null;unusedResult=new UnusedAppScan.Result();unusedResult.allowed=UnusedAppScan.allowed(this);unusedResult.partial=true;showUnusedApps();folderToast("App usage could not be read");});}},"Clenova-app-usage").start();
    }
    private void showUnusedPermission(){
        unusedVisible=true;unusedReview=false;
        LinearLayout root=scanShell("Unused apps",this::leaveAgentTool),body=scanBody(root),hero=card();hero.setGravity(Gravity.CENTER_HORIZONTAL);
        int badge=manualUnused?54:84,glyph=manualUnused?28:40;
        FrameLayout icon=new FrameLayout(this);icon.setBackground(round(PALE,manualUnused?18:24));icon.addView(new Glyph(this,"apps",BLUE),new FrameLayout.LayoutParams(dp(glyph),dp(glyph),Gravity.CENTER));add(hero,icon,dp(badge),dp(badge));space(hero,manualUnused?10:18);
        add(hero,centered("Usage access required",23,INK,700),-1,-2);space(hero,9);add(hero,centered("Android Usage Access lets Clenova review when apps were last used and their available storage statistics.",14,GRAY,400),-1,-2);space(hero,14);
        add(hero,centered("Only checked locally when you request a scan. No automatic uninstall.",13,GREEN,500),-1,-2);add(body,hero,-1,-2);space(body,15);
        if(manualUnused){
            scanButton(body,"Check again",false,this::refreshUnusedApps);
            space(root,6);scanButton(root,"Open Usage Access settings",true,this::openUsageSettings);
            presentDuplicateWorkspace(root,"Unused apps",false,true,this::leaveAgentTool);
        }else{
            scanButton(body,"Open Usage Access settings",true,this::openUsageSettings);
            space(body,8);scanButton(body,"Check again",false,this::refreshUnusedApps);setContentView(root);
        }
    }
    private java.util.List<UnusedAppScan.Item> visibleUnused(){
        java.util.List<UnusedAppScan.Item> list=new java.util.ArrayList<>();if(unusedResult==null)return list;long now=System.currentTimeMillis();
        for(UnusedAppScan.Item item:unusedResult.items)if(item.days(now)>=unusedDays)list.add(item);
        java.util.Comparator<UnusedAppScan.Item> cmp=unusedSort==1?java.util.Comparator.comparingLong((UnusedAppScan.Item i)->i.lastUsed):unusedSort==2?java.util.Comparator.comparing((UnusedAppScan.Item i)->i.name,String.CASE_INSENSITIVE_ORDER):java.util.Comparator.comparingLong((UnusedAppScan.Item i)->i.bytes()).reversed();list.sort(cmp.thenComparing(i->i.pkg));return list;
    }
    private String appStorage(long bytes){return bytes<0?tr("Unknown"):scanBytes(bytes);}
    private String lastUsedLabel(UnusedAppScan.Item item){return Math.max(0,(System.currentTimeMillis()-item.lastUsed)/UnusedAppScan.DAY)+" "+tr("days since last observed use");}
    private View unusedIcon(UnusedAppScan.Item item,int size){
        FrameLayout frame=new FrameLayout(this);frame.setBackground(round(PALE,13));
        if(item.icon!=null){android.widget.ImageView image=new android.widget.ImageView(this);image.setImageBitmap(item.icon);image.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);frame.addView(image,new FrameLayout.LayoutParams(dp(size),dp(size),Gravity.CENTER));}
        else frame.addView(new Glyph(this,"apps",BLUE),new FrameLayout.LayoutParams(dp(25),dp(25),Gravity.CENTER));
        return frame;
    }
    private void unusedFooter(TextView count,TextView amount,TextView action){
        long total=0;boolean unknown=false;if(unusedResult!=null)for(UnusedAppScan.Item i:unusedResult.items)if(unusedSelected.contains(i.pkg)){if(i.bytes()<0)unknown=true;else total+=i.bytes();}
        count.setText(unusedSelected.size()+" "+tr("apps selected"));amount.setText(scanBytes(total)+(unknown?" + "+tr("Unknown"):""));action.setEnabled(!unusedSelected.isEmpty());action.setAlpha(unusedSelected.isEmpty()?.45f:1f);
    }
    private void showUnusedApps(){
        dismissUnusedDetailSheet();clearFluid();
        if(!UnusedAppScan.allowed(this)||unusedResult==null){unusedSelected.clear();unusedResult=null;showUnusedPermission();return;}
        unusedVisible=true;unusedReview=false;java.util.List<UnusedAppScan.Item> list=visibleUnused();
        if(manualUnused){pruneUnusedSelection(list);showManualUnusedApps(list);return;}
        LinearLayout root=scanShell("Unused apps",this::leaveAgentTool),body=scanBody(root),hero=card(),summary=row(),labels=column();
        long total=0;int unknownSize=0;for(UnusedAppScan.Item i:list){if(i.bytes()<0)unknownSize++;else total+=i.bytes();}
        add(labels,txt("Known storage occupied",13,GRAY,400),-1,-2);space(labels,6);add(labels,txt(scanBytes(total),32,INK,700),-1,-2);space(labels,5);add(labels,txt(list.size()+" "+tr("rarely used apps"),12,GRAY,400),-1,-2);if(unknownSize>0){space(labels,4);add(labels,txt(unknownSize+" "+tr("sizes unavailable"),11,GRAY,400),-1,-2);}weight(summary,labels);gap(summary,8);
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,20));mark.addView(new Glyph(this,"apps",BLUE),new FrameLayout.LayoutParams(dp(36),dp(36),Gravity.CENTER));add(summary,mark,dp(70),dp(70));add(hero,summary,-1,-2);space(hero,12);thinRule(hero);space(hero,10);
        LinearLayout safe=row();add(safe,new Glyph(this,"shield",GREEN),dp(19),dp(19));gap(safe,7);weight(safe,txt("System apps protected",13,GREEN,600));add(hero,safe,-1,-2);add(body,hero,-1,-2);space(body,12);
        LinearLayout filters=row();for(int day:new int[]{30,60,90}){if(day!=30)gap(filters,7);TextView chip=centered(day+"+ "+tr("days"),12,unusedDays==day?Color.WHITE:INK,600);tap(chip,unusedDays==day?BLUE:WHITE,20,()->{unusedDays=day;unusedSelected.clear();unusedPage=0;showUnusedApps();});filters.addView(chip,new LinearLayout.LayoutParams(0,dp(44),1f));}add(body,filters,-1,-2);space(body,12);
        add(body,txt("Filters use observed use and last update. Apps with unknown usage are excluded.",12,GRAY,400),-1,-2);space(body,9);
        LinearLayout heading=row();weight(heading,txt("Rarely used apps",17,INK,600));int eligible=0;for(UnusedAppScan.Item i:list)if(!unusedKeep.contains(i.pkg))eligible++;
        TextView select=txt(unusedSelected.isEmpty()?"Select all":"Deselect all",12,BLUE,600);tap(select,BG,8,()->{if(!unusedSelected.isEmpty())unusedSelected.clear();else for(UnusedAppScan.Item i:list)if(!unusedKeep.contains(i.pkg))unusedSelected.add(i.pkg);showUnusedApps();});select.setEnabled(eligible>0||!unusedSelected.isEmpty());add(heading,select,-2,dp(44));gap(heading,7);
        FrameLayout sort=new FrameLayout(this);sort.addView(new Glyph(this,"more",BLUE),new FrameLayout.LayoutParams(dp(20),dp(20),Gravity.CENTER));sort.setContentDescription(tr("Sort apps"));tap(sort,WHITE,18,()->privacyDialog().setTitle(tr("Sort apps")).setSingleChoiceItems(new String[]{tr("Largest first"),tr("Least recently used"),tr("Name")},unusedSort,(d,i)->{unusedSort=i;unusedPage=0;d.dismiss();showUnusedApps();}).setNegativeButton(tr("Cancel"),null).show());add(heading,sort,dp(38),dp(38));add(body,heading,-1,-2);
        TextView count=txt("",12,GRAY,400),amount=txt("",18,INK,700),review=centered("Review & uninstall",13,Color.WHITE,600);
        int pages=Math.max(1,(list.size()+14)/15);unusedPage=Math.max(0,Math.min(unusedPage,pages-1));LinearLayout group=card();pad(group,12,6);
        if(list.isEmpty()){pad(group,16,22);add(group,centered("No rarely used apps found",17,INK,600),-1,-2);space(group,8);add(group,centered("Available Android usage history may be incomplete.",13,GRAY,400),-1,-2);}
        for(int n=unusedPage*15;n<Math.min(list.size(),(unusedPage+1)*15);n++){UnusedAppScan.Item item=list.get(n);if(n>unusedPage*15)thinRule(group);
            LinearLayout line=row();line.setMinimumHeight(dp(76));line.setPadding(0,dp(8),0,dp(8));View icon=unusedIcon(item,42);icon.setOnClickListener(v->showUnusedSheet(item));add(line,icon,dp(48),dp(48));gap(line,10);
            LinearLayout details=column();TextView name=txt(item.name,14,INK,600);name.setMaxLines(1);name.setEllipsize(android.text.TextUtils.TruncateAt.END);add(details,name,-1,-2);space(details,4);add(details,txt(lastUsedLabel(item),11,GRAY,400),-1,-2);space(details,4);add(details,txt(appStorage(item.bytes()),14,INK,600),-1,-2);if(unusedKeep.contains(item.pkg)){space(details,3);add(details,txt("Keep",11,GREEN,500),-1,-2);}tap(details,WHITE,8,()->showUnusedSheet(item));weight(line,details);
            android.widget.CheckBox check=new android.widget.CheckBox(this);check.setButtonTintList(ColorStateList.valueOf(BLUE));check.setChecked(unusedSelected.contains(item.pkg));check.setEnabled(!unusedKeep.contains(item.pkg));check.setContentDescription(item.name);check.setOnCheckedChangeListener((v,checked)->{if(checked)unusedSelected.add(item.pkg);else unusedSelected.remove(item.pkg);unusedFooter(count,amount,review);});add(line,check,dp(44),dp(44));add(group,line,-1,-2);
        }add(body,group,-1,-2);space(body,10);
        if(pages>1){LinearLayout pager=row();TextView prev=centered("Previous",13,BLUE,600),next=centered("Next",13,BLUE,600);tap(prev,WHITE,12,()->{unusedPage--;showUnusedApps();});prev.setEnabled(unusedPage>0);prev.setAlpha(unusedPage>0?1:.4f);tap(next,WHITE,12,()->{unusedPage++;showUnusedApps();});next.setEnabled(unusedPage+1<pages);next.setAlpha(unusedPage+1<pages?1:.4f);weight(pager,prev);weight(pager,centered((unusedPage+1)+" / "+pages,13,GRAY,400));weight(pager,next);add(body,pager,-1,dp(48));}
        add(body,txt(unusedResult.unknown+" "+tr("apps with unknown usage excluded"),12,GRAY,400),-1,-2);
        if(unusedResult.partial){space(body,5);add(body,txt("Partial scan results",12,GRAY,500),-1,-2);}space(body,8);scanButton(body,"Refresh",false,this::refreshUnusedApps);
        LinearLayout footer=row();footer.setBackground(round(WHITE,18));pad(footer,13,10);LinearLayout selected=column();add(selected,count,-1,-2);space(selected,4);add(selected,amount,-1,-2);weight(footer,selected);gap(footer,8);tap(review,BLUE,24,this::showUnusedReview);review.setPadding(dp(12),0,dp(12),0);add(footer,review,-2,dp(46));add(root,footer,-1,-2);space(root,7);add(root,centered("Nothing uninstalled without your approval.",11,GRAY,400),-1,-2);unusedFooter(count,amount,review);setContentView(root);
    }
    private void pruneUnusedSelection(java.util.List<UnusedAppScan.Item> list){java.util.Set<String> eligible=new java.util.HashSet<>();for(UnusedAppScan.Item item:list)if(!unusedKeep.contains(item.pkg))eligible.add(item.pkg);unusedSelected.retainAll(eligible);}
    private void toggleManualUnused(UnusedAppScan.Item item){if(item==null||unusedKeep.contains(item.pkg)||unusedSignal!=null||manualUninstallActive||unusedUninstallPending||verifyingCleanup||!UnusedAppScan.allowed(this))return;if(!unusedSelected.remove(item.pkg)){if(unusedSelected.size()>=UnusedAppPolicy.MAX_BATCH){folderToast("Select up to 20 apps at a time");return;}unusedSelected.add(item.pkg);}}
    private void showManualUnusedApps(java.util.List<UnusedAppScan.Item> list){
        LinearLayout root=column(),body=scanBody(root);body.setPadding(0,dp(4),0,dp(8));long total=0;int unknown=0,eligibleCount=0;for(UnusedAppScan.Item item:list)if(!unusedKeep.contains(item.pkg)){eligibleCount++;if(item.bytes()<0||total>Long.MAX_VALUE-item.bytes())unknown++;else total+=item.bytes();}
        LinearLayout hero=column();hero.setBackground(round(BG,UiPolish.CARD_RADIUS));pad(hero,14,13);LinearLayout top=row(),copy=column();add(copy,txt(unknown==eligibleCount&&unknown>0?tr("Unknown"):scanBytes(total)+(unknown>0?" +":""),manualSummarySize(),INK,700),-1,-2);space(copy,4);add(copy,txt(eligibleCount+" "+tr("unused apps"),12,GRAY,500),-1,-2);if(unknown>0)add(copy,txt(unknown+" "+tr("sizes unavailable"),11,GRAY,400),-1,-2);weight(top,copy);FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,14));mark.addView(new Glyph(this,"apps",BLUE),new FrameLayout.LayoutParams(dp(28),dp(28),Gravity.CENTER));add(top,mark,dp(50),dp(50));add(hero,top,-1,-2);add(body,hero,-1,-2);space(body,10);
        LinearLayout filters=row();for(int day:new int[]{30,60,90}){if(day!=30)gap(filters,7);boolean chosen=unusedDays==day;TextView chip=centered(day+"+ "+tr("days"),12,chosen?Color.WHITE:INK,600);tap(chip,chosen?BLUE:BG,12,()->{if(unusedDays==day)return;unusedDays=day;unusedSelected.retainAll(visibleUnused().stream().map(i->i.pkg).collect(java.util.stream.Collectors.toSet()));unusedPage=0;showUnusedApps();});chip.setSelected(chosen);markNavigationRole(chip);filters.addView(chip,new LinearLayout.LayoutParams(0,dp(40),1f));}add(body,filters,-1,-2);space(body,8);
        String[] sorts={"Largest first","Least recently used","Name"};LinearLayout toolbar=row();TextView sort=centered(tr(sorts[unusedSort])+"  ▾",13,INK,500);sort.setPadding(dp(9),0,dp(9),0);sort.setContentDescription(tr("Sort apps")+", "+tr(sorts[unusedSort]));
        tap(sort,WHITE,18,()->privacyDialog().setTitle(tr("Sort apps")).setSingleChoiceItems(new String[]{tr(sorts[0]),tr(sorts[1]),tr(sorts[2])},unusedSort,(dialog,which)->{unusedSort=which;unusedPage=0;dialog.dismiss();showUnusedApps();}).setNegativeButton(tr("Cancel"),null).show());add(toolbar,sort,-2,dp(44));stretch(toolbar);add(toolbar,UiKit.headerIcon(this,"refresh",tr("Refresh unused apps"),BLUE,dark,()->{if(!manualUninstallActive&&!unusedUninstallPending&&!verifyingCleanup)refreshUnusedApps();}),dp(44),dp(44));
        java.util.List<Runnable> visibleMarks=new java.util.ArrayList<>();
        TextView select=centered("",13,BLUE,600);tap(select,BG,8,()->{if(!unusedSelected.isEmpty())unusedSelected.clear();else for(UnusedAppScan.Item item:list){if(unusedSelected.size()>=UnusedAppPolicy.MAX_BATCH)break;if(!unusedKeep.contains(item.pkg))unusedSelected.add(item.pkg);}refreshManualSelection(visibleMarks);});add(toolbar,select,-2,dp(44));addManualToolbar(body,toolbar,sort,select);space(body,8);
        TextView amount=txt("",23,INK,700),count=txt("",12,GRAY,400),uninstall=centered("Clean",16,Color.WHITE,600);
        Runnable update=()->{unusedFooter(count,amount,uninstall);int eligible=0;for(UnusedAppScan.Item item:list)if(!unusedKeep.contains(item.pkg))eligible++;select.setText(tr(unusedSelected.isEmpty()?(eligible>UnusedAppPolicy.MAX_BATCH?"Select 20":"Select all"):"Deselect all"));select.setEnabled(eligible>0||!unusedSelected.isEmpty());boolean enabled=UnusedAppPolicy.validBatch(unusedSelected.size())&&UnusedAppScan.allowed(this)&&!manualUninstallActive&&!unusedUninstallPending&&!verifyingCleanup;uninstall.setEnabled(enabled);uninstall.setAlpha(enabled?1f:.45f);};
        int perPage=15,pages=Math.max(1,(list.size()+perPage-1)/perPage);unusedPage=Math.max(0,Math.min(unusedPage,pages-1));LinearLayout group=column();pad(group,0,4);
        if(list.isEmpty()){pad(group,16,20);add(group,centered(unusedResult.partial||unusedResult.unknown>0?"No verified inactive apps available":"No rarely used apps found",17,INK,600),-1,-2);space(group,7);add(group,centered("Available Android usage history may be incomplete.",12,GRAY,400),-1,-2);}
        for(int n=unusedPage*perPage;n<Math.min(list.size(),(unusedPage+1)*perPage);n++){if(n>unusedPage*perPage)thinRule(group);add(group,manualUnusedRow(list.get(n),update,visibleMarks),-1,-2);}add(body,group,-1,-2);space(body,9);
        if(pages>1){LinearLayout pager=row();TextView prev=centered("Previous",13,BLUE,600),next=centered("Next",13,BLUE,600);tap(prev,WHITE,10,()->{unusedPage--;showUnusedApps();});prev.setEnabled(unusedPage>0);tap(next,WHITE,10,()->{unusedPage++;showUnusedApps();});next.setEnabled(unusedPage+1<pages);weight(pager,prev);weight(pager,centered((unusedPage+1)+" / "+pages,12,GRAY,400));weight(pager,next);add(body,pager,-1,dp(44));}
        if(unusedResult.unknown>0)add(body,txt(unusedResult.unknown+" "+tr("apps with unknown usage excluded"),12,GRAY,400),-1,-2);if(unusedResult.partial)add(body,txt("Partial scan results",12,GRAY,500),-1,-2);
        add(body,txt("Filters use last observed use and last update. System and essential apps are excluded.",11,GRAY,400),-1,-2);
        thinRule(root);space(root,8);LinearLayout footer=row(),metric=column();add(metric,amount,-1,-2);space(metric,3);add(metric,count,-1,-2);weight(footer,metric);gap(footer,10);
        tap(uninstall,BLUE,UiPolish.BUTTON_RADIUS,()->showManualUnusedReview(0));uninstall.setContentDescription(tr("Clean"));FluidCleanOverlay.markAction(uninstall);footer.addView(uninstall,new LinearLayout.LayoutParams(0,dp(52),1f));addManualActionFooter(root,footer,metric,uninstall);space(root,5);add(root,centered("Uninstall may permanently remove app data.",11,GRAY,500),-1,-2);visibleMarks.add(update);update.run();presentManualWorkspace(root,"Unused apps",false,false,this::leaveAgentTool,"unused:"+unusedDays+":"+unusedSort+":"+unusedPage);
    }
    private LinearLayout manualUnusedRow(UnusedAppScan.Item item,Runnable changed,java.util.List<Runnable> visibleMarks){
        LinearLayout line=row();FluidCleanOverlay.mark(line,item.pkg);line.setMinimumHeight(dp(72));line.setPadding(0,dp(7),0,dp(7));View icon=unusedIcon(item,44);icon.setOnClickListener(v->showUnusedSheet(item));add(line,icon,dp(48),dp(48));gap(line,10);
        LinearLayout details=column();TextView name=txt(item.name,14,INK,600);name.setMaxLines(1);name.setEllipsize(android.text.TextUtils.TruncateAt.END);add(details,name,-1,-2);space(details,3);add(details,txt(appStorage(item.bytes()),13,INK,600),-1,-2);space(details,3);add(details,txt(lastUsedLabel(item),11,GRAY,400),-1,-2);tap(details,WHITE,8,()->showUnusedSheet(item));weight(line,details);gap(line,4);
        FrameLayout hit=new FrameLayout(this);boolean locked=unusedKeep.contains(item.pkg);Runnable render=()->{boolean chosen=unusedSelected.contains(item.pkg);hit.removeAllViews();hit.addView(new Glyph(this,locked?"lock":chosen?"selected":"unselected",locked?GRAY:chosen?BLUE:GRAY),new FrameLayout.LayoutParams(dp(24),dp(24),Gravity.CENTER));hit.setSelected(chosen);hit.setContentDescription(item.name+", "+tr(locked?"Keep":chosen?"Selected":"Not selected"));};
        if(!locked){hit.setOnClickListener(v->{toggleManualUnused(item);render.run();changed.run();});hit.setFocusable(true);markNavigationRole(hit);}else hit.setEnabled(false);render.run();if(visibleMarks!=null)visibleMarks.add(render);add(line,hit,dp(48),dp(48));return line;
    }
    private void showManualUnusedReview(int page){
        if(!manualUnused||!overviewForeground||duplicateSheet==null||unusedResult==null||unusedSignal!=null||manualUninstallActive||unusedUninstallPending||verifyingCleanup||!UnusedAppScan.allowed(this))return;
        java.util.List<UnusedAppScan.Item> visible=visibleUnused();pruneUnusedSelection(visible);
        if(!UnusedAppPolicy.validBatch(unusedSelected.size())){showUnusedApps();return;}
        final java.util.Set<String> approved=new java.util.HashSet<>(unusedSelected);
        java.util.List<UnusedAppScan.Item> chosen=new java.util.ArrayList<>();for(UnusedAppScan.Item item:visible)if(approved.contains(item.pkg)&&!unusedKeep.contains(item.pkg))chosen.add(item);
        if(chosen.size()!=approved.size()){showUnusedApps();return;}
        int pages=Math.max(1,(chosen.size()+9)/10),pos=Math.max(0,Math.min(page,pages-1));
        LinearLayout root=column(),body=scanBody(root);add(body,txt(chosen.size()+" "+tr("apps selected"),20,INK,700),-1,-2);space(body,8);
        add(body,txt("Uninstalling can permanently remove app data. Android will ask separately for each app. Cancelling stops the remaining queue.",13,GRAY,400),-1,-2);space(body,10);
        for(int n=pos*10;n<Math.min(chosen.size(),(pos+1)*10);n++){UnusedAppScan.Item item=chosen.get(n);LinearLayout line=row();line.setBackground(round(BG,12));pad(line,8,7);add(line,unusedIcon(item,36),dp(42),dp(42));gap(line,8);LinearLayout copy=column();TextView title=txt(item.name,13,INK,600);title.setMaxLines(2);add(copy,title,-1,-2);TextView pkg=txt(item.pkg,11,GRAY,400);pkg.setMaxLines(2);add(copy,pkg,-1,-2);add(copy,txt(appStorage(item.bytes()),12,GRAY,500),-1,-2);weight(line,copy);TextView keep=centered("Keep",12,BLUE,600);tap(keep,WHITE,10,()->{unusedKeep.add(item.pkg);unusedSelected.remove(item.pkg);showManualUnusedReview(pos);});add(line,keep,dp(54),dp(48));add(body,line,-1,-2);space(body,6);}
        if(pages>1)duplicatePager(body,pos,pages,()->showManualUnusedReview(pos-1),()->showManualUnusedReview(pos+1));
        TextView confirm=centered("Continue to uninstall",15,Color.WHITE,600);tap(confirm,BLUE,UiPolish.BUTTON_RADIUS,()->{showUnusedApps();beginManualUninstall(approved);});confirm.setMinHeight(dp(52));confirm.setPadding(dp(10),dp(8),dp(10),dp(8));add(root,confirm,-1,-2);space(root,5);add(root,centered("No apps are removed without Android approval.",11,GRAY,400),-1,-2);
        presentDuplicateWorkspace(root,"Review unused apps",false,false,this::showUnusedApps);
    }
    private void beginManualUninstall(java.util.Set<String> approved){
        if(!overviewForeground||!UnusedAppScan.allowed(this)||unusedResult==null||!UnusedAppPolicy.validBatch(unusedSelected.size())||!unusedSelected.equals(approved)||unusedSignal!=null||unusedUninstallPending||manualUninstallActive||verifyingCleanup)return;
        manualUninstallQueue.clear();for(UnusedAppScan.Item item:visibleUnused())if(unusedSelected.contains(item.pkg)&&!unusedKeep.contains(item.pkg))manualUninstallQueue.add(item);
        if(manualUninstallQueue.size()!=approved.size()){manualUninstallQueue.clear();showUnusedApps();folderToast("App selection changed. Review again.");return;}manualUninstallRequested=manualUninstallQueue.size();manualUninstallConfirmed=0;manualUninstallLogged=true;manualUninstallActive=true;if(duplicateSheet!=null)duplicateSheet.setWorkspaceLocked(true);nextManualUninstall();
    }
    private void nextManualUninstall(){
        if(!manualUninstallActive||isDestroyed()||isFinishing())return;
        if(!overviewForeground||!UnusedAppScan.allowed(this)){stopManualUninstall();return;}
        UnusedAppScan.Item item=manualUninstallQueue.poll();if(item==null){showManualUninstallCompletion();return;}if(!unusedSelected.contains(item.pkg)||unusedKeep.contains(item.pkg)){stopManualUninstall();return;}verifyUnusedUninstall(item);
    }
    private void stopManualUninstall(){
        if(unusedUninstallPending||verifyingCleanup)return;if(unusedSignal!=null){unusedSignal.cancel();unusedSignal=null;unusedGeneration++;}
        showManualUninstallCompletion();
    }
    private void showManualUninstallCompletion(){
        manualUninstallActive=false;manualUninstallQueue.clear();unusedReview=false;unusedSelected.clear();deviceOverview=null;completionVisible=false;unlockCleanWorkspace();
        String notice=manualUninstallConfirmed+" / "+manualUninstallRequested+" "+tr("apps confirmed uninstalled")+(!manualUninstallLogged?" · "+tr("History unavailable"):"");
        if(unusedResult==null){unusedResult=new UnusedAppScan.Result();unusedResult.partial=true;unusedResult.allowed=UnusedAppScan.allowed(this);}
        unusedVisible=true;if(!overviewForeground){showTools();folderToast(notice);return;}showUnusedApps();fluidNotice(notice);
    }
    private String unusedNavigationAnchor(UnusedAppScan.Item item){return item.pkg+"|"+item.updated;}
    private void showManualUnusedDetails(UnusedAppScan.Item item){
        if(duplicateSheet==null||!duplicateSheet.isShowing()||isDestroyed()||isFinishing()||manualUninstallActive||unusedUninstallPending||verifyingCleanup)return;
        dismissUnusedDetailSheet();markManualDetail(2,unusedNavigationAnchor(item),0,false);AgentSmartSheet sheet=new AgentSmartSheet(this,7,tr("App details"),dark,navigationMotion(),false,tr("Expand sheet"),tr("Collapse sheet"),tr("Close sheet"));unusedDetailSheet=sheet;
        LinearLayout root=column(),body=scanBody(root);root.setBackgroundColor(WHITE);body.setPadding(0,dp(4),0,dp(8));LinearLayout hero=column();hero.setGravity(Gravity.CENTER_HORIZONTAL);add(hero,unusedIcon(item,64),dp(76),dp(76));space(hero,7);TextView name=centered(item.name,18,INK,700);name.setMaxLines(2);add(hero,name,-1,-2);space(hero,5);add(hero,centered(appStorage(item.bytes()),26,INK,700),-1,-2);space(hero,4);add(hero,centered(lastUsedLabel(item),12,GRAY,400),-1,-2);add(body,hero,-1,-2);space(body,10);
        String userData=item.dataBytes>=0&&item.cacheBytes>=0&&item.cacheBytes<=item.dataBytes?appStorage(item.dataBytes-item.cacheBytes):tr("Unknown");
        LinearLayout info=column();info.setBackground(round(BG,14));pad(info,12,6);String[][] data={{"App size",appStorage(item.appBytes)},{"User data excluding cache",userData},{"Cache",appStorage(item.cacheBytes)},{"Last observed use",item.lastUsed>0?java.text.DateFormat.getDateInstance().format(new java.util.Date(item.lastUsed)):tr("Unknown")},{"Last updated",item.updated>0?java.text.DateFormat.getDateInstance().format(new java.util.Date(item.updated)):tr("Unknown")}};
        for(int i=0;i<data.length;i++){if(i>0)thinRule(info);LinearLayout line=row();line.setMinimumHeight(dp(38));weight(line,txt(data[i][0],12,GRAY,500));TextView value=txt(data[i][1],12,INK,600);value.setMaxLines(2);add(line,value,-2,-2);add(info,line,-1,-2);}add(body,info,-1,-2);space(body,8);
        TextView open=centered("Open app",14,BLUE,600);tap(open,BG,12,()->{dismissUnusedDetailSheet();openUnusedTarget(item,false);});add(body,open,-1,dp(44));
        LinearLayout actions=row();TextView keep=centered("",13,BLUE,600),select=centered("",13,Color.WHITE,600);Runnable sync=()->{boolean locked=unusedKeep.contains(item.pkg);keep.setText(tr(locked?"Remove keep mark":"Keep"));select.setText(tr(unusedSelected.contains(item.pkg)?"Deselect":"Select"));select.setEnabled(!locked);select.setAlpha(locked?.45f:1f);};
        tap(keep,PALE,12,()->{if(!unusedKeep.remove(item.pkg)){unusedKeep.add(item.pkg);unusedSelected.remove(item.pkg);}sync.run();});tap(select,BLUE,12,()->{if(unusedKeep.contains(item.pkg)||manualUninstallActive||unusedUninstallPending||verifyingCleanup)return;toggleManualUnused(item);sync.run();});weight(actions,keep);gap(actions,8);weight(actions,select);add(root,actions,-1,dp(48));sync.run();
        sheet.setOnDismissListener(d->{if(unusedDetailSheet==sheet){unusedDetailSheet=null;if(!isDestroyed()&&!isFinishing()&&manualUnused&&duplicateSheet!=null&&overviewForeground&&!manualUninstallActive&&!unusedUninstallPending&&!verifyingCleanup)showUnusedApps();}});sheet.setWorkspace(tr("App details"),root,()->{dismissUnusedDetailSheet();showUnusedApps();},false);sheet.show();if(sheet.getWindow()!=null)UiKit.systemBars(sheet.getWindow(),WHITE,dark);
    }
    private void showUnusedSheet(UnusedAppScan.Item item){
        if(manualUnused){showManualUnusedDetails(item);return;}
        if(unusedSheet!=null)unusedSheet.dismiss();android.app.Dialog dialog=new android.app.Dialog(this);unusedSheet=dialog;dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout sheet=column();GradientDrawable bg=new GradientDrawable();bg.setColor(WHITE);float r=dp(26);bg.setCornerRadii(new float[]{r,r,r,r,0,0,0,0});sheet.setBackground(bg);pad(sheet,20,12);
        FrameLayout handle=new FrameLayout(this);View bar=new View(this);bar.setBackground(round(0xffc7c7cc,4));handle.addView(bar,new FrameLayout.LayoutParams(dp(36),dp(4),Gravity.CENTER));add(sheet,handle,-1,dp(22));space(sheet,7);
        LinearLayout title=row();add(title,unusedIcon(item,54),dp(64),dp(64));gap(title,12);LinearLayout labels=column();add(labels,txt(item.name,19,INK,700),-1,-2);space(labels,5);add(labels,txt(appStorage(item.bytes())+" · "+lastUsedLabel(item),12,GRAY,400),-1,-2);weight(title,labels);add(sheet,title,-1,-2);space(sheet,12);thinRule(sheet);
        String dataExcludingCache=item.dataBytes>=0&&item.cacheBytes>=0?appStorage(Math.max(0,item.dataBytes-item.cacheBytes)):tr("Unknown");
        for(String[] pair:new String[][]{{"App size",appStorage(item.appBytes)},{"User data excluding cache",dataExcludingCache},{"Cache",appStorage(item.cacheBytes)},{"Last observed use",java.text.DateFormat.getDateInstance().format(new java.util.Date(item.lastUsed))},{"Last updated",java.text.DateFormat.getDateInstance().format(new java.util.Date(item.updated))}}){LinearLayout line=row();line.setMinimumHeight(dp(42));weight(line,txt(pair[0],13,GRAY,400));add(line,txt(pair[1],13,INK,600),-2,-2);add(sheet,line,-1,-2);}thinRule(sheet);space(sheet,10);
        scanButton(sheet,"Open app",false,()->{dialog.dismiss();openUnusedTarget(item,false);});space(sheet,5);scanButton(sheet,"App information",false,()->{dialog.dismiss();openUnusedTarget(item,true);});space(sheet,5);
        scanButton(sheet,unusedKeep.contains(item.pkg)?"Remove keep mark":"Keep this app",false,()->{if(!unusedKeep.remove(item.pkg)){unusedKeep.add(item.pkg);unusedSelected.remove(item.pkg);}dialog.dismiss();showUnusedApps();});space(sheet,5);
        if(!unusedKeep.contains(item.pkg))scanButton(sheet,unusedSelected.contains(item.pkg)?"Deselect app":"Select for uninstall",true,()->{if(!unusedSelected.remove(item.pkg))unusedSelected.add(item.pkg);dialog.dismiss();showUnusedApps();});
        space(sheet,6);scanButton(sheet,"Done",false,dialog::dismiss);
        ScrollView scroll=new ScrollView(this);scroll.addView(sheet,new ScrollView.LayoutParams(-1,-2));dialog.setContentView(scroll);dialog.setOnDismissListener(d->{if(unusedSheet==dialog)unusedSheet=null;});
        android.view.Window w=dialog.getWindow();if(w!=null){w.setBackgroundDrawableResource(android.R.color.transparent);w.setGravity(Gravity.BOTTOM);w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);}dialog.show();if(w!=null)w.setLayout(-1,Math.min(dp(620),getResources().getDisplayMetrics().heightPixels-dp(40)));
    }
    private void openUnusedTarget(UnusedAppScan.Item item,boolean settings){
        android.content.Intent intent=settings?new android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.fromParts("package",item.pkg,null)):getPackageManager().getLaunchIntentForPackage(item.pkg);
        if(intent==null){folderToast("App unavailable");return;}try{unusedExternal=true;startActivity(intent);}catch(RuntimeException e){unusedExternal=false;folderToast("App unavailable");}
    }
    private void showUnusedReview(){
        if(unusedResult==null||unusedSelected.isEmpty()){showUnusedApps();return;}unusedReview=true;
        LinearLayout root=scanShell("Review uninstall",this::showUnusedApps),body=scanBody(root);
        add(body,txt("Review selected apps",22,INK,700),-1,-2);space(body,8);add(body,txt("Uninstalling can permanently remove app data. Review each app and back up important data. Android will ask for confirmation separately.",14,GRAY,400),-1,-2);space(body,12);
        LinearLayout list=card();int n=0;for(UnusedAppScan.Item item:visibleUnused())if(unusedSelected.contains(item.pkg)&&!unusedKeep.contains(item.pkg)){if(n++>0)thinRule(list);LinearLayout line=row();line.setMinimumHeight(dp(65));add(line,unusedIcon(item,36),dp(42),dp(42));gap(line,9);LinearLayout labels=column();add(labels,txt(item.name,14,INK,600),-1,-2);space(labels,4);add(labels,txt(appStorage(item.bytes()),12,GRAY,400),-1,-2);weight(line,labels);TextView action=centered("Uninstall",12,BLUE,600);tap(action,PALE,14,()->privacyDialog().setTitle(tr("Uninstall app?")).setMessage(item.name+"\n"+tr("App data may be permanently lost. Android will ask you to confirm.")).setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Continue"),(d,w)->verifyUnusedUninstall(item)).show());add(line,action,dp(88),dp(42));add(list,line,-1,-2);}add(body,list,-1,-2);space(body,12);scanButton(root,"Done",false,()->{dismissAgentApproval();showUnusedApps();});presentAgentFinalApproval(root,"Approve uninstall",this::showUnusedApps);
    }
    private void verifyUnusedUninstall(UnusedAppScan.Item item){
        if(agentTaskOrigin){if(!overviewForeground||!liveNativeAgentSession()){dismissAgentApproval();showAgent();return;}dismissAgentApproval();}
        if(unusedSignal!=null||unusedUninstallPending||verifyingCleanup||!overviewForeground||!unusedSelected.contains(item.pkg)||unusedKeep.contains(item.pkg))return;
        final android.os.CancellationSignal signal=new android.os.CancellationSignal();unusedSignal=signal;final int generation=++unusedGeneration,days=unusedDays;
        if(manualUnused){unusedReview=true;lockCleanWorkspace();fluidStatus("Checking app eligibility");if(fluidOverlay!=null&&manualUninstallConfirmed>0)fluidOverlay.progress(tr("Checking apps"),manualUninstallConfirmed,manualUninstallRequested);}else{
        LinearLayout root=scanShell("Review uninstall",()->{signal.cancel();unusedSignal=null;unusedGeneration++;if(manualUnused)stopManualUninstall();else showUnusedReview();}),body=scanBody(root);add(body,centered("Rechecking app eligibility",18,INK,600),-1,-2);space(body,12);add(body,new android.widget.ProgressBar(this),dp(42),dp(42));setContentView(root);}
        new Thread(()->{boolean eligible=false;try{eligible=new UnusedAppScan(this).stillEligible(item,days);}catch(RuntimeException|OutOfMemoryError ignored){}final boolean valid=eligible;
            runOnUiThread(()->{if(signal.isCanceled()||generation!=unusedGeneration||!unusedVisible||isDestroyed()||isFinishing())return;unusedSignal=null;
                if(agentTaskOrigin&&(!overviewForeground||!liveNativeAgentSession())){showAgent();return;}
                if(manualUnused&&!overviewForeground){stopManualUninstall();return;}
                if(!valid||!UnusedAppScan.allowed(this)||!unusedSelected.contains(item.pkg)||unusedKeep.contains(item.pkg)){folderToast("App or usage changed. Review again.");if(manualUnused)stopManualUninstall();else refreshUnusedApps();return;}
                android.content.Intent intent=new android.content.Intent(android.content.Intent.ACTION_DELETE,android.net.Uri.fromParts("package",item.pkg,null));intent.putExtra(android.content.Intent.EXTRA_RETURN_RESULT,true);
                try{unusedUninstallPending=true;pendingUninstallPackage=item.pkg;pendingUninstallName=item.name;pendingUninstallId=java.util.UUID.randomUUID().toString();if(manualUnused)fluidStatus("Waiting for Android");startActivityForResult(intent,REQUEST_APP_UNINSTALL);}catch(RuntimeException e){unusedUninstallPending=false;pendingUninstallPackage="";pendingUninstallName="";pendingUninstallId="";folderToast("Android uninstall unavailable");if(manualUnused)stopManualUninstall();else showUnusedReview();}
            });},"Clenova-app-recheck").start();
    }

    private int clutterColor(int i){return new int[]{0xffff9500,BLUE,GREEN,0xffaf52de}[i];}
    private String clutterIcon(int i){return new String[]{"activity","folder_down","apps","document"}[i];}
    private void showClutterScreen(){
        LinearLayout root=scanShell("Unnecessary files",this::leaveAgentTool),body=scanBody(root);
        LinearLayout hero=card(),summary=row(),labels=column();long candidateBytes=0;int eligibleCount=0;
        for(DownloadFiles.Item item:downloadItems)if(downloadEligible(item)){candidateBytes+=Math.max(0,item.bytes);eligibleCount++;}
        add(labels,txt("Potential space to recover",13,GRAY,400),-1,-2);space(labels,6);
        add(labels,txt(downloadItems.isEmpty()?"—":scanBytes(candidateBytes),32,INK,700),-1,-2);space(labels,5);
        add(labels,txt(downloadItems.size()+" "+tr("files to review")+" · "+eligibleCount+" "+tr("eligible"),12,GRAY,400),-1,-2);weight(summary,labels);gap(summary,8);
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,23));mark.addView(new Glyph(this,"file_x",BLUE),new FrameLayout.LayoutParams(dp(34),dp(34),Gravity.CENTER));add(summary,mark,dp(70),dp(70));add(hero,summary,-1,-2);space(hero,12);thinRule(hero);space(hero,10);
        LinearLayout safety=row();add(safety,new Glyph(this,"shield",GREEN),dp(19),dp(19));gap(safety,7);weight(safety,txt("Protected files excluded from cleanup",12,GREEN,600));add(hero,safety,-1,-2);space(hero,12);
        scanButton(hero,"Choose files",true,this::pickDownloads);space(hero,7);scanButton(hero,"Scan selected folder",false,this::pickLargeFolder);add(body,hero,-1,-2);space(body,12);
        add(body,txt("Only selected files and folders are checked. Folder results, incomplete downloads and logs are read-only.",12,GRAY,400),-1,-2);space(body,14);
        LinearLayout heading=row();weight(heading,txt("Cleanup opportunities",18,INK,600));
        if(downloadsFilter>=0){TextView all=txt("All files",12,BLUE,600);tap(all,BG,8,()->{downloadsFilter=-1;downloadSelected.clear();downloadsPage=0;showDownloads();});add(heading,all,-2,dp(44));}add(body,heading,-1,-2);space(body,8);
        LinearLayout categories=card();pad(categories,12,5);
        for(int j=0;j<4;j++){final int category=j;if(j>0)thinRule(categories);int count=0,removable=0;long bytes=0;
            for(DownloadFiles.Item i:downloadItems)if(ClutterRules.category(i.name,i.mime)==j){count++;bytes+=Math.max(0,i.bytes);if(downloadEligible(i))removable++;}
            LinearLayout line=row();line.setMinimumHeight(dp(72));line.setPadding(0,dp(8),0,dp(8));
            FrameLayout icon=new FrameLayout(this);icon.setBackground(round(BG,12));icon.addView(new Glyph(this,clutterIcon(j),clutterColor(j)),new FrameLayout.LayoutParams(dp(23),dp(23),Gravity.CENTER));add(line,icon,dp(44),dp(44));gap(line,11);
            LinearLayout label=column();add(label,txt(ClutterRules.LABELS[j],14,INK,600),-1,-2);space(label,4);
            add(label,txt(count+" "+tr("files")+" · "+scanBytes(bytes),12,GRAY,400),-1,-2);space(label,4);
            add(label,txt(removable>0?removable+" "+tr("eligible"):tr("Review only"),11,BLUE,500),-1,-2);weight(line,label);
            add(line,new Glyph(this,downloadsFilter==j?"selected":"chevron",downloadsFilter==j?BLUE:GRAY),dp(20),dp(20));
            tap(line,downloadsFilter==j?PALE:WHITE,10,()->{downloadsFilter=downloadsFilter==category?-1:category;downloadsPage=0;downloadSelected.clear();showDownloads();});add(categories,line,-1,-2);
        }add(body,categories,-1,-2);space(body,12);
        LinearLayout notice=row();notice.setBackground(round(PALE,15));pad(notice,13,13);add(notice,new Glyph(this,"shield",BLUE),dp(24),dp(24));gap(notice,9);
        LinearLayout copy=column();add(copy,txt("Important files stay protected.",14,INK,600),-1,-2);space(copy,5);add(copy,txt("Filename hints are not proof of junk. Review every file before removal.",12,GRAY,400),-1,-2);weight(notice,copy);add(body,notice,-1,-2);space(body,13);
        LinearLayout host=column();add(body,host,-1,-2);
        TextView count=txt("",12,GRAY,400),amount=txt("",22,INK,700),review=centered("Review & clean",14,Color.WHITE,600);
        LinearLayout footer=row();footer.setBackground(round(WHITE,18));pad(footer,13,10);LinearLayout selected=column();add(selected,count,-1,-2);space(selected,4);add(selected,amount,-1,-2);weight(footer,selected);gap(footer,8);tap(review,BLUE,24,this::showDownloadReview);review.setPadding(dp(13),0,dp(13),0);add(footer,review,-2,dp(46));add(root,footer,-1,-2);space(root,7);add(root,centered("Nothing removed without your approval.",12,GRAY,400),-1,-2);
        renderDownloadList(host,count,amount,review);setContentView(root);
    }

    private void cleanPending(String label){
        // Main dashboard is implemented first. Never route manual actions to simulated Home cleanup.
        privacyDialog().setTitle(tr(label)).setMessage(tr("This cleaning tool is not available in this preview yet. No files have been scanned or changed.")).setPositiveButton(tr("Done"),null).show();
    }
    private final class CleanScanMark extends View{
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        CleanScanMark(Context context){super(context);setContentDescription(tr("Not scanned yet"));}
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);float scale=Math.min(getWidth(),getHeight())/100f;canvas.save();
            canvas.translate((getWidth()-100*scale)/2,(getHeight()-100*scale)/2);canvas.scale(scale,scale);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(7);paint.setColor(PALE);canvas.drawCircle(50,50,42,paint);
            paint.setStyle(Paint.Style.FILL);paint.setColor(PALE);canvas.drawCircle(50,50,31,paint);
            paint.setStyle(Paint.Style.STROKE);paint.setColor(BLUE);paint.setStrokeWidth(2.7f);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);
            Path path=new Path();path.moveTo(37,41);path.lineTo(37,34);path.lineTo(44,34);path.moveTo(56,34);path.lineTo(63,34);path.lineTo(63,41);
            path.moveTo(63,59);path.lineTo(63,66);path.lineTo(56,66);path.moveTo(44,66);path.lineTo(37,66);path.lineTo(37,59);path.moveTo(37,50);path.lineTo(63,50);
            canvas.drawPath(path,paint);canvas.restore();
        }
    }

    private FrameLayout headerControl(String glyph,String description,int tint,Runnable action){
        FrameLayout item=new FrameLayout(this);
        item.addView(new Glyph(this,glyph,tint),new FrameLayout.LayoutParams(dp(22),dp(22),Gravity.CENTER));
        item.setContentDescription(description);tap(item,WHITE,24,action);markNavigationRole(item);return item;
    }
    private LinearLayout pageHeader(String title,String backDescription,Runnable back,String rightGlyph,String rightDescription,Runnable right){
        LinearLayout header=row();header.setMinimumHeight(dp(UiPolish.HEADER_HEIGHT));
        add(header,headerControl("back",backDescription,INK,back),dp(48),dp(48));gap(header,8);
        TextView text=centered(title,17,INK,600);text.setPadding(0,dp(6),0,dp(6));weight(header,text);gap(header,8);
        if(right==null)add(header,new View(this),dp(48),dp(48));else add(header,headerControl(rightGlyph,rightDescription,BLUE,right),dp(48),dp(48));
        return header;
    }
    private LinearLayout header() {
        LinearLayout l=row();l.setMinimumHeight(dp(48));weight(l,txt("Clenova",29,INK,700));gap(l,8);
        add(l,headerControl("settings",tr("Settings"),INK,this::openSettings),dp(48),dp(48));return l;
    }
    private void openSettings(){
        if(!settingsVisible)settingsListY=0;
        else if(settingsListScroll!=null&&settingsListScroll.isAttachedToWindow())settingsListY=settingsListScroll.getScrollY();
        agentSettingsVisible=false;agentPreferencesFromHome=false;
        rememberHomeScroll();restoreAgentWindow();
        if(agentVisible&&agentShortcut){agentShortcut=false;scanResult=null;agentLiveResult=null;agentResultChat="";showAgent();return;}
        scanResult=null; // protection rules may change in settings; re-scan before recommending again.
        if(toolsScroll!=null){toolsScrollY=toolsScroll.getScrollY();toolsScroll=null;}
        if(cleanScroll!=null){cleanScrollY=cleanScroll.getScrollY();cleanScroll=null;}
        aboutVisible=false;aboutScroll=null;policyVisible=false;termsVisible=false;policyScroll=null;feedbackVisible=false;helpVisible=false;hideHelpKeyboard();permissionsVisible=false;privacyVisible=false;
        historyDetailId=null;historyScroll=null;historyScrollY=0;historyVisible=false;filesVisible=false;foldersVisible=false;protectionVisible=false;agentPrefsVisible=false;settingsVisible=true;setContentView(settingsScreen());
    }
    /** Dedicated Agent settings landing interface. Child screens are a later design phase. */
    private void openAgentSettings(){
        if(agentBusy()||!agentVisible)return;
        rememberAgentResultForFreshCheck();restoreAgentWindow();agentShortcut=false;agentPreferencesFromHome=false;
        // Do not retain a stale cleanup plan across settings navigation.
        scanResult=null;agentLiveResult=null;agentResultChat="";
        agentPrefsVisible=false;historyVisible=false;historyDetailId=null;historyScroll=null;
        protectionVisible=false;foldersVisible=false;filesVisible=false;permissionsVisible=false;privacyVisible=false;
        helpVisible=false;feedbackVisible=false;aboutVisible=false;policyVisible=false;termsVisible=false;
        settingsVisible=true;agentSettingsVisible=true;setContentView(agentSettingsScreen());
    }
    private LinearLayout agentSettingsScreen(){
        LinearLayout root=column();root.setBackgroundColor(BG);root.setPadding(dp(UiKit.gutter(this)),v(8),dp(UiKit.gutter(this)),v(8));
        add(root,pageHeader("Agent settings",tr("Back to Agent"),this::showAgent,null,null,null),-1,-2);
        ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body=column();body.setPadding(0,v(6),0,v(16));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        LinearLayout hero=row();hero.setMinimumHeight(dp(88));hero.setBackground(round(WHITE,20));hero.setPadding(dp(10),dp(8),dp(14),dp(8));
        add(hero,new LivingAgentOrb(this,AgentOrbState.IDLE,true),dp(82),dp(76));gap(hero,10);
        LinearLayout identity=column();add(identity,txt("Your Agent",18,UiPolish.palette(dark).signature,700),-1,-2);space(identity,5);
        add(identity,txt("Intelligence with control.",12,GRAY,400),-1,-2);weight(hero,identity);add(body,hero,-1,-2);space(body,24);
        add(body,txt("PREFERENCES",11,GRAY,600),-1,-2);space(body,9);
        add(body,agentSettingsRow("language","Agent language",AgentReplyLanguage.name(prefs.agentLanguage())),-1,-2);space(body,7);
        add(body,agentSettingsRow("bell","Notifications","Agent updates and alerts"),-1,-2);space(body,7);
        LinearLayout personal=agentSettingsRow("sparkles","Personalized suggestions",prefs.personalizedSuggestions()?"On · Local only":"Off · Optional");
        tap(personal,WHITE,14,this::openAgentPersonalization);personal.setContentDescription(tr("Personalized suggestions"));markNavigationRole(personal);add(body,personal,-1,-2);space(body,22);
        add(body,txt("SAFETY & ACCESS",11,GRAY,600),-1,-2);space(body,9);
        add(body,agentSettingsRow("shield","Cleanup protection","Keep important files safe"),-1,-2);space(body,7);
        add(body,agentSettingsRow("lock","Agent permissions","Manage device access"),-1,-2);space(body,7);
        add(body,agentSettingsRow("message","Conversation privacy","Temporary local conversations"),-1,-2);space(body,20);
        LinearLayout safety=row();safety.setBackground(round(UiPolish.safetyTint(dark),15));safety.setPadding(dp(14),dp(12),dp(14),dp(12));
        add(safety,new Glyph(this,"shield",GREEN),dp(26),dp(26));gap(safety,12);
        LinearLayout copy=column();add(copy,txt("You're always in control.",13,GREEN,600),-1,-2);space(copy,4);
        add(copy,txt("Nothing is removed without approval.",11,INK,400),-1,-2);weight(safety,copy);add(body,safety,-1,-2);
        return root;
    }
    private void openAgentPersonalization(){
        if(!agentSettingsVisible||!settingsVisible||agentBusy()||isFinishing()||isDestroyed())return;
        final boolean enabled=prefs.personalizedSuggestions();
        AlertDialog.Builder dialog=privacyDialog().setTitle(tr("Personalized suggestions"))
            .setMessage(tr("Optional: remember counts of selected Agent action categories on this device for up to 30 days of use. No filenames, messages, or approvals are stored in this preference. Suggestions never start tasks automatically. Turning off clears these counts."))
            .setNegativeButton(tr("Cancel"),null);
        dialog.setPositiveButton(tr(enabled?"Turn off":"Turn on"),(d,w)->{
            if(!agentSettingsVisible||!settingsVisible||isDestroyed()||isFinishing()||agentBusy())return;
            if(!prefs.setPersonalizedSuggestions(!enabled))folderToast("Could not save preference");
            setContentView(agentSettingsScreen());
        });
        if(enabled)dialog.setNeutralButton(tr("Reset suggestions"),(d,w)->{
            if(!agentSettingsVisible||!settingsVisible||isDestroyed()||isFinishing()||agentBusy())return;
            if(!prefs.resetPersonalizedSuggestions())folderToast("Could not save preference");
            setContentView(agentSettingsScreen());
        });
        dialog.show();
    }
    private LinearLayout agentSettingsRow(String icon,String title,String subtitle){
        LinearLayout line=row();line.setMinimumHeight(dp(58));line.setPadding(dp(11),dp(9),dp(11),dp(9));line.setBackground(round(WHITE,14));
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,11));
        mark.addView(new Glyph(this,icon,BLUE),new FrameLayout.LayoutParams(dp(22),dp(22),Gravity.CENTER));add(line,mark,dp(37),dp(37));gap(line,12);
        LinearLayout labels=column();add(labels,txt(title,14,INK,600),-1,-2);space(labels,4);add(labels,txt(subtitle,11,GRAY,400),-1,-2);weight(line,labels);gap(line,8);
        add(line,new Glyph(this,"chevron",GRAY),dp(14),dp(14));
        int kind=java.util.Arrays.asList(AGENT_SHEET_TITLES).indexOf(title);
        if(kind==0)agentLanguageSubtitle=(TextView)labels.getChildAt(2);
        if(kind>=0){tap(line,WHITE,14,()->openAgentSmartSheet(kind,false));line.setContentDescription(tr(title));markNavigationRole(line);}
        return line;
    }
    private void openAgentSmartSheet(int kind,boolean expanded){
        if(!agentSettingsVisible||!settingsVisible||agentBusy()||kind<0||kind>=5||isFinishing()||isDestroyed())return;
        if(agentSmartSheet!=null)agentSmartSheet.dismiss();
        AgentSmartSheet sheet=new AgentSmartSheet(this,kind,tr(AGENT_SHEET_TITLES[kind]),dark,navigationMotion(),expanded,tr("Expand sheet"),tr("Collapse sheet"),tr("Close sheet"));
        agentSmartSheet=sheet;agentSheetKind=kind;
        sheet.setOnDismissListener(d->{if(agentSmartSheet==sheet){agentSmartSheet=null;agentSheetKind=-1;sheetPickerPending=false;}});
        refreshAgentSheet();sheet.show();
    }
    private void refreshAgentSheet(){
        if(agentSmartSheet==null||!agentSettingsVisible)return;
        LinearLayout body=agentSmartSheet.body();agentSmartSheet.resetContent();
        if(agentSheetKind==0){
            add(body,txt("Choose how your Agent communicates.",13,GRAY,400),-1,-2);space(body,8);
            for(int i=0;i<AgentReplyLanguage.CODES.length;i++){
                String code=AgentReplyLanguage.CODES[i],name=AgentReplyLanguage.NAMES[i];
                LinearLayout option=preferenceOption(null,name,prefs.agentLanguage().equals(code));
                tap(option,WHITE,12,()->{if(!prefs.setAgentLanguage(code))folderToast("Could not save response language");if(agentLanguageSubtitle!=null)agentLanguageSubtitle.setText(tr(AgentReplyLanguage.name(prefs.agentLanguage())));refreshAgentSheet();});
                markNavigationRole(option);add(body,option,-1,-2);if(i<AgentReplyLanguage.CODES.length-1)thinRule(body);
            }
            space(body,10);add(body,txt("Applies to new Agent plans and connected AI replies. Existing messages and some device receipts keep their original language.",11,GRAY,400),-1,-2);
        }else if(agentSheetKind==1){
            add(body,txt("Choose which Agent updates you receive.",13,GRAY,400),-1,-2);space(body,8);
            LinearLayout line=row();line.setMinimumHeight(dp(56));weight(line,txt("Agent updates",15,INK,600));gap(line,8);
            android.widget.Switch toggle=autopilotSwitch("Agent updates",prefs.notificationEnabled(0));
            toggle.setOnCheckedChangeListener((button,checked)->{prefs.setNotification(0,checked);if(checked&&!prefs.systemNotificationsAllowed())manageNotificationAccess();refreshAgentSheet();});
            add(line,toggle,-2,dp(48));add(body,line,-1,-2);thinRule(body);space(body,10);
            add(body,txt("Get notified when scheduled discovery finds media review candidates.",12,GRAY,400),-1,-2);space(body,8);
            add(body,permissionRow("bell","Android notification access","Manage system notification delivery",devicePermissions.snapshot().notifications,this::manageNotificationAccess),-1,-2);
            space(body,10);add(body,txt("Separate cleanup reminders and storage alerts are not available yet.",12,GRAY,400),-1,-2);
        }else if(agentSheetKind==2){
            add(body,txt("Smart protection",13,GRAY,600),-1,-2);space(body,6);
            String[] names={"Favorite photos","Recent files","Important documents","Best shots"},icons={"heart","clock","document","images"};
            for(int i=0;i<4;i++){
                final int index=i;add(body,agentToggle(icons[i],names[i],null,prefs.protection(i),value->{
                    boolean before=prefs.protection(index);prefs.setProtection(index,value);boolean after=prefs.protection(index);
                    if(before!=after)recordHistory(null,"protection",after?"Smart protection enabled":"Smart protection disabled",names[index],0,0,false);
                    if(after!=value)folderToast("Could not update protection");refreshAgentSheet();
                }),-1,-2);if(i<3)thinRule(body);
            }
            space(body,14);add(body,txt("Protected folders",14,INK,600),-1,-2);space(body,6);
            java.util.List<ProtectedFolders.Entry> folders=protectedFolders.entries();
            if(folders.isEmpty())add(body,txt("No protected folders yet",12,GRAY,400),-1,-2);
            for(ProtectedFolders.Entry e:folders)add(body,agentExclusionRow("folder_lock",e.name,e.location,()->confirmAgentExclusion(true,e.uri,e.name)),-1,-2);
            space(body,8);scanButton(body,"Add folder",false,()->{sheetPickerPending=true;pickProtectedFolder();});space(body,14);
            add(body,txt("Protected files",14,INK,600),-1,-2);space(body,6);
            java.util.List<ProtectedFiles.Entry> files=protectedFiles.entries();
            if(files.isEmpty())add(body,txt("No protected files yet",12,GRAY,400),-1,-2);
            for(ProtectedFiles.Entry e:files)add(body,agentExclusionRow(e.icon(),e.name,e.typeLabel(),()->confirmAgentExclusion(false,e.key,e.name)),-1,-2);
            space(body,8);scanButton(body,"Add files",false,()->{sheetPickerPending=true;pickProtectedFiles();});space(body,10);
            add(body,txt("Protection is used by supported cleanup reviews. Your approval is always required.",12,GREEN,500),-1,-2);
        }else if(agentSheetKind==3){
            add(body,txt("Manage device access",13,GRAY,400),-1,-2);space(body,8);
            DevicePermissions.Snapshot access=devicePermissions.snapshot();
            add(body,permissionRow("images","Photos & videos","Review media access in Android",access.media,this::openAndroidAppSettings),-1,-2);thinRule(body);
            add(body,permissionRow("folder","Files & storage","Only files and folders you choose",access.storage,this::openStoragePermissionInfo),-1,-2);thinRule(body);
            add(body,permissionRow("apps","Usage access","Optional for unused apps",UnusedAppScan.allowed(this)?"Allowed":"Not allowed",this::openUsageSettings),-1,-2);thinRule(body);
            add(body,permissionRow("bell","Notifications","Agent update delivery",access.notifications,this::manageNotificationAccess),-1,-2);thinRule(body);
            add(body,permissionRow("clock","Background activity","Android charging and battery conditions",access.background,this::openAndroidAppSettings),-1,-2);
            space(body,10);add(body,txt("Android controls permissions. Clenova never grants access silently.",12,GRAY,400),-1,-2);
        }else{
            LinearLayout info=column();info.setBackground(round(PALE,15));info.setPadding(dp(14),dp(12),dp(14),dp(12));
            add(info,txt("Temporary conversation",15,BLUE,600),-1,-2);space(info,6);
            add(info,txt("One active chat. Expires after 24 hours of inactivity when Clenova checks the session.",12,INK,400),-1,-2);add(body,info,-1,-2);space(body,14);
            add(body,txt("Chat history is stored locally. Only eligible current requests may be processed online by the optional private test relay. Earlier messages stay local. No permanent chat archive is created by Clenova.",13,GRAY,400),-1,-2);
            space(body,12);add(body,txt(activeChat==null?"No active conversation":activeChat.messages.size()+" "+tr("messages in current conversation"),12,GRAY,500),-1,-2);space(body,8);
            TextView clear=centered("Clear conversation",14,UiPolish.palette(dark).danger,600);clear.setMinHeight(dp(48));
            if(activeChat!=null)tap(clear,WHITE,12,()->privacyDialog().setTitle(tr("Clear conversation?")).setMessage(tr("This clears your current chat on this device. Your activity history is kept."))
                .setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Clear"),(d,w)->{if(!agentBusy()){clearAgentSession();refreshAgentSheet();}}).show());
            else clear.setAlpha(.5f);add(body,clear,-1,-2);
        }
    }
    private LinearLayout agentExclusionRow(String icon,String name,String sub,Runnable remove){
        LinearLayout line=row();line.setMinimumHeight(dp(58));line.setPadding(0,dp(6),0,dp(6));add(line,new Glyph(this,icon,BLUE),dp(22),dp(22));gap(line,10);
        LinearLayout labels=column();TextView title=txt(name,13,INK,600);title.setMaxLines(2);add(labels,title,-1,-2);add(labels,txt(sub,11,GRAY,400),-1,-2);weight(line,labels);
        add(line,agentHeaderButton("trash","Remove protection",remove),dp(48),dp(48));return line;
    }
    private void confirmAgentExclusion(boolean folder,String key,String name){
        privacyDialog().setTitle(tr("Remove protection")).setMessage(tr("This removes the exclusion, not the file or folder."))
            .setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Remove"),(d,w)->{
                boolean ok=folder?protectedFolders.remove(key):protectedFiles.remove(key);
                if(ok)recordHistory(null,"protection",folder?"Folder protection removed":"File protection removed",name,0,0,false);else folderToast("Could not update protection");
                refreshAgentSheet();
            }).show();
    }
    private LinearLayout settingsScreen(){
        LinearLayout root=column();root.setBackgroundColor(BG);
        root.setPadding(dp(UiKit.gutter(this)),v(12),dp(UiKit.gutter(this)),v(12));
        add(root,pageHeader("Settings",tr(toolsVisible?"Back to Tools":agentVisible?"Back to Agent":cleanVisible?"Back to Clean":"Back to Home"),this::returnToDashboard,null,null,null),-1,-2);
        ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body=column();body.setPadding(0,v(15),0,v(12));
        scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        settingsListScroll=scroll;
        final int savedSettingsY=settingsListY;
        scroll.setOnScrollChangeListener((v,x,y,ox,oy)->{if(settingsListScroll==scroll&&scroll.isAttachedToWindow())settingsListY=y;});
        if(savedSettingsY>0)scroll.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){@Override public void onLayoutChange(View v,int l,int t,int r,int b,int ol,int ot,int or,int ob){if(b<=t)return;scroll.removeOnLayoutChangeListener(this);if(settingsListScroll==scroll)scroll.scrollTo(0,savedSettingsY);}});
        addSettingsGroup(body,"Preferences",new String[][]{
            {"moon","Appearance",prefs.appearance()},{"language","Language",prefs.languageName()},{"bell","Notifications",""}
        });
        addSettingsGroup(body,"AI Agent",new String[][]{
            {"bot","Agent preferences",""},{"shield","Cleanup protection",""},{"history","Activity history",""}
        });
        if(NanoAgentBridge.enabled()&&(getApplicationInfo().flags&android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0){add(body,txt("On-device AI preview · availability checked on request; no automatic model download.",12,GRAY,400),-1,-2);space(body,8);}
        if((getApplicationInfo().flags&android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0){scanButton(body,relayToken.isEmpty()?"Connect AI (private test)":"Disconnect AI",false,()->{if(agentBusy())return;if(!relayToken.isEmpty()){relayEndpoint="";relayToken="";folderToast("AI disconnected");openSettings();}else configureAgentRelay();});space(body,12);}
        addSettingsGroup(body,"Privacy & security",new String[][]{
            {"lock","App permissions",""},{"shield","Privacy & data",""}
        });
        addSettingsGroup(body,"Support",new String[][]{
            {"help","Help & support",""},{"message","Send feedback",""},{"star","Rate Clenova",""}
        });
        addSettingsGroup(body,"About",new String[][]{
            {"document","Privacy policy",""},{"document_check","Terms of use",""},{"info","About Clenova",""}
        });
        space(body,8);
        add(body,centered("Clenova",19,INK,700),-1,-2);space(body,5);
        add(body,centered(tr("Version")+" "+supportAppVersion(),12,GRAY,400),-1,-2);space(body,5);
        add(body,centered("By Skyorigin",12,GRAY,500),-1,-2);space(body,5);
        add(body,centered("Your phone. On autopilot.",12,GRAY,400),-1,-2);
        return root;
    }
    private void addSettingsGroup(LinearLayout body,String title,String[][] items){
        add(body,txt(title,14,GRAY,500),-1,-2);space(body,8);
        LinearLayout group=column();group.setBackground(round(WHITE,16));group.setClipToOutline(true);
        for(int i=0;i<items.length;i++){
            String[] item=items[i];LinearLayout line=row();
            line.setPadding(dp(13),dp(8),dp(13),dp(8));line.setMinimumHeight(dp(52));
            add(line,new Glyph(this,item[0],BLUE),dp(22),dp(22));gap(line,12);
            android.content.res.Configuration cfg=getResources().getConfiguration();
            if(!item[2].isEmpty()&&(cfg.screenWidthDp<360||cfg.fontScale>=1.3f)){
                LinearLayout labels=column();add(labels,txt(item[1],15,INK,500),-1,-2);space(labels,3);add(labels,txt(item[2],12,GRAY,400),-1,-2);weight(line,labels);
            }else{weight(line,txt(item[1],15,INK,500));if(!item[2].isEmpty()){gap(line,6);TextView value=txt(item[2],12,GRAY,400);value.setMaxWidth(dp(112));add(line,value,-2,-2);}}
            boolean preference=title.equals("Preferences");
            gap(line,9);add(line,new Glyph(this,preference?"select_arrows":"chevron",GRAY),dp(14),dp(14));
            line.setContentDescription(tr(item[1])+(item[2].isEmpty()?"":", "+tr(item[2])));
            if(preference)tap(line,WHITE,0,()->showPreferencePopup(line,item[1]));
            else if(item[1].equals("Agent preferences"))tap(line,WHITE,0,this::openAgentPreferences);
            else if(item[1].equals("Cleanup protection"))tap(line,WHITE,0,this::openProtection);
            else if(item[1].equals("Activity history"))tap(line,WHITE,0,()->{historyFilter=0;historyScrollY=0;openHistory();});
            else if(item[1].equals("App permissions"))tap(line,WHITE,0,this::openAppPermissions);
            else if(item[1].equals("Privacy & data"))tap(line,WHITE,0,this::openPrivacyData);
            else if(item[1].equals("Help & support"))tap(line,WHITE,0,()->{helpQuery="";expandedFaq=-1;openHelpSupport();});
            else if(item[1].equals("Send feedback"))tap(line,WHITE,0,this::openFeedback);
            else if(item[1].equals("Rate Clenova"))tap(line,WHITE,0,()->{ratingStars=0;showRatingSheet();});
            else if(item[1].equals("Privacy policy"))tap(line,WHITE,0,()->{policyScrollY=0;openPrivacyPolicy();});
            else if(item[1].equals("Terms of use"))tap(line,WHITE,0,()->{policyScrollY=0;openTerms();});
            else if(item[1].equals("About Clenova"))tap(line,WHITE,0,()->{aboutScrollY=0;openAbout();});
            add(group,line,-1,-2);
            if(i<items.length-1){
                View divider=new View(this);divider.setBackgroundColor(surface(0xffeeeef0));
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(1));
                lp.leftMargin=dp(47);group.addView(divider,lp);
            }
        }
        add(body,group,-1,-2);space(body,18);
    }

    private void showPreferencePopup(View anchor,String kind){
        if(preferencePopup!=null)preferencePopup.dismiss();
        LinearLayout menu=column();menu.setBackground(round(WHITE,16));
        menu.setPadding(dp(8),dp(6),dp(8),dp(6));
        int width=Math.max(dp(1),Math.min(dp(kind.equals("Notifications")?300:240),getResources().getDisplayMetrics().widthPixels-dp(32)));
        android.widget.PopupWindow popup=new android.widget.PopupWindow(menu,width,-2,true);
        preferencePopup=popup;
        popup.setBackgroundDrawable(round(WHITE,16));
        popup.setElevation(dp(10));popup.setOutsideTouchable(true);popup.setClippingEnabled(true);
        popup.setInputMethodMode(android.widget.PopupWindow.INPUT_METHOD_NOT_NEEDED);
        popup.setOnDismissListener(()->{menu.animate().cancel();if(preferencePopup==popup)preferencePopup=null;});
        if(kind.equals("Appearance")){
            String[] options={"Light","Dark","System"},icons={"sun","moon","phone"};
            for(int i=0;i<options.length;i++){
                final String value=options[i];LinearLayout option=preferenceOption(icons[i],value,prefs.appearance().equals(value));
                tap(option,WHITE,10,()->{prefs.setAppearance(value);popup.dismiss();applyPalette();openSettings();});
                add(menu,option,-1,-2);
            }
        }else if(kind.equals("Language")){
            ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);
            LinearLayout options=column();
            for(int i=0;i<AppPreferences.LANG_CODES.length;i++){
                final String code=AppPreferences.LANG_CODES[i];
                LinearLayout option=preferenceOption(null,AppPreferences.LANG_NAMES[i],prefs.language().equals(code));
                tap(option,WHITE,10,()->{prefs.setLanguage(code);popup.dismiss();openSettings();});
                add(options,option,-1,-2);
            }
            scroll.addView(options,new ScrollView.LayoutParams(-1,-2));add(menu,scroll,-1,dp(Math.max(96,Math.min(280,getResources().getConfiguration().screenHeightDp/2))));
        }else{
            // Only Agent updates currently have a real delivery mechanism.
            for(int i=0;i<1;i++){
                final int index=i;LinearLayout option=row();option.setPadding(dp(8),0,dp(6),0);
                weight(option,txt(AppPreferences.NOTIFICATION_LABELS[i],14,INK,500));gap(option,8);
                android.widget.Switch toggle=new android.widget.Switch(this);
                toggle.setShowText(false);toggle.setChecked(prefs.notificationEnabled(i));
                toggle.setContentDescription(tr(AppPreferences.NOTIFICATION_LABELS[i]));
                toggle.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
                toggle.setTrackTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{BLUE,GRAY}));
                toggle.setOnCheckedChangeListener((button,checked)->{
                    prefs.setNotification(index,checked);
                    if(checked && android.os.Build.VERSION.SDK_INT>=33 &&
                        checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
                        popup.dismiss();manageNotificationAccess();
                    }
                });
                add(option,toggle,-2,dp(48));option.setMinimumHeight(dp(48));add(menu,option,-1,-2);
            }
            add(menu,txt("Agent updates notify you about scheduled media review candidates.",12,GRAY,400),-1,-2);
            if(!prefs.systemNotificationsAllowed()){
                TextView settings=centered("Enable in Android settings",12,BLUE,600);
                tap(settings,WHITE,8,()->{popup.dismiss();openNotificationSettings();});
                settings.setMinHeight(dp(48));add(menu,settings,-1,-2);
            }
        }
        // Overlay the anchor row; do not resize or expand Settings.
        popup.showAsDropDown(anchor,0,-anchor.getHeight(),Gravity.END);
        animatePreferenceMenu(menu);
    }
    private void animatePreferenceMenu(View menu){if(!navigationMotion())return;menu.setAlpha(0f);menu.setScaleX(.97f);menu.setScaleY(.97f);menu.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(UiPolish.FAST_MOTION_MS).start();}
    private LinearLayout preferenceOption(String icon,String value,boolean selected){
        LinearLayout line=row();line.setMinimumHeight(dp(48));line.setPadding(dp(9),dp(7),dp(9),dp(7));
        if(icon!=null){add(line,new Glyph(this,icon,INK),dp(20),dp(20));gap(line,10);}
        weight(line,txt(value,15,INK,500));
        if(selected)add(line,new Glyph(this,"check",BLUE),dp(19),dp(19));
        line.setSelected(selected);line.setContentDescription(tr(value)+(selected?", selected":""));
        return line;
    }

    private LinearLayout inactiveAgentCard(){
        LinearLayout card=card();LinearLayout top=row();
        add(top,new Glyph(this,"bot",BLUE),dp(30),dp(30));gap(top,12);
        LinearLayout info=column();
        add(info,txt(prefs.autopilot()?AutopilotScheduler.status(this,prefs):"Autopilot paused",16,INK,600),-1,-2);space(info,5);
        add(info,txt(prefs.autopilot()?"Manage discovery preferences":"You can resume anytime.",13,GRAY,400),-1,-2);weight(top,info);
        add(card,top,-1,-2);space(card,14);
        TextView manage=centered("Agent preferences",15,BLUE,600);
        tap(manage,PALE,24,this::openAgentPreferences);add(card,manage,-1,dp(48));return card;
    }
    private void openAgentPreferences(){
        settingsVisible=true;agentPrefsVisible=true;setContentView(agentPreferencesScreen());
    }
    private void leaveAgentPreferences(){
        if(agentPreferencesFromHome){agentPreferencesFromHome=false;restoreHomeScroll=true;showHome();}else openSettings();
    }
    @Override protected void onPause(){suspendAgentForeground();if(manualUnused&&manualUninstallActive&&!unusedUninstallPending&&!verifyingCleanup&&unusedSignal!=null){stopManualUninstall();}if(manualShots&&realShotReview&&runningScan!=null&&!dupTrashPending&&!verifyingCleanup){runningScan.cancel();runningScan=null;realShotReview=false;showRealScreenshots();}if(activeVideoPlayer!=null){if(activeVideoTick!=null&&activeVideoSeek!=null)activeVideoSeek.removeCallbacks(activeVideoTick);try{activeVideoPlayer.pause();}catch(RuntimeException ignored){}if(activeVideoPlay!=null)activeVideoPlay.setText(tr("Play"));}if(manualVideos&&realVideoReview&&runningScan!=null&&!dupTrashPending&&!verifyingCleanup){runningScan.cancel();runningScan=null;realVideoReview=false;showRealVideos();}if(manualSimilar&&realSimilarReview&&runningScan!=null&&!dupTrashPending&&!verifyingCleanup){runningScan.cancel();runningScan=null;realSimilarReview=false;showRealSimilar();}if(duplicateRechecking){if(runningScan!=null){runningScan.cancel();runningScan=null;}duplicateRechecking=false;realDupReview=false;scanResult=null;realDupSelected.clear();showTools();}if(homePlanRechecking){if(runningScan!=null)runningScan.cancel();runningScan=null;homePlanRechecking=false;clearHomeSafetyOverlay();clearHomePhotoPlan();showHomePlan();}splashHandler.removeCallbacks(finishSplash);if(onboardingIntro!=null)onboardingIntro.setActive(false);if(onboardingUnified!=null)onboardingUnified.setActive(false);if(onboardingAutopilot!=null)onboardingAutopilot.setActive(false);if(onboardingAgent!=null)onboardingAgent.setActive(false);
        overviewForeground=false;overviewRefreshing=false;overviewCapacity=null;if(dashboardView instanceof HomeDashboard)((HomeDashboard)dashboardView).clearPreviews();stopOverviewObserver();overviewHandler.removeCallbacks(finishPreparation);cancelOverview();deviceOverview=null;preparationReady=false;super.onPause();}
    @Override protected void onResume(){
        super.onResume();toolsActivityLaunching=false;AutopilotScheduler.reconcile(this,prefs);overviewForeground=true;observeOverview();
        if(videoPreviewSheet!=null&&activeVideoPlayer!=null){if(!ToolAccess.has(this,ToolAccess.VIDEOS)){dismissVideoPreviewSheet();scanResult=null;openRealVideos(false);}else if(activeVideoPrepared&&activeVideoSeek!=null&&activeVideoTick!=null){activeVideoSeek.removeCallbacks(activeVideoTick);activeVideoSeek.post(activeVideoTick);}}
        if(onboardingIntro!=null)onboardingIntro.setActive(true);
        if(onboardingUnified!=null)onboardingUnified.setActive(true);
        if(onboardingAutopilot!=null)onboardingAutopilot.setActive(true);
        if(onboardingAccess!=null)onboardingAccess.refresh();
        if(onboardingAgent!=null)onboardingAgent.setActive(true);
        if(preparingPhone!=null&&!preparationReady&&overviewJob==null)showPreparingPhone();
        else if(dashboardView!=null&&dashboardView.isAttachedToWindow()&&deviceOverview==null){renderOverviewDashboard();beginOverview(false);}
        if(launchSplash!=null){
            if(splashDeadline==0){splashDeadline=android.os.SystemClock.elapsedRealtime()+(android.animation.ValueAnimator.areAnimatorsEnabled()?OnboardingPolicy.SPLASH_MS:0);launchSplash.reveal();}
            splashHandler.removeCallbacks(finishSplash);splashHandler.postDelayed(finishSplash,Math.max(0,splashDeadline-android.os.SystemClock.elapsedRealtime()));
        }
        agentForeground=true;boolean expired=expireAgentSession();scheduleAgentExpiry();finishAgentPermission();guardAgentPermissionReturn();if(agentVisible&&!settingsVisible&&!agentPermissionPending&&!agentTaskOrigin&&!verifyingCleanup&&!completionVisible&&(expired||activeChat!=null)&&!agentCloudBusy&&agentScan==null)showAgent();
        if(unusedExternal){unusedExternal=false;if(unusedVisible&&!unusedUninstallPending){if(agentTaskOrigin&&!liveNativeAgentSession())showAgent();else refreshUnusedApps();}}else if(unusedVisible&&!unusedUninstallPending&&!verifyingCleanup&&!manualUninstallActive&&!UnusedAppScan.allowed(this)){if(unusedSignal!=null){unusedSignal.cancel();unusedSignal=null;unusedGeneration++;}showUnusedApps();}
        if(downloadsOpening){downloadsOpening=false;if(downloadsVisible)refreshDownloads();}
        if(permissionsVisible&&devicePermissions!=null)openAppPermissions();
        if((agentPrefsVisible||autopilotSheet!=null)&&refreshAutopilotScreen!=null)refreshAutopilotScreen.run();
        if(agentSmartSheet!=null&&(agentSheetKind==1||agentSheetKind==3||agentSheetKind==4))refreshAgentSheet();
        openPendingAutopilotReview();
        resumeManualPosition();
        int category=pendingHomeReviewCategory;pendingHomeReviewCategory=0;
        if(category>=1&&category<=3&&homePlanVisible&&homePlanSheet!=null&&!settingsVisible&&!agentVisible&&
            ToolAccess.has(this,category==3?ToolAccess.VIDEOS:ToolAccess.PHOTOS))openHomePhotos(category);
    }
    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] grantResults){
        super.onRequestPermissionsResult(requestCode,permissions,grantResults);
        if(onboardingAccess!=null&&onboardingAccess.permissionResult(requestCode))return;
        if(handleToolPermission(requestCode))return;
        if(requestCode==REQUEST_NOTIFICATION_ACCESS&&permissionsVisible)openAppPermissions();
        if(requestCode==REQUEST_NOTIFICATION_ACCESS&&agentSmartSheet!=null)refreshAgentSheet();
    }
    private static final String[] RATING_LABELS={"Tap to rate your experience","Very poor","Could be better","It's okay","Pretty good","Love it!"};
    private void showRatingSheet(){
        if(ratingDialog!=null&&ratingDialog.isShowing())return;
        android.app.Dialog dialog=new android.app.Dialog(this);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        ratingDialog=dialog;dialog.setCancelable(true);dialog.setCanceledOnTouchOutside(true);
        LinearLayout sheet=column();sheet.setGravity(Gravity.CENTER_HORIZONTAL);
        GradientDrawable bg=new GradientDrawable();bg.setColor(WHITE);
        float radius=dp(28);bg.setCornerRadii(new float[]{radius,radius,radius,radius,0,0,0,0});
        sheet.setBackground(bg);sheet.setPadding(dp(22),dp(10),dp(22),dp(19));
        FrameLayout handle=new FrameLayout(this);
        View bar=new View(this);bar.setBackground(round(surface(0xffc7c7cc),4));
        handle.addView(bar,new FrameLayout.LayoutParams(dp(36),dp(4),Gravity.CENTER));
        add(sheet,handle,-1,dp(28));
        ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body=column();body.setGravity(Gravity.CENTER_HORIZONTAL);
        scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        add(sheet,scroll,-1,-2);
        space(body,5);
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,22));
        mark.addView(new Glyph(this,"star",BLUE),new FrameLayout.LayoutParams(dp(39),dp(39),Gravity.CENTER));
        add(body,mark,dp(76),dp(76));space(body,17);
        add(body,centered("Enjoying Clenova?",25,INK,700),-1,-2);space(body,8);
        add(body,centered("Your feedback helps us make Clenova even better.",14,GRAY,400),-1,-2);space(body,21);
        LinearLayout stars=row();stars.setGravity(Gravity.CENTER);
        RatingStar[] starViews=new RatingStar[5];
        TextView description=centered(RATING_LABELS[ratingStars],13,GRAY,500);
        for(int i=0;i<5;i++){
            final int selected=i+1;RatingStar star=new RatingStar(this,selected);starViews[i]=star;
            star.setFocusable(true);star.setClickable(true);
            star.setOnClickListener(view->{
                ratingStars=selected;view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                for(RatingStar item:starViews)if(item!=null)item.refresh();
                description.setText(tr(RATING_LABELS[ratingStars]));
                description.announceForAccessibility(tr(RATING_LABELS[ratingStars]));
            });
            stars.addView(star,new LinearLayout.LayoutParams(0,dp(52),1f));
        }
        add(body,stars,-1,dp(52));space(body,9);add(body,description,-1,-2);space(body,23);
        TextView play=centered("Rate on Google Play",16,Color.WHITE,600);
        // A rating is not required, and all star values follow exactly the same public-store route.
        tap(play,BLUE,26,()->openPlayRating(dialog));add(body,play,-1,dp(52));space(body,9);
        TextView later=centered("Maybe later",14,GRAY,500);
        tap(later,WHITE,20,dialog::dismiss);add(body,later,-1,dp(44));
        // Only the dedicated drag handle intercepts gestures, so star selection and scrolling remain reliable.
        handle.setContentDescription(tr("Dismiss"));handle.setFocusable(true);handle.setOnClickListener(v->dialog.dismiss());
        handle.setOnTouchListener(new View.OnTouchListener(){
            float start;boolean dragging;
            public boolean onTouch(View view,android.view.MotionEvent event){
                switch(event.getActionMasked()){
                    case android.view.MotionEvent.ACTION_DOWN:
                        sheet.animate().cancel();sheet.setAlpha(1f);sheet.setTranslationY(0f);start=event.getRawY();dragging=true;return true;
                    case android.view.MotionEvent.ACTION_MOVE:
                        if(dragging)sheet.setTranslationY(Math.max(0,event.getRawY()-start));return true;
                    case android.view.MotionEvent.ACTION_UP:
                        dragging=false;
                        if(sheet.getTranslationY()>dp(72)){
                            if(navigationMotion())sheet.animate().translationY(sheet.getHeight()).setDuration(UiPolish.SHEET_CLOSE_MS).setInterpolator(UiKit.exitMotion()).withEndAction(dialog::dismiss).start();else dialog.dismiss();
                        }else if(Math.abs(event.getRawY()-start)<dp(8)){view.performClick();}else {if(navigationMotion())sheet.animate().translationY(0).setDuration(UiPolish.FAST_MOTION_MS).setInterpolator(UiKit.enterMotion()).start();else sheet.setTranslationY(0);}
                        return true;
                    case android.view.MotionEvent.ACTION_CANCEL:
                        dragging=false;{if(navigationMotion())sheet.animate().translationY(0).setDuration(UiPolish.FAST_MOTION_MS).setInterpolator(UiKit.enterMotion()).start();else sheet.setTranslationY(0);}return true;
                    default:return true;
                }
            }
        });
        dialog.setContentView(sheet);
        dialog.setOnDismissListener(d->{sheet.animate().cancel();if(ratingDialog==dialog)ratingDialog=null;});
        if(dialog.getWindow()!=null)dialog.getWindow().setWindowAnimations(0);
        final boolean animateRating=navigationMotion();
        if(animateRating)sheet.setAlpha(0f);
        dialog.show();
        android.view.Window window=dialog.getWindow();
        if(window!=null){
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(.44f);window.setGravity(Gravity.BOTTOM);
            window.setLayout(-1,-2);
            window.setNavigationBarColor(WHITE);
            window.getDecorView().setSystemUiVisibility((dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR)|(dark||android.os.Build.VERSION.SDK_INT<27?0:View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR));
            // Constrain tall sheets on short/landscape displays while keeping content scrollable.
            int maxHeight=Math.max(dp(160),getResources().getDisplayMetrics().heightPixels-dp(100));
            scroll.measure(View.MeasureSpec.makeMeasureSpec(Math.max(1,getResources().getDisplayMetrics().widthPixels-dp(44)),View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
            if(scroll.getMeasuredHeight()>maxHeight)scroll.getLayoutParams().height=maxHeight;
            scroll.requestLayout();
        }
        if(!animateRating)return;
        sheet.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener(){
            @Override public boolean onPreDraw(){
                if(sheet.getViewTreeObserver().isAlive())sheet.getViewTreeObserver().removeOnPreDrawListener(this);
                if(!dialog.isShowing())return true;
                if(!navigationMotion()||sheet.getAlpha()==1f){sheet.setAlpha(1f);sheet.setTranslationY(0f);return true;}
                sheet.setTranslationY(Math.min(sheet.getHeight(),dp(240)));
                sheet.animate().alpha(1f).translationY(0f).setDuration(UiPolish.STANDARD_MOTION_MS).setInterpolator(UiKit.enterMotion()).start();return true;
            }
        });
    }
    private final class RatingStar extends View{
        private final int value;
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        RatingStar(Context context,int value){super(context);this.value=value;refresh();}
        void refresh(){
            setSelected(value<=ratingStars);setContentDescription(value+" "+tr(value==1?"star":"stars")+(value==ratingStars?", "+tr("Selected"):""));invalidate();
        }
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);float size=Math.min(dp(39),Math.min(getWidth()-dp(5),getHeight()-dp(5)));
            if(size<=0)return;
            canvas.save();canvas.translate((getWidth()-size)/2,(getHeight()-size)/2);canvas.scale(size/24f,size/24f);
            Path star=new Path();
            for(int i=0;i<10;i++){double a=Math.PI*i/5-Math.PI/2;float r=i%2==0?10:4.8f;float x=12+r*(float)Math.cos(a),y=12+r*(float)Math.sin(a);if(i==0)star.moveTo(x,y);else star.lineTo(x,y);}star.close();
            boolean active=value<=ratingStars;paint.setStyle(Paint.Style.FILL);paint.setColor(active?0xffffb340:BG);canvas.drawPath(star,paint);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeJoin(Paint.Join.ROUND);paint.setStrokeWidth(1.4f);paint.setColor(active?0xffffb340:surface(0xffc7c7cc));canvas.drawPath(star,paint);canvas.restore();
        }
        @Override public void onInitializeAccessibilityNodeInfo(android.view.accessibility.AccessibilityNodeInfo info){
            super.onInitializeAccessibilityNodeInfo(info);info.setClassName("android.widget.RadioButton");info.setCheckable(true);info.setChecked(value==ratingStars);
        }
    }
    private void openPlayRating(android.app.Dialog dialog){
        if(PUBLIC_LISTING_URL.isEmpty()){folderToast("Google Play ratings will be available after launch.");return;}
        String id=getPackageName();
        android.content.Intent market=new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse("market://details?id="+id));
        market.setPackage("com.android.vending");
        try{startActivity(market);dialog.dismiss();return;}
        catch(android.content.ActivityNotFoundException|SecurityException ignored){}
        try{
            startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse("https://play.google.com/store/apps/details?id="+id)));
            dialog.dismiss();
        }catch(android.content.ActivityNotFoundException|SecurityException e){
            folderToast("Google Play is unavailable");
        }
    }

    private void openAbout(){
        aboutVisible=true;settingsVisible=true;setContentView(aboutScreen());
        final ScrollView scroll=aboutScroll;
        if(scroll!=null)scroll.post(()->scroll.scrollTo(0,aboutScrollY));
    }
    private LinearLayout aboutScreen(){
        LinearLayout root=column();root.setBackgroundColor(BG);root.setPadding(dp(UiKit.gutter(this)),v(12),dp(UiKit.gutter(this)),v(12));
        add(root,pageHeader("About Clenova",tr("Back to Settings"),this::openSettings,null,null,null),-1,-2);
        ScrollView scroll=new ScrollView(this);aboutScroll=scroll;scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body=column();body.setPadding(0,v(20),0,v(16));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        LinearLayout hero=column();hero.setGravity(Gravity.CENTER_HORIZONTAL);
        android.widget.ImageView mark=new android.widget.ImageView(this);mark.setImageResource(R.drawable.clenova_logo);mark.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        mark.setContentDescription("Clenova");add(hero,mark,dp(92),dp(92));space(hero,16);
        add(hero,centered("Clenova",30,INK,700),-1,-2);space(hero,6);
        add(hero,centered("Your phone. On autopilot.",14,GRAY,400),-1,-2);space(hero,8);
        add(hero,centered("By Skyorigin",13,BLUE,600),-1,-2);space(hero,13);
        String version=supportAppVersion();
        TextView chip=centered(tr("Version")+" "+version,12,BLUE,600);
        chip.setBackground(round(PALE,18));chip.setPadding(dp(14),dp(8),dp(14),dp(8));add(hero,chip,-2,-2);
        add(body,hero,-1,-2);space(body,24);
        LinearLayout intro=card();add(intro,txt("A smarter phone experience.",19,INK,700),-1,-2);space(intro,9);
        TextView message=txt("Clenova is built to make phone management effortless, intelligent and personal. Less clutter, more space, and complete control over what matters to you.",14,GRAY,400);
        message.setLineSpacing(dp(4),1f);add(intro,message,-1,-2);
        space(intro,9);add(intro,txt("Media scans and cleanup reviews use accessible device data. You approve every removal.",12,GRAY,400),-1,-2);
        add(body,intro,-1,-2);space(body,15);
        LinearLayout principles=card();pad(principles,14,5);
        add(principles,aboutPrinciple("shield","Privacy by design"),-1,-2);thinRule(principles);
        add(principles,aboutPrinciple("bot","Intelligent assistance"),-1,-2);thinRule(principles);
        add(principles,aboutPrinciple("fingerprint","Always in your control"),-1,-2);
        add(body,principles,-1,-2);space(body,18);
        LinearLayout actions=card();pad(actions,13,4);
        add(actions,aboutAction("refresh","Check for updates",PUBLIC_LISTING_URL.isEmpty()?"Available after launch":null,this::checkClenovaUpdates),-1,-2);thinRule(actions);
        add(actions,aboutAction("share","Share Clenova",null,this::shareClenova),-1,-2);thinRule(actions);
        add(actions,aboutAction("mail","Contact us",null,this::openSupportEmail),-1,-2);
        add(body,actions,-1,-2);space(body,24);
        add(body,centered("Designed for a better digital life.",12,GRAY,400),-1,-2);space(body,7);
        add(body,centered("© 2026 Skyorigin",13,INK,500),-1,-2);
        return root;
    }
    private LinearLayout aboutPrinciple(String icon,String label){
        LinearLayout line=row();line.setMinimumHeight(dp(51));line.setPadding(0,dp(8),0,dp(8));
        add(line,new Glyph(this,icon,BLUE),dp(23),dp(23));gap(line,12);weight(line,txt(label,15,INK,500));return line;
    }
    private LinearLayout aboutAction(String icon,String label,String subtitle,Runnable action){
        LinearLayout line=row();line.setMinimumHeight(dp(55));line.setPadding(0,dp(8),0,dp(8));
        add(line,new Glyph(this,icon,BLUE),dp(23),dp(23));gap(line,12);
        LinearLayout labels=column();add(labels,txt(label,15,INK,500),-1,-2);
        if(subtitle!=null){space(labels,4);add(labels,txt(subtitle,12,GRAY,400),-1,-2);}
        weight(line,labels);gap(line,8);add(line,new Glyph(this,"chevron",GRAY),dp(14),dp(14));
        tap(line,WHITE,10,action);line.setContentDescription(tr(label)+(subtitle==null?"":", "+tr(subtitle)));return line;
    }
    private void checkClenovaUpdates(){
        if(PUBLIC_LISTING_URL.isEmpty()){
            privacyDialog().setTitle(tr("Check for updates"))
                .setMessage(tr("Public updates will be available after launch.")+"\n\n"+tr("Version")+" "+supportAppVersion())
                .setPositiveButton(tr("Done"),null).show();return;
        }
        try{startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(PUBLIC_LISTING_URL)));}
        catch(android.content.ActivityNotFoundException|SecurityException e){folderToast("Google Play is unavailable");}
    }
    private void shareClenova(){
        String message="Clenova — Your phone. On autopilot.\nBy Skyorigin.";
        if(PUBLIC_LISTING_URL.isEmpty())message+="\n"+tr("Public download is not available yet.");
        else message+="\n"+PUBLIC_LISTING_URL;
        android.content.Intent share=new android.content.Intent(android.content.Intent.ACTION_SEND);
        share.setType("text/plain");share.putExtra(android.content.Intent.EXTRA_TEXT,message);
        try{startActivity(android.content.Intent.createChooser(share,tr("Share Clenova")));}
        catch(android.content.ActivityNotFoundException|SecurityException e){folderToast("Sharing unavailable");}
    }

    private void openPrivacyPolicy(){
        policyVisible=true;termsVisible=false;settingsVisible=true;setContentView(legalScreen(false));
        final ScrollView scroll=policyScroll;
        if(scroll!=null)scroll.post(()->scroll.scrollTo(0,policyScrollY));
    }
    private void openTerms(){
        termsVisible=true;policyVisible=false;settingsVisible=true;setContentView(legalScreen(true));
        final ScrollView scroll=policyScroll;
        if(scroll!=null)scroll.post(()->scroll.scrollTo(0,policyScrollY));
    }
    private LinearLayout legalScreen(boolean terms){
        String title=terms?"Terms of use":"Privacy policy";
        String[][] sections=terms?TermsOfUse.SECTIONS:PrivacyPolicy.SECTIONS;
        LinearLayout root=column();root.setBackgroundColor(BG);root.setPadding(dp(UiKit.gutter(this)),v(12),dp(UiKit.gutter(this)),v(12));
        add(root,pageHeader(title,tr("Back to Settings"),this::openSettings,null,null,null),-1,-2);
        ScrollView scroll=new ScrollView(this);policyScroll=scroll;scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body=column();body.setPadding(0,v(18),0,v(12));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        LinearLayout hero=column();hero.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,20));
        mark.addView(new Glyph(this,terms?"document_check":"shield",BLUE),new FrameLayout.LayoutParams(dp(35),dp(35),Gravity.CENTER));
        add(hero,mark,dp(68),dp(68));space(hero,13);
        add(hero,centered(terms?"Clear from the start.":"Your privacy matters.",25,INK,700),-1,-2);space(hero,7);
        add(hero,centered(terms?"Everything you need to know about using Clenova.":"Transparency in everything we do.",14,GRAY,400),-1,-2);
        add(body,hero,-1,-2);space(body,21);
        LinearLayout summary=card();pad(summary,15,7);
        String[] labels=terms?new String[]{"You stay in control","Your files remain yours","Fair and transparent terms"}:new String[]{"Personal files are not uploaded automatically","Local data controls","Approval first"};
        for(String label:labels){
            LinearLayout line=row();line.setMinimumHeight(dp(43));line.setPadding(0,dp(8),0,dp(8));
            add(line,new Glyph(this,"check",terms?BLUE:GREEN),dp(22),dp(22));gap(line,11);weight(line,txt(label,14,INK,500));add(summary,line,-1,-2);
        }
        add(body,summary,-1,-2);space(body,20);
        add(body,txt(title,15,INK,600),-1,-2);space(body,6);
        java.time.LocalDate revision=java.time.LocalDate.parse(terms?TermsOfUse.REVISION_DATE:PrivacyPolicy.REVISION_DATE);
        String date=revision.format(java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM).withLocale(java.util.Locale.forLanguageTag(prefs.language())));
        add(body,txt(tr(terms?"Preview terms":"Preview policy")+" · "+tr("Version")+" "+(terms?TermsOfUse.VERSION:PrivacyPolicy.VERSION)+"\n"+tr("Last revised")+": "+date,12,GRAY,400),-1,-2);space(body,10);
        LinearLayout document=card();pad(document,16,15);
        for(int i=0;i<sections.length;i++){
            if(i>0){space(document,17);thinRule(document);space(document,17);}
            LinearLayout heading=row();add(heading,txt(String.format(java.util.Locale.ROOT,"%02d",i+1),13,BLUE,600),-2,-2);gap(heading,10);
            weight(heading,txt(sections[i][0],16,INK,600));add(document,heading,-1,-2);space(document,9);
            TextView paragraph=txt(sections[i][1],14,INK,400);paragraph.setLineSpacing(dp(5),1f);
            paragraph.setTextIsSelectable(true);add(document,paragraph,-1,-2);
        }
        space(document,13);TextView contact=txt(SUPPORT_EMAIL,14,BLUE,600);
        contact.setPaintFlags(contact.getPaintFlags()|Paint.UNDERLINE_TEXT_FLAG);contact.setMinHeight(dp(44));contact.setGravity(Gravity.CENTER_VERTICAL);
        tap(contact,WHITE,10,()->openLegalContact(terms));add(document,contact,-1,-2);
        add(body,document,-1,-2);space(body,21);
        LinearLayout footer=row();footer.setGravity(Gravity.CENTER);add(footer,new Glyph(this,"lock",GRAY),dp(16),dp(16));gap(footer,7);
        add(footer,txt(terms?"Built on trust.":"Built with privacy in mind.",12,GRAY,400),-2,-2);add(body,footer,-1,-2);
        // Online policy intentionally omitted until an actual published URL is supplied.
        return root;
    }
    private void openLegalContact(boolean terms){
        android.net.Uri uri=android.net.Uri.parse("mailto:"+SUPPORT_EMAIL+"?subject="+android.net.Uri.encode(terms?"Clenova terms inquiry":"Clenova privacy inquiry"));
        try{startActivity(new android.content.Intent(android.content.Intent.ACTION_SENDTO,uri));}
        catch(android.content.ActivityNotFoundException|SecurityException e){
            privacyDialog().setTitle(tr("No email app available")).setMessage(SUPPORT_EMAIL)
                .setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Copy email"),(d,w)->{
                    android.content.ClipboardManager clipboard=getSystemService(android.content.ClipboardManager.class);
                    if(clipboard!=null){clipboard.setPrimaryClip(android.content.ClipData.newPlainText(terms?"Terms contact":"Privacy contact",SUPPORT_EMAIL));folderToast("Email copied");}
                }).show();
        }
    }

    private void openFeedback(){
        feedbackVisible=true;settingsVisible=true;setContentView(feedbackScreen());
    }
    private void leaveFeedback(){
        // Keep unsent draft in memory for this session, not in persistent preferences.
        hideHelpKeyboard();openSettings();
    }
    private LinearLayout feedbackScreen(){
        LinearLayout root=column();root.setBackgroundColor(BG);root.setPadding(dp(UiKit.gutter(this)),v(12),dp(UiKit.gutter(this)),v(12));root.setFocusableInTouchMode(true);
        add(root,pageHeader("Send feedback",tr("Back to Settings"),this::leaveFeedback,null,null,null),-1,-2);
        ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);scroll.setFillViewport(false);
        LinearLayout body=column();body.setPadding(0,v(14),0,v(12));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        LinearLayout hero=column();hero.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,20));
        mark.addView(new Glyph(this,"feedback",BLUE),new FrameLayout.LayoutParams(dp(35),dp(35),Gravity.CENTER));
        add(hero,mark,dp(68),dp(68));space(hero,12);
        add(hero,centered("Make us better.",25,INK,700),-1,-2);space(hero,6);
        add(hero,centered("Help us build a better Clenova for you.",14,GRAY,400),-1,-2);
        add(body,hero,-1,-2);space(body,20);
        add(body,txt("What's it about?",14,GRAY,500),-1,-2);space(body,9);
        LinearLayout categories=column();add(body,categories,-1,-2);renderFeedbackCategories(categories);
        space(body,18);add(body,txt("Your feedback",14,GRAY,500),-1,-2);space(body,9);
        LinearLayout field=card();pad(field,14,10);
        android.widget.EditText input=new android.widget.EditText(this);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setGravity(Gravity.TOP|Gravity.START);input.setTextColor(INK);input.setHintTextColor(GRAY);input.setTextSize(15);
        input.setBackgroundColor(Color.TRANSPARENT);input.setPadding(0,dp(4),0,dp(4));input.setMinLines(4);input.setMaxLines(6);
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(FeedbackDraft.MAX_LENGTH)});
        input.setHint(tr("Tell us what's on your mind..."));input.setContentDescription(tr("Your feedback"));
        input.setText(feedbackText);input.setSelection(input.length());add(field,input,-1,-2);
        TextView counter=txt(feedbackText.length()+"/"+FeedbackDraft.MAX_LENGTH,12,GRAY,400);counter.setGravity(Gravity.END);
        space(field,6);add(field,counter,-1,-2);add(body,field,-1,-2);space(body,14);
        LinearLayout optional=card();pad(optional,13,4);
        add(optional,agentToggle("info","Include app information","App version & Android version only",feedbackAppInfo,value->feedbackAppInfo=value),-1,-2);add(body,optional,-1,-2);
        space(body,13);
        LinearLayout note=row();note.setGravity(Gravity.CENTER);add(note,new Glyph(this,"lock",GRAY),dp(15),dp(15));gap(note,6);
        add(note,txt("No personal files are attached.",12,GRAY,400),-2,-2);add(body,note,-1,-2);space(body,5);
        LinearLayout send=row();send.setGravity(Gravity.CENTER);add(send,new Glyph(this,"send",Color.WHITE),dp(21),dp(21));gap(send,8);
        add(send,txt("Send feedback",16,Color.WHITE,600),-2,-2);
        tap(send,BLUE,26,this::sendFeedbackDraft);send.setContentDescription(tr("Send feedback"));
        updateFeedbackSend(send);space(root,6);add(root,send,-1,dp(52));
        space(root,7);add(root,centered("Opens your email app. You send the message.",11,GRAY,400),-1,-2);
        input.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence text,int start,int count,int after){}
            public void onTextChanged(CharSequence text,int start,int before,int count){
                feedbackText=text.toString();counter.setText(feedbackText.length()+"/"+FeedbackDraft.MAX_LENGTH);updateFeedbackSend(send);
            }
            public void afterTextChanged(android.text.Editable text){}
        });
        root.requestFocus();return root;
    }
    private void updateFeedbackSend(View send){
        boolean ready=FeedbackDraft.valid(feedbackText);
        send.setEnabled(ready);send.setAlpha(ready?1f:.48f);
    }
    private void renderFeedbackCategories(LinearLayout target){
        target.removeAllViews();
        String[] icons={"lightbulb","bug","sparkles","message"};
        for(int pair=0;pair<2;pair++){
            if(pair>0)space(target,9);
            LinearLayout line=row();
            for(int j=0;j<2;j++){
                if(j>0)gap(line,9);
                final int index=pair*2+j;boolean selected=feedbackCategory==index;
                LinearLayout tile=column();tile.setMinimumHeight(dp(77));pad(tile,13,11);
                LinearLayout top=row();add(top,new Glyph(this,icons[index],selected?BLUE:GRAY),dp(23),dp(23));stretch(top);
                if(selected)add(top,new Glyph(this,"check",BLUE),dp(16),dp(16));add(tile,top,-1,-2);space(tile,9);
                add(tile,txt(FeedbackDraft.CATEGORIES[index],14,selected?BLUE:INK,500),-1,-2);
                tap(tile,selected?PALE:WHITE,15,()->{feedbackCategory=index;renderFeedbackCategories(target);});
                GradientDrawable bg=round(selected?PALE:WHITE,15);
                if(selected)bg.setStroke(dp(1),BLUE);
                tile.setBackground(new RippleDrawable(ColorStateList.valueOf(0x19000000),bg,round(WHITE,15)));
                tile.setSelected(selected);tile.setContentDescription(tr(FeedbackDraft.CATEGORIES[index])+(selected?", "+tr("Selected"):""));
                weight(line,tile);
            }
            add(target,line,-1,-2);
        }
    }
    private void sendFeedbackDraft(){
        if(!FeedbackDraft.valid(feedbackText))return;
        hideHelpKeyboard();
        String subject=FeedbackDraft.subject(feedbackCategory);
        String body=FeedbackDraft.body(feedbackCategory,feedbackText,feedbackAppInfo,feedbackAppInfo?supportAppVersion():"",feedbackAppInfo?android.os.Build.VERSION.RELEASE:"");
        android.net.Uri mail=android.net.Uri.parse("mailto:"+SUPPORT_EMAIL+"?subject="+android.net.Uri.encode(subject)+"&body="+android.net.Uri.encode(body));
        try{startActivity(new android.content.Intent(android.content.Intent.ACTION_SENDTO,mail));}
        catch(android.content.ActivityNotFoundException|SecurityException e){
            privacyDialog().setTitle(tr("No email app available"))
                .setMessage(tr("Copy the draft to send it manually.")+"\n\n"+SUPPORT_EMAIL)
                .setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Copy feedback"),(d,w)->{
                    android.content.ClipboardManager clipboard=getSystemService(android.content.ClipboardManager.class);
                    if(clipboard!=null){
                        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Clenova feedback","To: "+SUPPORT_EMAIL+"\nSubject: "+subject+"\n\n"+body));
                        folderToast("Feedback copied");
                    }
                }).show();
        }
        // Do not clear the draft or claim the email was sent: external mail delivery is unobservable.
    }

    private static final String[][] HELP_FAQS={{"How does the AI Agent work?","Home reads available device storage. Smart Scan analyzes accessible media on request. When enabled, Autopilot checks accessible media while charging when Android permits. You approve any removal."},
        {"Can Clenova delete files automatically?","No. Autopilot only recommends. Media removal requires your review and Android Trash approval on Android 11 or later. Document removal may be permanent and requires separate confirmation."},
        {"How do I protect important files?","Open Settings > Cleanup protection > Protected files or Protected folders. Select items with the Android picker. Exclusions are saved locally and checked during supported cleanup reviews. They are not an Android filesystem lock."},
        {"Why does Clenova need permissions?","Permissions support specific features. Open Settings > App permissions to manage access. Smart Scan requests optional photo and video access. Notification access is separate; file selection uses the Android picker."},
        {"Is my personal data safe?","Preferences, exclusions and activity history are stored locally. Personal files are not automatically uploaded. Optional private AI relay sends typed messages after consent. You can export or clear activity history in Privacy & data."},
        {"How do I clear my activity history?","Open Settings > Privacy & data > Clear activity history. Confirm to remove local activity records without changing your protection settings."},
        {"How do I change the app language or theme?","Open Settings and select Language or Appearance. Your choice is saved on your device."}};
    private void hideHelpKeyboard(){
        View focused=getCurrentFocus();
        android.view.inputmethod.InputMethodManager manager=getSystemService(android.view.inputmethod.InputMethodManager.class);
        if(focused!=null&&manager!=null)manager.hideSoftInputFromWindow(focused.getWindowToken(),0);
    }
    private void openHelpSupport(){
        helpVisible=true;settingsVisible=true;setContentView(helpSupportScreen());
    }
    private LinearLayout helpSupportScreen(){
        LinearLayout root=column();root.setBackgroundColor(BG);root.setPadding(dp(UiKit.gutter(this)),v(12),dp(UiKit.gutter(this)),v(12));
        root.setFocusableInTouchMode(true);
        add(root,pageHeader("Help & support",tr("Back to Settings"),this::openSettings,null,null,null),-1,-2);
        ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body=column();body.setPadding(0,v(18),0,v(12));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        LinearLayout hero=column();hero.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,20));
        mark.addView(new Glyph(this,"headphones",BLUE),new FrameLayout.LayoutParams(dp(35),dp(35),Gravity.CENTER));
        add(hero,mark,dp(68),dp(68));space(hero,13);
        add(hero,centered("We're here for you.",25,INK,700),-1,-2);space(hero,7);
        add(hero,centered("Find answers. Get back to what matters.",14,GRAY,400),-1,-2);
        add(body,hero,-1,-2);space(body,22);
        LinearLayout search=row();search.setBackground(round(WHITE,16));search.setPadding(dp(13),0,dp(8),0);
        add(search,new Glyph(this,"search",GRAY),dp(21),dp(21));gap(search,10);
        android.widget.EditText input=new android.widget.EditText(this);
        input.setSingleLine(true);input.setTextColor(INK);input.setHintTextColor(GRAY);input.setTextSize(15);
        input.setBackgroundColor(Color.TRANSPARENT);input.setPadding(0,0,0,0);
        input.setHint(tr("Search for answers"));input.setContentDescription(tr("Search for answers"));
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT);input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        input.setText(helpQuery);input.setSelection(input.length());weight(search,input);
        FrameLayout clear=new FrameLayout(this);clear.addView(new Glyph(this,"close",GRAY),new FrameLayout.LayoutParams(dp(17),dp(17),Gravity.CENTER));
        clear.setContentDescription(tr("Clear search"));tap(clear,WHITE,18,()->input.setText(""));
        clear.setVisibility(helpQuery.isEmpty()?View.INVISIBLE:View.VISIBLE);add(search,clear,dp(36),dp(44));
        add(body,search,-1,dp(52));space(body,22);
        TextView heading=txt(helpQuery.trim().isEmpty()?"Popular questions":"Search results",14,GRAY,500);
        add(body,heading,-1,-2);space(body,9);
        LinearLayout results=card();pad(results,13,4);add(body,results,-1,-2);
        renderFaqs(results,false);
        input.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence text,int start,int count,int after){}
            public void onTextChanged(CharSequence text,int start,int before,int count){
                helpQuery=text.toString();expandedFaq=-1;
                heading.setText(tr(helpQuery.trim().isEmpty()?"Popular questions":"Search results"));
                clear.setVisibility(helpQuery.isEmpty()?View.INVISIBLE:View.VISIBLE);renderFaqs(results,false);
            }
            public void afterTextChanged(android.text.Editable text){}
        });
        input.setOnEditorActionListener((view,action,event)->{
            if(action==android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH){hideHelpKeyboard();input.clearFocus();return true;}return false;
        });
        space(body,23);add(body,txt("Need more help?",14,GRAY,500),-1,-2);space(body,9);
        LinearLayout contact=card(),line=row();pad(contact,13,13);
        FrameLayout icon=new FrameLayout(this);icon.setBackground(round(PALE,13));
        icon.addView(new Glyph(this,"message",BLUE),new FrameLayout.LayoutParams(dp(25),dp(25),Gravity.CENTER));
        add(line,icon,dp(44),dp(44));gap(line,12);
        LinearLayout copy=column();add(copy,txt("Contact support",15,INK,600),-1,-2);space(copy,5);
        add(copy,txt("Send us an email",12,GRAY,400),-1,-2);weight(line,copy);gap(line,7);
        add(line,new Glyph(this,"chevron",GRAY),dp(14),dp(14));add(contact,line,-1,-2);
        tap(contact,WHITE,22,this::openSupportEmail);add(body,contact,-1,-2);space(body,20);
        add(body,centered("Clenova · Always here to help.",12,GRAY,400),-1,-2);
        root.requestFocus();return root;
    }
    private void renderFaqs(LinearLayout results,boolean animate){
        if(animate){
            android.transition.AutoTransition transition=new android.transition.AutoTransition();
            transition.setDuration(180);android.transition.TransitionManager.beginDelayedTransition(results,transition);
        }
        results.removeAllViews();
        String query=helpQuery.trim();int matches=0;
        for(int i=0;i<HELP_FAQS.length;i++){
            String question=HELP_FAQS[i][0],answer=HELP_FAQS[i][1];
            if(!FaqSearch.matches(query,question+" "+answer+" "+tr(question)+" "+tr(answer)))continue;
            if(matches++>0)thinRule(results);
            final int index=i;boolean expanded=expandedFaq==i;
            LinearLayout item=column();LinearLayout line=row();line.setMinimumHeight(dp(56));line.setPadding(0,dp(10),0,dp(10));
            weight(line,txt(question,15,INK,500));gap(line,10);
            add(line,new Glyph(this,expanded?"chevron_up":"chevron_down",GRAY),dp(16),dp(16));
            line.setContentDescription(tr(question)+", "+tr(expanded?"Expanded":"Collapsed"));
            tap(line,WHITE,10,()->{expandedFaq=expandedFaq==index?-1:index;renderFaqs(results,true);});
            add(item,line,-1,-2);
            if(expanded){TextView explanation=txt(answer,13,GRAY,400);explanation.setLineSpacing(dp(3),1f);
                explanation.setPadding(0,0,dp(8),dp(13));add(item,explanation,-1,-2);}
            add(results,item,-1,-2);
        }
        if(matches==0){
            LinearLayout empty=column();empty.setGravity(Gravity.CENTER_HORIZONTAL);pad(empty,12,24);
            add(empty,new Glyph(this,"search",GRAY),dp(29),dp(29));space(empty,10);
            add(empty,centered("No answers found",15,INK,600),-1,-2);space(empty,6);
            add(empty,centered("Try another keyword or contact support.",13,GRAY,400),-1,-2);add(results,empty,-1,-2);
        }
    }
    private String supportAppVersion(){
        try{String version=getPackageManager().getPackageInfo(getPackageName(),0).versionName;return version==null?tr("Unavailable"):version;}
        catch(android.content.pm.PackageManager.NameNotFoundException e){return tr("Unavailable");}
    }
    private void openSupportEmail(){
        hideHelpKeyboard();
        String subject="Clenova support";
        String body="\n\n"+tr("App version")+": "+supportAppVersion()+"\nAndroid: "+android.os.Build.VERSION.RELEASE;
        // SENDTO confines handling to compatible email apps; no files, logs or identifiers attached.
        android.net.Uri mail=android.net.Uri.parse("mailto:"+SUPPORT_EMAIL+"?subject="+android.net.Uri.encode(subject)+"&body="+android.net.Uri.encode(body));
        try{startActivity(new android.content.Intent(android.content.Intent.ACTION_SENDTO,mail));}
        catch(android.content.ActivityNotFoundException e){
            privacyDialog().setTitle(tr("No email app available")).setMessage(SUPPORT_EMAIL)
                .setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Copy email"),(d,w)->{
                    android.content.ClipboardManager clipboard=getSystemService(android.content.ClipboardManager.class);
                    if(clipboard!=null){clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Support email",SUPPORT_EMAIL));folderToast("Email copied");}
                }).show();
        }
    }

    private AlertDialog.Builder privacyDialog(){
        return new AlertDialog.Builder(this,dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert);
    }
    private void openPrivacyData(){
        privacyVisible=true;permissionsVisible=false;settingsVisible=true;setContentView(privacyDataScreen());
    }
    private LinearLayout privacyDataScreen(){
        LinearLayout root=column();root.setBackgroundColor(BG);root.setPadding(dp(UiKit.gutter(this)),v(12),dp(UiKit.gutter(this)),v(12));
        add(root,pageHeader("Privacy & data",tr("Back to Settings"),this::openSettings,null,null,null),-1,-2);
        ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body=column();body.setPadding(0,v(18),0,v(12));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        LinearLayout hero=column();hero.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,20));
        mark.addView(new Glyph(this,"lock",BLUE),new FrameLayout.LayoutParams(dp(35),dp(35),Gravity.CENTER));
        add(hero,mark,dp(68),dp(68));space(hero,13);
        add(hero,centered("Private by design.",25,INK,700),-1,-2);space(hero,7);
        add(hero,centered("Your device. Your data. Your control.",14,GRAY,400),-1,-2);
        add(body,hero,-1,-2);space(body,24);
        LinearLayout principles=card();pad(principles,13,5);
        add(principles,privacyPrinciple("phone","On-device storage","Preferences and history stored locally"),-1,-2);thinRule(principles);
        add(principles,privacyPrinciple("cloud_off","No automatic cloud uploads","Clenova does not upload personal files"),-1,-2);thinRule(principles);
        add(principles,privacyPrinciple("shield","Approval first","No cleanup without your permission"),-1,-2);
        add(body,principles,-1,-2);space(body,23);
        add(body,txt("Manage your data",14,GRAY,500),-1,-2);space(body,9);
        LinearLayout manage=card();pad(manage,13,4);
        add(manage,privacyAction("database","Local app data",false,this::showLocalData),-1,-2);thinRule(manage);
        add(manage,privacyAction("download","Export activity history",false,this::confirmHistoryExport),-1,-2);thinRule(manage);
        add(manage,privacyAction("history","Clear activity history",false,this::confirmClearHistory),-1,-2);thinRule(manage);
        add(manage,privacyAction("trash","Reset Clenova data",true,this::confirmResetData),-1,-2);
        add(body,manage,-1,-2);space(body,21);
        LinearLayout footer=row();footer.setGravity(Gravity.CENTER);
        add(footer,new Glyph(this,"lock",GRAY),dp(16),dp(16));gap(footer,7);
        add(footer,txt("Privacy isn't optional.",12,GRAY,400),-2,-2);add(body,footer,-1,-2);
        return root;
    }
    private LinearLayout privacyPrinciple(String icon,String name,String description){
        LinearLayout line=row();line.setMinimumHeight(dp(64));line.setPadding(0,dp(10),0,dp(10));
        add(line,new Glyph(this,icon,GREEN),dp(24),dp(24));gap(line,12);
        LinearLayout copy=column();add(copy,txt(name,15,INK,600),-1,-2);space(copy,5);
        add(copy,txt(description,12,GRAY,400),-1,-2);weight(line,copy);return line;
    }
    private LinearLayout privacyAction(String icon,String name,boolean destructive,Runnable action){
        int tint=destructive?(dark?0xffff6961:0xffff3b30):BLUE;
        LinearLayout line=row();line.setMinimumHeight(dp(55));line.setPadding(0,dp(8),0,dp(8));
        add(line,new Glyph(this,icon,tint),dp(23),dp(23));gap(line,12);
        weight(line,txt(name,15,destructive?tint:INK,500));gap(line,9);add(line,new Glyph(this,"chevron",GRAY),dp(14),dp(14));
        line.setContentDescription(tr(name));tap(line,WHITE,10,action);return line;
    }
    private void showLocalData(){
        String message;
        LocalAppData.Size size=LocalAppData.measure(this);
        if(size.bytes<0)message=tr("Storage size unavailable");
        else message=tr(size.complete?"App data including cache":"Saved settings and history on disk")+": "+android.text.format.Formatter.formatFileSize(this,size.bytes);
        message+="\n\n"+tr("Activity records")+": "+history.entries().size()+"\n"+tr("Protected folders")+": "+protectedFolders.entries().size()+"\n"+tr("Protected files")+": "+protectedFiles.entries().size();
        privacyDialog().setTitle(tr("Local app data")).setMessage(message).setPositiveButton(tr("Done"),null).show();
    }
    private void confirmHistoryExport(){
        privacyDialog().setTitle(tr("Export activity history"))
            .setMessage(tr("Export a JSON copy of your history, including recorded file and folder names. Choose where to save it."))
            .setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Export"),(d,w)->pickHistoryExport()).show();
    }
    private void pickHistoryExport(){
        android.content.Intent intent=new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);intent.setType("application/json");
        intent.putExtra(android.content.Intent.EXTRA_TITLE,"clenova-activity-"+java.time.LocalDate.now()+".json");
        try{startActivityForResult(intent,EXPORT_ACTIVITY_HISTORY);}
        catch(android.content.ActivityNotFoundException e){folderToast("Export picker unavailable");}
    }
    private void writeHistoryExport(android.net.Uri uri){
        try{
            byte[] payload=history.exportJson().getBytes(java.nio.charset.StandardCharsets.UTF_8);
            try(java.io.OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                if(out==null)throw new java.io.IOException("No output stream");out.write(payload);
            }
            folderToast("Activity history exported");
        }catch(java.io.IOException|org.json.JSONException|RuntimeException e){folderToast("Could not export activity history");}
    }
    private void confirmClearHistory(){
        privacyDialog().setTitle(tr("Clear activity history"))
            .setMessage(tr("Permanently remove local activity records? Preferences and protection settings will stay unchanged. Exported copies are not affected."))
            .setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Clear"),(d,w)->{
                if(history.clear()){historyDetailId=null;historyScrollY=0;historyScroll=null;folderToast("Activity history cleared");}
                else folderToast("Could not clear activity history");openPrivacyData();
            }).show();
    }
    private void confirmResetData(){
        privacyDialog().setTitle(tr("Reset Clenova data"))
            .setMessage(tr("Reset preferences, protection exclusions and activity history? Personal files, Android permissions and previously exported copies will not be removed."))
            .setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Reset"),(d,w)->resetClenovaData()).show();
    }
    private void resetClenovaData(){
        if(dupTrashPending||verifyingCleanup||unusedUninstallPending||downloadsBusy||downloadsPicking||requestingScan||agentPermissionPending){folderToast("Finish the current operation before resetting.");return;}
        dismissAgentApproval();dismissDuplicateSheet();dismissHomePlanSheet();clearFluid();clearHomePhotoPlan();scanResult=null;agentVerifiedSuccess=false;pendingAutopilotReview=null;
        if(runningScan!=null){runningScan.cancel();runningScan=null;}if(downloadsSignal!=null){downloadsSignal.cancel();downloadsSignal=null;}downloadsGeneration++;if(unusedSignal!=null){unusedSignal.cancel();unusedSignal=null;}unusedGeneration++;
        downloadItems.clear();downloadSelected.clear();downloadKeep.clear();unusedSelected.clear();unusedKeep.clear();unusedResult=null;realDupSelected.clear();realSimilarSelected.clear();realVideoSelected.clear();shotSelected.clear();duplicateSessionKeep.clear();nextThumbGeneration();dupCache.evictAll();
        cancelOverview();deviceOverview=null;agentSessionHandler.removeCallbacks(agentExpiry);cancelAgentDeviceJob();cancelAgentScanJob();clearAgentRecovery();clearAgentPermission();agentDraft="";cancelRelayRequest();agentCloudBusy=false;boolean ok=LocalAppData.reset(this);agentChats=new AgentChatStore(this);activeChat=null;agentLiveResult=null;agentResultChat="";relayEndpoint="";relayToken="";agentGeneration++;
        completionVisible=false;historyDetailId=null;historyScroll=null;historyScrollY=0;historyFilter=0;
        prefs=new AppPreferences(this);protectedFolders=new ProtectedFolders(this);protectedFiles=new ProtectedFiles(this);history=new ActivityHistory(this);
        applyPalette();openPrivacyData();folderToast(ok?"Clenova data reset":"Some app data could not be reset");
    }

    private void openAppPermissions(){
        permissionsVisible=true;settingsVisible=true;setContentView(appPermissionsScreen());
    }
    private LinearLayout appPermissionsScreen(){
        LinearLayout root=column();root.setBackgroundColor(BG);root.setPadding(dp(UiKit.gutter(this)),v(12),dp(UiKit.gutter(this)),v(12));
        add(root,pageHeader("App permissions",tr("Back to Settings"),this::openSettings,null,null,null),-1,-2);
        ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body=column();body.setPadding(0,v(18),0,v(12));
        scroll.addView(body,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        LinearLayout hero=column();hero.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,20));
        mark.addView(new Glyph(this,"shield",BLUE),new FrameLayout.LayoutParams(dp(35),dp(35),Gravity.CENTER));
        add(hero,mark,dp(68),dp(68));space(hero,13);
        add(hero,centered("You're in control.",25,INK,700),-1,-2);space(hero,7);
        add(hero,centered("Manage what Clenova can access.",14,GRAY,400),-1,-2);
        add(body,hero,-1,-2);space(body,22);
        add(body,txt("Device access",14,GRAY,500),-1,-2);space(body,9);
        LinearLayout access=card();pad(access,13,4);
        DevicePermissions.Snapshot snapshot=devicePermissions.snapshot();
        add(access,permissionRow("images","Photos & videos","Access for photo and video cleaning",snapshot.media,this::openAndroidAppSettings),-1,-2);
        thinRule(access);
        add(access,permissionRow("folder","Files & storage","Select files and folders using Android",snapshot.storage,this::openStoragePermissionInfo),-1,-2);
        thinRule(access);
        add(access,permissionRow("apps","Usage access","Optional access for Unused apps",UnusedAppScan.allowed(this)?"Allowed":"Not allowed",this::openUsageSettings),-1,-2);
        thinRule(access);
        add(access,permissionRow("bell","Notifications","Agent updates and reminders",snapshot.notifications,this::manageNotificationAccess),-1,-2);
        thinRule(access);
        add(access,permissionRow("users","Contacts","Requested when using Contacts Cleaner",snapshot.contacts,this::openAndroidAppSettings),-1,-2);
        add(body,access,-1,-2);space(body,22);
        add(body,txt("Agent access",14,GRAY,500),-1,-2);space(body,9);
        LinearLayout agent=card();pad(agent,13,4);
        add(agent,permissionRow("activity","Background activity","Manage background restrictions",snapshot.background,this::openBackgroundInfo),-1,-2);
        add(body,agent,-1,-2);space(body,19);
        LinearLayout privacy=row();privacy.setBackground(round(PALE,16));pad(privacy,14,14);
        add(privacy,new Glyph(this,"lock",BLUE),dp(24),dp(24));gap(privacy,12);
        LinearLayout copy=column();add(copy,txt("Your privacy comes first.",15,INK,600),-1,-2);space(copy,6);
        add(copy,txt("Access never means permission to delete. Every cleanup requires your approval.",12,GRAY,400),-1,-2);
        weight(privacy,copy);add(body,privacy,-1,-2);space(body,16);
        add(body,centered(AutopilotScheduler.status(this,prefs),12,GRAY,400),-1,-2);space(body,5);
        add(body,centered("Background checks are read-only. Automatic deletion is never enabled.",11,GRAY,400),-1,-2);
        space(root,6);
        LinearLayout button=row();button.setGravity(Gravity.CENTER);
        add(button,new Glyph(this,"settings",Color.WHITE),dp(20),dp(20));gap(button,8);
        add(button,txt("Open Android settings",15,Color.WHITE,600),-2,-2);
        tap(button,BLUE,27,this::openAndroidAppSettings);add(root,button,-1,dp(52));
        return root;
    }
    private LinearLayout permissionRow(String icon,String name,String description,String status,Runnable action){
        LinearLayout line=row();line.setMinimumHeight(dp(66));line.setPadding(0,dp(10),0,dp(10));
        add(line,new Glyph(this,icon,BLUE),dp(23),dp(23));gap(line,10);
        LinearLayout copy=column();add(copy,txt(name,15,INK,600),-1,-2);space(copy,5);
        add(copy,txt(description,12,GRAY,400),-1,-2);weight(line,copy);gap(line,8);
        int tint=status.equals("Allowed")||status.equals("Not restricted")?GREEN:status.equals("Not allowed")||status.equals("Limited")||status.equals("Restricted")?BLUE:GRAY;
        TextView label=txt(status,11,tint,600);label.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);label.setMaxWidth(dp(92));
        add(line,label,-2,-2);gap(line,5);
        add(line,new Glyph(this,"chevron",GRAY),dp(13),dp(13));
        line.setContentDescription(tr(name)+", "+tr(status));tap(line,WHITE,10,action);
        return line;
    }
    private void openAndroidAppSettings(){
        android.content.Intent intent=new android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            android.net.Uri.fromParts("package",getPackageName(),null));
        try{startActivity(intent);}catch(android.content.ActivityNotFoundException e){folderToast("Android settings unavailable");}
    }
    private void openNotificationSettings(){
        android.content.Intent intent=new android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS);
        intent.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName());
        try{startActivity(intent);}catch(android.content.ActivityNotFoundException e){openAndroidAppSettings();}
    }
    private void manageNotificationAccess(){
        if(android.os.Build.VERSION.SDK_INT>=33&&!devicePermissions.granted(android.Manifest.permission.POST_NOTIFICATIONS)){
            android.content.SharedPreferences flags=getSharedPreferences("clenova_permission_requests",MODE_PRIVATE);
            boolean asked=flags.getBoolean("notifications_requested",false);
            if(!asked||shouldShowRequestPermissionRationale(android.Manifest.permission.POST_NOTIFICATIONS)){
                flags.edit().putBoolean("notifications_requested",true).apply();
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},REQUEST_NOTIFICATION_ACCESS);return;
            }
        }
        openNotificationSettings();
    }
    private void openStoragePermissionInfo(){
        new AlertDialog.Builder(this,dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert)
            .setTitle(tr("Files & storage"))
            .setMessage(tr("Clenova uses the Android picker for files and folders you choose. It does not request all-files access."))
            .setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Open Android settings"),(d,w)->openAndroidAppSettings()).show();
    }
    private void openBackgroundInfo(){
        new AlertDialog.Builder(this,dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert)
            .setTitle(tr("Background activity"))
            .setMessage(tr("Android controls background restrictions. When enabled, Autopilot checks accessible media while charging, subject to Android scheduling and media access. It never removes files.")+"\n\n"+tr(AutopilotScheduler.status(this,prefs)))
            .setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Open Android settings"),(d,w)->openAndroidAppSettings()).show();
    }

    private void recordHistory(String id,String category,String title,String detail,double mb,int count,boolean preview){
        if(!history.add(id,category,title,detail,mb,count,preview))folderToast("Could not save activity");
    }
    private void openHistory(){
        historyDetailId=null;settingsVisible=true;historyVisible=true;setContentView(historyScreen());
        if(historyScroll!=null){final ScrollView scroll=historyScroll;scroll.post(()->scroll.scrollTo(0,historyScrollY));}
    }
    private static final String[] HISTORY_FILTERS={"All","Agent","Cleaning","Tools"};
    private LinearLayout historyScreen(){
        LinearLayout root=column();root.setBackgroundColor(BG);root.setPadding(dp(UiKit.gutter(this)),v(8),dp(UiKit.gutter(this)),v(8));
        add(root,pageHeader("Activity history",tr(agentShortcut&&agentVisible?"Back to Agent":"Back to Settings"),this::openSettings,null,null,null),-1,-2);
        ScrollView scroll=new ScrollView(this);historyScroll=scroll;scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body=column();body.setPadding(0,v(8),0,v(12));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        java.util.List<ActivityHistory.Entry> all=history.entries();
        long items=0,events=0,cleanups=0;
        for(ActivityHistory.Entry e:all){if(e.preview)continue;events++;if(HistoryPresentation.verifiedTrash(e.category,e.title,e.count)){items+=e.count;cleanups++;}}
        LinearLayout stats=column();stats.setBackground(round(WHITE,20));stats.setPadding(dp(16),dp(16),dp(16),dp(14));
        add(stats,txt("Your phone, better managed.",13,GRAY,500),-1,-2);space(stats,14);
        LinearLayout metrics=row(),left=column(),right=column();
        add(left,txt(Long.toString(items),32,INK,700),-1,-2);space(left,3);add(left,txt("Items moved to Trash",12,GRAY,400),-1,-2);weight(metrics,left);
        View rule=new View(this);rule.setBackgroundColor(UiPolish.palette(dark).divider);add(metrics,rule,dp(1),dp(48));gap(metrics,16);
        add(right,txt(Long.toString(events),32,BLUE,700),-1,-2);space(right,3);add(right,txt("Activities",12,GRAY,400),-1,-2);weight(metrics,right);add(stats,metrics,-1,-2);
        space(stats,14);
        FrameLayout track=new FrameLayout(this);track.setBackground(round(PALE,4));track.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        final float share=HistoryPresentation.cleanupShare(cleanups,events);
        if(share>0){View fill=new View(this);fill.setBackground(round(BLUE,4));track.addView(fill,new FrameLayout.LayoutParams(0,-1));track.addOnLayoutChangeListener((view,l,t,r,b,ol,ot,or,ob)->{int width=Math.round((r-l)*share);android.view.ViewGroup.LayoutParams lp=fill.getLayoutParams();if(lp.width!=width){lp.width=width;fill.setLayoutParams(lp);}});}
        add(stats,track,-1,dp(5));space(stats,6);add(stats,txt("Verified Trash actions · Share of recorded activities",10,GRAY,400),-1,-2);
        add(body,stats,-1,-2);space(body,14);
        if(historyFilter<0||historyFilter>=HISTORY_FILTERS.length)historyFilter=0;
        android.widget.HorizontalScrollView filterScroll=new android.widget.HorizontalScrollView(this);filterScroll.setHorizontalScrollBarEnabled(false);filterScroll.setFillViewport(true);
        LinearLayout filters=row();
        for(int i=0;i<HISTORY_FILTERS.length;i++){final int index=i;boolean selected=i==historyFilter;TextView chip=centered(HISTORY_FILTERS[i],12,selected?Color.WHITE:INK,600);
            chip.setPadding(dp(14),0,dp(14),0);chip.setMinHeight(dp(48));chip.setContentDescription(tr(HISTORY_FILTERS[i]));chip.setSelected(selected);
            tap(chip,selected?UiPolish.CTA_BLUE:WHITE,24,()->{historyFilter=index;historyScrollY=0;openHistory();});markNavigationRole(chip);
            filters.addView(chip,new LinearLayout.LayoutParams(-2,dp(48),1f));if(i<3)gap(filters,6);
        }
        filterScroll.addView(filters,new android.widget.HorizontalScrollView.LayoutParams(-2,-2));add(body,filterScroll,-1,-2);space(body,16);
        java.time.LocalDate today=java.time.LocalDate.now(),previous=null;
        java.time.format.DateTimeFormatter dateFormat=java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM).withLocale(java.util.Locale.forLanguageTag(prefs.language()));
        boolean any=false;
        for(ActivityHistory.Entry entry:all){
            if(entry.preview||!HistoryPresentation.matches(historyFilter,entry.category))continue;
            any=true;java.time.LocalDate date=java.time.Instant.ofEpochMilli(entry.timestamp).atZone(java.time.ZoneId.systemDefault()).toLocalDate();
            if(!date.equals(previous)){if(previous!=null)space(body,10);
                add(body,txt(date.equals(today)?"TODAY":date.equals(today.minusDays(1))?"YESTERDAY":date.format(dateFormat),12,GRAY,600),-1,-2);space(body,8);previous=date;}
            add(body,historyRow(entry),-1,-2);space(body,8);
        }
        if(!any){LinearLayout empty=card();empty.setGravity(Gravity.CENTER_HORIZONTAL);pad(empty,12,24);
            add(empty,new Glyph(this,"history",GRAY),dp(34),dp(34));space(empty,12);
            add(empty,centered("No activity yet",16,INK,600),-1,-2);space(empty,6);
            add(empty,centered(historyFilter==0?"Your actions will appear here.":"No activity for this filter.",13,GRAY,400),-1,-2);add(body,empty,-1,-2);}
        space(body,10);add(body,centered("Your activity stays on your device.",11,GRAY,400),-1,-2);
        android.content.SharedPreferences journal=getSharedPreferences("clenova_activity_history",MODE_PRIVATE);
        android.content.SharedPreferences.OnSharedPreferenceChangeListener listener=(sp,key)->{
            if("events".equals(key))root.post(()->{if(root.isAttachedToWindow()&&historyVisible&&historyDetailId==null){historyScrollY=scroll.getScrollY();openHistory();}});
        };
        root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View view){journal.registerOnSharedPreferenceChangeListener(listener);}
            public void onViewDetachedFromWindow(View view){journal.unregisterOnSharedPreferenceChangeListener(listener);}
        });
        return root;
    }
    private String historyIcon(ActivityHistory.Entry entry){
        String category=entry.category,title=entry.title.toLowerCase(java.util.Locale.ROOT);
        if(category.equals("autopilot"))return "bolt";
        if(category.equals("scan")||category.equals("agent_scan"))return "scan";
        if(category.equals("photo_compression"))return "images";
        if(category.equals("compression"))return "video";
        if(category.equals("app_manager"))return "apps";
        if(category.equals("contacts"))return "users";
        if(category.equals("cleanup")||category.equals("document_cleanup")){
            if(title.contains("duplicate"))return "copy";if(title.contains("video"))return "video";
            if(title.contains("photo")||title.contains("similar")||title.contains("screenshot"))return "images";
            if(title.contains("document")||title.contains("file"))return "folder";return "trash";
        }
        return "shield";
    }
    private LinearLayout historyRow(ActivityHistory.Entry entry){
        LinearLayout line=row();line.setMinimumHeight(dp(64));line.setPadding(dp(10),dp(10),dp(10),dp(10));
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,12));
        mark.addView(new Glyph(this,historyIcon(entry),BLUE),new FrameLayout.LayoutParams(dp(22),dp(22),Gravity.CENTER));add(line,mark,dp(40),dp(40));gap(line,10);
        LinearLayout details=column(),top=row();TextView title=txt(entry.title,13,INK,600);weight(top,title);gap(top,6);
        String time=android.text.format.DateFormat.getTimeFormat(this).format(new java.util.Date(entry.timestamp));
        add(top,txt(time,10,GRAY,400),-2,-2);add(details,top,-1,-2);space(details,4);
        TextView sub=txt(HistoryPresentation.summary(entry.category,entry.title,entry.detail,entry.count),11,GRAY,400);sub.setMaxLines(2);sub.setEllipsize(android.text.TextUtils.TruncateAt.END);add(details,sub,-1,-2);
        weight(line,details);gap(line,6);add(line,new Glyph(this,"chevron",GRAY),dp(14),dp(14));
        tap(line,WHITE,15,()->{historyScrollY=historyScroll==null?0:historyScroll.getScrollY();openHistoryDetails(entry.id);});
        line.setContentDescription(tr(entry.title)+", "+time);markNavigationRole(line);return line;
    }
    private void openHistoryDetails(String id){
        ActivityHistory.Entry entry=history.find(id);
        if(entry==null||entry.preview){folderToast("Activity unavailable");openHistory();return;}
        settingsVisible=true;historyVisible=true;historyDetailId=id;historyScroll=null;setContentView(historyDetailsScreen(entry));
    }
    private LinearLayout historyDetailsScreen(ActivityHistory.Entry entry){
        LinearLayout root=column();root.setBackgroundColor(BG);root.setPadding(dp(UiKit.gutter(this)),v(8),dp(UiKit.gutter(this)),v(8));
        add(root,pageHeader("Activity details",tr("Activity history"),this::openHistory,null,null,null),-1,-2);
        ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body=column();body.setPadding(0,v(18),0,v(12));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        LinearLayout hero=column();hero.setGravity(Gravity.CENTER_HORIZONTAL);FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,22));
        mark.addView(new Glyph(this,historyIcon(entry),BLUE),new FrameLayout.LayoutParams(dp(34),dp(34),Gravity.CENTER));add(hero,mark,dp(72),dp(72));space(hero,12);
        add(hero,centered(entry.title,23,INK,700),-1,-2);space(hero,6);java.util.Date date=new java.util.Date(entry.timestamp);
        add(hero,centered(android.text.format.DateFormat.getMediumDateFormat(this).format(date)+" · "+android.text.format.DateFormat.getTimeFormat(this).format(date),12,GRAY,400),-1,-2);add(body,hero,-1,-2);space(body,20);
        LinearLayout result=card();add(result,txt("Recorded outcome",12,GRAY,500),-1,-2);space(result,8);
        String metric=HistoryPresentation.metric(entry.category,entry.title,entry.count);
        if(!metric.isEmpty()){add(result,txt(Integer.toString(entry.count),34,INK,700),-1,-2);space(result,4);add(result,txt(metric,13,GRAY,500),-1,-2);space(result,12);}
        TextView detail=txt(entry.detail,14,INK,400);detail.setTextIsSelectable(true);add(result,detail,-1,-2);add(body,result,-1,-2);space(body,14);
        LinearLayout note=row();note.setBackground(round(WHITE,16));note.setPadding(dp(13),dp(12),dp(13),dp(12));add(note,new Glyph(this,"shield",BLUE),dp(22),dp(22));gap(note,10);
        weight(note,txt(HistoryPresentation.note(entry.category,entry.title,entry.count),12,GRAY,400));add(body,note,-1,-2);space(body,18);
        add(body,centered("Your data. Your decisions.",12,GRAY,400),-1,-2);return root;
    }

    private void openProtection(){
        filesVisible=false;foldersVisible=false;settingsVisible=true;agentPrefsVisible=false;protectionVisible=true;setContentView(protectionScreen());
    }
    private LinearLayout protectionScreen(){
        LinearLayout root=column();root.setBackgroundColor(BG);root.setPadding(dp(UiKit.gutter(this)),v(12),dp(UiKit.gutter(this)),v(12));
        add(root,pageHeader("Cleanup protection",tr("Back to Settings"),this::openSettings,null,null,null),-1,-2);
        ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body=column();body.setPadding(0,v(18),0,v(12));
        scroll.addView(body,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        LinearLayout hero=column();hero.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,20));
        mark.addView(new Glyph(this,"shield",BLUE),new FrameLayout.LayoutParams(dp(35),dp(35),Gravity.CENTER));
        add(hero,mark,dp(68),dp(68));space(hero,13);
        add(hero,centered("Keep what matters.",25,INK,700),-1,-2);space(hero,7);
        add(hero,centered("Choose what your Agent should never remove.",14,GRAY,400),-1,-2);
        add(body,hero,-1,-2);space(body,24);
        add(body,txt("Smart protection",14,GRAY,500),-1,-2);space(body,9);
        LinearLayout smart=card();pad(smart,13,4);
        String[] names={"Favorite photos","Recent files","Important documents","Best shots"};
        String[] icons={"heart","clock","document","images"};
        for(int i=0;i<names.length;i++){
            final int index=i;
            add(smart,agentToggle(icons[i],names[i],null,prefs.protection(i),value->{boolean before=prefs.protection(index);prefs.setProtection(index,value);if(before!=prefs.protection(index))recordHistory(null,"protection",value?"Smart protection enabled":"Smart protection disabled",names[index],0,0,false);}),-1,-2);
            if(i<names.length-1)thinRule(smart);
        }
        add(body,smart,-1,-2);space(body,22);
        add(body,txt("Personal protection",14,GRAY,500),-1,-2);space(body,9);
        LinearLayout personal=card();pad(personal,13,5);
        add(personal,protectionLink("folder_lock","Protected folders","Exclude from cleanup"),-1,-2);
        thinRule(personal);
        add(personal,protectionLink("file_lock","Protected files","Always keep selected files"),-1,-2);
        add(body,personal,-1,-2);space(body,20);
        LinearLayout safety=row();safety.setGravity(Gravity.CENTER);
        add(safety,new Glyph(this,"lock",GREEN),dp(17),dp(17));gap(safety,7);
        add(safety,txt("Your approval is always required.",12,GRAY,400),-2,-2);add(body,safety,-1,-2);
        space(body,10);
        add(body,centered("Protection preferences are used by supported cleanup reviews.",11,GRAY,400),-1,-2);
        return root;
    }
    private LinearLayout protectionLink(String icon,String name,String description){
        LinearLayout line=row();line.setMinimumHeight(dp(62));line.setPadding(0,dp(10),0,dp(10));
        add(line,new Glyph(this,icon,BLUE),dp(24),dp(24));gap(line,12);
        LinearLayout labels=column();add(labels,txt(name,15,INK,600),-1,-2);space(labels,5);
        add(labels,txt(description,12,GRAY,400),-1,-2);weight(line,labels);gap(line,8);
        add(line,new Glyph(this,"chevron",GRAY),dp(14),dp(14));
        if(name.equals("Protected folders"))tap(line,WHITE,8,this::openProtectedFolders);
        else if(name.equals("Protected files"))tap(line,WHITE,8,this::openProtectedFiles);
        line.setContentDescription(tr(name)+", "+tr(description));
        return line;
    }

    private void openProtectedFolders(){
        filesVisible=false;settingsVisible=true;agentPrefsVisible=false;protectionVisible=true;foldersVisible=true;
        setContentView(protectedFoldersScreen());
    }
    private LinearLayout protectedFoldersScreen(){
        LinearLayout root=column();root.setBackgroundColor(BG);root.setPadding(dp(UiKit.gutter(this)),v(12),dp(UiKit.gutter(this)),v(12));
        add(root,pageHeader("Protected folders",tr("Cleanup protection"),this::openProtection,"plus",tr("Add folder"),this::pickProtectedFolder),-1,-2);
        ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body=column();body.setPadding(0,v(18),0,v(12));
        scroll.addView(body,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        LinearLayout hero=column();hero.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,20));
        mark.addView(new Glyph(this,"folder_lock",BLUE),new FrameLayout.LayoutParams(dp(35),dp(35),Gravity.CENTER));
        add(hero,mark,dp(68),dp(68));space(hero,13);
        add(hero,centered("Off limits.",25,INK,700),-1,-2);space(hero,7);
        add(hero,centered("Exclude these folders and their subfolders from future cleanup.",14,GRAY,400),-1,-2);
        add(body,hero,-1,-2);space(body,24);
        java.util.List<ProtectedFolders.Entry> entries=protectedFolders.entries();
        LinearLayout section=row();weight(section,txt("Protected folders",14,GRAY,500));
        add(section,txt(Integer.toString(entries.size()),13,GRAY,500),-2,-2);add(body,section,-1,-2);space(body,10);
        LinearLayout list=card();pad(list,13,6);
        if(entries.isEmpty()){
            LinearLayout empty=column();empty.setGravity(Gravity.CENTER_HORIZONTAL);pad(empty,8,24);
            add(empty,new Glyph(this,"folder",GRAY),dp(35),dp(35));space(empty,12);
            add(empty,centered("No protected folders yet",16,INK,600),-1,-2);space(empty,6);
            add(empty,centered("Add a folder you want to keep.",13,GRAY,400),-1,-2);add(list,empty,-1,-2);
        }else for(int i=0;i<entries.size();i++){
            ProtectedFolders.Entry entry=entries.get(i);LinearLayout line=row();line.setPadding(0,dp(10),0,dp(10));
            FrameLayout icon=new FrameLayout(this);icon.setBackground(round(PALE,12));
            icon.addView(new Glyph(this,"folder",BLUE),new FrameLayout.LayoutParams(dp(25),dp(25),Gravity.CENTER));
            add(line,icon,dp(44),dp(44));gap(line,10);
            LinearLayout details=column();TextView name=txt(entry.name,15,INK,600);name.setText(entry.name);
            name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);add(details,name,-1,-2);space(details,5);
            TextView path=txt("",12,GRAY,400);path.setText(entry.location);path.setMaxLines(2);path.setEllipsize(android.text.TextUtils.TruncateAt.END);
            add(details,path,-1,-2);weight(line,details);gap(line,6);
            add(line,new Glyph(this,"shield",GREEN),dp(20),dp(20));
            FrameLayout more=new FrameLayout(this);more.addView(new Glyph(this,"more",GRAY),new FrameLayout.LayoutParams(dp(20),dp(20),Gravity.CENTER));
            more.setContentDescription(tr("Folder options")+", "+entry.name);tap(more,WHITE,20,()->showFolderMenu(more,entry));
            add(line,more,dp(48),dp(48));add(list,line,-1,-2);
            if(i<entries.size()-1)thinRule(list);
        }
        add(body,list,-1,-2);space(body,19);
        LinearLayout addButton=row();addButton.setGravity(Gravity.CENTER);
        add(addButton,new Glyph(this,"plus",Color.WHITE),dp(21),dp(21));gap(addButton,8);
        add(addButton,txt("Add folder",16,Color.WHITE,600),-2,-2);
        tap(addButton,BLUE,27,this::pickProtectedFolder);add(body,addButton,-1,dp(52));space(body,17);
        add(body,centered("Subfolders are included in each exclusion.",12,GRAY,400),-1,-2);space(body,8);
        add(body,centered("Saved exclusions apply to supported cleanup reviews.",11,GRAY,400),-1,-2);
        return root;
    }
    private void openProtectedFiles(){
        foldersVisible=false;settingsVisible=true;agentPrefsVisible=false;protectionVisible=true;filesVisible=true;
        setContentView(protectedFilesScreen());
    }
    private LinearLayout protectedFilesScreen(){
        LinearLayout root=column();root.setBackgroundColor(BG);root.setPadding(dp(UiKit.gutter(this)),v(12),dp(UiKit.gutter(this)),v(12));
        add(root,pageHeader("Protected files",tr("Cleanup protection"),this::openProtection,"plus",tr("Add files"),this::pickProtectedFiles),-1,-2);
        ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body=column();body.setPadding(0,v(18),0,v(12));
        scroll.addView(body,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        LinearLayout hero=column();hero.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,20));
        mark.addView(new Glyph(this,"file_lock",BLUE),new FrameLayout.LayoutParams(dp(35),dp(35),Gravity.CENTER));
        add(hero,mark,dp(68),dp(68));space(hero,13);
        add(hero,centered("Too important to lose.",25,INK,700),-1,-2);space(hero,7);
        add(hero,centered("Keep your important files out of cleanup.",14,GRAY,400),-1,-2);
        add(body,hero,-1,-2);space(body,24);
        java.util.List<ProtectedFiles.Entry> entries=protectedFiles.entries();
        LinearLayout section=row();weight(section,txt("Protected files",14,GRAY,500));
        add(section,txt(Integer.toString(entries.size()),13,GRAY,500),-2,-2);add(body,section,-1,-2);space(body,10);
        LinearLayout list=card();pad(list,13,6);
        if(entries.isEmpty()){
            LinearLayout empty=column();empty.setGravity(Gravity.CENTER_HORIZONTAL);pad(empty,8,24);
            add(empty,new Glyph(this,"document",GRAY),dp(35),dp(35));space(empty,12);
            add(empty,centered("No protected files yet",16,INK,600),-1,-2);space(empty,6);
            add(empty,centered("Add files you want to keep.",13,GRAY,400),-1,-2);add(list,empty,-1,-2);
        }else for(int i=0;i<entries.size();i++){
            ProtectedFiles.Entry entry=entries.get(i);LinearLayout line=row();line.setPadding(0,dp(10),0,dp(10));
            FrameLayout icon=new FrameLayout(this);icon.setBackground(round(PALE,12));
            icon.addView(new Glyph(this,entry.icon(),BLUE),new FrameLayout.LayoutParams(dp(25),dp(25),Gravity.CENTER));
            add(line,icon,dp(44),dp(44));gap(line,10);
            LinearLayout details=column();TextView name=txt(entry.name,15,INK,600);name.setText(entry.name);
            name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);add(details,name,-1,-2);space(details,5);
            TextView path=txt("",12,GRAY,400);path.setText(tr(entry.typeLabel())+(entry.size>=0?" · "+android.text.format.Formatter.formatShortFileSize(this,entry.size):""));path.setMaxLines(2);path.setEllipsize(android.text.TextUtils.TruncateAt.END);
            add(details,path,-1,-2);weight(line,details);gap(line,6);
            add(line,new Glyph(this,"shield",GREEN),dp(20),dp(20));
            FrameLayout more=new FrameLayout(this);more.addView(new Glyph(this,"more",GRAY),new FrameLayout.LayoutParams(dp(20),dp(20),Gravity.CENTER));
            more.setContentDescription(tr("File options")+", "+entry.name);tap(more,WHITE,20,()->showFileMenu(more,entry));
            add(line,more,dp(48),dp(48));add(list,line,-1,-2);
            if(i<entries.size()-1)thinRule(list);
        }
        add(body,list,-1,-2);space(body,19);
        LinearLayout addButton=row();addButton.setGravity(Gravity.CENTER);
        add(addButton,new Glyph(this,"plus",Color.WHITE),dp(21),dp(21));gap(addButton,8);
        add(addButton,txt("Add files",16,Color.WHITE,600),-2,-2);
        tap(addButton,BLUE,27,this::pickProtectedFiles);add(body,addButton,-1,dp(52));space(body,17);
        add(body,centered("Excluded from supported cleanup reviews.",12,GRAY,400),-1,-2);space(body,8);
        add(body,centered("Saved exclusions apply to supported cleanup reviews.",11,GRAY,400),-1,-2);
        return root;
    }
    private void pickProtectedFiles(){
        android.content.Intent intent=new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(android.content.Intent.EXTRA_ALLOW_MULTIPLE,true);
        intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try{startActivityForResult(intent,PICK_PROTECTED_FILES);}
        catch(android.content.ActivityNotFoundException e){folderToast("File picker unavailable");}
    }
    private void handleProtectedFiles(android.content.Intent data){
        java.util.LinkedHashSet<android.net.Uri> uris=new java.util.LinkedHashSet<>();
        if(data.getData()!=null)uris.add(data.getData());
        android.content.ClipData clip=data.getClipData();
        if(clip!=null)for(int i=0;i<clip.getItemCount();i++){
            android.net.Uri uri=clip.getItemAt(i).getUri();if(uri!=null)uris.add(uri);
        }
        if(uris.isEmpty())return;
        int added=0,failed=0;
        java.util.Set<String> existing=new java.util.HashSet<>();for(ProtectedFiles.Entry e:protectedFiles.entries())existing.add(e.key);
        for(android.net.Uri uri:uris){
            try{if(protectedFiles.add(uri))added++;}catch(RuntimeException e){failed++;}
        }
        if(added>0)for(ProtectedFiles.Entry e:protectedFiles.entries())if(!existing.contains(e.key))recordHistory(null,"protection","File protection added",e.name,0,0,false);
        folderToast(failed>0?"Some files could not be saved":added>0?"Files added":"Files already protected");
        if(agentSettingsVisible&&agentSmartSheet!=null&&agentSheetKind==2)refreshAgentSheet();else openProtectedFiles();
    }
    private void showFileMenu(View anchor,ProtectedFiles.Entry entry){
        if(preferencePopup!=null)preferencePopup.dismiss();
        LinearLayout menu=column();menu.setPadding(dp(7),dp(6),dp(7),dp(6));
        android.widget.PopupWindow popup=new android.widget.PopupWindow(menu,Math.min(dp(225),getResources().getDisplayMetrics().widthPixels-dp(32)),-2,true);
        preferencePopup=popup;popup.setBackgroundDrawable(round(WHITE,16));popup.setElevation(dp(10));popup.setOutsideTouchable(true);
        popup.setOnDismissListener(()->{if(preferencePopup==popup)preferencePopup=null;});
        TextView remove=txt("Remove protection",14,0xffe05252,600);remove.setGravity(Gravity.CENTER_VERTICAL);pad(remove,12,8);
        tap(remove,WHITE,10,()->{popup.dismiss();
            new AlertDialog.Builder(this,dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert)
                .setTitle(tr("Remove protection")).setMessage(tr("This removes the exclusion, not the file."))
                .setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Remove"),(d,w)->{
                    if(!protectedFiles.remove(entry.key))folderToast("Could not update protection");
                    else recordHistory(null,"protection","File protection removed",entry.name,0,0,false);
                    openProtectedFiles();
                }).show();
        });
        add(menu,remove,-1,dp(46));popup.showAsDropDown(anchor,0,-anchor.getHeight(),Gravity.END);
    }

    private void pickProtectedFolder(){
        android.content.Intent intent=new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION|android.content.Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|android.content.Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
        try{startActivityForResult(intent,PICK_PROTECTED_FOLDER);}
        catch(android.content.ActivityNotFoundException e){folderToast("Folder picker unavailable");}
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,android.content.Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==REQUEST_AGENT_COMPRESS){
            String chat=agentCompressionChat;agentCompressionChat="";
            if(!expireAgentSession()&&activeChat!=null&&AgentIntelligence.sameNativeSession(chat,activeChat.id)){
                int count=resultCode==RESULT_OK&&data!=null?AgentActionReceipt.validCount(data.getIntExtra(AgentActionReceipt.SAVED_COPIES,0)):0;
                agentVerifiedSuccess=count>0;appendAgent(false,AgentActionReceipt.summary(count),-1);
                if(agentVisible)showAgent();
            }
            deviceOverview=null;return;
        }
        if(onboardingAccess!=null&&onboardingAccess.activityResult(requestCode,resultCode,data))return;
        if(handleToolPermission(requestCode))return;
        if(requestCode==REQUEST_APP_UNINSTALL){if(unusedUninstallPending&&!verifyingCleanup)finishUnusedUninstall(resultCode==RESULT_OK);return;}
        if(requestCode==PICK_LARGE_FOLDER){if(!downloadsPicking)return;downloadsPicking=false;if(!downloadsVisible||downloadsBusy)return;if(agentTaskOrigin&&!liveNativeAgentSession()){showAgent();return;}if(resultCode==RESULT_OK&&data!=null&&data.getData()!=null&&(largeFilesMode||clutterMode))loadLargeFolder(data.getData());else if(agentTaskOrigin&&downloadItems.isEmpty()){appendAgent(false,"Folder selection cancelled. Nothing was removed.",-1);showAgent();}else if(downloadsVisible)showDownloads();return;}
        if(requestCode==PICK_DOWNLOAD_FILES){if(!downloadsPicking)return;downloadsPicking=false;if(!downloadsVisible||downloadsBusy)return;if(agentTaskOrigin&&!liveNativeAgentSession()){showAgent();return;}if(resultCode==RESULT_OK&&data!=null)loadPickedDownloads(data);else if(agentTaskOrigin&&downloadItems.isEmpty()){appendAgent(false,"File selection cancelled. Nothing was removed.",-1);showAgent();}else if(downloadsVisible)showDownloads();return;}
        if(isTrashRequest(requestCode)){
            if(!dupTrashPending||verifyingCleanup||pendingTrashRequest!=requestCode)return;
            pendingTrashRequest=-1; // Consume exactly once, including cancellation.
            if(cleanupReceipt!=null&&receiptRequest(cleanupReceipt)!=requestCode){cleanupReceipt=null;finishMediaCleanup(false);return;}
        }
        if(requestCode==REQUEST_HOME_PLAN_TRASH){if(!dupTrashPending||verifyingCleanup)return;if(resultCode!=RESULT_OK){dupTrashPending=false;cleanupReceipt=null;clearHomeSafetyOverlay();if(homeFinalReview&&homePlanAccessValid())renderHomeFinalReview();else showHomePlan();folderToast("Cleanup cancelled");return;}clearHomePhotoPlan();finishMediaCleanup(true);return;}
        if(requestCode==REQUEST_DUP_TRASH&&dupTrashPending&&manualDuplicates&&resultCode!=RESULT_OK){dupTrashPending=false;cleanupReceipt=null;clearFluid();if(duplicateSheet!=null)duplicateSheet.setWorkspaceLocked(false);if(scanResult!=null&&ToolAccess.full(this,ToolAccess.PHOTOS))showRealDuplicates();else{scanResult=null;openRealDuplicates(false);}folderToast("Cleanup cancelled");return;}
        if(requestCode==REQUEST_SIMILAR_TRASH&&manualSimilar&&resultCode!=RESULT_OK){dupTrashPending=false;cleanupReceipt=null;clearFluid();if(duplicateSheet!=null)duplicateSheet.setWorkspaceLocked(false);if(scanResult!=null&&ToolAccess.full(this,ToolAccess.PHOTOS))showRealSimilar();else{scanResult=null;openRealSimilar(false);}folderToast("Cleanup cancelled");return;}
        if(requestCode==REQUEST_VIDEO_TRASH&&manualVideos&&resultCode!=RESULT_OK){dupTrashPending=false;cleanupReceipt=null;clearFluid();if(duplicateSheet!=null)duplicateSheet.setWorkspaceLocked(false);if(scanResult!=null&&ToolAccess.full(this,ToolAccess.VIDEOS))showRealVideos();else{scanResult=null;openRealVideos(false);}folderToast("Cleanup cancelled");return;}
        if(requestCode==REQUEST_SCREENSHOT_TRASH&&manualShots&&resultCode!=RESULT_OK){dupTrashPending=false;cleanupReceipt=null;clearFluid();if(duplicateSheet!=null)duplicateSheet.setWorkspaceLocked(false);if(scanResult!=null&&ToolAccess.full(this,ToolAccess.PHOTOS))showRealScreenshots();else{scanResult=null;openRealScreenshots(false);}folderToast("Cleanup cancelled");return;}
        if(requestCode==REQUEST_DUP_TRASH||requestCode==REQUEST_SIMILAR_TRASH||requestCode==REQUEST_VIDEO_TRASH||requestCode==REQUEST_SCREENSHOT_TRASH){if(dupTrashPending&&!verifyingCleanup)finishMediaCleanup(resultCode==RESULT_OK);return;}
        if(requestCode==EXPORT_ACTIVITY_HISTORY){if(resultCode==RESULT_OK&&data!=null&&data.getData()!=null)writeHistoryExport(data.getData());return;}
        if(requestCode==PICK_PROTECTED_FILES){sheetPickerPending=false;if(resultCode==RESULT_OK&&data!=null)handleProtectedFiles(data);return;}
        if(requestCode!=PICK_PROTECTED_FOLDER)return;sheetPickerPending=false;if(resultCode!=RESULT_OK||data==null||data.getData()==null)return;
        try{
            java.util.Set<String> existing=new java.util.HashSet<>();for(ProtectedFolders.Entry e:protectedFolders.entries())existing.add(e.uri);
            boolean added=protectedFolders.add(data.getData());
            if(added)for(ProtectedFolders.Entry e:protectedFolders.entries())if(!existing.contains(e.uri))recordHistory(null,"protection","Folder protection added",e.name,0,0,false);
            folderToast(added?"Folder added":"Folder already protected");
        }catch(RuntimeException e){folderToast("Could not save this folder");}
        if(agentSettingsVisible&&agentSmartSheet!=null&&agentSheetKind==2)refreshAgentSheet();else openProtectedFolders();
    }
    private void folderToast(String message){android.widget.Toast.makeText(this,tr(message),android.widget.Toast.LENGTH_SHORT).show();}
    private void showFolderMenu(View anchor,ProtectedFolders.Entry entry){
        if(preferencePopup!=null)preferencePopup.dismiss();
        LinearLayout menu=column();menu.setPadding(dp(7),dp(6),dp(7),dp(6));
        android.widget.PopupWindow popup=new android.widget.PopupWindow(menu,Math.min(dp(225),getResources().getDisplayMetrics().widthPixels-dp(32)),-2,true);
        preferencePopup=popup;popup.setBackgroundDrawable(round(WHITE,16));popup.setElevation(dp(10));popup.setOutsideTouchable(true);
        popup.setOnDismissListener(()->{if(preferencePopup==popup)preferencePopup=null;});
        TextView remove=txt("Remove protection",14,0xffe05252,600);remove.setGravity(Gravity.CENTER_VERTICAL);pad(remove,12,8);
        tap(remove,WHITE,10,()->{popup.dismiss();
            new AlertDialog.Builder(this,dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert)
                .setTitle(tr("Remove protection")).setMessage(tr("This removes the exclusion, not the folder or its files."))
                .setNegativeButton(tr("Cancel"),null).setPositiveButton(tr("Remove"),(d,w)->{
                    if(!protectedFolders.remove(entry.uri))folderToast("Could not update protection");
                    else recordHistory(null,"protection","Folder protection removed",entry.name,0,0,false);
                    openProtectedFolders();
                }).show();
        });
        add(menu,remove,-1,dp(46));popup.showAsDropDown(anchor,0,-anchor.getHeight(),Gravity.END);
    }

    private Runnable refreshAutopilotScreen;
    private void openHomeAutopilot(boolean expanded){
        if(autopilotSheet!=null||storageSheet!=null||homePlanSheet!=null||!(dashboardView instanceof HomeDashboard)||isFinishing()||isDestroyed())return;
        rememberHomeScroll();AgentSmartSheet sheet=new AgentSmartSheet(this,6,tr("Autopilot"),dark,navigationMotion(),expanded,tr("Expand sheet"),tr("Collapse sheet"),tr("Close sheet"));
        autopilotSheet=sheet;sheet.hideExpandControl();populateAutopilot(sheet.body());
        sheet.setOnDismissListener(d->{if(autopilotSheet==sheet){autopilotSheet=null;if(preferencePopup!=null)preferencePopup.dismiss();if(dashboardView instanceof HomeDashboard)((HomeDashboard)dashboardView).refresh();}});
        sheet.show();if(sheet.getWindow()!=null)UiKit.systemBars(sheet.getWindow(),WHITE,dark);
    }
    private LinearLayout agentPreferencesScreen(){
        LinearLayout root=column();root.setBackgroundColor(BG);root.setPadding(dp(UiKit.gutter(this)),v(8),dp(UiKit.gutter(this)),v(8));
        add(root,pageHeader("Autopilot",tr(agentShortcut&&agentVisible?"Back to Agent":agentPreferencesFromHome?"Back to Home":"Back to Settings"),this::leaveAgentPreferences,null,null,null),-1,-2);
        ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body=column();body.setPadding(0,v(4),0,v(12));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        populateAutopilot(body);return root;
    }
    /** Shared approved Autopilot presentation; scheduler remains the source of truth. */
    private void populateAutopilot(LinearLayout body){
        LinearLayout hero=column();hero.setBackground(round(BG,UiPolish.CARD_RADIUS));pad(hero,14,12);
        LinearLayout top=row();top.setMinimumHeight(dp(48));
        View dot=new View(this);dot.setBackground(round(GRAY,4));add(top,dot,dp(7),dp(7));gap(top,6);
        TextView mode=txt("",12,GRAY,600);mode.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);weight(top,mode);
        android.widget.Switch master=autopilotSwitch("Autopilot",prefs.autopilot());add(top,master,-2,dp(48));add(hero,top,-1,-2);
        LinearLayout center=column();center.setGravity(Gravity.CENTER_HORIZONTAL);
        boolean compactScreen=UiPolish.compactHeight(getResources().getConfiguration().screenHeightDp,getResources().getConfiguration().fontScale);
        LivingAgentOrb orb=new LivingAgentOrb(this,AgentOrbState.IDLE,true);orb.setAutopilotArmed(false);
        add(center,orb,dp(compactScreen?130:162),dp(compactScreen?108:136));
        add(center,centered("Always one step ahead.",22,INK,700),-1,-2);space(center,4);
        add(center,centered("Intelligent care, on your terms.",12,GRAY,400),-1,-2);add(hero,center,-1,-2);space(hero,12);thinRule(hero);space(hero,10);
        LinearLayout timing=row();timing.setGravity(Gravity.TOP);
        LinearLayout lastColumn=column(),nextColumn=column();add(lastColumn,centered("Last check",11,GRAY,400),-1,-2);space(lastColumn,4);
        TextView last=centered("",13,INK,600);add(lastColumn,last,-1,-2);weight(timing,lastColumn);gap(timing,12);
        add(nextColumn,centered("Next check",11,GRAY,400),-1,-2);space(nextColumn,4);
        TextView next=centered("",13,INK,600);add(nextColumn,next,-1,-2);weight(timing,nextColumn);add(hero,timing,-1,-2);
        TextView schedulerStatus=centered("",11,GRAY,400);space(hero,8);add(hero,schedulerStatus,-1,-2);TextView storageTrend=centered("",12,INK,500);space(hero,8);add(hero,storageTrend,-1,-2);add(body,hero,-1,-2);space(body,13);
        LinearLayout frequency=row();frequency.setMinimumHeight(dp(56));pad(frequency,0,5);
        FrameLayout frequencyIcon=new FrameLayout(this);frequencyIcon.setBackground(round(PALE,12));frequencyIcon.addView(new Glyph(this,"clock",BLUE),new FrameLayout.LayoutParams(dp(22),dp(22),Gravity.CENTER));add(frequency,frequencyIcon,dp(42),dp(42));gap(frequency,10);
        weight(frequency,txt("Check frequency",14,INK,600));gap(frequency,5);
        TextView current=txt(scanLabel(prefs.scanDays()),13,BLUE,600);add(frequency,current,-2,-2);gap(frequency,5);
        add(frequency,new Glyph(this,"chevron",GRAY),dp(13),dp(13));
        tap(frequency,WHITE,12,()->showScanFrequency(frequency,current));add(body,frequency,-1,-2);space(body,14);
        add(body,txt("Smart discovery",UiPolish.SECTION_SP,INK,700),-1,-2);space(body,5);
        String[] names={"Duplicate photos","Similar photos","Large videos"},icons={"copy","images","video"};
        android.widget.Switch[] toggles=new android.widget.Switch[3];boolean[] rendering={false};
        for(int i=0;i<3;i++){
            final int index=i;LinearLayout line=row();line.setMinimumHeight(dp(52));pad(line,2,2);
            add(line,new Glyph(this,icons[i],BLUE),dp(23),dp(23));gap(line,12);weight(line,txt(names[i],14,INK,600));gap(line,8);
            android.widget.Switch toggle=autopilotSwitch(names[i],prefs.discovery(i));toggles[i]=toggle;
            toggle.setOnCheckedChangeListener((button,checked)->{if(rendering[0])return;prefs.setDiscovery(index,checked);if(refreshAutopilotScreen!=null)refreshAutopilotScreen.run();});
            add(line,toggle,-2,dp(48));line.setOnClickListener(v->toggle.setChecked(!toggle.isChecked()));add(body,line,-1,-2);if(i<2)thinRule(body);
        }
        space(body,10);thinRule(body);space(body,10);LinearLayout safety=row();safety.setGravity(Gravity.CENTER);add(safety,new Glyph(this,"shield",GREEN),dp(17),dp(17));gap(safety,6);
        TextView assurance=txt("Nothing removed without your approval.",11,GRAY,500);weight(safety,assurance);add(body,safety,-1,-2);
        Runnable refresh=()->{
            boolean enabled=prefs.autopilot(),scheduled=AutopilotScheduler.scheduled(this);
            int allowed=AutopilotScheduler.eligible(this,prefs),wanted=AutopilotScheduler.requested(prefs);
            boolean armed=enabled&&scheduled&&allowed!=0&&wanted!=0;
            mode.setText(tr(!enabled?"Paused":wanted==0?"No categories selected":allowed==0?"Media access needed":armed?"Active":"Not scheduled"));mode.setTextColor(armed?GREEN:GRAY);dot.setBackground(round(armed?GREEN:GRAY,4));orb.setAutopilotArmed(armed);
            rendering[0]=true;try{master.setChecked(enabled);for(int i=0;i<3;i++)toggles[i].setChecked(prefs.discovery(i));}finally{rendering[0]=false;}
            AutopilotScheduler.Evidence evidence=AutopilotScheduler.evidence(this,prefs);
            last.setText(evidence!=null?java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(new java.util.Date(evidence.checked)):tr("Not yet checked"));
            next.setText(tr(!enabled?"Paused":armed?"When charging":"Not scheduled"));
            schedulerStatus.setText(tr(AutopilotScheduler.status(this,prefs)));
            String insight=AutopilotScheduler.storageSummary(this,prefs);storageTrend.setText(insight);storageTrend.setVisibility(insight.isEmpty()?View.GONE:View.VISIBLE);
            current.setText(tr(scanLabel(prefs.scanDays())));frequency.setContentDescription(tr("Check frequency")+", "+tr(scanLabel(prefs.scanDays())));
            if(dashboardView instanceof HomeDashboard)((HomeDashboard)dashboardView).refresh();
        };
        master.setOnCheckedChangeListener((button,checked)->{if(rendering[0])return;prefs.setAutopilot(checked);refresh.run();});
        android.content.SharedPreferences state=AutopilotScheduler.state(this);
        android.content.SharedPreferences.OnSharedPreferenceChangeListener listener=(store,key)->body.post(()->{if(body.isAttachedToWindow())refresh.run();});
        body.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View v){state.registerOnSharedPreferenceChangeListener(listener);refreshAutopilotScreen=refresh;refresh.run();}
            public void onViewDetachedFromWindow(View v){state.unregisterOnSharedPreferenceChangeListener(listener);if(refreshAutopilotScreen==refresh)refreshAutopilotScreen=null;}
        });
        refresh.run();
    }
    private android.widget.Switch autopilotSwitch(String name,boolean checked){
        android.widget.Switch toggle=new android.widget.Switch(this);toggle.setShowText(false);toggle.setChecked(checked);toggle.setContentDescription(tr(name));
        toggle.setThumbTintList(ColorStateList.valueOf(Color.WHITE));toggle.setTrackTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{BLUE,GRAY}));return toggle;
    }
    private TextView autopilotInfo(LinearLayout parent,String name){
        LinearLayout line=row();line.setMinimumHeight(dp(34));weight(line,txt(name,13,GRAY,400));gap(line,8);
        TextView value=txt("",13,INK,500);value.setMaxWidth(dp(180));value.setGravity(Gravity.END);add(line,value,-2,-2);add(parent,line,-1,-2);return value;
    }
    private LinearLayout agentToggle(String icon,String name,String subtitle,boolean initial,java.util.function.Consumer<Boolean> change){
        LinearLayout line=row();line.setMinimumHeight(dp(54));line.setPadding(0,dp(8),0,dp(8));
        add(line,new Glyph(this,icon,BLUE),dp(23),dp(23));gap(line,12);
        LinearLayout labels=column();add(labels,txt(name,15,INK,500),-1,-2);
        if(subtitle!=null){space(labels,4);add(labels,txt(subtitle,12,GRAY,400),-1,-2);}
        weight(line,labels);gap(line,8);
        android.widget.Switch toggle=new android.widget.Switch(this);
        toggle.setShowText(false);toggle.setChecked(initial);toggle.setContentDescription(tr(name));
        toggle.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
        toggle.setTrackTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{BLUE,GRAY}));
        toggle.setOnCheckedChangeListener((button,checked)->change.accept(checked));add(line,toggle,-2,dp(48));
        line.setOnClickListener(view->toggle.setChecked(!toggle.isChecked()));return line;
    }
    private String scanLabel(int days){return days==3?"Every 3 days":days==7?"Weekly":"Daily";}
    private void showScanFrequency(View anchor,TextView current){
        if(preferencePopup!=null)preferencePopup.dismiss();
        LinearLayout menu=column();menu.setPadding(dp(8),dp(6),dp(8),dp(6));menu.setBackground(round(WHITE,16));
        android.widget.PopupWindow popup=new android.widget.PopupWindow(menu,Math.min(dp(205),getResources().getDisplayMetrics().widthPixels-dp(32)),-2,true);
        preferencePopup=popup;popup.setBackgroundDrawable(round(WHITE,16));popup.setElevation(dp(10));popup.setOutsideTouchable(true);popup.setClippingEnabled(true);
        popup.setOnDismissListener(()->{if(preferencePopup==popup)preferencePopup=null;});
        for(int days:new int[]{1,3,7}){
            LinearLayout option=preferenceOption("clock",scanLabel(days),prefs.scanDays()==days);
            tap(option,WHITE,10,()->{prefs.setScanDays(days);current.setText(tr(scanLabel(prefs.scanDays())));anchor.setContentDescription(tr("Check frequency")+", "+tr(scanLabel(prefs.scanDays())));popup.dismiss();if(refreshAutopilotScreen!=null)refreshAutopilotScreen.run();});
            add(menu,option,-1,dp(46));
        }
        popup.showAsDropDown(anchor,0,-anchor.getHeight(),Gravity.END);
        animatePreferenceMenu(menu);
    }

    private void openStorage(){openStorage(false);}
    private void openStorage(boolean expanded){
        if(storageSheet!=null||autopilotSheet!=null||homePlanSheet!=null||!(dashboardView instanceof HomeDashboard)||isFinishing()||isDestroyed())return;
        rememberHomeScroll();storageVisible=true;
        AgentSmartSheet sheet=new AgentSmartSheet(this,5,tr("Device storage"),dark,navigationMotion(),expanded,tr("Expand sheet"),tr("Collapse sheet"),tr("Close sheet"));
        storageSheet=sheet;storageSheetContent=new StorageSheetContent(sheet.body());
        sheet.addHeaderAction("refresh",tr("Refresh storage"),this::refreshStorageDetails);
        sheet.setOnDismissListener(d->{if(storageSheet==sheet){storageSheet=null;storageSheetContent=null;storageVisible=false;}});
        storageSheetContent.refresh(overview());
        sheet.show();if(sheet.getWindow()!=null)UiKit.systemBars(sheet.getWindow(),WHITE,dark);
        if(deviceOverview==null)beginOverview(false);
    }
    private void refreshStorageDetails(){
        if(storageSheet==null||storageSheetContent==null)return;
        cancelOverview();overviewDirty=false;deviceOverview=null;beginOverview(false);
    }
    private void storageToReview(){
        if(storageSheet==null||requestingScan||runningScan!=null||agentBusy()||downloadsBusy||unusedUninstallPending||dupTrashPending||verifyingCleanup)return;
        storageSheet.dismiss();cancelOverview();showHomePlan();
    }
    /** A live presentation over Home; no second inventory or persisted file identities. */
    private final class StorageSheetContent {
        private final TextView available,capacity,status,checked;
        private final HomeStorageVisual ring,bar;
        private final TextView[] values=new TextView[3],notes=new TextView[3];
        private final android.widget.ProgressBar[] tracks=new android.widget.ProgressBar[3];
        StorageSheetContent(LinearLayout body){
            final int soft=0xffe8efff;
            LinearLayout hero=column();hero.setBackground(round(UiPolish.CTA_BLUE,UiPolish.CARD_RADIUS));pad(hero,16,14);
            LinearLayout figures=row(),copy=column();add(copy,txt("Available space",13,soft,500),-1,-2);space(copy,5);
            available=txt("",32,Color.WHITE,700);available.setMaxLines(2);add(copy,available,-1,-2);space(copy,4);
            capacity=txt("",12,soft,400);add(copy,capacity,-1,-2);weight(figures,copy);gap(figures,8);
            ring=new HomeStorageVisual(MainActivity.this,true);
            int size=getResources().getConfiguration().screenWidthDp<350||getResources().getConfiguration().fontScale>=1.3f?76:98;
            add(figures,ring,dp(size),dp(size));add(hero,figures,-1,-2);space(hero,12);
            bar=new HomeStorageVisual(MainActivity.this,false);add(hero,bar,-1,dp(8));add(body,hero,-1,-2);space(body,16);
            add(body,txt("Storage breakdown",UiPolish.SECTION_SP,INK,700),-1,-2);space(body,7);
            String[] titles={"Photos","Videos","Apps & other"},icons={"images","video","folder"};
            int[] colors={BLUE,dark?0xff80cfff:0xff1688ce,dark?0xffbaaaff:0xff8065d8};
            int[] tints={PALE,dark?0xff18384a:0xffe5f6ff,dark?0xff302644:0xfff0ebff};
            for(int i=0;i<3;i++){
                LinearLayout line=row();line.setMinimumHeight(dp(62));pad(line,0,6);
                FrameLayout icon=new FrameLayout(MainActivity.this);icon.setBackground(round(tints[i],12));
                icon.addView(new Glyph(MainActivity.this,icons[i],colors[i]),new FrameLayout.LayoutParams(dp(23),dp(23),Gravity.CENTER));add(line,icon,dp(44),dp(44));gap(line,10);
                LinearLayout content=column(),heading=row();weight(heading,txt(titles[i],14,INK,600));gap(heading,6);
                values[i]=txt("",13,INK,700);values[i].setGravity(Gravity.END);add(heading,values[i],-2,-2);add(content,heading,-1,-2);space(content,5);
                tracks[i]=new android.widget.ProgressBar(MainActivity.this,null,android.R.attr.progressBarStyleHorizontal);tracks[i].setMax(HomePresentation.BAR_MAX);
                tracks[i].setProgressTintList(ColorStateList.valueOf(colors[i]));tracks[i].setProgressBackgroundTintList(ColorStateList.valueOf(UiPolish.palette(dark).divider));
                tracks[i].setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);add(content,tracks[i],-1,dp(5));
                notes[i]=txt("",11,GRAY,400);add(content,notes[i],-1,-2);weight(line,content);add(body,line,-1,-2);
            }
            status=txt("",11,GRAY,400);add(body,status,-1,-2);space(body,12);
            LinearLayout agent=row();agent.setBackground(round(BG,UiPolish.CARD_RADIUS));pad(agent,12,10);
            add(agent,new LivingAgentOrb(MainActivity.this,AgentOrbState.IDLE,true),dp(44),dp(44));gap(agent,9);
            LinearLayout help=column();add(help,txt("Need more space?",15,INK,600),-1,-2);space(help,3);add(help,txt("Let your Agent help.",12,GRAY,400),-1,-2);weight(agent,help);add(agent,new Glyph(MainActivity.this,"chevron",BLUE),dp(16),dp(16));add(body,agent,-1,-2);space(body,10);
            TextView action=homeAction(body,"Review cleanup plan",true,MainActivity.this::storageToReview);action.setContentDescription(tr("Review cleanup plan"));
            space(body,8);add(body,centered("Your data stays on your device.",11,GRAY,400),-1,-2);
            checked=centered("",11,GRAY,400);space(body,4);add(body,checked,-1,-2);
        }
        void refresh(DeviceOverview.Snapshot data){
            DeviceOverview.Snapshot capacityData=displayedCapacity(data);boolean known=capacityData.storageKnown(),breakdown=!overviewRefreshing&&data.breakdownKnown();
            available.setText(known?DeviceOverview.format(capacityData.free):tr(data.finished?"Unavailable":"Checking…"));
            capacity.setText(known?DeviceOverview.format(capacityData.total)+" "+tr("total storage"):"");
            ring.update(capacityData);bar.update(capacityData);
            values[0].setText(data.photos.available?data.photos.size():tr(data.finished?"Not available":"Checking…"));
            values[1].setText(data.videos.available?data.videos.size():tr(data.finished?"Not available":"Checking…"));
            values[2].setText(breakdown?DeviceOverview.format(data.other()):tr(data.finished?"Not available":"Checking…"));
            notes[0].setText(data.photos.available?(data.photos.partial?tr("Accessible items only"):""):tr(data.finished?"Access unavailable":""));
            notes[1].setText(data.videos.available?(data.videos.partial?tr("Accessible items only"):""):tr(data.finished?"Access unavailable":""));
            notes[2].setText(tr(breakdown?"Includes apps, system and unmeasured storage":"Complete media coverage needed for this estimate"));
            long[] amounts={data.photos.available?data.photos.bytes:-1,data.videos.available?data.videos.bytes:-1,breakdown?data.other():-1};
            for(int i=0;i<3;i++){
                int value=HomePresentation.share(data.total,amounts[i]);tracks[i].setVisibility(value<0?View.GONE:View.VISIBLE);if(value>=0)tracks[i].setProgress(value);
                notes[i].setVisibility(notes[i].length()==0?View.GONE:View.VISIBLE);
            }
            status.setText(tr(overviewStatus(data)));
            checked.setText(data.checked>0?tr("Last checked")+" "+java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(new java.util.Date(data.checked)):"");
        }
    }
    private void finishUnusedUninstall(boolean approved){
        final String pkg=pendingUninstallPackage,name=pendingUninstallName,id=pendingUninstallId;pendingUninstallPackage="";pendingUninstallName="";pendingUninstallId="";
        unusedUninstallPending=false;unusedExternal=false;verifyingCleanup=true;unusedReview=false;
        if(!manualUnused){unusedSelected.clear();unusedVisible=false;unusedResult=null;}else unusedSelected.remove(pkg);
        if(manualUnused){if(duplicateSheet!=null)duplicateSheet.setWorkspaceLocked(true);fluidStatus("Verifying uninstall");}else{LinearLayout root=scanShell("Uninstall result",()->{}),body=scanBody(root);add(body,centered("Checking uninstall result",20,INK,600),-1,-2);setContentView(root);}
        final ActivityHistory journal=history;
        new Thread(()->{
            boolean absent=false;if(approved&&!pkg.isEmpty())for(int i=0;i<5;i++){if(new AppManagerEngine(this).confirmedAbsent(pkg)){absent=true;break;}try{Thread.sleep(250);}catch(InterruptedException e){break;}}
            final boolean confirmed=absent;final String detail=confirmed?name+" · Android approved and app no longer visible. Storage recovery not measured.":approved?"Android reported success but removal could not be verified.":"Uninstall not confirmed.";
            final boolean logged=!confirmed||journal.add(id,"app_manager","App uninstalled",detail,0,1,false);
            runOnUiThread(()->{if(isDestroyed()||isFinishing())return;verifyingCleanup=false;deviceOverview=null;if(manualUnused){if(confirmed)manualUninstallConfirmed++;manualUninstallLogged&=logged;verifyingCleanup=true;fluidSuccess(confirmed?java.util.Collections.singleton(pkg):java.util.Collections.emptySet(),confirmed?tr("App uninstalled"):tr("Uninstall not verified"),confirmed&&manualUninstallConfirmed==manualUninstallRequested,()->{verifyingCleanup=false;if(confirmed&&unusedResult!=null)unusedResult.items.removeIf(i->i.pkg.equals(pkg));clearFluid();if(confirmed&&manualUninstallActive&&!manualUninstallQueue.isEmpty()&&overviewForeground&&UnusedAppScan.allowed(this)){showUnusedApps();nextManualUninstall();}else showManualUninstallCompletion();});return;}if(liveNativeAgentSession()){agentVerifiedSuccess=confirmed;appendAgent(false,detail+(logged?"":" Activity could not be saved."),-1);showAgent();if(agentForeground&&confirmed)fluidSuccess(java.util.Collections.singleton(pkg),tr("App uninstalled"),true,this::clearFluid);return;}showCleanupOutcome(confirmed?"Uninstall complete":"Uninstall not verified",detail,confirmed?1:0,0,confirmed,logged);});
        },"Clenova-uninstall-receipt").start();
    }
    private void finishMediaCleanup(boolean approved){
        final CleanupReceipt receipt=cleanupReceipt;pendingTrashRequest=-1;dupTrashPending=false;verifyingCleanup=true;mediaVerificationPending=true;mediaVerificationApproved=approved;
        final boolean fluid=manualMedia();if(!fluid){scanResult=null;realDupSelected.clear();realSimilarSelected.clear();realVideoSelected.clear();shotSelected.clear();}agentLiveResult=null;dupCache.evictAll();
        final boolean combined=approved&&(receipt!=null&&"Agent cleanup plan".equals(receipt.label)||receipt==null&&homeReviewOrigin&&!fluid);
        final HomeCleaningSurface cleaning;
        if(combined){homePlanVisible=false;cleaning=showHomeCleaningProgress(receipt);}
        else if(fluid){cleaning=null;restoreFluidMediaSurface();lockCleanWorkspace();fluidStatus("Verifying cleanup");}
        else{cleaning=null;LinearLayout root=scanShell("Cleanup result",()->{}),body=scanBody(root);add(body,centered("Checking cleanup result",22,INK,600),-1,-2);space(body,14);add(body,new android.widget.ProgressBar(this),dp(44),dp(44));setContentView(root);}
        CleanupReceipt.verifyAsync(this,receipt,approved,(examined,total)->{if(cleaning!=null&&homeCleaningSurface==cleaning&&verifyingCleanup)cleaning.update(examined,total);else if(fluid&&fluidOverlay!=null&&verifyingCleanup)fluidOverlay.progress(tr("Cleaning"),examined,total);},result->{
            if(!fluid){mediaVerificationPending=false;cleanupReceipt=null;}verifyingCleanup=false;deviceOverview=null;
            if(fluid&&(manualDuplicates||manualSimilar)&&!approved&&result.count()==0&&scanResult!=null&&overviewForeground&&ToolAccess.has(this,ToolAccess.PHOTOS)){mediaVerificationPending=false;cleanupReceipt=null;realDupReview=false;realSimilarReview=false;unlockCleanWorkspace();if(manualDuplicates)showRealDuplicates();else showRealSimilar();fluidNotice("Trash cancelled · No cleanup claimed");return;}
            if(liveNativeAgentSession()&&!fluid&&!combined){
                agentVerifiedSuccess=result.complete()&&result.count()>0;if(agentVerifiedSuccess)clearAgentRecovery();appendAgent(false,result.detail()+(result.logged?"":" Activity could not be saved."),-1);
                if(result.count()>0)AutopilotScheduler.changed(this,prefs);
                showAgent();if(agentForeground&&result.count()>0){fluidSuccess(result.confirmed,result.title(),result.complete(),this::clearFluid);}return;
            }
            if(liveNativeAgentSession()){agentVerifiedSuccess=result.complete()&&result.count()>0;if(agentVerifiedSuccess)clearAgentRecovery();appendAgent(false,result.detail(),-1);}
            if(result.count()>0&&!combined&&!fluid)AutopilotScheduler.changed(this,prefs);
            if(combined){homeCleanupState().edit().putBoolean("actual_mode",true).putInt("confirmed",result.count()).putInt("requested",result.requested).apply();
                // Invalidate old background aggregates and any in-flight discovery revision.
                AutopilotScheduler.changed(this,prefs);clearHomePhotoPlan();showHomeCleanupCompletion(new HomeCleanupSummary(result));}
            else if(fluid){verifyingCleanup=true;AutopilotScheduler.changed(this,prefs);homeCleanupState().edit().putBoolean("actual_mode",true).putInt("confirmed",result.count()).putInt("requested",result.requested).apply();String message=!approved?tr("Cleanup cancelled · Select again after refresh"):result.count()==0?tr("Cleanup not verified"):result.count()+" / "+result.requested+" "+tr("confirmed in Trash");if(!result.logged)message+=" · "+tr("History unavailable");final String notice=message;fluidSuccess(result.confirmed,notice,result.complete(),()->refreshFluidMedia(notice));}
            else showCleanupOutcome(result.title(),result.detail(),result.count(),result.bytes,result.complete(),result.logged);
        });
    }
    private void showManualDuplicateCompletion(CleanupReceipt.Result result){
        completionVisible=true;realDupVisible=false;realDupReview=false;realSimilarVisible=false;realSimilarReview=false;realVideoVisible=false;realVideoReview=false;realVideoPreview=false;realShotVisible=false;realShotReview=false;realShotPreview=false;scanVisible=false;scanReviewVisible=false;
        LinearLayout root=column();root.setBackgroundColor(BG);root.setPadding(dp(UiKit.gutter(this)),v(12),dp(UiKit.gutter(this)),v(14));UiKit.systemBars(getWindow(),BG,dark);
        add(root,centered(result.title(),17,INK,600),-1,dp(48));LinearLayout body=scanBody(root),hero=column();hero.setGravity(Gravity.CENTER_HORIZONTAL);space(body,24);
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,64));mark.addView(new Glyph(this,result.complete()?"selected":"shield",BLUE),new FrameLayout.LayoutParams(dp(66),dp(66),Gravity.CENTER));add(hero,mark,dp(126),dp(126));space(hero,18);
        add(hero,centered(result.complete()?"All done.":result.count()>0?"Partially verified":"Cleanup not verified",26,INK,700),-1,-2);space(hero,12);add(hero,centered(scanBytes(result.bytes),36,INK,700),-1,-2);space(hero,5);add(hero,centered(result.count()+" / "+result.requested+" "+tr(manualVideos?"videos confirmed in Trash":manualShots?"screenshots confirmed in Trash":"photos confirmed in Trash"),14,GRAY,400),-1,-2);space(hero,10);add(hero,centered("Storage may be freed when Trash is emptied.",12,GRAY,400),-1,-2);if(!result.logged){space(hero,7);add(hero,centered("Activity could not be saved.",12,GRAY,400),-1,-2);}add(body,hero,-1,-2);scanButton(root,"Done",true,this::showTools);setContentView(root);
    }
    private android.content.SharedPreferences homeCleanupState(){return getSharedPreferences("clenova_home_cleanup",MODE_PRIVATE);}
    /** Only aggregate receipt facts survive recreation; never persist additional file identities. */
    private static final class HomeCleanupSummary{
        final int requested,confirmed;final long bytes;final boolean logged,approved;final int[] requestedByCategory,confirmedByCategory;
        HomeCleanupSummary(CleanupReceipt.Result r){this(r.requested,r.count(),r.bytes,r.logged,r.approved,r.requestedByCategory,r.confirmedByCategory);}
        private HomeCleanupSummary(int requested,int confirmed,long bytes,boolean logged,boolean approved,int[] req,int[] conf){this.requested=requested;this.confirmed=confirmed;this.bytes=bytes;this.logged=logged;this.approved=approved;requestedByCategory=req.clone();confirmedByCategory=conf.clone();}
        boolean complete(){return approved&&requested>0&&confirmed==requested;}
        Bundle save(){Bundle b=new Bundle();b.putInt("requested",requested);b.putInt("confirmed",confirmed);b.putLong("bytes",bytes);b.putBoolean("logged",logged);b.putBoolean("approved",approved);b.putIntArray("requested_by_category",requestedByCategory);b.putIntArray("confirmed_by_category",confirmedByCategory);return b;}
        static HomeCleanupSummary restore(Bundle b){int r=b.getInt("requested",-1),c=b.getInt("confirmed",-1);long bytes=b.getLong("bytes",-1);int[] req=b.getIntArray("requested_by_category"),conf=b.getIntArray("confirmed_by_category");if(r<0||r>100||c<0||c>r||bytes<0||req==null||conf==null||req.length!=3||conf.length!=3)return null;int nr=0,nc=0;for(int i=0;i<3;i++){if(req[i]<0||req[i]>r||conf[i]<0||conf[i]>req[i])return null;nr+=req[i];nc+=conf[i];}if(nr>r||nc>c)return null;return new HomeCleanupSummary(r,c,bytes,b.getBoolean("logged"),b.getBoolean("approved"),req,conf);}
    }
    private void showHomeWaitingForConsent(){
        clearHomeSafetyOverlay();
        LinearLayout root=column(),body=scanBody(root);body.setGravity(Gravity.CENTER_HORIZONTAL);space(body,18);
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,36));mark.addView(new Glyph(this,"shield",BLUE),new FrameLayout.LayoutParams(dp(38),dp(38),Gravity.CENTER));add(body,mark,dp(76),dp(76));space(body,12);
        add(body,centered("Waiting for Android",22,INK,700),-1,-2);space(body,8);add(body,centered("Confirm or cancel in the Android Trash dialog.",13,GRAY,400),-1,-2);
        if(homePlanSheet==null)presentHomeWorkspace(root,"Cleanup approval",true,false);else homePlanSheet.showBlockingOverlay(rootForConsent(body));
        if(homePlanSheet!=null)homePlanSheet.setWorkspaceLocked(true);
    }
    private LinearLayout rootForConsent(LinearLayout source){
        LinearLayout box=column();box.setBackground(round(WHITE,UiPolish.SHEET_RADIUS));pad(box,18,16);
        while(source.getChildCount()>0){View child=source.getChildAt(0);source.removeViewAt(0);box.addView(child);}box.setGravity(Gravity.CENTER_HORIZONTAL);return box;
    }
    /** Android has performed the authorized operation; the animation represents observation only. */
    private HomeCleaningSurface showHomeCleaningProgress(CleanupReceipt receipt){
        HomeCleaningSurface surface=new HomeCleaningSurface(receipt);homeCleaningSurface=surface;homeCleanupSummary=null;
        presentHomeWorkspace(surface.root,"Cleaning",true,false);
        if(homePlanSheet!=null)homePlanSheet.setWorkspaceLocked(true);return surface;
    }
    private final class HomeCleaningSurface{
        final LinearLayout root;final CleanupReceipt receipt;final EnergyCleanView energy;final TextView status,percent;final TextView[] stages=new TextView[3];final int[] expected;
        HomeCleaningSurface(CleanupReceipt receipt){this(receipt,false);}
        HomeCleaningSurface(CleanupReceipt receipt,boolean duplicateOnly){
            this.receipt=receipt;int total=receipt==null?0:receipt.requestedCount();expected=receipt==null?new int[3]:receipt.examinedByCategory(total);
            root=column();LinearLayout body=scanBody(root);body.setPadding(0,dp(4),0,dp(8));LinearLayout hero=column();hero.setGravity(Gravity.CENTER_HORIZONTAL);
            energy=new EnergyCleanView(MainActivity.this,dark,navigationMotion(),false,false);
            FrameLayout ring=new FrameLayout(MainActivity.this);ring.addView(energy,new FrameLayout.LayoutParams(-1,-1));
            LinearLayout center=column();center.setGravity(Gravity.CENTER);
            percent=centered(total>0?"0%":"—",38,INK,700);percent.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);add(center,percent,-1,-2);add(center,centered("CHECKED",11,GRAY,600),-1,-2);ring.addView(center,new FrameLayout.LayoutParams(dp(150),dp(108),Gravity.CENTER));
            int size=Math.min(278,Math.max(156,getResources().getConfiguration().screenWidthDp-52));if(UiPolish.compactHeight(getResources().getConfiguration().screenHeightDp,getResources().getConfiguration().fontScale))size=Math.min(size,198);
            add(hero,ring,dp(size),dp(size));space(hero,8);add(hero,centered("Cleaning your space.",25,INK,700),-1,-2);space(hero,6);
            status=centered("Verifying approved files",13,GRAY,500);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);add(hero,status,-1,-2);add(body,hero,-1,-2);space(body,16);
            LinearLayout list=column();list.setBackground(round(BG,UiPolish.CARD_RADIUS));pad(list,12,6);String[] names={"Duplicate photos","Similar photos","Large videos"},icons={"copy","images","video"};
            for(int i=0;i<(duplicateOnly?1:3);i++){if(i>0)thinRule(list);LinearLayout line=row();line.setMinimumHeight(dp(50));add(line,new Glyph(MainActivity.this,icons[i],BLUE),dp(22),dp(22));gap(line,9);weight(line,txt(names[i],14,INK,600));gap(line,6);stages[i]=txt("",12,GRAY,500);add(line,stages[i],-2,-2);add(list,line,-1,-2);}
            add(body,list,-1,-2);space(body,12);add(body,centered("Checking Android Trash. Storage recovery is not assumed.",12,GRAY,400),-1,-2);
            LinearLayout assurance=row();assurance.setGravity(Gravity.CENTER);add(assurance,new Glyph(MainActivity.this,"shield",GREEN),dp(17),dp(17));gap(assurance,7);add(assurance,txt("Only your approved files are checked.",12,GRAY,500),-2,-2);add(root,assurance,-1,dp(44));update(0,total);
        }
        void update(int examined,int total){
            int done=Math.max(0,Math.min(examined,total));energy.setProgress(total>0?(float)done/total:0);percent.setText(total>0?(100*done/total)+"%":"—");
            status.setText(total>0?done+" / "+total+" "+tr("files checked"):tr("Checking cleanup result"));
            int[] checked=receipt==null?new int[3]:receipt.examinedByCategory(done);int mapped=expected[0]+expected[1]+expected[2];
            for(int i=0;i<3;i++){if(stages[i]==null)continue;boolean known=mapped==total&&total>0;String text=!known?"Unavailable":expected[i]==0?"Not selected":checked[i]==expected[i]?"Checked":checked[i]>0?checked[i]+" / "+expected[i]:"Pending";stages[i].setText(tr(text));stages[i].setTextColor(known&&expected[i]>0&&checked[i]==expected[i]?GREEN:known&&checked[i]>0?BLUE:GRAY);}
        }
    }
    private void showHomeCleanupCompletion(HomeCleanupSummary result){
        homeCleaningSurface=null;homeCleanupSummary=result;
        completionVisible=true;homePlanVisible=false;homeFinalReview=false;scanVisible=false;scanReviewVisible=false;realDupVisible=false;realSimilarVisible=false;realVideoVisible=false;realShotVisible=false;realDupReview=false;realSimilarReview=false;realVideoReview=false;realShotReview=false;
        LinearLayout root=column(),body=scanBody(root);body.setPadding(0,dp(4),0,dp(8));boolean complete=result.complete();
        LinearLayout hero=column();hero.setGravity(Gravity.CENTER_HORIZONTAL);FrameLayout visual=new FrameLayout(this);
        EnergyCleanView energy=new EnergyCleanView(this,dark,navigationMotion(),true,complete);visual.addView(energy,new FrameLayout.LayoutParams(-1,-1));
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(complete?UiPolish.CTA_BLUE:PALE,46));mark.addView(new Glyph(this,complete?"selected":"shield",complete?Color.WHITE:BLUE),new FrameLayout.LayoutParams(dp(50),dp(50),Gravity.CENTER));visual.addView(mark,new FrameLayout.LayoutParams(dp(92),dp(92),Gravity.CENTER));
        add(hero,visual,dp(170),dp(170));space(hero,7);add(hero,centered(complete?"All done.":result.confirmed>0?"Partially verified.":"Cleanup not verified",26,INK,700),-1,-2);space(hero,6);
        add(hero,centered(result.confirmed+" / "+result.requested+" "+tr("files confirmed in Android Trash"),13,GRAY,500),-1,-2);space(hero,14);
        LinearLayout amount=column();amount.setBackground(round(BG,UiPolish.CARD_RADIUS));pad(amount,14,13);amount.setGravity(Gravity.CENTER_HORIZONTAL);add(amount,centered(scanBytes(result.bytes),32,INK,700),-1,-2);space(amount,4);add(amount,centered("Verified file size in Trash",12,GRAY,500),-1,-2);add(hero,amount,-1,-2);
        add(body,hero,-1,-2);space(body,15);
        LinearLayout summary=column();summary.setBackground(round(BG,UiPolish.CARD_RADIUS));pad(summary,13,5);String[] names={"Duplicate photos","Similar photos","Large videos"},icons={"copy","images","video"};
        int mapped=0;for(int n:result.requestedByCategory)mapped+=n;
        if(mapped==result.requested&&result.requested>0){for(int i=0;i<(manualDuplicates?1:3);i++){if(i>0)thinRule(summary);LinearLayout line=row();line.setMinimumHeight(dp(52));add(line,new Glyph(this,icons[i],BLUE),dp(22),dp(22));gap(line,9);weight(line,txt(names[i],14,INK,500));int checked=result.confirmedByCategory[i],expected=result.requestedByCategory[i];add(line,txt(expected==0?"Not selected":checked+" / "+expected,12,expected>0&&checked==expected?GREEN:GRAY,600),-2,-2);if(expected>0&&checked==expected){gap(line,6);add(line,new Glyph(this,"selected",GREEN),dp(18),dp(18));}add(summary,line,-1,-2);}}
        else add(summary,txt("Category details unavailable for this cleanup receipt.",13,GRAY,400),-1,-2);
        add(body,summary,-1,-2);space(body,12);
        if(!complete){add(body,txt((result.requested-result.confirmed)+" "+tr("unverified files. They are not counted as cleaned."),12,GRAY,500),-1,-2);space(body,7);}
        if(!result.logged){add(body,txt("Activity could not be saved.",12,GRAY,400),-1,-2);space(body,7);}
        add(body,centered("Storage may be freed when Trash is emptied.",12,GRAY,400),-1,-2);
        String title=complete?"Cleanup complete":result.confirmed>0?"Cleanup partially verified":"Cleanup not verified";
        if(manualDuplicates){homeAction(root,"Back to Tools",true,this::showTools);presentDuplicateWorkspace(root,title,true,false,this::showTools);}
        else{homeAction(root,agentTaskOrigin?"Back to Agent":"Back to Home",true,agentTaskOrigin?()->{dismissHomePlanSheet();homeCleanupSummary=null;showAgent();}:this::returnFromHomeCleanup);presentHomeWorkspace(root,title,true,false);}
        if(navigationMotion()&&complete){mark.setScaleX(.78f);mark.setScaleY(.78f);mark.setAlpha(.8f);mark.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(UiPolish.STANDARD_MOTION_MS).start();}
    }
    private void returnFromHomeCleanup(){completionVisible=false;homeCleanupSummary=null;cancelOverview();deviceOverview=null;restoreHomeScroll=false;showHome();}
    private void showCleanupOutcome(String title,String detail,int count,long bytes,boolean complete,boolean logged){
        completionVisible=true;scanVisible=false;scanReviewVisible=false;realDupVisible=false;realSimilarVisible=false;realVideoVisible=false;realShotVisible=false;
        realDupReview=false;realSimilarReview=false;realVideoReview=false;realShotReview=false;downloadsVisible=false;downloadsReview=false;
        LinearLayout root=scanShell("Cleanup result",this::leaveCleanupOutcome),body=scanBody(root);
        LinearLayout hero=column();hero.setGravity(Gravity.CENTER_HORIZONTAL);FrameLayout mark=new FrameLayout(this);mark.setBackground(round(complete?surface(0xffe8f6ec):PALE,42));
        mark.addView(new Glyph(this,complete?"selected":"shield",complete?GREEN:BLUE),new FrameLayout.LayoutParams(dp(46),dp(46),Gravity.CENTER));add(hero,mark,dp(84),dp(84));space(hero,18);
        add(hero,centered(title,27,INK,700),-1,-2);space(hero,10);add(hero,centered(detail,14,GRAY,400),-1,-2);add(body,hero,-1,-2);space(body,22);
        LinearLayout result=card();add(result,txt("Recorded items",13,GRAY,500),-1,-2);space(result,6);add(result,txt(Integer.toString(count),34,INK,700),-1,-2);
        if(bytes>0){space(result,10);add(result,txt("Original file size · "+scanBytes(bytes),14,INK,500),-1,-2);}
        space(result,8);add(result,txt("Actual available storage is refreshed on Home. No recovery amount is assumed.",12,GRAY,400),-1,-2);add(body,result,-1,-2);
        if(!logged){space(body,12);add(body,txt("Activity could not be saved.",12,GRAY,400),-1,-2);}
        if(agentTaskOrigin){scanButton(root,"Back to Agent",true,this::leaveCleanupOutcome);space(root,8);scanButton(root,"Back to Home",false,this::showHome);}else{scanButton(root,"Back to Home",true,this::showHome);space(root,8);scanButton(root,homeReviewOrigin?"Back to recommendation":"Continue cleaning",false,this::leaveCleanupOutcome);}setContentView(root);
    }
    private void leaveCleanupOutcome(){completionVisible=false;returnFromScan();}
    private void showHome() {
        if(dupTrashPending||verifyingCleanup||unusedUninstallPending||downloadsBusy||downloadsPicking)return;
        dismissDuplicateSheet();duplicateSessionKeep.clear();dismissHomePlanSheet();homeCleanupSummary=null;homePlanExpanded=false;
        if(runningScan!=null){runningScan.cancel();runningScan=null;}if(downloadsSignal!=null){downloadsSignal.cancel();downloadsSignal=null;}downloadsGeneration++;if(unusedSignal!=null){unusedSignal.cancel();unusedSignal=null;}unusedGeneration++;downloadsVisible=false;downloadsReview=false;downloadItems.clear();downloadSelected.clear();downloadKeep.clear();unusedVisible=false;unusedReview=false;unusedExternal=false;unusedResult=null;unusedSelected.clear();unusedKeep.clear();
        manualUnused=false;manualUninstallActive=false;manualUninstallQueue.clear();manualLargeFiles=false;manualManageFiles=false;manualLargeScanned=false;manualLargePartial=false;manualLargeFolder=null;manualDuplicates=false;manualSimilar=false;manualVideos=false;manualShots=false;clearHomePhotoPlan();homePlanVisible=false;homeReviewOrigin=false;agentPreferencesFromHome=false;
        if(!restoreHomeScroll)homeScrollY=0;
        toolsVisible=false;toolsScroll=null;toolsScrollY=0;
        if(agentBusy())cancelAgentWork();agentVisible=false;agentTaskVisible=false;agentTaskOrigin=false;agentShortcut=false;restoreAgentWindow();
        scanResult=null;scanVisible=false;scanReviewVisible=false;
        cleanVisible=false;cleanScroll=null;cleanScrollY=0;
        aboutVisible=false;aboutScroll=null;policyVisible=false;termsVisible=false;policyScroll=null;feedbackVisible=false;helpVisible=false;permissionsVisible=false;privacyVisible=false;
        storageVisible=false;
        settingsVisible=false;agentPrefsVisible=false;protectionVisible=false;foldersVisible=false;filesVisible=false;historyVisible=false;
        completionVisible=false;
        setContentView(home());
    }
    private void openReview() {
        if(requestingScan||runningScan!=null||agentBusy()||downloadsBusy||unusedUninstallPending||dupTrashPending||verifyingCleanup)return;
        rememberHomeScroll();showHomePlan();
    }
    /** Review Plan face only. No sample item can enter a real cleanup request. */
    private void dismissHomePlanSheet(){
        homeSafetyOverlay=null;homeCleaningSurface=null;
        AgentSmartSheet sheet=homePlanSheet;homePlanSheet=null;if(sheet!=null){homePlanClosing=true;sheet.dismiss();homePlanClosing=false;}
    }
    private void closeHomeWorkspace(){
        if(requestingScan||dupTrashPending||verifyingCleanup)return;
        if(homeCleanupSummary!=null&&completionVisible){returnFromHomeCleanup();return;}
        if(homePlanRechecking){cancelHomeRecheck();return;}
        if(runningScan!=null){cancelSmartScan();return;}
        if(homePhotoPreview){homePhotoPreview=false;populateHomeGallery();return;}
        if(realVideoPreview){showRealVideos();return;}
        if(homePhotoCategory!=0){leaveHomePhotos(false);return;}
        if(homeFinalReview){showHomePlan();return;}
        dismissHomePlanSheet();clearHomePhotoPlan();scanResult=null;homePlanVisible=false;homePlanExpanded=false;nextThumbGeneration();
        if(dashboardView instanceof HomeDashboard)((HomeDashboard)dashboardView).refresh();
    }
    private void presentHomeWorkspace(LinearLayout content,String title,boolean full,boolean oldHeader){
        if(isFinishing()||isDestroyed())return;
        if(!(dashboardView instanceof HomeDashboard)){
            restoreHomeScroll=true;setContentView(home());
        }
        boolean initial=homePlanSheet==null;
        if(initial){
            AgentSmartSheet sheet=new AgentSmartSheet(this,7,tr(title),dark,navigationMotion(),homePlanExpanded||full,tr("Expand sheet"),tr("Collapse sheet"),tr("Close sheet"));
            homePlanSheet=sheet;sheet.setWorkspaceBackLabel(tr("Back"));sheet.useVisibleExpandControl();
            sheet.setOnDismissListener(d->{if(homePlanSheet==sheet){homePlanSheet=null;if(!homePlanClosing){clearHomePhotoPlan();homePlanVisible=false;homePlanExpanded=false;scanResult=null;}}});
        }
        if(oldHeader&&content.getChildCount()>0)content.removeViewAt(0);
        content.setBackgroundColor(WHITE);content.setPadding(0,0,0,0);
        homePlanSheet.setWorkspace(tr(title),content,this::closeHomeWorkspace,full);
        if(initial&&homePlanExpanded)homePlanSheet.restoreExpanded(true);
        if(!homePlanSheet.isShowing()){homePlanSheet.show();if(homePlanSheet.getWindow()!=null)UiKit.systemBars(homePlanSheet.getWindow(),WHITE,dark);}
    }
    private void showHomePlan(){
        if(homePlanSheet==null&&dashboardView instanceof HomeDashboard){
            HomeDashboard home=(HomeDashboard)dashboardView;DeviceOverview.Snapshot data=overview();int mask=ToolAccess.mediaMask(this);
            // Transfer the foreground inventory only within the same access scope and scan revision.
            // Nothing is preselected. Cleanup approval still performs its independent fresh verification.
            if(home.liveCandidates!=null&&home.liveMask==mask&&home.liveChecked==data.checked&&home.liveRevision.equals(AutopilotScheduler.revision(this))){
                SmartMediaScan.Result live=home.liveCandidates;
                if(live.imagesScanned&&live.similarScanned&&ToolAccess.has(this,ToolAccess.PHOTOS)){homePhotoResult=live;homePhotoMask=mask;}
                if(live.videosScanned&&ToolAccess.has(this,ToolAccess.VIDEOS)){homeVideoResult=live;homeVideoMask=mask;}
            }
            home.clearPreviews();
        }
        homePhotoPreview=false;homeFinalReview=false;storageVisible=false;homePlanVisible=true;homeReviewOrigin=false;agentTaskOrigin=false;homePhotoCategory=0;
        boolean photosMeasured=homePhotoResult!=null&&homePhotoResult.imagesScanned&&HomePlanPolicy.sameAccess(homePhotoMask,ToolAccess.mediaMask(this),1)&&ToolAccess.has(this,ToolAccess.PHOTOS);
        boolean videosMeasured=homeVideoResult!=null&&homeVideoResult.videosScanned&&HomePlanPolicy.sameAccess(homeVideoMask,ToolAccess.mediaMask(this),2)&&ToolAccess.has(this,ToolAccess.VIDEOS);
        if(!photosMeasured){homePhotoResult=null;planDuplicates.clear();planSimilar.clear();planSimilarKeep.clear();}
        if(!videosMeasured){homeVideoResult=null;planVideos.clear();planVideoKeep.clear();}
        AutopilotScheduler.Evidence evidence=AutopilotScheduler.evidence(this,prefs);
        int[] cats={0,3,1};String[] names={"Duplicate photos","Similar photos","Large videos"},icons={"copy","images","video"};
        SmartMediaScan.Result[] results={homePhotoResult,homePhotoResult,homeVideoResult};
        int[] counts={0,0,0};long[] bytes={0,0,0};boolean[] known=new boolean[3];int[] selected={planDuplicates.size(),planSimilar.size(),planVideos.size()};
        int[] backgroundCounts=evidence==null?new int[3]:new int[]{evidence.duplicates,evidence.similar,evidence.videos};
        long[] backgroundBytes=evidence==null?new long[3]:new long[]{evidence.duplicateBytes,evidence.similarBytes,evidence.videoBytes};
        for(int i=0;i<3;i++){if(results[i]!=null){known[i]=HomePlanPolicy.measuredCategory(i,results[i].imagesScanned,results[i].similarScanned,results[i].videosScanned);if(known[i]){counts[i]=results[i].groups.get(cats[i]).size();bytes[i]=results[i].bytes(cats[i]);}}else if(evidence!=null&&(evidence.eligible&(1<<i))!=0){known[i]=true;counts[i]=backgroundCounts[i];bytes[i]=backgroundBytes[i];}}
        int candidates=counts[0]+counts[1]+counts[2];boolean any=known[0]||known[1]||known[2];
        boolean partial=!(known[0]&&known[1]&&known[2])||(homePhotoResult!=null&&(homePhotoResult.partial||homePhotoResult.limited))||(homeVideoResult!=null&&(homeVideoResult.partial||homeVideoResult.limited))||(evidence!=null&&evidence.partial&&(homePhotoResult==null||homeVideoResult==null));
        long candidateBytes=HomePresentation.sumCandidateBytes(bytes[0],bytes[1],bytes[2]);
        LinearLayout root=column();LinearLayout body=scanBody(root);body.setPadding(0,dp(4),0,dp(8));
        LinearLayout by=row();add(by,new Glyph(this,"sparkles",UiPolish.palette(dark).signature),dp(18),dp(18));gap(by,6);weight(by,txt(any?"Discovered by Agent":"Agent discovery",12,UiPolish.palette(dark).signature,600));if(homePlanCount()==0){TextView quick=centered("Quick scan",13,BLUE,600);quick.setPadding(dp(10),0,dp(10),0);tap(quick,PALE,12,this::startHomeQuickScan);add(by,quick,-2,dp(44));}add(body,by,-1,-2);space(body,6);
        add(body,txt(any?scanBytes(candidateBytes):"Ready to check",34,INK,700),-1,-2);space(body,4);
        add(body,txt(any?candidates+" "+tr("files to review")+(partial?" · "+tr("Partial coverage"):""):"Review a category to check your media.",13,GRAY,400),-1,-2);space(body,14);
        final int generation=nextThumbGeneration();
        for(int i=0;i<3;i++){
            final int category=i+1;LinearLayout card=column();pad(card,12,12);
            LinearLayout heading=row();weight(heading,txt(names[i],15,INK,700));gap(heading,6);add(heading,txt(known[i]?scanBytes(bytes[i]):"—",14,INK,600),-2,-2);gap(heading,5);add(heading,new Glyph(this,"chevron",GRAY),dp(14),dp(14));add(card,heading,-1,-2);space(card,9);
            java.util.List<SmartMediaScan.Item> items=results[i]==null?java.util.Collections.emptyList():results[i].groups.get(cats[i]);
            if(!items.isEmpty()){
                LinearLayout strip=row();int shown=Math.min(2,items.size());
                for(int n=0;n<shown;n++){
                    if(n>0)gap(strip,5);FrameLayout frame=new FrameLayout(this);frame.setBackground(round(PALE,10));frame.setClipToOutline(true);
                    frame.addView(new Glyph(this,icons[i],BLUE),new FrameLayout.LayoutParams(dp(25),dp(25),Gravity.CENTER));
                    android.widget.ImageView image=new android.widget.ImageView(this);image.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);frame.addView(image,new FrameLayout.LayoutParams(-1,-1));image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                    final SmartMediaScan.Item item=items.get(n);image.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){public void onViewAttachedToWindow(View v){loadDupThumb(image,item,256,generation);}public void onViewDetachedFromWindow(View v){}});
                    strip.addView(frame,new LinearLayout.LayoutParams(0,dp(76),1f));
                }
                if(items.size()>shown){gap(strip,5);TextView more=centered("+"+(items.size()-shown),18,BLUE,700);more.setBackground(round(PALE,10));strip.addView(more,new LinearLayout.LayoutParams(0,dp(76),1f));}
                add(card,strip,-1,-2);space(card,7);
            }else{LinearLayout placeholder=row();placeholder.setGravity(Gravity.CENTER_VERTICAL);add(placeholder,new Glyph(this,icons[i],BLUE),dp(26),dp(26));gap(placeholder,8);weight(placeholder,txt(!known[i]?"Scan to review":counts[i]==0?"No candidates found":"Open to verify candidates",12,GRAY,500));add(card,placeholder,-1,dp(40));space(card,5);}
            add(card,txt((known[i]?counts[i]+" "+tr(i==2?"videos":"photos"):tr("Not checked"))+" · "+(selected[i]>0?selected[i]+" "+tr("selected"):tr("Review")),12,GRAY,500),-1,-2);
            tap(card,BG,UiPolish.CARD_RADIUS,()->openHomePhotos(category));card.setContentDescription(tr(names[i]));add(body,card,-1,-2);space(body,9);
        }
        thinRule(root);space(root,8);LinearLayout summary=row();weight(summary,txt(homePlanCount()+" "+tr("files selected"),13,GRAY,500));gap(summary,6);add(summary,txt(scanBytes(homePhotoBytes()),19,INK,700),-2,-2);add(root,summary,-1,-2);space(root,6);
        TextView approve=homeAction(root,"Review & approve",true,this::showHomeApproval);
        boolean valid=homePlanCount()>0&&homePlanAccessValid();
        approve.setEnabled(valid);approve.setAlpha(valid?1f:.48f);
        if(homePlanCount()>100){space(root,4);add(root,centered("Select at most 100 files per cleanup.",11,GRAY,500),-1,-2);}
        space(root,5);add(root,centered("Nothing removed without your approval.",11,GRAY,400),-1,-2);
        presentHomeWorkspace(root,"Cleanup plan",false,false);
    }
    private int homePlanCount(){return planDuplicates.size()+planSimilar.size()+planVideos.size();}
    private boolean homePlanAccessValid(){
        return (planDuplicates.isEmpty()&&planSimilar.isEmpty()||homePhotoResult!=null&&HomePlanPolicy.sameAccess(homePhotoMask,ToolAccess.mediaMask(this),1)&&ToolAccess.has(this,ToolAccess.PHOTOS))
            &&(planVideos.isEmpty()||homeVideoResult!=null&&HomePlanPolicy.sameAccess(homeVideoMask,ToolAccess.mediaMask(this),2)&&ToolAccess.has(this,ToolAccess.VIDEOS));
    }
    private void showHomeApproval(){
        if(!homePlanVisible||homePlanCount()==0||runningScan!=null||requestingScan||dupTrashPending||verifyingCleanup)return;
        if(!homePlanAccessValid()){invalidateHomeReview();return;}
        renderHomeFinalReview();
    }
    /** Same workspace and same selected URI sets as the category galleries. No approval until
     * the user presses the final action and the existing safety recheck + Android consent pass. */
    private void renderHomeFinalReview(){
        if(runningScan!=null||requestingScan||dupTrashPending||verifyingCleanup)return;
        if(!homePlanAccessValid()){invalidateHomeReview();return;}
        homeFinalReview=true;homePlanVisible=true;homePhotoCategory=0;homePhotoPreview=false;
        int count=homePlanCount();long bytes=homePhotoBytes();
        LinearLayout root=column(),body=scanBody(root);body.setPadding(0,dp(4),0,dp(8));
        LinearLayout hero=column();hero.setBackground(round(BG,UiPolish.CARD_RADIUS));pad(hero,15,14);
        LinearLayout metrics=row(),copy=column();
        add(copy,txt(count>0?"Ready for cleanup":"Nothing selected",12,UiPolish.palette(dark).signature,600),-1,-2);space(copy,6);
        add(copy,txt(scanBytes(bytes),34,INK,700),-1,-2);space(copy,4);
        add(copy,txt(count+" "+tr("files selected"),13,GRAY,500),-1,-2);weight(metrics,copy);gap(metrics,10);
        FrameLayout shield=new FrameLayout(this);shield.setBackground(round(PALE,40));shield.addView(new Glyph(this,"shield",BLUE),new FrameLayout.LayoutParams(dp(37),dp(37),Gravity.CENTER));add(metrics,shield,dp(72),dp(72));add(hero,metrics,-1,-2);
        add(body,hero,-1,-2);space(body,16);add(body,txt("Selected files",UiPolish.SECTION_SP,INK,700),-1,-2);space(body,7);
        String[] names={"Duplicate photos","Similar photos","Large videos"},icons={"copy","images","video"};
        int[] groups={SmartMediaScan.DUPLICATES,SmartMediaScan.SIMILAR,SmartMediaScan.VIDEOS};
        SmartMediaScan.Result[] results={homePhotoResult,homePhotoResult,homeVideoResult};
        java.util.List<java.util.Set<String>> selected=java.util.Arrays.asList(planDuplicates,planSimilar,planVideos);
        long[] sizes={homePhotoBytes(0),homePhotoBytes(3),homePlanVideoBytes()};
        int generation=nextThumbGeneration();
        for(int i=0;i<3;i++){
            final int category=i+1;LinearLayout line=row();line.setMinimumHeight(dp(76));pad(line,0,7);
            FrameLayout preview=new FrameLayout(this);preview.setBackground(round(PALE,12));preview.setClipToOutline(true);
            preview.addView(new Glyph(this,icons[i],BLUE),new FrameLayout.LayoutParams(dp(25),dp(25),Gravity.CENTER));
            SmartMediaScan.Item candidate=null;
            if(results[i]!=null)for(SmartMediaScan.Item item:results[i].groups.get(groups[i])){
                if(!item.protectedItem&&selected.get(i).contains(item.uri.toString())){candidate=item;break;}
            }
            if(candidate!=null){android.widget.ImageView image=new android.widget.ImageView(this);image.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);preview.addView(image,new FrameLayout.LayoutParams(-1,-1));loadDupThumb(image,candidate,256,generation);}
            add(line,preview,dp(60),dp(60));gap(line,10);
            LinearLayout labels=column();add(labels,txt(names[i],14,INK,700),-1,-2);space(labels,4);
            add(labels,txt(selected.get(i).size()+" "+tr("selected")+" · "+scanBytes(sizes[i]),12,GRAY,500),-1,-2);weight(line,labels);gap(line,6);
            TextView open=centered("Open",13,BLUE,600);open.setPadding(dp(12),0,dp(12),0);tap(open,PALE,12,()->openHomePhotos(category));
            open.setContentDescription(tr("Open")+" "+tr(names[i]));add(line,open,-2,dp(48));add(body,line,-1,-2);if(i<2)thinRule(body);
        }
        space(body,12);LinearLayout safety=row();safety.setBackground(round(BG,14));pad(safety,12,10);
        add(safety,new Glyph(this,"shield",GREEN),dp(23),dp(23));gap(safety,9);
        LinearLayout safetyCopy=column();add(safetyCopy,txt("Safe cleanup",14,INK,600),-1,-2);space(safetyCopy,4);
        add(safetyCopy,txt("Only approved files move to Trash after Android confirmation. Space may not be freed until Trash is emptied.",12,GRAY,400),-1,-2);weight(safety,safetyCopy);add(body,safety,-1,-2);
        boolean allowed=android.os.Build.VERSION.SDK_INT>=30&&HomePlanPolicy.validCount(count)&&homePlanAccessValid();
        if(!allowed){space(body,9);add(body,txt(count==0?"Select files before approving cleanup.":count>HomePlanPolicy.MAX_BATCH?"Select at most 100 files per cleanup.":"Android 11 or later is required for Trash approval.",12,GRAY,500),-1,-2);}
        thinRule(root);space(root,8);
        TextView approve=homeAction(root,count>0?tr("Approve cleanup")+" · "+scanBytes(bytes):"Approve cleanup",true,()->{
            if(!homeFinalReview||homePhotoCategory!=0||!HomePlanPolicy.validCount(homePlanCount())||android.os.Build.VERSION.SDK_INT<30||runningScan!=null||requestingScan||dupTrashPending||verifyingCleanup)return;
            if(!homePlanAccessValid()){invalidateHomeReview();return;}recheckHomePlan();
        });approve.setContentDescription(tr("Approve cleanup"));approve.setEnabled(allowed);approve.setAlpha(allowed?1f:.48f);
        space(root,4);TextView back=centered("Back to cleanup plan",14,GRAY,600);tap(back,WHITE,12,this::showHomePlan);add(root,back,-1,dp(48));
        presentHomeWorkspace(root,"Final review",true,false);
    }
    private void clearHomeSafetyOverlay(){
        homeSafetyOverlay=null;if(homePlanSheet!=null)homePlanSheet.clearBlockingOverlay();
    }
    private void cancelHomeRecheck(){
        if(!homePlanRechecking)return;if(runningScan!=null)runningScan.cancel();runningScan=null;homePlanRechecking=false;clearHomeSafetyOverlay();
        if(homeFinalReview)renderHomeFinalReview();else showHomePlan();
    }
    private void invalidateHomeReview(){
        boolean wasFinal=homeFinalReview;homePlanRechecking=false;clearHomeSafetyOverlay();clearHomePhotoPlan();if(wasFinal)renderHomeFinalReview();else showHomePlan();folderToast("Files, access or protection changed. Review again.");
    }
    private void postHomeSafetyScan(SmartMediaScan job,HomeSafetyOverlay overlay,boolean video,int stage,int done,int total){
        if(done>0&&done!=total&&done%64!=0)return;
        runOnUiThread(()->{if(runningScan==job&&homeSafetyOverlay==overlay&&!isDestroyed()&&!isFinishing())overlay.scan(video,stage,done,total);});
    }
    private void postHomeSafetySelection(SmartMediaScan job,HomeSafetyOverlay overlay,int done,int total){
        runOnUiThread(()->{if(runningScan==job&&homeSafetyOverlay==overlay&&!isDestroyed()&&!isFinishing())overlay.checkingSelection(done,total);});
    }
    private final class HomeSafetyOverlay {
        final LinearLayout root;final TextView detail;final android.widget.ProgressBar progress;
        final TextView[] labels=new TextView[3],marks=new TextView[3];
        HomeSafetyOverlay(){this(MainActivity.this::cancelHomeRecheck);}
        HomeSafetyOverlay(Runnable cancelAction){
            root=column();root.setBackground(round(WHITE,UiPolish.SHEET_RADIUS));pad(root,20,16);root.setGravity(Gravity.CENTER_HORIZONTAL);
            boolean compactScreen=UiPolish.compactHeight(getResources().getConfiguration().screenHeightDp,getResources().getConfiguration().fontScale);
            FrameLayout visual=new FrameLayout(MainActivity.this);visual.addView(new SafetyEnergyView(MainActivity.this,dark,navigationMotion()),new FrameLayout.LayoutParams(-1,-1));
            FrameLayout shield=new FrameLayout(MainActivity.this);shield.setBackground(round(PALE,40));shield.addView(new Glyph(MainActivity.this,"shield",BLUE),new FrameLayout.LayoutParams(dp(42),dp(42),Gravity.CENTER));visual.addView(shield,new FrameLayout.LayoutParams(dp(76),dp(76),Gravity.CENTER));
            add(root,visual,dp(compactScreen?126:168),dp(compactScreen?126:168));space(root,5);
            add(root,centered("Making sure it's safe.",22,INK,700),-1,-2);space(root,6);
            detail=centered("Verifying your selected files",13,GRAY,500);detail.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);add(root,detail,-1,-2);space(root,13);
            progress=new android.widget.ProgressBar(MainActivity.this,null,android.R.attr.progressBarStyleHorizontal);progress.setIndeterminateTintList(ColorStateList.valueOf(BLUE));progress.setProgressTintList(ColorStateList.valueOf(BLUE));progress.setProgressBackgroundTintList(ColorStateList.valueOf(UiPolish.palette(dark).divider));progress.setIndeterminate(true);add(root,progress,-1,dp(6));space(root,14);
            String[] texts={"Media access verified","Checking protected files","Verifying final selection"};
            for(int i=0;i<3;i++){
                LinearLayout line=row();marks[i]=centered("",18,GRAY,600);marks[i].setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);add(line,marks[i],dp(26),dp(32));gap(line,8);
                labels[i]=txt(texts[i],13,INK,500);weight(line,labels[i]);add(root,line,-1,-2);
            }
            state(1);space(root,12);
            TextView cancel=centered("Cancel",14,GRAY,600);tap(cancel,WHITE,12,cancelAction);add(root,cancel,-1,dp(48));
        }
        void state(int active){
            for(int i=0;i<3;i++){
                boolean done=i<active,current=i==active;
                marks[i].setText(done?"✓":current?"◉":"○");marks[i].setTextColor(done?GREEN:current?BLUE:GRAY);labels[i].setTextColor(done||current?INK:GRAY);
                labels[i].setContentDescription(labels[i].getText()+", "+tr(done?"Completed":current?"In progress":"Pending"));
            }
        }
        void meter(int done,int total){
            progress.setIndeterminate(total<=0);if(total>0){progress.setMax(total);progress.setProgress(Math.max(0,Math.min(done,total)));}
        }
        void scan(boolean video,int stage,int done,int total){
            String name=stage==0?"Reading media library":stage==1?"Checking exact duplicates":stage==2?"Checking media and protection":"Comparing similar photos";
            detail.setText(tr(video?"Videos":"Photos")+" · "+tr(name)+(total>0?"\n"+done+" / "+total:""));
            state(1);meter(done,total);
        }
        void checkingSelection(int done,int total){
            state(2);detail.setText(tr("Verifying final selection")+"\n"+done+" / "+total);meter(done,total);
        }
    }
    /** Decorative energy only; progress and completion are provided by real scanner callbacks. */
    private final class SafetyEnergyView extends View{
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final RectF bounds=new RectF();private final boolean animate,night;
        private ValueAnimator clock;private float phase;
        SafetyEnergyView(Context c,boolean darkMode,boolean motion){super(c);night=darkMode;animate=motion;setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onAttachedToWindow(){super.onAttachedToWindow();if(animate&&clock==null){clock=ValueAnimator.ofFloat(0f,360f);clock.setDuration(1800);clock.setRepeatCount(ValueAnimator.INFINITE);clock.setInterpolator(new android.view.animation.LinearInterpolator());clock.addUpdateListener(a->{phase=(Float)a.getAnimatedValue();invalidate();});clock.start();}}
        @Override protected void onDetachedFromWindow(){if(clock!=null){clock.cancel();clock=null;}super.onDetachedFromWindow();}
        @Override protected void onDraw(Canvas c){super.onDraw(c);float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y);if(r<=dp(10))return;
            paint.setStyle(Paint.Style.FILL);paint.setColor(night?0x224080ff:0x160055ff);c.drawCircle(x,y,r*.95f,paint);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeWidth(dp(1));paint.setColor(night?0x4478afff:0x280055ff);
            for(int i=0;i<3;i++)c.drawCircle(x,y,r*(.58f+i*.15f),paint);
            float outer=r*.85f;bounds.set(x-outer,y-outer,x+outer,y+outer);paint.setStrokeWidth(dp(3));paint.setColor(night?0xff80b0ff:UiPolish.BRAND_BLUE);c.drawArc(bounds,phase-90,108,false,paint);
            float inner=r*.73f;bounds.set(x-inner,y-inner,x+inner,y+inner);paint.setStrokeWidth(dp(2));paint.setColor(night?0xfff0b5c8:UiPolish.MAROON);c.drawArc(bounds,-phase+40,66,false,paint);
            paint.setStyle(Paint.Style.FILL);for(int i=0;i<8;i++){double a=Math.toRadians(i*45+phase*.3);paint.setColor(i%3==0?(night?0xfff0b5c8:UiPolish.MAROON):(night?0xff80b0ff:UiPolish.BRAND_BLUE));c.drawCircle(x+(float)Math.cos(a)*r*.96f,y+(float)Math.sin(a)*r*.96f,dp(i%3==0?2:1),paint);}
        }
    }
    private void recheckHomePlan(){
        if(android.os.Build.VERSION.SDK_INT<30||!HomePlanPolicy.validCount(homePlanCount())||runningScan!=null||dupTrashPending||verifyingCleanup)return;
        if(!homePlanAccessValid()){invalidateHomeReview();return;}
        if(homePlanSheet==null||!homeFinalReview)return;
        final SmartMediaScan.Result photos=homePhotoResult,videos=homeVideoResult;
        final java.util.Set<String> duplicates=new java.util.HashSet<>(planDuplicates),similar=new java.util.HashSet<>(planSimilar),video=new java.util.HashSet<>(planVideos),keepSimilar=new java.util.HashSet<>(planSimilarKeep),keepVideo=new java.util.HashSet<>(planVideoKeep);
        final int expected=duplicates.size()+similar.size()+video.size(),mask=ToolAccess.mediaMask(this);
        final boolean needsPhotos=!duplicates.isEmpty()||!similar.isEmpty(),needsVideos=!video.isEmpty();
        final SmartMediaScan job=new SmartMediaScan(this,prefs,protectedFiles,protectedFolders);runningScan=job;homePlanRechecking=true;homePlanVisible=false;
        HomeSafetyOverlay overlay=new HomeSafetyOverlay();homeSafetyOverlay=overlay;homePlanSheet.showBlockingOverlay(overlay.root);
        new Thread(()->{try{
            SmartMediaScan.Progress photoProgress=(stage,done,total)->postHomeSafetyScan(job,overlay,false,stage,done,total);
            SmartMediaScan.Progress videoProgress=(stage,done,total)->postHomeSafetyScan(job,overlay,true,stage,done,total);
            SmartMediaScan.Result freshPhotos=needsPhotos?job.runPhotos(photoProgress):null,freshVideos=needsVideos?job.runVideos(videoProgress):null;
            runOnUiThread(()->{if(runningScan==job&&homeSafetyOverlay==overlay&&!isDestroyed())overlay.checkingSelection(0,expected);});
            java.util.List<android.net.Uri> approved=new java.util.ArrayList<>();
            int examined=0;
            if(!duplicates.isEmpty()){approved.addAll(DuplicateApproval.verified(photos,freshPhotos,duplicates));examined+=duplicates.size();postHomeSafetySelection(job,overlay,examined,expected);}
            if(!similar.isEmpty()){approved.addAll(SimilarPhotoScan.verify(photos,freshPhotos,similar,keepSimilar));examined+=similar.size();postHomeSafetySelection(job,overlay,examined,expected);}
            if(!video.isEmpty()){approved.addAll(VideoApproval.verify(videos,freshVideos,video,keepVideo));examined+=video.size();postHomeSafetySelection(job,overlay,examined,expected);}
            java.util.Set<android.net.Uri> unique=new java.util.HashSet<>(approved);
            // Fail closed on any missing, overlapping, protected or changed candidate.
            boolean valid=HomePlanPolicy.completeBatch(expected,approved.size(),unique.size());
            java.util.List<SmartMediaScan.Item> items=new java.util.ArrayList<>();if(freshPhotos!=null){items.addAll(freshPhotos.groups.get(0));items.addAll(freshPhotos.groups.get(3));}if(freshVideos!=null)items.addAll(freshVideos.groups.get(1));
            runOnUiThread(()->{if(runningScan!=job||isDestroyed()||isFinishing())return;runningScan=null;homePlanRechecking=false;
                if(!valid||mask!=ToolAccess.mediaMask(this)||!homePlanAccessValid()){invalidateHomeReview();return;}
                if(!overviewForeground){clearHomeSafetyOverlay();clearHomePhotoPlan();showHomePlan();return;}
                try{
                    java.util.Map<String,Integer> categoryByUri=new java.util.HashMap<>();for(String id:duplicates)categoryByUri.put(id,0);for(String id:similar)categoryByUri.put(id,1);for(String id:video)categoryByUri.put(id,2);
                    cleanupReceipt=CleanupReceipt.capture(this,"Agent cleanup plan",approved,items,categoryByUri);
                    android.app.PendingIntent pending=android.provider.MediaStore.createTrashRequest(getContentResolver(),approved,true);
                    homeReviewOrigin=true;dupTrashPending=true;showHomeWaitingForConsent();pendingTrashRequest=REQUEST_HOME_PLAN_TRASH;startIntentSenderForResult(pending.getIntentSender(),REQUEST_HOME_PLAN_TRASH,null,0,0,0);
                }catch(Exception e){dupTrashPending=false;cleanupReceipt=null;clearHomeSafetyOverlay();renderHomeFinalReview();folderToast("Could not open Android trash approval");}
            });
        }catch(Exception|OutOfMemoryError e){runOnUiThread(()->{if(runningScan!=job||isDestroyed()||isFinishing())return;runningScan=null;homePlanRechecking=false;clearHomeSafetyOverlay();renderHomeFinalReview();folderToast("Safety recheck failed. No files removed.");});}},"Clenova-plan-recheck").start();
    }
    private LinearLayout homePlanRow(String icon,String title,String count,String amount){
        LinearLayout line=row();line.setMinimumHeight(dp(64));line.setPadding(0,dp(8),0,dp(8));
        FrameLayout mark=new FrameLayout(this);mark.setBackground(round(PALE,12));mark.addView(new Glyph(this,icon,BLUE),new FrameLayout.LayoutParams(dp(23),dp(23),Gravity.CENTER));
        add(line,mark,dp(42),dp(42));gap(line,10);LinearLayout label=column();add(label,txt(title,14,INK,600),-1,-2);space(label,4);add(label,txt(count,12,GRAY,400),-1,-2);weight(line,label);gap(line,8);
        LinearLayout value=column();value.setGravity(Gravity.END);add(value,txt(amount,14,INK,600),-2,-2);space(value,3);add(value,txt("Review",11,BLUE,500),-2,-2);
        add(line,value,-2,-2);gap(line,6);add(line,new Glyph(this,"chevron",GRAY),dp(13),dp(13));return line;
    }
    private void clearHomePhotoPlan(){
        homeFinalReview=false;homePhotoPreview=false;homePhotoCategory=0;homePhotoResult=null;homePhotoMask=0;homeVideoResult=null;homeVideoMask=0;planDuplicates.clear();planSimilar.clear();planSimilarKeep.clear();planVideos.clear();planVideoKeep.clear();
    }
    private long homePhotoBytes(int category){
        if(homePhotoResult==null)return 0;
        java.util.Set<String> ids=category==0?planDuplicates:planSimilar;long bytes=0;
        for(SmartMediaScan.Item item:homePhotoResult.groups.get(category))if(ids.contains(item.uri.toString())&&!item.protectedItem)bytes+=item.bytes;
        return bytes;
    }
    private long homePlanVideoBytes(){long bytes=0;if(homeVideoResult!=null)for(SmartMediaScan.Item i:homeVideoResult.groups.get(1))if(!i.protectedItem&&planVideos.contains(i.uri.toString()))bytes+=i.bytes;return bytes;}
    private long homePhotoBytes(){return homePhotoBytes(0)+homePhotoBytes(3)+homePlanVideoBytes();}
    private void startHomeQuickScan(){
        if(homePlanSheet==null||!homePlanVisible||homeFinalReview||requestingScan||runningScan!=null||dupTrashPending||verifyingCleanup||homePlanCount()!=0)return;
        homePhotoCategory=HomePlanPolicy.QUICK_SCAN;homePlanVisible=false;homeReviewOrigin=false;agentTaskOrigin=false;clearScanRequest();requestSmartScan();
    }
    private void openHomePhotos(int category){
        if(requestingScan||runningScan!=null)return;
        homePlanVisible=false;homePhotoCategory=category;homeReviewOrigin=false;agentTaskOrigin=false;
        dupPage=0;realSimilarPage=0;dupAll=false;similarAll=false;
        if(category==3){realVideoPage=0;realVideoSort=0;if(homeVideoResult!=null&&HomePlanPolicy.sameAccess(homeVideoMask,ToolAccess.mediaMask(this),2)&&ToolAccess.has(this,ToolAccess.VIDEOS)){scanResult=homeVideoResult;populateHomePhotoSelection();return;}
            homeVideoResult=null;planVideos.clear();planVideoKeep.clear();dupAfterScan=false;similarAfterScan=false;videoAfterScan=true;shotAfterScan=false;requestSmartScan();return;}
        if(homePhotoResult!=null&&HomePlanPolicy.sameAccess(homePhotoMask,ToolAccess.mediaMask(this),1)&&ToolAccess.has(this,ToolAccess.PHOTOS)){scanResult=homePhotoResult;populateHomePhotoSelection();return;}
        homePhotoResult=null;planDuplicates.clear();planSimilar.clear();planSimilarKeep.clear();
        dupAfterScan=category==1;similarAfterScan=category==2;videoAfterScan=false;shotAfterScan=false;requestSmartScan();
    }
    private void showHomeDuplicateGroup(SmartMediaScan.DuplicateGroup group,int page){
        homePhotoPreview=true;int generation=nextThumbGeneration(),perPage=18,pages=Math.max(1,(group.items.size()+perPage-1)/perPage);
        int p=Math.max(0,Math.min(page,pages-1));LinearLayout root=column(),body=scanBody(root);body.setPadding(0,dp(5),0,dp(8));
        add(body,txt(group.items.size()+" "+tr("identical photos"),20,INK,700),-1,-2);space(body,5);add(body,txt("One verified copy kept in this group",12,GRAY,500),-1,-2);space(body,12);
        TextView count=txt("",13,GRAY,500);Runnable update=()->count.setText(realDupSelected.size()+" "+tr("selected")+" · "+scanBytes(duplicateSelectedBytes()));
        int end=Math.min(group.items.size(),(p+1)*perPage);for(int i=p*perPage;i<end;i+=3){LinearLayout tiles=row();tiles.setGravity(Gravity.TOP);for(int j=0;j<3;j++){if(j>0)gap(tiles,6);int n=i+j;if(n<end)tiles.addView(duplicateTile(group.items.get(n),generation,update),new LinearLayout.LayoutParams(0,-2,1));else tiles.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));}add(body,tiles,-1,-2);space(body,8);}
        if(pages>1){LinearLayout pager=row();TextView prev=centered("Previous",13,BLUE,600),next=centered("Next",13,BLUE,600);tap(prev,WHITE,12,()->showHomeDuplicateGroup(group,p-1));prev.setEnabled(p>0);tap(next,WHITE,12,()->showHomeDuplicateGroup(group,p+1));next.setEnabled(p+1<pages);weight(pager,prev);weight(pager,centered((p+1)+" / "+pages,13,GRAY,500));weight(pager,next);add(body,pager,-1,dp(48));}
        update.run();add(root,count,-1,-2);space(root,7);homeAction(root,"Done",true,this::populateHomeGallery);presentHomeWorkspace(root,"Duplicate group",true,false);
    }
    private void showHomeComparison(SimilarPhotoScan.Group group,int index){
        java.util.List<SmartMediaScan.Item> alternatives=new java.util.ArrayList<>();for(SmartMediaScan.Item i:group.items)if(i!=group.best)alternatives.add(i);if(alternatives.isEmpty())return;
        int pos=Math.max(0,Math.min(index,alternatives.size()-1)),generation=nextThumbGeneration();homePhotoPreview=true;
        LinearLayout root=column(),body=scanBody(root),pair=row();pair.setGravity(Gravity.TOP);
        for(SmartMediaScan.Item item:new SmartMediaScan.Item[]{group.best,alternatives.get(pos)}){
            if(item!=group.best)gap(pair,8);LinearLayout col=column();android.widget.ImageView img=new android.widget.ImageView(this);img.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);img.setBackground(round(BG,12));img.setClipToOutline(true);
            add(col,img,-1,dp(210));space(col,7);add(col,centered(item==group.best?"Best shot · Keep":scanBytes(item.bytes),13,item==group.best?GREEN:INK,600),-1,-2);
            img.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){public void onViewAttachedToWindow(View v){loadDupThumb(img,item,768,generation);}public void onViewDetachedFromWindow(View v){}});weight(pair,col);
        }add(body,pair,-1,-2);space(body,12);add(body,centered((pos+1)+" / "+alternatives.size(),13,GRAY,500),-1,-2);space(body,8);
        LinearLayout pager=row();TextView prev=centered("Previous",13,BLUE,600),next=centered("Next",13,BLUE,600);tap(prev,WHITE,12,()->showHomeComparison(group,pos-1));prev.setEnabled(pos>0);tap(next,WHITE,12,()->showHomeComparison(group,pos+1));next.setEnabled(pos+1<alternatives.size());weight(pager,prev);weight(pager,next);add(body,pager,-1,dp(48));
        homeAction(root,"Done",true,this::populateHomeGallery);presentHomeWorkspace(root,"Compare photos",true,false);
    }
    private void populateHomeGallery(){homePhotoPreview=false;if(homePhotoCategory==1)showRealDuplicates();else if(homePhotoCategory==2)showRealSimilar();else if(homePhotoCategory==3)showRealVideos();else showHomePlan();}
    private void populateHomePhotoSelection(){
        realDupSelected.clear();realSimilarSelected.clear();realSimilarKeep.clear();
        realDupSelected.addAll(planDuplicates);realSimilarSelected.addAll(planSimilar);realSimilarKeep.addAll(planSimilarKeep);
        if(homePhotoCategory==3){realVideoSelected.clear();realVideoSelected.addAll(planVideos);realVideoKeep.clear();realVideoKeep.addAll(planVideoKeep);showRealVideos();}else if(homePhotoCategory==1)showRealDuplicates();else showRealSimilar();
    }
    private void leaveHomePhotos(boolean save){
        if(homePhotoCategory==HomePlanPolicy.QUICK_SCAN){homePhotoCategory=0;clearScanRequest();scanResult=null;scanVisible=false;scanReviewVisible=false;showHomePlan();return;}
        if(save&&homePhotoCategory==3&&homeVideoResult!=null&&HomePlanPolicy.sameAccess(homeVideoMask,ToolAccess.mediaMask(this),2)&&ToolAccess.has(this,ToolAccess.VIDEOS)){
            planVideos.clear();planVideoKeep.clear();planVideoKeep.addAll(realVideoKeep);for(SmartMediaScan.Item i:homeVideoResult.groups.get(1))if(!i.protectedItem&&!planVideoKeep.contains(i.uri.toString())&&realVideoSelected.contains(i.uri.toString()))planVideos.add(i.uri.toString());
        }else if(save&&homePhotoCategory!=3&&homePhotoResult!=null&&HomePlanPolicy.sameAccess(homePhotoMask,ToolAccess.mediaMask(this),1)&&ToolAccess.has(this,ToolAccess.PHOTOS)){
            if(homePhotoCategory==1){planDuplicates.clear();for(SmartMediaScan.Item i:homePhotoResult.groups.get(0))if(!i.protectedItem&&realDupSelected.contains(i.uri.toString()))planDuplicates.add(i.uri.toString());}
            else{planSimilar.clear();planSimilarKeep.clear();planSimilarKeep.addAll(realSimilarKeep);for(SmartMediaScan.Item i:homePhotoResult.groups.get(3))if(!i.protectedItem&&!planSimilarKeep.contains(i.uri.toString())&&realSimilarSelected.contains(i.uri.toString()))planSimilar.add(i.uri.toString());}
        }
        stopRealVideo();realVideoVisible=false;realVideoPreview=false;realVideoReview=false;realVideoSelected.clear();realVideoKeep.clear();homePhotoCategory=0;clearScanRequest();realDupVisible=false;realDupReview=false;realSimilarVisible=false;realSimilarReview=false;scanVisible=false;scanReviewVisible=false;
        realDupSelected.clear();realSimilarSelected.clear();realSimilarKeep.clear();nextThumbGeneration();if(homeFinalReview)renderHomeFinalReview();else showHomePlan();
    }
    private void showHomeVideoGallery(LinearLayout root,LinearLayout body,int generation){
        add(body,txt(scanBytes(scanResult.bytes(1)),30,INK,700),-1,-2);space(body,4);
        add(body,txt(scanResult.groups.get(1).size()+" "+tr("large videos found"),13,GRAY,400),-1,-2);space(body,15);
        java.util.List<SmartMediaScan.Item> videos=new java.util.ArrayList<>(scanResult.groups.get(1));
        java.util.Comparator<SmartMediaScan.Item> comparator=realVideoSort==0?java.util.Comparator.comparingLong((SmartMediaScan.Item i)->i.bytes):java.util.Comparator.comparingLong((SmartMediaScan.Item i)->i.modified);
        if(realVideoSort!=2)comparator=comparator.reversed();videos.sort(comparator.thenComparing(i->i.uri.toString()));
        String[] sorts={"Largest first","Newest first","Oldest first"};LinearLayout toolbar=row();TextView sort=centered(tr(sorts[realVideoSort])+"  ▾",13,INK,500);sort.setPadding(dp(12),0,dp(12),0);
        tap(sort,WHITE,18,()->privacyDialog().setTitle(tr("Sort videos")).setSingleChoiceItems(new String[]{tr(sorts[0]),tr(sorts[1]),tr(sorts[2])},realVideoSort,(d,i)->{realVideoSort=i;realVideoPage=0;d.dismiss();showRealVideos();}).setNegativeButton(tr("Cancel"),null).show());
        sort.setContentDescription(tr("Sort videos")+", "+tr(sorts[realVideoSort]));add(toolbar,sort,-2,dp(44));toolbar.addView(new View(this),new LinearLayout.LayoutParams(0,1,1f));
        TextView select=txt(realVideoSelected.isEmpty()?(videos.size()>VideoApproval.MAX_BATCH?"Select 100":"Select all"):"Deselect all",13,BLUE,600);
        tap(select,BG,8,()->{if(!realVideoSelected.isEmpty())realVideoSelected.clear();else for(SmartMediaScan.Item i:videos){if(realVideoSelected.size()>=VideoApproval.MAX_BATCH)break;if(!i.protectedItem&&!realVideoKeep.contains(i.uri.toString()))realVideoSelected.add(i.uri.toString());}showRealVideos();});add(toolbar,select,-2,dp(44));addManualToolbar(body,toolbar,sort,select);space(body,10);
        TextView count=txt("",12,GRAY,400),amount=txt("",22,INK,700),save=centered("Save selection",15,Color.WHITE,600);
        Runnable update=()->{count.setText(realVideoSelected.size()+" "+tr("selected"));amount.setText(scanBytes(selectedVideoBytes()));select.setText(tr(realVideoSelected.isEmpty()?(videos.size()>VideoApproval.MAX_BATCH?"Select 100":"Select all"):"Deselect all"));};
        int perPage=12,pages=Math.max(1,(videos.size()+perPage-1)/perPage);realVideoPage=Math.max(0,Math.min(realVideoPage,pages-1));
        if(videos.isEmpty()){LinearLayout empty=card();add(empty,centered("No removable large videos found",16,INK,600),-1,-2);space(empty,6);add(empty,centered("Only accessible videos that pass protection rules are shown.",13,GRAY,400),-1,-2);add(body,empty,-1,-2);}
        int end=Math.min(videos.size(),(realVideoPage+1)*perPage);
        for(int n=realVideoPage*perPage;n<end;n+=2){
            LinearLayout tiles=row();tiles.setGravity(Gravity.TOP);
            for(int col=0;col<2;col++){if(col>0)gap(tiles,10);int index=n+col;if(index>=end){tiles.addView(new View(this),new LinearLayout.LayoutParams(0,1,1f));continue;}
                SmartMediaScan.Item item=videos.get(index);String id=item.uri.toString();
                LinearLayout tile=column();tile.setBackground(round(WHITE,14));tile.setClipToOutline(true);
                FrameLayout visual=new FrameLayout(this);visual.setBackgroundColor(PALE);android.widget.ImageView thumb=new android.widget.ImageView(this);thumb.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);visual.addView(thumb,new FrameLayout.LayoutParams(-1,-1));loadDupThumb(thumb,item,384,generation);
                FrameLayout play=new FrameLayout(this);play.setBackground(round(0x99000000,20));play.addView(new Glyph(this,"play",Color.WHITE),new FrameLayout.LayoutParams(dp(18),dp(18),Gravity.CENTER));visual.addView(play,new FrameLayout.LayoutParams(dp(36),dp(36),Gravity.CENTER));
                visual.setContentDescription(tr("Preview video")+", "+item.name);visual.setOnClickListener(v->showRealVideoPreview(item));
                int width=getResources().getConfiguration().screenWidthDp;add(tile,visual,-1,dp(Math.max(86,Math.min(168,(width-2*UiKit.gutter(this)-10)*3/8))));
                LinearLayout info=column();pad(info,10,6);LinearLayout sizeRow=row();weight(sizeRow,txt(scanBytes(item.bytes),16,INK,700));
                boolean locked=item.protectedItem||realVideoKeep.contains(id);android.widget.CheckBox check=new android.widget.CheckBox(this);check.setButtonTintList(ColorStateList.valueOf(BLUE));check.setChecked(realVideoSelected.contains(id));check.setEnabled(!locked);check.setContentDescription(tr("Select video")+", "+item.name);
                check.setOnCheckedChangeListener((v,checked)->{if(checked){if(locked||realVideoSelected.size()>=VideoApproval.MAX_BATCH){v.setChecked(false);folderToast("Select up to 100 videos at a time");return;}realVideoSelected.add(id);}else realVideoSelected.remove(id);update.run();});add(sizeRow,check,dp(48),dp(48));add(info,sizeRow,-1,-2);
                LinearLayout metadata=row();weight(metadata,txt(videoDuration(item.duration),11,GRAY,400));String date=item.modified>0?new java.text.SimpleDateFormat("MMM d",java.util.Locale.forLanguageTag(prefs.language())).format(new java.util.Date(item.modified)):tr("Unknown");add(metadata,txt(date,11,GRAY,400),-2,-2);add(info,metadata,-1,-2);
                if(locked){space(info,4);add(info,txt("Keep",12,GREEN,600),-1,-2);}add(tile,info,-1,-2);tiles.addView(tile,new LinearLayout.LayoutParams(0,-2,1f));
            }add(body,tiles,-1,-2);space(body,10);
        }
        if(pages>1){LinearLayout pager=row();TextView prev=centered("Previous",13,BLUE,600),next=centered("Next",13,BLUE,600);tap(prev,WHITE,10,()->{realVideoPage--;showRealVideos();});prev.setEnabled(realVideoPage>0);tap(next,WHITE,10,()->{realVideoPage++;showRealVideos();});next.setEnabled(realVideoPage+1<pages);weight(pager,prev);weight(pager,centered((realVideoPage+1)+" / "+pages,13,GRAY,400));weight(pager,next);add(body,pager,-1,dp(48));}
        if(scanResult.partial||scanResult.limited)add(body,txt("Only scanned, accessible videos are listed.",12,GRAY,500),-1,-2);
        LinearLayout safety=row();add(safety,new Glyph(this,"shield",GREEN),dp(16),dp(16));gap(safety,6);weight(safety,txt("Protected videos are excluded.",12,GRAY,400));add(body,safety,-1,-2);space(body,6);
        thinRule(root);space(root,8);LinearLayout footer=row();LinearLayout metric=column();add(metric,count,-1,-2);space(metric,4);add(metric,amount,-1,-2);weight(footer,metric);gap(footer,8);tap(save,BLUE,24,()->leaveHomePhotos(true));save.setPadding(dp(16),0,dp(16),0);add(footer,save,-2,dp(52));add(root,footer,-1,-2);space(root,6);add(root,centered("Nothing is deleted when you save.",11,GRAY,400),-1,-2);update.run();presentHomeWorkspace(root,"Large videos",true,true);
    }
    private void showHomePhotoGroups(LinearLayout root,LinearLayout body,int generation,boolean similar){
        int category=similar?3:0;int groups=similar?scanResult.similarGroups.size():scanResult.duplicates.size();
        add(body,txt(scanBytes(scanResult.bytes(category)),30,INK,700),-1,-2);space(body,4);
        add(body,txt(scanResult.groups.get(category).size()+" "+tr(similar?"similar photos found":"duplicate photos found"),13,GRAY,400),-1,-2);space(body,6);
        add(body,txt(similar?"Best shots kept · Review each alternative":"One verified copy kept in each group",12,GRAY,500),-1,-2);space(body,12);
        LinearLayout section=row();weight(section,txt(groups+" "+tr("groups"),15,INK,600));
        java.util.Set<String> selection=similar?realSimilarSelected:realDupSelected;
        TextView select=txt(similar||!selection.isEmpty()?"Deselect all":"Select recommended",13,BLUE,600);
        tap(select,BG,8,()->{if(similar||!selection.isEmpty())selection.clear();else for(SmartMediaScan.Item i:scanResult.groups.get(0)){if(selection.size()>=DuplicateApproval.MAX_BATCH)break;if(!i.protectedItem)selection.add(i.uri.toString());}if(similar)showRealSimilar();else showRealDuplicates();});select.setMinHeight(dp(48));select.setPadding(dp(8),dp(6),dp(8),dp(6));add(section,select,-2,-2);add(body,section,-1,-2);
        TextView count=txt("",12,GRAY,400),amount=txt("",22,INK,700),save=centered("Save selection",15,Color.WHITE,600);
        Runnable update=()->{count.setText(selection.size()+" "+tr("selected"));amount.setText(scanBytes(similar?similarBytes():duplicateSelectedBytes()));select.setText(tr(similar||!selection.isEmpty()?"Deselect all":"Select recommended"));};
        if(groups==0){LinearLayout empty=card();add(empty,centered(similar?"No similar photo suggestions":"No removable duplicates found",16,INK,600),-1,-2);space(empty,6);add(empty,centered("No files will be removed.",13,GRAY,400),-1,-2);add(body,empty,-1,-2);}
        int pageSize=similar?3:5,pages=Math.max(1,(groups+pageSize-1)/pageSize),page=Math.max(0,Math.min(similar?realSimilarPage:dupPage,pages-1));
        if(similar)realSimilarPage=page;else dupPage=page;
        for(int g=page*pageSize;g<Math.min(groups,(page+1)*pageSize);g++){
            LinearLayout group=column();group.setBackground(round(BG,UiPolish.CARD_RADIUS));pad(group,10,10);LinearLayout top=row();weight(top,txt(tr("Group")+" "+(g+1),15,INK,600));
            java.util.List<SmartMediaScan.Item> items=similar?scanResult.similarGroups.get(g).items:scanResult.duplicates.get(g).items;
            add(top,txt(items.size()+" "+tr("photos"),12,GRAY,400),-2,-2);add(group,top,-1,-2);space(group,9);
            java.util.List<SmartMediaScan.Item> rest=new java.util.ArrayList<>(items);
            if(similar){SimilarPhotoScan.Group sg=scanResult.similarGroups.get(g);add(group,similarImage(sg,sg.best,generation,dp(156),true,update),-1,-2);space(group,8);rest.remove(sg.best);}
            int shown=similar?rest.size():Math.min(18,rest.size());
            for(int start=0;start<shown;start+=3){LinearLayout tiles=row();tiles.setGravity(Gravity.TOP);
                for(int col=0;col<3;col++){if(col>0)gap(tiles,6);int index=start+col;if(index>=shown){tiles.addView(new View(this),new LinearLayout.LayoutParams(0,1,1f));continue;}
                    SmartMediaScan.Item item=rest.get(index);LinearLayout tile=similar?similarImage(scanResult.similarGroups.get(g),item,generation,dp(88),false,update):duplicateTile(item,generation,update);tiles.addView(tile,new LinearLayout.LayoutParams(0,-2,1f));}
                add(group,tiles,-1,-2);space(group,6);}
            if(!similar&&rest.size()>shown){SmartMediaScan.DuplicateGroup dg=scanResult.duplicates.get(g);TextView more=centered("View all in group",13,BLUE,600);tap(more,PALE,10,()->showDuplicateGroup(dg));add(group,more,-1,dp(44));}
            if(similar){SimilarPhotoScan.Group sg=scanResult.similarGroups.get(g);TextView compare=centered("Compare photos",13,BLUE,600);tap(compare,PALE,10,()->compareSimilar(sg,0));add(group,compare,-1,dp(44));}
            add(body,group,-1,-2);space(body,10);
        }
        if(pages>1){LinearLayout pager=row();TextView prev=centered("Previous",13,BLUE,600),next=centered("Next",13,BLUE,600);
            tap(prev,WHITE,10,()->{if(similar){realSimilarPage--;showRealSimilar();}else{dupPage--;showRealDuplicates();}});prev.setEnabled(page>0);
            tap(next,WHITE,10,()->{if(similar){realSimilarPage++;showRealSimilar();}else{dupPage++;showRealDuplicates();}});next.setEnabled(page+1<pages);
            weight(pager,prev);weight(pager,centered((page+1)+" / "+pages,13,GRAY,400));weight(pager,next);add(body,pager,-1,dp(48));}
        if(scanResult.partial||scanResult.limited)add(body,txt("Partial scan results",12,GRAY,500),-1,-2);
        add(body,txt(similar?"Similar photos are not identical. Review each photo before selecting.":"At least one verified copy is kept in each group.",12,GRAY,400),-1,-2);
        thinRule(root);space(root,8);LinearLayout footer=row();LinearLayout metric=column();add(metric,count,-1,-2);space(metric,4);add(metric,amount,-1,-2);weight(footer,metric);gap(footer,8);
        tap(save,BLUE,24,()->leaveHomePhotos(true));save.setPadding(dp(16),0,dp(16),0);add(footer,save,-2,dp(52));add(root,footer,-1,-2);space(root,6);add(root,centered("Nothing is deleted when you save.",11,GRAY,400),-1,-2);update.run();presentHomeWorkspace(root,similar?"Similar photos":"Duplicate photos",true,true);
    }
    private void returnFromHomeReview(){dismissHomePlanSheet();restoreHomeScroll=true;showHome();}
    private void returnFromScan(){if(homePhotoCategory!=0){leaveHomePhotos(false);return;}if(manualDuplicates||manualSimilar||manualVideos||manualShots){showTools();return;}if(agentTaskOrigin)showAgent();else if(homeReviewOrigin)returnFromHomeReview();else showClean();}
    @Override public void onBackPressed() {
        if(fluidAnimating||fluidRefreshing||verifyingCleanup||dupTrashPending||unusedUninstallPending)return;
        if(fluidOverlay!=null){clearFluid();}
        if(launchSplash!=null){splashHandler.removeCallbacks(finishSplash);launchSplash=null;finish();return;}
        if(preparingPhone!=null){overviewHandler.removeCallbacks(finishPreparation);cancelOverview();preparingPhone=null;preparationReady=false;deviceOverview=null;showAgentSetup(false,prefs.autopilot());return;}
        if(onboardingAgent!=null){onboardingAgent.setActive(false);onboardingAgent=null;if(agentSetupFromTab){agentSetupFromTab=false;applyPalette();showAgent();}else showOnboardingAccess(null);return;}
        if(onboardingAccess!=null){if(onboardingAccess.busy())return;super.onBackPressed();return;}
        if(onboardingAutopilot!=null){onboardingAutopilot.setActive(false);onboardingAutopilot=null;showOnboardingUnified();return;}
        if(onboardingUnified!=null){onboardingUnified.setActive(false);onboardingUnified=null;showOnboardingIntro();return;}
        if(onboardingIntro!=null){onboardingIntro.setActive(false);onboardingIntro=null;finish();return;}
        if(requestingScan||agentPermissionPending)return;
        if(dupTrashPending||verifyingCleanup)return;
        if(homePlanRechecking){cancelHomeRecheck();return;}
        if(homePlanVisible){returnFromHomeReview();return;}
        if(downloadsBusy){if(downloadsSignal!=null)downloadsSignal.cancel();return;}
        if(unusedUninstallPending||dupTrashPending||verifyingCleanup)return;
        if(unusedReview){if(manualUnused&&manualUninstallActive){stopManualUninstall();return;}if(unusedSignal!=null){unusedSignal.cancel();unusedSignal=null;unusedGeneration++;}showUnusedApps();return;}
        if(unusedVisible){if(manualUnused){if(manualUninstallActive)stopManualUninstall();else showTools();}else if(agentTaskOrigin)showAgent();else showClean();return;}
        if(downloadsReview){showDownloads();return;}
        if(downloadsVisible){if(manualLargeFiles)showTools();else if(agentTaskOrigin)showAgent();else showClean();return;}
        if(realShotPreview){showRealScreenshots();return;}
        if(realShotReview){if(runningScan!=null){runningScan.cancel();runningScan=null;}showRealScreenshots();return;}
        if(realShotVisible){leaveRealScreenshots();return;}
        if(realVideoPreview){showRealVideos();return;}
        if(realVideoReview){if(runningScan!=null){runningScan.cancel();runningScan=null;}showRealVideos();return;}
        if(realVideoVisible){leaveRealVideos();return;}
        if(realSimilarReview){if(runningScan!=null){runningScan.cancel();runningScan=null;}showRealSimilar();return;}
        if(realSimilarVisible){leaveRealSimilar();return;}
        if(realDupReview){if(runningScan!=null){runningScan.cancel();runningScan=null;}showRealDuplicates();return;}
        if(realDupVisible){leaveRealDuplicates();return;}
        if(scanReviewVisible){showScanResults();return;}
        if(scanVisible){cancelSmartScan();return;}
        if(aboutVisible||policyVisible||termsVisible){openSettings();return;}
        if(feedbackVisible){leaveFeedback();return;}
        if(helpVisible||privacyVisible||permissionsVisible){openSettings();return;}
        if(historyVisible&&historyDetailId!=null){openHistory();return;}
        if(historyVisible){openSettings();return;}
        if(filesVisible || foldersVisible){openProtection();return;}
        if(agentPrefsVisible){leaveAgentPreferences();return;}
        if(protectionVisible){openSettings();return;}
        if(agentSettingsVisible&&settingsVisible&&agentVisible){showAgent();return;}
        if(settingsVisible || storageVisible){returnToDashboard();return;}
        if(completionVisible){if(homeCleanupSummary!=null){if(manualDuplicates)showTools();else returnFromHomeCleanup();return;}if(manualDuplicates||manualSimilar||manualVideos||manualShots||manualLargeFiles||manualUnused)showTools();else leaveCleanupOutcome();return;}
        if(toolsVisible){showAgent();return;}
        if(agentVisible&&agentBusy()){cancelAgentWork();return;}
        if(agentVisible){super.onBackPressed();return;}
        if(cleanVisible){if(agentTaskOrigin)showAgent();else if(homeReviewOrigin)returnFromHomeReview();else showTools();return;}
        super.onBackPressed();
    }
    private void thinRule(LinearLayout parent) {
        View rule=new View(this);rule.setBackgroundColor(UiPolish.palette(dark).divider);add(parent,rule,-1,dp(1));
    }

    private void rememberHomeScroll(){if(dashboardView instanceof HomeDashboard&&dashboardView.isAttachedToWindow())homeScrollY=overviewScroll(dashboardView);}
    private int currentDashboard(){return NavigationPresentation.selected(toolsVisible,agentVisible,cleanVisible);}
    private int navHeight(){return dp(NavigationPresentation.height(getResources().getConfiguration().fontScale));}
    private boolean navigationMotion(){
        return UiKit.motionAllowed(this);
    }
    private void animateDashboardBody(View body){
        if(body==null)return;
        body.animate().cancel();body.setAlpha(1f);body.setTranslationY(0f);
        if(!navigationMotion())return;
        body.setAlpha(.94f);body.setTranslationY(dp(3));
        body.animate().alpha(1f).translationY(0f).setDuration(UiPolish.FAST_MOTION_MS).setInterpolator(UiKit.enterMotion()).start();
    }
    private void animateTabContent(){
        android.view.ViewGroup content=findViewById(android.R.id.content);
        if(content==null||content.getChildCount()==0)return;
        View root=content.getChildAt(0);
        if(root instanceof android.view.ViewGroup){
            android.view.ViewGroup group=(android.view.ViewGroup)root;
            for(int i=0;i<group.getChildCount();i++)if(group.getChildAt(i) instanceof ScrollView){animateDashboardBody(group.getChildAt(i));break;}
        }
    }
    private void switchDashboard(int target){
        if((target==currentDashboard()&&!(target==NavigationPresentation.TOOLS&&cleanVisible))||requestingScan||agentPermissionPending||downloadsBusy||downloadsPicking||unusedUninstallPending||dupTrashPending||verifyingCleanup)return;
        // Do not silently cancel an active Agent request when selecting another tab.
        if(agentBusy()){folderToast("Cancel the current task first");return;}
        navFrom=currentDashboard();
        if(target==NavigationPresentation.AGENT){agentTransition=false;showAgent();}
        else if(target==NavigationPresentation.TOOLS)showTools();
        animateTabContent();
    }
    private void markNavigationRole(View view){
        view.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View host,android.view.accessibility.AccessibilityNodeInfo info){
                super.onInitializeAccessibilityNodeInfo(host,info);info.setClassName(android.widget.Button.class.getName());info.setSelected(host.isSelected());
            }
        });
    }
    private int navFrom=-1;
    private LinearLayout navigation() {
        LinearLayout outer=row();outer.setGravity(Gravity.CENTER);
        FrameLayout capsule=new FrameLayout(this);
        int height=navHeight(), width=dp(NavigationPresentation.capsuleWidth(getResources().getConfiguration().screenWidthDp,getResources().getConfiguration().fontScale));
        GradientDrawable shell=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            dark?new int[]{0xff24262d,0xff14151b}:new int[]{0xfffefeff,0xffedf0f7});
        shell.setCornerRadius(height/2f);shell.setStroke(dp(1),dark?0xff434752:0xffdce3ee);
        capsule.setBackground(shell);capsule.setElevation(dp(3));capsule.setPadding(dp(4),dp(4),dp(4),dp(4));
        add(outer,capsule,width,height);
        int selected=currentDashboard(), previous=navFrom;navFrom=-1;
        LinearLayout track=row();track.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        View indicator=new View(this);GradientDrawable active=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            dark?new int[]{0xff304662,0xff25344a}:new int[]{0xffdeebff,0xffeff5ff});
        active.setCornerRadius(height/2f);active.setStroke(dp(1),dark?0xff475e80:0xffd2e2ff);indicator.setBackground(active);
        for(int target:new int[]{NavigationPresentation.AGENT,NavigationPresentation.TOOLS}){
            View cell=selected==target?indicator:new View(this);track.addView(cell,new LinearLayout.LayoutParams(0,-1,1f));
        }
        capsule.addView(track,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout tabs=row();
        tabs.addView(navItem("Agent","sparkles",NavigationPresentation.AGENT,selected==NavigationPresentation.AGENT),new LinearLayout.LayoutParams(0,-1,1f));
        tabs.addView(navItem("Tools","tools",NavigationPresentation.TOOLS,selected==NavigationPresentation.TOOLS),new LinearLayout.LayoutParams(0,-1,1f));
        capsule.addView(tabs,new FrameLayout.LayoutParams(-1,-1));
        if(indicator.getParent()!=null&&NavigationPresentation.isTab(previous)&&previous!=selected&&navigationMotion()){
            indicator.post(()->{if(!indicator.isAttachedToWindow()||indicator.getWidth()==0)return;
                float sign=(selected==NavigationPresentation.AGENT?1f:-1f)*(tabs.getLayoutDirection()==View.LAYOUT_DIRECTION_RTL?-1f:1f);
                indicator.setTranslationX(sign*indicator.getWidth());indicator.animate().translationX(0f).setDuration(220).setInterpolator(UiKit.enterMotion()).start();
            });
        }
        return outer;
    }
    private LinearLayout navItem(String label,String icon,int target,boolean active) {
        LinearLayout l=column();l.setGravity(Gravity.CENTER);l.setMinimumHeight(dp(NavigationPresentation.TOUCH_TARGET));
        int tint=active?(dark?0xff82b4ff:0xff0759d7):INK;
        add(l,new Glyph(this,icon,tint),dp(22),dp(22));add(l,new View(this),1,dp(2));
        TextView name=centered(label,11,tint,active?700:500);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);name.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);add(l,name,-1,-2);
        l.setBackground(UiKit.ripple(this,Color.TRANSPARENT,32,dark));l.setClickable(true);l.setFocusable(true);l.setSelected(active);
        l.setOnClickListener(w->{if(active&&!(target==NavigationPresentation.TOOLS&&cleanVisible))return;w.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);switchDashboard(target);});
        l.setContentDescription(tr(label)+(active?", selected":""));markNavigationRole(l);return l;
    }

    private static final class Glyph extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String type; private final int tint;
        Glyph(Context c,String type,int tint){super(c);this.type=type;this.tint=tint;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        private void path(Canvas c,float... xy){Path a=new Path();a.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)a.lineTo(xy[i],xy[i+1]);c.drawPath(a,p);}
        @Override protected void onDraw(Canvas c){
            float s=Math.min(getWidth(),getHeight())/24f; c.save();
            c.translate((getWidth()-s*24)/2,(getHeight()-s*24)/2);c.scale(s,s);
            p.setColor(tint);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(UiPolish.ICON_STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
            switch(type){
                case "home": path(c,3,11,12,3,21,11,21,21,3,21,3,11);path(c,9,21,9,14,15,14,15,21);break;
                case "sparkles":{
                    Path a=new Path();a.moveTo(11,2);a.quadTo(13,9,20,11);a.quadTo(13,13,11,20);a.quadTo(9,13,2,11);a.quadTo(9,9,11,2);c.drawPath(a,p);c.drawCircle(20,4,2,p);break;}
                case "bot": c.drawRoundRect(new RectF(4,7,20,19),4,4,p);path(c,12,7,12,3);
                    p.setStyle(Paint.Style.FILL);c.drawCircle(9,13,1.3f,p);c.drawCircle(15,13,1.3f,p);break;
                case "tools": for(int i=0;i<2;i++)for(int j=0;j<2;j++)c.drawCircle(6+i*12,6+j*12,3.4f,p);break;
                case "tool_swipe": c.drawRoundRect(new RectF(7,4,21,20),3,3,p);path(c,4,7,3,7,3,21,17,21);path(c,10,15,13,12,16,15,18,13);c.drawCircle(11,9,1,p);break;
                case "tool_speaker": path(c,3,9,7,9,12,5,12,19,7,15,3,15,3,9);c.drawArc(new RectF(8,7,19,17),-55,110,false,p);c.drawArc(new RectF(5,3,23,21),-55,110,false,p);break;
                case "tool_speed": c.drawArc(new RectF(3,3,21,21),145,250,false,p);path(c,12,12,17,7);c.drawCircle(12,12,1.3f,p);path(c,8,18,16,18);break;
                case "crown":path(c,2,6,7,11,12,4,17,11,22,6,19,17,5,17,2,6);path(c,5,21,19,21);break;
                case "back":path(c,15,5,8,12,15,19);break;
                case "copy": c.drawRoundRect(new RectF(7,7,21,21),3,3,p);path(c,17,3,3,3,3,17);break;
                case "images": c.drawRoundRect(new RectF(3,4,21,20),3,3,p);c.drawCircle(8,9,1.6f,p);path(c,4,17,10,12,14,16,17,13,21,17);break;
                case "apps": for(int i=0;i<2;i++)for(int j=0;j<2;j++)c.drawRoundRect(new RectF(3+i*10,3+j*10,10+i*10,10+j*10),2,2,p);break;
                case "document":path(c,5,2,14,2,20,8,20,22,5,22,5,2);path(c,14,2,14,8,20,8);path(c,8,13,17,13);path(c,8,17,17,17);break;
                case "storage_drive":path(c,3,10,6,4,18,4,21,10,21,20,3,20,3,10);path(c,3,12,21,12);c.drawCircle(7,16,1,p);break;
                case "phone":c.drawRoundRect(new RectF(6,2,18,22),3,3,p);path(c,10,18,14,18);break;
                case "heart":{
                    Path a=new Path();a.moveTo(12,21);a.cubicTo(8,17,2,13,2,8);a.cubicTo(2,2,9,1,12,6);
                    a.cubicTo(15,1,22,2,22,8);a.cubicTo(22,13,16,17,12,21);a.close();c.drawPath(a,p);break;}
                case "bolt":path(c,13,2,4,13,11,13,9,22,20,10,13,10,13,2);break;
                case "plus":path(c,12,4,12,20);path(c,4,12,20,12);break;
                case "more":p.setStyle(Paint.Style.FILL);for(int i=0;i<3;i++)c.drawCircle(12,5+i*7,1.6f,p);break;
                case "users":c.drawCircle(9,7,3.4f,p);c.drawArc(new RectF(2,12,16,25),180,180,false,p);c.drawArc(new RectF(14,3,21,10),-90,180,false,p);c.drawArc(new RectF(14,12,23,24),-90,90,false,p);break;
                case "activity":path(c,2,12,6,12,9,5,13,19,16,12,22,12);break;
                case "cloud_off":path(c,3,3,21,21);c.drawArc(new RectF(2,9,12,19),80,200,false,p);c.drawArc(new RectF(7,3,19,15),180,160,false,p);path(c,18,10,21,12,22,15,20,18);path(c,6,19,15,19);break;
                case "database":c.drawOval(new RectF(4,2,20,9),p);path(c,4,5,4,19);path(c,20,5,20,19);c.drawArc(new RectF(4,9,20,16),0,180,false,p);c.drawArc(new RectF(4,15,20,22),0,180,false,p);break;
                case "download":path(c,12,3,12,15,7,10);path(c,12,15,17,10);path(c,3,16,3,21,21,21,21,16);break;
                case "trash":path(c,3,6,21,6);path(c,9,6,9,3,15,3,15,6);path(c,5,6,6,21,18,21,19,6);path(c,10,10,10,17);path(c,14,10,14,17);break;
                case "headphones":c.drawArc(new RectF(3,2,21,20),180,180,false,p);c.drawRoundRect(new RectF(3,11,8,20),2,2,p);c.drawRoundRect(new RectF(16,11,21,20),2,2,p);break;
                case "search":c.drawCircle(10,10,6.5f,p);path(c,15,15,21,21);break;
                case "close":path(c,6,6,18,18);path(c,18,6,6,18);break;
                case "chevron_up":path(c,5,15,12,8,19,15);break;
                case "chevron_down":path(c,5,9,12,16,19,9);break;
                case "feedback":path(c,3,3,21,3,21,17,9,17,3,21,3,3);path(c,7,8,17,8);path(c,7,12,14,12);break;
                case "lightbulb":c.drawArc(new RectF(5,2,19,16),155,230,false,p);path(c,6,11,9,16,9,18,15,18,15,16,18,11);path(c,10,21,14,21);break;
                case "bug":c.drawRoundRect(new RectF(7,7,17,21),5,5,p);c.drawArc(new RectF(9,2,15,9),180,180,false,p);path(c,12,9,12,21);path(c,3,7,7,11);path(c,17,11,21,7);path(c,3,14,7,14);path(c,17,14,21,14);path(c,3,21,7,17);path(c,17,17,21,21);break;
                case "send":path(c,3,3,22,12,3,21,7,12,3,3);path(c,7,12,22,12);break;
                case "refresh":c.drawArc(new RectF(3,3,21,21),-75,290,false,p);path(c,21,4,21,10,15,10);break;
                case "share":c.drawCircle(5,12,2.5f,p);c.drawCircle(19,5,2.5f,p);c.drawCircle(19,19,2.5f,p);path(c,7.5f,10.8f,16.5f,6.2f);path(c,7.5f,13.2f,16.5f,17.8f);break;
                case "mail":c.drawRoundRect(new RectF(3,5,21,19),2,2,p);path(c,3,7,12,13,21,7);break;
                case "fingerprint":c.drawArc(new RectF(3,2,21,20),190,205,false,p);c.drawArc(new RectF(6,5,18,17),180,190,false,p);c.drawArc(new RectF(9,8,15,14),180,180,false,p);path(c,12,11,12,16,10,21);path(c,16,13,16,18,14,22);path(c,6,12,6,16,4,19);break;
                case "scan":path(c,3,8,3,3,8,3);path(c,16,3,21,3,21,8);path(c,21,16,21,21,16,21);path(c,8,21,3,21,3,16);path(c,5,12,19,12);break;
                case "screenshot":c.drawRoundRect(new RectF(5,2,19,22),3,3,p);path(c,8,10,8,7,11,7);path(c,13,7,16,7,16,10);path(c,16,14,16,17,13,17);path(c,11,17,8,17,8,14);break;
                case "folder_down":path(c,3,5,10,5,12,8,21,8,21,21,3,21,3,5);path(c,12,10,12,17,8,13);path(c,12,17,16,13);break;
                case "file_x":path(c,5,2,14,2,20,8,20,22,5,22,5,2);path(c,14,2,14,8,20,8);path(c,9,12,15,18);path(c,15,12,9,18);break;
                case "folder":path(c,3,5,10,5,12,8,21,8,21,20,3,20,3,5);break;
                case "folder_lock":path(c,3,18,3,5,10,5,12,8,21,8,21,12);
                    path(c,3,18,10,18);c.drawRoundRect(new RectF(13,15,22,22),2,2,p);c.drawArc(new RectF(15,10,20,18),180,180,false,p);break;
                case "file_lock":path(c,5,2,14,2,20,8,20,11);path(c,14,2,14,8,20,8);path(c,5,2,5,22,10,22);
                    c.drawRoundRect(new RectF(13,15,22,22),2,2,p);c.drawArc(new RectF(15,10,20,18),180,180,false,p);break;
                case "clock":c.drawCircle(12,12,9,p);path(c,12,6,12,12,16,14);break;
                case "chevron":path(c,9,5,16,12,9,19);break;
                case "select_arrows":path(c,8,9,12,5,16,9);path(c,8,15,12,19,16,15);break;
                case "check":path(c,5,12,10,17,20,7);break;
                case "sun":c.drawCircle(12,12,4.5f,p);for(int i=0;i<8;i++){double a=i*Math.PI/4;float x=(float)Math.cos(a),y=(float)Math.sin(a);c.drawLine(12+8*x,12+8*y,12+10*x,12+10*y,p);}break;
                case "moon":{
                    Path a=new Path();a.moveTo(13,2);a.cubicTo(3,1,0,14,7,19);a.cubicTo(14,25,22,18,22,12);
                    a.cubicTo(15,16,8,9,13,2);a.close();c.drawPath(a,p);break;}
                case "language":path(c,2,5,13,5);path(c,7,2,7,5);path(c,4,8,10,14);path(c,11,5,10,10,3,16);
                    path(c,12,21,17,9,22,21);path(c,14,17,20,17);break;
                case "bell":{
                    Path a=new Path();a.moveTo(5,17);a.lineTo(6,14);a.lineTo(6,9);a.cubicTo(6,1,18,1,18,9);
                    a.lineTo(18,14);a.lineTo(20,17);a.close();c.drawPath(a,p);path(c,10,20,12,22,14,20);break;}
                case "history":c.drawArc(new RectF(3,3,21,21),-135,290,false,p);path(c,3,3,3,9,9,9);path(c,12,6,12,12,16,14);break;
                case "lock":c.drawRoundRect(new RectF(4,10,20,22),3,3,p);c.drawArc(new RectF(7,2,17,15),180,180,false,p);path(c,12,15,12,18);break;
                case "help":c.drawCircle(12,12,10,p);c.drawArc(new RectF(8,5,16,12),180,235,false,p);path(c,12,12,12,14);p.setStyle(Paint.Style.FILL);c.drawCircle(12,17,1,p);break;
                case "message":path(c,3,3,21,3,21,17,9,17,3,21,3,3);path(c,7,8,17,8);path(c,7,12,14,12);break;
                case "star":{
                    Path a=new Path();for(int i=0;i<10;i++){double ang=Math.PI*i/5-Math.PI/2;float r=i%2==0?10:4.8f;float x=12+r*(float)Math.cos(ang),y=12+r*(float)Math.sin(ang);if(i==0)a.moveTo(x,y);else a.lineTo(x,y);}a.close();c.drawPath(a,p);break;}
                case "document_check":path(c,5,2,14,2,20,8,20,22,5,22,5,2);path(c,14,2,14,8,20,8);path(c,8,14,11,17,17,11);break;
                case "info":c.drawCircle(12,12,10,p);path(c,12,11,12,17);p.setStyle(Paint.Style.FILL);c.drawCircle(12,7,1.2f,p);break;
                case "play":path(c,8,4,20,12,8,20,8,4);break;
                case "video": c.drawRoundRect(new RectF(3,6,16,18),3,3,p);path(c,16,10,21,7,21,17,16,14);break;
                case "compress":path(c,3,3,9,9,9,4);path(c,9,9,4,9);path(c,21,3,15,9,20,9);path(c,15,9,15,4);path(c,3,21,9,15,4,15);path(c,9,15,9,20);path(c,21,21,15,15,15,20);path(c,15,15,20,15);break;
                case "selected": p.setStyle(Paint.Style.FILL);c.drawCircle(12,12,11,p);p.setStyle(Paint.Style.STROKE);p.setColor(Color.WHITE);path(c,7,12,10.5f,15.5f,17,9);break;
                case "unselected": c.drawCircle(12,12,10,p);break;
                case "right":path(c,4,12,20,12);path(c,14,6,20,12,14,18);break;
                case "agent_menu":path(c,3,8,21,8);path(c,3,15,15,15);break;
                case "new_chat":path(c,14,4,4,4,4,20,20,20,20,11);path(c,11,13,13,8,19,2,22,5,16,11,11,13);break;
                case "arrow_up":path(c,12,20,12,4);path(c,5,11,12,4,19,11);break;
                case "up":path(c,6,18,18,6);path(c,10,6,18,6,18,14);break;
                case "shield":path(c,12,2,21,6,20,14,17,19,12,22,7,19,4,14,3,6,12,2);path(c,8,12,11,15,16,9);break;
                case "settings":{
                    Path a=new Path();for(int i=0;i<32;i++){double ang=Math.PI*2*i/32;float r=(i%4==0||i%4==3)?8:10;float x=12+r*(float)Math.cos(ang),y=12+r*(float)Math.sin(ang);if(i==0)a.moveTo(x,y);else a.lineTo(x,y);}a.close();c.drawPath(a,p);c.drawCircle(12,12,3.4f,p);break;}
                default:break;
            }
            c.restore();
        }
    }
}
