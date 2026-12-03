package com.clenova.app;
public final class SmartSheetPolicyTest{
 public static void main(String[] args){
  if(SmartSheetPolicy.initial(0,800)!=400||SmartSheetPolicy.initial(1,800)!=400||SmartSheetPolicy.initial(2,800)!=600||SmartSheetPolicy.initial(3,800)!=600||SmartSheetPolicy.initial(4,800)!=400||SmartSheetPolicy.full(800)!=768)throw new AssertionError("detents");
  if(SmartSheetPolicy.target(false,-100,48)!=2||SmartSheetPolicy.target(true,100,48)!=1||SmartSheetPolicy.target(false,100,48)!=0||SmartSheetPolicy.target(true,10,48)!=2)throw new AssertionError("drag");
  if(SmartSheetPolicy.initial(7,800,300)!=400||SmartSheetPolicy.initial(7,400,300)!=300||SmartSheetPolicy.initial(7,100,300)!=96||SmartSheetPolicy.initial(7,-10,300)!=0)throw new AssertionError("bounded initial height");
  if(SmartSheetPolicy.manualToolPeek(614,410,false)!=410
   ||SmartSheetPolicy.manualToolPeek(400,410,false)!=288
   ||SmartSheetPolicy.manualToolPeek(614,458,true)!=458
   ||SmartSheetPolicy.manualToolPeek(1000,410,false)!=500
   ||SmartSheetPolicy.manualToolPeek(0,410,true)!=0)throw new AssertionError("adaptive manual workspace peek");
  if(SmartSheetPolicy.dragHeight(400,-200,100,768)!=600||SmartSheetPolicy.dragHeight(400,900,100,768)!=100||SmartSheetPolicy.dragHeight(400,-900,100,768)!=768||SmartSheetPolicy.dragHeight(400,10,100,50)!=50)throw new AssertionError("drag bounds");
  if(SmartSheetPolicy.dragHeight(400,Float.NaN,100,768)!=400||SmartSheetPolicy.target(false,Float.NaN,48)!=1||SmartSheetPolicy.target(true,47,48)!=2||SmartSheetPolicy.target(false,-48,48)!=2)throw new AssertionError("gesture cancellation and threshold");
  if(SmartSheetPolicy.duration(0,800)!=0||SmartSheetPolicy.duration(20,800)!=110||SmartSheetPolicy.duration(800,800)!=260||SmartSheetPolicy.duration(1600,800)!=260)throw new AssertionError("motion timing");
  if(SmartSheetPolicy.workspaceExpanded(true,false,true,null)
   ||!SmartSheetPolicy.workspaceExpanded(false,true,true,null)
   ||SmartSheetPolicy.workspaceExpanded(true,false,true,Boolean.FALSE)
   ||!SmartSheetPolicy.workspaceExpanded(false,false,true,Boolean.TRUE)
   ||SmartSheetPolicy.workspaceExpanded(false,true,false,null))throw new AssertionError("workspace detent and Back restoration");
  if(SmartSheetPolicy.gesture(3,4,8)!=0||SmartSheetPolicy.gesture(20,4,8)!=-1||SmartSheetPolicy.gesture(4,-20,8)!=1||SmartSheetPolicy.gesture(Float.NaN,20,8)!=-1||SmartSheetPolicy.gesture(4,8,8)!=0)throw new AssertionError("gesture axis arbitration");
  System.out.println("Smart Sheet detents, gestures and timing passed");
 }
}
