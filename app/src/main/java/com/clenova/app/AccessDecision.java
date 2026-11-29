package com.clenova.app;
final class AccessDecision {
    static boolean settings(boolean[] granted,boolean[] asked,boolean[] rationale){
        if(granted.length!=asked.length||asked.length!=rationale.length)throw new IllegalArgumentException();
        boolean missing=false;
        for(int i=0;i<granted.length;i++)if(!granted[i]){
            missing=true;if(!asked[i]||rationale[i])return false;
        }
        return missing;
    }
    static boolean reselect(int sdk,int scope,int mask){
        return sdk>=34&&scope>=1&&scope<=3&&(mask&4)!=0&&(mask&scope)!=scope;
    }
    static boolean sameScope(int initial,int current,int scope){
        int relevant=scope|4;
        return (initial&relevant)==(current&relevant);
    }
    private AccessDecision(){}
}
