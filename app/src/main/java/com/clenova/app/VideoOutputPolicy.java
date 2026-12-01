package com.clenova.app;
/** Conservative live disk reserve for asynchronous video encoders. */
final class VideoOutputPolicy {
    static final long DISK_RESERVE=16L*1024*1024;
    private VideoOutputPolicy(){}
    static boolean diskSafe(long available){return available>DISK_RESERVE;}
}
