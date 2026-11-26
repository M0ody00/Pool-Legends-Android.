package com.ahmednasr.velvetcuetour;
import java.util.Locale;
/** Portable authoritative snapshot shared by Android and headless server. */
public final class MatchState {
 private MatchState(){}
 public static String write(Engine e){
  StringBuilder s=new StringBuilder();s.append(e.mode).append(',').append(e.player).append(',').append(e.winner).append(',').append(e.turn).append(',').append(e.groups[0]).append(',').append(e.groups[1]).append(',').append(e.score[0]).append(',').append(e.score[1]).append(',').append(e.ballInHand?1:0).append(',').append(e.breakShot?1:0).append(',').append(e.snookerPhase).append(',').append(e.snookerNext);
  for(Engine.Ball b:e.balls)s.append(';').append(b.id).append(',').append(b.x).append(',').append(b.y).append(',').append(b.live?1:0).append(',').append(b.rotation);
  return s.toString();
 }
 public static void read(Engine e,String s){
  if(s==null||s.length()>10000)throw new IllegalArgumentException("snapshot");String[] rows=s.split(";"),h=rows[0].split(",");if(h.length!=12)throw new IllegalArgumentException("header");
  int mode=Integer.parseInt(h[0]);if(mode!=8&&mode!=9&&mode!=6&&mode!=10&&mode!=3)throw new IllegalArgumentException("mode");e.reset(mode);if(rows.length!=e.balls.size()+1)throw new IllegalArgumentException("ball count");
  e.player=Integer.parseInt(h[1]);e.winner=Integer.parseInt(h[2]);e.turn=Integer.parseInt(h[3]);e.groups[0]=Integer.parseInt(h[4]);e.groups[1]=Integer.parseInt(h[5]);e.score[0]=Integer.parseInt(h[6]);e.score[1]=Integer.parseInt(h[7]);e.ballInHand="1".equals(h[8]);e.breakShot="1".equals(h[9]);e.snookerPhase=Integer.parseInt(h[10]);e.snookerNext=Integer.parseInt(h[11]);
  if(e.player<0||e.player>1||e.winner< -1||e.winner>1)throw new IllegalArgumentException("turn");
  java.util.HashSet<Integer> ids=new java.util.HashSet<>();
  for(int i=1;i<rows.length;i++){String[] a=rows[i].split(",");if(a.length!=5)throw new IllegalArgumentException("ball");int id=Integer.parseInt(a[0]);Engine.Ball b=e.ball(id);if(b==null||!ids.add(id))throw new IllegalArgumentException("ball id");b.x=Double.parseDouble(a[1]);b.y=Double.parseDouble(a[2]);b.live="1".equals(a[3]);b.rotation=Double.parseDouble(a[4]);if(!Double.isFinite(b.x+b.y+b.rotation)||Math.abs(b.x)>2000||Math.abs(b.y)>2000)throw new IllegalArgumentException("ball bounds");}
 }
}
