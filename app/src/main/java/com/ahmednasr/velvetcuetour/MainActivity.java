package com.ahmednasr.velvetcuetour;
import android.app.Activity;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import android.util.Log;
import java.io.*;
/** Standalone: reads the licensed asset archive packaged in this APK. No external app or file picker. */
public final class MainActivity extends Activity {
 private TourView game;private ClassicAssets assets;private TextView status;private boolean dead;
 @Override public void onCreate(Bundle state){super.onCreate(state);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);immersive();
 LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER);l.setOrientation(LinearLayout.VERTICAL);l.setBackgroundColor(0xff122830);
 status=new TextView(this);status.setTextColor(0xfff4e9d7);status.setTextSize(23);status.setGravity(Gravity.CENTER);status.setText("CLASSIC CUE TOUR\nLoading bundled rooms and cues…");l.addView(status);setContentView(l);
 new Thread(()->{File tmp=new File(getFilesDir(),"classic-bundled-v1.tmp");File dest=new File(getFilesDir(),"classic-bundled-v1.zip");try{
  // Copy on each new launch to avoid relying on an outdated cached archive. No storage permissions.
  try(InputStream in=getAssets().open("classic-assets.zip");FileOutputStream out=new FileOutputStream(tmp)){byte[] b=new byte[65536];int n;long total=0;while((n=in.read(b))!=-1){total+=n;if(total>100L*1024*1024)throw new IOException("Unexpected asset archive size");out.write(b,0,n);}out.getFD().sync();}
  if(!tmp.renameTo(dest))throw new IOException("Cannot prepare bundled assets");
  ClassicAssets a=new ClassicAssets(this,dest);
  if(a.count()!=269){a.close();throw new IOException("Unexpected cue count");}
  runOnUiThread(()->{if(dead){try{a.close();}catch(Exception ignored){}return;}assets=a;game=new TourView(this,a);setContentView(game);immersive();game.resumeAudio();Log.i("CLASSIC","CLASSIC_IMPORT_OK cues="+a.count()+" rooms=7");Log.i("CLASSIC","STANDALONE_READY");});
 }catch(Exception ex){tmp.delete();Log.e("CLASSIC","Bundled assets failed",ex);runOnUiThread(()->{if(!dead)status.setText("Unable to load bundled assets: "+ex.getMessage());});}},"bundled-assets").start();
 }
 private void immersive(){getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);}
 @Override public void onWindowFocusChanged(boolean has){super.onWindowFocusChanged(has);if(has)immersive();}
 @Override protected void onResume(){super.onResume();if(game!=null)game.resumeAudio();}
 @Override protected void onPause(){if(game!=null)game.pauseAudio();super.onPause();}
 @Override protected void onDestroy(){dead=true;if(game!=null)game.close();if(assets!=null)try{assets.close();}catch(Exception ignored){}super.onDestroy();}
 @Override public void onBackPressed(){if(game==null||!game.goBack())super.onBackPressed();}
}
