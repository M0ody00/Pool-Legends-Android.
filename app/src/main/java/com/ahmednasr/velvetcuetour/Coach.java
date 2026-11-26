package com.ahmednasr.velvetcuetour;
/** Bounded, offline-only geometric coach. No claims of guaranteed pots. */
public final class Coach {
 public static final class Plan {
  public final int ball,pocket; public final double angle,power,ghostX,ghostY,score;
  Plan(int b,int p,double a,double w,double x,double y,double s){ball=b;pocket=p;angle=a;power=w;ghostX=x;ghostY=y;score=s;}
 }
 public static Plan plan(Engine e){
  Engine.Ball w=e.white();if(w==null||e.moving||e.mode==3)return null;Plan best=null;
  for(Engine.Ball b:e.balls){if(!b.live||!e.legal(b.id))continue;for(int i=0;i<Engine.POCKETS.length;i++){double[] p=Engine.POCKETS[i];double dx=p[0]-b.x,dy=p[1]-b.y,d=Math.hypot(dx,dy);if(d<2*Engine.RAD)continue;double gx=b.x-2*Engine.RAD*dx/d,gy=b.y-2*Engine.RAD*dy/d,ax=gx-w.x,ay=gy-w.y,ad=Math.hypot(ax,ay);if(ad<2*Engine.RAD||gx<Engine.L+Engine.RAD||gx>Engine.R-Engine.RAD||gy<Engine.T+Engine.RAD||gy>Engine.B-Engine.RAD)continue;double dot=(ax*dx+ay*dy)/(ad*d);if(dot<.38||e.blocked(w.x,w.y,gx,gy,0,b.id)||e.blocked(b.x,b.y,p[0],p[1],b.id,0))continue;double score=dot*800-ad*.4-d*.26;double power=Engine.clamp((ad+d)/1900+.16,.18,.88);if(best==null||score>best.score)best=new Plan(b.id,i,Math.atan2(ay,ax),power,gx,gy,score);}}
  return best;
 }
 private Coach(){}
}
