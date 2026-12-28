package pasturedev.mixin;
import pasturedev.live.HerdRegistry;
import settlement.room.food.pasture.PastureInstance;
import settlement.room.main.Room.RoomInstanceImp;
import settlement.room.main.util.RoomState;
import vizardalpha.polyphon.api.*;
@Mixin(target="view.sett.ui.room.construction.UIRoomPlacer")
public final class ReconstructMixin {
 @Inject(method="init",params={RoomInstanceImp.class},at=At.HEAD,cancellable=true)
 public void validate(Object self,Cancellation c,RoomInstanceImp room){
  if(room instanceof PastureInstance p&&!HerdRegistry.canBegin(p)){
   game.GAME.Notify(HerdRegistry.incoming(p)>0?"Wait for the incoming herd before reconstructing this pasture.":"Pasture herd count mismatch; reconstruction cancelled.");c.cancel();
  }
 }
 @Inject(method="init",params={RoomInstanceImp.class},at=At.RETURN)
 public void cleanup(Object self,RoomInstanceImp room){if(room instanceof PastureInstance p)HerdRegistry.rollbackIfStillExists(p);}
 @Redirect(method="init",params={RoomInstanceImp.class},target="settlement/room/main/Room$RoomInstanceImp.makeState(IIZ)Lsettlement/room/main/util/RoomState;")
 public RoomState capture(Object room,int x,int y,boolean repair){
  if(!repair&&room instanceof PastureInstance p)return HerdRegistry.begin(p,p.makeState(x,y,repair));
  RoomState state=((RoomInstanceImp)room).makeState(x,y,repair);
  if(!repair && room instanceof settlement.room.main.RoomInstance f && f.blueprintI() instanceof settlement.room.food.farm.ROOM_FARM)
   return pasturedev.live.FarmState.capture(f,state);
  return state;
 }
}
