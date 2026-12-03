package com.clenova.app;
import java.io.*;
import java.security.MessageDigest;
import java.util.Arrays;
public final class ManageFilePolicyTest {
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);}
    public static void main(String[] args)throws Exception{
        String parent="primary:Documents/QA";
        check(ManageFilePolicy.insideTree(parent,parent),"restore exact granted root");
        check(ManageFilePolicy.insideTree(parent,parent+"/nested/leaf"),"restore nested folder");
        check(!ManageFilePolicy.insideTree(parent,parent+"2/nested"),"do not restore a prefix sibling");
        check(!ManageFilePolicy.insideTree(parent,parent+"/../elsewhere"),"do not restore a traversal");
        check(!ManageFilePolicy.insideTree(parent,null),"missing folder is not restorable");
        check(ManageFilePolicy.directChild(parent,parent+"/file.zip"),"direct file");
        check(ManageFilePolicy.directChild(parent,parent+"/nested"),"direct folder");
        check(!ManageFilePolicy.directChild(parent,parent+"/nested/file.zip"),"grandchild excluded");
        check(!ManageFilePolicy.directChild(parent,"primary:Documents/QA2/file.zip"),"sibling prefix excluded");
        check(!ManageFilePolicy.directChild(parent,parent+"/../file.zip"),"path traversal excluded");
        check(!ManageFilePolicy.validName(null)&&!ManageFilePolicy.validName("")&&!ManageFilePolicy.validName(".."),"invalid names");
        check(!ManageFilePolicy.validName("a/b")&&!ManageFilePolicy.validName("a\\b")&&!ManageFilePolicy.validName("a:b")&&!ManageFilePolicy.validName("a\nb"),"unsafe separators and controls");
        check(ManageFilePolicy.validName("Report 2026.pdf"),"normal name");
        check((parent+"/archive.zip").equals(ManageFilePolicy.destination(parent,"archive.zip")),"exact destination");
        check(ManageFilePolicy.destination("primary:Android/data","archive.zip")==null,"system location blocked");
        byte[] data=new byte[200000];new java.util.Random(42).nextBytes(data);
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        byte[] hash=ManageFilePolicy.transfer(new ByteArrayInputStream(data),out,data.length,()->{});
        check(Arrays.equals(data,out.toByteArray())&&MessageDigest.isEqual(hash,MessageDigest.getInstance("SHA-256").digest(data)),"multi-buffer copy verified");
        check(ManageFilePolicy.transfer(new ByteArrayInputStream(new byte[0]),null,0,()->{}).length==32,"empty file");
        for(long size:new long[]{-1,1,data.length+1L}){
            boolean rejected=false;try{ManageFilePolicy.transfer(new ByteArrayInputStream(data),null,size,()->{});}catch(IOException expected){rejected=true;}
            check(rejected,"unknown or changed length rejected");
        }
        boolean cancelled=false;try{ManageFilePolicy.transfer(new ByteArrayInputStream(data),null,data.length,()->{throw new IllegalStateException("cancelled");});}catch(IllegalStateException expected){cancelled=true;}
        check(cancelled,"cancellation honored");
        System.out.println("Manage file policy passed");
    }
}
