package com.ahmednasr.velvetcuetour;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
/** Original vector mascot, actual loading progress, no fixed startup wait. */
final class PoolSplash extends View {
 private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final long start=SystemClock.uptimeMillis();
 private float shown=0,target=.04f;
 private Runnable completion;
 private String error;
 private final int[] colors={0xffffb817,0xff19b77c,0xff159de0,0xffa14acc,0xffff7934};
 PoolSplash(Context c){super(c);setContentDescription("POOL");}
 void progress(float n){target=Math.max(target,Math.min(.96f,n));invalidate();}
 void ready(Runnable r){target=1;completion=r;invalidate();}
 void failed(String message){error=message;invalidate();}
 private void fill(int color){p.setShader(null);p.setColor(color);p.setStyle(Paint.Style.FILL);}
 private void ball(Canvas c,float x,float y,float rad,int color){fill(0x77000000);c.drawOval(x-rad,y+rad*.55f,x+rad,y+rad*1.25f,p);fill(color);p.setShader(new RadialGradient(x-rad*.34f,y-rad*.44f,rad*1.6f,new int[]{0xffffffff,color,0xff13131b},new float[]{0,.33f,1},Shader.TileMode.CLAMP));c.drawCircle(x,y,rad,p);p.setShader(null);fill(0x90ffffff);c.drawOval(x-rad*.54f,y-rad*.66f,x-rad*.08f,y-rad*.40f,p);}
 @Override protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight(),s=Math.min(w/1280,h/720);c.drawColor(0xff111217);c.save();c.translate((w-1280*s)/2,(h-720*s)/2);c.scale(s,s);
 fill(0xff242633);p.setShader(new LinearGradient(0,0,0,720,0xff292b38,0xff050608,Shader.TileMode.CLAMP));c.drawRect(0,0,1280,720,p);p.setShader(null);
 float t=(SystemClock.uptimeMillis()-start)/1000f;
 for(int i=0;i<5;i++){float phase=(t*.85f+i*.2f)%1;float x=640+(float)Math.cos(phase*Math.PI*2)*118;float y=326-(float)Math.sin(phase*Math.PI)*184;ball(c,x,y,15,colors[i]);}
 float bob=(float)Math.sin(t*5)*3;
 c.save();c.translate(0,bob);fill(0xff0a0a0d);p.setStrokeWidth(15);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(600,333,570,354,p);c.drawLine(680,333,710,354,p);c.drawLine(621,372,610,407,p);c.drawLine(659,372,670,407,p);
 ball(c,640,303,61,0xff101116);fill(0xfff4f4ef);c.drawCircle(633,275,27,p);fill(0xff17181d);p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(43);c.drawText("8",633,291,p);
 fill(0xfff1f0ed);c.drawOval(548,341,581,365,p);c.drawOval(699,341,732,365,p);c.drawOval(587,401,627,421,p);c.drawOval(653,401,693,421,p);c.restore();
 shown=Math.min(target,shown+Math.max(.005f,(target-shown)*.26f));if(target-shown<.009f)shown=target;
 p.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));p.setTextSize(110);p.setTextAlign(Paint.Align.CENTER);fill(0xffffffff);c.drawText("POOL",640,520,p);
 float tw=p.measureText("POOL");c.save();c.clipRect(640-tw/2-3,410,640-tw/2+(tw+6)*shown,530);fill(0xffd92e37);c.drawText("POOL",640,520,p);c.restore();
 if(error!=null){fill(0xfff1baba);p.setTextSize(20);c.drawText(error,640,580,p);}
 c.restore();
 if(completion!=null&&shown>=1){Runnable done=completion;completion=null;android.util.Log.i("VISUAL","POOL_SPLASH_COMPLETE");post(done);}else if(error==null)postInvalidateOnAnimation();
 }
}
