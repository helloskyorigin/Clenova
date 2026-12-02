package com.clenova.app;

import android.content.Context;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** One optional media decision on first launch; tools request their own specialized access. */
final class PermissionSetupView extends SetupLayout {
    private final String language;
    private final TextView status,feedback;
    private final Button allowButton,continueButton;

    PermissionSetupView(Context context,boolean dark,Runnable request,Runnable done){
        super(context,dark);
        language=new AppPreferences(context).language();
        intro("CLENOVA",tr("Device permissions"),tr("Allow photos and videos to find files you may want to clean up."));
        LinearLayout item=card(),top=row(),copy=column();
        append(copy,label(tr("Photos & videos"),16,colors.ink,600),0);
        status=label("",12,colors.muted,500);append(copy,status,3);
        top.addView(copy,new LayoutParams(0,-2,1f));
        allowButton=action(tr("Allow"),true);allowButton.setMinWidth(dp(82));
        allowButton.setOnClickListener(v->request.run());top.addView(allowButton,new LayoutParams(-2,-2));
        append(item,top,0);append(body,item,8);
        append(body,label(tr("Nothing is deleted or uploaded during setup. File removal always requires your approval."),12,colors.success,500),12);
        feedback=label("",13,colors.ink,500);feedback.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        feedback.setVisibility(View.GONE);append(body,feedback,8);
        continueButton=action(tr("Not now"),true);continueButton.setOnClickListener(v->done.run());append(footer,continueButton,8);
        append(footer,label(tr("Tools will ask for other access only when you need it."),11,colors.muted,400),5);
    }

    private String tr(String text){return AppStrings.translate(language,text);}
    void display(String value,boolean busy,String message){
        boolean full="Allowed".equals(value),limited="Limited".equals(value);
        status.setText(tr(value));status.setTextColor(full||limited?colors.success:colors.muted);
        String label=tr(full?"Allowed":limited?"Manage":"Allow");
        allowButton.setText(label);allowButton.setContentDescription(label+" "+tr("Photos & videos"));
        enabled(allowButton,!full&&!busy);
        continueButton.setText(tr(full||limited?"Continue to CLENOVA":"Not now"));
        feedback.setText(tr(message));feedback.setVisibility(message.isEmpty()?View.GONE:View.VISIBLE);
        enabled(continueButton,!busy);
    }
}
