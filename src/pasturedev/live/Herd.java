package pasturedev.live;
import java.util.*;
public final class Herd {
 public enum Phase {PLANNING,RELOCATING,BUILDING,FINISHED_WAITING,CLOSED}
 public final long token;
 public final String blueprint;
 public final int originX,originY;
 final BitSet oldMask,safeOld;
 final Map<Integer,Member> members=new LinkedHashMap<>();
 PastureRoutes routes;
 final Random sampling=new Random(0x71A2);
 Phase phase=Phase.PLANNING;
 BitSet targetMask,safeTarget; FlowField flow;
 settlement.room.food.pasture.PastureInstance finished;
 int targetX,targetY; double lastReplan=Double.NEGATIVE_INFINITY;
 Herd(long token,String blueprint,int x,int y,BitSet old,BitSet safe){
  this.token=token;this.blueprint=blueprint;originX=x;originY=y;oldMask=(BitSet)old.clone();safeOld=(BitSet)safe.clone();
 }
 public Phase phase(){return phase;}
 public int size(){return members.size();}
 public boolean contains(int x,int y){return settlement.main.SETT.IN_BOUNDS(x,y)&&oldMask.get(y*settlement.main.SETT.TWIDTH+x);}
}


