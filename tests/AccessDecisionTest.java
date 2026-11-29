package com.clenova.app;
public final class AccessDecisionTest {
    private static void check(boolean expected,boolean[] g,boolean[] a,boolean[] r){if(AccessDecision.settings(g,a,r)!=expected)throw new AssertionError("Unexpected permission route");}
    public static void main(String[] args){
        check(false,new boolean[]{false},new boolean[]{false},new boolean[]{false});
        check(false,new boolean[]{false},new boolean[]{true},new boolean[]{true});
        check(true,new boolean[]{false},new boolean[]{true},new boolean[]{false});
        check(false,new boolean[]{true},new boolean[]{true},new boolean[]{false});
        check(false,new boolean[]{false,false},new boolean[]{true,false},new boolean[]{false,false});
        check(true,new boolean[]{true,false},new boolean[]{true,true},new boolean[]{false,false});
        check(false,new boolean[]{false,false},new boolean[]{true,true},new boolean[]{false,true});
        System.out.println("AccessDecision: 7 cases passed");
        if(!AccessDecision.reselect(34,1,4)||!AccessDecision.reselect(34,2,5)||!AccessDecision.reselect(34,3,5))throw new AssertionError("Android 14 scoped reselection");
        if(AccessDecision.reselect(33,1,4)||AccessDecision.reselect(34,1,5)||AccessDecision.reselect(34,2,0)||AccessDecision.reselect(34,3,7))throw new AssertionError("No inappropriate reselection");
        if(!AccessDecision.sameScope(1,3,1)||AccessDecision.sameScope(5,1,1)||AccessDecision.sameScope(2,0,2))throw new AssertionError("Scoped permission changes");
    }
}
