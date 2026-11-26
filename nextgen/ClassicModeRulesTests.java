package com.ahmednasr.velvetcuetour;
public final class ClassicModeRulesTests {
 private static void ok(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  Engine e=new Engine();e.reset(8);
  for(int i=0;i<5;i++){ClassicModeRules.setup(e,2,i,0);ok(e.white().live&&e.ball(1).live&&!e.ball(2).live&&!e.openingPlacement());ok(Float.isFinite(ClassicModeRules.initialAngle(e,2)));ok(e.white().x==e.white().prevX);e.turn=1;ClassicModeRules.afterShot(e,2);ok(e.winner==1);e.ball(1).live=false;ClassicModeRules.afterShot(e,2);ok(e.winner==0);}
  for(int i=0;i<6;i++){ClassicModeRules.setup(e,8,i,0);ok(e.ball(2).live&&!e.ball(3).live);ok(ClassicModeRules.initialSpin(8,i)==(i==1?-.7f:i==2?.7f:0));}
  ClassicModeRules.setup(e,7,0,4);ok(e.white().x==464&&e.ball(1).x==816);e.turn=1;e.ball(1).live=false;e.scratch=true;ClassicModeRules.afterShot(e,7);ok(e.winner==1);e.scratch=false;ClassicModeRules.afterShot(e,7);ok(e.winner==0);
  ok(ClassicModeRules.reward(6,1,0,0,false)==250);ok(ClassicModeRules.reward(1,1,0,0,false)==100);ok(ClassicModeRules.reward(0,1,1,0,false)==10);ok(ClassicModeRules.reward(3,0,0,7,false)==70);ok(ClassicModeRules.reward(5,0,0,0,false)==75);ok(ClassicModeRules.reward(7,0,0,0,false)==150);ok(ClassicModeRules.reward(7,0,0,0,true)==0);ok(ClassicModeRules.progress(2,3,7,true)==4);ok(ClassicModeRules.progress(7,6,7,true)==7);ok(ClassicModeRules.progress(2,3,7,false)==2);
  e.winner=1;ClassicModeRules.afterShot(e,3);ok(e.winner==-1);
  System.out.println("CLASSIC_MODE_RULES_TESTS_PASSED");
 }
}
