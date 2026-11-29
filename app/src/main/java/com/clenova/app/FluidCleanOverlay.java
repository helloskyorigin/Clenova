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
    private ValueAnimator animator;
    private Runnable done;
    private final ArrayList<View> animated=new ArrayList<>();
    FluidCleanOverlay(Context context){
        super(context);setClickable(true);setFocusable(true);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        effect=new Effect(context);addView(effect,new LayoutParams(-1,-1));
        message=new TextView(context);message.setTextColor(Color.WHITE);message.setTextSize(14);message.setTypeface(null,android.graphics.Typeface.BOLD);message.setGravity(Gravity.CENTER);message.setPadding(dp(20),dp(10),dp(20),dp(10));
        android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xff006be8,0xff087ff5,0xff7666dd});bg.setCornerRadius(dp(32));message.setBackground(bg);
        LayoutParams params=new LayoutParams(-2,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);params.topMargin=dp(66);params.leftMargin=dp(12);params.rightMargin=dp(12);addView(message,params);message.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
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
        collect(root,ids,animated);effect.seed(animated);done=finish;
        animator=ValueAnimator.ofFloat(0,1);animator.setDuration(1450);animator.setInterpolator(new android.view.animation.LinearInterpolator());
        animator.addUpdateListener(a->{float t=(Float)a.getAnimatedValue();effect.fraction=t;effect.invalidate();for(int i=0;i<animated.size();i++){View v=animated.get(i);float f=Math.max(0,Math.min(1,(t-.17f-(i%6)*.035f)/.62f));float ease=f*f*(3-2*f);v.setAlpha(1-ease);v.setScaleX(1-.77f*ease);v.setScaleY(1-.77f*ease);v.setTranslationY(-dp(26)*ease);}});
        animator.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator a){Runnable callback=done;done=null;animator=null;if(callback!=null&&isAttachedToWindow())callback.run();}});
        performHapticFeedback(HapticFeedbackConstants.CONFIRM);animator.start();
    }
    void dispose(){done=null;if(animator!=null){animator.cancel();animator=null;}for(View v:animated){v.setAlpha(1);v.setScaleX(1);v.setScaleY(1);v.setTranslationY(0);}animated.clear();if(getParent() instanceof ViewGroup)((ViewGroup)getParent()).removeView(this);}
    @Override protected void onDetachedFromWindow(){done=null;if(animator!=null){animator.cancel();animator=null;}super.onDetachedFromWindow();}
    private final class Effect extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);final Random rng=new Random(73);final ArrayList<Particle> particles=new ArrayList<>();final ArrayList<RectF> highlights=new ArrayList<>();float fraction;
        final int[] colors={0xff0088ff,0xff35d9ff,0xff8b7bff,0xffb5f5ff};
        Effect(Context c){super(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        void seed(ArrayList<View> views){particles.clear();highlights.clear();int[] origin=new int[2];getLocationOnScreen(origin);for(View v:views){Rect bounds=new Rect();if(!v.getGlobalVisibleRect(bounds))continue;highlights.add(new RectF(bounds.left-origin[0],bounds.top-origin[1],bounds.right-origin[0],bounds.bottom-origin[1]));for(int j=0;j<24&&particles.size()<480;j++){Particle p=new Particle();p.x=bounds.left-origin[0]+rng.nextFloat()*bounds.width();p.y=bounds.top-origin[1]+rng.nextFloat()*bounds.height();p.vx=dp(85)*(rng.nextFloat()-.5f);p.vy=-dp(30+rng.nextFloat()*115);p.radius=dp(1+rng.nextFloat()*2.5f);p.delay=.12f+rng.nextFloat()*.2f;p.color=colors[j%colors.length];particles.add(p);}}}
        @Override protected void onDraw(Canvas c){super.onDraw(c);float t=fraction;if(t<=0||t>=1)return;float w=getWidth(),h=getHeight(),glow=(float)Math.sin(Math.PI*t);float y=h*(1-t);paint.setStyle(Paint.Style.FILL);paint.setAlpha(255);paint.setShader(new LinearGradient(0,y-dp(65),0,y+dp(65),new int[]{0x000088ff,0x500088ff,0xa080eaff,0x507c60ff,0x007c60ff},new float[]{0,.38f,.5f,.62f,1},Shader.TileMode.CLAMP));c.drawRect(0,y-dp(65),w,y+dp(65),paint);paint.setShader(null);
            for(int i=0;i<5;i++){paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(2+i*4));paint.setColor(colors[i%colors.length]);paint.setAlpha((int)(glow*(34-i*5)));float inset=dp(2+i*2);c.drawRoundRect(inset,inset,w-inset,h-inset,dp(24),dp(24),paint);}paint.setStyle(Paint.Style.FILL);
            for(int i=0;i<highlights.size();i++){float phase=(t-.08f-(i%6)*.035f)/.42f;if(phase<=0||phase>=1)continue;RectF b=highlights.get(i);float strength=(float)Math.sin(Math.PI*phase);paint.setColor(0xff35d9ff);paint.setAlpha((int)(55*strength));c.drawRoundRect(b,dp(10),dp(10),paint);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(2));paint.setColor(0xff71eaff);paint.setAlpha((int)(180*strength));c.drawRoundRect(b,dp(10),dp(10),paint);paint.setStyle(Paint.Style.FILL);}
            for(Particle p:particles){float age=(t-p.delay)/.68f;if(age<0||age>=1)continue;paint.setColor(p.color);paint.setAlpha((int)(255*(1-age)));c.drawCircle(p.x+p.vx*age,p.y+p.vy*age,p.radius*(1-age*.65f),paint);}
            paint.setAlpha(255);
        }
    }
    private static final class Particle {float x,y,vx,vy,radius,delay;int color;}
}
