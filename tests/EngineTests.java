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
 // Targeted edge cases beyond the 100 scenario stress run.
 Engine railTest=new Engine();railTest.reset(8);for(Engine.Ball q:railTest.balls)if(q.id!=0)q.live=false;railTest.white().x=Engine.R-Engine.RAD-1;railTest.white().y=376;railTest.shoot(0,.7,0,0);railTest.advance(.03);check(railTest.white().vx<0,"cushion rebound");
 Engine collision=new Engine();collision.reset(8);for(Engine.Ball q:collision.balls)if(q.id>1)q.live=false;collision.white().x=600;collision.white().y=376;collision.ball(1).x=630;collision.ball(1).y=376;collision.shoot(0,1,0,0);collision.advance(.04);check(collision.first==1&&collision.ball(1).vx>0,"high speed collision");
 Engine follow=new Engine(),draw=new Engine();for(Engine q:new Engine[]{follow,draw}){q.reset(8);for(Engine.Ball ball:q.balls)if(ball.id>1)ball.live=false;q.white().x=600;q.white().y=376;q.ball(1).x=650;q.ball(1).y=376;}follow.shoot(0,.45,0,-.9);draw.shoot(0,.45,0,.9);for(int k=0;k<90;k++){follow.advance(Engine.STEP);draw.advance(Engine.STEP);}check(follow.white().x>draw.white().x+10,"follow versus draw");
 e.reset(8);e.shoot(0,.6,0,0);e.first=1;e.rail=true;e.ball(8).live=false;e.sunk.add(8);e.finish();check(e.winner<0&&e.ball(8).live,"eight on break respotted");
 e.reset(10);check(e.balls.size()==11&&e.low()==1,"ten rack");e.reset(3);check(e.balls.size()==3,"carom rack");e.caromContacts=7;e.finish();check(e.score[0]==1,"three cushion scoring");e.reset(8);Coach.Plan plan=Coach.plan(e);check(plan==null||Double.isFinite(plan.angle),"coach bounded");
 e.reset(8);e.advancedStroke=true;e.elevation=.4;e.shoot(0,.7,0,0);e.advance(.05);check(e.white().z>0,"jump elevation");
 for(int n=0;n<800;n++){e.reset(n%3==0?10:n%3==1?8:9);double theta=(n%31)*.20;check(e.shoot(theta,.02+(n%97)/100.0,(n%5-2)*.25,(n%7-3)*.2),"finite sweep "+n);for(int j=0;j<12;j++)e.advance(Engine.STEP);for(Engine.Ball ball:e.balls)if(!Double.isFinite(ball.x+ball.y+ball.vx+ball.vy))throw new AssertionError("invalid sweep");}
 System.out.println("ENGINE_TESTS_PASSED="+count);}
}
