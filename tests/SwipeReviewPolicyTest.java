package com.clenova.app;
import java.util.*;
public final class SwipeReviewPolicyTest {
    private static void check(boolean condition,String label){if(!condition)throw new AssertionError(label);}
    public static void main(String[] args){
        check(SwipeReviewPolicy.horizontal(100,20,82),"right gesture");
        check(SwipeReviewPolicy.horizontal(-100,20,82),"left gesture");
        check(!SwipeReviewPolicy.horizontal(100,95,82),"diagonal rejected");
        check(!SwipeReviewPolicy.horizontal(20,0,82),"short rejected");
        check(!SwipeReviewPolicy.horizontal(Float.NaN,0,82),"invalid coordinates rejected");
        List<String> ids=new ArrayList<>();for(int i=0;i<1000;i++)ids.add("id"+i);
        Set<String> queue=new LinkedHashSet<>(Arrays.asList("id0","id1","id500"));
        List<String> restored=SwipeReviewPolicy.restoreOrder(ids,queue);
        check(restored.size()==500&&restored.containsAll(queue),"queued choices survive bounded restore");
        check(restored.get(0).equals("id0")&&restored.get(499).equals("id999"),"chronological undo order");
        check(new HashSet<>(restored).size()==restored.size(),"unique choices");
        String original=SwipeReviewPolicy.identity(120,10,2,1,"v","a.png","Pictures/","primary","image/png",10,20);
        check(original.equals(SwipeReviewPolicy.identity(120,10,2,1,"v","a.png","Pictures/","primary","image/png",10,20)),"stable identity");
        check(!original.equals(SwipeReviewPolicy.identity(120,10,3,1,"v","a.png","Pictures/","primary","image/png",10,20)),"generation changed");
        check(!original.equals(SwipeReviewPolicy.identity(120,10,2,1,"v","b.png","Pictures/","primary","image/png",10,20)),"rename invalidates choice");
        check(!original.equals(SwipeReviewPolicy.identity(120,10,2,1,"v2","a.png","Pictures/","primary","image/png",10,20)),"store version changed");
        check(!original.equals(SwipeReviewPolicy.identity(120,10,2,1,"v","a.png","Pictures/","primary","image/png",20,10)),"dimensions changed");
        System.out.println("Swipe gesture and bounded session policy passed");
    }
}
