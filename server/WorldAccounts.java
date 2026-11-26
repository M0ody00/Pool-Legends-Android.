package com.ahmednasr.velvetcuetour;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.io.*;
import java.util.*;
/** Small durable single-server account store. Account tokens are random, stored only as SHA-256 hashes. */
final class WorldAccounts {
 private final Path dir,file; private final Properties p=new Properties();
 WorldAccounts(Path dir)throws IOException{this.dir=dir;Files.createDirectories(dir);file=dir.resolve("accounts.properties");if(Files.isRegularFile(file))try(InputStream in=Files.newInputStream(file)){p.load(in);}}
 static String hash(String token){try{byte[] h=MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII));StringBuilder s=new StringBuilder();for(byte b:h)s.append(String.format(Locale.ROOT,"%02x",b&255));return s.toString();}catch(GeneralSecurityException x){throw new IllegalStateException(x);}}
 private String get(String id,String k,String def){return p.getProperty(id+"."+k,def);}
 private int num(String id,String k,int def){return Integer.parseInt(get(id,k,""+def));}
 private void set(String id,String k,Object value){p.setProperty(id+"."+k,String.valueOf(value));}
 private Set<String> ids(){Set<String> r=new HashSet<>();for(String k:p.stringPropertyNames())if(k.endsWith(".name"))r.add(k.substring(0,k.length()-5));return r;}
 private void persist()throws IOException{Path tmp=Files.createTempFile(dir,"accounts-",".tmp");try{try(OutputStream out=Files.newOutputStream(tmp)){p.store(out,"World accounts");}try{Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(tmp);}}
 static String week(){return LocalDate.now(ZoneOffset.UTC).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString();}
 synchronized String identify(String token){if(token==null||token.isEmpty())return "";if(!token.matches("[0-9a-f]{48}"))throw new SecurityException("Invalid account token");String id=hash(token);if(get(id,"name","").isEmpty())throw new SecurityException("Unknown account");return id;}
 String required(String token){String id=identify(token);if(id.isEmpty())throw new SecurityException("Account required");return id;}
 synchronized String register(String name)throws IOException{
  name=name==null?"":name.trim();if(!name.matches("[A-Za-z0-9 _.-]{1,22}"))throw new IllegalArgumentException("Use 1-22 letters, digits or spaces");
  Set<String> ids=ids();if(ids.size()>=10000)throw new IllegalArgumentException("Account capacity reached");for(String id:ids)if(get(id,"name","").equalsIgnoreCase(name))throw new IllegalArgumentException("Name already taken");
  String t=WorldServer.token(24),id=hash(t);set(id,"name",name);set(id,"rating",1000);set(id,"wins",0);set(id,"losses",0);persist();return "ok=1\naccountToken="+t+"\n"+summary(id);
 }
 synchronized int rating(String id){return num(id,"rating",1000);}
 String tier(int r){return r<900?"Bronze":r<1150?"Silver":r<1450?"Gold":r<1800?"Platinum":r<2200?"Master":"Grandmaster";}
 String summary(String id){return "name="+get(id,"name","")+"\nrating="+num(id,"rating",1000)+"\nwins="+num(id,"wins",0)+"\nlosses="+num(id,"losses",0)+"\nweekly="+weekly(id)+"\ntier="+tier(rating(id))+"\nclan="+get(id,"clan","")+"\n";}
 int weekly(String id){return week().equals(get(id,"week",""))?num(id,"weekwins",0):0;}
 synchronized String profile(String token){return "ok=1\n"+summary(required(token));}
 synchronized String cloudSave(String token,String blob)throws IOException{String id=required(token);if(blob==null||blob.length()>6000||!blob.matches("[A-Za-z0-9_=-]*"))throw new IllegalArgumentException("Invalid cloud save");byte[] data=Base64.getUrlDecoder().decode(blob);if(data.length>4096)throw new IllegalArgumentException("Cloud save too large");set(id,"cloud",blob);set(id,"cloudAt",System.currentTimeMillis());persist();return "ok=1\n";}
 synchronized String cloudLoad(String token){String id=required(token);return "ok=1\nblob="+get(id,"cloud","")+"\n";}
 synchronized String ranking(boolean weekly){ArrayList<String> all=new ArrayList<>(ids());all.sort((a,b)->{int d=Integer.compare(weekly?weekly(b):num(b,"rating",1000),weekly?weekly(a):num(a,"rating",1000));return d!=0?d:get(a,"name","").compareToIgnoreCase(get(b,"name",""));});StringBuilder out=new StringBuilder("ok=1\nweek=").append(week()).append('\n');for(int i=0;i<Math.min(10,all.size());i++){String id=all.get(i);out.append("row").append(i).append('=').append(i+1).append(" | ").append(get(id,"name","")).append(" | ").append(weekly?weekly(id):num(id,"rating",1000)).append(" | ").append(num(id,"wins",0)).append(" wins\n");}return out.toString();}
 synchronized String joinClan(String token,String name)throws IOException{String id=required(token);name=name==null?"":name.trim();if(!name.isEmpty()&&!name.matches("[A-Za-z0-9 _.-]{2,20}"))throw new IllegalArgumentException("Invalid clan name");if(!name.isEmpty()){int members=0;for(String q:ids())if(get(q,"clan","").equalsIgnoreCase(name)&&!q.equals(id))members++;if(members>=30)throw new IllegalArgumentException("Clan full");}set(id,"clan",name);persist();return "ok=1\n"+summary(id);}
 synchronized String clanRanking(){Map<String,Integer> totals=new TreeMap<>(String.CASE_INSENSITIVE_ORDER);for(String id:ids()){String name=get(id,"clan","");if(!name.isEmpty())totals.merge(name,weekly(id),Integer::sum);}ArrayList<String> names=new ArrayList<>(totals.keySet());names.sort((x,y)->Integer.compare(totals.get(y),totals.get(x)));StringBuilder out=new StringBuilder("ok=1\nweek=").append(week()).append('\n');for(int i=0;i<Math.min(10,names.size());i++){String n=names.get(i);out.append("row").append(i).append('=').append(i+1).append(" | ").append(n).append(" | ").append(totals.get(n)).append(" weekly wins\n");}return out.toString();}
 synchronized void result(String a,String b,int winner)throws IOException{if(a.isEmpty()||b.isEmpty()||a.equals(b)||winner<0||winner>1)return;String win=winner==0?a:b,lose=winner==0?b:a;int r1=num(win,"rating",1000),r2=num(lose,"rating",1000);int delta=Math.max(1,(int)Math.round(32*(1-1/(1+Math.pow(10,(r2-r1)/400.0)))));set(win,"rating",r1+delta);set(lose,"rating",Math.max(0,r2-delta));set(win,"wins",num(win,"wins",0)+1);set(lose,"losses",num(lose,"losses",0)+1);int ww=weekly(win);set(win,"week",week());set(win,"weekwins",ww+1);persist();}
}
