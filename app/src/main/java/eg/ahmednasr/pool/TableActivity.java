package eg.ahmednasr.pool;

import android.app.Activity;
import android.os.Bundle;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.media.MediaPlayer;
import android.view.*;
import android.os.SystemClock;
import android.util.Log;
import org.json.*;

public final class TableActivity extends Activity {
    Game view;
    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(128);getWindow().getDecorView().setSystemUiVisibility(5894);view=new Game(this);setContentView(view);}
    @Override protected void onPause(){view.active=false;view.save();view.audio();super.onPause();}
    @Override protected void onResume(){super.onResume();view.active=true;view.prev=0;view.audio();view.invalidate();}
    @Override protected void onDestroy(){if(view.music!=null)view.music.release();super.onDestroy();}
    static final class Game extends View{
        Match m=new Match();
        final Paint p=new Paint(3);
        final Path path=new Path();
        final SharedPreferences prefs;
        static final int[] BALL={0xfff5eee1,0xffeaba26,0xff375cb9,0xffcc423b,0xff7756a4,0xffe77829,0xff377655,0xff93413a,0xff17191d};
        static final int[][] CLOTH={{0xff398e70,0xff12523e},{0xff3d87ad,0xff194560},{0xffa24d57,0xff662835},{0xff4c8888,0xff1b5154},{0xff79638c,0xff433652},{0xff4f7294,0xff273853}};
        static final int[][] WOOD={{0xff9b6942,0xff462b20},{0xff705442,0xff322823},{0xff85513b,0xff3f2724},{0xff78706a,0xff393635},{0xff483836,0xff241d20},{0xff67402d,0xff352720}};
        static final String[] ROOMS={"The Corner Pub","Blue Parlor","Velvet Club","Harbor Room","Violet Hall","Skyline Loft"};
        static final String[] CUES={"Maple","Bamboo","Ebony","Dragon","Ivory","Copper"};
        static final int[] STICK={0xffa66c3c,0xffa49a4e,0xff353032,0xff922f37,0xffc4bdab,0xff9a684e};
        final int cream=0xfff1e7d0,gold=0xffe3bd78,muted=0xffb5afa3;
        int room,cue;boolean cpu,sound,active,aiming,powering;double angle,power=.62,accumulator;
        float scale,ox,oy;long prev,cpuAt,confirmUntil;MediaPlayer music;
        Game(Context c){super(c);prefs=c.getSharedPreferences("room",0);room=prefs.getInt("room",0);cue=prefs.getInt("cue",0);cpu=prefs.getBoolean("cpu",true);sound=prefs.getBoolean("sound",true);restore();setContentDescription("Pool Room billiards table");}
        void audio(){
            if(sound&&active){
                if(music==null){music=MediaPlayer.create(getContext(),R.raw.lounge);if(music!=null){music.setLooping(true);music.setVolume(.22f,.22f);}}
                if(music!=null&&!music.isPlaying())music.start();
            }else if(music!=null&&music.isPlaying())music.pause();
        }
        void save(){
            try{
                JSONObject o=new JSONObject();JSONArray balls=new JSONArray();
                for(int i=0;i<16;i++)balls.put(new JSONArray().put(m.x[i]).put(m.y[i]).put(m.vx[i]).put(m.vy[i]).put(m.down[i]));
                o.put("balls",balls).put("turn",m.turn).put("winner",m.winner).put("g",m.group[0]).put("shots",m.shots).put("rolling",m.rolling).put("first",m.first).put("pg",m.pocketGroup).put("sunk",m.sunk).put("rail",m.rail).put("legal",m.blackLegal).put("place",m.placement).put("status",m.status).put("angle",angle);
                prefs.edit().putInt("room",room).putInt("cue",cue).putBoolean("cpu",cpu).putBoolean("sound",sound).putString("state",o.toString()).apply();
            }catch(JSONException ignored){}
        }
        void restore(){
            try{
                JSONObject o=new JSONObject(prefs.getString("state",""));JSONArray a=o.getJSONArray("balls");
                for(int i=0;i<16;i++){JSONArray b=a.getJSONArray(i);m.x[i]=b.getDouble(0);m.y[i]=b.getDouble(1);m.vx[i]=b.getDouble(2);m.vy[i]=b.getDouble(3);m.down[i]=b.getBoolean(4);}
                m.turn=o.getInt("turn");m.winner=o.getInt("winner");m.group[0]=o.getInt("g");m.group[1]=m.group[0]==0?0:3-m.group[0];m.shots=o.getInt("shots");m.rolling=o.getBoolean("rolling");m.first=o.getInt("first");m.pocketGroup=o.getInt("pg");m.sunk=o.getInt("sunk");m.rail=o.getBoolean("rail");m.blackLegal=o.getBoolean("legal");m.placement=o.getBoolean("place");m.status=o.getString("status");angle=o.getDouble("angle");
            }catch(JSONException ignored){m=new Match();}
        }
        @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){scale=Math.min(w/1000f,h/600f);ox=(w-1000*scale)/2;oy=(h-600*scale)/2;}
        void color(int c){p.setShader(null);p.setColor(c);p.setStyle(Paint.Style.FILL);}
        void box(Canvas c,float x,float y,float w,float h,float r,int col){color(col);c.drawRoundRect(x,y,x+w,y+h,r,r,p);}
        void gradient(Canvas c,float x,float y,float w,float h,float r,int top,int bottom){color(-1);p.setShader(new LinearGradient(x,y,x+w*.28f,y+h,top,bottom,Shader.TileMode.CLAMP));c.drawRoundRect(x,y,x+w,y+h,r,r,p);p.setShader(null);}
        void disc(Canvas c,double x,double y,float r,int col){color(col);c.drawCircle((float)x,(float)y,r,p);}
        void line(Canvas c,double x,double y,double xx,double yy,float w,int col){color(col);p.setStrokeWidth(w);c.drawLine((float)x,(float)y,(float)xx,(float)yy,p);}
        void label(Canvas c,String text,float x,float y,float size,int col,boolean bold){color(col);p.setTextSize(size);p.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);c.drawText(text,x,y,p);}
        void poly(Canvas c,int col,float... a){color(col);path.reset();path.moveTo(a[0],a[1]);for(int i=2;i<a.length;i+=2)path.lineTo(a[i],a[i+1]);path.close();c.drawPath(path,p);}
        void table(Canvas c){
            box(c,57,77,886,471,25,0x90000000);gradient(c,57,72,886,472,23,0xffb48c61,0xff4a3429);
            gradient(c,60,75,880,466,22,WOOD[room][0],WOOD[room][1]);
            for(int i=0;i<4;i++){line(c,90,80+i*3,908,80+i*3,1,0x229f8068);line(c,90,529+i*2,908,529+i*2,1,0x228c735d);}
            gradient(c,82,97,836,426,10,CLOTH[room][0],CLOTH[room][1]);
            int edge=CLOTH[room][1];
            for(int a:new int[]{104,513}){poly(c,edge,a,96,a+383,96,a+374,106,a+9,106);poly(c,edge,a,524,a+383,524,a+374,514,a+9,514);}
            poly(c,edge,80,118,90,128,90,492,80,502);poly(c,edge,920,118,910,128,910,492,920,502);
            for(double[] q:Match.POCKET){disc(c,q[0],q[1],19,0xffb49765);disc(c,q[0],q[1],16,0xff27251f);disc(c,q[0],q[1]+1,13,0xff0d1211);}
            for(int i=1;i<8;i++)if(i!=4){float x=90+i*102.5f;for(int y:new int[]{87,533})poly(c,cream,x-3,y,x,y-2,x+3,y,x,y+2);}
            for(int i=1;i<4;i++)for(int x:new int[]{71,929})poly(c,cream,x-2,105+i*102,x,102+i*102,x+2,105+i*102,x,108+i*102);
        }
        void ball(Canvas c,int i){
            float x=(float)m.x[i],y=(float)m.y[i];boolean stripe=i>8;int tone=BALL[stripe?i-8:i];
            disc(c,x+1.7,y+2.3,9.4f,0x85000000);disc(c,x,y,9f,stripe?0xffe8e4d7:tone);
            if(stripe){c.save();path.reset();path.addCircle(x,y,9,Path.Direction.CW);c.clipPath(path);c.rotate(-24,x,y);box(c,x-10,y-5.8f,20,11.6f,0,tone);c.restore();}
            color(-1);p.setShader(new RadialGradient(x-3,y-4,16,new int[]{0x32ffffff,0x00ffffff,0x90000000},new float[]{0,.46f,1},Shader.TileMode.CLAMP));c.drawCircle(x,y,9,p);
            if(i>0){disc(c,x,y,4.5f,0xfff4eedf);label(c,String.valueOf(i),x-(i>9?3.6f:2),y+2.4f,6.5f,0xff191a19,true);}
            disc(c,x-3,y-4,1.4f,0xafffffff);
        }
        void drawCue(Canvas c){
            float x=(float)m.x[0],y=(float)m.y[0];c.save();c.translate(x,y);c.rotate((float)Math.toDegrees(angle));
            for(int j=14;j<165;j+=8)line(c,j,0,j+3,0,1.5f,0x90ffffff);
            float pull=powering?(float)power*38:0;c.translate(-pull,0);
            poly(c,0xff473325,-17,-1.6f,-181,-4,-181,4,-17,1.6f);
            poly(c,0xffecd19d,-18,-1.3f,-112,-2.6f,-112,2.6f,-18,1.3f);
            poly(c,STICK[cue],-112,-2.6f,-180,-3.6f,-180,3.6f,-112,2.6f);
            for(int j=0;j<5;j++){float t=-116-j*10;if(cue==1)line(c,t,-3,t,3,2,0xff685d39);else poly(c,gold,t,-2.8f,t-5,0,t,2.8f,t-2,0);}
            line(c,-18,0,-15,0,3,0xff75b5ce);c.restore();
        }
        String player(int i){return i==0?"Player 1":cpu?"Computer":"Player 2";}
        void drawUi(Canvas c){
            label(c,ROOMS[room],59,34,26,cream,true);
            label(c,m.winner>=0?player(m.winner)+" wins":player(m.turn)+" to shoot",59,56,16,gold,false);
            label(c,m.group[m.turn]==0?"Open table":m.group[m.turn]==1?"Solids":"Stripes",325,45,18,cream,true);
            String[] buttons={"Table","Cue",sound?"Music on":"Music off",cpu?"vs CPU":"2 players",confirmUntil>SystemClock.uptimeMillis()?"Confirm":"New rack"};
            for(int i=0;i<5;i++){int x=477+i*99;box(c,x,17,93,37,10,0xff263331);label(c,buttons[i],x+9,41,15,cream,true);}
            box(c,948,105,42,410,13,0xff293532);float h=(float)power*378;
            gradient(c,958,501-h,22,h,7,0xffe8c079,0xffab6d41);
            label(c,"PWR",949,99,14,gold,true);
            label(c,CUES[cue]+" cue",60,575,17,gold,true);
            String hint=m.winner>=0?"New rack to play again":m.rolling?"Balls in motion":m.placement?m.status:"Tap to aim · drag the power bar and release";
            label(c,hint,273,575,17,cream,false);
        }
        @Override protected void onDraw(Canvas c){
            long now=SystemClock.uptimeMillis();if(prev==0)prev=now;
            accumulator+=Math.min(.06,(now-prev)/1000.0);prev=now;
            boolean was=m.rolling;while(accumulator>=1.0/240){m.step(1.0/240);accumulator-=1.0/240;}
            if(was&&!m.rolling){save();Log.i("PoolRoom","Shot settled");}
            if(cpu&&m.turn==1&&m.winner<0&&!m.rolling){
                if(cpuAt==0)cpuAt=now+850;
                if(now>=cpuAt){if(m.placement){m.autoPlace();m.placement=false;}angle=m.cpuAngle();m.shoot(angle,.66);cpuAt=0;}
            }else cpuAt=0;
            c.drawColor(0xff111a19);c.save();c.translate(ox,oy);c.scale(scale,scale);table(c);
            if(!m.rolling&&!m.placement&&m.winner<0)drawCue(c);
            for(int i=0;i<16;i++)if(!m.down[i])ball(c,i);
            drawUi(c);c.restore();
            if(active&&(m.rolling||cpuAt!=0))postInvalidateOnAnimation();
        }
        void startNew(){m=new Match();angle=0;cpuAt=0;confirmUntil=0;save();}
        @Override public boolean onTouchEvent(android.view.MotionEvent e){
            float x=(e.getX()-ox)/scale,y=(e.getY()-oy)/scale;int action=e.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN){
                if(y<65&&x>=477&&x<969){int b=(int)((x-477)/99);
                    if(b==0)room=(room+1)%ROOMS.length;
                    if(b==1)cue=(cue+1)%CUES.length;
                    if(b==2){sound=!sound;audio();}
                    if(b==3)cpu=!cpu;
                    if(b==4){if(m.winner>=0||m.shots==0||SystemClock.uptimeMillis()<confirmUntil)startNew();else{confirmUntil=SystemClock.uptimeMillis()+3000;postInvalidateDelayed(3100);}}
                    save();
                }else if(!m.rolling&&m.winner<0&&(!cpu||m.turn==0)){
                    if(m.placement){if(m.place(x,y)){m.placement=false;m.status="Aim your next shot";save();}}
                    else if(x>=943&&y>=98&&y<=520)powering=true;
                    else if(x>=82&&x<=918&&y>=98&&y<=522)aiming=true;
                }
            }
            if(action==MotionEvent.ACTION_CANCEL){powering=false;aiming=false;}
            else if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_MOVE||action==MotionEvent.ACTION_UP){
                if(aiming&&Match.dist(x,y,m.x[0],m.y[0])>2)angle=Math.atan2(y-m.y[0],x-m.x[0]);
                if(powering)power=Math.max(.03,Math.min(1,(501-y)/378.0));
                if(action==MotionEvent.ACTION_UP){if(powering&&m.shoot(angle,power))Log.i("PoolRoom","Player shot "+m.shots);aiming=false;powering=false;}
            }
            invalidate();return true;
        }
    }
}
