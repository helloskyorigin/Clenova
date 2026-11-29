package com.clenova.app;
public final class AgentActionReceiptTest {
    public static void main(String[] args){
        if(AgentActionReceipt.validCount(-1)!=0||AgentActionReceipt.add(2,3)!=5||AgentActionReceipt.add(Integer.MAX_VALUE,1)!=Integer.MAX_VALUE||AgentActionReceipt.add(4,-1)!=4)throw new AssertionError("count");
        if(!AgentActionReceipt.summary(0).contains("No verified")||!AgentActionReceipt.summary(1).contains("1 verified compressed copy saved")||!AgentActionReceipt.summary(2).contains("2 verified compressed copies saved")||!AgentActionReceipt.summary(2).contains("not measured"))throw new AssertionError("receipt");
        System.out.println("Agent action receipt policy passed");
    }
}
