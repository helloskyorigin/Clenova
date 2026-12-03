package com.clenova.app;

/** Shared, pure device evidence rules. Measurement never confers write or approval authority. */
final class DeviceEvidencePolicy {
    static final int STORAGE=1, PHOTOS=2, VIDEOS=4, APPS=8;
    static boolean validStorage(long total,long free){return total>0&&free>=0&&free<=total;}
    static int usedPercent(long total,long free){return validStorage(total,free)?(int)Math.round(100d*(total-free)/total):-1;}
    static boolean lowStorage(long total,long free){return validStorage(total,free)&&free<=total/10;}
    static boolean has(int scope,int field){return (scope&field)==field;}
    static boolean validScope(int scope){return scope>0&&(scope&~15)==0;}
    // Any grant change invalidates in-flight media observations; never infer a full grant from a partial one.
    static boolean mediaCurrent(int before,int after,boolean allowed){return before==after&&allowed;}
    static final int PAUSED=0, NO_CATEGORIES=1, ACCESS_NEEDED=2, NOT_SCHEDULED=3, SCHEDULED=4;
    static int autopilot(boolean enabled,int requested,int eligible,boolean scheduled){
        if(!enabled)return PAUSED;
        if(requested==0)return NO_CATEGORIES;
        if((requested&eligible)==0)return ACCESS_NEEDED;
        return scheduled?SCHEDULED:NOT_SCHEDULED;
    }
    private DeviceEvidencePolicy(){}
}
