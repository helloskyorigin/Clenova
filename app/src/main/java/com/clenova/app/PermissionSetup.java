package com.clenova.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

/** Requests are individually initiated by the user; nothing is required to enter the app. */
final class PermissionSetup {
    static final int MEDIA=210, NOTIFICATIONS=211, USAGE=212, FOLDER=213, MEDIA_SETTINGS=214, NOTIFICATION_SETTINGS=215;
    private final Activity host;
    private final DevicePermissions permissions;
    private final SetupFolderAccess folders;
    private final Runnable finished;
    private final PermissionSetupView view;
    private int pending;
    private String message="";
    PermissionSetup(Activity activity,Bundle state,boolean dark,Runnable done){
        host=activity;permissions=new DevicePermissions(host);folders=new SetupFolderAccess(host);finished=done;
        if(state!=null){int code=state.getInt("access_pending");pending=code>=MEDIA&&code<=NOTIFICATION_SETTINGS?code:0;message=state.getString("access_message","");}
        view=new PermissionSetupView(host,dark,this::allow,this::complete);render();
    }
    PermissionSetupView view(){return view;}
    boolean busy(){return pending!=0;}
    void save(Bundle out){out.putInt("access_pending",pending);out.putString("access_message",message);}
    private void render(){
        DevicePermissions.Snapshot s=permissions.snapshot();
        boolean folder=folders.current()!=null,usage=UnusedAppScan.allowed(host);
        boolean media="Allowed".equals(s.media),notifications="Allowed".equals(s.notifications);
        view.display(new String[]{s.media,folder?"Selected folder":"Not selected",usage?"Allowed":"Not allowed",s.notifications},
            new String[]{media?"Allowed":"Limited".equals(s.media)?"Manage":"Allow",folder?"Change":"Choose",usage?"Allowed":"Allow",notifications?"Allowed":"Allow"},
            new boolean[]{!media,true,!usage,!notifications},busy(),message);
    }
    private android.content.SharedPreferences flags(){return host.getSharedPreferences("clenova_permission_requests",Activity.MODE_PRIVATE);}
    private void request(int code,String[] names){
        pending=code;message="";render();
        try{host.requestPermissions(names,code);}catch(RuntimeException e){pending=0;message="Android could not open the permission request.";render();}
    }
    private void external(int code,Intent intent){
        pending=code;message="";render();
        try{host.startActivityForResult(intent,code);}catch(RuntimeException e){pending=0;message="Android could not open this access setting.";render();}
    }
    private Intent appSettings(){return new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package",host.getPackageName(),null));}
    private void allow(int index){
        if(busy()||host.isFinishing()||host.isDestroyed())return;
        if(index==0){
            String access=permissions.snapshot().media;if("Allowed".equals(access))return;
            if("Limited".equals(access)||ToolAccess.settingsNeeded(host,ToolAccess.MEDIA)){external(MEDIA_SETTINGS,appSettings());return;}
            String[] names=ToolAccess.requestNames(ToolAccess.MEDIA);ToolAccess.remember(host,names);request(MEDIA,names);
        }else if(index==1){
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);external(FOLDER,i);
        }else if(index==2){if(!UnusedAppScan.allowed(host))external(USAGE,new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));}
        else if(index==3){
            if(Build.VERSION.SDK_INT>=33&&!permissions.granted(Manifest.permission.POST_NOTIFICATIONS)&&(!flags().getBoolean("notifications_requested",false)||host.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))){
                flags().edit().putBoolean("notifications_requested",true).apply();request(NOTIFICATIONS,new String[]{Manifest.permission.POST_NOTIFICATIONS});
            }else external(NOTIFICATION_SETTINGS,new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,host.getPackageName()));
        }
    }
    private void complete(){if(!busy()&&!host.isFinishing()&&!host.isDestroyed())finished.run();}
    boolean permissionResult(int code){
        if(code!=MEDIA&&code!=NOTIFICATIONS)return false;if(pending!=code)return true;pending=0;
        message=code==MEDIA?"Media access: "+permissions.snapshot().media:"Notifications: "+permissions.snapshot().notifications;render();return true;
    }
    boolean activityResult(int code,int result,Intent data){
        if(code<USAGE||code>NOTIFICATION_SETTINGS)return false;if(pending!=code)return true;pending=0;
        if(code==FOLDER)message=result==Activity.RESULT_OK?(folders.save(data)?"Folder access granted.":"Choose a supported local subfolder."):"No folder selected.";
        else if(code==USAGE)message=UnusedAppScan.allowed(host)?"Usage access granted.":"Usage access not enabled.";
        else if(code==MEDIA_SETTINGS)message="Media access: "+permissions.snapshot().media;
        else message="Notifications: "+permissions.snapshot().notifications;
        render();return true;
    }
    void refresh(){render();}
}
