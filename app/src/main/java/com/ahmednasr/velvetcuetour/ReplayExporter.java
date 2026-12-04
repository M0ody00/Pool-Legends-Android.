package com.ahmednasr.velvetcuetour;
import android.content.Context;
import android.graphics.*;
import android.media.*;
import android.net.Uri;
import java.io.*;
import java.nio.*;
import java.util.*;
/** Encodes a simplified overhead replay with the actual captured ball positions. */
final class ReplayExporter{
 static final int W=480,H=272,FPS=12;
 // The byte-buffer encoder requires an explicit layout on older Android codecs.
 // Flexible YUV requires a different plane-aware input path; do not substitute it.
 @SuppressWarnings("deprecation") private static final int PLANAR=MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar;
 @SuppressWarnings("deprecation") private static final int SEMIPLANAR=MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar;
 static void export(Context ctx,Uri destination,Bitmap table,List<float[]> frames,int[] colors)throws Exception{
  if(frames==null||frames.size()<1||colors==null)throw new IOException("No replay");
  MediaCodec codec=null;MediaMuxer mux=null;Bitmap bitmap=null;File file=File.createTempFile("cue-replay-", ".mp4",ctx.getCacheDir());boolean started=false;
  try{
   int fmt=0;String name=null;for(MediaCodecInfo info:new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos()){if(!info.isEncoder())continue;for(String type:info.getSupportedTypes())if(type.equalsIgnoreCase("video/avc")){MediaCodecInfo.CodecCapabilities cap=info.getCapabilitiesForType(type);if(!cap.getVideoCapabilities().isSizeSupported(W,H))continue;for(int c:cap.colorFormats)if(c==PLANAR||c==SEMIPLANAR){fmt=c;name=info.getName();break;}if(name!=null)break;}if(name!=null)break;}
   if(name==null)throw new IOException("No compatible H.264 encoder");
   codec=MediaCodec.createByCodecName(name);MediaFormat format=MediaFormat.createVideoFormat("video/avc",W,H);format.setInteger(MediaFormat.KEY_COLOR_FORMAT,fmt);format.setInteger(MediaFormat.KEY_BIT_RATE,850000);format.setInteger(MediaFormat.KEY_FRAME_RATE,FPS);format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,1);codec.configure(format,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE);codec.start();started=true;mux=new MediaMuxer(file.getAbsolutePath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
   bitmap=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(bitmap);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);int[] pixels=new int[W*H];byte[] yuv=new byte[W*H*3/2];MediaCodec.BufferInfo bi=new MediaCodec.BufferInfo();int frame=0,track=-1;boolean inputDone=false,outputDone=false;long until=android.os.SystemClock.uptimeMillis()+90000;
   while(!outputDone&&android.os.SystemClock.uptimeMillis()<until){
    if(!inputDone){int index=codec.dequeueInputBuffer(10000);if(index>=0){ByteBuffer in=codec.getInputBuffer(index);if(in==null)throw new IOException("Encoder input unavailable");in.clear();long pts=frame*1000000L/FPS;if(frame>=frames.size()){codec.queueInputBuffer(index,0,0,pts,MediaCodec.BUFFER_FLAG_END_OF_STREAM);inputDone=true;}else{canvas.drawBitmap(table,null,new Rect(0,0,W,H),p);float[] a=frames.get(frame);for(int k=0;k<colors.length&&k*4+2<a.length;k++){int i=k*4;if(a[i+2]<.5f)continue;float x=a[i]*W/1280f,y=a[i+1]*H/720f;p.setColor(0x66000000);canvas.drawCircle(x+1,y+1,5,p);p.setColor(colors[k]);canvas.drawCircle(x,y,4.5f,p);p.setColor(0xaaFFFFFF);canvas.drawCircle(x-1.3f,y-1.3f,1.3f,p);}bitmap.getPixels(pixels,0,W,0,0,W,H);convert(pixels,yuv,fmt);if(in.remaining()<yuv.length)throw new IOException("Encoder buffer too small");in.put(yuv);codec.queueInputBuffer(index,0,yuv.length,pts,0);frame++;}}}
    int index=codec.dequeueOutputBuffer(bi,10000);if(index==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){if(track>=0)throw new IOException("Encoder format changed twice");track=mux.addTrack(codec.getOutputFormat());mux.start();}else if(index>=0){ByteBuffer out=codec.getOutputBuffer(index);if((bi.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0&&bi.size>0&&track>=0&&out!=null){out.position(bi.offset);out.limit(bi.offset+bi.size);mux.writeSampleData(track,out,bi);}outputDone=(bi.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;codec.releaseOutputBuffer(index,false);}
   }
   if(!outputDone||track<0)throw new IOException("Video encoder timed out");mux.stop();mux.release();mux=null;
   try(InputStream in=new FileInputStream(file);OutputStream out=ctx.getContentResolver().openOutputStream(destination,"w")){if(out==null)throw new IOException("Destination unavailable");byte[] buf=new byte[32768];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);}
  }finally{if(bitmap!=null)bitmap.recycle();if(codec!=null){if(started)try{codec.stop();}catch(Exception ignored){}codec.release();}if(mux!=null)try{mux.release();}catch(Exception ignored){}file.delete();}
 }
 static int clamp(int n){return Math.max(0,Math.min(255,n));}
 static void convert(int[] p,byte[] a,int fmt){int plane=W*H;boolean planar=fmt==PLANAR;for(int y=0;y<H;y++)for(int x=0;x<W;x++){int c=p[y*W+x],r=(c>>16)&255,g=(c>>8)&255,b=c&255;a[y*W+x]=(byte)clamp(((66*r+129*g+25*b+128)>>8)+16);if((y&1)==0&&(x&1)==0){int u=clamp(((-38*r-74*g+112*b+128)>>8)+128),v=clamp(((112*r-94*g-18*b+128)>>8)+128),i=(y/2)*(W/2)+x/2;if(planar){a[plane+i]=(byte)u;a[plane+plane/4+i]=(byte)v;}else{a[plane+i*2]=(byte)u;a[plane+i*2+1]=(byte)v;}}}}
}
