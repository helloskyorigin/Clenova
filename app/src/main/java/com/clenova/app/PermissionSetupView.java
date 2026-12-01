package com.clenova.app;

import android.content.Context;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** One native permissions surface. All status values are supplied by Android. */
final class PermissionSetupView extends SetupLayout {
    private static final String[] TITLES={"Photos & videos","File access","App usage","Notifications"};
    private static final String[] DETAILS={"Find and review accessible photos and videos.","Browse a folder you choose. Read-only access.","Find rarely used apps. No uninstall permission.","Optional cleanup reminders."};
    private final TextView[] status=new TextView[4];
    private final Button[] actions=new Button[4];
    private final Button continueButton;
    private final TextView feedback;
    PermissionSetupView(Context context,boolean dark,java.util.function.IntConsumer request,Runnable done){
        super(context,dark);
        intro("CLENOVA","Device permissions","Choose the access you want to give. You can change it later in Settings.");
        for(int i=0;i<TITLES.length;i++){
            final int index=i;LinearLayout item=card();LinearLayout top=row(),copy=column();
            append(copy,label(TITLES[i],16,colors.ink,600),0);
            status[i]=label("Checking…",12,colors.muted,500);append(copy,status[i],3);
            top.addView(copy,new LayoutParams(0,-2,1f));
            actions[i]=action("Allow",false);actions[i].setMinWidth(dp(82));actions[i].setContentDescription("Allow "+TITLES[i]);actions[i].setOnClickListener(v->request.accept(index));top.addView(actions[i],new LayoutParams(-2,-2));append(item,top,0);
            append(item,label(DETAILS[i],12,colors.muted,400),5);append(body,item,8);
        }
        append(body,label("Nothing is deleted or uploaded during setup. File removal always requires your approval.",12,colors.success,500),12);
        feedback=label("",13,colors.ink,500);feedback.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);feedback.setVisibility(GONE);append(body,feedback,8);
        continueButton=action("Continue to CLENOVA",true);append(footer,continueButton,8);continueButton.setOnClickListener(v->done.run());
        append(footer,label("You can continue with limited or no access.",11,colors.muted,400),5);
    }
    void display(String[] values,String[] labels,boolean[] active,boolean busy,String message){
        for(int i=0;i<status.length;i++){
            status[i].setText(values[i]);status[i].setTextColor(values[i].equals("Allowed")||values[i].equals("Selected folder")?colors.success:colors.muted);
            actions[i].setText(labels[i]);actions[i].setContentDescription(labels[i]+" "+TITLES[i]);enabled(actions[i],!busy&&active[i]);
        }
        feedback.setText(message);feedback.setVisibility(message.isEmpty()?GONE:VISIBLE);
        enabled(continueButton,!busy);
    }
}
