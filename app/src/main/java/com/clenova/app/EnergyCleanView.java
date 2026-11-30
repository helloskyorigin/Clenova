package com.clenova.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.graphics.Matrix;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** Lightweight visual feedback. Only setProgress receives actual receipt work progress. */
final class EnergyCleanView extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF orbit=new RectF(),track=new RectF();
    private final Matrix matrix=new Matrix();
    private final boolean dark,motion,finished,success;
    private final int[] colors;
    private final int particles;
    private ValueAnimator clock;
    private SweepGradient gradient;
    private float phase,progress,merge;
    EnergyCleanView(Context context,boolean dark,boolean motion,boolean finished,boolean success){
        super(context);this.dark=dark;this.motion=motion;this.finished=finished;this.success=success;
        colors=new int[]{dark?0xfff0b5c8:0xff681b36,0xff0055ff,0xff28cfff,0xff9b72ff,dark?0xfff0b5c8:0xff681b36};
        android.app.ActivityManager am=(android.app.ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);
        particles=am!=null&&am.isLowRamDevice()?18:36;progress=finished&&success?1:0;merge=finished?1:0;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    void setProgress(float fraction){progress=Math.max(0,Math.min(1,fraction));invalidate();}
    @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){
        gradient=new SweepGradient(w/2f,h/2f,colors,null);matrix.reset();matrix.setRotate(-90,w/2f,h/2f);gradient.setLocalMatrix(matrix);
    }
    private void startAnimation(){
        if(!motion||clock!=null||!isAttachedToWindow()||getWindowVisibility()!=VISIBLE||finished&&(!success||merge>=1))return;
        clock=ValueAnimator.ofFloat(0f,1f);clock.setDuration(finished?360:4800);clock.setInterpolator(new LinearInterpolator());clock.setRepeatCount(finished?0:ValueAnimator.INFINITE);
        clock.addUpdateListener(a->{float v=(Float)a.getAnimatedValue();if(finished)merge=v;else phase=v;invalidate();});clock.start();
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();if(finished&&success&&motion)merge=0;startAnimation();}
    @Override protected void onDetachedFromWindow(){stopAnimation();super.onDetachedFromWindow();}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(visibility==VISIBLE)startAnimation();else stopAnimation();}
    private void stopAnimation(){if(clock!=null){clock.cancel();clock=null;}if(finished)merge=1;}
    private float dp(float n){return n*getResources().getDisplayMetrics().density;}
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);float cx=getWidth()/2f,cy=getHeight()/2f,r=Math.min(cx,cy);if(r<=0)return;
        float radius=r*.66f;
        paint.setShader(null);paint.setStyle(Paint.Style.FILL);paint.setColor(dark?0x223b78ff:0x140055ff);canvas.drawCircle(cx,cy,r*.94f,paint);
        if(!finished||success){
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1.4f));paint.setShader(gradient);
            for(int i=0;i<3;i++){canvas.save();canvas.rotate(phase*360f+i*60,cx,cy);orbit.set(cx-r*.92f,cy-r*.58f,cx+r*.92f,cy+r*.58f);paint.setAlpha(finished?(int)(85*(1-merge)):78);canvas.drawOval(orbit,paint);canvas.restore();}
            paint.setShader(null);paint.setStyle(Paint.Style.FILL);
            for(int i=0;i<particles;i++){double angle=i*2.399963+phase*Math.PI*2;float radial=r*(.72f+(i%6)*.045f);if(finished)radial*=1-merge*.66f;
                paint.setColor(colors[i%4]);paint.setAlpha(finished?(int)(180*(1-merge)):(int)(65+120*(.5+.5*Math.sin(i+phase*6.283))));canvas.drawCircle(cx+(float)Math.cos(angle)*radial,cy+(float)Math.sin(angle)*radial,dp(i%4==0?2.4f:1.3f),paint);}
        }
        paint.setShader(null);paint.setAlpha(255);paint.setStyle(Paint.Style.FILL);paint.setColor(dark?UiPolish.DARK.card:UiPolish.LIGHT.card);canvas.drawCircle(cx,cy,radius,paint);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeWidth(dp(6));paint.setColor(dark?UiPolish.DARK.divider:0xffe8efff);canvas.drawCircle(cx,cy,radius,paint);
        if(progress>0){paint.setShader(gradient);track.set(cx-radius,cy-radius,cx+radius,cy+radius);canvas.drawArc(track,-90,360*progress,false,paint);paint.setShader(null);}
    }
}
