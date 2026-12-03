package com.clenova.app;

public final class LargeFilePolicyTest {
    private static void check(boolean v,String message){if(!v)throw new AssertionError(message);}
    public static void main(String[] args){
        String ext="com.android.externalstorage.documents",dl="com.android.providers.downloads.documents";
        check(LargeFilePolicy.validFolder("primary:Documents"),"top-level Documents tree");
        check(LargeFilePolicy.validFolder("primary:AndroidPhotos"),"ordinary folder prefix allowed");
        check(!LargeFilePolicy.validFolder("primary:"),"volume root blocked");
        check(!LargeFilePolicy.validFolder("primary:Android/data"),"system tree blocked");
        check(!LargeFilePolicy.validFolder("primary:documents/../Android"),"traversal blocked");
        check(!LargeFilePolicy.validFile("primary:Documents//archive.zip"),"empty segment blocked");
        check(!LargeFilePolicy.validFile("primary:Documents/archive.zip/"),"trailing separator blocked");
        check(!LargeFilePolicy.validFile("primary:Documents"),"folder not file");
        check(LargeFilePolicy.safeRoot("primary:Download/large.zip","Download"),"download file eligible location");
        check(LargeFilePolicy.safeRoot("ABCD-1234:Documents/work/report.pdf","Documents"),"secondary volume document");
        check(!LargeFilePolicy.safeRoot("primary:DownloadBackup/large.zip","Download"),"prefix collision blocked");
        check(!LargeFilePolicy.safeRoot("primary:Pictures/archive.zip","Download"),"other location read-only");
        check(LargeFilePolicy.childOf("primary:Documents/QA","primary:Documents/QA/a.zip"),"child boundary");
        check(!LargeFilePolicy.childOf("primary:Documents/QA","primary:Documents/QA2/a.zip"),"sibling excluded");
        check(!LargeFilePolicy.childOf("primary:Documents/QA","other:Documents/QA/a.zip"),"different volume excluded");
        check(!LargeFilePolicy.childOf("primary:Documents/QA","primary:Documents/QA/../a.zip"),"escaped child excluded");
        check(LargeFilePolicy.identity(ext,"primary:Documents/A.ZIP").equals(LargeFilePolicy.identity(ext,"PRIMARY:documents/a.zip")),"conservative alias-safe Keep");
        check(!LargeFilePolicy.identity(ext,"primary:Documents/a.zip").equals(LargeFilePolicy.identity(dl,"primary:Documents/a.zip")),"provider boundaries");
        check(!LargeFilePolicy.identity(dl,"ABC").equals(LargeFilePolicy.identity(dl,"abc")),"opaque IDs not normalized");
        check(LargeFilePolicy.directChild("primary:Documents/QA","primary:Documents/QA/a.zip"),"direct provider child");
        check(!LargeFilePolicy.directChild("primary:Documents/QA","primary:Documents/QA/nested/a.zip"),"grandchild cannot masquerade as direct child");
        check(!LargeFilePolicy.directChild("primary:Documents/QA","primary:Documents/QA2/a.zip"),"outside folder blocked");
        check(LargeFilePolicy.matchingName("primary:Documents/QA/मेरा archive.zip","मेरा archive.zip"),"Unicode filename accepted");
        check(!LargeFilePolicy.matchingName("primary:Documents/QA/a.zip","b.zip"),"metadata and document ID must agree");
        check(!LargeFilePolicy.matchingName("primary:Documents/QA/a.zip",null),"unknown filename blocked");
        check(!LargeFilePolicy.validFile("bad/volume:Documents/a.zip"),"malformed volume blocked");
        check(!LargeFilePolicy.validFile("primary:Documents/a\n.zip"),"control characters blocked");
        System.out.println("Large file SAF path and identity policy passed");
    }
}
