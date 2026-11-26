package com.ahmednasr.velvetcuetour;
import java.util.*;
/** Original, deterministic, pure-Java billiards simulation. Coordinates are logical pixels. */
public final class Engine {
 public static final double L=116,T=162,R=1164,B=590,RAD=12.0;
 public static final double STEP=1.0/240, MASS=.1701, DIAMETER=.05715, G=9.81, SCALE=2*RAD/DIAMETER, SLIDE=.20, ROLL=.010, RESTITUTION=.95, CUSHION=.85, CONTACT_FRICTION=.05;
 public double accumulator,lastImpact,lastRail;
 public static final double[][] POCKETS={{L,T},{640,T},{R,T},{L,B},{640,B},{R,B}};
 public final ArrayList<Ball> balls=new ArrayList<>();
 public final ArrayList<Integer> sunk=new ArrayList<>();
 public final Random rng=new Random(8712);
 public int mode=8,player=0,winner=-1,first=-1,turn=0,expected=1;
 public int[] groups={0,0},score={0,0};
 public boolean moving=false,rail=false,scratch=false,ballInHand=false,breakShot=true;
 public int snookerPhase=0,snookerNext=2;
 public String message="Break to start";
 public double spinX,spinY,clock=0;
 public int impacts,pockets,railHits;
 public static final class Ball {
  public final int id; public double x,y,prevX,prevY,vx,vy,rollX,rollY,side,rotation;public boolean live=true;
  Ball(int n,double x,double y){id=n;this.x=prevX=x;this.y=prevY=y;}
 }
 public Ball ball(int id){for(Ball b:balls)if(b.id==id)return b;return null;}
 public Ball white(){return ball(0);}
 public void reset(int m){
  mode=m;balls.clear();sunk.clear();groups=new int[]{0,0};score=new int[]{0,0};player=0;winner=-1;first=-1;turn=0;expected=1;moving=false;rail=false;scratch=false;ballInHand=false;breakShot=true;snookerPhase=0;snookerNext=2;clock=0;accumulator=lastImpact=lastRail=0;impacts=0;pockets=0;railHits=0;message="Break to start";
  balls.add(new Ball(0,350,376));
  if(m==8){int[] ids={1,10,2,11,8,3,4,12,5,13,14,6,15,7,9};int k=0;for(int row=0;row<5;row++)for(int j=0;j<=row;j++)balls.add(new Ball(ids[k++],850+row*21.1,376+(j-row/2.0)*24.4));}
  else if(m==9){int[] rows={1,2,3,2,1},ids={1,2,3,4,9,5,6,7,8};int k=0;for(int row=0;row<rows.length;row++)for(int j=0;j<rows[row];j++)balls.add(new Ball(ids[k++],850+row*21.2,376+(j-(rows[row]-1)/2.0)*24.4));}
  else{white().x=240;int k=10;for(int row=0;row<5;row++)for(int j=0;j<=row;j++)balls.add(new Ball(k++,880+row*21.2,376+(j-row/2.0)*24.4));for(int n=2;n<=7;n++){double[] p=spot(n);balls.add(new Ball(n,p[0],p[1]));}}
 }
 static double[] spot(int n){switch(n){case 2:return new double[]{330,480};case 3:return new double[]{330,272};case 4:return new double[]{330,376};case 5:return new double[]{640,376};case 6:return new double[]{848,376};default:return new double[]{1050,376};}}
 public int low(){int n=99;for(Ball b:balls)if(b.live&&b.id>0)n=Math.min(n,b.id);return n;}
 public int reds(){int n=0;for(Ball b:balls)if(b.live&&b.id>=10)n++;return n;}
 public int group(int id){return id>=1&&id<=7?1:id>=9&&id<=15?2:0;}
 public int remain(int g){int n=0;for(Ball b:balls)if(b.live&&group(b.id)==g)n++;return n;}
 public boolean legal(int id){if(mode==9)return id==low();if(mode==6)return snookerPhase==0?id>=10:snookerPhase==1?id>=2&&id<=7:id==snookerNext;int g=groups[player];return id>0&&(g==0?id!=8:remain(g)==0?id==8:group(id)==g);}
 public boolean place(double x,double y){if(moving||winner>=0||!ballInHand)return false;x=Math.max(L+RAD,Math.min(R-RAD,x));y=Math.max(T+RAD,Math.min(B-RAD,y));for(Ball b:balls)if(b.id!=0&&b.live&&Math.hypot(b.x-x,b.y-y)<RAD*2+1)return false;Ball w=white();w.x=x;w.y=y;w.live=true;w.vx=w.vy=w.rollX=w.rollY=w.side=0;return true;}
 public boolean shoot(double angle,double power,double sx,double sy){if(moving||winner>=0||!Double.isFinite(angle)||!Double.isFinite(power)||!Double.isFinite(sx)||!Double.isFinite(sy)||power<.008||!white().live)return false;
 power=clamp(power,0,1);double n=Math.hypot(sx,sy);if(n>1){sx/=n;sy/=n;}expected=mode==9?low():mode==6?(snookerPhase==0?10:snookerPhase==1?0:snookerNext):(groups[player]==0?0:remain(groups[player])==0?8:groups[player]);first=-1;sunk.clear();scratch=false;rail=false;spinX=sx;spinY=sy;Ball w=white();double speed=power*2050;w.vx=Math.cos(angle)*speed;w.vy=Math.sin(angle)*speed;w.rollX=w.vx*(-sy*1.8);w.rollY=w.vy*(-sy*1.8);w.side=sx*speed*.6;moving=true;ballInHand=false;turn++;clock=accumulator=lastImpact=lastRail=0;message="";return true;}
 static double clamp(double x,double a,double b){return Math.max(a,Math.min(b,x));}
 public void advance(double dt){if(!moving||!Double.isFinite(dt)||dt<=0)return;accumulator+=Math.min(dt,.12);while(accumulator+1e-10>=STEP&&moving){accumulator-=STEP;step(STEP);}if(!moving)accumulator=0;}
 public void step(double dt){if(!moving||dt<=0||!Double.isFinite(dt))return;dt=Math.min(dt,.05);for(Ball b:balls){b.prevX=b.x;b.prevY=b.y;}double max=0;for(Ball b:balls)if(b.live)max=Math.max(max,Math.hypot(b.vx,b.vy));int n=Math.max(1,Math.min(24,(int)Math.ceil(max*dt/(RAD*.30))));for(int i=0;i<n;i++)substep(dt/n);clock+=dt;boolean stopped=true;for(Ball b:balls)if(b.live&&(Math.hypot(b.vx,b.vy)>2||Math.hypot(b.rollX,b.rollY)>4)){stopped=false;break;}if(stopped||clock>45){for(Ball b:balls)b.vx=b.vy=b.rollX=b.rollY=b.side=0;moving=false;finish();}}
 void substep(double dt){
 for(Ball b:balls)if(b.live){b.x+=b.vx*dt;b.y+=b.vy*dt;b.rotation=(b.rotation+Math.hypot(b.vx,b.vy)*dt/RAD)%(2*Math.PI);boolean pot=false;for(int i=0;i<POCKETS.length;i++){double[] p=POCKETS[i];double mouth=(i==1||i==4?23:24)-Math.min(3,Math.hypot(b.vx,b.vy)/850);if(Math.hypot(b.x-p[0],b.y-p[1])<mouth){pot=true;break;}}if(pot){b.live=false;b.vx=b.vy=b.rollX=b.rollY=b.side=0;pockets++;if(b.id==0)scratch=true;else if(!sunk.contains(b.id))sunk.add(b.id);continue;}
 if(b.x<L+RAD){b.x=L+RAD;if(b.vx<0)bounce(b,1,0);}if(b.x>R-RAD){b.x=R-RAD;if(b.vx>0)bounce(b,-1,0);}if(b.y<T+RAD){b.y=T+RAD;if(b.vy<0)bounce(b,0,1);}if(b.y>B-RAD){b.y=B-RAD;if(b.vy>0)bounce(b,0,-1);}}
 for(int pass=0;pass<3;pass++)for(int i=0;i<balls.size();i++){Ball a=balls.get(i);if(!a.live)continue;for(int j=i+1;j<balls.size();j++){Ball b=balls.get(j);if(!b.live)continue;double dx=b.x-a.x,dy=b.y-a.y,d2=dx*dx+dy*dy;if(d2>=4*RAD*RAD)continue;double d=Math.sqrt(Math.max(d2,1e-12)),nx=d2<1e-12?1:dx/d,ny=d2<1e-12?0:dy/d;double overlap=(2*RAD-d+.001)*.5;a.x-=nx*overlap;a.y-=ny*overlap;b.x+=nx*overlap;b.y+=ny*overlap;double vn=(a.vx-b.vx)*nx+(a.vy-b.vy)*ny;if(vn<=0)continue;double impulse=vn*(1+RESTITUTION)*.5,tx=-ny,ty=nx;double tang=(a.vx-b.vx)*tx+(a.vy-b.vy)*ty+a.side+b.side,jt=clamp(tang*.12,-CONTACT_FRICTION*impulse,CONTACT_FRICTION*impulse);a.vx-=impulse*nx+jt*tx;a.vy-=impulse*ny+jt*ty;b.vx+=impulse*nx+jt*tx;b.vy+=impulse*ny+jt*ty;a.side-=jt*2.5;b.side-=jt*2.5;if(vn>25){impacts++;lastImpact=Math.max(lastImpact*.8,vn);}if(first<0&&(a.id==0||b.id==0))first=a.id==0?b.id:a.id;}}
 for(Ball b:balls)if(b.live){double sx=b.vx-b.rollX,sy=b.vy-b.rollY,slip=Math.hypot(sx,sy);if(slip>1){double dv=Math.min(SLIDE*G*SCALE*dt,slip/3.5),x=sx/slip*dv,y=sy/slip*dv;b.vx-=x;b.vy-=y;b.rollX+=2.5*x;b.rollY+=2.5*y;}else{double speed=Math.hypot(b.vx,b.vy),next=Math.max(0,speed-ROLL*G*SCALE*dt);if(speed>0){b.vx*=next/speed;b.vy*=next/speed;}b.rollX=b.vx;b.rollY=b.vy;}b.side*=Math.exp(-1.8*dt);if(Math.hypot(b.vx,b.vy)<1.2&&Math.hypot(b.rollX,b.rollY)<2)b.vx=b.vy=b.rollX=b.rollY=0;}}
 void bounce(Ball b,double nx,double ny){double vn=b.vx*nx+b.vy*ny,tx=-ny,ty=nx,normal=-(1+CUSHION)*vn,vt=b.vx*tx+b.vy*ty,tang=clamp(-(vt+b.side)*.12,-.20*normal,.20*normal);b.vx+=normal*nx+tang*tx;b.vy+=normal*ny+tang*ty;b.side+=tang*2.5;b.rollX=b.vx*.75;b.rollY=b.vy*.75;rail=true;railHits++;lastRail=Math.max(lastRail*.8,Math.abs(vn));}
 boolean firstLegal(){if(first<0)return false;if(mode==9)return first==expected;if(mode==6)return expected==10?first>=10:expected==0?first>=2&&first<=7:first==expected;return expected==0?first!=8:expected==8?first==8:group(first)==expected;}
 void respot(int id){Ball b=ball(id);double[] p=spot(id);if(mode==9)p=new double[]{850,376};b.live=true;b.vx=b.vy=b.rollX=b.rollY=b.side=0;for(int i=0;i<80;i++){double x=p[0]-i*25; if(x<L+RAD)x=p[0]+(i-40)*25; if(x<L+RAD||x>R-RAD)continue;boolean free=true;for(Ball q:balls)if(q!=b&&q.live&&Math.hypot(q.x-x,q.y-p[1])<2*RAD+1){free=false;break;}if(free){b.x=x;b.y=p[1];return;}}b.x=p[0];b.y=p[1];}
 void restoreWhite(){Ball w=white();w.live=true;w.vx=w.vy=w.rollX=w.rollY=w.side=0;ballInHand=true;for(int i=0;i<24;i++)if(place(350+i*26,376))return;place(220,260);}
 void switchTurn(){player=1-player;}
 public void timeout(){if(!moving&&winner<0){switchTurn();restoreWhite();message="Time out • ball in hand";}}
 public void finish(){
  boolean foul=scratch||!firstLegal()||(!rail&&sunk.isEmpty());
  if(mode==8){if(sunk.contains(8)){if(breakShot){respot(8);sunk.remove(Integer.valueOf(8));}else{winner=(!foul&&expected==8)?player:1-player;message="Match complete";return;}}if(!foul&&groups[player]==0&&!breakShot){for(int n:sunk)if(group(n)!=0){groups[player]=group(n);groups[1-player]=3-group(n);break;}}boolean keep=false;for(int n:sunk)if(group(n)!=0&&(groups[player]==0||group(n)==groups[player]))keep=true;if(foul){switchTurn();restoreWhite();message="Foul • ball in hand";}else if(!keep){switchTurn();message="Next turn";}else message="Nice shot";}
  else if(mode==9){if(sunk.contains(9)){if(!foul){winner=player;message="Nine ball wins";return;}respot(9);}if(foul){switchTurn();restoreWhite();message="Foul • ball in hand";}else if(sunk.isEmpty()){switchTurn();message="Next turn";}else message="Nice shot";}
  else{int points=0;for(int n:sunk){boolean ok=expected==10?n>=10:expected==0?n>=2&&n<=7:n==expected;if(!ok)foul=true;else points+=n>=10?1:n;}if(expected==0&&sunk.size()>1)foul=true;for(int n:sunk)if(n>=2&&n<=7&&(snookerPhase<2||foul))respot(n);if(foul){score[1-player]+=Math.max(4,first>=10?1:first);switchTurn();if(scratch)restoreWhite();snookerPhase=reds()>0?0:2;message="Foul";}else if(points>0){score[player]+=points;if(snookerPhase==0)snookerPhase=1;else if(snookerPhase==1)snookerPhase=reds()>0?0:2;else snookerNext++;message="Break +"+points;}else{switchTurn();snookerPhase=reds()>0?0:2;message="Next turn";}if(snookerNext>7){winner=score[0]>=score[1]?0:1;message="Frame complete";}}
  breakShot=false;
 }
 public double[] cpu(int difficulty){Ball w=white();double best=-1e30,angle=0,power=.55;for(Ball b:balls){if(!b.live||!legal(b.id))continue;for(double[] p:POCKETS){double dx=p[0]-b.x,dy=p[1]-b.y,d=Math.hypot(dx,dy);if(d<1)continue;double gx=b.x-2*RAD*dx/d,gy=b.y-2*RAD*dy/d;if(gx<L+RAD||gx>R-RAD||gy<T+RAD||gy>B-RAD)continue;double ax=gx-w.x,ay=gy-w.y,ad=Math.hypot(ax,ay);if(ad<1)continue;double dot=(ax*dx+ay*dy)/(ad*d);if(dot<.28)continue;double rank=dot*700-ad*.40-d*.25;if(difficulty>=2){double nextX=b.x+(p[0]-b.x)*.2,nextY=b.y+(p[1]-b.y)*.2;double nearest=1000;for(Ball q:balls)if(q.live&&q.id!=b.id&&legal(q.id))nearest=Math.min(nearest,Math.hypot(q.x-nextX,q.y-nextY));rank-=nearest*.1;}if(blocked(w.x,w.y,gx,gy,0,b.id)||blocked(b.x,b.y,p[0],p[1],b.id,0))rank-=1500;if(rank>best){best=rank;angle=Math.atan2(ay,ax);power=Math.max(.26,Math.min(.91,(ad+d)/1300+.22));}}}if(best<-800){double dist=1e30;for(Ball b:balls)if(b.live&&legal(b.id)){double d=Math.hypot(b.x-w.x,b.y-w.y);if(d<dist){dist=d;angle=Math.atan2(b.y-w.y,b.x-w.x);power=.58;}}}double error=difficulty==0?.21:difficulty==1?.075:difficulty==2?.018:.006;double variance=difficulty==0?.16:difficulty==1?.065:difficulty==2?.015:.006;return new double[]{angle+(rng.nextDouble()-.5)*error,Math.max(.12,Math.min(1,power+(rng.nextDouble()-.5)*variance))};}
 boolean blocked(double x,double y,double xx,double yy,int except1,int except2){double dx=xx-x,dy=yy-y,den=dx*dx+dy*dy;if(den<1)return false;for(Ball b:balls)if(b.live&&b.id!=except1&&b.id!=except2){double t=((b.x-x)*dx+(b.y-y)*dy)/den;if(t>.01&&t<.99&&Math.hypot(b.x-x-t*dx,b.y-y-t*dy)<RAD*2.05)return true;}return false;}
}
