package pasturedev.mixin;
import pasturedev.live.*;
import settlement.main.SETT;
import snake2d.util.misc.ACTION;
import view.main.VIEW;
import vizardalpha.polyphon.api.*;
@Mixin(target="view.sett.ui.room.construction.SFrame$4")
public final class BuildConfirmMixin {
 @Inject(method="exe",at=At.HEAD,cancellable=true)
 public void confirm(Object self,Cancellation c){
  var p=SETT.ROOMS().placement.placer;var s=PlanMixin.live(p);if(s==null)return;
  var h=HerdRegistry.get(s.token);if(h==null)return;
  if(p.createProblem()!=null){c.cancel();return;}
  var m=PlanBridge.snapshot(p,h);var r=PlanBridge.evaluate(m,h);int lost=r.toLivestock().length;
  if(lost>s.previewLoss){s.previewLoss=lost;VIEW.inters().yesNo.activate(BuildWarningMixin.lossText(h,r),(ACTION)self,ACTION.NOP,true);c.cancel();return;}
  s.preparedMask=m;s.preparedResult=r;
 }
}
