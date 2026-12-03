package com.clenova.app;


/** Selects only explicit local fact questions; never authorizes cleanup. */
final class AgentDevicePolicy {
    static final int NONE=0, STORAGE=1, PHOTOS=2, VIDEOS=3, MEDIA=4, APPS=5, ACCESS=6, AUTOPILOT=7, HISTORY=8;
    static int route(String request){
        if(request==null||AgentIntelligence.restricted(request)||AgentIntelligence.conflicting(request)||AgentIntelligence.unrelated(request))return NONE;
        int action=AgentActions.route(request);
        if(action>=0)return NONE;
        String q=AgentActions.normalize(request);
        // Status questions read existing local scheduler evidence; they never toggle Autopilot.
        if(q.matches("(?:is (?:my )?autopilot (?:on|off|enabled|active)|(?:mera )?autopilot (?:chalu|chal raha|band|active|on|off) hai(?: kya)?|(?:मेरा )?ऑटोपायलट (?:चालू|बंद|सक्रिय) है(?: क्या)?|क्या (?:मेरा )?ऑटोपायलट (?:चालू|बंद|सक्रिय) है)[?!.। ]*"))return AUTOPILOT;
        if(q.matches("(what (did|has) (my )?autopilot (find|found|discover|discovered)|show (my )?autopilot (results|recommendations)|autopilot ne kya (find|discover|scan) kiya|autopilot ने क्या (ढूँढा|पाया|खोजा))[?!. ]*"))return AUTOPILOT;
        if(q.matches(".*(?:हटा|मिटा|साफ कर|खाली कर|कंप्रेस कर|\\b(hatao|hata do|delete karo|khali karo|khali kar do|clean karo)\\b).*"))return NONE;
        if(q.matches(".*\\b(delete|remove|uninstall|erase|recover|reclaim|free up|clean|compress|protect)\\b.*")&&!q.matches(".*\\b(how many|how much|last|history|already)\\b.*"))return NONE;
        if(q.matches(".*\\b(duplicate|similar|large|unused|screenshots|junk|temporary)\\b.*")||q.matches(".*(डुप्लिकेट|मिलती-जुलती|बड़ी फ़ाइल).*"))return NONE;
        boolean question=q.matches(".*(\\?|\\b(how much|how many|what is|what's|whats|is my|are my|do you have|show me|show my|tell me|check my|status|count|kitna|kitni|kitne|kya|batao)\\b|कितना|कितनी|कितने|क्या|बताओ).*");
        if(!question)return NONE;
        if(q.matches(".*(\\b(chat|conversation)\\b|चैट).*"))return NONE;
        if(q.matches(".*\\b(activity history|cleanup history|items (cleaned|removed)|last cleanup|photos (removed|trashed)|cleaned so far)\\b.*"))return HISTORY;
        if(q.matches(".*\\bautopilot\\b.*")&&q.matches(".*\\b(status|enabled|active|on|off|running|last check|scheduled|working|paused)\\b.*"))return AUTOPILOT;
        if(q.matches(".*\\b(permissions?|media access|usage access|notification access)\\b.*")||q.matches(".*(अनुमति|permission).*"))return ACCESS;
        if(q.matches(".*\\b(photos?|pictures?|images?|videos?|media|gallery)\\b.*")||q.matches(".*(फ़ोटो|फोटो|वीडियो|तस्वीरें|गैलरी).*")){
            if(!q.matches(".*(\\b(how many|how much|count|size|space|storage|kitna|kitni|kitne|show my|show me)\\b|कितना|कितनी|कितने).*"))return NONE;
            boolean photo=q.matches(".*(\\b(photos?|pictures?|images?)\\b|फ़ोटो|फोटो|तस्वीरें).*");
            boolean video=q.matches(".*(\\bvideos?\\b|वीडियो).*");
            return photo&&!video?PHOTOS:video&&!photo?VIDEOS:MEDIA;
        }
        if(q.matches(".*(?:\\b(apps|applications)\\b|ऐप|एप्लिकेशन).*")&&q.matches(".*(?:\\b(how many|count|installed|kitne)\\b|कितने|कितनी).*"))return APPS;
        if(q.matches(".*(\\b(storage|space|disk)\\b|स्टोरेज|जगह).*")&& !q.matches(".*\\b(recover|reclaim|clean|delete|remove|free up)\\b.*")&&!q.matches(".*(खाली कर|साफ कर|हटा).*"))return STORAGE;
        return NONE;
    }
    // A small, local, ordered plan. Only facts and category-scoped read-only scans are supported.
    static final int SCAN_BASE=100, MAX_STEPS=3;
    private static final String SEPARATOR="\\s+(?:and then|and|then|aur phir|aur|phir|और फिर|और|फिर)\\s+|\\s*;\\s*";
    static boolean looksLikePlan(String request){
        String q=AgentActions.normalize(request);
        if(q.contains(";"))return true;
        String[] parts=q.split(SEPARATOR,-1);
        if(parts.length<2)return false;
        // "How many photos and videos?" remains a single MEDIA question.
        for(int i=1;i<parts.length;i++){
            String part=parts[i];
            if(part.matches("^(?:please )?(?:check|find|show|review|tell|how|what|scan|delete|remove|uninstall|compress|clean|open|protect)\\b.*")
                ||part.matches(".*(?:\\b(?:dikhao|dikha do|dhundo|dhoondo|batao|karo|kar do|hatao|hata do|delete|compress|remove)\\b|दिखाओ|दिखा दो|ढूँढो|ढूंढो|जाँचो|बताओ|हटा|मिटा|करो|कर दो).*"))return true;
        }
        return false;
    }
    static int[] plan(String request){
        if(request==null||request.length()>600||!looksLikePlan(request)||AgentIntelligence.restricted(request)||AgentIntelligence.unrelated(request))return null;
        String[] parts=AgentActions.normalize(request).split(SEPARATOR,-1);
        if(parts.length<2||parts.length>MAX_STEPS)return null;
        int[] result=new int[parts.length];java.util.HashSet<Integer> seen=new java.util.HashSet<>();
        for(int i=0;i<parts.length;i++){
            String q=parts[i].trim().replaceAll("[?!.। ]+$","");
            if(q.isEmpty()||AgentIntelligence.restricted(q)||AgentIntelligence.conflicting(q)||AgentIntelligence.unrelated(q))return null;
            int step=readOnlyStep(q);
            if(step<1||!seen.add(step))return null;
            // Avoid overlapping photo/video inventory or repeated broad scan work.
            if((step==MEDIA&&(seen.contains(PHOTOS)||seen.contains(VIDEOS)))||((step==PHOTOS||step==VIDEOS)&&seen.contains(MEDIA)))return null;
            result[i]=step;
        }
        return result;
    }
    private static int readOnlyStep(String q){
        if(q.matches("(?:please )?(?:check my storage|check storage|how much storage is free|how much free space do i have|show my storage|tell me my storage|mera storage kitna hai|storage kitna hai|स्टोरेज बताओ|मेरे फोन में कितनी जगह है)"))return STORAGE;
        if(q.matches("(?:please )?(?:how many photos do i have|how many photos|count my photos|मेरी कितनी तस्वीरें हैं|मेरे फोन में कितनी फ़ोटो हैं|kitni photos hain)"))return PHOTOS;
        if(q.matches("(?:please )?(?:how many videos do i have|how many videos|count my videos|मेरे फोन में कितने वीडियो हैं|kitne videos hain)"))return VIDEOS;
        if(q.matches("(?:please )?(?:how many installed apps|how many apps do i have|count my apps|मेरे फोन में कितने ऐप हैं|mere phone me kitne apps hain)"))return APPS;
        // Read-only category routes only. No deletion verbs, native write handoffs, free-space targets or constraints.
        if(q.matches(".*(?:\\b(?:delete|remove|erase|clean|uninstall|compress|hatao|hata do|khali|bina|mat|nahi)\\b|हटा|मिटा|साफ|खाली|कंप्रेस|मत|नहीं).*"))return NONE;
        int task=AgentActions.route(q);
        boolean read=q.matches("^(?:please )?(?:find|show|review|check)\\b.*")||q.matches(".*(?:\\b(?:dikhao|dikha do|dhundo|dhoondo|check karo)\\b|दिखाओ|दिखा दो|ढूँढो|ढूंढो|जाँचो)$");
        return read&&AgentActions.isMediaScan(task)&&task!=0?SCAN_BASE+task:NONE;
    }
    static boolean validPlan(int[] steps){
        if(steps==null||steps.length<2||steps.length>MAX_STEPS)return false;
        java.util.HashSet<Integer> seen=new java.util.HashSet<>();
        for(int s:steps)if(!((s==STORAGE||s==PHOTOS||s==VIDEOS||s==APPS)||(s>SCAN_BASE&&AgentActions.isMediaScan(s-SCAN_BASE)))||!seen.add(s))return false;
        return true;
    }
    static boolean validStorage(long total,long free){return DeviceEvidencePolicy.validStorage(total,free);}
    static boolean fresh(long checked,long now,long maxAge){return checked>0&&now>=checked&&now-checked<=maxAge;}
    static long addNonnegative(long a,long b){if(a<0||b<0)return -1;return Long.MAX_VALUE-a<b?Long.MAX_VALUE:a+b;}
    private AgentDevicePolicy(){}
}
