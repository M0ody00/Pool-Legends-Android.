package com.ahmednasr.velvetcuetour;
import java.util.HashSet;
/** Immutable, bounded preview overrides. Defaults reproduce the original renderer. */
final class EliteTuning {
 final int cloth,accent,fps;final float light,shadow,music,effects;final String lobby,texture;
 EliteTuning(int c,int a,int f,float l,float s,float m,float e,String b,String t){cloth=c;accent=a;fps=f;light=l;shadow=s;music=m;effects=e;lobby=b;texture=t;}
 static final EliteTuning DEFAULT=new EliteTuning(0,0,0,.55f,.57f,1f,1f,"","");
 static final String TEMPLATE="# Preview only; blank file restores original.\n# cloth=285B46\n# accent=E8BC70\nlight=0.55\nshadow=0.57\nmusic=1\neffects=1\nfps=0\n# lobby=lobby.png\n# texture=cloth.png\n";
 static EliteTuning parse(String raw){
  if(raw.length()>4096)throw new IllegalArgumentException("Config exceeds 4096 characters");
  int c=0,a=0,f=0;float l=.55f,s=.57f,m=1,e=1;String b="",t="";HashSet<String> seen=new HashSet<>();
  for(String line:raw.split("\\r?\\n")){
   line=line.trim();if(line.isEmpty()||line.startsWith("#"))continue;
   int i=line.indexOf('=');if(i<1)throw new IllegalArgumentException("Expected key=value");
   String k=line.substring(0,i).trim(),v=line.substring(i+1).trim();
   if(!seen.add(k))throw new IllegalArgumentException("Duplicate key: "+k);
   switch(k){
    case "cloth":c=color(v);break;case "accent":a=color(v);break;
    case "light":l=unit(v);break;case "shadow":s=unit(v);break;
    case "music":m=unit(v);break;case "effects":e=unit(v);break;
    case "fps":if(!v.equals("0")&&!v.equals("30")&&!v.equals("60"))throw new IllegalArgumentException("fps must be 0, 30 or 60");f=Integer.parseInt(v);break;
    case "lobby":b=image(v);break;case "texture":t=image(v);break;
    default:throw new IllegalArgumentException("Unknown setting: "+k);
   }
  }
  return new EliteTuning(c,a,f,l,s,m,e,b,t);
 }
 private static int color(String s){if(!s.matches("[0-9a-fA-F]{6}"))throw new IllegalArgumentException("Color must be RRGGBB");return 0xff000000|Integer.parseInt(s,16);}
 private static float unit(String s){float x=Float.parseFloat(s);if(Float.isNaN(x)||Float.isInfinite(x)||x<0||x>1)throw new IllegalArgumentException("Value must be 0..1");return x;}
 private static String image(String s){if(s.isEmpty())return s;if(!s.matches("[A-Za-z0-9_-]{1,48}\\.png"))throw new IllegalArgumentException("Use local PNG basename");return s;}
}
