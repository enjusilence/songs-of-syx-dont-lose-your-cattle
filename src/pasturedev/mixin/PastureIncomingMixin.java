package pasturedev.mixin;
import pasturedev.live.HerdRegistry;
import settlement.room.food.pasture.PastureInstance;
import settlement.entity.humanoid.Humanoid;
import settlement.main.SETT;
import init.resources.*;
import snake2d.util.datatypes.COORDINATE;
import vizardalpha.polyphon.api.*;
@Mixin(target="settlement.room.food.pasture.PastureInstance")
public final class PastureIncomingMixin {
 @Redirect(method="kill",params={int.class},target="settlement/entity/animal/Animal.domesticated()Z")
 public boolean killCandidate(Object self){var a=(settlement.entity.animal.Animal)self;return a.domesticated()&&(!HerdRegistry.active()||HerdRegistry.find(a)==null);}

 @Redirect(method="slaughterAll",target="settlement/entity/animal/Animal.domesticated()Z")
 public boolean slaughterCandidate(Object self){return killCandidate(self);}
 @Inject(method="slaughterAll",at=At.RETURN)
 public void slaughterDone(Object self){if(HerdRegistry.active())HerdRegistry.clampFetch((PastureInstance)self);}
 @Redirect(method="dispose",target="settlement/entity/animal/Animal.domesticated()Z")
 public boolean disposeCandidate(Object self){return killCandidate(self);}
 @Inject(method="dispose",at=At.HEAD)
 public void dispose(Object self){HerdRegistry.cancelForRoom((PastureInstance)self);}
 @Inject(method="updateAction",params={double.class,boolean.class},at=At.RETURN)
 public void update(Object self){if(HerdRegistry.active())HerdRegistry.clampFetch((PastureInstance)self);}
 @Inject(method="work",params={Humanoid.class,RESOURCE.class,COORDINATE.class},at=At.HEAD,cancellable=true)
 public void work(Object self,Cancellation c,Humanoid worker,RESOURCE r,COORDINATE tile){
  if(r==RESOURCES.LIVESTOCK()&&HerdRegistry.active()&&HerdRegistry.reservedFull((PastureInstance)self)){SETT.THINGS().resources.create(tile,r,1);c.cancel();}
 }
}





