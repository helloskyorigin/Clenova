package com.clenova.app;

import com.google.mlkit.genai.common.FeatureStatus;
import com.google.mlkit.genai.prompt.Generation;
import com.google.mlkit.genai.prompt.GenerateContentRequest;
import com.google.mlkit.genai.prompt.GenerateContentResponse;
import com.google.mlkit.genai.prompt.TextPart;
import com.google.mlkit.genai.prompt.java.GenerativeModelFutures;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Experimental on-device model. No model download is triggered by a chat request. */
final class NanoAgentBridge {
    static boolean enabled(){return true;}
    private static <T> T await(Future<T> future,long seconds)throws Exception{
        try{return future.get(seconds,TimeUnit.SECONDS);}
        finally{if(!future.isDone())future.cancel(true);}
    }
    static AgentIntelligence.Reply ask(String request,String language)throws Exception{
        if(!AgentHybridPolicy.canTry(true,request)||Thread.currentThread().isInterrupted())return null;
        GenerativeModelFutures model=GenerativeModelFutures.from(Generation.INSTANCE.getClient());
        if(await(model.checkStatus(),3)!=FeatureStatus.AVAILABLE||Thread.currentThread().isInterrupted())return null;
        GenerateContentRequest.Builder builder=new GenerateContentRequest.Builder(new TextPart(AgentHybridPolicy.prompt(request)));
        builder.setTemperature(0.0f);builder.setCandidateCount(1);builder.setMaxOutputTokens(32);
        GenerateContentResponse response=await(model.generateContent(builder.build()),8);
        if(Thread.currentThread().isInterrupted()||response.getCandidates().size()!=1)return null;
        return AgentHybridPolicy.interpret(response.getCandidates().get(0).getText(),language);
    }
    private NanoAgentBridge(){}
}
