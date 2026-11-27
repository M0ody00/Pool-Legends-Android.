package com.ahmednasr.velvetcuetour;
public final class PrecisionAimTests {
 static void check(boolean yes){if(!yes)throw new AssertionError();}
 public static void main(String[] args){
  for(float scale=.72f;scale<=1.35f;scale+=.01f){
   check(PrecisionAim.cueLength(scale)>475);
   check(PrecisionAim.cueLength(scale)*scale>=600);
   check(PrecisionAim.cueWidth(scale)>=17);
   check(PrecisionAim.hitRadius(scale,2)>=24&&PrecisionAim.hitRadius(scale,2)<=48);
  }
  check(!PrecisionAim.moved(4,4,1,2));check(PrecisionAim.moved(30,0,1,2));
  check(Math.abs(PrecisionAim.wrap(Math.PI*2+.2)-.2)<1e-9);
  check(PrecisionAim.adaptiveLevel(0,0,0,0)==1);
  check(PrecisionAim.adaptiveLevel(100,5,0,10)==0);
  check(PrecisionAim.adaptiveLevel(100,95,10,0)==3);
  System.out.println("PRECISION_AIM_TESTS_PASSED");
 }
}