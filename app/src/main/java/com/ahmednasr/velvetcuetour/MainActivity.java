package com.ahmednasr.velvetcuetour;
import android.app.Activity;
import android.os.Bundle;
import android.view.*;
import android.util.Log;
import android.content.SharedPreferences;
import android.widget.*;
import java.io.*;
/** Vendor-safe launch: the game can recover with a software renderer if hardware startup fails. */
public final class MainActivity extends Activity {
 private TourView game;private ClassicAssets assets;private PoolSplash splash;private volatile boolean dead;
 private boolean safeRenderer,firstFrame,failed,loading=true,resumed,importBusy;
 private SharedPreferences boot;
 @Override public void onCreate(Bundle state){
  super.onCreate(state);boot=getSharedPreferences("imperial_boot",MODE_PRIVATE);
  safeRenderer=getIntent().getBooleanExtra("imperial_compat",false)||boot.getBoolean("compat_renderer",false)||boot.getBoolean("launch_pending",false);
  boot.edit().putBoolean("launch_pending",true).commit();
  Log.i("VISUAL","BOOT_API "+android.os.Build.VERSION.SDK_INT+" "+android.os.Build.MANUFACTURER+" "+android.os.Build.MODEL+" compat="+safeRenderer);
  setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  try{WindowManager.LayoutParams p=getWindow().getAttributes();p.preferredRefreshRate=60f;getWindow().setAttributes(p);}catch(RuntimeException ex){Log.w("VISUAL","Refresh preference unavailable",ex);}
  immersive();
  try{splash=new PoolSplash(this);if(safeRenderer)splash.setLayerType(View.LAYER_TYPE_SOFTWARE,null);setContentView(splash);Log.i("VISUAL","POOL_SPLASH_START");}
  catch(RuntimeException|LinkageError|OutOfMemoryError ex){showFailure("Splash",ex);return;}
  new Thread(()->{try{
   ClassicAssets a=new ClassicAssets(this,new File(getApplicationInfo().sourceDir),progress->runOnUiThread(()->{if(!dead&&!failed)splash.progress(progress);}));
   if(a.count()<EquipmentSpec.TOTAL){a.close();throw new IOException("Unexpected cue count");}
   runOnUiThread(()->{if(dead||failed){try{a.close();}catch(Exception ignored){}return;}assets=a;try{
    game=new TourView(this,a);if(safeRenderer)game.setLayerType(View.LAYER_TYPE_SOFTWARE,null);
    splash.ready(()->{if(dead||failed)return;try{setContentView(game);immersive();if(resumed)game.resumeAudio();Log.i("CLASSIC","CLASSIC_IMPORT_OK cues="+a.count()+" rooms=7");Log.i("CLASSIC","STANDALONE_READY");}catch(RuntimeException|LinkageError|OutOfMemoryError ex){showFailure("Game activation",ex);}});
   }catch(RuntimeException|LinkageError|OutOfMemoryError ex){showFailure("Game initialization",ex);}});
  }catch(Exception|LinkageError|OutOfMemoryError ex){runOnUiThread(()->{if(!dead)showFailure("Asset loading",ex);});}},"bundled-assets").start();
 }
 void rendered(){if(firstFrame||dead||failed)return;firstFrame=true;loading=false;boot.edit().putBoolean("launch_pending",false).apply();Log.i("VISUAL","COMPAT_FIRST_FRAME renderer="+(safeRenderer?"software":"hardware"));}
 void simulationFailure(Throwable ex){showFailure("Simulation",ex);}
 void renderFailure(Throwable ex){if(dead||failed)return;Log.e("VISUAL","Game render failure",ex);if(!safeRenderer&&ex instanceof RuntimeException){safeRenderer=true;boot.edit().putBoolean("compat_renderer",true).apply();game.setLayerType(View.LAYER_TYPE_SOFTWARE,null);game.invalidate();Log.w("VISUAL","COMPAT_RENDERER_FALLBACK");}else showFailure("Game rendering",ex);}
 private void showFailure(String stage,Throwable ex){if(dead||failed)return;failed=true;loading=false;Log.e("VISUAL","COMPAT_LAUNCH_FAILURE "+stage,ex);boot.edit().putBoolean("launch_pending",false).apply();if(game!=null)try{game.pauseAudio();}catch(RuntimeException ignored){}if(assets!=null)assets.trimMemory();LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setGravity(Gravity.CENTER);panel.setPadding(24,16,24,16);panel.setBackgroundColor(0xff16120e);TextView info=new TextView(this);info.setTextColor(0xffffdda0);info.setTextSize(17);info.setGravity(Gravity.CENTER);info.setText("POOL IMPERIAL\nUnable to start safely / تعذر التشغيل\n"+stage+" • "+ex.getClass().getSimpleName()+"\nAndroid "+android.os.Build.VERSION.SDK_INT+" • "+android.os.Build.MODEL+"\n"+String.valueOf(ex.getMessage()));panel.addView(info);Button retry=new Button(this);retry.setText("Retry compatible renderer / إعادة المحاولة");retry.setOnClickListener(v->{boot.edit().putBoolean("compat_renderer",true).putBoolean("launch_pending",false).commit();recreate();});panel.addView(retry);File localPack=new File(getFilesDir(),LocalEquipmentPack.NAME);if(localPack.isFile()){Button reset=new Button(this);reset.setText("Disable imported pack / تعطيل المعدات المستوردة");reset.setOnClickListener(v->{File disabled=new File(getFilesDir(),LocalEquipmentPack.NAME+".disabled");if(localPack.renameTo(disabled)){recreate();}else Toast.makeText(this,"Unable to disable pack",Toast.LENGTH_LONG).show();});panel.addView(reset);}setContentView(panel);}
 // Target SDK 30 uses the established fullscreen behavior even on recent HyperOS.
 @SuppressWarnings("deprecation") private void immersive(){try{getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);}catch(RuntimeException ex){Log.w("VISUAL","Fullscreen unavailable",ex);}}
 @Override public void onWindowFocusChanged(boolean has){super.onWindowFocusChanged(has);if(has)immersive();}
 @Override protected void onResume(){super.onResume();resumed=true;if(game!=null&&firstFrame&&!failed)game.resumeAudio();}
 @Override protected void onPause(){resumed=false;if(game!=null&&!failed)game.pauseAudio();super.onPause();}
 @SuppressWarnings("deprecation") @Override public void onTrimMemory(int level){super.onTrimMemory(level);if(level>=android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW&&assets!=null)assets.trimMemory();}
 @Override protected void onDestroy(){dead=true;if(loading&&boot!=null)boot.edit().putBoolean("launch_pending",false).apply();if(game!=null)try{game.close();}catch(RuntimeException ex){Log.w("VISUAL","Game cleanup",ex);}if(assets!=null)try{assets.close();}catch(Exception ignored){}super.onDestroy();}
 void chooseEquipmentPack(){if(importBusy||loading||failed)return;if(assets!=null&&assets.zip.getEntry(ImportedEquipment.PREFIX+"catalog.json")!=null){Toast.makeText(this,"This build already has an embedded equipment pack",Toast.LENGTH_LONG).show();return;}new android.app.AlertDialog.Builder(this).setTitle("Import equipment / استيراد المعدات").setMessage("Choose an approved Imperial equipment ZIP. Only images and catalog data are imported; no APK code. Existing imported IDs must be retained.").setPositiveButton("Choose ZIP",(d,w)->{try{android.content.Intent i=new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);i.addCategory(android.content.Intent.CATEGORY_OPENABLE);i.setType("*/*");startActivityForResult(i,405);}catch(RuntimeException ex){Toast.makeText(this,"File picker unavailable",Toast.LENGTH_LONG).show();}}).setNegativeButton("Cancel",null).show();}
 void installEquipment(android.net.Uri uri){if(importBusy||uri==null)return;importBusy=true;Toast.makeText(this,"Validating equipment pack…",Toast.LENGTH_SHORT).show();new Thread(()->{File target=new File(getFilesDir(),LocalEquipmentPack.NAME);File tmp=null;String failure=null;try{tmp=File.createTempFile("equipment-",".tmp",getFilesDir());try(InputStream in=getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(tmp)){if(in==null)throw new IOException("Cannot open pack");long total=0;byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1){total+=n;if(total>LocalEquipmentPack.LIMIT)throw new IOException("Pack too large");out.write(b,0,n);}out.getFD().sync();}LocalEquipmentPack.validate(tmp,target);if(!tmp.renameTo(target))throw new IOException("Could not install pack");Log.i("VISUAL","LOCAL_EQUIPMENT_INSTALLED");}catch(Exception|OutOfMemoryError ex){failure=String.valueOf(ex.getMessage());Log.w("VISUAL","Equipment import rejected",ex);}finally{if(tmp!=null&&tmp.exists()&&!tmp.delete())Log.w("VISUAL","Temporary import cleanup failed");}final String error=failure;runOnUiThread(()->{if(dead)return;importBusy=false;if(error==null){Toast.makeText(this,"Equipment imported / تم استيراد المعدات",Toast.LENGTH_LONG).show();recreate();}else new android.app.AlertDialog.Builder(this).setTitle("Import rejected").setMessage(error).setPositiveButton("OK",null).show();});},"equipment-import").start();}
 @Override protected void onActivityResult(int request,int result,android.content.Intent data){super.onActivityResult(request,result,data);if(request==404&&game!=null)game.exportResult(result==RESULT_OK&&data!=null?data.getData():null);else if(request==405&&result==RESULT_OK&&data!=null)installEquipment(data.getData());}
 @SuppressWarnings("deprecation") @Override public void onBackPressed(){if(game==null||failed||!game.goBack())super.onBackPressed();}
}
