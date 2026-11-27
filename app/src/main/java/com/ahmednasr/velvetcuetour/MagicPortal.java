package com.ahmednasr.velvetcuetour;
import android.content.Context;
import android.graphics.*;
import android.util.LruCache;
import java.io.InputStream;
/** Local, optional resource pack. No source APK code or network calls. */
final class MagicPortal {
 static final String[] CUES={"Beginner Cue","Standard Cue"};
 static final String[] TABLES={"London","Golden Shot","Lucky Shot"};
 static final String[] CUE_FILES={"beginner.webp","standard.webp"};
 static final String[] TABLE_FILES={"london.webp","golden.webp","lucky.webp"};
 final Context context; final boolean available;
 final LruCache<String,Bitmap> cache=new LruCache<String,Bitmap>(16*1024*1024){protected int sizeOf(String k,Bitmap b){return b.getAllocationByteCount();}};
 MagicPortal(Context c){context=c;available=checkPack();}
 Bitmap get(String path,boolean rotate){
  String key=path+(rotate?":vertical":""); Bitmap b=cache.get(key);if(b!=null)return b;
  try(InputStream in=context.getAssets().open("magic/"+path)){
   BitmapFactory.Options o=new BitmapFactory.Options();o.inScaled=false;
   b=BitmapFactory.decodeStream(in,null,o);if(b==null)return null;
   if(rotate){Matrix m=new Matrix();m.setRotate(-90);Bitmap vertical=Bitmap.createBitmap(b,0,0,b.getWidth(),b.getHeight(),m,true);if(vertical!=b)b.recycle();b=vertical;}
   cache.put(key,b);return b;
  }catch(Exception ex){return null;}
 }
 Bitmap cue(int i,boolean vertical){return i>=0&&i<CUE_FILES.length?get("cues/"+CUE_FILES[i],vertical):null;}
 Bitmap table(int i){return i>=0&&i<TABLE_FILES.length?get("tables/"+TABLE_FILES[i],false):null;}
 boolean ready(){return available;}
 private boolean checkPack(){try(InputStream in=context.getAssets().open("magic/catalog.json")){return in.read()!=-1;}catch(Exception ex){return false;}}
 /** Preserve the original simulation geometry; image calibration is a development approximation. */
 void paintTable(Canvas c,Bitmap b,Paint p,int id){
  // Corner pocket centers measured from the source alpha masks, not guessed.
  float[][] centers={{66,67,1702,911},{67,65,1703,909},{66,67,1704,912}};
  if(id<0||id>=centers.length)return;
  float[] q=centers[id]; float sx=(float)((Engine.R-Engine.L)/(q[2]-q[0])),sy=(float)((Engine.B-Engine.T)/(q[3]-q[1]));
  float x=(float)Engine.L-q[0]*sx,y=(float)Engine.T-q[1]*sy;
  p.setColor(Color.BLACK);p.setShader(null);p.setColorFilter(null);p.setStyle(Paint.Style.FILL);
  c.drawRoundRect(new RectF(x+3,y+3,x+b.getWidth()*sx-3,y+b.getHeight()*sy-3),20,20,p);
  p.setColor(Color.WHITE);p.setFilterBitmap(true);
  c.drawBitmap(b,null,new RectF(x,y,x+b.getWidth()*sx,y+b.getHeight()*sy),p);
 }
}
