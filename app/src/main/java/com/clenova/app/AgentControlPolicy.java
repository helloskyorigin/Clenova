package com.clenova.app;
/** Presentation only; background aggregates are never executable approval records. */
final class AgentControlPolicy {
    static int task(boolean access,boolean busy,int candidates,boolean proposal,boolean complete,boolean request){
        if(access)return 2;if(busy)return 1;if(candidates>0)return 3;if(proposal)return 4;if(complete)return 5;return request?6:0;
    }
    static int schedule(boolean enabled,boolean scheduled,int wanted,int eligible){
        if(!enabled)return 0;if(wanted==0)return 4;if(eligible==0)return 2;return scheduled?1:3;
    }
    private AgentControlPolicy(){}
}
