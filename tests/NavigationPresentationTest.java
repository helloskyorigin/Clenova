package com.clenova.app;
public final class NavigationPresentationTest {
    static int count;
    static void check(boolean ok){count++;if(!ok)throw new AssertionError("Assertion "+count);}
    public static void main(String[] args){
        check(NavigationPresentation.selected(false,false,false)==0);
        check(NavigationPresentation.selected(false,false,true)==NavigationPresentation.TOOLS);
        check(NavigationPresentation.selected(false,true,false)==2);
        check(NavigationPresentation.selected(true,true,true)==3);
        check(NavigationPresentation.height(1f)==64);
        check(NavigationPresentation.height(1.3f)==76);
        check(NavigationPresentation.height(2f)==92);
        check(NavigationPresentation.agentWidth(320,1f)>=48);
        check(NavigationPresentation.agentWidth(393,1f)==72);
        check(NavigationPresentation.agentWidth(320,2f)==88);
        check(NavigationPresentation.agentWidth(393,2f)==100);
        check(NavigationPresentation.isTab(NavigationPresentation.AGENT));
        check(NavigationPresentation.isTab(NavigationPresentation.TOOLS));
        check(!NavigationPresentation.isTab(NavigationPresentation.HOME));
        check(!NavigationPresentation.isTab(NavigationPresentation.CLEAN));
        check(NavigationPresentation.capsuleWidth(393,1f)==208);
        check(NavigationPresentation.capsuleWidth(320,1.3f)==224);
        check(NavigationPresentation.capsuleWidth(240,2f)==192);
        check(NavigationPresentation.capsuleWidth(393,2f)==248);
        check(NavigationPresentation.motion(true,false));
        check(!NavigationPresentation.motion(false,false));
        check(!NavigationPresentation.motion(true,true));
        check(NavigationPresentation.scroll(-1)==0);
        check(NavigationPresentation.scroll(80)==80);
        System.out.println("Navigation presentation: "+count+" assertions passed");
    }
}
