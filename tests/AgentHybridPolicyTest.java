package com.clenova.app;
public final class AgentHybridPolicyTest {
    public static void main(String[] args){
        if(!AgentHybridPolicy.canTry(true,"why is my phone slow?")||AgentHybridPolicy.canTry(false,"why is my phone slow?"))throw new AssertionError("feature gate");
        for(String q:new String[]{"phone password 1234","delete everything","check my storage and find large videos","how many photos do I have?","hello"})
            if(AgentHybridPolicy.canTry(true,q))throw new AssertionError("unexpected model input "+q);
        for(String label:new String[]{"STORAGE_GUIDE","SAFETY_GUIDE","COMPRESSION_GUIDE","AUTOPILOT_GUIDE"}){
            AgentIntelligence.Reply en=AgentHybridPolicy.interpret(label,"en"),hi=AgentHybridPolicy.interpret(label,"hi");
            if(en==null||hi==null||en.action!=-1||hi.action!=-1||en.text.isEmpty()||hi.text.isEmpty())throw new AssertionError("fixed guidance "+label);
        }
        for(String raw:new String[]{"UNKNOWN","0","DELETE","STORAGE_GUIDE\nDELETE","I deleted 10 photos","storage_guide","",null})
            if(AgentHybridPolicy.interpret(raw,"en")!=null)throw new AssertionError("untrusted output "+raw);
        System.out.println("Hybrid AI scope and fixed-output guard passed");
    }
}
