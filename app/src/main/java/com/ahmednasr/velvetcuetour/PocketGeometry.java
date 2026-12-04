package com.ahmednasr.velvetcuetour;
/** Small rounded cushion noses. Collision normal is shared with geometric aiming. */
final class PocketGeometry {
 static final double JAW=7;
 static double[][] jaws(Engine e){
  if(e.mode==3)return new double[0][];
  double a=e.pocketMouth(0,0)+10,b=e.pocketMouth(1,0)+10,l=Engine.L,r=Engine.R,t=Engine.T,d=Engine.B,m=(l+r)/2;
  return new double[][]{{l+a,t-3},{l-3,t+a},{m-b,t-3},{m+b,t-3},{r-a,t-3},{r+3,t+a},{l+a,d+3},{l-3,d-a},{m-b,d+3},{m+b,d+3},{r-a,d+3},{r+3,d-a}};
 }
 static void resolve(Engine e,Engine.Ball b,double[][] jaws){
  if(b.z>Engine.RAD*.7)return;
  double limit=Engine.RAD+JAW;
  for(double[] j:jaws){double x=b.x-j[0],y=b.y-j[1],d2=x*x+y*y;if(d2>=limit*limit||d2<1e-9)continue;double d=Math.sqrt(d2),nx=x/d,ny=y/d;b.x=j[0]+nx*(limit+.001);b.y=j[1]+ny*(limit+.001);if(b.vx*nx+b.vy*ny<0)e.bounce(b,nx,ny);}
 }
 private PocketGeometry(){}
}
