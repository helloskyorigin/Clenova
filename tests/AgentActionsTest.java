package com.clenova.app;
public final class AgentActionsTest{
    private static void expect(String q,int n){if(AgentActions.route(q)!=n)throw new AssertionError(q);}
    public static void main(String[] args){
        expect("Help me free up 4.8 GB",0);expect("Review my duplicate photos",1);expect("Find apps I rarely use",2);expect("Protect my files",3);
        expect("organize my downloads",4);expect("find large videos",5);expect("review screenshots",6);expect("find similar photos",7);
        expect("show large files",8);expect("review unnecessary files",9);expect("delete everything", -1);expect("review screenshots and delete photos",-1);
        expect("storage khali karo",0);expect("फोन साफ करो",0);expect("duplicate photo dikhao",1);expect("unused apps dikhao",2);expect("find duplicate files",-1);expect("Organize my photos",7);expect("Clean my phone",0);expect("Free up storage",0);expect("Find unused apps",2);
        expect("Compress my photos",10);expect("Can you compress my video?",11);expect("video compress kar do",11);expect("mere video ko compress kar do",11);expect("meri photo ko compress karo",10);expect("फोटो कंप्रेस करो",10);
        expect("open photo compressor",10);expect("compress photos and videos",-1);expect("compress photos without permission",-1);
        expect("how does video compression work?",-1);expect("compress videos and delete originals",-1);
        System.out.println("Agent action routing passed");
    }
}
