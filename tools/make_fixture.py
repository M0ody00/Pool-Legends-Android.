# Synthetic non-Geewa fixture. Exercises parsing and all 269 cue slots in CI.
import struct,zlib,plistlib,pathlib,subprocess,os,wave
root=pathlib.Path("work/fixture");hd=root/"assets/Graphics/hd";hd.mkdir(parents=True,exist_ok=True)
def png(w,h):
 def c(tag,b):return struct.pack(">I",len(b))+tag+b+struct.pack(">I",zlib.crc32(tag+b)&0xffffffff)
 return b"\x89PNG\r\n\x1a\n"+c(b"IHDR",struct.pack(">IIBBBBB",w,h,8,6,0,0,0))+c(b"IDAT",zlib.compress((b"\0"+bytes([90,130,100,255])*w)*h))+c(b"IEND",b"")
for i in range(269):(hd/("cue_basic.png" if i==0 else f"cue_test{i:03}.png")).write_bytes(png(12,180))
rooms=["moesPub","rackAndRollBar","slickWilliesPoolHall","chateauBilliard","manhattanSkyloft","nineBallPalace","royalSnookerClub"]
parts=["backgroundBlur","cloth","tableHorizontal","tableHorizontalBottom","tableVertical","tableVerticalRight","tableCorner","tableCornerTopRight","tableCornerBottomLeft","tableCornerBottomRight","cushion01","pocketOutline01","pocket"]
for room in rooms:
 (hd/(room+"_MenuImage.png")).write_bytes(png(64,64))
 stem="levels-"+room+"-game";rgba=bytes([90,130,100,255])*64*64
 header=struct.pack("<13I",52,64,64,0,0x8012,len(rgba),32,255,65280,16711680,4278190080,0x21525650,1)
 pvr=header+rgba;(hd/(stem+".pvr.ccz")).write_bytes(b"CCZ!"+struct.pack(">HHII",0,2,0,len(pvr))+zlib.compress(pvr))
 frames={part+"_"+room+".png":{"frame":"{{0,0},{64,64}}","rotated":False,"sourceColorRect":"{{0,0},{64,64}}","sourceSize":"{64,64}","offset":"{0,0}"} for part in parts}
 (hd/(stem+".plist")).write_bytes(plistlib.dumps({"frames":frames,"metadata":{"format":2}}))
# Sound files are deliberately omitted; the importer tolerates optional audio.
(root/"AndroidManifest.xml").write_text('<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="com.geewa.PLTMobile"><uses-sdk android:minSdkVersion="23" android:targetSdkVersion="32"/><application android:label="Synthetic import fixture" android:hasCode="false"/></manifest>')
