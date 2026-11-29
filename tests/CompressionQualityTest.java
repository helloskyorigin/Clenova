package com.clenova.app;
public final class CompressionQualityTest {
    private static void require(boolean result,String label){if(!result)throw new AssertionError(label);}
    public static void main(String[] args){
        require(CompressionQuality.photoDimensions(2048,1024,2048),"bounded photo");
        require(!CompressionQuality.photoDimensions(2049,1024,2048),"oversize photo");
        require(!CompressionQuality.photoDimensions(0,100,2048),"invalid photo");
        require(CompressionQuality.targetHeight(1920,1080,720)==720,"landscape");
        require(CompressionQuality.targetHeight(1080,1920,720)==720,"portrait");
        require(CompressionQuality.targetHeight(4000,1000,720)==320,"wide clip");
        require(CompressionQuality.targetHeight(320,240,720)==240,"no upscale");
        require(CompressionQuality.videoDimensions(1920,1080,1280,720,720),"landscape output");
        require(CompressionQuality.videoDimensions(1080,1920,406,720,720),"portrait output");
        require(!CompressionQuality.videoDimensions(1920,1080,720,720,720),"stretched output");
        require(!CompressionQuality.videoDimensions(1920,1080,1920,1080,720),"preset exceeded");
        require(CompressionQuality.durationMatches(3000,2900),"small timestamp variation");
        require(!CompressionQuality.durationMatches(3000,2000),"truncated short clip");
        require(!CompressionQuality.durationMatches(100,1),"truncated tiny clip");
        require(CompressionQuality.estimateBytes(1000000,true,10000)>CompressionQuality.estimateBytes(1000000,false,10000),"audio estimate");
        System.out.println("CompressionQuality: 15 cases passed");
    }
}
