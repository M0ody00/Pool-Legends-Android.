package com.ahmednasr.velvetcuetour;
import java.util.ArrayList;
/** Records active play at 25 fps, bounded to 20 minutes of active shots; no waiting/menu frames. */
final class MatchReplay {
 static final int MAX_FRAMES=30000,INTERVAL_MS=40;
 final ArrayList<float[]> frames=new ArrayList<>();
 private boolean truncated;
 void clear(){frames.clear();truncated=false;}
 void add(float[] frame){if(frames.size()>=MAX_FRAMES){truncated=true;return;}frames.add(frame);}
 void markTruncated(){truncated=true;}
 boolean complete(){return !truncated;}
}
