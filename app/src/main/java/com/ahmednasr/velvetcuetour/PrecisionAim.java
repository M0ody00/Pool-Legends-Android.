package com.ahmednasr.velvetcuetour;
/** Bounded response curves independent of physics and shot power. */
final class PrecisionAim {
 private PrecisionAim(){}
 static double unit(double x){return Double.isFinite(x)?Math.max(0,Math.min(1,x)):0;}
 static double dragGain(double sensitivity,double speed){double s=unit(sensitivity),v=unit(speed/5);return (.12+1.42*s*s)*(.65+.35*v);}
 static double wheelGain(double sensitivity){double s=unit(sensitivity);return .00045+.00335*s*s;}
 static double fineGain(double sensitivity,double fine){return (.00025+.0018*unit(fine))*(.4+.9*unit(sensitivity));}
 public static void main(String[] args){
 int checks=0;for(int i=0;i<=100;i++){double x=i/100.0;double g=dragGain(x,2),w=wheelGain(x),f=fineGain(x,.5);if(!(g>0&&g<=1.54&&w>0&&w<=.0038&&f>0))throw new AssertionError("gain bounds");if(i>0&&(g<dragGain(x-.01,2)||w<wheelGain(x-.01)))throw new AssertionError("nonmonotonic");checks+=2;}if(dragGain(.5,0)>=dragGain(.5,5))throw new AssertionError("velocity");if(!Double.isFinite(dragGain(Double.NaN,Double.POSITIVE_INFINITY)))throw new AssertionError("nonfinite");System.out.println("PRECISION_AIM_TESTS_PASSED="+(checks+2));}
}
