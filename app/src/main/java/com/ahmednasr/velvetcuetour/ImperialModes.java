package com.ahmednasr.velvetcuetour;
import java.util.Random;
/** Local-only content generation; no timers, accounts, network, or paid unlocks. */
final class ImperialModes {
 static final String[] PERSONAS={"BALANCED","TACTICAL","AGGRESSIVE","PRECISE","MASTER"};
 static final String[] THEMES={"ORIGINAL","CLASSIC","ROYAL","MODERN","DARK PRO","NEON ELITE"};
 static final int[] CLOTH={0,0xff386f35,0xff812439,0xff246783,0xff292d38,0xff632e92};
 static final String[] TRICKS={"Straight pot","Cut shot","Long pot","Rail angle","Precision","Bank practice","Combo shot","Thin cut","Long diagonal","Double angle","Draw practice","Position play"};
 static final int EMPIRE_STAGES=21,SEASON_ROUNDS=12;
 static int venue(int stage){return Math.floorMod(stage,7);}
 static int difficulty(int stage){return Math.min(3,1+Math.max(0,stage)/7);}
 static int persona(int stage){return Math.floorMod(stage,PERSONAS.length);}
 static double[] layout(int challenge,long seed){
  double[][] p={{640,460,640,280},{350,500,850,300},{180,538,950,245},{400,470,870,210},{250,220,1000,480},{350,410,850,520},{350,376,710,376},{280,510,950,260},{160,550,1100,200},{400,210,925,470},{350,376,760,376},{350,480,800,280}};
  if(challenge>=0&&challenge<p.length)return p[challenge].clone();
  Random r=new Random(seed);return new double[]{200+r.nextInt(300),220+r.nextInt(300),700+r.nextInt(350),205+r.nextInt(330)};
 }
 static double[] cpuShot(double[] base,int persona,boolean breaking){
  double power=base[1];if(persona==1)power*=.84;else if(persona==2)power*=1.13;else if(persona==3)power*=.96;else if(persona==4)power*=1.04;
  return new double[]{base[0],Math.max(.12,Math.min(1,breaking?Math.max(.75,power):power))};
 }
 static int stars(int shots,boolean won){return !won?0:shots<=1?3:shots<=2?2:1;}
 static int cupPoints(boolean won){return won?3:0;}
 public static void main(String[] args){int checks=0;for(int i=0;i<EMPIRE_STAGES;i++){if(venue(i)<0||venue(i)>6||difficulty(i)<1||difficulty(i)>3||persona(i)<0||persona(i)>=PERSONAS.length)throw new AssertionError("career");checks++;}for(int i=-1;i<TRICKS.length;i++)for(int k=0;k<128;k++){double[] p=layout(i,k);if(p[0]<128||p[0]>1152||p[2]<128||p[2]>1152||p[1]<174||p[1]>578||p[3]<174||p[3]>578||Math.hypot(p[0]-p[2],p[1]-p[3])<25)throw new AssertionError("layout");checks++;}for(int i=0;i<5;i++){double[] v=cpuShot(new double[]{.2,.9},i,false);if(v[1]<.12||v[1]>1||v[0]!=.2)throw new AssertionError("cpu");checks++;}if(stars(1,true)!=3||stars(2,true)!=2||stars(3,true)!=1||stars(1,false)!=0)throw new AssertionError("stars");System.out.println("IMPERIAL_MODES_TESTS_PASSED="+(checks+1));}
}
