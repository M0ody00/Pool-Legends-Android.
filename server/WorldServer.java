package com.ahmednasr.velvetcuetour;
import com.sun.net.httpserver.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.io.*;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.*;
/** Self-hostable authoritative private-room and quick-match prototype. Put behind HTTPS reverse proxy. */
public final class WorldServer {
 static final SecureRandom RNG=new SecureRandom();
 static final ConcurrentHashMap<String,Room> ROOMS=new ConcurrentHashMap<>();
 static final int MAX_ROOMS=256; static WorldAccounts accounts;
 static final long TTL=2*60*60*1000L;
 static final String[] CHAT={"Good luck","Nice shot","Well played","Thanks","Good game"};
 static final Map<String,Rate> RATES=new HashMap<>();
 static class Rate{long at=System.currentTimeMillis();int n;}
 static synchronized boolean allow(String ip){long now=System.currentTimeMillis();if(RATES.size()>4096)RATES.entrySet().removeIf(x->now-x.getValue().at>60000);if(RATES.size()>=4096&&!RATES.containsKey(ip))return false;Rate r=RATES.computeIfAbsent(ip,k->new Rate());if(now-r.at>=60000){r.at=now;r.n=0;}return ++r.n<=240;}
 static final ArrayDeque<String> REPORTS=new ArrayDeque<>();
 static synchronized void report(String room,int seat,String reason){if(REPORTS.size()>=500)REPORTS.removeFirst();REPORTS.addLast(System.currentTimeMillis()+" "+room+" seat="+seat+" "+reason);}
 
