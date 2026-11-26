package com.ahmednasr.velvetcuetour;
public final class EngineTests {
 static int count;static void check(boolean v,String msg){if(!v)throw new AssertionError(msg);count++;}
 public static void main(String[] args){Engine e=new Engine();e.reset(8);check(e.balls.size()==16,"8 rack");e.reset(9);check(e.balls.size()==10&&e.low()==1,"9 rack");e.reset(6);check(e.balls.size()==22&&e.reds()==15,"snooker rack");
 e.reset(8);Engine.Ball w=e.white(),b=e.ball(1);w.x=500;w.y=350;b.x=525;b.y=350;w.vx=400;e.moving=true;e.step(.004);check(b.vx>300&&e.first==1,"collision");
 e.reset(9);b=e.ball(1);b.x=Engine.L+1;b.y=Engine.T+1;e.moving=true;e.step(.004);check(!b.live&&e.sunk.contains(1),"pocket");
 e.reset(9);e.shoot(0,.5,0,0);e.first=2;check(!e.firstLegal(),"9 first contact");e.reset(8);e.shoot(0,.6,0,0);for(int i=0;i<12000&&e.moving;i++)e.step(1.0/240);check(!e.moving,"finite break");check(e.turn==1,"shot counted");
 e.reset(8);e.groups[0]=1;for(Engine.Ball q:e.balls)if(e.group(q.id)==1)q.live=false;check(e.legal(8),"black legal");
 e.reset(9);e.shoot(0,.5,0,0);e.first=1;e.sunk.add(9);e.finish();check(e.winner==0,"legal nine");
 e.reset(9);e.shoot(0,.5,0,0);e.first=3;e.sunk.add(9);e.ball(9).live=false;e.finish();check(e.winner<0&&e.ball(9).live&&e.ballInHand,"illegal nine respot");
 e.reset(8);double[] a=e.cpu(2);check(Double.isFinite(a[0])&&a[1]>.1,"CPU");e.reset(8);e.ballInHand=true;check(!e.place(e.ball(1).x,e.ball(1).y),"placement overlap");check(e.place(250,250),"placement free");
 e.reset(8);e.timeout();check(e.player==1&&e.ballInHand&&e.white().live,"timeout switches turn and grants ball in hand");e.shoot(0,.5,0,0);int player=e.player;e.timeout();check(e.player==player&&e.moving,"timeout ignored during motion");e.reset(8);double[] easy=e.cpu(0),hard=e.cpu(2);check(Double.isFinite(easy[0])&&Double.isFinite(hard[0])&&hard[1]>=.12&&hard[1]<=1,"AI difficulty range");
 // Physics calibration: 100 deterministic shots across spin and power ranges.
 for(int i=0;i<100;i++){e.reset(8);double p=.08+(i%10)*.10;check(e.shoot((i%7-3)*.23,p,(i%5-2)*.3,(i%3-1)*.7),"valid shot "+i);for(int k=0;k<1200&&e.moving;k++){e.advance(1.0/120);for(Engine.Ball q:e.balls)if(q.live&&!Double.isFinite(q.x+q.y+q.vx+q.vy+q.rollX+q.rollY))throw new AssertionError("nonfinite state "+i);}check(e.white()!=null,"white retained");}
 e.reset(8);check(!e.shoot(Double.NaN,.5,0,0),"reject NaN");check(!e.shoot(0,0,0,0),"reject zero");e.reset(8);e.shoot(0,.01,0,0);check(Math.hypot(e.white().vx,e.white().vy)<30,"soft shot");Engine a1=new Engine(),a2=new Engine();a1.reset(8);a2.reset(8);a1.shoot(.04,.7,.2,-.3);a2.shoot(.04,.7,.2,-.3);for(int k=0;k<120;k++)a1.advance(1.0/60);for(int k=0;k<240;k++)a2.advance(1.0/120);for(Engine.Ball q:a1.balls){Engine.Ball r=a2.ball(q.id);check(Math.hypot(q.x-r.x,q.y-r.y)<1e-6,"fixed step deterministic "+q.id);}
 System.out.println("ENGINE_TESTS_PASSED="+count);}
}
