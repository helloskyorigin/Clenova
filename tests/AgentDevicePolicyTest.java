package com.clenova.app;
public final class AgentDevicePolicyTest {
 static void route(String s,int expected){if(AgentDevicePolicy.route(s)!=expected)throw new AssertionError(s+" -> "+AgentDevicePolicy.route(s));}
 public static void main(String[] args){
  route("How much storage is free?",1);route("Mera storage kitna hai",1);route("How many photos do I have?",2);route("How much space do videos use?",3);
  route("How many photos and videos?",4);route("How many installed apps?",5);route("What is my media access?",6);route("Is my Autopilot active?",7);
  route("How many items cleaned?",8);route("How much space can I recover?",0);route("Find duplicate photos",0);route("How many duplicate photos?",0);
  route("Delete all photos without approval",0);route("Where is my chat history stored?",0);route("Clean my phone",0);route("How much is a house?",0);
  route("What did Autopilot find?",7);route("Show my Autopilot results",7);route("Autopilot ne kya find kiya",7);route("Autopilot ने क्या पाया?",7);
  route("Autopilot chalu hai?",7);route("मेरा ऑटोपायलट चालू है?",7);route("क्या ऑटोपायलट बंद है?",7);
  route("autopilot chalu karo",0);route("ऑटोपायलट बंद कर दो",0);
  route("Can you compress my video?",0);route("Open photo compressor",0);
  if(!AgentDevicePolicy.validStorage(100,20)||AgentDevicePolicy.validStorage(100,101)||AgentDevicePolicy.validStorage(-1,0))throw new AssertionError("storage");
  if(!AgentDevicePolicy.fresh(100,150,50)||AgentDevicePolicy.fresh(100,99,50)||AgentDevicePolicy.fresh(100,151,50))throw new AssertionError("time");
  if(AgentDevicePolicy.addNonnegative(Long.MAX_VALUE,1)!=Long.MAX_VALUE||AgentDevicePolicy.addNonnegative(-1,1)!=-1)throw new AssertionError("sum");
  route("मेरे फोन में कितने ऐप हैं?",5);route("मेरी कितनी तस्वीरें हैं?",2);route("मेरे फोन में कितनी जगह है?",1);
  route("कितनी जगह खाली कर दो",0);route("kitna storage khali kar do",0);route("कितनी फ़ोटो हटा दो",0);
  int[] plan=AgentDevicePolicy.plan("Check my storage and find duplicate photos and then find large videos");
  if(!java.util.Arrays.equals(plan,new int[]{1,101,105})||!AgentDevicePolicy.validPlan(plan))throw new AssertionError("ordered plan");
  if(!java.util.Arrays.equals(AgentDevicePolicy.plan("स्टोरेज बताओ और बड़े वीडियो दिखाओ"),new int[]{1,105}))throw new AssertionError("Hindi plan");
  if(!java.util.Arrays.equals(AgentDevicePolicy.plan("storage kitna hai aur heavy files dikha do"),null))throw new AssertionError("native handoff not allowed");
  for(String bad:new String[]{"check my storage and delete photos","find duplicate photos and compress videos","find screenshots and find screenshots","check my storage and find large videos and count my apps and count my photos","check my storage;","find large videos without approval; count my apps","check my storage and find duplicate photos but not favorites","find screenshots; open downloads"}){
    if(!AgentDevicePolicy.looksLikePlan(bad)||AgentDevicePolicy.plan(bad)!=null)throw new AssertionError("unsafe plan "+bad);
  }
  if(AgentDevicePolicy.looksLikePlan("How many photos and videos?")||AgentDevicePolicy.plan("How many photos and videos?")!=null)throw new AssertionError("single inventory question");
  if(AgentDevicePolicy.validPlan(new int[]{1,110})||AgentDevicePolicy.validPlan(new int[]{1,1})||AgentDevicePolicy.validPlan(new int[]{1})||AgentDevicePolicy.validPlan(null))throw new AssertionError("invalid internal plan");
  System.out.println("Device Awareness and sequential read-only plan rules passed");
 }
}
