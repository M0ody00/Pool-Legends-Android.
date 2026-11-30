package com.ahmednasr.velvetcuetour;
/** Original permanent equipment, not competitor assets or ratings. Stable IDs appended to legacy catalog. */
final class EquipmentSpec {
 static final int LEGACY=269, EXTRA=24, TOTAL=LEGACY+EXTRA;
 static final String[] FAMILIES={"Sovereign","Obsidian","Azure","Jade","Crimson","Ivory"};
 static final String[] FINISHES={"Classic","Inlay","Crown","Signature"};
 static final int[] HUES={0xffba883b,0xff3d4354,0xff285b9d,0xff246e53,0xff8a2536,0xffe1d3b3};
 static final String[] TABLES={"Royal Walnut","Midnight Sapphire","Emerald Club","Crimson Hall","Ivory Palace","Obsidian Pro","Copper Lounge","Arctic Steel","Violet Crown","Desert Amber","Ocean Pearl","Forest Prestige"};
 static final int[] FELTS={0xff286735,0xff244d83,0xff126c59,0xff922d42,0xffb69a58,0xff373b46,0xffa05b35,0xff477b88,0xff654494,0xffa58a38,0xff236c87,0xff405b37};
 static final int[] RAILS={0xff78502d,0xff2c3c5d,0xff173e31,0xff4d202a,0xffa99b7a,0xff27292f,0xff9d643b,0xff647b88,0xff3d294d,0xff946b37,0xff315361,0xff40472c};
 static final int[] METALS={0xffd7b55e,0xffadc8ea,0xffc5dbb1,0xffd6a56b,0xfff3dba0,0xffa8acb7,0xffe6a16e,0xffd3e3e9,0xffbd9ae3,0xffe6c17d,0xffc0e4e6,0xffc4bf82};
 static String name(int i){return FAMILIES[i/4]+" "+FINISHES[i%4];}
 static int rating(int i,int stat){int f=i/4,v=i%4;int[] base={72,74,76,78};return Math.min(94,base[stat]+v*3+Math.floorMod(f*7+stat*5,11));}
 static int time(int i){return 26+i%4*2+i/4%3;}
 static int table(int id){return Math.max(-1,Math.min(TABLES.length-1,id));}
 public static void main(String[] args){java.util.HashSet<String> names=new java.util.HashSet<>();int n=0;for(int i=0;i<EXTRA;i++){if(!names.add(name(i)))throw new AssertionError("duplicate");for(int j=0;j<4;j++){int r=rating(i,j);if(r<0||r>100)throw new AssertionError("rating");n++;}if(time(i)<25||time(i)>40)throw new AssertionError("time");n++;}for(int i=0;i<TABLES.length;i++){if(!names.add(TABLES[i])||(FELTS[i]>>>24)!=255||(RAILS[i]>>>24)!=255)throw new AssertionError("table");n++;}System.out.println("EQUIPMENT_SPEC_TESTS_PASSED="+n);}
}
