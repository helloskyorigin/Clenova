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
        System.out.println("Cleanup identity checks passed");
    }
}
