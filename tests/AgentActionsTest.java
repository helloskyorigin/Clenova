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
        if(AgentActions.capability(-1)!=null||AgentActions.capability(12)!=null)throw new AssertionError("Invalid capability accepted");
        for(int i=0;i<AgentActions.TITLES.length;i++){
            AgentActions.Capability cap=AgentActions.capability(i);
            if(cap==null||cap.id!=i||cap.relayEligible!=(i<AgentActions.RELAY_ACTION_COUNT))throw new AssertionError("Capability identity "+i);
            if(AgentActions.isMediaScan(i)!=(i==0||i==1||i==5||i==6||i==7)||AgentActions.isNativeTool(i)==AgentActions.isMediaScan(i))throw new AssertionError("Route "+i);
            if(AgentActions.isMediaScan(i)!=(cap.review==AgentActions.Review.FRESH_MEDIA_APPROVAL)||AgentActions.isMediaScan(i)==(cap.scan==AgentActions.Scan.NONE))throw new AssertionError("Review boundary "+i);
            if(!AgentActions.canStart(i,i,true,true,false,false,false)||AgentActions.canStart(i,i,true,true,true,false,false)||AgentActions.canStart(i,i,false,true,false,false,false)||AgentActions.canStart(i,i,true,false,false,false,false)||AgentActions.canStart(i,i,true,true,false,true,false)||AgentActions.canStart(i,i,true,true,false,false,true)||AgentActions.canStart(i,-1,true,true,false,false,false))throw new AssertionError("Execution guard "+i);
        }
        if(AgentActions.canStart(-1,-1,true,true,false,false,false))throw new AssertionError("Unknown route");
        if(AgentActions.capability(5).scope!=AgentActions.Scope.VIDEOS||AgentActions.capability(6).scope!=AgentActions.Scope.PHOTOS||AgentActions.capability(0).scope!=AgentActions.Scope.MEDIA)throw new AssertionError("Scope");
        if(AgentActions.capability(10).review!=AgentActions.Review.COPY_SAVE||AgentActions.relayEligible(11)||AgentActions.allowsMediaCategory(10,0)||AgentActions.allowsMediaCategory(6,0)||!AgentActions.allowsMediaCategory(6,2)||!AgentActions.allowsMediaCategory(0,3))throw new AssertionError("Review and relay isolation");
        expect("bhai mera phone storage full hai",0);expect("मेरे फोन में जगह बहुत कम है।",0);
        expect("same same photos dikha do",1);expect("मेरी एक जैसी तस्वीरें दिखा दो।",7);
        expect("kam use hone wale apps dikhao",2);expect("बहुत बड़े वीडियो दिखा दो",5);
        expect("screenshots dikha do",6);expect("milti julti photos dikhao",7);
        expect("heavy files dikha do",8);expect("meri photos ka size kam kar do",10);expect("वीडियो का आकार छोटा कर दो",11);
        expect("old screenshots dikha do",-1);expect("same same photos",-1);
        System.out.println("Agent action routing and capability guards passed");
    }
}
