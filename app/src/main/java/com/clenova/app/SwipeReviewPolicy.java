package com.clenova.app;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Pure gesture and bounded, identity-bound session recovery rules. */
final class SwipeReviewPolicy {
    static final int MAX_RESTORED=500;
    private SwipeReviewPolicy(){}
    static boolean horizontal(float dx,float dy,float threshold){
        return Float.isFinite(dx)&&Float.isFinite(dy)&&threshold>0&&Math.abs(dx)>threshold&&Math.abs(dx)>1.25f*Math.abs(dy);
    }
    static List<String> restoreOrder(List<String> chronological,Set<String> queued){
        LinkedHashSet<String> selected=new LinkedHashSet<>();
        for(String id:chronological)if(queued.contains(id)&&selected.size()<MAX_RESTORED)selected.add(id);
        for(int n=chronological.size()-1;n>=0&&selected.size()<MAX_RESTORED;n--)selected.add(chronological.get(n));
        LinkedHashSet<String> ordered=new LinkedHashSet<>();
        for(String id:chronological)if(selected.contains(id))ordered.add(id);
        return new ArrayList<>(ordered);
    }
    static String identity(long bytes,long modified,long generation,long added,String version,String name,String path,String volume,String mime,int width,int height){
        try{
            MessageDigest md=MessageDigest.getInstance("SHA-256");
            for(String field:new String[]{Long.toString(bytes),Long.toString(modified),Long.toString(generation),Long.toString(added),version,name,path,volume,mime,Integer.toString(width),Integer.toString(height)}){
                if(field==null){md.update((byte)0);continue;}
                byte[] data=field.getBytes(StandardCharsets.UTF_8);md.update((byte)1);md.update(new byte[]{(byte)(data.length>>>24),(byte)(data.length>>>16),(byte)(data.length>>>8),(byte)data.length});md.update(data);
            }
            byte[] digest=md.digest();StringBuilder out=new StringBuilder(64);
            for(byte x:digest){int value=x&255;out.append(Character.forDigit(value>>>4,16)).append(Character.forDigit(value&15,16));}
            return out.toString();
        }catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }
}
