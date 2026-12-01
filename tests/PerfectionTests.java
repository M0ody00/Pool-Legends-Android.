package com.ahmednasr.velvetcuetour;
public final class PerfectionTests {
 static int checks;static void check(boolean v,String msg){if(!v)throw new AssertionError(msg);checks++;}
 public static void main(String[] args){
 Engine e=new Engine();e.reset(8);double[][] jaws=e.jaws();check(jaws.length==12,"12 curved noses");
 Engine.Ball w=e.white();double[] j=jaws[2];w.x=j[0]+7;w.y=j[1]+17;w.vx=-100;w.vy=-250;PocketGeometry.resolve(e,w,jaws);check(w.vy>0&&w.vx>0,"curved normal reflection");
 e.mod=ModRules.of(0);check(e.jaws()[0][0]>jaws[0][0],"wide pocket geometry");
 e.reset(3);check(e.jaws().length==0,"carom no jaws");
 e.reset(8);e.player=1;e.breakShot=false;for(Engine.Ball q:e.balls)if(q.id>2)q.live=false;Engine snapshot=CpuPlanner.copy(e);double[] plan=CpuPlanner.plan(snapshot,3,1);check(Double.isFinite(plan[0])&&plan[1]>=.12&&plan[1]<=1,"AI plan");check(e.turn==0&&e.player==1&&!e.moving&&e.ball(1).live,"AI leaves live game intact");
 MatchClock clock=new MatchClock();check(clock.sample(1000)==0,"clock init");check(Math.abs(clock.sample(1020)-.02)<1e-9,"elapsed");clock.reset();check(clock.sample(9999)==0,"pause reset");
 MatchReplay replay=new MatchReplay();float[] f={1,2,1,0};for(int i=0;i<MatchReplay.MAX_FRAMES;i++)replay.add(f);check(replay.complete(),"bounded recording");replay.add(f);check(!replay.complete()&&replay.frames.size()==MatchReplay.MAX_FRAMES,"truncated recording");replay.clear();check(replay.complete()&&replay.frames.isEmpty(),"reset");
 for(int mod=0;mod<ModRules.NAMES.length;mod++){e.reset(8);e.mod=ModRules.of(mod);for(int n=0;n<3&&e.winner<0;n++){check(e.shoot(.03+n*.4,.62,.2,.2),"valid shot");for(int k=0;k<12000&&e.moving;k++)e.step(Engine.STEP);check(!e.moving,"shot terminates");for(Engine.Ball q:e.balls)if(q.live)check(Double.isFinite(q.x+q.y+q.vx+q.vy)&&q.x>=Engine.L-1&&q.x<=Engine.R+1&&q.y>=Engine.T-1&&q.y<=Engine.B+1,"finite bounded table");}}
 System.out.println("PERFECTION_TESTS_PASSED="+checks);
 }
}
