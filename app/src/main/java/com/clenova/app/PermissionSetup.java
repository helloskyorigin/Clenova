package com.clenova.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;

/** Requests access only on an explicit tap; deny or skip still reaches Home. */
final class PermissionSetup {
    static final int MEDIA=210, MEDIA_SETTINGS=214;
    private final Activity host;
    private final DevicePermissions permissions;
    private final Runnable finished;
    private final PermissionSetupView view;
    private int pending;
    private String message="";

    PermissionSetup(Activity activity,Bundle state,boolean dark,Runnable done){
        host=activity;permissions=new DevicePermissions(host);finished=done;
        if(state!=null){
            int code=state.getInt("access_pending");
            pending=code==MEDIA||code==MEDIA_SETTINGS?code:0;
            message=state.getString("access_message","");
        }
        view=new PermissionSetupView(host,dark,this::allow,this::complete);refresh();
    }
    PermissionSetupView view(){return view;}
    boolean busy(){return pending!=0;}
    void save(Bundle out){out.putInt("access_pending",pending);out.putString("access_message",message);}
    private void allow(){
        if(busy()||host.isFinishing()||host.isDestroyed())return;
        String access=permissions.snapshot().media;if("Allowed".equals(access))return;
        message="";
        try{
            if("Limited".equals(access)||ToolAccess.settingsNeeded(host,ToolAccess.MEDIA)){
                pending=MEDIA_SETTINGS;refresh();
                host.startActivityForResult(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package",host.getPackageName(),null)),MEDIA_SETTINGS);
            }else{
                pending=MEDIA;refresh();
                String[] names=ToolAccess.requestNames(ToolAccess.MEDIA);ToolAccess.remember(host,names);
                host.requestPermissions(names,MEDIA);
            }
        }catch(RuntimeException error){pending=0;message="Android could not open the permission request.";refresh();}
    }
    private void complete(){if(!busy()&&!host.isFinishing()&&!host.isDestroyed())finished.run();}
    boolean permissionResult(int code){return finishedRequest(code,MEDIA);}
    boolean activityResult(int code,int result,Intent data){return finishedRequest(code,MEDIA_SETTINGS);}
    private boolean finishedRequest(int code,int expected){
        if(code!=expected)return false;
        if(pending==code){pending=0;message="";refresh();}
        return true;
    }
    void refresh(){view.display(permissions.snapshot().media,busy(),message);}
}
