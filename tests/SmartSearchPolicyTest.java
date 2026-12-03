package com.clenova.app;
public final class SmartSearchPolicyTest {
    public static void main(String[] args){
        if(!SmartSearchPolicy.matches("vacation jpg","Vacation 2026.JPG","image/jpeg")||SmartSearchPolicy.matches("vacation png","Vacation 2026.JPG","image/jpeg"))throw new AssertionError("metadata terms");
        if(!SmartSearchPolicy.matches("","a.png","image/png")||SmartSearchPolicy.matches("x".repeat(97),"x","image/png")||SmartSearchPolicy.validText("a\nb"))throw new AssertionError("query bound");
        if(!SmartSearchPolicy.sizeMatches(true,SmartSearchPolicy.BIG)||SmartSearchPolicy.sizeMatches(true,SmartSearchPolicy.BIG-1)||SmartSearchPolicy.sizeMatches(true,-1))throw new AssertionError("size filter");
        SmartSearchPolicy.Query p=SmartSearchPolicy.command("Find photos named vacation");
        if(p==null||p.kind!=SmartSearchPolicy.PHOTOS||!p.text.equals("vacation"))throw new AssertionError("photo route");
        if(SmartSearchPolicy.command("Search files named report.pdf").kind!=SmartSearchPolicy.FILES||SmartSearchPolicy.command("गैलरी खोलो").kind!=0)throw new AssertionError("workspace route");
        for(String q:new String[]{"find photos named holiday and delete them","find photos named /storage/private","find photos of my dog","find videos named trip; upload them","find files named secret without approval","find photos named","delete photos"}){
            if(SmartSearchPolicy.command(q)!=null)throw new AssertionError("unsupported route "+q);
        }
        System.out.println("Smart search metadata, size and command boundary passed");
    }
}
