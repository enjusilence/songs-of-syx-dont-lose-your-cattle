package pasturedev.live;

import static pasturedev.live.EngineBridge.*;
import java.util.*;
import java.lang.reflect.*;
import settlement.main.SETT;
import settlement.room.main.*;
import settlement.room.main.util.RoomState;
import settlement.room.food.farm.ROOM_FARM;
import game.time.TIME;
import snake2d.Renderer;
import util.rendering.RenderData.RenderIterator;
import util.rendering.ShadowBatch;

/** Kept by the vanilla planner and construction instance. Never write into construction bits. */
public final class FarmState extends RoomState {
 private static final long serialVersionUID=1L;
 private static final Class<?> FARM=cls("settlement.room.food.farm.FarmInstance");
 private static final Class<?> SITE=cls("settlement.room.main.construction.ConstructionInstance");
 private static final Class<?> BUILDER=cls("settlement.room.food.farm.Constructor");
 private static final Field DATA=field(FARM,"tData"), STATE=field(SITE,"state");
 private static final Method FERTILITY=method(BUILDER,"fertility",int.class,int.class);
 private final RoomState vanilla;
 private final String crop;
 final FarmSeason season;
 private final int[] tiles,values;
 private int count;
 private boolean applied;
 private transient ROOM_FARM blueprint;

