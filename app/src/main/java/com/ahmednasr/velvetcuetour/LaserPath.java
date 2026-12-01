package com.ahmednasr.velvetcuetour;
/** Geometric laser prediction against the same bounds and ball radius as the solver. No game-state mutation. */
final class LaserPath {
 static final int COLOR=0xffff3038;
 static final double EPS=1e-5;
 static final class Segment {
  final double x,y,dx,dy,length; final int ball; final boolean wallX,wallY; double nx,ny;
  Segment(double x,double y,double dx,double dy,double length,int ball,boolean wx,boolean wy){this.x=x;this.y=y;this.dx=dx;this.dy=dy;this.length=length;this.ball=ball;wallX=wx;wallY=wy;}
  double endX(){return x+dx*length;} double endY(){return y+dy*length;}
 }
 static Segment next(Engine e,double x,double y,double dx,double dy){return next(e,x,y,dx,dy,0);}
 static Segment next(Engine e,double x,double y,double dx,double dy,double velocity){
  double n=Math.hypot(dx,dy);if(!(n>EPS)||!Double.isFinite(n))return new Segment(x,y,0,0,0,-1,false,false);dx/=n;dy/=n;
  double tx=dx>EPS?(Engine.R-Engine.RAD-x)/dx:dx< -EPS?(Engine.L+Engine.RAD-x)/dx:Double.POSITIVE_INFINITY;
  double ty=dy>EPS?(Engine.B-Engine.RAD-y)/dy:dy< -EPS?(Engine.T+Engine.RAD-y)/dy:Double.POSITIVE_INFINITY;
  double d=Math.max(0,Math.min(tx,ty));int hit=-1;double jx=0,jy=0;for(double[] j:e.jaws()){double ax=j[0]-x,ay=j[1]-y,proj=ax*dx+ay*dy,perp=Math.max(0,ax*ax+ay*ay-proj*proj),r=Engine.RAD+PocketGeometry.JAW;if(proj>EPS&&perp<r*r){double u=proj-Math.sqrt(r*r-perp);if(u>EPS&&u<d){d=u;jx=(x+dx*u-j[0])/r;jy=(y+dy*u-j[1])/r;}}}
  for(Engine.Ball b:e.balls)if(b.live&&b.id!=0){double ax=b.x-x,ay=b.y-y,proj=ax*dx+ay*dy,perp=Math.max(0,ax*ax+ay*ay-proj*proj),r=2*Engine.RAD;if(proj>EPS&&perp<=r*r){double t=proj-Math.sqrt(r*r-perp);if(t>=-EPS&&t<=d+EPS){d=Math.max(0,t);hit=b.id;}}}
  // A path into a pocket terminates there, not at a fictional cushion bounce.
  if(e.mode!=3)for(int i=0;i<Engine.POCKETS.length;i++){double[] p=Engine.POCKETS[i];double r=e.pocketMouth(i,velocity);double ax=p[0]-x,ay=p[1]-y,proj=ax*dx+ay*dy,perp=Math.max(0,ax*ax+ay*ay-proj*proj);if(proj>EPS&&perp<=r*r){double t=proj-Math.sqrt(r*r-perp);if(t>=-EPS&&t<d-EPS){d=Math.max(0,t);hit=-2;}}}
  boolean jaw=hit==-1&&(jx!=0||jy!=0);Segment result=new Segment(x,y,dx,dy,d,hit,hit==-1&&!jaw&&tx<=ty+EPS,hit==-1&&!jaw&&ty<=tx+EPS);if(jaw){result.nx=jx;result.ny=jy;}return result;
 }
 static Segment[] trace(Engine e,double x,double y,double dx,double dy){return trace(e,x,y,dx,dy,0);}
 static Segment[] trace(Engine e,double x,double y,double dx,double dy,double velocity){Segment[] out=new Segment[3];for(int i=0;i<out.length;i++){Segment s=next(e,x,y,dx,dy,velocity);out[i]=s;if(s.ball!=-1||!s.wallX&&!s.wallY&&s.nx==0&&s.ny==0||s.length<EPS)break;if(s.nx!=0||s.ny!=0){double dot=s.dx*s.nx+s.dy*s.ny;dx=s.dx-2*dot*s.nx;dy=s.dy-2*dot*s.ny;}else{dx=s.wallX?-s.dx:s.dx;dy=s.wallY?-s.dy:s.dy;}velocity*=Engine.CUSHION;x=s.endX()+dx*EPS;y=s.endY()+dy*EPS;}return out;}
}
