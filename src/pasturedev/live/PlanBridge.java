package pasturedev.live;

import java.util.*;
import java.lang.reflect.*;
import settlement.main.SETT;
import settlement.room.main.Room;
import settlement.room.main.Room.RoomInstanceImp;
import settlement.room.main.ROOMA;
import settlement.room.main.placement.RoomPlacer;
import settlement.room.food.pasture.ROOM_PASTURE;
import settlement.room.food.pasture.PastureInstance;
import settlement.path.AVAILABILITY;

public final class PlanBridge {
 private static final Field INSTANCE=EngineBridge.field(RoomPlacer.class,"instance");
 private static final Method FERTILITY=EngineBridge.method(EngineBridge.cls("settlement.room.food.pasture.Constructor"),"fertility",int.class,int.class);
 private static final Field DENSITY=EngineBridge.field(ROOM_PASTURE.class,"ANIMALS_PER_TILE");
 private PlanBridge(){}
 public static void preparePlannerLoad(RoomPlacer p){
  String key=HerdSaveScript.planningBlueprint();if(key==null||p.blueprint()!=null)return;
  for(ROOM_PASTURE b:SETT.ROOMS().PASTURES)if(b.key.equals(key)){try{RoomInstanceImp a=instance(p);EngineBridge.field(a.getClass(),"blue").set(a,b);return;}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
  throw new IllegalStateException("unknown saved pasture blueprint "+key);
 }
 public static RoomInstanceImp instance(RoomPlacer p){try{return (RoomInstanceImp)INSTANCE.get(p);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
 static boolean blocked(AVAILABILITY av){return av!=null&&av.tileCollide&&av.player<0;}
 static boolean walkable(int i){
  int w=SETT.TWIDTH,x=i%w,y=i/w;
  var av=SETT.PATH().availability.get(x,y);
  return !blocked(av)&&!blocked(SETT.TERRAIN().get(x,y).getAvailability(x,y));
 }
 static boolean walkable(Herd h,int i,BitSet target){
  if(i<0||i>=SETT.TAREA||!walkable(i))return false;
  Room r=SETT.ROOMS().map.get(i%SETT.TWIDTH,i/SETT.TWIDTH);
  if(r instanceof PastureInstance)return r==h.finished;
  if(r!=null&&r.constructor()!=null&&r.constructor().blue() instanceof ROOM_PASTURE)return target!=null&&target.get(i);
  return true;
 }
 static BitSet walkable(Herd h,BitSet target){
  BitSet b=new BitSet(SETT.TAREA);
  for(int i=0;i<SETT.TAREA;i++){
   if(walkable(h,i,target))b.set(i);
  }
  return b;
 }
 static boolean cleared(settlement.room.main.furnisher.Furnisher constructor,int x,int y){var terrain=SETT.TERRAIN();return terrain.NADA.is(x,y)||terrain.CAVE.is(x,y)||terrain.get(x,y).roofIs()&&!constructor.mustBeOutdoors()||!constructor.removeTerrain(x,y);}
 // Membership alone includes fence and entrance tiles. Clearing is a separate routing constraint.
 static boolean interior(RoomInstanceImp area,int x,int y){
  return area.is(x,y)&&SETT.ROOMS().fData.tile.get(x,y)==null
    &&!(Boolean)EngineBridge.invoke(EngineBridge.FENCE,area.constructor(),area,x,y);
 }
 static BitSet goals(Herd h,BitSet walk){
  BitSet result=new BitSet(SETT.TAREA);
  Room room=SETT.ROOMS().map.get(h.targetX,h.targetY);
  if(!(room instanceof RoomInstanceImp area)||room.constructor()==null||!(room.constructor().blue() instanceof ROOM_PASTURE))return result;
  for(int i=h.targetMask.nextSetBit(0);i>=0;i=h.targetMask.nextSetBit(i+1)){
   int x=i%SETT.TWIDTH,y=i/SETT.TWIDTH;
   if(walk.get(i)&&cleared(room.constructor(),x,y)&&interior(area,x,y))result.set(i);
  }
  return result;
 }
 public static PlanMask snapshot(RoomPlacer p,Herd h){
  RoomInstanceImp area=instance(p);ROOM_PASTURE bp=(ROOM_PASTURE)p.blueprint();
  BitSet target=new BitSet(SETT.TAREA),safe=new BitSet(SETT.TAREA);
  double[] fertility=new double[SETT.TAREA];
  for(var t:area.body())if(area.is(t))target.set(t.x()+t.y()*SETT.TWIDTH);
  BitSet walk=walkable(h,target);
  for(int i=target.nextSetBit(0);i>=0;i=target.nextSetBit(i+1)){
   int x=i%SETT.TWIDTH,y=i/SETT.TWIDTH;
   boolean interior=true;
   for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++)if(!SETT.IN_BOUNDS(x+dx,y+dy)||!target.get(x+dx+(y+dy)*SETT.TWIDTH))interior=false;
   if(interior)fertility[i]=(Double)EngineBridge.invoke(FERTILITY,bp.constructor(),x,y);
   if(cleared(bp.constructor(),x,y)&&walk.get(i)&&SETT.ROOMS().fData.tile.get(x,y)==null&&!(Boolean)EngineBridge.invoke(EngineBridge.FENCE,bp.constructor(),area,x,y))safe.set(i);
  }
  try{return new PlanMask(SETT.TWIDTH,SETT.THEIGHT,h.oldMask,target,safe,walk,fertility,DENSITY.getDouble(bp));}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
 }
 public static RelocationCheck.Result evaluate(PlanMask mask,Herd h){
  List<RelocationCheck.Candidate> members=new ArrayList<>();
  for(Member m:h.members.values())members.add(new RelocationCheck.Candidate(m.id,m.animal.tc().x()+m.animal.tc().y()*SETT.TWIDTH));
  return RelocationCheck.evaluate(mask,members);
 }
}




