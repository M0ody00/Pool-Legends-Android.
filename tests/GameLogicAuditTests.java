package com.ahmednasr.velvetcuetour;
public final class GameLogicAuditTests {
 static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
 public static void main(String[] a){
 Engine e=new Engine();e.reset(8);e.mod=ModRules.of(13);e.modPots=4;e.modDeadlinePassed=true;Engine.Ball b=e.ball(1);b.x=640;b.y=170;e.substep(Engine.STEP);check(!b.live&&e.modPots==4,"late pot not scored");e.finish();check(e.winner==1,"deadline failure");
 e.reset(8);e.mod=ModRules.of(13);e.modPots=5;e.modDeadlinePassed=true;e.finish();check(e.winner==0,"goal before deadline");e.clothPreset=2;e.spinX=.8;e.spinY=.7;e.reset(8);check(e.mod==null&&!e.modDeadlinePassed&&e.clothPreset==0&&e.spinX==0&&e.spinY==0,"reset isolation");
 e.white().z=10;e.white().vz=300;e.ballInHand=true;check(e.place(350,376),"white placement");check(e.white().z==0&&e.white().vz==0,"grounded white");
 for(int i=0;i<ModRules.NAMES.length;i++){e.reset(8);e.mod=ModRules.of(i);check(e.shoot(.03,.75,.2,.3),"start mod "+i);for(int j=0;j<12000&&e.moving;j++)e.step(Engine.STEP);check(!e.moving,"bounded shot "+i);for(Engine.Ball ball:e.balls)check(Double.isFinite(ball.x)&&Double.isFinite(ball.y)&&Double.isFinite(ball.z)&&ball.z==0,"finite grounded "+i);}
 System.out.println("GAME_LOGIC_AUDIT_TESTS_PASSED");
 }
}
