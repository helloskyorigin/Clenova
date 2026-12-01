package com.clenova.app;

public final class VisualSimilarityPolicyTest {
    private static void check(boolean value,String label){if(!value)throw new AssertionError(label);}
    private static int[] photo(boolean flipped,int shift){
        int[] pixels=new int[1024];for(int y=0;y<32;y++)for(int x=0;x<32;x++){
            int value=((x<16)^flipped)?64:192;int v=Math.min(255,value+shift);
            pixels[y*32+x]=0xff000000|(v<<16)|(v<<8)|v;
        }return pixels;
    }
    private static boolean match(long a,long b,int[] left,int[] right,int w,int h){return VisualSimilarityPolicy.close(a,b,128,128,128,128,128,128,1000,1000,w,h,left,right);}
    public static void main(String[] args){
        int[] left=VisualSimilarityPolicy.spatial(photo(false,0)),similar=VisualSimilarityPolicy.spatial(photo(false,4)),different=VisualSimilarityPolicy.spatial(photo(true,0));
        check(match(0,0,left,left,1000,1000),"identical descriptors");
        check(match(0,1,left,similar,1000,1000),"minor brightness shift");
        check(!match(0,0,left,different,1000,1000),"same average color and hash must not override spatial differences");
        check(!match(0,63,left,left,1000,1000),"hash distance limit");
        check(!match(0,0,left,left,1500,1000),"aspect ratio mismatch");
        check(!match(0,0,left,left,1000,0),"invalid dimensions");
        check(!match(0,0,left,null,1000,1000),"missing descriptor");
        check(!VisualSimilarityPolicy.close(0,0,0,0,0,128,128,128,1000,1000,1000,1000,left,left),"global color mismatch");
        int[] local=left.clone();for(int i=0;i<7*3;i++)local[i]=255;
        check(!match(0,0,left,local,1000,1000),"too many changed regions");
        System.out.println("VisualSimilarityPolicyTest PASS");
    }
}
