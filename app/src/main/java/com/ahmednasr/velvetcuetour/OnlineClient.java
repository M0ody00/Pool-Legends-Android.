package com.ahmednasr.velvetcuetour;
import android.os.Handler;
import android.os.Looper;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
/** User-configured HTTPS endpoint; loopback HTTP is only for local integration tests. */
public final class OnlineClient implements Closeable{
 public interface Callback{void result(Properties result,String error);}
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private final Handler main=new Handler(Looper.getMainLooper());
 public static String normalize(String raw)throws Exception{URI u=new URI(raw.trim());String host=u.getHost(),scheme=u.getScheme();if(host==null||u.getUserInfo()!=null||u.getQuery()!=null||u.getFragment()!=null||!(u.getPath().isEmpty()||u.getPath().equals("/")))throw new IllegalArgumentException("Use a server base URL");boolean loop="localhost".equalsIgnoreCase(host)||"127.0.0.1".equals(host);if(!"https".equalsIgnoreCase(scheme)&&!("http".equalsIgnoreCase(scheme)&&loop))throw new IllegalArgumentException("HTTPS required");return raw.trim().replaceAll("/+$","");}
 public void call(String url,Map<String,String> fields,Callback cb){worker.execute(()->{Properties result=null;String error=null;HttpURLConnection c=null;try{
  StringBuilder form=new StringBuilder();for(Map.Entry<String,String> a:fields.entrySet()){if(form.length()>0)form.append('&');form.append(URLEncoder.encode(a.getKey(),"UTF-8")).append('=').append(URLEncoder.encode(a.getValue(),"UTF-8"));}
  byte[] data=form.toString().getBytes("UTF-8");c=(HttpURLConnection)new URL(normalize(url)+"/v1/match").openConnection();c.setConnectTimeout(5000);c.setReadTimeout(15000);c.setInstanceFollowRedirects(false);c.setRequestMethod("POST");c.setRequestProperty("Content-Type","application/x-www-form-urlencoded");c.setDoOutput(true);c.setFixedLengthStreamingMode(data.length);try(OutputStream out=c.getOutputStream()){out.write(data);}
  int status=c.getResponseCode();InputStream stream=status==200?c.getInputStream():c.getErrorStream();if(stream==null)throw new IOException("HTTP "+status);ByteArrayOutputStream buf=new ByteArrayOutputStream();try(InputStream in=stream){byte[] chunk=new byte[4096];int n;while((n=in.read(chunk))!=-1){if(buf.size()+n>50000)throw new IOException("Response too large");buf.write(chunk,0,n);}}
  result=new Properties();result.load(new StringReader(buf.toString("UTF-8")));if(!"1".equals(result.getProperty("ok"))){error=result.getProperty("error","Server rejected request");result=null;}
 }catch(Exception e){error=e.getMessage()==null?"Connection failed":e.getMessage();}finally{if(c!=null)c.disconnect();}final Properties r=result;final String err=error;main.post(()->cb.result(r,err));});}
 public void close(){worker.shutdownNow();}
}
