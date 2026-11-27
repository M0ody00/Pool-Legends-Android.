package com.ahmednasr.velvetcuetour;
import android.content.Context;
import android.graphics.*;
import android.util.LruCache;
import java.io.*;
import java.util.*;
import org.json.*;
/** Manifest-driven local equipment; no source code execution or network access. */
final class MagicPortal {
 static final class Item {
  final String id,name,path,provenance; final int width,height; final int[] stats; final float[] pockets;
  Item(JSONObject o)throws JSONException{
   id=o.getString("id");name=o.getString("name");path=o.getString("path");provenance=o.optString("stats_source","");
   width=o.getInt("width");height=o.getInt("height");
   if(!id.matches("[a-z0-9_-]{1,80}")||name.isEmpty()||name.length()>100||!path.matches("assets/magic/(cues|tables)/[a-z0-9_-]+\\.(webp|png)")||width<1||height<1||width>4096||height>4096||((long)width*height)>8388608)throw new JSONException("Invalid item");
   JSONObject s=o.optJSONObject("official_stats");int[] a=null;
   if(s!=null){a=new int[]{s.getInt("force"),s.getInt("aim"),s.getInt("spin"),s.getInt("time")};for(int v:a)if(v<0||v>10)throw new JSONException("Invalid stats");if(provenance.isEmpty())throw new JSONException("Missing stats source");}
   stats=a;JSONArray p=o.optJSONArray("pockets");float[] q=null;
   if(p!=null){if(p.length()!=4)throw new JSONException("Invalid pockets");q=new float[4];for(int i=0;i<4;i++)q[i]=(float)p.getDouble(i);if(!(q[0]>=0&&q[1]>=0&&q[2]>q[0]&&q[3]>q[1]&&q[2]<=width&&q[3]<=height))throw new JSONException("Invalid pocket geometry");}
   pockets=q;
  }
 }
 final Context context; final ArrayList<Item> cues=new ArrayList<>(),tables=new ArrayList<>();
 final LruCache<String,Bitmap> cache=new LruCache<String,Bitmap>(16*1024*1024){protected int sizeOf(String k,Bitmap b){return b.getAllocationByteCount();}};
 MagicPortal(Context c){context=c;load();}
 void load(){try(InputStream in=context.getAssets().open("magic/catalog.json");ByteArrayOutputStream out=new ByteArrayOutputStream()){
  byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>4*1024*1024)throw new IOException("Catalog too large");out.write(b,0,n);}
  JSONArray arr=new JSONObject(out.toString("UTF-8")).getJSONArray("items");HashSet<String> ids=new HashSet<>();
  for(int i=0;i<arr.length();i++){try{JSONObject o=arr.getJSONObject(i);if(o.optBoolean("seasonal",false))continue;Item item=new Item(o);String kind=o.getString("kind");if(!ids.add(item.id))continue;if("cue".equals(kind)&&item.path.startsWith("assets/magic/cues/")&&item.width>item.height*4)cues.add(item);else if("table".equals(kind)&&item.path.startsWith("assets/magic/tables/")&&item.pockets!=null)tables.add(item);}catch(Exception ex){android.util.Log.w("MAGIC","Skipped invalid catalog entry "+i,ex);}}
 }catch(Exception ex){android.util.Log.w("MAGIC","No valid catalog",ex);cues.clear();tables.clear();}}
 int count(boolean cue){return (cue?cues:tables).size();}
 Item item(boolean cue,int i){ArrayList<Item> a=cue?cues:tables;return i>=0&&i<a.size()?a.get(i):null;}
 int find(boolean cue,String id){ArrayList<Item> a=cue?cues:tables;for(int i=0;i<a.size();i++)if(a.get(i).id.equals(id))return i;return -1;}
 String id(boolean cue,int i){Item a=item(cue,i);return a==null?"":a.id;}
 String name(boolean cue,int i){Item a=item(cue,i);return a==null?"":a.name;}
 boolean ready(){return !cues.isEmpty()||!tables.isEmpty();}
 int stat(int i,int index,int fallback){Item a=item(true,i);return a!=null&&a.stats!=null&&index>=0&&index<4?(index==3?15+Math.round(a.stats[index]*2.5f):a.stats[index]*10):fallback;}
 Bitmap get(Item item,boolean rotate){
  if(item==null)return null;String key=item.path+(rotate?":vertical":"");Bitmap b=cache.get(key);if(b!=null)return b;
  String path=item.path.substring("assets/".length());
  try{
   BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;try(InputStream in=context.getAssets().open(path)){BitmapFactory.decodeStream(in,null,bounds);}
   if(bounds.outWidth!=item.width||bounds.outHeight!=item.height)return null;
   BitmapFactory.Options o=new BitmapFactory.Options();o.inScaled=false;
   try(InputStream in=context.getAssets().open(path)){b=BitmapFactory.decodeStream(in,null,o);}
   if(b==null)return null;if(rotate){Matrix m=new Matrix();m.setRotate(-90);Bitmap v=Bitmap.createBitmap(b,0,0,b.getWidth(),b.getHeight(),m,true);if(v!=b)b.recycle();b=v;}cache.put(key,b);return b;
  }catch(Exception ex){return null;}
 }
 Bitmap cue(int i,boolean vertical){return get(item(true,i),vertical);}
 Bitmap table(int i){return get(item(false,i),false);}
 void paintTable(Canvas c,Bitmap b,Paint p,int id){
  Item a=item(false,id);if(a==null||a.pockets==null)return;
  float[] q=a.pockets;float sx=(float)((Engine.R-Engine.L)/(q[2]-q[0])),sy=(float)((Engine.B-Engine.T)/(q[3]-q[1]));
  float x=(float)Engine.L-q[0]*sx,y=(float)Engine.T-q[1]*sy;
  p.setColor(Color.BLACK);p.setShader(null);p.setColorFilter(null);p.setStyle(Paint.Style.FILL);c.drawRoundRect(new RectF(x+3,y+3,x+b.getWidth()*sx-3,y+b.getHeight()*sy-3),20,20,p);
  p.setColor(Color.WHITE);p.setFilterBitmap(true);c.drawBitmap(b,null,new RectF(x,y,x+b.getWidth()*sx,y+b.getHeight()*sy),p);
 }
}