 private static Object get(Object instance,String key)throws ReflectiveOperationException{
  return field(instance.getClass(),key).get(instance);
 }
 private static void put(Object instance,String key,Object value)throws ReflectiveOperationException{
  field(instance.getClass(),key).set(instance,value);
 }
 public static RoomState capture(RoomInstance farm,RoomState original){
  try{return new FarmState(farm,original);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
 }
 private FarmState(RoomInstance farm,RoomState original)throws ReflectiveOperationException{
  vanilla=original;blueprint=(ROOM_FARM)farm.blueprintI();crop=blueprint.key;
  Object t=get(blueprint,"time"),d=DATA.get(farm);
  int days=(int)get(t,"days"),death=(int)get(t,"dayDeath");
  double phase=(double)invoke(method(t.getClass(),"day"),t)-death;
  if(phase<0)phase+=days;
  season=new FarmSeason(days,(int)get(t,"daysPlanting"),TIME.secondsPerDay(),TIME.playedGame(),phase,
      FarmUpdates.pending(farm)&&!FarmUpdates.alreadyDone(farm));
  season.daily=(short)get(d,"works");season.accumulated=(int)get(d,"workAcc");
  season.weight=(int)get(d,"skillI");season.skill=(float)get(d,"skill");
  season.previous=(float)get(d,"skillPrev");season.day=(byte)get(d,"day");
  tiles=new int[farm.area()];values=new int[tiles.length];
  for(var c:farm.body())if(farm.is(c))tiles[count++]=c.x()+c.y()*SETT.TWIDTH;
  Arrays.sort(tiles,0,count);
  for(int n=0;n<count;n++)values[n]=SETT.ROOMS().data.get(tiles[n]);
 }
 public String harvestWarning(ROOM_FARM farm){
  String timing=season.harvestTiming(TIME.playedGame());
  if(timing==null||applied||!crop.equals(farm.key)||season.efficiency()<=0)return null;
  blueprint=farm;
  // Removed tiles also lose their crops on confirmation. Check the original footprint.
  for(int n=0;n<count;n++){
   if(!season.unharvested(values[n]))continue;
   int tile=tiles[n];
   if(fertility(tile%SETT.TWIDTH,tile/SETT.TWIDTH)>0)
    return "You can't harvest crops during reconstruction, and the harvest "+timing+". Consider harvesting first. Continue?";
  }
  return null;
 }
 public void commit(ROOMA area){
  int keep=0,removed=0;
  for(int n=0;n<count;n++){
   int i=tiles[n];
   if(area.is(i%SETT.TWIDTH,i/SETT.TWIDTH)){
    tiles[keep]=i;values[keep++]=values[n];
   }else removed+=FarmSeason.worked(values[n]);
  }
  count=keep;season.commit(removed);
 }
 private double fertility(int x,int y){return (double)invoke(FERTILITY,blueprint.constructor(),x,y);}
 @Override public void applyRepaired(Room r,int x,int y){vanilla.applyRepaired(r,x,y);}
 @Override public void apply(Room r,int x,int y){
  vanilla.apply(r,x,y);
  if(applied||count==0||!FARM.isInstance(r)||!crop.equals(r.blueprint().key))return;
  RoomInstance f=(RoomInstance)r;blueprint=(ROOM_FARM)f.blueprintI();
  double now=TIME.playedGame();
  int yearDay=(int)(TIME.years().bitPartOf()*season.days);
  for(int n=0;n<count;n++){
   int i=tiles[n],tx=i%SETT.TWIDTH,ty=i/SETT.TWIDTH;
   if(f.is(tx,ty))SETT.ROOMS().data.set(f,i,season.restore(values[n],now,yearDay,
      now>=season.harvestEnd?fertility(tx,ty):0));
  }
  try{
   Object d=DATA.get(f);
   boolean pending=FarmUpdates.pending(f);
   if(pending&&!season.pendingAtStart&&season.elapsed(now)==0)FarmUpdates.mark(f);
   season.finish(now,pending);
   put(d,"works",(short)season.daily);put(d,"workAcc",season.accumulated);
   put(d,"skill",season.skill);put(d,"skillI",season.weight);put(d,"skillPrev",season.previous);
   put(d,"day",(byte)season.day);applied=true;
  }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
 }
 static FarmState state(Object room){
  if(!SITE.isInstance(room))return null;
  try{
   if(!(STATE.get(room) instanceof FarmState s)||s.applied||s.count==0)return null;
   if(s.blueprint==null){
    if(!(((Room)room).constructor().blue() instanceof ROOM_FARM b)||!s.crop.equals(b.key))return null;
    s.blueprint=b;
   }
   return s;
  }catch(IllegalAccessException e){throw new IllegalStateException(e);}
 }
 public static void updateTile(Object room,int x,int y){
  FarmState s=state(room);if(s==null)return;
  double left=s.season.harvestEnd-TIME.playedGame();
  if(left<=0||left>s.season.period)return;
  int k=Arrays.binarySearch(s.tiles,0,s.count,x+y*SETT.TWIDTH);
  if(k>=0)s.values[k]=s.season.wilt(s.values[k],s.fertility(x,y));
 }
 public static void draw(Object room,Renderer r,ShadowBatch b,RenderIterator i){
  FarmState s=state(room);if(s==null)return;
  int k=Arrays.binarySearch(s.tiles,0,s.count,i.tile());
  if(k>=0)s.render((ROOMA)room,s.values[k],r,b,i);
 }
 private void render(ROOMA area,int v,Renderer r,ShadowBatch b,RenderIterator i){
  double now=TIME.playedGame(),left=(season.harvestEnd-now)/season.period;
  if(left<=0)v=season.wilt(v,fertility(i.tx(),i.ty()))|FarmSeason.DEAD;
  double size,growth=1,ripe=1,fruit=0,fruitRipe=1;
  double noise=((v>>4)&127)/127.0*0.25;
  if((v&FarmSeason.SIZE)!=0){
   // Vanilla CDead scales the four-bit size by bRandomI (1/127).
   size=((v>>12)&15)/127.0;
   growth=(v&FarmSeason.DEAD)!=0?0:FarmSeason.clamp(left*1.25-noise);
   fruit=growth;
  }else{
   if(left<=0||left>season.planting+2||season.harvested(v))return;
   size=FarmSeason.worked(v)*season.efficiency()*fertility(i.tx(),i.ty())/(season.days-2);
   fruit=0.2+season.efficiency()*0.5;
   if(left>2){
    double p=FarmSeason.clamp((season.planting+2-left)*1.25/season.planting-noise);
    size*=p;ripe=FarmSeason.clamp((p-0.75)*8);
    fruit=FarmSeason.clamp(fruit*Math.max(0,(p-0.5)*4));
    fruitRipe=FarmSeason.clamp((p-0.75)*4);
   }else growth=FarmSeason.clamp(left*1.25-noise);
   size=FarmSeason.clamp(size);
  }
  if(size<=0)return;
  int dir=1+(i.ran(area.body().x1(),area.body().y1())&1);
  var sprite=blueprint.crop.sprite;
  sprite.renderTrunk(dir,r,b,i,growth,ripe,size);
  sprite.renderTop(dir,r,b,i,growth,fruitRipe,size*fruit);
 }
}
