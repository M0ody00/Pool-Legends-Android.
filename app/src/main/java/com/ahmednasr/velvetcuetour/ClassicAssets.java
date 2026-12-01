package com.ahmednasr.velvetcuetour;
import android.content.Context;
import android.graphics.*;
import android.util.LruCache;
import android.util.Xml;
import org.xmlpull.v1.XmlPullParser;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.nio.*;
import java.util.regex.*;
/** Read-only importer. Does not load or execute the old APK's code. */
public final class ClassicAssets implements Closeable{
 static final String HD="assets/Graphics/hd/";
 static final String[] ROOMS={"moesPub","rackAndRollBar","slickWilliesPoolHall","chateauBilliard","manhattanSkyloft","nineBallPalace","royalSnookerClub"};
 final ImportedEquipment imported; final ZipFile zip; final ArrayList<String> cues=new ArrayList<>(); final android.content.res.AssetManager assetManager;
 final LruCache<String,Bitmap> images=new LruCache<String,Bitmap>(20*1024*1024){protected int sizeOf(String k,Bitmap b){return b.getAllocationByteCount();}};
 interface Progress { void update(float value); }
 ClassicAssets(Context context,File apk)throws Exception{this(context,apk,value->{});}
 ClassicAssets(Context context,File apk,Progress progress)throws Exception{
  assetManager=context.getAssets();
  zip=new ZipFile(apk);
  try{
   Enumeration<? extends ZipEntry> es=zip.entries();while(es.hasMoreElements()){String n=es.nextElement().getName();if(n.startsWith(HD+"cue_")&&n.endsWith(".png")&&n.substring(HD.length()).indexOf('/')<0)cues.add(n.substring(HD.length()));}
   Collections.sort(cues);if(cues.remove("cue_basic.png"))cues.add(0,"cue_basic.png");
   if(cues.size()!=EquipmentSpec.LEGACY)throw new IOException("Legacy equipment catalog mismatch");for(int i=0;i<EquipmentSpec.EXTRA;i++)cues.add("imperial:"+i);imported=new ImportedEquipment(this,new File(context.getFilesDir(),LocalEquipmentPack.NAME));for(int i=0;i<imported.cues.size();i++)cues.add("import:"+i);
   for(String r:ROOMS)if(zip.getEntry(HD+"levels-"+r+"-game.plist")==null||zip.getEntry(HD+"levels-"+r+"-game.pvr.ccz")==null)throw new IOException("Missing room: "+r);
   android.content.SharedPreferences cache=context.getSharedPreferences("asset_bounds_v2",0);String fingerprint=apk.length()+":"+apk.lastModified();boolean cached=false;try{if(fingerprint.equals(cache.getString("fingerprint",""))){org.json.JSONArray boxes=new org.json.JSONArray(cache.getString("bounds",""));if(boxes.length()==EquipmentSpec.TOTAL){for(int i=0;i<boxes.length();i++){org.json.JSONArray v=boxes.getJSONArray(i);Rect r=new Rect(v.getInt(0),v.getInt(1),v.getInt(2),v.getInt(3));if(r.left<0||r.top<0||r.isEmpty()||r.width()>=r.height()||r.right>4096||r.bottom>4096)throw new IOException("Bounds cache");cueBounds.put(i,r);}cached=true;}}}catch(Exception ex){cueBounds.clear();}if(!cached)for(int i=0;i<EquipmentSpec.TOTAL;i++){if(cue(i)==null)throw new IOException("Cue image could not be decoded: "+cues.get(i));Rect bounds=cueBounds(i);if(bounds.isEmpty()||bounds.width()>=bounds.height())throw new IOException("Invalid vertical cue art: "+cues.get(i));if(i%12==0)progress.update(.05f+.52f*i/EquipmentSpec.TOTAL);}if(!cached){org.json.JSONArray boxes=new org.json.JSONArray();for(int i=0;i<EquipmentSpec.TOTAL;i++){Rect r=cueBounds.get(i);boxes.put(new org.json.JSONArray().put(r.left).put(r.top).put(r.right).put(r.bottom));}cache.edit().putString("fingerprint",fingerprint).putString("bounds",boxes.toString()).apply();}progress.update(.58f);
   android.util.Log.i("CLASSIC","CUE_DECODE_OK count="+cues.size());android.util.Log.i("VISUAL","CUE_BOUNDS_VERIFIED "+EquipmentSpec.TOTAL);android.util.Log.i("VISUAL","CUE_CATALOG_READY "+cues.size());
   // Validate every atlas, rather than claiming a successful import for a broken room.
   for(String r:ROOMS){String atlas="levels-"+r+"-game";String[] parts={"backgroundBlur","cloth","tableHorizontal","tableHorizontalBottom","tableVertical","tableVerticalRight","tableCorner","tableCornerTopRight","tableCornerBottomLeft","tableCornerBottomRight","cushion01","cushion02","cushion03","cushion04","cushion05","cushion06","pocketOutline01","pocketOutline02","pocketOutline03","pocketOutline04","pocketOutline05","pocketOutline06","pocket"};for(String part:parts){if(frame(atlas,part+"_"+r+".png")==null)throw new IOException("Missing texture: "+r+"/"+part);}if(image(r+"_MenuImage.png")==null)throw new IOException("Missing room preview: "+r);android.util.Log.i("CLASSIC","ROOM_DECODE_OK "+r);checkAudio("Music","Music_"+r);progress.update(.58f+.32f*(java.util.Arrays.asList(ROOMS).indexOf(r)+1)/ROOMS.length);}
   for(String sound:new String[]{"ballHit","cardFlip","coinsAdded","correctCard","cushionHit","dailySpin","ejectingStacks","lineDrop","placingBall","pocketFall","pocketHit","reelStop","stackHit","stackRoll","strike","wheelPrize","wrongCard"})checkAudio("Sounds",sound);
   for(String sprite:new String[]{"ballCommonSolid.png","ballCommonStripe.png","ballMoesSolid.png","ballMoesStripe.png","ballOverlay.png","ballShadow.png","PowerBarActive.png","PowerBarNonactive.png","Spin.png","SpinCross.png"})if(frame("gamedetails",sprite)==null)throw new IOException("Missing game sprite: "+sprite);
   android.util.Log.i("CLASSIC","AUDIO_DECODE_OK music=7 sounds=17");progress.update(.96f);
  }catch(Exception e){zip.close();throw e;}
 }
 int count(){return cues.size();}
 String stableCue(int id){return id<0||id>=count()?"classic:cue_basic.png":id<EquipmentSpec.LEGACY?"classic:"+cues.get(id):id<EquipmentSpec.TOTAL?cues.get(id):"pack:"+imported.cues.get(id-EquipmentSpec.TOTAL).optString("id");}
 int findCue(String key){for(int i=0;i<count();i++)if(stableCue(i).equals(key))return i;return -1;}
 String stableTable(int id){return id<0||id>=tableCount()?"club":id<EquipmentSpec.TABLES.length?"imperial:"+id:"pack:"+imported.tables.get(id-EquipmentSpec.TABLES.length).optString("id");}
 int findTable(String key){for(int i=0;i<tableCount();i++)if(stableTable(i).equals(key))return i;return -1;}
 String cueCollection(int id){return id<EquipmentSpec.LEGACY?"classic":id<EquipmentSpec.TOTAL?"imperial":imported.cueCollection(id-EquipmentSpec.TOTAL);}
 String tableCollection(int id){return id<EquipmentSpec.TABLES.length?"imperial":imported.tableCollection(id-EquipmentSpec.TABLES.length);}
 int tableCount(){return EquipmentSpec.TABLES.length+imported.tables.size();}
 String tableName(int id){return id<EquipmentSpec.TABLES.length?EquipmentSpec.TABLES[id]:imported.tableName(id-EquipmentSpec.TABLES.length);}
 int tableColor(int id,String key){return id<EquipmentSpec.TABLES.length?(key.equals("felt")?EquipmentSpec.FELTS[id]:key.equals("rail")?EquipmentSpec.RAILS[id]:EquipmentSpec.METALS[id]):imported.tableColor(id-EquipmentSpec.TABLES.length,key);}
 Bitmap tableTexture(int id,boolean rail){return id<EquipmentSpec.TABLES.length?null:imported.tableTexture(id-EquipmentSpec.TABLES.length,rail);}
 int cueRating(int id,int stat){return id>=EquipmentSpec.TOTAL?imported.rating(id-EquipmentSpec.TOTAL,stat):stat==3?EquipmentSpec.time(id-EquipmentSpec.LEGACY):EquipmentSpec.rating(id-EquipmentSpec.LEGACY,stat);}

