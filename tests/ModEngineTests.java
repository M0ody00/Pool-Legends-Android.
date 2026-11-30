package com.ahmednasr.velvetcuetour;
public final class ModEngineTests {
 static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
 static void run(Engine e){for(int i=0;i<12000&&e.moving;i++)e.step(Engine.STEP);check(!e.moving,"shot never finished");}
 public static void main(String[] args){int checks=0;Engine e=new Engine();e.reset(8);e.mod=ModRules.of(2);check(e.shoot(0,.55,0,0),"clear shoot");run(e);check(e.remain(1)+e.remain(2)==0&&e.ball(8).live&&e.winner<0,"clear leaves black");checks++;
 e.reset(8);check(e.mod==null&&!e.arcadeClear&&e.modPots==0,"classic reset");checks++;
 e.mod=ModRules.of(6);e.shoot(0,.5,0,0);check(Math.abs(e.white().vx-1025*1.65)<1e-6,"break speed");checks++;
 e.reset(8);e.mod=ModRules.of(4);e.shoot(0,.5,.5,0);check(Math.abs(e.white().side-615)<1e-6,"spin");checks++;
 e.reset(8);e.mod=ModRules.of(0);Engine.Ball b=e.ball(1);b.x=640;b.y=190;b.vy=0;e.substep(Engine.STEP);check(!b.live,"wide mouth");checks++;
 e.reset(8);e.mod=ModRules.of(3);b=e.ball(1);b.x=640;b.y=220;b.vy=b.rollY=-20;e.substep(Engine.STEP);check(b.vy<-20,"magnet");checks++;
 e.reset(8);e.mod=ModRules.of(5);e.scratch=true;e.white().live=false;e.first=1;e.expected=0;e.rail=true;e.sunk.add(1);e.ball(1).live=false;e.finish();check(e.mercyUsed[0]&&e.white().live&&e.player==0,"mercy");checks++;
 e.reset(8);e.mod=ModRules.of(16);e.modTarget=1;e.modPots=1;e.finish();check(e.winner==0,"target");checks++;
 e.reset(8);e.mod=ModRules.of(14);e.turn=2;e.modPots=2;e.finish();check(e.winner==1,"two-shot limit");checks++;
 e.reset(8);e.mod=ModRules.of(15);e.modPocket=1;b=e.ball(1);b.x=640;b.y=170;e.substep(Engine.STEP);check(e.modPots==1,"marked pocket");checks++;
 for(int i=0;i<ModRules.NAMES.length;i++){e.reset(8);e.mod=ModRules.of(i);check(e.shoot(0,.2,0,0),"preset shot "+i);for(int j=0;j<120;j++)e.step(Engine.STEP);for(Engine.Ball ball:e.balls)check(Double.isFinite(ball.x)&&Double.isFinite(ball.y)&&Double.isFinite(ball.vx),"finite "+i);checks++;}
 System.out.println("MOD_ENGINE_TESTS_PASSED="+checks);}
}
