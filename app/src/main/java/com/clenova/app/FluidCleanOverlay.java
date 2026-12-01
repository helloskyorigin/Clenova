package com.clenova.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Signature transparent liquid Aurora; the caller supplies verified IDs and observed progress. */
final class FluidCleanOverlay extends FrameLayout {
    static final String PREFIX="fluid-clean:";
    private static final String ACTION="fluid-clean-action";
    private final TextView message;
    private final Aurora aurora;
    private final boolean motion;
    private final int blue=UiPolish.CTA_BLUE, violet=0xff6558df, green=0xff187344;
    private ValueAnimator dissolve;
    private final ArrayList<View> animated=new ArrayList<>();
    private Runnable done;
    private TextView action;
    private Drawable originalBackground;
    private CharSequence originalText,originalDescription;
    private int originalTextColor;
    private float originalAlpha;
    private boolean originalEnabled;
    private final GradientDrawable buttonFill=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{blue,violet});
    private android.graphics.drawable.LayerDrawable progressFill;
    private android.graphics.drawable.ClipDrawable progressClip;
    private final Rect visibleRect=new Rect();
    FluidCleanOverlay(Context context){this(context,false);}
    FluidCleanOverlay(Context context,boolean legacyPixelMode){
        super(context);
        android.view.accessibility.AccessibilityManager access=context.getSystemService(android.view.accessibility.AccessibilityManager.class);
        motion=ValueAnimator.areAnimatorsEnabled()&&(access==null||!access.isTouchExplorationEnabled());
        setClickable(true);setFocusable(true);
        aurora=new Aurora(context,motion);addView(aurora,new LayoutParams(-1,-1));
        message=new TextView(context);message.setTextColor(UiPolish.palette(UiKit.dark(context,new AppPreferences(context).appearance())).ink);message.setTextSize(12);message.setGravity(Gravity.CENTER);message.setPadding(dp(12),dp(7),dp(12),dp(7));
        boolean dark=UiKit.dark(context,new AppPreferences(context).appearance());GradientDrawable bg=new GradientDrawable();bg.setColor(dark?0xe6172235:0xe6ffffff);bg.setCornerRadius(dp(16));message.setBackground(bg);
        LayoutParams params=new LayoutParams(-2,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);params.topMargin=dp(12);params.leftMargin=dp(12);params.rightMargin=dp(12);addView(message,params);message.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        buttonFill.setCornerRadius(dp(UiPolish.BUTTON_RADIUS));
    }
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    static void mark(View v,String id){v.setTag(PREFIX+id);}
    static void markAction(TextView button){button.setTag(ACTION);}
    private TextView findAction(View v){
        if(v==this)return null;if(v instanceof TextView&&ACTION.equals(v.getTag())&&v.isShown())return (TextView)v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){TextView found=findAction(g.getChildAt(i));if(found!=null)return found;}}return null;
    }
    private void bindAction(){
        if(action!=null||!(getParent() instanceof View))return;
        action=findAction((View)getParent());if(action==null)return;
        originalBackground=action.getBackground();originalText=action.getText();originalDescription=action.getContentDescription();originalTextColor=action.getCurrentTextColor();originalAlpha=action.getAlpha();originalEnabled=action.isEnabled();
        action.setEnabled(false);action.setAlpha(1f);action.setTextColor(Color.WHITE);action.setBackground(buttonFill);
    }
    void status(String label){
        bindAction();message.setText(label);message.setContentDescription(label);message.setVisibility(action==null?VISIBLE:GONE);
        if(action!=null){action.setBackground(buttonFill);action.setText(label);action.setContentDescription(label);buttonFill.setColors(new int[]{blue,violet});}
        aurora.setStrength(.8f);
    }
    void progress(String label,int examined,int total){
        if(total<=0){status(label);return;}
        int pct=(int)(100L*Math.max(0,Math.min(examined,total))/total);
        status(label+" "+pct+"%");float p=pct/100f;
        if(action!=null){if(progressFill==null){GradientDrawable track=new GradientDrawable();track.setColor(0xff6577b0);track.setCornerRadius(dp(UiPolish.BUTTON_RADIUS));GradientDrawable fill=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{blue,violet});fill.setCornerRadius(dp(UiPolish.BUTTON_RADIUS));progressClip=new android.graphics.drawable.ClipDrawable(fill,Gravity.START,android.graphics.drawable.ClipDrawable.HORIZONTAL);progressFill=new android.graphics.drawable.LayerDrawable(new Drawable[]{track,progressClip});}action.setBackground(progressFill);progressClip.setLevel(pct*100);action.setContentDescription(label+" "+examined+" / "+total);}
        aurora.setStrength(.55f+.25f*p);
    }
    private void collect(View v,Set<String> ids){
        if(v==this)return;Object tag=v.getTag();if(tag instanceof String&&((String)tag).startsWith(PREFIX)&&ids.contains(((String)tag).substring(PREFIX.length()))){if(animated.size()<24&&v.isShown()&&v.getGlobalVisibleRect(visibleRect))animated.add(v);return;}
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)collect(g.getChildAt(i),ids);}
    }
    void success(View root,Set<String> ids,String label,Runnable finish){success(root,ids,label,false,finish);}
    void success(View root,Set<String> ids,String label,boolean complete,Runnable finish){
        status(label);
        if(ids.isEmpty()){aurora.setStrength(0);finish.run();return;}
        // The button carries the verified count, not an unconditional success claim.
        if(action!=null){action.setText(complete?"✓ Cleaned":label);action.setContentDescription(label);buttonFill.setColors(complete?new int[]{green,green}:new int[]{blue,violet});}
        if(!motion||!isAttachedToWindow()){finish.run();return;}
        collect(root,ids);done=finish;
        dissolve=ValueAnimator.ofFloat(0f,1f);dissolve.setDuration(680);dissolve.setInterpolator(new android.view.animation.DecelerateInterpolator());
        dissolve.addUpdateListener(a->{float t=(Float)a.getAnimatedValue();aurora.setStrength(.8f*(1-t));for(View v:animated){v.setAlpha(1-t);v.setScaleX(1-.14f*t);v.setScaleY(1-.14f*t);}});
        dissolve.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator a){Runnable callback=done;done=null;dissolve=null;if(callback!=null)callback.run();}});
        performHapticFeedback(HapticFeedbackConstants.CONFIRM);dissolve.start();
    }
    void completed(String label,boolean all){
        bindAction();message.setText(label);message.setContentDescription(label);message.setVisibility(action==null?VISIBLE:GONE);
        if(action!=null){action.setText(label);action.setContentDescription(label);buttonFill.setColors(all?new int[]{green,green}:new int[]{blue,violet});}
        aurora.setStrength(0);
    }
    void quietNotice(String label){message.setText(label);message.setContentDescription(label);message.setVisibility(VISIBLE);aurora.setStrength(0);}
    private void restore(){
        for(View v:animated){v.setAlpha(1);v.setScaleX(1);v.setScaleY(1);}animated.clear();
        if(action!=null){action.setBackground(originalBackground);action.setText(originalText);action.setTextColor(originalTextColor);action.setContentDescription(originalDescription);action.setAlpha(originalAlpha);action.setEnabled(originalEnabled);action=null;}
        progressFill=null;progressClip=null;aurora.stop();
    }
    void dispose(){done=null;if(dissolve!=null){dissolve.removeAllListeners();dissolve.cancel();dissolve=null;}restore();if(getParent() instanceof ViewGroup)((ViewGroup)getParent()).removeView(this);}
    @Override protected void onDetachedFromWindow(){Runnable callback=done;done=null;if(dissolve!=null){dissolve.removeAllListeners();dissolve.cancel();dissolve=null;}restore();super.onDetachedFromWindow();if(callback!=null)new android.os.Handler(android.os.Looper.getMainLooper()).post(callback);}
    /** Three soft radial gradients only: no strokes, outlines, scan lines, particles or bitmap blur. */
    private static final class Aurora extends View{
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Matrix matrix=new Matrix();
        private final RadialGradient[] colors={
            new RadialGradient(0,0,1,new int[]{0x780055ff,0x4529dfff,0x0029dfff},new float[]{0,.43f,1},Shader.TileMode.CLAMP),
            new RadialGradient(0,0,1,new int[]{0x68b067ff,0x39ed79c9,0x00ed79c9},new float[]{0,.42f,1},Shader.TileMode.CLAMP),
            new RadialGradient(0,0,1,new int[]{0x6035e9e3,0x3035e9e3,0x0035e9e3},new float[]{0,.48f,1},Shader.TileMode.CLAMP)};
        private final boolean motion,lowRam;private ValueAnimator clock;private float phase,strength;private long lastFrame;
        Aurora(Context c,boolean motion){super(c);this.motion=motion;android.app.ActivityManager am=c.getSystemService(android.app.ActivityManager.class);lowRam=am!=null&&am.isLowRamDevice();setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        void setStrength(float value){strength=Math.max(0,Math.min(1,value));if(strength>0)start();else stop();invalidate();}
        void start(){if(!motion||strength<=0||clock!=null||!isAttachedToWindow()||getWindowVisibility()!=VISIBLE)return;clock=ValueAnimator.ofFloat(0f,1f);clock.setDuration(4400);clock.setRepeatMode(ValueAnimator.REVERSE);clock.setRepeatCount(ValueAnimator.INFINITE);clock.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());clock.addUpdateListener(a->{long now=android.os.SystemClock.uptimeMillis();if(lowRam&&now-lastFrame<32)return;lastFrame=now;phase=(float)a.getAnimatedValue();invalidate();});clock.start();}
        void stop(){if(clock!=null){clock.cancel();clock=null;}}
        @Override protected void onAttachedToWindow(){super.onAttachedToWindow();start();}
        @Override protected void onDetachedFromWindow(){stop();super.onDetachedFromWindow();}
        @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(visibility==VISIBLE)start();else stop();}
        @Override protected void onDraw(Canvas c){super.onDraw(c);if(strength<=0)return;float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;float t=motion?phase:.45f;
            for(int i=0;i<(lowRam?2:3);i++){float direction=i==1?-1:1,cx=w*(.45f+direction*(t-.5f)*.72f+(i-1)*.12f),cy=h*(.78f-.56f*t+i*.11f);matrix.reset();matrix.setScale(w*(.78f+i*.09f),h*(.39f+i*.035f));matrix.postRotate(direction*(t-.5f)*28,cx,cy);matrix.postTranslate(cx,cy);colors[i].setLocalMatrix(matrix);p.setShader(colors[i]);p.setAlpha((int)(255*strength));c.drawRect(0,0,w,h,p);}p.setShader(null);p.setAlpha(255);
        }
    }
}
