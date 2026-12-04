package com.ahmednasr.velvetcuetour;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
/** Hand-to-hand juggling mascot; real loading gated by a ten-second intro. */
final class PoolSplash extends View {
 private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); private final ImperialArt art=new ImperialArt();
 private final Path path=new Path(),letterPath=new Path();
 private final long start=SystemClock.uptimeMillis();
 private final Typeface heavy=Typeface.create("sans-serif-black",Typeface.BOLD),serif=Typeface.create("serif",Typeface.BOLD);
 private final Shader background=new LinearGradient(0,0,0,720,0xff252329,0xff07080b,Shader.TileMode.CLAMP);
 private final Shader gold=new LinearGradient(0,523,0,604,new int[]{0xfffff3b3,0xffe1b449,0xff8e5c15},null,Shader.TileMode.CLAMP);
 private final int[] colors={0xffffb817,0xff19b77c,0xff159de0,0xffa14ed1,0xffff8035};
 private final Bitmap[] sprites=new Bitmap[6];
 private float target=.04f,shown=0;
 private Runnable completion;private String error;
 PoolSplash(Context c){super(c);setContentDescription("POOL IMPERIAL — Ahmed Nasr");for(int i=0;i<6;i++){int col=i==5?0xff08090c:colors[i];Bitmap b=Bitmap.createBitmap(160,160,Bitmap.Config.ARGB_8888);Canvas cv=new Canvas(b);fill(col);p.setShader(new RadialGradient(51,41,120,new int[]{0xffdce1e5,col,0xff07070a},new float[]{0,.29f,1},Shader.TileMode.CLAMP));cv.drawCircle(80,80,76,p);p.setShader(null);fill(0x80ffffff);cv.drawOval(35,26,67,41,p);sprites[i]=b;}}
 void progress(float n){target=Math.max(target,Math.min(.96f,n));invalidate();}
 void ready(Runnable r){target=1;completion=r;invalidate();}
 void failed(String message){error=message;invalidate();}
 private void fill(int color){p.setShader(null);p.setColor(color);p.setStyle(Paint.Style.FILL);}
 private final RectF rect=new RectF();
 private void ball(Canvas c,float x,float y,float r,int id){fill(Color.WHITE);p.setFilterBitmap(true);rect.set(x-r,y-r,x+r,y+r);c.drawBitmap(sprites[id],null,rect,p);}
 private void arm(Canvas c,float sx,float sy,float hx,float hy,boolean left){fill(0xff030407);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(17);p.setStrokeCap(Paint.Cap.ROUND);path.rewind();path.moveTo(sx,sy);path.quadTo(left?sx-47:sx+47,sy+54,hx,hy);c.drawPath(path,p);p.setColor(0xff111216);p.setStrokeWidth(12);c.drawPath(path,p);p.setStyle(Paint.Style.FILL);}
 private void glove(Canvas c,float x,float y,boolean left,float spread){c.save();c.translate(x,y);if(!left)c.scale(-1,1);c.rotate(-12+spread*16);fill(0xffaaa9a3);c.drawRoundRect(-21,-1,-4,18,4,4,p);fill(0xfffaf9f3);path.rewind();path.moveTo(-16,8);path.cubicTo(-32,-1,-34,-20,-25,-21);path.cubicTo(-20,-22,-19,-9,-14,-7);path.lineTo(-16,-27);path.cubicTo(-15,-36,-5,-34,-4,-26);path.lineTo(0,-13);path.lineTo(2,-29);path.cubicTo(3,-37,12,-34,13,-26);path.lineTo(12,-11);path.lineTo(19,-23);path.cubicTo(25,-28,31,-21,26,-12);path.lineTo(18,7);path.cubicTo(13,19,-5,21,-16,8);path.close();c.drawPath(path,p);fill(0xffb9b7b1);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.6f);c.drawPath(path,p);c.drawLine(-8,-2,2,4,p);c.drawLine(2,-3,8,2,p);p.setStyle(Paint.Style.FILL);c.restore();}
 private float phase(float time){return time-(float)Math.floor(time);}
 @Override protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight(),s=Math.min(w/1280,h/720);c.drawColor(0xff090a0d);c.save();c.translate((w-1280*s)/2,(h-720*s)/2);c.scale(s,s);fill(0xff252329);p.setShader(background);c.drawRect(0,0,1280,720,p);p.setShader(null);fill(Color.WHITE);rect.set(0,0,1280,720);c.drawBitmap(art.hall(),null,rect,p);fill(0xbb09070c);c.drawRect(0,0,1280,720,p);
 float t=(SystemClock.uptimeMillis()-start)/1000f,clock=t/1.30f;
 // Three balls follow alternating parabolic throws between moving gloved hands.
 float lp=phase(clock*2.5f),rp=phase(clock*2.5f+.5f);
 float lx=523+16*(float)Math.sin(lp*6.283),ly=324+22*(float)Math.sin(lp*6.283);
 float rx=757-16*(float)Math.sin(rp*6.283),ry=324+22*(float)Math.sin(rp*6.283);
 float bob=3*(float)Math.sin(t*4);
 fill(0x88000000);c.drawOval(542,395,738,423,p);
 c.save();c.translate(0,bob);arm(c,588,307,lx,ly,true);arm(c,692,307,rx,ry,false);fill(0xff06070a);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(17);p.setStrokeCap(Paint.Cap.ROUND);path.rewind();path.moveTo(610,341);path.quadTo(581,369,601,393);path.moveTo(670,341);path.quadTo(699,369,679,393);c.drawPath(path,p);p.setStyle(Paint.Style.FILL);
 ball(c,640,276,77,5);fill(0xfff5f3ec);c.drawCircle(632,250,34,p);fill(0xff151619);p.setTypeface(heavy);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(51);c.drawText("8",632,268,p);
 fill(0xffe1ded5);c.drawOval(569,389,624,411,p);c.drawOval(656,389,711,411,p);fill(0xfffaf9f3);c.drawOval(568,383,622,407,p);c.drawOval(658,383,712,407,p);fill(0xffc8c6be);p.setStrokeWidth(1.5f);c.drawLine(603,388,613,394,p);c.drawLine(677,388,667,394,p);
 glove(c,lx,ly,true,lp);glove(c,rx,ry,false,rp);
 for(int i=0;i<5;i++){float q=clock+i*.4f;int leg=(int)Math.floor(q);float u=phase(q);boolean toRight=(leg&1)==0;float startX=toRight?lx:rx,endX=toRight?rx:lx,startY=toRight?ly:ry,endY=toRight?ry:ly;float f=Math.max(0,Math.min(1,(u-.09f)/.82f));float x=startX+(endX-startX)*f;float y=startY+(endY-startY)*f-4*216*f*(1-f)-27;ball(c,x,y,17,i);}c.restore();
 float timeProgress=Math.min(1,t/10f),goal=Math.min(timeProgress,target);shown=Math.max(shown,goal);
 p.setTypeface(serif);p.setTextSize(112);p.setTextAlign(Paint.Align.CENTER);fill(0xffcda04a);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(5);c.drawText("POOL",640,524,p);fill(0xfff7f5f0);c.drawText("POOL",640,524,p);float tw=p.measureText("POOL");letterPath.rewind();p.setTextAlign(Paint.Align.LEFT);p.getTextPath("POOL",0,4,640-tw/2,524,letterPath);p.setTextAlign(Paint.Align.CENTER);
 c.save();c.clipPath(letterPath);float y=524-86*shown;path.rewind();if(shown>=1){path.addRect(640-tw/2-4,415,640+tw/2+4,530,Path.Direction.CW);}else{path.moveTo(640-tw/2-4,530);path.lineTo(640-tw/2-4,y);for(int i=0;i<=64;i++){float x=640-tw/2-4+(tw+8)*i/64f;path.lineTo(x,y+(float)Math.sin(i*.24+t*5)*3*(float)Math.sin(Math.PI*shown));}path.lineTo(640+tw/2+4,530);path.close();}fill(0xffdc2935);c.drawPath(path,p);c.restore();
 p.setTypeface(serif);p.setTextSize(45);fill(0xffe3b94e);p.setShader(gold);c.drawText("IMPERIAL",640,582,p);p.setShader(null);p.setTextSize(22);fill(0xffe8ca7e);c.drawText("Ahmed Nasr",640,626,p);fill(0xff0c090d);c.drawRoundRect(398,650,882,666,8,8,p);fill(0xffd8ad57);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);c.drawRoundRect(398,650,882,666,8,8,p);p.setStyle(Paint.Style.FILL);if(shown>0){fill(0xffc82b30);c.drawRoundRect(402,654,402+476*shown,662,4,4,p);}
 if(error!=null){fill(0xfff1baba);p.setTextSize(19);c.drawText(error,640,670,p);}c.restore();
 if(completion!=null&&shown>=1){Runnable done=completion;completion=null;android.util.Log.i("VISUAL","POOL_SPLASH_COMPLETE");post(done);}else if(error==null)postInvalidateOnAnimation();
 }
}
