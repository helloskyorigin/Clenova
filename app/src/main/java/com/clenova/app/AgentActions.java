package com.clenova.app;
import java.util.Locale;

/** Local, explicitly bounded routing; no AI or arbitrary action execution. */
final class AgentActions {
    static final int PHOTO_COMPRESS=10, VIDEO_COMPRESS=11, RELAY_ACTION_COUNT=10;
    static final String[] TITLES={"Find space to recover","Review duplicate photos","Review unused apps","Review file protection","Review downloads","Review large videos","Review screenshots","Review similar photos","Review large files","Review unnecessary files","Compress photos","Compress videos"};
    static final String[] DESCRIPTIONS={
        "Check accessible photos and videos and show cleanup candidates.","Find exact duplicate photos and keep at least one copy.","Check available Android usage history and review rarely used apps.","Open protection settings and choose what stays protected.","Review files you select in Android Files.","Find accessible large videos for review.","Find accessible screenshots for review.","Find visually similar photos for manual review.","Check selected files and folders for large files.","Review selected temporary-looking files and old installers.","Create smaller photo copies while keeping originals.","Create smaller video copies while keeping originals."};
    static final String[] BUTTONS={"Start Smart Scan","Review duplicates","Review apps","Open protection","Open Downloads","Review videos","Review screenshots","Review similar photos","Open Large files","Open Unnecessary files","Open photo compressor","Open video compressor"};
    /** Capability declarations describe existing native routes, never authorization to mutate data. */
    enum Execution { MEDIA_SCAN, UNUSED_APPS, PROTECTION, DOWNLOADS, LARGE_FILES, CLUTTER, PHOTO_COPY, VIDEO_COPY }
    enum Scope { NONE, PHOTOS, VIDEOS, MEDIA, NATIVE }
    enum Scan { NONE, ALL, EXACT_AND_SCREENSHOTS, VIDEOS, PHOTOS }
    enum Review { FRESH_MEDIA_APPROVAL, NATIVE_UNINSTALL, USER_SETTINGS, NATIVE_FILE_REVIEW, COPY_SAVE }
    static final class Capability {
        final int id,category;
        final Execution execution;
        final Scope scope;
        final Scan scan;
        final Review review;
        final boolean relayEligible;
        Capability(int id,Execution execution,Scope scope,Scan scan,int category,Review review,boolean relayEligible){
            this.id=id;this.execution=execution;this.scope=scope;this.scan=scan;this.category=category;this.review=review;this.relayEligible=relayEligible;
        }
    }
    private static final Capability[] CAPABILITIES={
        new Capability(0,Execution.MEDIA_SCAN,Scope.MEDIA,Scan.ALL,-1,Review.FRESH_MEDIA_APPROVAL,true),
        new Capability(1,Execution.MEDIA_SCAN,Scope.PHOTOS,Scan.EXACT_AND_SCREENSHOTS,0,Review.FRESH_MEDIA_APPROVAL,true),
        new Capability(2,Execution.UNUSED_APPS,Scope.NATIVE,Scan.NONE,-1,Review.NATIVE_UNINSTALL,true),
        new Capability(3,Execution.PROTECTION,Scope.NONE,Scan.NONE,-1,Review.USER_SETTINGS,true),
        new Capability(4,Execution.DOWNLOADS,Scope.NATIVE,Scan.NONE,-1,Review.NATIVE_FILE_REVIEW,true),
        new Capability(5,Execution.MEDIA_SCAN,Scope.VIDEOS,Scan.VIDEOS,1,Review.FRESH_MEDIA_APPROVAL,true),
        new Capability(6,Execution.MEDIA_SCAN,Scope.PHOTOS,Scan.EXACT_AND_SCREENSHOTS,2,Review.FRESH_MEDIA_APPROVAL,true),
        new Capability(7,Execution.MEDIA_SCAN,Scope.PHOTOS,Scan.PHOTOS,3,Review.FRESH_MEDIA_APPROVAL,true),
        new Capability(8,Execution.LARGE_FILES,Scope.NATIVE,Scan.NONE,-1,Review.NATIVE_FILE_REVIEW,true),
        new Capability(9,Execution.CLUTTER,Scope.NATIVE,Scan.NONE,-1,Review.NATIVE_FILE_REVIEW,true),
        new Capability(10,Execution.PHOTO_COPY,Scope.NATIVE,Scan.NONE,-1,Review.COPY_SAVE,false),
        new Capability(11,Execution.VIDEO_COPY,Scope.NATIVE,Scan.NONE,-1,Review.COPY_SAVE,false)
    };
    static Capability capability(int task){return task>=0&&task<CAPABILITIES.length?CAPABILITIES[task]:null;}
    static boolean isMediaScan(int task){Capability c=capability(task);return c!=null&&c.execution==Execution.MEDIA_SCAN;}
    static boolean isNativeTool(int task){Capability c=capability(task);return c!=null&&c.execution!=Execution.MEDIA_SCAN;}
    static boolean relayEligible(int task){Capability c=capability(task);return c!=null&&c.relayEligible;}
    static boolean canStart(int task,int proposal,boolean foreground,boolean visible,boolean busy,boolean settings,boolean ending){
        return capability(task)!=null&&task==proposal&&foreground&&visible&&!busy&&!settings&&!ending;
    }
    // Scanning may inspect other categories for retention safety; review only the requested scope.
    static int mediaCategory(int task){Capability c=capability(task);return c!=null?c.category:-1;}
    static boolean allowsMediaCategory(int task,int category){
        return isMediaScan(task)&&category>=0&&category<4&&(task==0||mediaCategory(task)==category);
    }
    static int route(String request){
        if(request==null)return -1;
        String q=request.toLowerCase(Locale.ROOT).trim().replaceAll("\\s+"," ");
        // Reject ambiguous multi-action requests and arbitrary instructions. Always show plan before routing.
        if(q.contains(" and ")||q.contains(";")||q.contains(" except ")||q.contains(" without ")||q.contains("don't ")||q.contains("do not ")||q.contains(" not "))return -1;
        // Exact natural-language aliases for low storage and requested recovery amounts.
        // These start a scan, never promise an amount or silently delete data.
        if(q.matches("(?:my )?(?:phone|mobile|storage)(?: storage)? (?:is )?(?:almost full|running out of space|low on space)[?!. ]*|(?:mera |mere )?(?:phone|mobile) (?:me|mein) (?:space|storage|jagah) kam (?:hai|ho gayi hai)[?!. ]*|(?:मेरे )?(?:फोन|फ़ोन|मोबाइल) में जगह कम है[?!. ]*"))return 0;
        if(q.matches("(?:please )?(?:i need |i want to free |free up )[0-9]+(?:\\.[0-9]+)? ?(?:gb|mb) (?:of )?(?:free space|space|storage)[?!. ]*|[0-9]+(?:\\.[0-9]+)? ?(?:gb|mb) (?:space |storage )?(?:khali|free) (?:karo|kar do)[?!. ]*|[0-9]+(?:\\.[0-9]+)? ?(?:जीबी|एमबी|gb|mb) (?:जगह )?खाली (?:करो|कर दो)[?!. ]*"))return 0;
        // Copy-only optimization is local and requires an explicit, single-category request.
        if(q.matches("(?:(?:please |can you |help me )?compress (?:my |a |some |the )?(?:photos?|pictures?|images?)|(?:open |start )(?:the )?photo compressor|(?:my |mere |meri |mera )?(?:photos?|images?) (?:ko )?compress (?:karo|kar do|karde)|(?:फोटो|फ़ोटो) (?:को )?(?:कंप्रेस|छोटा) (?:करो|कर दो))[?!. ]*"))return PHOTO_COMPRESS;
        if(q.matches("(?:(?:please |can you |help me )?compress (?:my |a |some |the )?videos?|(?:open |start )(?:the )?video compressor|(?:my |mere |meri |mera )?videos? (?:ko )?compress (?:karo|kar do|karde)|वीडियो (?:को )?(?:कंप्रेस|छोटा) (?:करो|कर दो))[?!. ]*"))return VIDEO_COMPRESS;
        // Explicit single-category requests, including natural Hinglish and Hindi.
        if(q.matches("(?:please )?(?:find|show|check|review|clean|remove|delete) (?:my |the )?(?:exact )?duplicate (?:photos?|pictures?|images?)[?!. ]*"))return 1;
        if(q.matches("(?:mere |meri |mera )?(?:duplicate|double) (?:photos?|images?) (?:ko )?(?:dhundo|dhoondo|dikhao|dikhado|hatao|hata do|delete karo|delete kar do|clean karo|clean kar do)[?!. ]*|डुप्लिकेट (?:फोटो|फ़ोटो) (?:ढूँढो|ढूंढो|दिखाओ|हटाओ|हटा दो|साफ करो)[?!. ]*"))return 1;
        if(q.matches("(?:mere |meri )?(?:similar|ek jaise) photos? (?:ko )?(?:dhundo|dikhao|hatao|hata do)[?!. ]*|मिलती[- ]जुलती (?:फोटो|फ़ोटो) (?:ढूँढो|दिखाओ|हटाओ)[?!. ]*"))return 7;
        if(q.matches("(?:mere |meri )?(?:bade|large|big) videos? (?:ko )?(?:dhundo|dikhao|hatao|hata do)[?!. ]*|बड़े वीडियो (?:ढूँढो|दिखाओ|हटाओ)[?!. ]*"))return 5;
        if(q.matches("(?:mere |meri )?screenshots? (?:ko )?(?:dhundo|dikhao|hatao|hata do|delete karo|delete kar do)[?!. ]*|स्क्रीनशॉट (?:ढूँढो|दिखाओ|हटाओ|हटा दो)[?!. ]*"))return 6;
        if(q.matches("(?:mere |meri )?(?:unused|bekar) apps? (?:ko )?(?:dhundo|dikhao|hatao|hata do|uninstall karo|uninstall kar do)[?!. ]*"))return 2;
        if(q.matches("(?:mera |mere )?(?:phone|mobile|storage|space|memory)(?: ka storage)? (?:bhar gaya(?: hai)?|bhar gya(?: hai)?|full(?: ho gaya)?(?: hai)?|khali kar do|khali karo)[?!. ]*|(?:मेरा )?(?:फोन|फ़ोन|स्टोरेज|मोबाइल)(?: का स्टोरेज)? भर गया(?: है)?[?!. ]*"))return 0;
        // Native handoff only: permission/selection and destructive approval still belong to the tool.
        if(q.matches("(?:please )?(?:find|show|review|check|remove|uninstall) (?:my |the )?(?:unused|rarely used) apps[?!. ]*|कम इस्तेमाल वाले ऐप (?:दिखाओ|ढूँढो|ढूंढो|हटाओ)[?!. ]*"))return 2;
        if(q.matches("(?:please )?(?:open|show|manage|review) (?:my |the )?(?:file |cleanup )?protection(?: settings)?[?!. ]*|(?:file )?protection (?:dikhao|kholo|open karo)[?!. ]*|सुरक्षा सेटिंग (?:खोलो|दिखाओ)[?!. ]*"))return 3;
        if(q.matches("(?:please )?(?:open|find|show|review|clean|organize) (?:my |the )?(?:downloads|downloaded files)[?!. ]*|(?:mere )?downloads? (?:dikhao|kholo|check karo|clean karo)[?!. ]*|डाउनलोड (?:दिखाओ|खोलो|जाँचो)[?!. ]*"))return 4;
        if(q.matches("(?:please )?(?:find|show|review|check|clean|remove|delete) (?:my |the )?large files[?!. ]*|(?:mere )?(?:badi|bade|large) files? (?:ko )?(?:dikhao|dhundo|dhoondo|hatao|hata do|delete karo)[?!. ]*|बड़ी (?:फ़ाइलें|फाइलें) (?:दिखाओ|ढूँढो|ढूंढो|हटाओ)[?!. ]*"))return 8;
        if(q.matches("(?:please )?(?:find|show|review|check|clean|remove|delete) (?:my |the )?(?:unnecessary|temporary|junk) files[?!. ]*|(?:mere )?(?:bekar|faltu|junk) files? (?:ko )?(?:dikhao|dhundo|hatao|hata do|clean karo)[?!. ]*|बेकार (?:फ़ाइलें|फाइलें) (?:दिखाओ|ढूँढो|ढूंढो|हटाओ)[?!. ]*"))return 9;
        if(q.matches("(review|find|show)( my)? (exact )?duplicate (photos|pictures|images)"))return 1;
        if(q.matches("(find|review|show)( my)? (unused apps|apps i rarely use|rarely used apps)"))return 2;
        if(q.matches("(protect|review|manage)( my)? (files|photos|file protection|protection settings)"))return 3;
        if(q.matches("(review|show|organize)( my)? downloads"))return 4;
        if(q.matches("(review|find|show)( my)? large videos"))return 5;
        if(q.matches("(review|find|show)( my)? screenshots"))return 6;
        if(q.matches("(review|find|show)( my)? similar photos")||q.matches("organize( my)? photos"))return 7;
        if(q.matches("(review|find|show)( my)? large files"))return 8;
        if(q.matches("(review|find|show)( my)? (unnecessary files|temporary files|junk files)"))return 9;
        if(q.matches("(help me )?(free up( [0-9]+(\\.[0-9]+)? (gb|mb))?( space| storage)?|find space to recover|scan( my)? (phone|storage)|clean( my)? phone)"))return 0;
        if(q.matches("(mera |mere )?(phone|mobile)( ko| ka)? (clean|saaf) (kar do|karo|karde)")||q.matches("(storage|space) (khali|free|clear) (kar do|karo|karde)")||q.matches("(फोन|मोबाइल) (साफ|क्लीन) (करो|कर दो)")||q.matches("स्टोरेज खाली (करो|कर दो)"))return 0;
        if(q.matches("duplicate (photos|photo) (dikhao|dikhado|dhundo)")||q.equals("डुप्लिकेट फोटो दिखाओ"))return 1;
        if(q.matches("unused apps (dikhao|dikhado|dhundo)")||q.equals("कम इस्तेमाल वाले ऐप दिखाओ"))return 2;
        return -1;
    }
}
