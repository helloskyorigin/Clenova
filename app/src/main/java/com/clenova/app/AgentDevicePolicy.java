package com.clenova.app;


/** Selects only explicit local fact questions; never authorizes cleanup. */
final class AgentDevicePolicy {
    static final int NONE=0, STORAGE=1, PHOTOS=2, VIDEOS=3, MEDIA=4, APPS=5, ACCESS=6, AUTOPILOT=7, HISTORY=8;
    static int route(String request){
        if(request==null||AgentIntelligence.restricted(request)||AgentIntelligence.conflicting(request)||AgentIntelligence.unrelated(request))return NONE;
        int action=AgentActions.route(request);
        if(action>=0)return NONE;
        String q=AgentActions.normalize(request);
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
        if(q.matches(".*\\b(photos?|pictures?|images?|videos?|media|gallery)\\b.*")||q.matches(".*(फ़ोटो|फोटो|वीडियो).*")){
            if(!q.matches(".*(\\b(how many|how much|count|size|space|storage|kitna|kitni|kitne|show my|show me)\\b|कितना|कितनी|कितने).*"))return NONE;
            boolean photo=q.matches(".*(\\b(photos?|pictures?|images?)\\b|फ़ोटो|फोटो|तस्वीरें).*");
            boolean video=q.matches(".*(\\bvideos?\\b|वीडियो).*");
            return photo&&!video?PHOTOS:video&&!photo?VIDEOS:MEDIA;
        }
        if(q.matches(".*(?:\\b(apps|applications)\\b|ऐप|एप्लिकेशन).*")&&q.matches(".*(?:\\b(how many|count|installed|kitne)\\b|कितने|कितनी).*"))return APPS;
        if(q.matches(".*(\\b(storage|space|disk)\\b|स्टोरेज|जगह).*")&& !q.matches(".*\\b(recover|reclaim|clean|delete|remove|free up)\\b.*")&&!q.matches(".*(खाली कर|साफ कर|हटा).*"))return STORAGE;
        return NONE;
    }
    static boolean validStorage(long total,long free){return DeviceEvidencePolicy.validStorage(total,free);}
    static boolean fresh(long checked,long now,long maxAge){return checked>0&&now>=checked&&now-checked<=maxAge;}
    static long addNonnegative(long a,long b){if(a<0||b<0)return -1;return Long.MAX_VALUE-a<b?Long.MAX_VALUE:a+b;}
    private AgentDevicePolicy(){}
}
