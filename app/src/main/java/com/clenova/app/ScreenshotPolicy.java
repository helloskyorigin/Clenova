package com.clenova.app;
import java.util.Locale;

/** Conservative folder-segment classification; a screenshot-like filename alone is not evidence. */
final class ScreenshotPolicy {
    private ScreenshotPolicy(){}
    static boolean isScreenshotFolder(String path){
        if(path==null||path.isEmpty())return false;
        for(String segment:path.toLowerCase(Locale.ROOT).split("/")){
            if(segment.equals("screenshots")||segment.equals("screenshot"))return true;
        }
        return false;
    }
}
