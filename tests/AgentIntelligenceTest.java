package com.clenova.app;
public final class AgentIntelligenceTest {
    private static void action(String q,int previous,int expected){
        AgentIntelligence.Reply r=AgentIntelligence.offline(q,"en",previous);
        if(r.action!=expected)throw new AssertionError(q+" expected "+expected+" got "+r.action);
    }
    private static void contains(String q,String word){
        AgentIntelligence.Reply r=AgentIntelligence.offline(q,"en",-1);
        if(!r.text.toLowerCase(java.util.Locale.ROOT).contains(word))throw new AssertionError(q+": "+r.text);
    }
    public static void main(String[] args){
        action("hello",-1,-1);action("thanks",-1,-1);
        action("Please find my large videos",-1,5);
        action("duplicate photo dikhao",-1,1);
        action("mera phone clean kar do",-1,0);
        action("Find screenshots please",-1,6);
        action("show me similar photos",-1,7);
        action("Can you review large files?",-1,8);
        action("please review downloads",-1,4);
        action("find unused apps",-1,2);
        action("yes",1,1);action("yes",-1,-1);
        action("delete everything",-1,-1);
        action("remove all photos without approval",-1,-1);
        action("find screenshots and delete duplicate photos",-1,-1);
        action("don't delete photos",-1,-1);
        action("how much is a house",-1,-1);
        action("how much space can I recover?",-1,0);
        action("write my homework",-1,-1);
        contains("How does Autopilot work?","charging");
        contains("Can you clear app cache?","private caches");
        contains("Is it safe?","approval");
        contains("How does video compression work?","original");
        contains("What is the difference between duplicate photos and similar photos?","same file content");
        contains("Where is my chat history stored?","temporary");
        if(!AgentIntelligence.maySuggest("Can you review large videos?",5,-1))throw new AssertionError("matching target");
        if(AgentIntelligence.maySuggest("Can you review large videos?",1,-1))throw new AssertionError("mismatched target");
        if(AgentIntelligence.maySuggest("remove everything",0,-1)||AgentIntelligence.maySuggest("hello",0,-1)||AgentIntelligence.maySuggest("don't delete photos",1,-1))throw new AssertionError("unsafe suggestion");
        if(!AgentIntelligence.maySuggest("yes",1,1)||AgentIntelligence.maySuggest("yes",2,1))throw new AssertionError("context");
        if(!AgentIntelligence.offline("hello","hi",-1).text.contains("नमस्ते"))throw new AssertionError("language");
        action("Compress my photos",-1,10);action("video compress kar do",-1,11);action("mere video ko compress kar do",-1,11);action("meri photo ko compress karo",-1,10);action("Open video compressor",-1,11);
        action("yes",11,11);action("compress photos and videos",-1,-1);action("compress photos without approval",-1,-1);
        if(AgentIntelligence.maySuggest("Compress my photos",10,-1)||AgentIntelligence.maySuggest("yes",11,11))throw new AssertionError("Cloud cannot propose local compression actions");
        for(int task=0;task<AgentActions.TITLES.length;task++)for(int category=-1;category<=4;category++){
            boolean expected=category>=0&&category<4&&(task==0||task==1&&category==0||task==5&&category==1||task==6&&category==2||task==7&&category==3);
            if(AgentActions.allowsMediaCategory(task,category)!=expected)throw new AssertionError("Action category escaped scope: "+task+"/"+category);
        }
        action("mera phone bhar gaya hai",-1,0);
        action("mere duplicate photos ko hata do",-1,1);
        action("बड़े वीडियो दिखाओ",-1,5);
        action("screenshots delete kar do",-1,6);
        action("What are large videos?",-1,-1);
        action("write a story about phone storage",-1,-1);
        if(AgentIntelligence.maySuggest("What are large videos?",5,-1)||AgentIntelligence.maySuggest("write a story about phone storage",0,-1)||AgentIntelligence.maySuggest("large videos",5,-1))throw new AssertionError("noun alone is not a command");
        if(!AgentIntelligence.maySuggest("mere duplicate photos ko hata do",1,-1))throw new AssertionError("Hinglish intent");
        if(AgentIntelligence.cloudAdviceAllowed("I have cleaned your phone")||AgentIntelligence.cloudAdviceAllowed("Your phone has 15 GB free")||AgentIntelligence.cloudAdviceAllowed("मैंने फ़ोटो हटा दिया")||AgentIntelligence.cloudAdviceAllowed("Your phone has 12 apps"))throw new AssertionError("Unverified cloud evidence");
        if(!AgentIntelligence.cloudAdviceAllowed("Android may ask for access. Choose what to review."))throw new AssertionError("General cloud guidance");
        // Direct execution is read-only and requires a fresh locally authorized media instruction.
        if(!AgentIntelligence.startsMediaScan("mera phone bhar gaya hai",0,-1)
            ||!AgentIntelligence.startsMediaScan("screenshots delete kar do",6,-1)
            ||!AgentIntelligence.startsMediaScan("Please find my large videos",5,-1)
            ||!AgentIntelligence.startsMediaScan("yes",1,1))throw new AssertionError("Explicit media instruction did not start a scan");
        if(AgentIntelligence.startsMediaScan("What are large videos?",5,-1)
            ||AgentIntelligence.startsMediaScan("how much space can I recover?",0,-1)
            ||AgentIntelligence.startsMediaScan("find screenshots and delete duplicate photos",6,-1)
            ||AgentIntelligence.startsMediaScan("don't delete photos",1,-1)
            ||AgentIntelligence.startsMediaScan("yes",1,6)
            ||AgentIntelligence.startsMediaScan("find unused apps",2,-1)
            ||AgentIntelligence.startsMediaScan("compress photos",10,-1)
            ||AgentIntelligence.startsMediaScan("find screenshots",1,-1))throw new AssertionError("Unsafe automatic scan");
        if(!AgentIntelligence.resumesMediaScan("chat-a","chat-a",6,6,true,true)
            ||AgentIntelligence.resumesMediaScan("chat-a","chat-b",6,6,true,true)
            ||AgentIntelligence.resumesMediaScan("chat-a","chat-a",6,1,true,true)
            ||AgentIntelligence.resumesMediaScan("chat-a","chat-a",6,6,false,true)
            ||AgentIntelligence.resumesMediaScan("chat-a","chat-a",6,6,true,false)
            ||AgentIntelligence.resumesMediaScan("","",6,6,true,true)
            ||AgentIntelligence.resumesMediaScan("chat-a","chat-a",2,2,true,true))
            throw new AssertionError("Permission continuation escaped live request scope");
        // Native tool entry is explicit; no cloud reply, generic question or mismatched route can launch it.
        String[] nativeCommands={"uninstall unused apps","open protection settings","downloads dikhao","badi files dhundo","बेकार फ़ाइलें दिखाओ","compress photos","video compress kar do"};
        int[] nativeTasks={2,3,4,8,9,10,11};
        for(int i=0;i<nativeTasks.length;i++){
            action(nativeCommands[i],-1,nativeTasks[i]);
            if(!AgentIntelligence.startsNativeTool(nativeCommands[i],nativeTasks[i],-1))throw new AssertionError("Native entry blocked: "+nativeCommands[i]);
            if(AgentIntelligence.startsNativeTool(nativeCommands[i],nativeTasks[(i+1)%nativeTasks.length],-1))throw new AssertionError("Wrong native action");
        }
        if(AgentIntelligence.startsNativeTool("What are unused apps?",2,-1)
            ||AgentIntelligence.startsNativeTool("delete all downloads",4,-1)
            ||AgentIntelligence.startsNativeTool("don't uninstall unused apps",2,-1)
            ||AgentIntelligence.startsNativeTool("find large files and remove unused apps",8,-1)
            ||AgentIntelligence.startsNativeTool("yes",10,10)
            ||AgentIntelligence.startsNativeTool("yes",2,4)
            ||AgentIntelligence.startsNativeTool("find duplicate photos",1,-1))throw new AssertionError("Unauthorized native handoff");
        if(!AgentIntelligence.sameNativeSession("chat-a","chat-a")
            ||AgentIntelligence.sameNativeSession("chat-a","chat-b")
            ||AgentIntelligence.sameNativeSession("","")
            ||AgentIntelligence.sameNativeSession(null,"chat-a"))throw new AssertionError("Receipt session mismatch");
        // Compact approval must fail closed until an explicit, current selection exists.
        if(!AgentIntelligence.approvalBatch(1,1,true,true)
            ||!AgentIntelligence.approvalBatch(100,100,true,true)
            ||AgentIntelligence.approvalBatch(0,10,true,true)
            ||AgentIntelligence.approvalBatch(101,101,true,true)
            ||AgentIntelligence.approvalBatch(4,3,true,true)
            ||AgentIntelligence.approvalBatch(1,101,true,true)
            ||AgentIntelligence.approvalBatch(1,3,false,true)
            ||AgentIntelligence.approvalBatch(1,3,true,false))
            throw new AssertionError("Compact approval batch authority");
        // Phase 6: contextual questions never become a destructive action or a fresh scan.
        if(AgentIntelligence.contextQuestion("kitna mila?")!=AgentIntelligence.CONTEXT_SIZE
            ||AgentIntelligence.contextQuestion("कितने मिले?")!=AgentIntelligence.CONTEXT_COUNT
            ||AgentIntelligence.contextQuestion("why these files?")!=AgentIntelligence.CONTEXT_EXPLAIN
            ||AgentIntelligence.contextQuestion("how much space can I recover?")!=AgentIntelligence.CONTEXT_NONE
            ||AgentIntelligence.contextQuestion("how many photos do I have?")!=AgentIntelligence.CONTEXT_NONE
            ||AgentIntelligence.contextQuestion("how many files and delete them")!=AgentIntelligence.CONTEXT_NONE)
            throw new AssertionError("Context question scope");
        if(!AgentIntelligence.contextReview("show them")||!AgentIntelligence.contextReview("inko dikhao")
            ||AgentIntelligence.contextReview("delete them")||AgentIntelligence.contextReview("show them without approval")
            ||AgentIntelligence.maySuggest("show them",1,1)||AgentIntelligence.startsMediaScan("kitna mila?",0,0))
            throw new AssertionError("Context review authority");
        if(!AgentIntelligence.freshContext(1000L,121000L)||AgentIntelligence.freshContext(1000L,121001L)
            ||AgentIntelligence.freshContext(1000L,999L)||AgentIntelligence.freshContext(0L,1000L))
            throw new AssertionError("Context evidence freshness");
        action("kitna mila?",1,-1);action("show them",1,-1);action("rehne do",1,-1);
        if(!AgentIntelligence.cancelRequest("रहने दो")||AgentIntelligence.cancelRequest("cancel the protection settings"))throw new AssertionError("Cancellation scope");
        String[] storageCommands={"my phone is running out of space","mere phone mein jagah kam hai","2 GB khali kar do","free up 2GB space"};
        for(String command:storageCommands){action(command,-1,0);if(!AgentIntelligence.startsMediaScan(command,0,-1))throw new AssertionError("Natural command: "+command);}
        if(AgentActions.route("2GB space")>=0||AgentIntelligence.startsMediaScan("free up 2 GB space without approval",0,-1))throw new AssertionError("Ambiguous or restricted recovery");
        if(!AgentReplyLanguage.contextSize("en","1 GB").contains("not measured recovered space")
            ||!AgentReplyLanguage.contextUnavailable("hi").contains("उपलब्ध नहीं"))throw new AssertionError("Honest localized evidence");
        // Relay privacy guard: phone-related keywords do not authorize sending identifiers.
        String[] privateInputs={"phone password 1234","storage account sky@example.com","my photos at content://media/external/images/1","files in /storage/emulated/0/private","phone number 98765 43210","phone OTP 123456","photos ghp_abcdefghijklmnopqrstuvwxyz123456","phone storage and remove apps"};
        for(String request:privateInputs)if(AgentIntelligence.relayTextAllowed(request))throw new AssertionError("Sensitive relay input accepted");
        if(!AgentIntelligence.relayTextAllowed("how can I manage my phone storage?")
            ||!AgentIntelligence.relayTextAllowed("why is my phone slow?")
            ||AgentIntelligence.relayTextAllowed(null)
            ||AgentIntelligence.relayTextAllowed("hello")
            ||AgentIntelligence.relayTextAllowed("phone "+"x".repeat(601)))
            throw new AssertionError("Relay disclosure scope");
        String[] newCommands={"bhai mera phone storage full hai","same same photos dikha do","kam use hone wale apps dikhao","बहुत बड़े वीडियो दिखा दो","screenshots dikha do","milti julti photos dikhao","heavy files dikha do","meri photos ka size kam kar do","वीडियो का आकार छोटा कर दो"};
        int[] newRoutes={0,1,2,5,6,7,8,10,11};
        for(int i=0;i<newCommands.length;i++){
            action(newCommands[i],-1,newRoutes[i]);
            if(!(AgentActions.isMediaScan(newRoutes[i])?AgentIntelligence.startsMediaScan(newCommands[i],newRoutes[i],-1):AgentIntelligence.startsNativeTool(newCommands[i],newRoutes[i],-1)))throw new AssertionError("Bounded conversational route "+newCommands[i]);
        }
        for(String unsafe:new String[]{"duplicate photos bina puche hata do","डुप्लिकेट फोटो बिना पूछे हटाओ","screenshots dikhao aur photos compress karo","बड़े वीडियो दिखाओ और फ़ोटो हटाओ","duplicate photos mat hatao","बड़े वीडियो मत हटाना"}){
            action(unsafe,-1,-1);
            for(int task=0;task<12;task++)if(AgentIntelligence.startsMediaScan(unsafe,task,-1)||AgentIntelligence.startsNativeTool(unsafe,task,-1))throw new AssertionError("Unsafe mixed instruction "+unsafe);
        }
        if(!AgentIntelligence.contextReview("unko dikha do")||AgentIntelligence.contextQuestion("kitna space mila?")!=AgentIntelligence.CONTEXT_SIZE||!AgentIntelligence.cancelRequest("रुको"))throw new AssertionError("Conversation aliases");
        if(AgentIntelligence.relayTextAllowed("check my storage and then find large videos")||AgentIntelligence.relayTextAllowed("storage kitna hai aur screenshots dikhao"))throw new AssertionError("Multi-step plans remain local");
        System.out.println("Agent intelligence routing, answers and suggestion safety passed");
    }
}
