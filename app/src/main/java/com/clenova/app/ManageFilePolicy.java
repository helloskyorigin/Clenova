package com.clenova.app;
import java.io.*;
import java.security.MessageDigest;

final class ManageFilePolicy {
    private ManageFilePolicy(){}
    static boolean validName(String name){
        if(name==null||name.isEmpty()||name.length()>200||name.equals(".")||name.equals("..")||!name.equals(name.trim()))return false;
        for(int i=0;i<name.length();i++){char c=name.charAt(i);if(c<32||c==127||c=='/'||c=='\\'||c==':')return false;}return true;
    }
    static boolean insideTree(String root,String id){
        return LargeFilePolicy.validFolder(root)&&LargeFilePolicy.validFolder(id)&&(root.equals(id)||LargeFilePolicy.childOf(root,id));
    }
    static boolean directChild(String parent,String id){return LargeFilePolicy.childOf(parent,id)&&id.indexOf('/',parent.length()+1)<0;}
    static String destination(String parent,String name){return LargeFilePolicy.validFolder(parent)&&validName(name)?parent+"/"+name:null;}
    static byte[] transfer(InputStream in,OutputStream out,long expected,Runnable check)throws Exception{
        if(in==null||expected<0)throw new IOException("Unknown file length");
        MessageDigest digest=MessageDigest.getInstance("SHA-256");byte[] buffer=new byte[65536];long count=0;int n;
        while((n=in.read(buffer))!=-1){check.run();if(n==0||n>expected-count)throw new IOException("File length changed");if(out!=null)out.write(buffer,0,n);digest.update(buffer,0,n);count+=n;}
        check.run();if(count!=expected)throw new IOException("File length changed");return digest.digest();
    }
}
