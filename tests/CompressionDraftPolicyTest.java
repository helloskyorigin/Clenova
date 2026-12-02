package com.clenova.app;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class CompressionDraftPolicyTest {
    enum Preset { SMALL, BALANCED }
    public static void main(String[] args){
        List<String> refs=Arrays.asList("file:///private.mp4",null,"content://","content://a/1","content://a/1","content://a/2","content://a/3");
        assert CompressionDraftPolicy.sources(refs,2).equals(List.of("content://a/1","content://a/2"));
        assert CompressionDraftPolicy.sources(null,3).isEmpty();
        assert CompressionDraftPolicy.sources(refs,0).isEmpty();
        List<String> longRefs=new ArrayList<>();
        longRefs.add("content://a/"+"z".repeat(4096));
        for(int i=0;i<10;i++)longRefs.add("content://a/"+i+"/"+"x".repeat(4000));
        List<String> normalized=CompressionDraftPolicy.sources(longRefs,20);
        assert normalized.size()==6;
        assert normalized.get(0).equals(longRefs.get(1));
        assert CompressionDraftPolicy.choice(Preset.class,"SMALL",Preset.BALANCED)==Preset.SMALL;
        assert CompressionDraftPolicy.choice(Preset.class,"unrecognized",Preset.BALANCED)==Preset.BALANCED;
        assert CompressionDraftPolicy.choice(Preset.class,null,Preset.BALANCED)==Preset.BALANCED;
    }
}
