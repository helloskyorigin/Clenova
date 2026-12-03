package com.clenova.app;

/** Wall-clock expiry; clock rollback fails closed. */
final class AgentSessionPolicy {
    /** Only a current chat or newly issued user-started chat may accept a message. */
    static boolean acceptsMessage(Object current,Object pending,Object candidate,boolean user){
        return candidate!=null&&(current!=null?current==candidate:user&&pending==candidate);
    }
    static final long TTL_MS=24L*60*60*1000;
    static boolean expired(long last,long now){return last<=0||now<last||now-last>=TTL_MS;}
    static long remaining(long last,long now){return expired(last,now)?0:TTL_MS-(now-last);}
    static final int RECOVERY_NONE=0,RECOVERY_SCAN=1,RECOVERY_FACT=2;
    static final long SCAN_TIMEOUT_MS=180000L,RECOVERY_TTL_MS=10L*60*1000;
    static boolean recoverable(int kind,int target){
        return kind==RECOVERY_SCAN&&(target==0||target==1||target==5||target==6||target==7)
            ||kind==RECOVERY_FACT&&target>=1&&target<=8;
    }
    static boolean canRetry(int kind,int target,String expectedChat,String currentChat,long recorded,long now){
        return recoverable(kind,target)&&expectedChat!=null&&!expectedChat.isEmpty()&&expectedChat.equals(currentChat)
            &&recorded>0&&now>=recorded&&now-recorded<=RECOVERY_TTL_MS;
    }
    static final long REVIEW_TTL_MS=10L*60*1000, PERMISSION_RETURN_GRACE_MS=5000L;
    static boolean freshReview(long checked,long now,String revision,String currentRevision){
        return checked>0&&now>=checked&&now-checked<=REVIEW_TTL_MS&&revision!=null&&revision.equals(currentRevision);
    }
    static boolean permissionReturn(boolean pending,boolean ready,boolean foreground,boolean sameRequest){
        return pending&&!ready&&foreground&&sameRequest;
    }
    /** Destructive operations and external picker/approval requests are never retryable tasks. */
    static boolean validCallback(String expected,String current,boolean sameJob,boolean foreground,boolean destroyed){
        return sameJob&&foreground&&!destroyed&&expected!=null&&!expected.isEmpty()&&expected.equals(current);
    }

}
