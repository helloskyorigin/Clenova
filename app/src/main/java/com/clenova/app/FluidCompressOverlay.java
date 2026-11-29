package com.clenova.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.FrameLayout;
import java.util.*;

/** Compression-only energy effect. Never hides or shrinks the original out of sight.
 * Animation time is visual only, not encoder progress. Call finish only after verification. */
final class FluidCompressOverlay extends FrameLayout {
    private final Energy energy;
    private final View preview;
    private ValueAnimator motion;
    private Runnable completion;
    FluidCompressOverlay(Context c,View target){
        super(c);preview=target;setClickable(true);setFocusable(true);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        energy=new Energy(c);addView(energy,new LayoutParams(-1,-1));
    }
    private float dp(float x){return x*getResources().getDisplayMetrics().density;}
    void start(){
        if(!ValueAnimator.areAnimatorsEnabled())return;
        motion=ValueAnimator.ofFloat(0,1);motion.setDuration(1800);motion.setRepeatCount(ValueAnimator.INFINITE);motion.setInterpolator(new android.view.animation.LinearInterpolator());
        motion.addUpdateListener(a->{energy.phase=(Float)a.getAnimatedValue();energy.strength=1;energy.invalidate();if(preview!=null){float pulse=1-.035f*(float)Math.sin(Math.PI*energy.phase);preview.setScaleX(pulse);preview.setScaleY(pulse);}});motion.start();
    }
    void finish(Runnable done){
        stopMotion();if(!isAttachedToWindow()||!ValueAnimator.areAnimatorsEnabled()){done.run();return;}
        completion=done;motion=ValueAnimator.ofFloat(0,1);motion.setDuration(420);motion.addUpdateListener(a->{float t=(Float)a.getAnimatedValue();energy.phase=.65f+t*.35f;energy.strength=1-t;energy.invalidate();});
        motion.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator a){Runnable callback=completion;completion=null;motion=null;if(callback!=null&&isAttachedToWindow())callback.run();}});
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);motion.start();
    }
    private void stopMotion(){completion=null;if(motion!=null){motion.removeAllListeners();motion.cancel();motion=null;}if(preview!=null){preview.setScaleX(1);preview.setScaleY(1);}energy.strength=0;energy.invalidate();}
    void dispose(){stopMotion();if(getParent() instanceof ViewGroup)((ViewGroup)getParent()).removeView(this);}
    @Override protected void onDetachedFromWindow(){stopMotion();super.onDetachedFromWindow();}
    private final class Energy extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);final Rect bounds=new Rect();final RectF target=new RectF();final int[] offset=new int[2];
        final int[] colors={0xff0088ff,0xff35d9ff,0xffa08aff,0xffb5f5ff};
        final float[] radii=new float[72],angles=new float[72],sizes=new float[72];
        float phase,strength;
        Energy(Context c){super(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);Random random=new Random(51);for(int i=0;i<radii.length;i++){radii[i]=.6f+random.nextFloat()*.4f;angles[i]=i*2.39996f;sizes[i]=dp(1+random.nextFloat()*1.7f);}}
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);if(strength<=0||preview==null||!preview.getGlobalVisibleRect(bounds))return;
            getLocationOnScreen(offset);target.set(bounds.left-offset[0],bounds.top-offset[1],bounds.right-offset[0],bounds.bottom-offset[1]);
            float w=getWidth(),h=getHeight(),pulse=(float)Math.sin(Math.PI*phase),alpha=strength*(.45f+.55f*pulse);
            // Soft edge glow, never obscure original preview or labels.
            paint.setShader(null);paint.setStyle(Paint.Style.STROKE);
            for(int i=0;i<5;i++){paint.setColor(colors[i%colors.length]);paint.setAlpha((int)(alpha*(38-i*6)));paint.setStrokeWidth(dp(2+i*5));float inset=dp(2+i*2);if(w>2*inset&&h>2*inset)canvas.drawRoundRect(inset,inset,w-inset,h-inset,dp(22),dp(22),paint);}
            canvas.save();Path clip=new Path();clip.addRoundRect(target,dp(16),dp(16),Path.Direction.CW);canvas.clipPath(clip);
            float x=target.left-target.width()*.22f+target.width()*1.44f*phase,band=Math.max(dp(20),target.width()*.20f);
            paint.setStyle(Paint.Style.FILL);paint.setAlpha(255);paint.setShader(new LinearGradient(x-band,target.top,x+band,target.bottom,new int[]{0x000088ff,0x330088ff,0xa08deeff,0x449e8aff,0x009e8aff},new float[]{0,.33f,.5f,.67f,1},Shader.TileMode.CLAMP));
            canvas.drawRect(target,paint);paint.setShader(null);canvas.restore();
            float cx=target.centerX(),cy=target.centerY();for(int i=0;i<radii.length;i++){float a=angles[i]+phase*6.28318f,rad=radii[i]*(1-.25f*pulse);float px=cx+(float)Math.cos(a)*target.width()*.53f*rad,py=cy+(float)Math.sin(a)*target.height()*.57f*rad;
                paint.setColor(colors[i%colors.length]);paint.setAlpha((int)(210*alpha));canvas.drawCircle(px,py,sizes[i],paint);}
            paint.setAlpha(255);paint.setShader(null);
        }
    }
}
