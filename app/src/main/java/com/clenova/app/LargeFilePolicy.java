package com.clenova.app;
import java.util.Locale;

/** Local SAF document paths only; no ambiguous or root-wide removal. */
final class LargeFilePolicy {
    private LargeFilePolicy(){}
    static String identity(String authority,String id){
        String value=id==null?"":id;
        if("com.android.externalstorage.documents".equals(authority))value=value.toLowerCase(Locale.ROOT);
        return authority+":"+value;
    }
    private static String[] parts(String id){
        if(id==null)return null;int colon=id.indexOf(':');
        if(colon<=0||colon==id.length()-1||id.indexOf(':',colon+1)>=0)return null;
        String[] parts=id.substring(colon+1).split("/",-1);
        for(String part:parts)if(part.isEmpty()||part.equals(".")||part.equals("..")||part.indexOf('\\')>=0)return null;
        if(parts[0].equalsIgnoreCase("Android"))return null;
        return parts;
    }
    static boolean validFolder(String id){return parts(id)!=null;}
    static boolean validFile(String id){String[] p=parts(id);return p!=null&&p.length>=2;}
    static boolean safeRoot(String id,String root){String[] p=parts(id);return p!=null&&p.length>=2&&p[0].equalsIgnoreCase(root);}
    static boolean childOf(String root,String child){
        return validFolder(root)&&validFile(child)&&child.startsWith(root+"/");
    }
}
