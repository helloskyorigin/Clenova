package com.clenova.app;
public final class ScreenshotPolicyTest {
    private static void expect(boolean expected,String path){
        if(ScreenshotPolicy.isScreenshotFolder(path)!=expected)throw new AssertionError("Unexpected classification: "+path);
    }
    public static void main(String[] args){
        expect(true,"Pictures/Screenshots/");
        expect(true,"DCIM/SCREENSHOTS/");
        expect(true,"Pictures/screenshot/nested/");
        expect(true,"Screenshots");
        expect(false,"Pictures/ScreenshotsBackup/");
        expect(false,"Pictures/MyScreenshot/");
        expect(false,"Pictures/Camera/");
        expect(false,"Pictures/screenshot.png/");
        expect(false,"");
        expect(false,null);
        System.out.println("Screenshot folder policy passed");
    }
}
