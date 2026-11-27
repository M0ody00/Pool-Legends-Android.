package com.ahmednasr.velvetcuetour;
import android.graphics.*;
/** Original offline table skins; deliberately separate from imported art. */
final class MagicWorlds {
 static final String[] NAMES={"Pharaoh","Cyber","Royal","Galaxy","Classic","Dragon"};
 static final int[] FELT={0xff92712b,0xff19545e,0xff3d293f,0xff28356c,0xff315e34,0xff702b28};
 static final int[] RAIL={0xff8e5c20,0xff16354e,0xff2b1d27,0xff252142,0xff68452e,0xff3e1e24};
 static final int[] ACCENT={0xffe8bf65,0xff51e1ec,0xffe8b86c,0xffa99bf4,0xffcfac7a,0xffef8053};
 static boolean valid(int i){return i>=0&&i<NAMES.length;}
 static int shade(int col,float f){return Color.rgb((int)Math.min(255,Color.red(col)*f),(int)Math.min(255,Color.green(col)*f),(int)Math.min(255,Color.blue(col)*f));}
 static void background(Canvas c,Paint p,int id,float width){
  p.setStyle(Paint.Style.FILL);p.setColor(Color.WHITE);p.setShader(new RadialGradient(width*.5f,360,Math.max(width,720)*.65f,new int[]{shade(RAIL[id],.8f),0xff0a101a},null,Shader.TileMode.CLAMP));c.drawRect(0,0,width,720,p);p.setShader(null);
 }
 static void table(Canvas c,Paint p,int id,int customFelt,boolean marks){
  background(c,p,id,1280);
  int rail=RAIL[id],accent=ACCENT[id],felt=customFelt==0?FELT[id]:customFelt;
  p.setColor(0x99000000);c.drawRoundRect(new RectF(48,125,1232,645),31,31,p);
  p.setShader(new LinearGradient(0,115,0,625,new int[]{shade(rail,1.5f),rail,shade(rail,.55f)},null,Shader.TileMode.CLAMP));
  c.drawRoundRect(new RectF(62,115,1218,622),24,24,p);p.setShader(null);
  p.setColor(accent);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);c.drawRoundRect(new RectF(71,123,1209,614),18,18,p);p.setStyle(Paint.Style.FILL);
  p.setShader(new RadialGradient(640,376,650,new int[]{shade(felt,1.15f),felt,shade(felt,.70f)},null,Shader.TileMode.CLAMP));
  c.drawRect(105,150,1175,602,p);p.setShader(null);
  p.setColor(shade(felt,.55f));
  c.drawRect(107,150,1173,162,p);c.drawRect(107,590,1173,602,p);c.drawRect(105,162,116,590,p);c.drawRect(1164,162,1175,590,p);
  p.setColor(accent);for(int k=1;k<=7;k++){if(k==4)continue;float x=116+k*131;diamond(c,p,x,134);diamond(c,p,x,606);}
  for(int k=1;k<=3;k++){float y=162+k*107;diamond(c,p,86,y);diamond(c,p,1194,y);}
  for(int k=0;k<Engine.POCKETS.length;k++){float x=(float)Engine.POCKETS[k][0],y=(float)Engine.POCKETS[k][1];float r=k==1||k==4?24:28;p.setColor(shade(rail,.45f));c.drawCircle(x,y,r+4,p);p.setColor(0xff07090e);c.drawCircle(x,y,r,p);p.setColor(accent);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.2f);c.drawArc(x-r,y-r,x+r,y+r,200,130,false,p);p.setStyle(Paint.Style.FILL);}
  if(marks){p.setColor(0x40ffffff);p.setStrokeWidth(1);c.drawLine(350,174,350,578,p);c.drawCircle(850,376,2,p);}
 }
 static void diamond(Canvas c,Paint p,float x,float y){Path d=new Path();d.moveTo(x,y-5);d.lineTo(x+4,y);d.lineTo(x,y+5);d.lineTo(x-4,y);d.close();c.drawPath(d,p);}
}
