package com.clenova.app;

import java.text.Normalizer;
import java.util.Locale;

/** Local metadata search, not image understanding or write authority. */
final class SmartSearchPolicy {
    static final int ALL=0, PHOTOS=1, VIDEOS=2, FILES=3, MAX_QUERY=96, MAX_ROWS=10000, MAX_RESULTS=40;
    static final long BIG=100L*1024*1024;
    static final class Query {
        final int kind;final String text;
        Query(int kind,String text){this.kind=kind;this.text=text;}
    }
    static String normalize(String input){
        return Normalizer.normalize(input==null?"":input,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replaceAll("[\\p{Z}\\s]+"," ").trim();
    }
    static boolean validText(String input){
        if(input==null||input.length()>MAX_QUERY)return false;
        for(int i=0;i<input.length();i++)if(Character.isISOControl(input.charAt(i)))return false;
        return true;
    }
    static boolean matches(String query,String name,String mime){
        if(!validText(query))return false;
        String hay=normalize((name==null?"":name)+" "+(mime==null?"":mime));
        for(String term:normalize(query).split(" "))if(!hay.contains(term))return false;
        return true;
    }
    static boolean sizeMatches(boolean large,long bytes){return !large||bytes>=BIG;}
    static Query command(String request){
        if(request==null||request.length()>600)return null;
        String q=normalize(request);
        if(AgentIntelligence.restricted(q)||AgentIntelligence.conflicting(q)||AgentIntelligence.unrelated(q)||AgentDevicePolicy.looksLikePlan(q))return null;
        if(q.matches("(?:open|search) (?:my )?gallery[?!. ]*|gallery kholo[?!. ]*|गैलरी खोलो[।?! ]*"))return new Query(ALL,"");
        if(q.matches("(?:open|search) (?:my )?files[?!. ]*|files khojo[?!. ]*|फ़ाइलें खोजो[।?! ]*"))return new Query(FILES,"");
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("^(?:find|search for|search) (?:my )?(photos|videos|files) (?:named|with filename) (.+)$").matcher(q);
        if(!m.matches())return null;
        String name=m.group(2).trim();
        // Explicit name search; no location, face, OCR or semantic intent.
        if(!validText(name)||name.isEmpty()||name.contains("/")||name.contains("\\")||name.matches(".*(?:\\b(?:delete|remove|uninstall|compress|erase|move|send|upload|share|then|and|aur|phir)\\b|हटा|मिटा|भेज|और|फिर).*"))return null;
        return new Query(m.group(1).equals("photos")?PHOTOS:m.group(1).equals("videos")?VIDEOS:FILES,name);
    }
    private SmartSearchPolicy(){}
}
