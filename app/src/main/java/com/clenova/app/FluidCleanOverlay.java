package com.clenova.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Bounded native overlay. IDs are transient view tags, never persisted by this effect. */
final class FluidCleanOverlay extends FrameLayout {
    static final String PREFIX="fluid-clean:";
    private final TextView message;
    private final Effect effect;
    private final boolean pixelFusion,lowMotion;
    private final ArrayList<Integer> originalHeights=new ArrayList<>(),measuredHeights=new ArrayList<>();
    private ValueAnimator animator;
    private Runnable done;
    private final ArrayList<View> animated=new ArrayList<>();
    FluidCleanOverlay(Context context){
        this(context,false);
    }
    FluidCleanOverlay(Context context,boolean pixelFusion){
        super(context);this.pixelFusion=pixelFusion;android.app.ActivityManager am=(android.app.ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);lowMotion=(am!=null&&am.isLowRamDevice())||Runtime.getRuntime().maxMemory()<=96L*1024*1024;setClickable(true);setFocusable(true);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        effect=new Effect(context);addView(effect,new LayoutParams(-1,-1));
        message=new TextView(context);message.setTextColor(Color.WHITE);message.setTextSize(14);message.setTypeface(null,android.graphics.Typeface.BOLD);message.setGravity(Gravity.CENTER);message.setPadding(dp(20),dp(10),dp(20),dp(10));
        android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xff006be8,0xff087ff5,0xff7666dd});bg.setCornerRadius(dp(32));message.setBackground(bg);
        LayoutParams params=new LayoutParams(-2,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);params.topMargin=dp(context.getResources().getConfiguration().screenHeightDp<420?12:66);params.leftMargin=dp(12);params.rightMargin=dp(12);addView(message,params);message.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
    }
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    void status(String label){message.setText(label);message.setContentDescription(label);}
    static void mark(View v,String id){v.setTag(PREFIX+id);}
    private void collect(View v,Set<String> ids,ArrayList<View> found){
        Object tag=v.getTag();if(tag instanceof String&&((String)tag).startsWith(PREFIX)&&ids.contains(((String)tag).substring(PREFIX.length()))){if(found.size()<24&&v.isShown()&&v.getGlobalVisibleRect(new Rect()))found.add(v);return;}
        if(v instanceof ViewGroup){ViewGroup group=(ViewGroup)v;for(int i=0;i<group.getChildCount();i++)if(group.getChildAt(i)!=this)collect(group.getChildAt(i),ids,found);}
    }
    void success(View root,Set<String> ids,String label,Runnable finish){
        status(label);if(ids.isEmpty()||!ValueAnimator.areAnimatorsEnabled()||!isAttachedToWindow()){finish.run();return;}
        collect(root,ids,animated);if(animated.isEmpty()){finish.run();return;}
        if(pixelFusion)for(View v:animated){originalHeights.add(v.getLayoutParams().height);measuredHeights.add(v.getHeight());}
        effect.seed(animated);done=finish;
        animator=ValueAnimator.ofFloat(0,1);animator.setDuration(pixelFusion?1200:1450);animator.setInterpolator(new android.view.animation.LinearInterpolator());
        animator.addUpdateListener(a->{float t=(Float)a.getAnimatedValue();effect.fraction=t;effect.invalidate();for(int i=0;i<animated.size();i++){View v=animated.get(i);float f=Math.max(0,Math.min(1,(t-.17f-(i%6)*.035f)/.62f));float ease=f*f*(3-2*f);v.setAlpha(1-ease);if(pixelFusion){v.setScaleX(1-.14f*ease);float slide=Math.max(0,Math.min(1,(t-.28f)/.65f));slide=slide*slide*(3-2*slide);ViewGroup.LayoutParams lp=v.getLayoutParams();int height=Math.max(0,Math.round(measuredHeights.get(i)*(1-slide)));if(lp.height!=height){lp.height=height;v.setLayoutParams(lp);}}else{v.setScaleX(1-.77f*ease);v.setScaleY(1-.77f*ease);v.setTranslationY(-dp(26)*ease);}}});
        animator.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator a){Runnable callback=done;done=null;animator=null;if(callback!=null&&isAttachedToWindow())callback.run();}});
        performHapticFeedback(HapticFeedbackConstants.CONFIRM);animator.start();
    }
    private void restoreRows(){for(int i=0;i<animated.size();i++){View v=animated.get(i);v.setAlpha(1);v.setScaleX(1);v.setScaleY(1);v.setTranslationY(0);if(pixelFusion&&i<originalHeights.size()){ViewGroup.LayoutParams lp=v.getLayoutParams();lp.height=originalHeights.get(i);v.setLayoutParams(lp);}}animated.clear();originalHeights.clear();measuredHeights.clear();effect.particles.clear();effect.highlights.clear();}
    void dispose(){done=null;if(animator!=null){animator.removeAllListeners();animator.cancel();animator=null;}restoreRows();if(getParent() instanceof ViewGroup)((ViewGroup)getParent()).removeView(this);}
    @Override protected void onDetachedFromWindow(){done=null;if(animator!=null){animator.removeAllListeners();animator.cancel();animator=null;}restoreRows();super.onDetachedFromWindow();}
    private final class Effect extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);final Random rng=new Random(73);final ArrayList<Particle> particles=new ArrayList<>();final ArrayList<RectF> highlights=new ArrayList<>();float fraction;
        final int[] colors={0xff0088ff,0xff35d9ff,0xff8b7bff,0xffb5f5ff};
        final int[] pixelColors={0xff1765ff,0xff37e5ff,0xffa78bfa,0xffff8acc};
        final RectF pixelRect=new RectF();final Matrix sweepMatrix=new Matrix();final LinearGradient sweep=new LinearGradient(0,-dp(65),0,dp(65),new int[]{0x000088ff,0x500088ff,0xa080eaff,0x507c60ff,0x007c60ff},new float[]{0,.38f,.5f,.62f,1},Shader.TileMode.CLAMP);
        Effect(Context c){super(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        void seed(ArrayList<View> views){particles.clear();highlights.clear();int[] origin=new int[2];getLocationOnScreen(origin);for(View v:views){Rect bounds=new Rect();if(!v.getGlobalVisibleRect(bounds))continue;highlights.add(new RectF(bounds.left-origin[0],bounds.top-origin[1],bounds.right-origin[0],bounds.bottom-origin[1]));for(int j=0;j<UiPolish.cleanParticlesPerRow(pixelFusion,lowMotion,views.size());j++){Particle p=new Particle();p.x=bounds.left-origin[0]+rng.nextFloat()*bounds.width();p.y=bounds.top-origin[1]+rng.nextFloat()*bounds.height();p.vx=dp(85)*(rng.nextFloat()-.5f);p.vy=-dp(30+rng.nextFloat()*115);p.radius=dp(1+rng.nextFloat()*2.5f);p.delay=.12f+rng.nextFloat()*.2f;p.color=pixelFusion?pixelColors[j%pixelColors.length]:colors[j%colors.length];p.cx=bounds.exactCenterX()-origin[0];p.cy=bounds.exactCenterY()-origin[1];particles.add(p);}}}
        private void drawPixels(Canvas c,float t){
            paint.setShader(null);
            for(int i=0;i<highlights.size();i++){
                RectF b=highlights.get(i);float phase=(t-.08f-(i%6)*.025f)/.68f;if(phase<=0||phase>=1)continue;
                float alpha=(float)Math.sin(Math.PI*phase);float shrink=1-phase*.88f;
                pixelRect.set(b.centerX()-b.width()*.48f*shrink,b.centerY()-b.height()*.42f*shrink-dp(12)*phase,b.centerX()+b.width()*.48f*shrink,b.centerY()+b.height()*.42f*shrink-dp(12)*phase);
                paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(6));paint.setColor(0xff37e5ff);paint.setAlpha((int)(alpha*30));c.drawOval(pixelRect,paint);paint.setStrokeWidth(dp(1.5f));paint.setAlpha((int)(alpha*160));c.drawOval(pixelRect,paint);
            }
            paint.setStyle(Paint.Style.FILL);
            for(Particle p:particles){float age=(t-p.delay)/.72f;if(age<=0||age>=1)continue;
                float ease=age*age*(3-2*age),alpha=(float)Math.sin(Math.PI*age);
                float x=p.x+(p.cx-p.x)*ease*.72f+p.vx*age*.75f,y=p.y+(p.cy-p.y)*ease*.3f+p.vy*age*.75f;
                float side=p.radius*(1-age*.6f);paint.setColor(p.color);
                paint.setAlpha((int)(alpha*22));if(!lowMotion)c.drawRoundRect(x-side*2.6f,y-side*2.6f,x+side*2.6f,y+side*2.6f,dp(2),dp(2),paint);
                paint.setAlpha((int)(alpha*75));c.drawRect(x-side*1.6f,y-side*1.6f,x+side*1.6f,y+side*1.6f,paint);
                paint.setAlpha((int)(alpha*245));c.drawRect(x-side,y-side,x+side,y+side,paint);
            }
            paint.setAlpha(255);
        }
        @Override protected void onDraw(Canvas c){super.onDraw(c);float t=fraction;if(t<=0||t>=1)return;if(pixelFusion){drawPixels(c,t);return;}float w=getWidth(),h=getHeight(),glow=(float)Math.sin(Math.PI*t);float y=h*(1-t);paint.setStyle(Paint.Style.FILL);paint.setAlpha(255);sweepMatrix.setTranslate(0,y);sweep.setLocalMatrix(sweepMatrix);paint.setShader(sweep);c.drawRect(0,y-dp(65),w,y+dp(65),paint);paint.setShader(null);
            for(int i=0;i<5;i++){paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(2+i*4));paint.setColor(colors[i%colors.length]);paint.setAlpha((int)(glow*(34-i*5)));float inset=dp(2+i*2);c.drawRoundRect(inset,inset,w-inset,h-inset,dp(24),dp(24),paint);}paint.setStyle(Paint.Style.FILL);
            for(int i=0;i<highlights.size();i++){float phase=(t-.08f-(i%6)*.035f)/.42f;if(phase<=0||phase>=1)continue;RectF b=highlights.get(i);float strength=(float)Math.sin(Math.PI*phase);paint.setColor(0xff35d9ff);paint.setAlpha((int)(55*strength));c.drawRoundRect(b,dp(10),dp(10),paint);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(2));paint.setColor(0xff71eaff);paint.setAlpha((int)(180*strength));c.drawRoundRect(b,dp(10),dp(10),paint);paint.setStyle(Paint.Style.FILL);}
            for(Particle p:particles){float age=(t-p.delay)/.68f;if(age<0||age>=1)continue;paint.setColor(p.color);paint.setAlpha((int)(255*(1-age)));c.drawCircle(p.x+p.vx*age,p.y+p.vy*age,p.radius*(1-age*.65f),paint);}
            paint.setAlpha(255);
        }
    }
    private static final class Particle {float x,y,vx,vy,radius,delay,cx,cy;int color;}
}
