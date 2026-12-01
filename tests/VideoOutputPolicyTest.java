package com.clenova.app;
public final class VideoOutputPolicyTest {
    public static void main(String[] args){
        if(VideoOutputPolicy.diskSafe(-1)||VideoOutputPolicy.diskSafe(0)||VideoOutputPolicy.diskSafe(VideoOutputPolicy.DISK_RESERVE)||!VideoOutputPolicy.diskSafe(VideoOutputPolicy.DISK_RESERVE+1)||!VideoOutputPolicy.diskSafe(Long.MAX_VALUE))throw new AssertionError("Live disk reserve");
        System.out.println("Video disk reserve policy passed");
    }
}
