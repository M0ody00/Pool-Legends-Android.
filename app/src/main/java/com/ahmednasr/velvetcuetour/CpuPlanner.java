package com.ahmednasr.velvetcuetour;
/** Bounded look-ahead on independent copies; called off the UI thread. */
final class CpuPlanner {
 static Engine copy(Engine a){
  Engine b=new Engine();b.reset(a.mode);b.mod=a.mod;b.modTarget=a.modTarget;b.modPocket=a.modPocket;b.modPots=a.modPots;b.modDeadlinePassed=a.modDeadlinePassed;b.clothPreset=a.clothPreset;b.player=a.player;b.winner=a.winner;b.turn=a.turn;b.groups=a.groups.clone();b.score=a.score.clone();b.ballInHand=a.ballInHand;b.breakShot=a.breakShot;b.snookerPhase=a.snookerPhase;b.snookerNext=a.snookerNext;b.calledBall=a.calledBall;b.calledPocket=a.calledPocket;System.arraycopy(a.mercyUsed,0,b.mercyUsed,0,2);System.arraycopy(a.potOwner,0,b.potOwner,0,a.potOwner.length);
  for(Engine.Ball p:a.balls){Engine.Ball q=b.ball(p.id);q.x=q.prevX=p.x;q.y=q.prevY=p.y;q.live=p.live;q.rotation=p.rotation;}
  return b;
 }
 static double[] plan(Engine state,int difficulty,int persona){
  double[] base=ImperialModes.cpuShot(state.cpu(difficulty,persona),persona,state.breakShot);
  if(difficulty<2||state.breakShot||state.mode!=8&&state.mode!=9||state.mod!=null)return base;
  Coach.Plan p=Coach.plan(state);if(p==null)return base;
  double[][] options={base,{p.angle,p.power},{p.angle,Math.min(1,p.power*1.22)},{p.angle,Math.max(.12,p.power*.80)}};
  double best=-Double.MAX_VALUE;double[] result=base;
  for(double[] x:options){if(Thread.currentThread().isInterrupted())return base;Engine e=copy(state);int player=e.player,before=e.pottedCount(player);if(!e.shoot(x[0],x[1],0,0))continue;
   for(int i=0;i<1800&&e.moving;i++){if((i&63)==0&&Thread.currentThread().isInterrupted())return base;e.step(Engine.STEP);}
   double score=(e.pottedCount(player)-before)*140+(e.scratch?-350:0)+(e.winner==player?2000:e.winner==1-player?-2000:0)+(e.player==player?40:0);
   if(!e.moving&&e.winner<0&&e.player==player){Coach.Plan next=Coach.plan(e);if(next!=null)score+=Math.max(0,next.score)*.08;}
   if(e.moving)score-=70;if(score>best){best=score;result=x;}
  }return result;
 }
 private CpuPlanner(){}
}