 static String token(int n){byte[] b=new byte[n];RNG.nextBytes(b);StringBuilder s=new StringBuilder();for(byte x:b)s.append(String.format(Locale.ROOT,"%02x",x&255));return s.toString();}
 static class Room{
  final Engine e=new Engine();final String code=token(4).toUpperCase(Locale.ROOT),a=token(24);String b="",before="",event="",accountA="",accountB="";boolean quick,recorded,watchable;String chat="";long chatRev=0,chatAtA=0,chatAtB=0;long rev=0,deadline=0,notBefore=0,touched=System.currentTimeMillis(); final long created=touched;
  Room(boolean quick,String account){this.quick=quick;accountA=account;e.reset(8);}
  synchronized String watch(){if(!watchable||!ready())throw new SecurityException("Spectators not enabled");timeout();return response(-1,false);}
  boolean compatible(String account){if(account.isEmpty()!=accountA.isEmpty())return false;if(account.isEmpty())return true;int gap=(int)Math.min(800,150+(System.currentTimeMillis()-created)/200);return !account.equals(accountA)&&Math.abs(accounts.rating(account)-accounts.rating(accountA))<=gap;}
  boolean ready(){return !b.isEmpty();}
  int seat(String t){if(java.security.MessageDigest.isEqual(a.getBytes(StandardCharsets.US_ASCII),t.getBytes(StandardCharsets.US_ASCII)))return 0;if(!b.isEmpty()&&java.security.MessageDigest.isEqual(b.getBytes(StandardCharsets.US_ASCII),t.getBytes(StandardCharsets.US_ASCII)))return 1;return -1;}
  synchronized String join(String account){if(!account.isEmpty()&&account.equals(accountA))throw new IllegalArgumentException("Cannot play against your own account");if(ready())throw new IllegalArgumentException("Room full");b=token(24);accountB=account;rev++;deadline=System.currentTimeMillis()+30000;touched=System.currentTimeMillis();return response(1,true);}
  void timeout(){long now=System.currentTimeMillis();if(ready()&&e.winner<0&&deadline>0&&now>=deadline){e.timeout();before="";event="";rev++;notBefore=0;deadline=now+30000;}}
  String response(int seat,boolean credentials){long now=System.currentTimeMillis();StringBuilder s=new StringBuilder("ok=1\nroom=").append(code).append("\nseat=").append(seat).append("\nrev=").append(rev).append("\nready=").append(ready()?1:0).append("\nwait=").append(Math.max(0,notBefore-now)).append("\nseconds=").append(ready()?Math.max(0,(deadline-Math.max(now,notBefore)+999)/1000):30).append("\nstate=").append(MatchState.write(e)).append("\nbefore=").append(before).append("\nevent=").append(event).append("\nchatRev=").append(chatRev).append("\nchat=").append(chat).append("\nwatchable=").append(watchable?1:0).append("\npotLedger=").append(e.potLedger()).append("\nranked=").append(quick&&!accountA.isEmpty()&&!accountB.isEmpty()?1:0).append('\n');if(credentials)s.append("token=").append(seat==0?a:b).append('\n');return s.toString();}
  synchronized String action(Map<String,String> f){
   int seat=seat(f.getOrDefault("token",""));if(seat<0)throw new SecurityException("Invalid session");touched=System.currentTimeMillis();timeout();String op=f.getOrDefault("op","");
   if(op.equals("state"))return response(seat,false);
   if(op.equals("spectators")){if(seat!=0||quick)throw new SecurityException("Host only");watchable="1".equals(f.get("enabled"));return response(seat,false);}
   if(op.equals("chat")){int id=Integer.parseInt(f.getOrDefault("id","-1"));long now=System.currentTimeMillis();if(id<0||id>=CHAT.length||now-(seat==0?chatAtA:chatAtB)<2500)throw new IllegalArgumentException("Chat rate or preset");if(seat==0)chatAtA=now;else chatAtB=now;chat="P"+(seat+1)+": "+CHAT[id];chatRev++;return response(seat,false);}
   if(op.equals("report")){String reason=f.getOrDefault("reason","");if(!Set.of("abuse","suspected-cheating","disconnect").contains(reason))throw new IllegalArgumentException("Invalid report reason");WorldServer.report(code,seat,reason);return response(seat,false);}
   if(!ready()||e.winner>=0||e.player!=seat||System.currentTimeMillis()<notBefore)throw new IllegalArgumentException("Not your turn");
   if(Long.parseLong(f.getOrDefault("rev","-1"))!=rev)throw new IllegalArgumentException("Stale turn");
   if(op.equals("place")){double x=num(f,"x"),y=num(f,"y");if(x<Engine.L||x>Engine.R||y<Engine.T||y>Engine.B||!e.place(x,y))throw new IllegalArgumentException("Illegal placement");before=event="";rev++;return response(seat,false);}
   if(!op.equals("shot"))throw new IllegalArgumentException("Unknown action");double angle=num(f,"angle"),power=num(f,"power"),sx=num(f,"sx"),sy=num(f,"sy");
   if(Math.abs(angle)>Math.PI*2||power<.008||power>1||Math.hypot(sx,sy)>1.000001)throw new IllegalArgumentException("Invalid shot");
   before=MatchState.write(e);if(!e.shoot(angle,power,sx,sy))throw new IllegalArgumentException("Shot rejected");event=angle+","+power+","+sx+","+sy;
   int steps=0;while(e.moving&&steps<11000){e.step(Engine.STEP);steps++;}if(e.moving)throw new IllegalStateException("Simulation limit");if(e.winner>=0&&!recorded){recorded=true;if(quick)try{accounts.result(accountA,accountB,e.winner);}catch(IOException ex){System.err.println("Unable to persist ranked result");}}long now=System.currentTimeMillis();notBefore=now+Math.min(45000,Math.round(1000*steps*Engine.STEP));deadline=notBefore+30000;rev++;return response(seat,false);
  }
 }
 static double num(Map<String,String> f,String k){double d=Double.parseDouble(f.getOrDefault(k,"NaN"));if(!Double.isFinite(d))throw new IllegalArgumentException("Invalid "+k);return d;}
 static Map<String,String> form(HttpExchange ex)throws IOException{String type=ex.getRequestHeaders().getFirst("Content-Type");if(type==null||!type.startsWith("application/x-www-form-urlencoded"))throw new IllegalArgumentException("Form required");byte[] b=ex.getRequestBody().readNBytes(8193);if(b.length>8192)throw new IllegalArgumentException("Request too large");Map<String,String> f=new HashMap<>();for(String p:new String(b,StandardCharsets.UTF_8).split("&")){String[] a=p.split("=",2);if(a.length==2)f.put(URLDecoder.decode(a[0],StandardCharsets.UTF_8),URLDecoder.decode(a[1],StandardCharsets.UTF_8));}return f;}
 static synchronized String create(boolean quick,String account){
  long now=System.currentTimeMillis();ROOMS.entrySet().removeIf(x->now-x.getValue().touched>TTL);
  if(quick)for(Room room:ROOMS.values())if(room.quick&&!room.ready()&&room.compatible(account))try{return room.join(account);}catch(IllegalArgumentException ignored){}
  if(ROOMS.size()>=MAX_ROOMS)throw new IllegalArgumentException("Server busy");Room r;do{r=new Room(quick,account);}while(ROOMS.putIfAbsent(r.code,r)!=null);return r.response(0,true);
 }
 static void send(HttpExchange ex,int code,String s)throws IOException{byte[] b=s.getBytes(StandardCharsets.UTF_8);ex.getResponseHeaders().set("Content-Type","text/plain; charset=utf-8");ex.getResponseHeaders().set("Cache-Control","no-store");ex.getResponseHeaders().set("X-Content-Type-Options","nosniff");ex.sendResponseHeaders(code,b.length);try(OutputStream o=ex.getResponseBody()){o.write(b);}finally{ex.close();}}
 static void handle(HttpExchange ex)throws IOException{try{if(!allow(ex.getRemoteAddress().getAddress().getHostAddress())){send(ex,429,"ok=0\nerror=Rate limit\n");return;}if(!"POST".equals(ex.getRequestMethod())){send(ex,405,"ok=0\nerror=POST required\n");return;}Map<String,String> f=form(ex);String op=f.getOrDefault("op","");String result;String at=f.getOrDefault("accountToken","");if(op.equals("register"))result=accounts.register(f.get("name"));else if(op.equals("account"))result=accounts.profile(at);else if(op.equals("cloudSave"))result=accounts.cloudSave(at,f.get("blob"));else if(op.equals("cloudLoad"))result=accounts.cloudLoad(at);else if(op.equals("ranking"))result=accounts.ranking(false);else if(op.equals("league"))result=accounts.ranking(true);else if(op.equals("clan"))result=accounts.joinClan(at,f.get("name"));else if(op.equals("clans"))result=accounts.clanRanking();else if(op.equals("create"))result=create(false,accounts.identify(at));else if(op.equals("quick"))result=create(true,accounts.identify(at));else{Room r=ROOMS.get(f.getOrDefault("room","").toUpperCase(Locale.ROOT));if(r==null)throw new IllegalArgumentException("Room not found");result=op.equals("join")?r.join(accounts.identify(at)):op.equals("watch")?r.watch():r.action(f);}send(ex,200,result);}catch(SecurityException err){send(ex,403,"ok=0\nerror=Invalid session\n");}catch(IllegalArgumentException err){send(ex,400,"ok=0\nerror="+err.getMessage().replace('\n',' ')+"\n");}catch(Exception err){send(ex,500,"ok=0\nerror=Server error\n");}}
 public static void main(String[] a)throws Exception{accounts=new WorldAccounts(java.nio.file.Paths.get(System.getenv().getOrDefault("WORLD_DATA","world-data")));String bind=System.getenv().getOrDefault("BIND","127.0.0.1");int port=Integer.parseInt(System.getenv().getOrDefault("PORT","8080"));HttpServer s=HttpServer.create(new InetSocketAddress(bind,port),64);s.createContext("/v1/match",WorldServer::handle);s.setExecutor(new ThreadPoolExecutor(8,8,30,TimeUnit.SECONDS,new ArrayBlockingQueue<Runnable>(128),new ThreadPoolExecutor.CallerRunsPolicy()));s.start();System.out.println("WORLD_SERVER_READY "+bind+":"+port);}
}
