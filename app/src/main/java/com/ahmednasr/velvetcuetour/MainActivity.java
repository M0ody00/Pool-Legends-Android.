package com.ahmednasr.velvetcuetour;
import android.app.Activity;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import android.util.Log;
import java.io.*;
/** Standalone: reads the licensed asset archive packaged in this APK. No external app or file picker. */
public final class MainActivity extends Activity {
 private TourView game;private ClassicAssets assets;private TextView status;private volatile boolean dead;private Runnable unregisterBack;
 @Override public void onCreate(Bundle state){super.onCreate(state);setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);immersive();if(android.os.Build.VERSION.SDK_INT>=33)unregisterBack=Back33.register(this);
 LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER);l.setOrientation(LinearLayout.VERTICAL);l.setBackgroundColor(0xff122830);
 status=new TextView(this);status.setTextColor(0xfff4e9d7);status.setTextSize(23);status.setGravity(Gravity.CENTER);status.setText("CLASSIC CUE TOUR\nLoading bundled rooms and cues…");l.addView(status);setContentView(l);
 new Thread(()->{try{
  ClassicAssets a=new ClassicAssets(this,new File(getApplicationInfo().sourceDir));
  if(a.count()!=269){a.close();throw new IOException("Unexpected cue count");}
  runOnUiThread(()->{if(dead){try{a.close();}catch(Exception ignored){}return;}assets=a;game=new TourView(this,a);setContentView(game);immersive();game.resumeAudio();Log.i("CLASSIC","CLASSIC_IMPORT_OK cues="+a.count()+" rooms=7");Log.i("CLASSIC","STANDALONE_READY");});
 }catch(Exception ex){Log.e("CLASSIC","Bundled assets failed",ex);runOnUiThread(()->{if(!dead)status.setText("Unable to load bundled assets: "+ex.getMessage());});}},"bundled-assets").start();
 }
 private void immersive(){if(android.os.Build.VERSION.SDK_INT>=33){if(!Insets33.hide(getWindow()))legacyImmersive();}else legacyImmersive();}
 // Compatibility path for Android 6–12 and target SDK 30; preserve proven immersive behavior.
 @SuppressWarnings("deprecation") private void legacyImmersive(){getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);}
 private static final class Insets33{static boolean hide(Window w){WindowInsetsController c=w.getInsetsController();if(c==null)return false;w.setDecorFitsSystemWindows(false);c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);c.hide(WindowInsets.Type.systemBars());return true;}}
 private static final class Back33{static Runnable register(MainActivity a){android.window.OnBackInvokedDispatcher d=a.getOnBackInvokedDispatcher();android.window.OnBackInvokedCallback cb=()->{if(a.game==null||!a.game.goBack())a.finish();};d.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,cb);return ()->d.unregisterOnBackInvokedCallback(cb);}}
 @Override public void onWindowFocusChanged(boolean has){super.onWindowFocusChanged(has);if(has)immersive();}
 @Override protected void onResume(){super.onResume();if(game!=null)game.resumeAudio();}
 @Override protected void onPause(){if(game!=null)game.pauseAudio();super.onPause();}
 @Override protected void onDestroy(){dead=true;if(unregisterBack!=null){unregisterBack.run();unregisterBack=null;}if(game!=null)game.close();if(assets!=null)try{assets.close();}catch(Exception ignored){}super.onDestroy();}
 @Override protected void onActivityResult(int request,int result,android.content.Intent data){super.onActivityResult(request,result,data);if(request==404&&game!=null)game.exportResult(result==RESULT_OK&&data!=null?data.getData():null);}
 // Android <=32 back navigation fallback.
 @SuppressWarnings("deprecation") @Override public void onBackPressed(){if(game==null||!game.goBack())super.onBackPressed();}
}
