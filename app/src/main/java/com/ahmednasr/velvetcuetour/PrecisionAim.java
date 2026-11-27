package com.ahmednasr.velvetcuetour;
/** Pure geometry for stable touch aim. Does not change shot simulation. */
final class PrecisionAim {
 private PrecisionAim(){}
 static double wrap(double a){return Math.atan2(Math.sin(a),Math.cos(a));}
 static float clamp(float x,float lo,float hi){return Math.max(lo,Math.min(hi,x));}
 static float cueLength(float boardScale){return clamp(610f/Math.max(.1f,boardScale),560f,850f);}
 static float cueWidth(float boardScale){return clamp(19f/Math.max(.1f,boardScale),17f,28f);}
 static float hitRadius(float pixelScale,float density){return clamp(22f*density/Math.max(.1f,pixelScale),24f,48f);}
 static boolean moved(double dx,double dy,float pixelScale,float density){return Math.hypot(dx,dy)*pixelScale>=10*Math.max(1,density);}
 static int adaptiveLevel(int shots,int pots,int wins,int losses){
  if(shots<12)return 1;
  double precision=(double)Math.max(0,Math.min(shots,pots))/Math.max(1,shots);
  double winRate=(wins+2.0)/(Math.max(0,wins)+Math.max(0,losses)+4.0);
  double skill=.65*precision+.35*winRate;
  return skill<.28?0:skill<.48?1:skill<.68?2:3;
 }
}