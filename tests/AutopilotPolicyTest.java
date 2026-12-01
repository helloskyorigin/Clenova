package com.clenova.app;
public final class AutopilotPolicyTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        check(AutopilotPolicy.eligible(7,0)==0);
        check(AutopilotPolicy.eligible(7,4)==0);
        check(AutopilotPolicy.eligible(7,5)==3);
        check(AutopilotPolicy.eligible(7,6)==4);
        check(AutopilotPolicy.eligible(7,3)==7);
        check(AutopilotPolicy.eligible(4,1)==0);
        check(AutopilotPolicy.eligible(1,3)==1);
        check(AutopilotPolicy.interval(3)==259200000L);
        check(AutopilotPolicy.interval(7)==604800000L);
        check(AutopilotPolicy.interval(0)==86400000L);
        check(!AutopilotPolicy.fresh(10,9,1));
        check(!AutopilotPolicy.fresh(0,100,1));
        check(AutopilotPolicy.fresh(10,10+172800000L,1));
        check(!AutopilotPolicy.fresh(10,11+172800000L,1));
        check(AutopilotPolicy.validEvidence(7,3,1,1,1,10,20,30));
        check(AutopilotPolicy.validEvidence(1,0,0,0,0,0,0,0));
        check(!AutopilotPolicy.validEvidence(1,2,1,1,0,10,20,0));
        check(!AutopilotPolicy.validEvidence(7,5,1,1,1,10,20,30));
        check(!AutopilotPolicy.validEvidence(7,1,1,0,0,0,0,0));
        check(!AutopilotPolicy.validEvidence(7,0,0,0,0,1,0,0));
        check(!AutopilotPolicy.validEvidence(7,0,0,0,0,-1,0,0));
        check(AutopilotPolicy.recommendedTask(7,10,20,30)==5);
        check(AutopilotPolicy.recommendedTask(7,20,20,20)==1);
        check(AutopilotPolicy.recommendedTask(2,100,10,200)==7);
        check(AutopilotPolicy.recommendedTask(7,0,0,0)==-1);
        check(AutopilotPolicy.sameFinding("rev-a","rev-a",42,42,1,1));
        check(!AutopilotPolicy.sameFinding("rev-a","rev-b",42,42,1,1));
        check(!AutopilotPolicy.sameFinding("rev-a","rev-a",42,43,1,1));
        check(!AutopilotPolicy.sameFinding("rev-a","rev-a",42,42,1,7));
        check(!AutopilotPolicy.sameFinding("","",42,42,1,1));
        check(!AutopilotPolicy.sameFinding("rev-a","rev-a",42,42,0,0));
        check(AutopilotPolicy.completeCoverage(7,true,true,true));
        check(AutopilotPolicy.completeCoverage(1,true,false,false));
        check(AutopilotPolicy.completeCoverage(4,false,false,true));
        check(!AutopilotPolicy.completeCoverage(2,true,false,false));
        check(!AutopilotPolicy.completeCoverage(7,true,true,false));
        check(!AutopilotPolicy.completeCoverage(0,true,true,true));
        check(AutopilotPolicy.lowStorage(1000,100));
        check(AutopilotPolicy.lowStorage(1000,0));
        check(!AutopilotPolicy.lowStorage(1000,101));
        check(!AutopilotPolicy.lowStorage(0,0));
        check(!AutopilotPolicy.lowStorage(1000,-1));
        check(AutopilotPolicy.notifyFinding(true,3,1,100,0));
        check(AutopilotPolicy.notifyFinding(true,3,7,100+AutopilotPolicy.DAY,100));
        check(!AutopilotPolicy.notifyFinding(true,3,7,100+AutopilotPolicy.DAY-1,100));
        check(!AutopilotPolicy.notifyFinding(true,3,7,99,100));
        check(!AutopilotPolicy.notifyFinding(false,3,1,100,0));
        check(!AutopilotPolicy.notifyFinding(true,0,1,100,0));
        check(!AutopilotPolicy.notifyFinding(true,3,0,100,0));
        System.out.println("Autopilot policy and evidence assertions passed");
    }
}
