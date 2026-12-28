package pasturedev.live;

import java.io.Serializable;

/** All deadlines use elapsed simulation seconds, independent of the year wrap. */
final class FarmSeason implements Serializable {
 private static final long serialVersionUID=1L;
 static final int SIZE=0xf000, WORK=0x3f0000, DEAD=8, HARVESTED=2048, EXTRA=1<<30;
 final int days, planting, startPhase;
 final double start, midnight, harvestEnd, reset, period;
 final boolean pendingAtStart, holdDaily;
 int daily, accumulated, weight, day;
 float skill, previous;
 boolean committed;

 FarmSeason(int days,int planting,double period,double start,double phase,boolean pending){
  this.days=days;this.planting=planting;this.period=period;this.start=start;
  startPhase=(int)phase;
  midnight=start-(phase-startPhase)*period;
  harvestEnd=midnight+(days-startPhase)*period;
  pendingAtStart=pending;
  // Day zero is the first working day. The room resets on the following pass.
  holdDaily=startPhase==0 || startPhase==1&&pending;
  reset=holdDaily?midnight+(1-startPhase)*period:harvestEnd+period;
 }
 int elapsed(double now){return (int)Math.floor((now-midnight)/period);}
 int phase(double now){return Math.floorMod(startPhase+elapsed(now),days);}
 String harvestTiming(double now){
  double harvestStart=harvestEnd-2*period;
  if(now<=harvestStart-2*period||now>=harvestEnd)return null;
  if(now>=harvestStart)return "is underway";
  return now>=harvestStart-period?"starts tomorrow":"starts in 2 days";
 }
 boolean unharvested(int v){
  return worked(v)>0 && (v&(SIZE|DEAD))==0 && !harvested(v);
 }
 static int worked(int v){return (v&WORK)>>>16;}
 static double clamp(double v){return Math.max(0,Math.min(1,v));}
 double efficiency(){return weight==0?previous:skill/weight;}
 void commit(int removedWork){
  if(holdDaily)daily=Math.max(0,daily-removedWork);
  else{
   accumulated=Math.max(0,accumulated+Math.max(0,daily)-removedWork);
   daily=0;
  }
  committed=true;
 }
 // Only replay transitions the new room's index will miss.
 void finish(double now,boolean pending){
  int through=elapsed(now)-(pending?1:0);
  if(through<=(pendingAtStart?-1:0))return;
  double last=midnight+through*period;
  if(last>=reset){
   previous=skill/Math.max(1,weight);
   skill=0;weight=0;
   accumulated=reset<harvestEnd?Math.max(0,daily):0;
   if(last>=reset+days*period){previous=0;accumulated=0;}
   daily=0;
  }
  int p=Math.floorMod(startPhase+through,days);
  day=p==0?days-2:Math.min(p,days-2);
 }
 boolean harvested(int v){
  // Harvest flags from last year are cleared by tending before the next harvest.
  return startPhase>=days-2 && (v&HARVESTED)!=0;
 }
 int wilt(int v,double fertility){
  if((v&SIZE)!=0||harvested(v))return v;
  int size=(int)Math.ceil(15*clamp(worked(v)*1.0/(days-2)*efficiency()*fertility));
  return (v&~HARVESTED)|(size<<12);
 }
 int restore(int v,double now,int yearDay,double fertility){
  int passed=elapsed(now);
  if(now>=harvestEnd){
   v=wilt(v,fertility)&~(WORK|EXTRA|HARVESTED);
   if((v&SIZE)!=0)v|=DEAD;
  }else if(startPhase<days-2 && phase(now)>=days-2-planting && passed>0){
   v&=~HARVESTED;
  }
  if(passed>0){
   boolean missed=passed>1 || (v&7)!=((yearDay-1)&7);
   v=(v&~7)|((yearDay-1)&7);
   if(now<harvestEnd && missed && (v&SIZE)==0 && phase(now)<days-2)v|=EXTRA;
  }
  return v;
 }
}
