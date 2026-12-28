package pasturedev.mixin;
import pasturedev.HerdState;
import pasturedev.live.*;
import settlement.room.main.util.RoomState;
import settlement.room.main.placement.RoomPlacer;
import java.lang.reflect.Field;
import vizardalpha.polyphon.api.*;
@Mixin(target="settlement.room.main.placement.RoomPlacer")
public final class PlanMixin {
 private static final Field STATE=stateField();
 static String harvestWarning(RoomPlacer p){
  try{
   if(STATE.get(p) instanceof FarmState state && p.blueprint() instanceof settlement.room.food.farm.ROOM_FARM farm)
    return state.harvestWarning(farm);
   return null;
  }
  catch(IllegalAccessException e){throw new IllegalStateException(e);}
 }
 private static Field stateField(){try{var f=RoomPlacer.class.getDeclaredField("state");f.setAccessible(true);return f;}catch(Exception e){throw new IllegalStateException(e);}}
 private static HerdState state(Object self){try{return STATE.get(self) instanceof HerdState h?h:null;}catch(Exception e){throw new IllegalStateException(e);}}
 @Inject(method="load",at=At.HEAD)
 public void load(Object self){PlanBridge.preparePlannerLoad((RoomPlacer)self);}
 @Inject(method="setState",params={RoomState.class},at=At.HEAD)
 public void change(Object self,RoomState next){var old=state(self);if(old!=null&&old!=next)old.planningAbandoned(); var live=live(self);if(live!=null&&live!=next){var h=HerdRegistry.get(live.token);if(h!=null&&h.phase()==Herd.Phase.PLANNING)HerdRegistry.abandon(live.token);}}
 public static LiveRoomState live(Object self){try{return STATE.get(self) instanceof LiveRoomState h?h:null;}catch(Exception e){throw new IllegalStateException(e);}}
 @Inject(method="create",at=At.HEAD)
 public void commit(Object self){
  try{
   if(STATE.get(self) instanceof FarmState farm){
    RoomPlacer placer=(RoomPlacer)self;
    if(placer.createProblem()==null)farm.commit(PlanBridge.instance(placer));
    return;
   }
  }catch(IllegalAccessException e){throw new IllegalStateException(e);}
  var live=live(self);if(live==null)return;var h=HerdRegistry.get(live.token);if(h==null)return;var p=(RoomPlacer)self;if(p.createProblem()!=null)return;var m=live.preparedMask;var r=live.preparedResult;live.preparedMask=null;live.preparedResult=null;if(m==null||r==null){m=PlanBridge.snapshot(p,h);r=PlanBridge.evaluate(m,h);}var a=PlanBridge.instance(p);HerdRegistry.commit(h,m,r,a);}
 @Inject(method="create",at=At.RETURN)
 public void committed(Object self){var old=state(self);if(old!=null)old.handOff();}
}




