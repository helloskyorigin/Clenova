package com.clenova.app;
public final class HomePresentationTest {
    static int count;
    static void check(boolean ok){count++;if(!ok)throw new AssertionError("Assertion "+count);}
    public static void main(String[] args){
        check(HomePresentation.progress(100,100)==0);
        check(HomePresentation.progress(100,0)==1000);
        check(HomePresentation.progress(100,25)==750);
        check(HomePresentation.progress(Long.MAX_VALUE,0)==1000);
        check(HomePresentation.progress(Long.MAX_VALUE,Long.MAX_VALUE)==0);
        check(HomePresentation.progress(0,0)==-1);
        check(HomePresentation.progress(100,-1)==-1);
        check(HomePresentation.progress(100,101)==-1);
        check(HomePresentation.columns(320,1f)==1);
        check(HomePresentation.columns(360,1f)==2);
        check(HomePresentation.columns(393,1.3f)==1);
        check(HomePresentation.refreshStatus(true,true,false,true).equals("Updating device data…"));
        check(HomePresentation.refreshStatus(true,false,false,true).equals("Updating device data…"));
        check(HomePresentation.refreshStatus(false,false,true,true).startsWith("Storage unavailable"));
        check(HomePresentation.refreshStatus(false,true,true,false).equals("Read from your device"));
        check(HomePresentation.status(false,false,true).equals("Reading device data"));
        check(HomePresentation.status(false,true,true).startsWith("Storage unavailable"));
        check(HomePresentation.status(true,true,true).startsWith("Limited overview"));
        check(HomePresentation.status(true,true,false).equals("Read from your device"));
        check(HomePresentation.sumCandidateBytes(1,2,3)==6);
        check(HomePresentation.sumCandidateBytes(Long.MAX_VALUE,1,1)==Long.MAX_VALUE);
        check(HomePresentation.sumCandidateBytes(-1,2,3)==0);
        check(HomePresentation.share(128,32)==250);
        check(HomePresentation.share(128,0)==0);
        check(HomePresentation.share(0,0)==-1);
        check(HomePresentation.share(128,129)==-1);
        check(HomePresentation.share(128,-1)==-1);
        if(!"Access unavailable".equals(HomePresentation.candidateStatus(false,false,false,false,false))
      ||!"Checking…".equals(HomePresentation.candidateStatus(true,false,false,false,false))
      ||!"Not checked".equals(HomePresentation.candidateStatus(true,true,false,false,false))
      ||!"Not checked".equals(HomePresentation.candidateStatus(true,false,false,false,true))
      ||!"No items in checked media".equals(HomePresentation.candidateStatus(true,true,true,true,false))
      ||!"No items".equals(HomePresentation.candidateStatus(true,true,true,false,false)))throw new AssertionError("Home scan coverage labels");
        check(HomePresentation.recommendedTask(true,true,100,50,true,true,true,5,6,7)==5);
        check(HomePresentation.recommendedTask(true,true,100,50,true,true,true,7,7,7)==1);
        check(HomePresentation.recommendedTask(true,true,100,50,true,false,false,0,100,200)==HomePresentation.AGENT_OPEN);
        check(HomePresentation.recommendedTask(false,true,100,0,true,true,true,1,2,3)==HomePresentation.AGENT_OPEN);
        check(HomePresentation.recommendedTask(true,true,100,10,false,false,false,0,0,0)==HomePresentation.AGENT_STORAGE);
        check(HomePresentation.recommendedTask(true,true,100,11,false,false,false,0,0,0)==HomePresentation.AGENT_OPEN);
        check(HomePresentation.recommendedTask(true,false,100,0,false,false,false,0,0,0)==HomePresentation.AGENT_OPEN);
        check(HomePresentation.freshCandidates(false,true,true,true,3,3,100,100,"r","r"));
        check(!HomePresentation.freshCandidates(true,true,true,true,3,3,100,100,"r","r"));
        check(!HomePresentation.freshCandidates(false,true,false,true,3,3,100,100,"r","r"));
        check(!HomePresentation.freshCandidates(false,true,true,true,3,4,100,100,"r","r"));
        check(!HomePresentation.freshCandidates(false,true,true,true,3,3,100,101,"r","r"));
        check(!HomePresentation.freshCandidates(false,true,true,true,3,3,100,100,"r","s"));
        System.out.println("Home presentation: "+count+" assertions passed");
    }
}
