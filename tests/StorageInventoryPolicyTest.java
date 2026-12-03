package com.clenova.app;
public final class StorageInventoryPolicyTest {
    static int assertions;
    static void check(boolean ok){assertions++;if(!ok)throw new AssertionError("Storage inventory assertion "+assertions);}
    public static void main(String[] args){
        check(StorageInventoryPolicy.breakdown(100,20,true,false,40,true,false,30));
        check(StorageInventoryPolicy.breakdown(100,20,true,false,40,true,false,40));
        check(StorageInventoryPolicy.breakdown(100,100,true,false,0,true,false,0));
        check(!StorageInventoryPolicy.breakdown(100,20,true,true,40,true,false,30));
        check(!StorageInventoryPolicy.breakdown(100,20,true,false,40,true,true,30));
        check(!StorageInventoryPolicy.breakdown(100,20,false,false,0,true,false,30));
        check(!StorageInventoryPolicy.breakdown(100,20,true,false,40,false,false,0));
        check(!StorageInventoryPolicy.breakdown(100,20,true,false,60,true,false,30));
        check(!StorageInventoryPolicy.breakdown(100,20,true,false,-1,true,false,30));
        check(!StorageInventoryPolicy.breakdown(100,20,true,false,30,true,false,-1));
        check(!StorageInventoryPolicy.breakdown(100,-1,true,false,0,true,false,0));
        check(!StorageInventoryPolicy.breakdown(100,101,true,false,0,true,false,0));
        check(!StorageInventoryPolicy.breakdown(0,0,true,false,0,true,false,0));
        check(!StorageInventoryPolicy.breakdown(Long.MAX_VALUE,0,true,false,Long.MAX_VALUE,true,false,1));
        check(StorageInventoryPolicy.breakdown(Long.MAX_VALUE,0,true,false,Long.MAX_VALUE,true,false,0));
        check(DeviceEvidencePolicy.validScope(DeviceEvidencePolicy.STORAGE));
        check(DeviceEvidencePolicy.validScope(DeviceEvidencePolicy.PHOTOS|DeviceEvidencePolicy.VIDEOS));
        check(!DeviceEvidencePolicy.validScope(0)&&!DeviceEvidencePolicy.validScope(16));
        check(!DeviceEvidencePolicy.has(DeviceEvidencePolicy.PHOTOS,DeviceEvidencePolicy.STORAGE));
        check(DeviceEvidencePolicy.usedPercent(100,25)==75);
        check(DeviceEvidencePolicy.usedPercent(Long.MAX_VALUE,0)==100);
        check(DeviceEvidencePolicy.usedPercent(0,0)==-1);
        check(DeviceEvidencePolicy.lowStorage(100,10)&&!DeviceEvidencePolicy.lowStorage(100,11));
        check(!DeviceEvidencePolicy.lowStorage(100,-1));
        check(DeviceEvidencePolicy.mediaCurrent(4,4,true)&&!DeviceEvidencePolicy.mediaCurrent(3,4,true)&&!DeviceEvidencePolicy.mediaCurrent(3,3,false));
        check(DeviceEvidencePolicy.autopilot(false,7,7,true)==DeviceEvidencePolicy.PAUSED);
        check(DeviceEvidencePolicy.autopilot(true,0,0,true)==DeviceEvidencePolicy.NO_CATEGORIES);
        check(DeviceEvidencePolicy.autopilot(true,1,0,true)==DeviceEvidencePolicy.ACCESS_NEEDED);
        check(DeviceEvidencePolicy.autopilot(true,1,1,false)==DeviceEvidencePolicy.NOT_SCHEDULED);
        check(DeviceEvidencePolicy.autopilot(true,1,1,true)==DeviceEvidencePolicy.SCHEDULED);
        System.out.println("Storage inventory and shared evidence: "+assertions+" assertions passed");
    }
}
