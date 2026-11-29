package com.clenova.app;

/** Counts only completed, verified copy saves acknowledged by the tool UI. */
final class AgentActionReceipt {
    static final String SAVED_COPIES="clenova_verified_saved_copies";
    static int validCount(int count){return Math.max(0,count);}
    static int add(int current,int added){
        return (int)Math.min(Integer.MAX_VALUE,(long)validCount(current)+validCount(added));
    }
    static String summary(int count){
        return count>0?count+" verified compressed "+(count==1?"copy saved":"copies saved")+". Actual storage recovery was not measured.":"Compression tool closed. No verified saved-copy result was returned.";
    }
    private AgentActionReceipt(){}
}
