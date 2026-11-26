package com.ahmednasr.velvetcuetour;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.concurrent.*;
/** Only the isolated .dev package can read local preview files. No network, no player-save mutations. */
final class EliteLivePreview implements AutoCloseable {
 interface Listener {void applied(EliteTuning config,Bitmap lobby,Bitmap texture,String raw);}
 final boolean enabled;final File dir;final Listener listener;
 final Handler ui=new Handler(Looper.getMainLooper());
 ScheduledExecutorService worker; volatile boolean closed,paused; volatile String activeRaw="";volatile String status="Original appearance";
 private String lastKey="";
 EliteLivePreview(Context context,Listener listener){
  this.listener=listener;
  enabled=context.getPackageName().equals("com.ahmednasr.cuetour.elite.dev");
  File base=enabled?context.getExternalFilesDir(null):null;
  dir=base==null?null:new File(base,"live-preview");
 }
 void start(){
  if(!enabled||dir==null||worker!=null)return;
  worker=Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"elite-live-preview");t.setDaemon(true);return t;});
  worker.scheduleWithFixedDelay(()->{if(!closed&&!paused)poll();},0,1,TimeUnit.SECONDS);
 }
 void pause(boolean value){paused=value;}
 private static byte[] read(File file,int max)throws IOException{
  if(!file.isFile())throw new IOException("Missing file: "+file.getName());
  if(file.length()>max)throw new IOException("File too large: "+file.getName());
  try(InputStream in=new FileInputStream(file);ByteArrayOutputStream out=new ByteArrayOutputStream()){
   byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){if(out.size()+n>max)throw new IOException("File too large");out.write(buf,0,n);}return out.toByteArray();
  }
 }
 private File safe(String name)throws IOException{
  File f=new File(dir,name);
  if(!f.getCanonicalFile().getParentFile().equals(dir.getCanonicalFile()))throw new IOException("Invalid local file");
  return f;
 }
 private byte[] png(String name)throws IOException{return name.isEmpty()?null:read(safe(name),4*1024*1024);}
 private static Bitmap decode(byte[] b)throws IOException{
  if(b==null)return null;
  if(b.length<8||!Arrays.equals(Arrays.copyOf(b,8),new byte[]{(byte)137,80,78,71,13,10,26,10}))throw new IOException("Only PNG accepted");
  BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(b,0,b.length,o);
  if(o.outWidth<1||o.outHeight<1||o.outWidth>2048||o.outHeight>2048||(long)o.outWidth*o.outHeight>2097152)throw new IOException("PNG exceeds preview size limit");
  o.inJustDecodeBounds=false;Bitmap bitmap=BitmapFactory.decodeByteArray(b,0,b.length,o);if(bitmap==null)throw new IOException("PNG decode failed");return bitmap;
 }
 private void poll(){
  String key=null;
  try{
   File file=safe("preview.properties");byte[] raw=file.isFile()?read(file,4096):new byte[0];
   String text=new String(raw,StandardCharsets.UTF_8);EliteTuning config=EliteTuning.parse(text);
   byte[] b=png(config.lobby),t=png(config.texture);
   MessageDigest digest=MessageDigest.getInstance("SHA-256");digest.update(raw);digest.update((byte)0);if(b!=null)digest.update(b);digest.update((byte)0);if(t!=null)digest.update(t);
   key=Arrays.toString(digest.digest());if(key.equals(lastKey))return;
   Bitmap lobby=decode(b),texture=decode(t);
   lastKey=key;activeRaw=text;status=text.trim().isEmpty()?"Original appearance":"Preview active";
   ui.post(()->{if(!closed){listener.applied(config,lobby,texture,text);Log.i("ELITE","LIVE_PREVIEW_APPLIED cloth="+Integer.toHexString(config.cloth)+" lobby="+(lobby!=null)+" texture="+(texture!=null)+" fps="+config.fps);}});
  }catch(Exception ex){String error="Rejected: "+ex.getMessage();if(!error.equals(status)){status=error;Log.w("ELITE","LIVE_PREVIEW_REJECTED "+ex.getMessage());}}
 }
 void save(String raw)throws IOException{
  if(!enabled||dir==null)throw new IOException("Developer preview disabled");
  EliteTuning.parse(raw);byte[] bytes=raw.getBytes(StandardCharsets.UTF_8);if(bytes.length>4096)throw new IOException("Config exceeds 4096 bytes");
  if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Cannot create preview folder");
  File tmp=File.createTempFile("preview-",".tmp",dir);
  try{try(FileOutputStream out=new FileOutputStream(tmp)){out.write(bytes);out.getFD().sync();}if(!tmp.renameTo(safe("preview.properties")))throw new IOException("Cannot replace preview file");}finally{tmp.delete();}
 }
 @Override public void close(){closed=true;if(worker!=null)worker.shutdownNow();ui.removeCallbacksAndMessages(null);}
}
