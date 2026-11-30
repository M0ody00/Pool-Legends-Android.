package com.ahmednasr.velvetcuetour;
import android.graphics.*;
/** Independently drawn equipment; texture generated once and cached by the catalog. */
final class EquipmentArt {
 static Bitmap cue(int i){Bitmap b=Bitmap.createBitmap(96,1024,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);Paint p=new Paint(3);int family=i/4,variant=i%4,hue=EquipmentSpec.HUES[family];int metal=family==1||family==2?0xffc0d4e7:0xffe4bd72;
 Path shape=new Path();shape.moveTo(42,10);shape.lineTo(54,10);shape.lineTo(62,1008);shape.quadTo(48,1020,34,1008);shape.close();c.save();c.clipPath(shape);
 p.setShader(new LinearGradient(34,0,62,0,new int[]{0xff4f2c17,0xfff5d69b,0xffb58042,0xff442819},null,Shader.TileMode.CLAMP));c.drawRect(0,0,96,1024,p);p.setShader(null);p.setColor(0xff719da4);c.drawRect(40,10,56,22,p);p.setColor(0xfff7ead7);c.drawRect(39,22,57,35,p);
 p.setShader(new LinearGradient(34,0,62,0,new int[]{0xff161219,hue,0xffefdfb6,hue,0xff121015},null,Shader.TileMode.CLAMP));c.drawRect(0,490,96,1007,p);p.setShader(null);
 p.setColor(0xff242027);c.drawRect(0,680,96,856,p);for(int y=681;y<856;y+=7){p.setColor((y%2==0)?0xff514c4e:0xff38343a);c.drawLine(34,y,62,y+9,p);}
 p.setColor(metal);for(int y:new int[]{486,510,674,858,992})c.drawRect(0,y,96,y+5+variant,p);
 for(int j=0;j<3+variant;j++){float y=538+j*25;p.setColor(metal);Path jewel=new Path();jewel.moveTo(48,y-13);jewel.lineTo(56,y);jewel.lineTo(48,y+13);jewel.lineTo(40,y);jewel.close();c.drawPath(jewel,p);p.setColor(hue);c.drawCircle(48,y,3,p);}
 for(int j=0;j<2+variant;j++){float y=884+j*18;p.setColor(metal);c.drawOval(41,y,55,y+10,p);}p.setColor(0xff15131a);c.drawRect(0,1005,96,1020,p);c.restore();p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.4f);p.setColor(0xff695135);c.drawPath(shape,p);return b;}
 static Bitmap grain(){Bitmap b=Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888);int[] px=new int[96*96];java.util.Random r=new java.util.Random(86742);for(int i=0;i<px.length;i++){int a=3+r.nextInt(13);px[i]=(a<<24)|(r.nextBoolean()?0xffffff:0);}b.setPixels(px,0,96,0,0,96,96);return b;}
}
