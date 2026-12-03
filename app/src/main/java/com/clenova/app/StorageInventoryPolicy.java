package com.clenova.app;

/** Exact residual storage is unavailable when either media inventory is incomplete. */
final class StorageInventoryPolicy {
    static boolean breakdown(long total,long free,boolean photos,boolean photoPartial,long photoBytes,boolean videos,boolean videoPartial,long videoBytes){
        if(!DeviceEvidencePolicy.validStorage(total,free)||!photos||!videos||photoPartial||videoPartial||photoBytes<0||videoBytes<0)return false;
        long used=total-free;
        return photoBytes<=used&&videoBytes<=used-photoBytes;
    }
    private StorageInventoryPolicy(){}
}
