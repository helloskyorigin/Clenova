package com.clenova.app;
import android.net.Uri;
import java.util.*;

/** All-or-nothing exact duplicate approval. The independently retained copy
 * must still have the same identity, and every selected copy must still match. */
final class DuplicateApproval {
    static final int MAX_BATCH=100;
    static List<Uri> verified(SmartMediaScan.Result before,SmartMediaScan.Result fresh,Set<String> selected){
        if(before==null||fresh==null||selected==null||selected.isEmpty()||selected.size()>MAX_BATCH||!before.imagesScanned||!fresh.imagesScanned)return Collections.emptyList();
        Map<String,SmartMediaScan.DuplicateGroup> current=new HashMap<>();
        for(SmartMediaScan.DuplicateGroup g:fresh.duplicates)if(current.put(g.fingerprint,g)!=null)return Collections.emptyList();
        List<Uri> result=new ArrayList<>();
        Set<String> seen=new HashSet<>();
        for(SmartMediaScan.DuplicateGroup old:before.duplicates){
            List<SmartMediaScan.Item> requested=new ArrayList<>();
            Map<String,SmartMediaScan.Item> retained=new HashMap<>();
            for(SmartMediaScan.Item item:old.items){
                String id=item.uri.toString();
                if(selected.contains(id)){if(item.protectedItem)return Collections.emptyList();requested.add(item);}
                else if(item.protectedItem)retained.put(id,item);
            }
            if(requested.isEmpty())continue;
            SmartMediaScan.DuplicateGroup group=current.get(old.fingerprint);
            if(group==null||retained.isEmpty())return Collections.emptyList();
            Map<String,SmartMediaScan.Item> candidates=new HashMap<>();
            boolean kept=false;
            for(SmartMediaScan.Item check:group.items){
                String id=check.uri.toString();
                if(candidates.put(id,check)!=null)return Collections.emptyList();
                SmartMediaScan.Item previous=retained.get(id);
                if(previous!=null&&check.protectedItem&&SmartMediaScan.sameIdentity(previous,check))kept=true;
            }
            if(!kept)return Collections.emptyList();
            for(SmartMediaScan.Item item:requested){
                String id=item.uri.toString();SmartMediaScan.Item candidate=candidates.get(id);
                if(candidate==null||!SmartMediaScan.sameGalleryItem(item,candidate)||!seen.add(id))return Collections.emptyList();
                result.add(candidate.uri);
            }
        }
        return result.size()==selected.size()?result:Collections.emptyList();
    }
}
