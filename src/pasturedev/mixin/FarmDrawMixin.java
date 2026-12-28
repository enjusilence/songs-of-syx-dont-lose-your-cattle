package pasturedev.mixin;
import vizardalpha.polyphon.api.*;
import snake2d.Renderer;
import util.rendering.*;
@Mixin(target="settlement.room.main.construction.ConstructionInstance")
public final class FarmDrawMixin {
 @Inject(method="render",params={Renderer.class,ShadowBatch.class,RenderData.RenderIterator.class},at=At.HEAD)
 public void draw(Object self,Renderer r,ShadowBatch b,RenderData.RenderIterator i){pasturedev.live.FarmState.draw(self,r,b,i);}
}
