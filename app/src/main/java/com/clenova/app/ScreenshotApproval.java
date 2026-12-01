package com.clenova.app;
import android.net.Uri;
import java.util.*;

/** Screenshot approval requires fresh eligibility, unchanged MediaStore identity metadata and manual choice. */
final class ScreenshotApproval {
    static final int MAX_BATCH=100;
    static List<Uri> verify(SmartMediaScan.Result before,SmartMediaScan.Result fresh,Set<String> selected,Set<String> keep){
        if(before==null||fresh==null||selected==null||keep==null||selected.isEmpty()||selected.size()>MAX_BATCH||!before.imagesScanned||!fresh.imagesScanned||!Collections.disjoint(selected,keep))return Collections.emptyList();
        Map<String,SmartMediaScan.Item> current=new HashMap<>();
        for(SmartMediaScan.Item i:fresh.groups.get(SmartMediaScan.SCREENSHOTS))if(current.put(i.uri.toString(),i)!=null)return Collections.emptyList();
        List<Uri> result=new ArrayList<>();Set<String> seen=new HashSet<>();
        for(SmartMediaScan.Item old:before.groups.get(SmartMediaScan.SCREENSHOTS)){
            String id=old.uri.toString();if(!selected.contains(id))continue;
            SmartMediaScan.Item item=current.get(id);
            if(keep.contains(id)||!SmartMediaScan.sameGalleryItem(old,item)||!old.image||!item.image||!ScreenshotPolicy.isScreenshotFolder(old.path)||!ScreenshotPolicy.isScreenshotFolder(item.path)
                ||old.generation<=0||old.generation!=item.generation||old.modified<=0||old.modified!=item.modified
                ||old.bytes!=item.bytes||old.width!=item.width||old.height!=item.height
                ||!Objects.equals(old.name,item.name)||!Objects.equals(old.path,item.path)
                ||!Objects.equals(old.volume,item.volume)||!Objects.equals(old.mime,item.mime)||!seen.add(id))return Collections.emptyList();
            result.add(item.uri);
        }
        return result.size()==selected.size()?result:Collections.emptyList();
    }
}
