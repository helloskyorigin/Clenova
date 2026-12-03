package com.clenova.app;

/** Default builds deliberately exclude the experimental ML Kit dependency. */
final class NanoAgentBridge {
    static boolean enabled(){return false;}
    static AgentIntelligence.Reply ask(String request,String language){return null;}
    private NanoAgentBridge(){}
}
