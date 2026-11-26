package com.ahmednasr.velvetcuetour;
import android.app.Activity;
import android.content.*;
import android.util.Log;
import java.lang.ref.WeakReference;
/** Render thread owns the existing deterministic Java rules/physics. JNI exposes one bounded frame. */
public final class NativeBridge {
 private static final Engine e=new Engine();
 private static WeakReference<Activity> activity=new WeakReference<>(null);
 private static int opponent=1,difficulty=1; private static double wait=0;
 private static final float[] frame=new float[12+25*6]; private static boolean initialized=false; private static boolean resumeLive=false; private static int shooter=0,prePots=0; private static boolean humanShot=false; private static int skill=50;private static boolean resultCredited=false;private static int matchShots=0,matchPots=0,matchRoom=0,matchKind=0,matchLevel=0;private static double quickLeft=90;private static boolean rackPending=false;
 public static void attach(Activity a){activity=new WeakReference<>(a);android.content.SharedPreferences p=a.getSharedPreferences("classic_settings",0),old=a.getSharedPreferences("axmol_offline",0);if(!p.getBoolean("axmol_shared_profile_v1",false)){android.content.SharedPreferences.Editor edit=p.edit();if(!p.contains("coins"))edit.putInt("coins",old.getInt("credits",500));if(!p.contains("cue"))edit.putInt("cue",old.getInt("cue",0));StringBuilder fav=new StringBuilder();for(int i=0;i<269;i++){if(!p.contains("upgrade_"+i)&&old.contains("level_"+i))edit.putInt("upgrade_"+i,old.getInt("level_"+i,0));if(old.getBoolean("favorite_"+i,false))fav.append(i).append(",");}if(!p.contains("favorites"))edit.putString("favorites",fav.toString());edit.putBoolean("axmol_shared_profile_v1",true).apply();}}
 private static android.content.SharedPreferences profile(){Activity a=activity.get();return a==null?null:a.getSharedPreferences("classic_settings",0);}
 public static int profileEpoch(){return profileEpoch;}
 private static volatile int profileEpoch=0;
 public static void classicClosed(){profileEpoch++;}
 // Read only bounded local configuration; the delivery package never reads it.
 public static String devConfig(){
  Activity a=activity.get();if(a==null||!a.getPackageName().endsWith(".nextgen.dev"))return "";
  try{
   java.io.File d=a.getExternalFilesDir(null);if(d==null)return "";
   java.io.File f=new java.io.File(d,"rapid.properties");
   if(!f.isFile())return "";
   if(f.length()>4096)return "invalid=oversize";
   try(java.io.FileInputStream in=new java.io.FileInputStream(f);java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){
    byte[] buf=new byte[1024];int n;while((n=in.read(buf))!=-1){if(out.size()+n>4096)return "invalid=oversize";out.write(buf,0,n);}
    return out.toString("UTF-8");
   }
  }catch(java.io.IOException|SecurityException ex){Log.w("AXCUE","DEV_CONFIG_READ_FAILED",ex);return "invalid=read";}
 }
 public static void setMatchRoom(int room){matchRoom=Math.max(0,Math.min(6,room));}
 public static int matchRoom(){return matchRoom;}
 public static void reset(int mode,int opp,int diff){resetMode(mode,opp,diff,0,0);}
 public static void resetMode(int mode,int opp,int diff,int kind,int level){matchKind=Math.max(0,Math.min(8,kind));matchLevel=ClassicModeRules.level(matchKind,level);quickLeft=90;rackPending=false;resultCredited=false;matchShots=matchPots=0;if(mode!=8&&mode!=9&&mode!=10&&mode!=6&&mode!=3)mode=8;e.reset(mode);ClassicModeRules.setup(e,matchKind,matchLevel,day());opponent=opp;difficulty=Math.max(0,Math.min(3,diff));wait=0;initialized=true;resumeLive=true;humanShot=false;android.content.SharedPreferences prefs=prefs();skill=prefs==null?50:Math.max(0,Math.min(100,prefs.getInt("skill",50)));save();Log.i("AXCUE","NATIVE_MATCH mode="+e.mode);Log.i("AXCUE","CLASSIC_NATIVE_MODE kind="+matchKind+" level="+matchLevel);}
 public static int matchKind(){return matchKind;} public static int matchLevel(){return matchLevel;}
 public static int quickSeconds(){return (int)Math.ceil(Math.max(0,quickLeft));}
 public static float initialAim(){return ClassicModeRules.initialAngle(e,matchKind);}
 public static float initialSpin(){return ClassicModeRules.initialSpin(matchKind,matchLevel);}
 private static long day(){return System.currentTimeMillis()/86400000L;}
 public static int dailyClaimed(){android.content.SharedPreferences p=profile();return p!=null&&p.getLong("dailyClaim",-1)==day()?1:0;}
 public static int profileStat(int id){String[] keys={"wins","losses","shots","pots","career","trick","worldStage","bestStreak","potShots","quickBest"};android.content.SharedPreferences p=profile();return p==null||id<0||id>=keys.length?0:Math.max(0,p.getInt(keys[id],0));}
 public static String classicHistory(){android.content.SharedPreferences p=profile();return p==null?"":p.getString("history","");}
 public static void cycleAvatar(){android.content.SharedPreferences p=profile();if(p!=null){p.edit().putInt("avatar",(classicAvatar()+1)%2).apply();profileEpoch++;}}
 private static volatile String cueQuery="";public static String cueQuery(){return cueQuery;}
 public static void editNativeText(int kind){Activity a=activity.get();if(a==null)return;a.runOnUiThread(()->{android.widget.EditText input=new android.widget.EditText(a);input.setSingleLine(true);input.setText(kind==0?classicPlayer():cueQuery);new android.app.AlertDialog.Builder(a).setTitle(kind==0?"Player name":"Search cues").setView(input).setPositiveButton("OK",(d,which)->{String t=input.getText().toString().trim();if(kind==0){android.content.SharedPreferences p=profile();if(p!=null)p.edit().putString("playerName",t.isEmpty()?"Player":t.substring(0,Math.min(t.length(),22))).apply();}else cueQuery=t.substring(0,Math.min(t.length(),80));profileEpoch++;}).setNegativeButton("Cancel",null).show();});}
 public static void clearCueQuery(){cueQuery="";}
 
