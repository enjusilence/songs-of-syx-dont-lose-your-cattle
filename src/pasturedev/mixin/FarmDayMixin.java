package pasturedev.mixin;
import vizardalpha.polyphon.api.*;
@Mixin(target="settlement.room.food.farm.Tile$IData")
public final class FarmDayMixin {
 @Inject(method="updateDay",at=At.HEAD,cancellable=true)
 public void update(Object self,Cancellation c){if(pasturedev.live.FarmUpdates.skipOnce(self))c.cancel();}
}
