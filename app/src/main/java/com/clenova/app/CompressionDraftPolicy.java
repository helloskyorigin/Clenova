package com.clenova.app;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;

/** A bounded, read-only list of input references, never output paths or deletion authority. */
final class CompressionDraftPolicy {
    private static final int MAX_URI_CHARS=4096, MAX_TOTAL_CHARS=24576;

    static List<String> sources(Collection<String> candidates,int cap){
        if(candidates==null||cap<=0)return Collections.emptyList();
        LinkedHashSet<String> unique=new LinkedHashSet<>();
        int chars=0;
        for(String value:candidates){
            if(unique.size()>=cap)break;
            if(value==null||value.length()<=10||value.length()>MAX_URI_CHARS||!value.startsWith("content://")||unique.contains(value))continue;
            if(chars+value.length()>MAX_TOTAL_CHARS)continue;
            unique.add(value);chars+=value.length();
        }
        return new ArrayList<>(unique);
    }

    static <T extends Enum<T>> T choice(Class<T> type,String name,T fallback){
        if(name!=null)try{return Enum.valueOf(type,name);}catch(IllegalArgumentException ignored){}
        return fallback;
    }

    private CompressionDraftPolicy(){}
}
