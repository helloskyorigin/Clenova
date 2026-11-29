package com.clenova.app;
public final class SmartSheetPolicyTest{
 public static void main(String[] args){
  if(SmartSheetPolicy.initial(0,800)!=400||SmartSheetPolicy.initial(1,800)!=400||SmartSheetPolicy.initial(2,800)!=600||SmartSheetPolicy.initial(3,800)!=600||SmartSheetPolicy.initial(4,800)!=400||SmartSheetPolicy.full(800)!=768)throw new AssertionError("detents");
  if(SmartSheetPolicy.target(false,-100,48)!=2||SmartSheetPolicy.target(true,100,48)!=1||SmartSheetPolicy.target(false,100,48)!=0||SmartSheetPolicy.target(true,10,48)!=2)throw new AssertionError("drag");
  System.out.println("Smart Sheet detents and gestures passed");
 }
}
