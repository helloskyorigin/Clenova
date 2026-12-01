package com.clenova.app;
public final class CleanupSafetyTest {
    private static void require(boolean value,String label){if(!value)throw new AssertionError(label);}
    public static void main(String[] args){
        require(CleanupSafety.sameVersion("volume-v1","volume-v1"),"stable media database");
        require(!CleanupSafety.sameVersion("volume-v1","volume-v2"),"database reset");
        require(!CleanupSafety.sameVersion("",""),"unknown version");
        require(!CleanupSafety.sameVersion(null,"v"),"missing version");
        require(CleanupSafety.sameGenerations(10,12,10,12),"same row");
        require(!CleanupSafety.sameGenerations(10,12,11,12),"reused row");
        require(!CleanupSafety.sameGenerations(10,12,10,13),"modified row");
        require(!CleanupSafety.sameGenerations(-1,12,-1,12),"missing row generation");
        require(!CleanupSafety.sameGenerations(13,12,13,12),"invalid generation order");
        require(CleanupSafety.trashConfirmed(12,10,13,10),"trash mutation");
        require(!CleanupSafety.trashConfirmed(12,10,13,11),"replacement row");
        require(!CleanupSafety.trashConfirmed(12,10,12,10),"no observed mutation");
        require(!CleanupSafety.trashConfirmed(12,10,11,10),"stale observation");
        require(CleanupSafety.receiptItem("v",1,10,12,-1,false),"valid single-category receipt");
        require(CleanupSafety.receiptItem("v",1,10,12,2,true),"valid combined receipt");
        require(!CleanupSafety.receiptItem("v",1,10,12,-1,true),"combined category missing");
        require(!CleanupSafety.receiptItem("v",1,10,12,3,false),"invalid category");
        require(!CleanupSafety.receiptItem("",1,10,12,0,false),"missing version");
        require(!CleanupSafety.receiptItem("v",0,10,12,0,false),"zero bytes");
        require(!CleanupSafety.receiptItem("v",1,12,10,0,false),"invalid generation order");
        require(CleanupSafety.sumBytes(5,6)==11,"ordinary byte sum");
        require(CleanupSafety.sumBytes(Long.MAX_VALUE,1)==Long.MAX_VALUE,"saturated byte sum");
        require(CleanupSafety.sumBytes(1,-1)==0,"invalid byte sum");
        System.out.println("23 cleanup identity and receipt checks passed");
    }
}