 public static float[] step(float dt){if(!initialized)reset(8,1,1);dt=Math.max(0,Math.min(.07f,dt));if(matchKind==3&&e.winner<0){quickLeft=Math.max(0,quickLeft-dt);if(!e.moving&&quickLeft<=0){e.winner=0;creditResult();resumeLive=false;clearSaved();rackPending=false;}else if(rackPending&&!e.moving){int t=e.turn,h=e.impacts,p=e.pockets;e.reset(8);e.turn=t;e.impacts=h;e.pockets=p;e.player=0;rackPending=false;save();}}if(e.moving){e.advance(dt);wait=0;if(!e.moving){Log.i("AXCUE","NATIVE_SHOT_SETTLED");ClassicModeRules.afterShot(e,matchKind);settled();if(matchKind==3){if(quickLeft<=0){e.winner=0;creditResult();}else if(e.remain(1)+e.remain(2)==0||!e.ball(8).live)rackPending=true;}if(e.winner<0)save();else{resumeLive=false;clearSaved();}}}else if(e.winner<0&&opponent==1&&e.player==1){wait+=dt;if(wait>.65){double[] a=e.cpu(difficulty);if(e.mode==10){Coach.Plan p=Coach.plan(e);if(p!=null){e.calledBall=p.ball;e.calledPocket=p.pocket;a[0]=p.angle;a[1]=p.power;}}shooter=e.player;prePots=e.pottedCount(shooter);humanShot=false;e.shoot(a[0],a[1],0,0);wait=0;}}else if(opponent==0&&e.winner<0)e.player=0;
 frame[0]=e.mode;frame[1]=e.player;frame[2]=e.moving?1:0;frame[3]=e.winner;frame[4]=e.openingPlacement()?1:0;frame[5]=e.ballInHand?1:0;frame[6]=(float)e.openingLimit();frame[7]=e.turn;frame[8]=(e.mode==3||e.mode==6)?e.score[0]:e.pottedCount(0);frame[9]=(e.mode==3||e.mode==6)?e.score[1]:e.pottedCount(1);frame[10]=e.impacts;frame[11]=e.pockets;
 java.util.Arrays.fill(frame,12,frame.length,0);float t=e.moving?(float)Math.max(0,Math.min(1,e.accumulator/Engine.STEP)):1;
 for(Engine.Ball b:e.balls){int i=12+b.id*6;frame[i]=b.live?1:0;frame[i+1]=(float)(b.prevX+(b.x-b.prevX)*t);frame[i+2]=(float)(b.prevY+(b.y-b.prevY)*t);frame[i+3]=(float)b.rotation;frame[i+4]=(float)b.z;frame[i+5]=e.potOwner[b.id]+1;}
 return frame;}
 public static boolean shoot(float a,float power,float sx,float sy){if(opponent==1&&e.player==1)return false;if(e.mode==10&&e.calledPocket<0)return false;shooter=e.player;prePots=e.pottedCount(shooter);boolean ok=e.shoot(a,power,sx,sy);if(ok){humanShot=true;matchShots++;android.content.SharedPreferences p=profile();if(p!=null)p.edit().putInt("shots",p.getInt("shots",0)+1).apply();Log.i("AXCUE","NATIVE_SHOT");}return ok;}
 public static boolean place(float x,float y){if(opponent==1&&e.player==1)return false;boolean ok=e.place(e.openingPlacement()?Math.min(e.openingLimit(),x):x,y);if(ok)Log.i("AXCUE","NATIVE_PLACE");return ok;}
 public static void callPocket(int i){if(i>=0&&i<6&&!e.moving){e.calledPocket=i;e.calledBall=e.low();}}
 public static float[] coach(){Coach.Plan p=Coach.plan(e);return p==null?new float[0]:new float[]{(float)p.angle,(float)p.power};}
 private static void settled(){
  android.content.SharedPreferences p=profile();int pots=0;for(int id:e.sunk)if(id>0&&e.ball(id)!=null&&!e.ball(id).live)pots++;
  matchPots+=pots;
  if(p!=null){
   android.content.SharedPreferences.Editor edit=p.edit();int xp=p.getInt("xp",0);
   if(humanShot&&(shooter==0||opponent==0)){xp+=pots*5;edit.putInt("pots",p.getInt("pots",0)+pots);if(pots>0)edit.putInt("potShots",p.getInt("potShots",0)+1);}
   edit.putInt("xp",xp).apply();
  }
  humanShot=false;if(e.winner>=0)creditResult();
 }
 private static void creditResult(){
  if(e.winner<0||resultCredited)return;resultCredited=true;android.content.SharedPreferences p=profile();if(p==null)return;
  boolean win=e.winner==0;int xp=p.getInt("xp",0),reward=ClassicModeRules.reward(matchKind,opponent,e.winner,matchPots,dailyClaimed()!=0);
  android.content.SharedPreferences.Editor edit=p.edit();
  if(opponent==1){if(win){xp+=50;int streak=p.getInt("streak",0)+1;edit.putInt("streak",streak).putInt("bestStreak",Math.max(streak,p.getInt("bestStreak",0))).putInt("wins",p.getInt("wins",0)+1);}else{xp+=10;edit.putInt("streak",0).putInt("losses",p.getInt("losses",0)+1);}}
  if(matchKind==1&&win)edit.putInt("career",ClassicModeRules.progress(p.getInt("career",0),matchLevel,7,true));
  if(matchKind==2&&win){xp+=25;edit.putInt("trick",ClassicModeRules.progress(p.getInt("trick",0),matchLevel,5,true));}
  if(matchKind==6&&win)edit.putInt("worldStage",ClassicModeRules.progress(p.getInt("worldStage",0),matchLevel,7,true));
  if(matchKind==3)edit.putInt("quickBest",Math.max(matchPots,p.getInt("quickBest",0)));
  if(matchKind==7&&reward>0)edit.putLong("dailyClaim",day());
  String[] names={"Moe's Pub","Rack n' Roll Bar","Slick Willie's","Chateau Billiard","Manhattan Sky Loft","Nine Ball Palace","Royal Snooker Club"};
  String title=matchKind==3?"QUICK FIRE":matchKind==7?"DAILY":names[matchRoom];
  StringBuilder history=new StringBuilder(title+" • "+(win?"WIN":"END")+" • "+matchPots+" pots / "+matchShots+" shots • +"+reward+" coins");
  String[] old=p.getString("history","").split("\\n");for(int i=0;i<Math.min(9,old.length);i++)if(!old[i].isEmpty())history.append("\n").append(old[i]);
  edit.putString("history",history.toString()).putInt("xp",xp).putInt("coins",Math.min(999999,credits()+reward)).apply();Log.i("AXCUE","CLASSIC_MODE_RESULT kind="+matchKind+" winner="+e.winner+" reward="+reward);
 }
 public static int credits(){android.content.SharedPreferences p=profile();return p==null?500:Math.max(0,p.getInt("coins",500));}
 public static int cueLevel(int id){android.content.SharedPreferences p=profile();return p==null||id<0||id>=269?0:Math.max(0,Math.min(5,p.getInt("upgrade_"+id,0)));}
 public static int upgrade(int id){android.content.SharedPreferences p=profile();if(p==null||id<0||id>=269)return -1;int level=cueLevel(id),cost=100*(level+1),balance=credits();if(level>=5||balance<cost)return -1;p.edit().putInt("upgrade_"+id,level+1).putInt("coins",balance-cost).apply();return level+1;}
 private static android.content.SharedPreferences prefs(){Activity a=activity.get();return a==null?null:a.getSharedPreferences("axmol_offline",0);}
 public static int loadSettings(){android.content.SharedPreferences p=prefs();return p==null?0:p.getInt("settings_v1",0);}
 public static void saveSettings(int value){android.content.SharedPreferences p=prefs();if(p!=null&&value>0&&value<=512)p.edit().putInt("settings_v1",value).apply();}
 public static int isFavorite(int id){android.content.SharedPreferences p=profile();if(p==null||id<0||id>=269)return 0;for(String n:p.getString("favorites","").split(","))if(n.equals(""+id))return 1;return 0;}
 public static void saveFavorite(int id,int value){android.content.SharedPreferences p=profile();if(p==null||id<0||id>=269)return;java.util.TreeSet<Integer> ids=new java.util.TreeSet<>();for(String n:p.getString("favorites","").split(","))try{int k=Integer.parseInt(n);if(k>=0&&k<269)ids.add(k);}catch(NumberFormatException ignored){}if(value!=0)ids.add(id);else ids.remove(id);StringBuilder s=new StringBuilder();for(int k:ids)s.append(k).append(",");p.edit().putString("favorites",s.toString()).apply();}
 private static void clearSaved(){android.content.SharedPreferences p=prefs();if(p!=null)p.edit().remove("state").remove("ledger").apply();}
 public static int loadCue(){android.content.SharedPreferences p=profile();return p==null?0:p.getInt("cue",0);}
 public static void saveCue(int id){android.content.SharedPreferences p=profile();if(p!=null&&id>=0&&id<269)p.edit().putInt("cue",id).apply();}
 public static void legacy(){legacyScreen(0);}
 public static void legacyScreen(int screen){Activity a=activity.get();if(a!=null&&(screen==0||screen==4||screen==5||screen==6||screen==7||screen==8||screen==9||screen==15||screen==16||screen==17||screen==19))a.runOnUiThread(()->a.startActivity(new Intent(a,MainActivity.class).putExtra("classicStartScreen",screen)));}
 public static String classicPlayer(){Activity a=activity.get();return a==null?"Player":a.getSharedPreferences("classic_settings",0).getString("playerName","Player");}
 public static int classicXP(){Activity a=activity.get();return a==null?0:Math.max(0,a.getSharedPreferences("classic_settings",0).getInt("xp",0));}
 public static int classicAvatar(){Activity a=activity.get();return a==null?0:a.getSharedPreferences("classic_settings",0).getInt("avatar",0)==1?1:0;}
 public static void save(){Activity a=activity.get();if(a!=null&&!e.moving&&initialized&&e.winner<0)a.getSharedPreferences("axmol_offline",0).edit().putString("state",MatchState.write(e)).putString("ledger",e.potLedger()).putInt("opponent",opponent).putInt("difficulty",difficulty).putInt("room",matchRoom).putInt("matchShots",matchShots).putInt("matchPots",matchPots).putInt("matchKind",matchKind).putInt("matchLevel",matchLevel).putFloat("quickLeft",(float)quickLeft).putBoolean("rackPending",rackPending).apply();}
 public static int resume(){if(resumeLive&&initialized&&e.winner<0)return opponent;Activity a=activity.get();if(a==null)return -1;try{android.content.SharedPreferences p=a.getSharedPreferences("axmol_offline",0);String s=p.getString("state","");if(s.isEmpty())return -1;MatchState.read(e,s);e.readPotLedger(p.getString("ledger",""));for(Engine.Ball b:e.balls){b.prevX=b.x;b.prevY=b.y;}opponent=p.getInt("opponent",1);difficulty=p.getInt("difficulty",1);matchRoom=Math.max(0,Math.min(6,p.getInt("room",0)));matchShots=p.getInt("matchShots",0);matchPots=p.getInt("matchPots",0);matchKind=Math.max(0,Math.min(8,p.getInt("matchKind",0)));matchLevel=ClassicModeRules.level(matchKind,p.getInt("matchLevel",0));quickLeft=Math.max(0,Math.min(90,p.getFloat("quickLeft",90)));rackPending=p.getBoolean("rackPending",false);resultCredited=false;initialized=true;resumeLive=e.winner<0;wait=0;return resumeLive?opponent:-1;}catch(Exception ex){return -1;}}
}
