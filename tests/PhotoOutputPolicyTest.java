package com.clenova.app;
import java.util.Arrays;
public final class PhotoOutputPolicyTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args){
        check(Arrays.equals(PhotoOutputPolicy.target(1800,1200,1280),new int[]{1280,853}),"landscape ratio");
        check(Arrays.equals(PhotoOutputPolicy.target(1200,1800,1280),new int[]{853,1280}),"portrait ratio");
        check(Arrays.equals(PhotoOutputPolicy.target(32,16,1280),new int[]{32,16}),"no upscale");
        check(PhotoOutputPolicy.validDimensions(1800,1200,853,1280,1280),"orientation swap");
        check(!PhotoOutputPolicy.validDimensions(1800,1200,1280,1280,1280),"distortion rejected");
        check(!PhotoOutputPolicy.validDimensions(32,16,64,32,1280),"enlargement rejected");
        check(PhotoOutputPolicy.legacySample(10000,5000,1280)==4,"legacy sample bounded");
        check(!PhotoOutputPolicy.memoryBudget(10000,10000,3200,32L*1024*1024,true),"legacy low heap denied");
        check(PhotoOutputPolicy.memoryBudget(1800,1200,1280,128L*1024*1024,true),"normal legacy decode");
        check(!PhotoOutputPolicy.memoryBudget(4000,4000,3200,16L*1024*1024,false),"modern low heap denied");
        check(PhotoOutputPolicy.outputBudget(PhotoOutputPolicy.RESERVE,1800,1200,1280)==0,"disk reserve");
        check(PhotoOutputPolicy.outputBudget(PhotoOutputPolicy.RESERVE+100,1800,1200,1280)==100,"available output bound");
        check(PhotoOutputPolicy.outputBudget(Long.MAX_VALUE,32,16,1280)==32L*16*8+1024*1024,"pixel-based disk cap");
        System.out.println("Photo output bounds policy passed");
    }
}
