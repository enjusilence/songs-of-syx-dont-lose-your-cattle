package pasturedev.mixin;

import pasturedev.live.*;
import settlement.entity.ENTITY;
import settlement.entity.animal.Animal;
import vizardalpha.polyphon.api.*;

@Mixin(target="settlement.entity.ResolverTile")
public final class HerdFenceMixin {
 @Inject(method="collides",params={int.class,int.class,ENTITY.class},at=At.HEAD,cancellable=true)
 public void boundary(Object self,Cancellation c,int x,int y,ENTITY entity){
  if(entity instanceof Animal a && HerdRegistry.active() && HerdMovement.wall(a,x,y)) c.cancel(true);
 }
}
