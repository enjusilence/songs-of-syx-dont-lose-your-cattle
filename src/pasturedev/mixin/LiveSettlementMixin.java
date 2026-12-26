package pasturedev.mixin;
import pasturedev.live.HerdRegistry;
import snake2d.util.file.FileGetter;
import vizardalpha.polyphon.api.*;
@Mixin(target="settlement.main.SETT")
public final class LiveSettlementMixin {
 @Inject(method="load",params={FileGetter.class},at=At.RETURN)
 public void load(){pasturedev.live.HerdSaveScript.bindAfterLoad();}
 @Inject(method="CreateFromWorldMap",params={int.class,int.class,boolean.class},at=At.HEAD)
 public void generate(){HerdRegistry.clear();}
}


