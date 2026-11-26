package com.ahmednasr.velvetcuetour;
/** V4.2 offline challenge presets, extracted from TourView.startTrick/startWorld.
 * Pure Java, shared by JNI bridge and host tests; Engine remains immutable.
 */
public final class ClassicModeRules {
 public static final int NORMAL=0,CAREER=1,TRICK=2,QUICK=3,NO_GUIDE=4,LUCKY=5,WORLD=6,DAILY=7,ACADEMY=8;
 private static final double[][] TRICKS={{640,460,640,280},{350,500,850,300},{180,538,950,245},{400,470,870,210},{250,220,1000,480}};
 private ClassicModeRules(){}
 public static int level(int kind,int level){return Math.max(0,Math.min(kind==TRICK?4:kind==ACADEMY?5:6,level));}
 public static void setup(Engine e,int kind,int level,long day){
  level=level(kind,level);
  if(kind==TRICK||kind==LUCKY||kind==DAILY||kind==ACADEMY){
   e.reset(8);for(Engine.Ball b:e.balls)if(b.id>(kind==ACADEMY?2:1))b.live=false;
   Engine.Ball w=e.white(),b=e.ball(1);
   if(kind==TRICK){double[] a=TRICKS[level];w.x=a[0];w.y=a[1];b.x=a[2];b.y=a[3];}
   else if(kind==ACADEMY){w.x=350;w.y=376;b.x=740;b.y=level>=3?250+level*40:376;Engine.Ball q=e.ball(2);q.x=880;q.y=470;}
   else{double offset=kind==DAILY?Math.floorMod(day,5)*44:0;w.x=640-offset;w.y=470;b.x=640+offset;b.y=280;}
   for(Engine.Ball q:e.balls){q.prevX=q.x;q.prevY=q.y;}
  }
 }
 public static float initialAngle(Engine e,int kind){
  if(kind!=TRICK&&kind!=LUCKY&&kind!=DAILY&&kind!=ACADEMY)return 0;
  Engine.Ball w=e.white(),b=e.ball(1);return (float)Math.atan2(b.y-w.y,b.x-w.x);
 }
 public static float initialSpin(int kind,int level){return kind==ACADEMY?(level==1?-.7f:level==2?.7f:0):0;}
 public static void afterShot(Engine e,int kind){
  if(kind==TRICK&&e.turn>=1)e.winner=e.ball(1)!=null&&!e.ball(1).live?0:1;
  else if((kind==LUCKY||kind==DAILY)&&e.turn>=1)e.winner=e.ball(1).live||e.scratch?1:0;
  else if(kind==QUICK)e.winner=-1;
 }
 public static int reward(int kind,int opponent,int winner,int pots,boolean dailyClaimed){
  if(opponent==1)return winner==0?(kind==WORLD?250:100):10;
  if(kind==QUICK)return pots*10;
  if(kind==LUCKY&&winner==0)return 75;
  if(kind==DAILY&&winner==0&&!dailyClaimed)return 150;
  return 0;
 }
 public static int progress(int current,int level,int count,boolean won){return won?Math.min(count,Math.max(current,level+1)):current;}
}
