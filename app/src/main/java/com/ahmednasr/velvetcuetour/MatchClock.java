package com.ahmednasr.velvetcuetour;
/** Monotonic elapsed time; discard time spent paused or backgrounded explicitly. */
final class MatchClock {
 private long previous=-1;
 double sample(long now){double d=previous<0?0:Math.max(0,(now-previous)*.001);previous=now;return d;}
 void reset(){previous=-1;}
}
