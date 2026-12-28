package pasturedev.live;

import static pasturedev.live.EngineBridge.*;
import java.util.*;
import java.lang.reflect.Field;
import settlement.room.main.RoomInstance;
import settlement.room.food.farm.ROOM_FARM;
import settlement.main.SETT;

/** A rebuild can move an already updated room ahead of today's scan cursor. */
public final class FarmUpdates {
 private static final Field UPDATER=field(cls("settlement.room.main.ROOMS"),"updater");
 private static final Field DATE=field(UPDATER.getType(),"dayCurrent"),SCAN=field(UPDATER.getType(),"day"),NEXT=field(UPDATER.getType(),"ii");
 private static final Field OWNER=field(cls("settlement.room.food.farm.Tile$IData"),"ins");
 private static final Map<RoomInstance,Integer> skip=new WeakHashMap<>();
 private FarmUpdates(){}
 static boolean pending(RoomInstance r)throws IllegalAccessException{
  Object u=UPDATER.get(SETT.ROOMS());
  return DATE.getInt(u)!=day()||SCAN.getBoolean(u)&&NEXT.getInt(u)<=r.index();
 }
 static void mark(RoomInstance r){skip.put(r,day());}
 static boolean alreadyDone(RoomInstance r){return Objects.equals(skip.get(r),day());}
 public static boolean skipOnce(Object data){
  if(skip.isEmpty())return false;
  try{return Objects.equals(skip.remove(OWNER.get(data)),day());}
  catch(IllegalAccessException e){throw new IllegalStateException(e);}
 }
 static void clear(){skip.clear();}
 static int[] anchors(){
  return skip.keySet().stream().filter(r->alreadyDone(r)&&r.exists())
      .mapToInt(r->r.mX()+r.mY()*SETT.TWIDTH).toArray();
 }
 static void bind(int[] anchors){
  for(int tile:anchors)if(SETT.ROOMS().map.get(tile%SETT.TWIDTH,tile/SETT.TWIDTH) instanceof RoomInstance r
    &&r.blueprintI() instanceof ROOM_FARM)mark(r);
 }
}
