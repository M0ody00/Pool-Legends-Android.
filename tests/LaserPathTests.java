package com.ahmednasr.velvetcuetour;
public final class LaserPathTests {
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
 public static void main(String[] args){
 Engine e=new Engine();e.reset(8);for(Engine.Ball b:e.balls)if(b.id!=0)b.live=false;
 Engine.Ball b=e.ball(1);b.live=true;b.x=600;b.y=376;
 LaserPath.Segment[] a=LaserPath.trace(e,350,376,1,0);
 check(a[0].ball==1&&Math.abs(a[0].endX()-576)<1e-6&&a[1]==null,"direct contact");
 b.x=450;b.y=550;a=LaserPath.trace(e,350,376,0,-1);check(a[0].wallY&&a[1]!=null&&a[1].dy>0,"reflection");
 b.live=false;a=LaserPath.trace(e,640,376,0,-1);check(a[0].ball==-2&&a[1]==null,"pocket ends ray");
 b.live=true;b.x=350;b.y=500;a=LaserPath.trace(e,350,376,0,-1);check(a[1]!=null&&a[1].ball==1&&a[2]==null,"reflected contact");
 check(LaserPath.COLOR==0xffff3038,"red");
 for(int i=0;i<360;i++){double angle=Math.toRadians(i);for(LaserPath.Segment s:LaserPath.trace(e,350,376,Math.cos(angle),Math.sin(angle)))if(s!=null)check(Double.isFinite(s.length)&&s.length>=0&&s.endX()>=Engine.L-1e-3&&s.endX()<=Engine.R+1e-3&&s.endY()>=Engine.T-1e-3&&s.endY()<=Engine.B+1e-3,"bounded ray "+i);}
 System.out.println("LASER_PATH_TESTS_PASSED");
 }
}
