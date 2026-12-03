package com.clenova.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.view.accessibility.AccessibilityManager;
import android.widget.FrameLayout;

/** Optimize-only optical prism: soft color fields and physical contraction.
 * The caller owns observed progress and may settle only after actual output verification. */
final class PrismCompressOverlay extends FrameLayout {
    private final View target;
    private final Glow glow;
    private final boolean motion;
    private final float originalScaleX,originalScaleY;
    private ValueAnimator animator;
    private Runnable completion;
    private float scale=1f;
    PrismCompressOverlay(Context context,View preview){
        super(context);target=preview;originalScaleX=target==null?1:target.getScaleX();originalScaleY=target==null?1:target.getScaleY();
        AccessibilityManager access=context.getSystemService(AccessibilityManager.class);
        motion=ValueAnimator.areAnimatorsEnabled()&&(access==null||!access.isTouchExplorationEnabled());
        setClickable(false);setFocusable(false);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        glow=new Glow(context);addView(glow,new LayoutParams(-1,-1));
    }
    void start(){
        if(!motion||!UiKit.motionAllowed(getContext())||target==null||animator!=null)return;
        animator=ValueAnimator.ofFloat(0f,1f);animator.setDuration(1800);animator.setRepeatMode(ValueAnimator.REVERSE);animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
        animator.addUpdateListener(a->{float t=(float)a.getAnimatedValue();scale=1-.12f*(float)Math.sin(Math.PI*t*.8);apply(t,.30f+.55f*t);});animator.start();
    }
    private void apply(float phase,float strength){if(target!=null){target.setScaleX(originalScaleX*scale);target.setScaleY(originalScaleY*scale);}glow.phase=phase;glow.strength=strength;glow.invalidate();}
    void finish(Runnable done){
        if(completion!=null)return;
        stop(false);if(!motion||!UiKit.motionAllowed(getContext())||!isAttachedToWindow()||target==null){restore();done.run();return;}
        completion=done;final float initial=scale;final float phase=glow.phase,strength=glow.strength;
        animator=ValueAnimator.ofFloat(0f,1f);animator.setDuration(360);animator.setInterpolator(new android.view.animation.DecelerateInterpolator());
        animator.addUpdateListener(a->{float t=(float)a.getAnimatedValue();scale=initial+(1-initial)*t;apply(phase+(1-phase)*t,strength*(1-t));});
        animator.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator a){Runnable callback=completion;completion=null;animator=null;restore();if(callback!=null)callback.run();}});animator.start();
    }
    private void restore(){scale=1;apply(0,0);}
    private void stop(boolean reset){completion=null;if(animator!=null){animator.removeAllListeners();animator.removeAllUpdateListeners();animator.cancel();animator=null;}if(reset)restore();}
    void dispose(){stop(true);if(getParent() instanceof ViewGroup)((ViewGroup)getParent()).removeView(this);}
    @Override protected void onDetachedFromWindow(){Runnable callback=completion;stop(true);super.onDetachedFromWindow();if(callback!=null)new android.os.Handler(android.os.Looper.getMainLooper()).post(callback);}
    private final class Glow extends View{
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final Rect visible=new Rect();private final RectF area=new RectF();private final int[] offset=new int[2];private final Matrix matrix=new Matrix();
        private final RadialGradient[] fields={new RadialGradient(0,0,1,0xff397cff,0x00397cff,Shader.TileMode.CLAMP),new RadialGradient(0,0,1,0xff9870ef,0x009870ef,Shader.TileMode.CLAMP),new RadialGradient(0,0,1,0xff35d8d6,0x0035d8d6,Shader.TileMode.CLAMP)};
        float phase,strength;
        Glow(Context c){super(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onDraw(Canvas canvas){
            if(strength<=0||target==null||!target.getGlobalVisibleRect(visible))return;
            getLocationOnScreen(offset);area.set(visible.left-offset[0],visible.top-offset[1],visible.right-offset[0],visible.bottom-offset[1]);float w=area.width(),h=area.height();if(w<=0||h<=0)return;
            float radius=Math.max(w,h)*.75f;

            canvas.save();canvas.clipRect(area.left-w*.08f,area.top-h*.08f,area.right+w*.08f,area.bottom+h*.08f);
            for(int i=0;i<fields.length;i++){float cx=i==0?.10f+.18f*phase:i==1?.88f-.20f*phase:.52f,cy=i==0?.20f:i==1?.74f:.96f;matrix.setScale(radius,radius);matrix.postTranslate(area.left+w*cx,area.top+h*cy);fields[i].setLocalMatrix(matrix);paint.setShader(fields[i]);paint.setAlpha(Math.round(strength*(i==2?43:67)));canvas.drawRect(area.left-w*.08f,area.top-h*.08f,area.right+w*.08f,area.bottom+h*.08f,paint);}
            paint.setShader(null);paint.setAlpha(255);canvas.restore();
        }
    }
}
