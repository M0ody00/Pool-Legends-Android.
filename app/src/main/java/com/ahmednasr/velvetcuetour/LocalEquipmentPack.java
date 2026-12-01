package com.ahmednasr.velvetcuetour;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.security.MessageDigest;
import org.json.*;
import android.graphics.BitmapFactory;
/** A data-only pack in app-private storage. No native code, scripts or executable entries. */
final class LocalEquipmentPack {
 static final String NAME="imperial-equipment.zip";
 static final long LIMIT=170L*1024*1024;
 static byte[] read(ZipFile z,String name,int max)throws IOException{
  ZipEntry e=z.getEntry(name);if(e==null||e.isDirectory()||e.getSize()<0||e.getSize()>max)throw new IOException("Invalid member: "+name);
  try(InputStream in=z.getInputStream(e);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1){if(out.size()+n>max)throw new IOException("Oversize asset");out.write(b,0,n);}return out.toByteArray();}
 }
 static JSONObject manifest(ZipFile z)throws Exception{return new JSONObject(new String(read(z,"catalog.json",2*1024*1024),java.nio.charset.StandardCharsets.UTF_8));}
 static String sha(byte[] b)throws Exception{StringBuilder s=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(b))s.append(String.format(Locale.ROOT,"%02x",v&255));return s.toString();}
 static void validate(File file,File old)throws Exception{
  if(file.length()>LIMIT)throw new IOException("Pack too large");
  try(ZipFile z=new ZipFile(file)){
   JSONObject root=manifest(z);if(root.getInt("schema")!=1)throw new IOException("Schema");
   JSONArray cues=root.getJSONArray("cues"),tables=root.getJSONArray("tables");if(cues.length()>1500||tables.length()>500||cues.length()+tables.length()==0)throw new IOException("Catalog size");
   HashSet<String> ids=new HashSet<>(),used=new HashSet<>();
   for(int i=0;i<cues.length();i++){JSONObject o=cues.getJSONObject(i);ImportedEquipment.validate(o,ids);String n=o.getString("image");if(!n.equals("cues/"+o.getString("id")+".png"))throw new IOException("Cue path");used.add(n);for(String k:new String[]{"power","aim","spin"})ImportedEquipment.range(o,k,0,100);ImportedEquipment.range(o,"time",15,40);}
   for(int i=0;i<tables.length();i++){JSONObject o=tables.getJSONObject(i);ImportedEquipment.validate(o,ids);for(String k:new String[]{"felt","rail","metal"})if(!o.getString(k).matches("#[0-9A-Fa-f]{6}"))throw new IOException("Color");for(String k:new String[]{"cloth_texture","rail_texture"}){String n=o.getString(k);if(!n.matches("textures/[0-9a-f]{64}\\.png"))throw new IOException("Texture path");used.add(n);}}
   JSONObject hashes=root.getJSONObject("hashes");if(hashes.length()!=used.size())throw new IOException("Unexpected hash list");
   HashSet<String> members=new HashSet<>(used);members.add("catalog.json");long total=0;Enumeration<? extends ZipEntry> es=z.entries();while(es.hasMoreElements()){ZipEntry x=es.nextElement();if(!members.remove(x.getName())||x.isDirectory()||x.getSize()<0)throw new IOException("Unexpected or duplicate file");total+=x.getSize();if(total>LIMIT)throw new IOException("Uncompressed pack too large");}if(!members.isEmpty())throw new IOException("Incomplete pack");
   for(String n:used){byte[] bytes=read(z,n,8*1024*1024);if(!sha(bytes).equals(hashes.getString(n)))throw new IOException("Asset hash mismatch");if(bytes.length<8||bytes[0]!=(byte)137||bytes[1]!=80||bytes[2]!=78||bytes[3]!=71)throw new IOException("PNG required");BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(bytes,0,bytes.length,opt);int w=opt.outWidth,h=opt.outHeight;boolean cue=n.startsWith("cues/");if(w<1||h<1||cue&&(w>256||h>1600||h<2*w||h<64)||!cue&&(w>512||h>512||w<8||h<8))throw new IOException("Image dimensions");}
   if(old.isFile()){try(ZipFile previous=new ZipFile(old)){JSONObject prior=manifest(previous);for(String key:new String[]{"cues","tables"}){JSONArray before=prior.getJSONArray(key),after=root.getJSONArray(key);if(after.length()<before.length())throw new IOException("New pack must retain existing item IDs");for(int i=0;i<before.length();i++)if(!before.getJSONObject(i).getString("id").equals(after.getJSONObject(i).getString("id")))throw new IOException("New pack must preserve equipment order");}}}
  }
 }
}
