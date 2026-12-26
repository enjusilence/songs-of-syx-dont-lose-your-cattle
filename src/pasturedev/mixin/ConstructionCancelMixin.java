package pasturedev.mixin;
import pasturedev.HerdState;
import settlement.room.main.Room.RoomInstanceImp;
import view.sett.ui.room.construction.UIRoomPlacer;
import vizardalpha.polyphon.api.*;
@Mixin(target="settlement.room.main.construction.ConstructionInstance")
public final class ConstructionCancelMixin {
 @Inject(method="remove",params={int.class,int.class,boolean.class,Object.class,boolean.class},at=At.HEAD)
 public void remove(Object self,int x,int y,boolean scatter,Object owner,boolean force){
    var room=(RoomInstanceImp)self;
    if(room.makeState(x,y,false) instanceof pasturedev.live.LiveRoomState live){if(owner instanceof UIRoomPlacer)pasturedev.live.HerdRegistry.reopen(live.token);else pasturedev.live.HerdRegistry.abandon(live.token);return;}
    if(room.makeState(x,y,false) instanceof HerdState h){
      if(owner instanceof UIRoomPlacer)h.beginPlanning();else h.release(room.mX(),room.mY());
    }
 }
}


