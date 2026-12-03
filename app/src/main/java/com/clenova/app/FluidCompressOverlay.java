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
    private final boolean aurora,lowMotion;
    private final float originalScaleX,originalScaleY;
    private long lastFrame;
    private ValueAnimator motion;
    private Runnable completion;
    FluidCompressOverlay(Context c,View target){
        this(c,target,false);
    }
    FluidCompressOverlay(Context c,View target,boolean auroraWaves){
        super(c);preview=target;originalScaleX=target==null?1f:target.getScaleX();originalScaleY=target==null?1f:target.getScaleY();aurora=auroraWaves;android.app.ActivityManager am=(android.app.ActivityManager)c.getSystemService(Context.ACTIVITY_SERVICE);lowMotion=(am!=null&&am.isLowRamDevice())||Runtime.getRuntime().maxMemory()<=96L*1024*1024;setClickable(false);setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        energy=new Energy(c);addView(energy,new LayoutParams(-1,-1));
    }
    private float dp(float x){return x*getResources().getDisplayMetrics().density;}
    void start(){
        if(motion!=null||!UiKit.motionAllowed(getContext()))return;
        lastFrame=0;
        motion=ValueAnimator.ofFloat(0,1);motion.setDuration(aurora?3600:1800);motion.setRepeatCount(ValueAnimator.INFINITE);motion.setInterpolator(new android.view.animation.LinearInterpolator());
        motion.addUpdateListener(a->{long now=android.os.SystemClock.uptimeMillis();if(lowMotion&&now-lastFrame<30)return;lastFrame=now;energy.phase=(Float)a.getAnimatedValue();energy.strength=1;energy.invalidate();if(preview!=null){float pulse=1-(aurora?.012f:.035f)*(float)Math.sin(Math.PI*energy.phase);preview.setScaleX(originalScaleX*pulse);preview.setScaleY(originalScaleY*pulse);}});motion.start();
    }
    void finish(Runnable done){
        if(completion!=null)return;
        final float lastPhase=energy.phase;
        stopMotion();if(!isAttachedToWindow()||!UiKit.motionAllowed(getContext())){done.run();return;}
        completion=done;motion=ValueAnimator.ofFloat(0,1);motion.setDuration(aurora?600:420);motion.addUpdateListener(a->{float t=(Float)a.getAnimatedValue();energy.phase=aurora?lastPhase+t/6f:.65f+t*.35f;energy.strength=1-t;energy.invalidate();});
        motion.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator a){Runnable callback=completion;completion=null;motion=null;if(callback!=null&&isAttachedToWindow())callback.run();}});
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);motion.start();
    }
    private void stopMotion(){completion=null;if(motion!=null){motion.removeAllListeners();motion.removeAllUpdateListeners();motion.cancel();motion=null;}if(preview!=null){preview.setScaleX(originalScaleX);preview.setScaleY(originalScaleY);}energy.strength=0;energy.invalidate();}
    void dispose(){stopMotion();if(getParent() instanceof ViewGroup)((ViewGroup)getParent()).removeView(this);}
    @Override protected void onDetachedFromWindow(){stopMotion();super.onDetachedFromWindow();}
    private final class Energy extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);final Rect bounds=new Rect();final RectF target=new RectF();final int[] offset=new int[2];
        final int[] colors={0xff0088ff,0xff35d9ff,0xffa08aff,0xffb5f5ff};
        final float[] radii=new float[72],angles=new float[72],sizes=new float[72];
        final Path ribbon=new Path(),auroraClip=new Path();final Matrix shaderMatrix=new Matrix();final LinearGradient scanGradient=new LinearGradient(-1,0,1,1,new int[]{0x000088ff,0x330088ff,0xa08deeff,0x449e8aff,0x009e8aff},new float[]{0,.33f,.5f,.67f,1},Shader.TileMode.CLAMP);
        final int[] spectrum={0xff1765ff,0xff20edff,0xffa855f7,0xffff63bf,0xff21dfff};
        final RectF edge=new RectF();
        private LinearGradient auroraGradient;private float gradientLeft,gradientRight,gradientTop,gradientBottom;
        float phase,strength;
        Energy(Context c){super(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);Random random=new Random(51);for(int i=0;i<radii.length;i++){radii[i]=.6f+random.nextFloat()*.4f;angles[i]=i*2.39996f;sizes[i]=dp(1+random.nextFloat()*1.7f);}}
        private void drawAurora(Canvas canvas){
            float w=target.width(),h=target.height();if(w<1||h<1)return;
            if(auroraGradient==null||gradientLeft!=target.left||gradientRight!=target.right||gradientTop!=target.top||gradientBottom!=target.bottom){
                gradientLeft=target.left;gradientRight=target.right;gradientTop=target.top;gradientBottom=target.bottom;
                if(auroraGradient==null)auroraGradient=new LinearGradient(0,0,1,1,spectrum,null,Shader.TileMode.CLAMP);shaderMatrix.setScale(w,h);shaderMatrix.postTranslate(target.left,target.top);auroraGradient.setLocalMatrix(shaderMatrix);
            }
            float turn=phase*6.2831853f,alpha=Math.max(0,Math.min(1,strength));
            canvas.save();auroraClip.reset();auroraClip.addRoundRect(target,dp(16),dp(16),Path.Direction.CW);canvas.clipPath(auroraClip);
            paint.setShader(auroraGradient);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);paint.setStyle(Paint.Style.STROKE);
            for(int j=0;j<5;j++){
                ribbon.reset();
                int steps=UiPolish.waveSteps(lowMotion);for(int k=0;k<=steps;k++){
                    float u=k/(float)steps,x=target.left+w*u;
                    float y=target.centerY()+(float)Math.sin(u*6.4f-turn+j*.5f)*h*.18f+(float)Math.sin(u*11f+turn+j*.8f)*h*.09f+(j-2)*dp(8);
                    if(k==0)ribbon.moveTo(x,y);else ribbon.lineTo(x,y);
                }
                paint.setStrokeWidth(dp(23));paint.setAlpha((int)(alpha*13));if(!lowMotion)canvas.drawPath(ribbon,paint);
                paint.setStrokeWidth(dp(10));paint.setAlpha((int)(alpha*35));canvas.drawPath(ribbon,paint);
                paint.setStrokeWidth(dp(4));paint.setAlpha((int)(alpha*74));canvas.drawPath(ribbon,paint);
                paint.setStrokeWidth(dp(1.6f));paint.setAlpha((int)(alpha*185));canvas.drawPath(ribbon,paint);
            }
            paint.setShader(null);paint.setStyle(Paint.Style.FILL);
            for(int i=0;i<UiPolish.waveParticles(lowMotion);i++){
                float angle=angles[i]+turn,rad=.62f+(i%7)*.05f;
                float px=target.centerX()+(float)Math.cos(angle)*w*.46f*rad,py=target.centerY()+(float)Math.sin(angle)*h*.44f*rad;
                float twinkle=(float)Math.sin(turn+i);float opacity=alpha*(.35f+.65f*twinkle*twinkle);
                paint.setColor(spectrum[i%spectrum.length]);paint.setAlpha((int)(opacity*30));canvas.drawCircle(px,py,sizes[i]*3,paint);
                paint.setAlpha((int)(opacity*85));canvas.drawCircle(px,py,sizes[i]*1.7f,paint);
                paint.setAlpha((int)(opacity*230));canvas.drawCircle(px,py,sizes[i]*.7f,paint);
            }
            canvas.restore();
            paint.setShader(auroraGradient);paint.setStyle(Paint.Style.STROKE);
            for(int i=0;i<3;i++){edge.set(target);edge.inset(dp(2),dp(2));paint.setStrokeWidth(dp(9-i*3));paint.setAlpha((int)(alpha*(18+i*24)));canvas.drawRoundRect(edge,dp(15),dp(15),paint);}
            paint.setShader(null);paint.setAlpha(255);
        }
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);if(strength<=0||preview==null||!preview.getGlobalVisibleRect(bounds))return;
            getLocationOnScreen(offset);target.set(bounds.left-offset[0],bounds.top-offset[1],bounds.right-offset[0],bounds.bottom-offset[1]);
            if(aurora){drawAurora(canvas);return;}
            float w=getWidth(),h=getHeight(),pulse=(float)Math.sin(Math.PI*phase),alpha=strength*(.45f+.55f*pulse);
            // Soft edge glow, never obscure original preview or labels.
            paint.setShader(null);paint.setStyle(Paint.Style.STROKE);
            for(int i=0;i<5;i++){paint.setColor(colors[i%colors.length]);paint.setAlpha((int)(alpha*(38-i*6)));paint.setStrokeWidth(dp(2+i*5));float inset=dp(2+i*2);if(w>2*inset&&h>2*inset)canvas.drawRoundRect(inset,inset,w-inset,h-inset,dp(22),dp(22),paint);}
            canvas.save();auroraClip.reset();auroraClip.addRoundRect(target,dp(16),dp(16),Path.Direction.CW);canvas.clipPath(auroraClip);
            float x=target.left-target.width()*.22f+target.width()*1.44f*phase,band=Math.max(dp(20),target.width()*.20f);
            paint.setStyle(Paint.Style.FILL);paint.setAlpha(255);shaderMatrix.setScale(band,Math.max(1,target.height()));shaderMatrix.postTranslate(x,target.top);scanGradient.setLocalMatrix(shaderMatrix);paint.setShader(scanGradient);
            canvas.drawRect(target,paint);paint.setShader(null);canvas.restore();
            float cx=target.centerX(),cy=target.centerY();for(int i=0;i<(lowMotion?36:radii.length);i++){float a=angles[i]+phase*6.28318f,rad=radii[i]*(1-.25f*pulse);float px=cx+(float)Math.cos(a)*target.width()*.53f*rad,py=cy+(float)Math.sin(a)*target.height()*.57f*rad;
                paint.setColor(colors[i%colors.length]);paint.setAlpha((int)(210*alpha));canvas.drawCircle(px,py,sizes[i],paint);}
            paint.setAlpha(255);paint.setShader(null);
        }
    }
}
