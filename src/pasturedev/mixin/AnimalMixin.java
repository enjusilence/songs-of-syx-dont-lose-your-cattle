package pasturedev.mixin;
import pasturedev.live.*;
import settlement.entity.animal.Animal;
import vizardalpha.polyphon.api.*;
@Mixin(target="settlement.entity.animal.Animal")
public final class AnimalMixin {
 @Inject(method="update",params={double.class},at=At.HEAD,cancellable=true)
 public void update(Object self,Cancellation c,double dt){
  Animal a=(Animal)self;
  Member guide=HerdRegistry.guide(a);
  if(guide!=null){Distribution.steerRegistered(guide,dt);return;}
  if(!HerdRegistry.active())return;
  Member m=HerdRegistry.find(a);
  if(m!=null)c.cancel(HerdMovement.tick(a,m,dt));
 }
 @Inject(method="removeAction",at=At.HEAD,cancellable=true)
 public void remove(Object self,Cancellation c){Animal a=(Animal)self;HerdRegistry.forgetGuide(a);if(HerdRegistry.active()&&HerdRegistry.find(a)!=null){HerdRegistry.onRemoved(a);c.cancel();}}
}
