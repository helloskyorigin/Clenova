package com.clenova.app;
public final class AgentReplyLanguageTest {
 public static void main(String[] args){
  if(!AgentReplyLanguage.resolve("system","hi").equals("hi")||!AgentReplyLanguage.resolve("system","ja").equals("en")||!AgentReplyLanguage.resolve("es","en").equals("es")||!AgentReplyLanguage.validPreference("invalid").equals("system"))throw new AssertionError("preference");
  for(String code:new String[]{"en","hi","es","fr","de"})for(int task=0;task<12;task++)if(AgentReplyLanguage.plan(code,task).isEmpty())throw new AssertionError("plan");
  if(!AgentReplyLanguage.plan("hi",0).contains("अनुमति")||!AgentReplyLanguage.scan("es",123,true).contains("123")||!AgentReplyLanguage.scan("fr",0,true).contains("partiels"))throw new AssertionError("localized result");
  System.out.println("Agent reply language passed");
 }
}
