package pasturedev.live;

public final class FarmSeasonTest {
 static void eq(int expected,int actual){if(expected!=actual)throw new AssertionError(expected+" != "+actual);}
 static FarmSeason start(double phase,boolean pending){
  FarmSeason s=new FarmSeason(16,6,100,0,phase,pending);
  s.daily=60;s.accumulated=500;s.weight=100;s.skill=120;s.previous=1;
  return s;
 }
 public static void main(String[] args){
  var warning=start(11.5,false);
  assert warning.harvestTiming(50)==null;
  assert "starts in 2 days".equals(warning.harvestTiming(50.01));
  assert "starts in 2 days".equals(warning.harvestTiming(149.99));
  assert "starts tomorrow".equals(warning.harvestTiming(150));
  assert "starts tomorrow".equals(warning.harvestTiming(249.99));
  assert "is underway".equals(warning.harvestTiming(250));
  assert "is underway".equals(warning.harvestTiming(449.99));
  assert warning.harvestTiming(450)==null;
  var active=start(14.5,false);
  assert !active.unharvested(0);
  assert !active.unharvested((1<<16)|FarmSeason.DEAD);
  assert !active.unharvested((1<<16)|(1<<12));
  assert !active.unharvested((1<<16)|FarmSeason.HARVESTED);
  assert active.unharvested(1<<16);
  assert warning.unharvested((1<<16)|FarmSeason.HARVESTED); // last year's flag
  var s=start(6.5,false);s.commit(110);s.commit(0);
  eq(450,s.accumulated);eq(0,s.daily);
  s.commit(100);s.finish(80,false);eq(350,s.accumulated);
  s=start(5,false);s.daily=-5;s.commit(8);eq(492,s.accumulated);
  s=start(0.5,false);s.commit(20);s.finish(35,false);eq(40,s.daily);eq(500,s.accumulated);
  s.finish(55,false);eq(40,s.accumulated);eq(0,s.daily);eq(0,s.weight);
  eq(120,Math.round(s.previous*100));
  s=start(0.5,false);s.commit(20);s.finish(55,true);eq(40,s.daily);eq(500,s.accumulated);
  s=start(1.05,true);s.commit(20);s.finish(0,false);eq(40,s.accumulated);
  s=start(0.5,false);s.commit(20);s.finish(1660,false);eq(0,s.accumulated);eq(0,s.daily);
  s=start(15.5,false);s.daily=0;s.commit(0);
  int crop=12<<16,cut=FarmSeason.HARVESTED;
  eq(15,s.wilt(crop,1)>>12&15);eq(cut,s.wilt(cut,1));
  eq(12,FarmSeason.worked(s.restore(crop,49,10,1)));
  eq(0,FarmSeason.worked(s.restore(crop,50,11,1)));
  eq(15,s.restore(crop,50,11,1)>>12&15);
  eq(0,s.restore(cut,50,11,1)&FarmSeason.SIZE);
  eq(0,s.restore(0,50,11,1)&FarmSeason.SIZE);
  s.finish(149,false);eq(500,s.accumulated);
  s.finish(150,false);eq(0,s.accumulated);
  s=start(1.5,false);s.commit(0);
  eq(4,s.restore(4,0,4,0)&7);
  eq(3,s.restore(4,800,12,0)&7);
  eq(FarmSeason.EXTRA,s.restore(4,800,12,0)&FarmSeason.EXTRA);
  eq(0,s.restore(4,1600,4,0)&FarmSeason.EXTRA);
  System.out.println("PASS farm season");
 }
}
