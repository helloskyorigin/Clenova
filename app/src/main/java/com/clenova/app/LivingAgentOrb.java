package com.clenova.app;

import android.animation.ValueAnimator;
import android.app.ActivityManager;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** CLENOVA's living energy core. All work states are supplied by the real Agent.
 * No background work, no simulated progress, and no per-frame object allocation. */
final class LivingAgentOrb extends View {
    private static final int N=8;
    private static final int[][] PALETTE={
        {0xffd9ffff,0xff35c9ff,0xff1767f6,0xff3830b8},
        {0xffedddff,0xffaa85ff,0xff6d44e9,0xff4026a4},
        {0xffd5ffff,0xff3de6f4,0xff138dbf,0xff1854bd},
        {0xffd8faff,0xff6caaff,0xff4059ea,0xff35309d},
        {0xffffeed0,0xfff0bc7d,0xffbd7a50,0xff784d75},
        {0xffd9fff2,0xff6cebb9,0xff1baa83,0xff18675e},
        {0xfffff5d5,0xfff7c77d,0xffb97333,0xff805534},
        {0xffe9effb,0xffa2b2ce,0xff627492,0xff37475f}
    };
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clip=new Path(),face=new Path();
    private final RectF oval=new RectF();
    private final Rect visibleBounds=new Rect();
    private final Shader[] cores=new Shader[N],halos=new Shader[N];
    private final Shader[] warmGlow=new Shader[N],coolGlow=new Shader[N];
    private final Shader glass=new LinearGradient(0,24,0,137,new int[]{0x8cffffff,0x14ffffff,0x00ffffff,0x28000000},new float[]{0,.26f,.58f,1},Shader.TileMode.CLAMP);
    private final Shader rim=new SweepGradient(80,80,new int[]{0xff56caff,0xff0055ff,0xff8264ff,0xffff4d73,0xffff8278,0xff56caff},null);
    private final Matrix rimMatrix=new Matrix();
    private final RectF ringBounds=new RectF();
    private final Shader scan=new LinearGradient(0,-10,0,10,new int[]{0x00bbffff,0x92bbffff,0x00bbffff},null,Shader.TileMode.CLAMP);
    private final Matrix scanMatrix=new Matrix();
    private final boolean animated,low;
    private final android.view.accessibility.AccessibilityManager accessibility;
    private boolean autopilotMode,autopilotArmed=true;
    private final ColorMatrixColorFilter mutedFilter;
    private final DashPathEffect standbyRing=new DashPathEffect(new float[]{2,4},0);
    private int state,previous;
    private float blend=1,phase=0,speed;
    private long last;private float eyeClock;
    private ValueAnimator clock;
    private final android.view.accessibility.AccessibilityManager.TouchExplorationStateChangeListener touchMotion=enabled->updateClock();
    LivingAgentOrb(Context context,int initial,boolean animated){
        super(context);this.animated=animated;accessibility=context.getSystemService(android.view.accessibility.AccessibilityManager.class);state=previous=AgentOrbState.valid(initial)?initial:AgentOrbState.IDLE;speed=AgentOrbState.SPEED[state];
        ActivityManager am=(ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);
        low=(am!=null&&am.isLowRamDevice())||Runtime.getRuntime().maxMemory()<=96L*1024*1024;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        ColorMatrix muted=new ColorMatrix();muted.setSaturation(.22f);mutedFilter=new ColorMatrixColorFilter(muted);
        for(int i=0;i<N;i++){
            cores[i]=new RadialGradient(68,65,66,PALETTE[i],new float[]{0,.27f,.62f,1},Shader.TileMode.CLAMP);
            int rgb=PALETTE[i][1]&0xffffff;
            halos[i]=new RadialGradient(80,80,78,new int[]{0x55000000|rgb,0x22000000|rgb,rgb},new float[]{0,.64f,1},Shader.TileMode.CLAMP);
            int warm=AgentOrbState.warmColor(i)&0xffffff,cool=AgentOrbState.coolColor(i)&0xffffff;
            warmGlow[i]=new RadialGradient(51,101,66,new int[]{0xa8000000|warm,0x48000000|warm,warm},new float[]{0,.45f,1},Shader.TileMode.CLAMP);
            coolGlow[i]=new RadialGradient(105,58,69,new int[]{0xb8000000|cool,0x48000000|cool,cool},new float[]{0,.45f,1},Shader.TileMode.CLAMP);
        }
    }
    /** Armed means OS schedule exists, not that a scan is currently running. */
    void setAutopilotArmed(boolean armed){
        if(autopilotMode&&autopilotArmed==armed)return;
        autopilotMode=true;autopilotArmed=armed;setAlpha(armed?1f:.66f);updateClock();invalidate();
    }
    void setState(int next){
        if(!AgentOrbState.valid(next)||next==state)return;
        previous=state;state=next;blend=motionAllowed()?0:1;
        if(blend==1)speed=AgentOrbState.SPEED[state];invalidate();updateClock();
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();if(accessibility!=null)accessibility.addTouchExplorationStateChangeListener(touchMotion);updateClock();}
    @Override protected void onDetachedFromWindow(){if(accessibility!=null)accessibility.removeTouchExplorationStateChangeListener(touchMotion);stopClock();super.onDetachedFromWindow();}
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);updateClock();}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);updateClock();}
    @Override protected void onVisibilityChanged(View changed,int visibility){super.onVisibilityChanged(changed,visibility);updateClock();}
    private boolean motionAllowed(){return animated&&(accessibility==null||!accessibility.isTouchExplorationEnabled())&&(!autopilotMode||autopilotArmed)&&ValueAnimator.areAnimatorsEnabled();}
    private void updateClock(){
        if(!motionAllowed()||!isAttachedToWindow()||!isShown()||!hasWindowFocus()||getWindowVisibility()!=VISIBLE){stopClock();blend=1;invalidate();return;}
        if(clock!=null)return;last=SystemClock.uptimeMillis();
        clock=ValueAnimator.ofFloat(0,1);clock.setDuration(4000);clock.setRepeatCount(ValueAnimator.INFINITE);clock.setInterpolator(new LinearInterpolator());
        clock.addUpdateListener(a->{if(!motionAllowed()||!hasWindowFocus()){updateClock();return;}long now=SystemClock.uptimeMillis();if(!getGlobalVisibleRect(visibleBounds)){last=now;return;}long elapsed=now-last;boolean idle=state==AgentOrbState.IDLE||autopilotMode&&state!=AgentOrbState.SCANNING;long frameInterval=AgentOrbState.frameInterval(low,idle);if(elapsed>=0&&elapsed<frameInterval)return;float dt=Math.min(.08f,Math.max(0,elapsed/1000f));last=now;eyeClock=(eyeClock+dt)%5.8f;speed+=(AgentOrbState.SPEED[state]-speed)*Math.min(1,dt*4);phase=(phase+dt*speed)%628.3185f;blend=Math.min(1,blend+dt*2.2f);invalidate();});clock.start();
    }
    private void stopClock(){if(clock!=null){clock.removeAllUpdateListeners();clock.cancel();clock=null;}}
    private static int mix(int a,int b,float t){
        return Color.rgb(Math.round(Color.red(a)+(Color.red(b)-Color.red(a))*t),Math.round(Color.green(a)+(Color.green(b)-Color.green(a))*t),Math.round(Color.blue(a)+(Color.blue(b)-Color.blue(a))*t));
    }
    private void shaderCircle(Canvas c,Shader shader,float r,int alpha){paint.setStyle(Paint.Style.FILL);paint.setShader(shader);paint.setAlpha(alpha);c.drawCircle(80,80,r,paint);paint.setShader(null);paint.setAlpha(255);}
    private void drawFace(Canvas c,boolean motion,float p,float t){
        float look=motion?(state==AgentOrbState.SCANNING?5f*(float)Math.sin(p*1.8f):state==AgentOrbState.THINKING?3f*(float)Math.sin(p):0):0;
        float blink=motion&&eyeClock>5.55f?Math.max(.12f,Math.abs(eyeClock-5.675f)/.125f):1f;
        float height=(state==AgentOrbState.APPROVAL||state==AgentOrbState.ACCESS?7:state==AgentOrbState.THINKING?5:8)*blink;
        paint.setShader(null);paint.setStyle(Paint.Style.FILL);paint.setColor(0xffefffff);paint.setAlpha(238);
        oval.set(61+look,73-height,69+look,73+height);c.drawRoundRect(oval,4,4,paint);oval.set(91+look,73-height,99+look,73+height);c.drawRoundRect(oval,4,4,paint);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2.6f);paint.setStrokeCap(Paint.Cap.ROUND);face.reset();
        if(state==AgentOrbState.COMPLETE){face.moveTo(71,92);face.lineTo(78,99);face.lineTo(91,86);}
        else if(state==AgentOrbState.ACCESS||state==AgentOrbState.APPROVAL||state==AgentOrbState.UNAVAILABLE){face.moveTo(75,94);face.lineTo(85,94);}
        else{face.moveTo(72,92);face.quadTo(80,state==AgentOrbState.IDLE?100:95,88,92);}
        c.drawPath(face,paint);paint.setAlpha(255);
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);if(getWidth()==0||getHeight()==0)return;
        float scale=Math.min(getWidth(),getHeight())/160f;
        c.save();c.translate((getWidth()-160*scale)/2,(getHeight()-160*scale)/2);c.scale(scale,scale);
        boolean motion=motionAllowed();
        paint.setColorFilter(autopilotMode&&!autopilotArmed?mutedFilter:null);
        float p=motion?phase:0,r=51+(motion?1.5f*(float)Math.sin(p*2):0);
        float t=motion?blend:1;if(t>=1)previous=state;
        shaderCircle(c,halos[previous],78,autopilotMode?255:130);if(previous!=state)shaderCircle(c,halos[state],78,Math.round(t*(autopilotMode?255:130)));
        if(!autopilotMode){
            int alpha=low?125:205;
            shaderCircle(c,warmGlow[previous],78,alpha);shaderCircle(c,coolGlow[previous],78,alpha);
            if(previous!=state){shaderCircle(c,warmGlow[state],78,Math.round(t*alpha));shaderCircle(c,coolGlow[state],78,Math.round(t*alpha));}
        }
        clip.reset();clip.addCircle(80,80,r,Path.Direction.CW);c.save();c.clipPath(clip);
        shaderCircle(c,cores[previous],r,255);if(previous!=state)shaderCircle(c,cores[state],r,Math.round(t*255));
        if(!autopilotMode){
            shaderCircle(c,warmGlow[previous],r,215);shaderCircle(c,coolGlow[previous],r,210);
            if(previous!=state){shaderCircle(c,warmGlow[state],r,Math.round(215*t));shaderCircle(c,coolGlow[state],r,Math.round(210*t));}
            shaderCircle(c,glass,r,180);
        }
        int light=mix(PALETTE[previous][0],PALETTE[state][0],t);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);paint.setColor(light);
        int rings=autopilotMode?(animated?(low?5:8):4):3;
        for(int j=0;j<rings;j++){
            float angle=j*180f/rings+p*13f;
            float ry=r*(.36f+.10f*(float)Math.sin(p+j));
            oval.set(80-r*.98f,80-ry,80+r*.98f,80+ry);
            c.save();c.rotate(angle,80,80);paint.setStrokeWidth(1.8f);paint.setAlpha(32);if(!low&&animated)c.drawOval(oval,paint);paint.setStrokeWidth(.9f);paint.setAlpha(autopilotMode?(int)(85+80*Math.pow(Math.sin(p+j),2)):36);c.drawOval(oval,paint);c.restore();
        }
        if(autopilotMode&&state==AgentOrbState.SCANNING){
            float y=80+(float)Math.sin(p*2)*r;scanMatrix.setTranslate(0,y);scan.setLocalMatrix(scanMatrix);paint.setStyle(Paint.Style.FILL);paint.setShader(scan);paint.setAlpha(Math.round(255*t));c.drawRect(80-r,y-10,80+r,y+10,paint);paint.setShader(null);
        }
        if(!autopilotMode)drawFace(c,motion,p,t);
        c.restore();
        if(!autopilotMode){
            ringBounds.set(80-r,80-r,80+r,80+r);
            rimMatrix.setRotate(motion?p*10f:18f,80,80);rim.setLocalMatrix(rimMatrix);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(low?1.4f:2.1f);paint.setShader(rim);paint.setAlpha(215);
            if(state==AgentOrbState.COMPLETE||state==AgentOrbState.APPROVAL||state==AgentOrbState.ACCESS||state==AgentOrbState.UNAVAILABLE){paint.setShader(null);paint.setColor(AgentOrbState.warmColor(state));paint.setAlpha(235);}
            c.drawOval(ringBounds,paint);paint.setShader(null);paint.setColor(0xffefffff);paint.setStrokeWidth(.9f);paint.setAlpha(145);
            c.drawArc(ringBounds,208,66,false,paint);
        }
        paint.setStyle(Paint.Style.FILL);paint.setColor(mix(PALETTE[previous][1],PALETTE[state][1],t));
        int count=autopilotMode?(animated?(low?18:40):4):low?2:5;
        for(int i=0;i<count;i++){
            float angle=i*2.39996f+p*.65f,rad=r+5+(i%7)*2.5f;
            if(state==AgentOrbState.PLANNING)rad=r+5+(i%7)*2.5f*(1-.65f*(float)Math.pow(Math.sin(p),2));
            float x=80+(float)Math.cos(angle)*rad,y=80+(float)Math.sin(angle)*rad*.94f;
            paint.setAlpha((int)(42+130*Math.pow(Math.sin(p+i),2)));c.drawCircle(x,y,.65f+(i%4)*.3f,paint);
        }
        if(state==AgentOrbState.COMPLETE){float ripple=motion?(p%1.5f)/1.5f:0;paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.4f);paint.setAlpha((int)(t*145*(1-ripple)));c.drawCircle(80,80,r+5+ripple*15,paint);}
        if(autopilotMode){paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1);paint.setColor(PALETTE[AgentOrbState.IDLE][1]);paint.setAlpha(100);paint.setPathEffect(standbyRing);c.drawCircle(80,80,65,paint);paint.setPathEffect(null);}
        paint.setAlpha(255);paint.setShader(null);paint.setColorFilter(null);c.restore();
    }
}
