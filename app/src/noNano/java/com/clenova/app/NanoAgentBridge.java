package com.clenova.app;

/** Default builds deliberately exclude the experimental ML Kit dependency. */
final class NanoAgentBridge {
    static boolean enabled(){return false;}
    static AgentIntelligence.Reply ask(String request,String language)throws Exception{return null;}
    private NanoAgentBridge(){}
}
