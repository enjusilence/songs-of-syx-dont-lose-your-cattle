package pasturedev.mixin;
import vizardalpha.polyphon.api.*;
@Mixin(target="settlement.room.main.Room")
public final class FarmTileMixin {
 @Inject(method="updateTileDay",params={int.class,int.class},at=At.HEAD)
 public void visit(Object self,int x,int y){pasturedev.live.FarmState.updateTile(self,x,y);}
}
