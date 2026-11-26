package com.ahmednasr.velvetcuetour;
public final class EliteTuningTests {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  EliteTuning d=EliteTuning.parse("");check(d.cloth==0&&d.accent==0&&d.fps==0&&d.light==.55f&&d.shadow==.57f&&d.music==1f&&d.effects==1f&&d.lobby.isEmpty()&&d.texture.isEmpty());
  EliteTuning c=EliteTuning.parse("cloth=123456\naccent=ABCDEF\nfps=30\nlight=.8\nshadow=.2\nmusic=.4\neffects=.6\nlobby=lobby.png\ntexture=cloth.png");
  check(c.cloth==0xff123456&&c.accent==0xffabcdef&&c.fps==30&&c.light==.8f&&c.shadow==.2f&&c.music==.4f&&c.effects==.6f&&c.lobby.equals("lobby.png")&&c.texture.equals("cloth.png"));
  for(String s:new String[]{"fps=120","music=NaN","shadow=1.1","cloth=123","lobby=../bad.png","texture=http://x/a.png","light=.5\nlight=.6","bad=1","effects=Infinity"}){try{EliteTuning.parse(s);throw new AssertionError("Accepted "+s);}catch(IllegalArgumentException expected){}}
  check(EliteTuning.parse(EliteTuning.TEMPLATE).cloth==0);System.out.println("ELITE_TUNING_TESTS_PASSED");
 }
}
