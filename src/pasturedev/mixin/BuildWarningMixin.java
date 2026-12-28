package pasturedev.mixin;
import pasturedev.live.*;
import settlement.room.main.placement.RoomPlacer;
import vizardalpha.polyphon.api.*;
@Mixin(target="view.sett.ui.room.construction.SFrame$5")
public final class BuildWarningMixin {
 @Redirect(method="clickA",target="settlement/room/main/placement/RoomPlacer.createWarning()Ljava/lang/CharSequence;")
 public CharSequence warning(Object self){
  RoomPlacer p=(RoomPlacer)self;
  CharSequence original=p.createWarning();String vanilla=original==null?null:original.toString();
  String harvest=PlanMixin.harvestWarning(p);
  if(harvest!=null)return combine(p,vanilla,harvest);
  var state=PlanMixin.live(p);if(state==null)return vanilla;
  var h=HerdRegistry.get(state.token);if(h==null)return vanilla;
  var result=PlanBridge.evaluate(PlanBridge.snapshot(p,h),h);
  int loss=result.toLivestock().length;state.previewLoss=loss;if(loss==0)return vanilla;
  return combine(p,vanilla,lossText(h,result));
 }
 private static String combine(RoomPlacer p,String vanilla,String warning){
  if(vanilla!=null)return vanilla+"\n\n"+warning;
  if(p.blueprint().constructor().mustBeIndoors()&&p.cost().support()>0)warning+="\n\nThe roof lacks support; maintenance costs may increase.";
  return warning;
 }
 public static String lossText(Herd h,RelocationCheck.Result r){if(r.field().visited()==0)return "No cleared, walkable pasture tiles are available. All "+h.size()+" animals will become Livestock. Continue?";return r.toLivestock().length+" of "+h.size()+" animals cannot be accommodated or reach the new pasture and will become Livestock. Final capacity: "+r.finalCapacity()+". Continue?";}
}

