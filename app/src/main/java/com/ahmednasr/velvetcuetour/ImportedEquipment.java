package com.ahmednasr.velvetcuetour;
import org.json.*;
import android.graphics.*;
import java.util.ArrayList;
import java.io.IOException;
/** Only data-only, validated, build-time embedded equipment packs. */
final class ImportedEquipment {
 static final String PREFIX="assets/imperial-import/";
 final ArrayList<JSONObject> cues=new ArrayList<>(),tables=new ArrayList<>();
 final ClassicAssets assets; final java.util.zip.ZipFile local;
 ImportedEquipment(ClassicAssets a,java.io.File pack)throws Exception{
  assets=a;
  boolean embedded=a.zip.getEntry(PREFIX+"catalog.json")!=null;
  local=!embedded&&pack.isFile()?new java.util.zip.ZipFile(pack):null;
  if(!embedded&&local==null)return;
  try{JSONObject root=new JSONObject(new String(raw("catalog.json",2*1024*1024),java.nio.charset.StandardCharsets.UTF_8));
  if(root.getInt("schema")!=1)throw new IOException("Unsupported import schema");
  JSONArray c=root.getJSONArray("cues"),t=root.getJSONArray("tables");
  if(c.length()>1500||t.length()>500)throw new IOException("Equipment count");
  java.util.HashSet<String> ids=new java.util.HashSet<>();
  for(int i=0;i<c.length();i++){JSONObject o=c.getJSONObject(i);validate(o,ids);if(!o.getString("image").equals("cues/"+o.getString("id")+".png"))throw new IOException("Cue path");for(String k:new String[]{"power","aim","spin"})range(o,k,0,100);range(o,"time",15,40);cues.add(o);}
  for(int i=0;i<t.length();i++){JSONObject o=t.getJSONObject(i);validate(o,ids);for(String k:new String[]{"felt","rail","metal"})Color.parseColor(o.getString(k));for(String k:new String[]{"cloth_texture","rail_texture"})if(!o.getString(k).matches("textures/[0-9a-f]{64}\\.png"))throw new IOException("Texture path");tables.add(o);}
 }catch(Exception ex){if(local!=null)local.close();throw ex;}}
 byte[] raw(String path,int max)throws IOException{return local==null?assets.read(PREFIX+path,max):LocalEquipmentPack.read(local,path,max);}
 void close()throws IOException{if(local!=null)local.close();}
 static void validate(JSONObject o,java.util.Set<String> ids)throws Exception{String id=o.getString("id"),n=o.getString("name");if(!id.matches("[a-z0-9_-]{1,64}")||!ids.add(id)||n.isEmpty()||n.length()>64)throw new IOException("Invalid item");String group=o.optString("collection","imported");if(!group.equals("miniclip")&&!group.equals("imported"))throw new IOException("Invalid collection");}
 static void range(JSONObject o,String k,int lo,int hi)throws Exception{int v=o.getInt(k);if(v<lo||v>hi)throw new IOException("Rating");}
 Bitmap bitmap(String path){String key=PREFIX+path;Bitmap b=assets.images.get(key);if(b!=null)return b;try{byte[] data=raw(path,8*1024*1024);BitmapFactory.Options opt=new BitmapFactory.Options();opt.inScaled=false;opt.inPreferredConfig=Bitmap.Config.ARGB_8888;b=BitmapFactory.decodeByteArray(data,0,data.length,opt);if(b!=null)assets.images.put(key,b);return b;}catch(IOException ex){return null;}}
 String cueCollection(int i){return cues.get(i).optString("collection","imported");}
 String tableCollection(int i){return tables.get(i).optString("collection","imported");}
 String ratingSource(int i){return cues.get(i).optString("rating_source","pack-supplied");}
 String cueName(int i){return cues.get(i).optString("name");}
 int rating(int i,int stat){return cues.get(i).optInt(new String[]{"power","aim","spin","time"}[stat]);}
 Bitmap cue(int i){return bitmap(cues.get(i).optString("image"));}
 String tableName(int i){return tables.get(i).optString("name");}
 int tableColor(int i,String key){return Color.parseColor(tables.get(i).optString(key));}
 Bitmap tableTexture(int i,boolean rail){return bitmap(tables.get(i).optString(rail?"rail_texture":"cloth_texture"));}
}
