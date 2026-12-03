package com.clenova.app;

import android.app.Activity;
import android.app.Dialog;
import android.animation.ValueAnimator;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

/** Shared workspace host: opaque full-screen pages or resizable modal sheets. */
final class AgentSmartSheet extends Dialog {
    private final Activity activity;
    private final boolean motion;
    private final int kind;
    private final FrameLayout root,handle;
    private final View shade;
    private final UiPolish.Palette colors;
    private final LinearLayout panel,body,header;
    private final ScrollView scroll;
    private final TextView expand,heading,closeControl;
    private final String expandLabel,collapseLabel;
    private View workspace,blockingOverlay,bodyFooter,overlayAnimationTarget;
    private Runnable workspaceBack;
    private String workspaceTitle;
    private final java.util.LinkedHashMap<String,Boolean> workspaceDetents=new java.util.LinkedHashMap<>();
    private final float density;
    private ValueAnimator animation;
    private boolean expanded,closing,workspaceLocked,fullScreen,opened,dragging,touchActive;
    private float startY,startX;
    private int startHeight;
    private final int touchSlop;
    private ViewTreeObserver.OnPreDrawListener entry;
    private boolean entering,dispatchingBack,manualToolPeek;
    AgentSmartSheet(Activity activity,int kind,String title,boolean dark,boolean motion,boolean expanded,String expandLabel,String collapseLabel,String closeLabel){
        super(activity);this.expandLabel=expandLabel;this.collapseLabel=collapseLabel;this.activity=activity;this.kind=kind;this.motion=motion;this.expanded=expanded;density=activity.getResources().getDisplayMetrics().density;touchSlop=ViewConfiguration.get(activity).getScaledTouchSlop();
        requestWindowFeature(Window.FEATURE_NO_TITLE);setCancelable(true);setCanceledOnTouchOutside(false);
        colors=UiPolish.palette(dark);
        root=new FrameLayout(activity);root.setBackgroundColor(Color.TRANSPARENT);
        shade=new View(activity);shade.setBackgroundColor(0x550d1724);shade.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);root.addView(shade,new FrameLayout.LayoutParams(-1,-1));shade.setOnClickListener(v->{if(canInteract())close();});
        panel=new LinearLayout(activity){@Override public boolean onInterceptTouchEvent(MotionEvent e){return workspaceLocked||entering||closing||super.onInterceptTouchEvent(e);}@Override public boolean onTouchEvent(MotionEvent e){return workspaceLocked||entering||closing||super.onTouchEvent(e);}@Override public boolean dispatchKeyEvent(KeyEvent e){return workspaceLocked||entering||closing||super.dispatchKeyEvent(e);}};panel.setOrientation(LinearLayout.VERTICAL);panel.setClickable(true);
        GradientDrawable shell=new GradientDrawable();shell.setColor(colors.card);float radius=dp(UiPolish.SHEET_RADIUS);shell.setCornerRadii(new float[]{radius,radius,radius,radius,0,0,0,0});panel.setBackground(shell);panel.setPadding(dp(UiPolish.SHEET_PAD),dp(2),dp(UiPolish.SHEET_PAD),dp(12));
        root.addView(panel,new FrameLayout.LayoutParams(-1,0,Gravity.BOTTOM));panel.setVisibility(View.INVISIBLE);shade.setAlpha(0f);
        handle=new FrameLayout(activity);View bar=new View(activity);GradientDrawable barBg=new GradientDrawable();barBg.setColor(colors.muted);barBg.setCornerRadius(dp(4));bar.setBackground(barBg);bar.setAlpha(.5f);handle.addView(bar,new FrameLayout.LayoutParams(dp(38),dp(4),Gravity.CENTER));panel.addView(handle,new LinearLayout.LayoutParams(-1,dp(UiPolish.ICON_TARGET)));
        handle.setContentDescription(expanded?collapseLabel:expandLabel);handle.setFocusable(true);handle.setOnClickListener(v->{if(canInteract()&&animation==null)snap(!this.expanded,true);});
        header=new LinearLayout(activity);header.setGravity(Gravity.CENTER_VERTICAL);
        heading=new TextView(activity);heading.setText(title);if(android.os.Build.VERSION.SDK_INT>=28)heading.setAccessibilityHeading(true);UiKit.typography(heading,19,colors.ink,700);header.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        expand=control(activity,"⌃",colors);header.addView(expand,new LinearLayout.LayoutParams(dp(48),dp(48)));expand.setOnClickListener(v->{if(canInteract()&&animation==null&&!touchActive)snap(!this.expanded,true);});
        closeControl=control(activity,"×",colors);closeControl.setContentDescription(closeLabel);closeControl.setOnClickListener(v->close());header.addView(closeControl,new LinearLayout.LayoutParams(dp(48),dp(48)));panel.addView(header,new LinearLayout.LayoutParams(-1,-2));
        scroll=new ScrollView(activity);scroll.setFillViewport(false);scroll.setVerticalScrollBarEnabled(false);body=new LinearLayout(activity);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(0,dp(8),0,dp(12));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        handle.setOnTouchListener((v,e)->{
            if(!canInteract()||fullScreen)return true;
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    if(animation!=null)return true;
                    touchActive=true;dragging=false;startY=e.getRawY();startX=e.getRawX();startHeight=currentHeight();return true;
                case MotionEvent.ACTION_POINTER_DOWN:
                    touchActive=false;dragging=false;snap(expanded,true);return true;
                case MotionEvent.ACTION_MOVE:
                    if(!touchActive)return true;
                    float dy=e.getRawY()-startY,dx=e.getRawX()-startX;
                    if(!dragging){int gesture=SmartSheetPolicy.gesture(dx,dy,touchSlop);if(gesture<0){touchActive=false;snap(expanded,true);return true;}dragging=gesture>0;}
                    if(dragging)setHeight(SmartSheetPolicy.dragHeight(startHeight,dy,dp(100),fullHeight()));
                    return true;
                case MotionEvent.ACTION_UP:
                    if(!touchActive)return true;
                    touchActive=false;
                    float delta=e.getRawY()-startY;
                    boolean moved=dragging;dragging=false;
                    if(!moved){v.performClick();return true;}
                    int target=SmartSheetPolicy.target(expanded,delta,Math.max(dp(48),touchSlop*2));
                    if(target==0)close();else snap(target==2,true);return true;
                case MotionEvent.ACTION_CANCEL:
                    touchActive=false;dragging=false;snap(expanded,true);return true;
                default:return true;
            }
        });
        root.addOnLayoutChangeListener((v,l,t,r,bottom,ol,ot,or,ob)->{
            if(!fullScreen&&opened&&!closing&&(bottom-t!=ob-ot||r-l!=or-ol)&&bottom>t&&r>l){
                touchActive=false;dragging=false;settleEntry();snap(expanded,false);
            }
        });
        setContentView(root);
        Window window=getWindow();if(window!=null){window.setBackgroundDrawableResource(android.R.color.transparent);window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);window.setWindowAnimations(0);window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);window.setLayout(-1,-1);}
        setOnShowListener(d->{
            Window w=getWindow();if(w!=null)w.setLayout(-1,-1);
            if(fullScreen){opened=true;panel.setVisibility(View.VISIBLE);panel.setTranslationY(0);return;}
            removeEntry();
            entry=()->{
                if(!isShowing()||closing){removeEntry();return true;}
                if(root.getHeight()<=0||root.getWidth()<=0)return false;
                int height=targetHeight(expanded);
                if(currentHeight()!=height||panel.getHeight()!=height){setHeight(height);return false;}
                removeEntry();opened=true;panel.setVisibility(View.VISIBLE);
                if(!motionAllowed()){panel.setTranslationY(0);shade.setAlpha(1f);return true;}
                entering=true;panel.setTranslationY(height);shade.setAlpha(0f);
                animateOffset(height,0f,0f,1f,UiPolish.STANDARD_MOTION_MS,()->entering=false);
                return true;
            };
            root.getViewTreeObserver().addOnPreDrawListener(entry);
            root.invalidate();
        });
        updateLabels(expandLabel,collapseLabel,handle);
        // Update accessibility labels after each size change.
        expand.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->updateLabels(expandLabel,collapseLabel,handle));
    }
    private void updateLabels(String up,String down,View handle){if(fullScreen)return;String label=expanded?down:up;handle.setContentDescription(label);expand.setContentDescription(label);expand.setText(expanded?"⌄":"⌃");}
    private TextView control(Activity a,String label,UiPolish.Palette colors){TextView v=new TextView(a);v.setText(label);UiKit.typography(v,24,colors.muted,500);v.setGravity(Gravity.CENTER);v.setFocusable(true);return v;}
    private int dp(float n){return Math.round(n*density);}
    private boolean motionAllowed(){return motion&&UiKit.motionAllowed(activity);}
    private boolean canInteract(){return opened&&!entering&&!closing&&!dispatchingBack&&!workspaceLocked&&blockingOverlay==null;}
    private int currentHeight(){return Math.max(0,panel.getLayoutParams().height);}
    private int targetHeight(boolean full){
        int minimum=dp(300);
        if(bodyFooter!=null){bodyFooter.measure(View.MeasureSpec.makeMeasureSpec(Math.max(0,root.getWidth()-panel.getPaddingLeft()-panel.getPaddingRight()),View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));minimum=Math.max(minimum,bodyFooter.getMeasuredHeight()+dp(220));}
        if(full)return fullHeight();
        if(manualToolPeek){
            float font=activity.getResources().getConfiguration().fontScale;
            return SmartSheetPolicy.manualToolPeek(root.getHeight(),Math.max(minimum,dp(font>=1.3f?458:410)),font>=1.3f);
        }
        return SmartSheetPolicy.initial(kind,root.getHeight(),minimum);
    }
    private void removeEntry(){if(entry!=null){if(root.getViewTreeObserver().isAlive())root.getViewTreeObserver().removeOnPreDrawListener(entry);entry=null;}}
    private void settleEntry(){if(entering){cancelAnimation();entering=false;panel.setTranslationY(0);shade.setAlpha(1f);}}
    private void animateOffset(float from,float to,float shadeFrom,float shadeTo,int duration,Runnable done){
        cancelAnimation();
        ValueAnimator next=ValueAnimator.ofFloat(0f,1f);animation=next;next.setDuration(duration);
        next.setInterpolator(to>from?UiKit.exitMotion():UiKit.enterMotion());
        next.addUpdateListener(a->{float fraction=(float)a.getAnimatedValue();panel.setTranslationY(from+(to-from)*fraction);shade.setAlpha(shadeFrom+(shadeTo-shadeFrom)*fraction);});
        next.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator a){if(animation!=next)return;animation=null;done.run();}});
        next.start();
    }
    /** Select before show(): the page occupies the complete usable window without drag detents.
     * Keep the existing back/approval callbacks and overlay host. */
    void useFullScreen(String backLabel){
        if(fullScreen)return;
        fullScreen=true;expanded=true;removeEntry();settleEntry();cancelAnimation();panel.setVisibility(View.VISIBLE);panel.setTranslationY(0);
        shade.setVisibility(View.GONE);root.setBackgroundColor(colors.card);panel.setBackgroundColor(colors.card);
        panel.setPadding(dp(UiPolish.gutter(activity.getResources().getConfiguration().screenWidthDp)),dp(8),dp(UiPolish.gutter(activity.getResources().getConfiguration().screenWidthDp)),dp(12));
        handle.setVisibility(View.GONE);handle.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        hideExpandControl();closeControl.setText("‹");closeControl.setContentDescription(backLabel);
        header.removeView(closeControl);header.addView(closeControl,0,new LinearLayout.LayoutParams(dp(48),dp(48)));
        panel.setLayoutParams(new FrameLayout.LayoutParams(-1,-1,Gravity.TOP));
        // Opaque window prevents the previous workspace showing through during a resize.
        Window w=getWindow();if(w!=null)w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(colors.card));
    }
    void addHeaderAction(String icon,String label,Runnable action){
        UiPolish.Palette colors=UiPolish.palette(UiKit.dark(activity,new AppPreferences(activity).appearance()));
        header.addView(UiKit.headerIcon(activity,icon,label,colors.accent,UiKit.dark(activity,new AppPreferences(activity).appearance()),()->{if(canInteract()&&isShowing())action.run();}),1,new LinearLayout.LayoutParams(dp(48),dp(48)));
    }
    void setWorkspaceLocked(boolean locked){workspaceLocked=locked;panel.setDescendantFocusability(locked||blockingOverlay!=null?ViewGroup.FOCUS_BLOCK_DESCENDANTS:ViewGroup.FOCUS_AFTER_DESCENDANTS);if(locked){touchActive=false;dragging=false;settleEntry();cancelAnimation();panel.setTranslationY(0);snap(expanded,false);panel.clearFocus();}closeControl.setVisibility(locked?View.GONE:View.VISIBLE);panel.getChildAt(0).setEnabled(!locked);expand.setEnabled(!locked);if(workspace!=null)workspace.setImportantForAccessibility(locked?View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS:View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);else scroll.setImportantForAccessibility(locked?View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS:View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);if(bodyFooter!=null)bodyFooter.setImportantForAccessibility(locked?View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS:View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);}
    void setWorkspaceBackLabel(String label){
        closeControl.setText("‹");closeControl.setContentDescription(label);
        header.removeView(closeControl);header.addView(closeControl,0,new LinearLayout.LayoutParams(dp(48),dp(48)));
    }
    void setWorkspace(String title,View content,Runnable back,boolean full){
        setWorkspaceLocked(false);
        clearBlockingOverlay();
        if(bodyFooter!=null){panel.removeView(bodyFooter);bodyFooter=null;}
        if(workspace!=null)panel.removeView(workspace);else panel.removeView(scroll);
        boolean newWorkspace=!title.equals(workspaceTitle);
        if(newWorkspace){touchActive=false;dragging=false;}
        if(newWorkspace&&workspaceTitle!=null){
            workspaceDetents.put(workspaceTitle,expanded);
            if(workspaceDetents.size()>48)workspaceDetents.remove(workspaceDetents.keySet().iterator().next());
        }
        workspace=content;workspaceBack=back;workspaceTitle=title;heading.setText(title);panel.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        if(!fullScreen){
            boolean target=SmartSheetPolicy.workspaceExpanded(expanded,full,newWorkspace,workspaceDetents.get(title));
            if(!opened){expanded=target;updateLabels(expandLabel,collapseLabel,handle);}
            else if(target!=expanded)snap(target,true);
            else if(!dragging&&!entering&&animation==null)snap(expanded,false);
        }
    }
    void showBlockingOverlay(View content){
        clearBlockingOverlay();
        touchActive=false;dragging=false;settleEntry();cancelAnimation();
        if(opened&&!fullScreen)snap(expanded,false);
        FrameLayout layer=new FrameLayout(activity);layer.setBackgroundColor(0x990d1724);layer.setClickable(true);layer.setFocusable(true);
        ScrollView scrollBox=new ScrollView(activity);scrollBox.setVerticalScrollBarEnabled(false);scrollBox.setFillViewport(false);
        scrollBox.addView(content,new ScrollView.LayoutParams(-1,-2));
        int width=Math.min(dp(390),Math.max(dp(1),activity.getResources().getDisplayMetrics().widthPixels-dp(32)));
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(width,-2,Gravity.CENTER);p.setMargins(dp(16),dp(12),dp(16),dp(12));
        layer.addView(scrollBox,p);blockingOverlay=layer;panel.clearFocus();panel.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);panel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        root.addView(layer,new FrameLayout.LayoutParams(-1,-1));layer.requestFocus();
        if(motionAllowed()){overlayAnimationTarget=scrollBox;scrollBox.setAlpha(0f);scrollBox.setScaleX(.96f);scrollBox.setScaleY(.96f);scrollBox.animate().alpha(1).scaleX(1).scaleY(1).setDuration(UiPolish.STANDARD_MOTION_MS).start();}
    }
    FrameLayout effectHost(){return root;}
    void clearBlockingOverlay(){
        if(overlayAnimationTarget!=null){overlayAnimationTarget.animate().cancel();overlayAnimationTarget=null;}
        if(blockingOverlay!=null){root.removeView(blockingOverlay);blockingOverlay=null;panel.setDescendantFocusability(workspaceLocked?ViewGroup.FOCUS_BLOCK_DESCENDANTS:ViewGroup.FOCUS_AFTER_DESCENDANTS);panel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);}
    }
    @Override public void onBackPressed(){close();}
    void useManualToolPeek(){manualToolPeek=true;}
    void useVisibleExpandControl(){
        handle.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        handle.setFocusable(false);
    }
    void restoreExpanded(boolean full){snap(full,false);}
    void hideExpandControl(){expand.setVisibility(View.GONE);expand.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
    /** Optional non-scrolling approval controls. Never replaces the list or changes approval authority. */
    void setBodyFooter(View footer){
        if(workspace!=null)return;
        if(bodyFooter!=null)panel.removeView(bodyFooter);bodyFooter=footer;
        if(footer!=null){panel.addView(footer,new LinearLayout.LayoutParams(-1,-2));footer.setImportantForAccessibility(workspaceLocked?View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS:View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);}
        if(opened&&!fullScreen&&!closing&&!entering&&!touchActive&&animation==null)snap(expanded,false);
    }
    LinearLayout body(){return body;}
    boolean expanded(){return expanded;}
    void resetContent(){body.removeAllViews();}
    private int fullHeight(){return SmartSheetPolicy.full(root.getHeight());}
    private void setHeight(int h){FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)panel.getLayoutParams();if(p.height!=h){p.height=h;panel.setLayoutParams(p);}}
    private void cancelAnimation(){if(animation!=null){ValueAnimator old=animation;animation=null;old.removeAllUpdateListeners();old.removeAllListeners();old.cancel();}}
    private void snap(boolean full,boolean animate){
        if(closing||fullScreen)return;expanded=full;updateLabels(expandLabel,collapseLabel,handle);
        if(!opened||root.getHeight()<=0)return;
        settleEntry();cancelAnimation();
        int end=targetHeight(full),start=currentHeight();
        if(!motionAllowed()||!animate||start==end){setHeight(end);return;}
        ValueAnimator next=ValueAnimator.ofInt(start,end);animation=next;
        next.setDuration(SmartSheetPolicy.duration(Math.abs(end-start),fullHeight()));
        next.setInterpolator(UiKit.enterMotion());
        next.addUpdateListener(a->setHeight((int)a.getAnimatedValue()));
        next.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator a){if(animation==next){animation=null;setHeight(end);}}});
        next.start();
    }
    void close(){
        if(closing||workspaceLocked||dispatchingBack||blockingOverlay!=null||!isShowing())return;
        // Back stays within the existing workspace unless its owner closes it.
        if(workspaceBack!=null){
            touchActive=false;dragging=false;settleEntry();cancelAnimation();dispatchingBack=true;
            try{workspaceBack.run();}finally{dispatchingBack=false;}
            if(!closing&&!fullScreen&&isShowing()&&!entering&&animation==null)snap(expanded,true);
            return;
        }
        closing=true;touchActive=false;dragging=false;removeEntry();cancelAnimation();entering=false;
        if(!fullScreen&&opened&&motionAllowed()&&currentHeight()>0){
            float from=panel.getTranslationY(),end=currentHeight();
            animateOffset(from,end,shade.getAlpha(),0f,SmartSheetPolicy.duration(Math.max(1,Math.round(end-from)),currentHeight()),()->{if(isShowing())dismiss();});
        }else dismiss();
    }
    @Override public void dismiss(){closing=true;removeEntry();clearBlockingOverlay();cancelAnimation();super.dismiss();}
}
