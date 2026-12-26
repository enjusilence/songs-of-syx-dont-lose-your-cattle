package pasturedev.live;
import settlement.room.main.Room;
import settlement.room.main.util.RoomState;
/** Vanilla state plus stable token; live entities remain in the settlement. */
public final class LiveRoomState extends RoomState {
 private static final long serialVersionUID=1L;
 final RoomState vanilla;public final long token;
 public transient int previewLoss;
 public transient PlanMask preparedMask;
 public transient RelocationCheck.Result preparedResult;
 LiveRoomState(RoomState vanilla,long token){this.vanilla=vanilla;this.token=token;}
 @Override public void apply(Room r,int x,int y){vanilla.apply(r,x,y);HerdRegistry.complete(token,r);}
 @Override public void applyRepaired(Room r,int x,int y){vanilla.applyRepaired(r,x,y);HerdRegistry.complete(token,r);}
}