 String cueName(int i){if(i>=EquipmentSpec.TOTAL)return imported.cueName(i-EquipmentSpec.TOTAL);if(i>=EquipmentSpec.LEGACY)return EquipmentSpec.name(i-EquipmentSpec.LEGACY);String n=cues.get(i).substring(4).replace(".png","");return n.replaceAll("([a-z0-9])([A-Z])","$1 $2");}
 byte[] read(String name,int max)throws IOException{
  ZipEntry e=zip.getEntry(name);if(e==null||e.getSize()<0||e.getSize()>max)throw new IOException("Missing/oversize asset: "+name);
  try(InputStream in=zip.getInputStream(e);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1){if(out.size()+n>max)throw new IOException("Asset too large");out.write(b,0,n);}return out.toByteArray();}
 }
 Bitmap image(String n){String key="png:"+n;Bitmap old=images.get(key);if(old!=null)return old;try{byte[] data=read(HD+n,8*1024*1024);BitmapFactory.Options opts=new BitmapFactory.Options();opts.inPreferredConfig=Bitmap.Config.ARGB_8888;opts.inScaled=false;Bitmap b=BitmapFactory.decodeByteArray(data,0,data.length,opts);if(b!=null)images.put(key,b);return b;}catch(IOException ex){return null;}}
 Bitmap cue(int i){if(i<0||i>=count())return null;if(i>=EquipmentSpec.TOTAL)return imported.cue(i-EquipmentSpec.TOTAL);if(i<EquipmentSpec.LEGACY)return image(cues.get(i));String key=cues.get(i);Bitmap b=images.get(key);if(b==null){b=EquipmentArt.cue(i-EquipmentSpec.LEGACY);images.put(key,b);}return b;}
 final Map<Integer,Rect> cueBounds=new HashMap<>();
 Rect cueBounds(int id){Rect cached=cueBounds.get(id);if(cached!=null)return cached;Bitmap b=cue(id);if(b==null)return new Rect(0,0,1,1);int w=b.getWidth(),h=b.getHeight(),l=w,t=h,r=0,bot=0;int[] row=new int[w];for(int y=0;y<h;y++){b.getPixels(row,0,w,0,y,w,1);for(int x=0;x<w;x++)if((row[x]>>>24)>14){l=Math.min(l,x);t=Math.min(t,y);r=Math.max(r,x+1);bot=Math.max(bot,y+1);}}Rect box=r>l&&bot>t?new Rect(l,t,r,bot):new Rect(0,0,w,h);cueBounds.put(id,box);return box;}

 static int[] nums(String s){Matcher m=Pattern.compile("-?\\d+(?:\\.\\d+)?").matcher(s);ArrayList<Integer> v=new ArrayList<>();while(m.find())v.add((int)Float.parseFloat(m.group()));int[] a=new int[v.size()];for(int i=0;i<a.length;i++)a[i]=v.get(i);return a;}
 static final class Frame{int[] rect,source,trim;boolean rotated;}
 final Map<String,Map<String,Frame>> meta=new HashMap<>();
 Map<String,Frame> frames(String atlas)throws Exception{
  Map<String,Frame> f=meta.get(atlas);if(f!=null)return f;
  f=new HashMap<>();XmlPullParser x=Xml.newPullParser();x.setInput(new ByteArrayInputStream(read(HD+atlas+".plist",2*1024*1024)),"UTF-8");
  boolean inFrames=false;int frameDepth=-1;String name=null,key=null;Frame current=null;
  for(int t=x.next();t!=XmlPullParser.END_DOCUMENT;t=x.next()){
   if(t==XmlPullParser.START_TAG){
    String tag=x.getName();
    if("key".equals(tag)){String val=x.nextText();if(!inFrames&&"frames".equals(val)){inFrames=true;frameDepth=x.getDepth();}else if(inFrames&&x.getDepth()==frameDepth+1){name=val;current=new Frame();}else if(current!=null){key=val;}}
    else if(current!=null&&"string".equals(tag)){String val=x.nextText();if("frame".equals(key))current.rect=nums(val);else if("sourceSize".equals(key))current.source=nums(val);else if("sourceColorRect".equals(key))current.trim=nums(val);}
    else if(current!=null&&"true".equals(tag)&&"rotated".equals(key))current.rotated=true;
   }else if(t==XmlPullParser.END_TAG&&"dict".equals(x.getName())){
    if(current!=null&&x.getDepth()==frameDepth+1){if(current.rect!=null&&current.rect.length==4)f.put(name,current);current=null;key=null;}
    else if(inFrames&&x.getDepth()==frameDepth){break;}
   }
  }
  if(f.isEmpty())throw new IOException("No texture frames: "+atlas);meta.put(atlas,f);return f;
 }
 Bitmap atlas(String name)throws IOException{
  String key="atlas:"+name;Bitmap saved=images.get(key);if(saved!=null)return saved;
  byte[] cc=read(HD+name+".pvr.ccz",24*1024*1024);
  if(cc.length<16||cc[0]!='C'||cc[1]!='C'||cc[2]!='Z'||cc[3]!='!')throw new IOException("Unexpected CCZ header");
  int expected=ByteBuffer.wrap(cc,12,4).order(ByteOrder.BIG_ENDIAN).getInt();if(expected<52||expected>32*1024*1024)throw new IOException("Invalid inflated size");
  byte[] p=new byte[expected];int pos=0;try(InputStream in=new InflaterInputStream(new ByteArrayInputStream(cc,16,cc.length-16))){while(pos<p.length){int n=in.read(p,pos,p.length-pos);if(n<0)break;pos+=n;}if(pos!=expected||in.read()!=-1)throw new IOException("Truncated atlas");}
  ByteBuffer b=ByteBuffer.wrap(p).order(ByteOrder.LITTLE_ENDIAN);int header=b.getInt(),h=b.getInt(),w=b.getInt();
  if(header!=52||w<=0||h<=0||w>4096||h>4096||b.getInt(24)!=32||52L+4L*w*h!=p.length||b.getInt(44)!=0x21525650)throw new IOException("Unsupported PVR format");
  Bitmap result=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);int[] pixels=new int[w];for(int y=0,j=52;y<h;y++){for(int i=0;i<w;i++,j+=4)pixels[i]=((p[j+3]&255)<<24)|((p[j]&255)<<16)|((p[j+1]&255)<<8)|(p[j+2]&255);result.setPixels(pixels,0,w,0,y,w,1); }images.put(key,result);return result;
 }
 Bitmap frame(String atlas,String name){String key=atlas+":"+name;Bitmap old=images.get(key);if(old!=null)return old;try{Frame f=frames(atlas).get(name);if(f==null)return null;int[] a=f.rect;Bitmap tex=atlas(atlas);Bitmap crop=Bitmap.createBitmap(tex,a[0],a[1],f.rotated?a[3]:a[2],f.rotated?a[2]:a[3]);if(f.rotated){Matrix m=new Matrix();m.setRotate(-90);crop=Bitmap.createBitmap(crop,0,0,crop.getWidth(),crop.getHeight(),m,true);}
   if(f.source!=null&&f.source.length==2&&f.trim!=null&&f.trim.length==4&&(crop.getWidth()!=f.source[0]||crop.getHeight()!=f.source[1])){Bitmap pad=Bitmap.createBitmap(f.source[0],f.source[1],Bitmap.Config.ARGB_8888);new Canvas(pad).drawBitmap(crop,f.trim[0],f.trim[1],null);crop=pad;}
   images.put(key,crop);return crop;
  }catch(Exception e){android.util.Log.e("CLASSIC","Sprite decode failed: "+name,e);return null;}}
 Bitmap room(int v,String prefix){String r=ROOMS[v];return frame("levels-"+r+"-game",prefix+"_"+r+".png");}
 android.content.res.AssetFileDescriptor audio(String folder,String name)throws IOException{
  if(!name.matches("[A-Za-z0-9_]+")||!("Music".equals(folder)||"Sounds".equals(folder)))throw new IOException("Invalid sound");
  return assetManager.openFd("Sounds and Music/"+folder+"/"+name+".mp3");
 }
 void checkAudio(String folder,String name)throws IOException{try(android.content.res.AssetFileDescriptor d=audio(folder,name)){if(d.getLength()<=0)throw new IOException("Empty audio asset");}}
 void trimMemory(){images.trimToSize(8*1024*1024);}
 @Override public void close()throws IOException{images.evictAll();try{imported.close();}finally{zip.close();}}
}
