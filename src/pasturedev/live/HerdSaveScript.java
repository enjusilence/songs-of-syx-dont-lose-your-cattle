package pasturedev.live;

import java.io.IOException;
import java.util.*;
import script.SCRIPT;
import snake2d.util.file.FileGetter;
import snake2d.util.file.FilePutter;
import settlement.entity.animal.Animal;
import settlement.main.SETT;
import settlement.room.food.pasture.PastureInstance;

public final class HerdSaveScript implements SCRIPT {
 private static Instance current;
 public CharSequence name(){return "Don't Lose Your Cattle";}
 public CharSequence desc(){return "Preserve herds and crops during reconstruction.";}
 public boolean forceInit(){return true;}
 public SCRIPT_INSTANCE createInstance(){FarmUpdates.clear();current=new Instance();HerdRegistry.use(current.state);return current;}
 public static String planningBlueprint(){if(current==null)return null;if(current.pendingPlannerBlueprint!=null&&!current.pendingPlannerBlueprint.isEmpty())return current.pendingPlannerBlueprint;if(current.pending!=null)for(SavedHerd h:current.pending)if(h.herd().phase==Herd.Phase.PLANNING)return h.herd().blueprint;return null;}
 public static void bindAfterLoad(){if(current!=null)current.bind();}
 static record SavedMember(int id,int species,int age,boolean cub){}
 static record SavedHerd(Herd herd,List<SavedMember> members){}
 static final class Instance implements SCRIPT_INSTANCE {
  final HerdRegistry.Session state=new HerdRegistry.Session();
  int[] farmAnchors=new int[0];
  List<SavedHerd> pending;String pendingPlannerBlueprint;
  public void update(double dt){}
  public void save(FilePutter f){
   int[] farms=FarmUpdates.anchors();
   f.i(farms.length==0?2:3);
   if(farms.length>0){f.i(farms.length);for(int tile:farms)f.i(tile);}
   var bp=SETT.ROOMS().placement.placer.blueprint();f.chars(bp instanceof settlement.room.food.pasture.ROOM_PASTURE?bp.key:"");f.l(state.nextToken);f.i(state.herds.size());
   for(Herd h:state.herds.values()){
    f.l(h.token);f.chars(h.blueprint);f.i(h.originX);f.i(h.originY);f.i(h.phase.ordinal());
    f.i(h.targetX);f.i(h.targetY);
    writeMask(f,h.oldMask);writeMask(f,h.safeOld);writeMask(f,h.targetMask);writeMask(f,h.safeTarget);
    f.i(h.members.size());for(Member m:h.members.values()){f.i(m.id);f.i(m.speciesIndex);f.i(m.frozenAgeDays);f.bool(m.frozenCub);}
   }
  }
  public void load(FileGetter f)throws IOException{
   int version=f.i();if(version<1||version>3)throw new IOException("Unknown pasture registry version");if(version==3){
    farmAnchors=new int[bounded(f.i(),SETT.TAREA)];
    for(int i=0;i<farmAnchors.length;i++)farmAnchors[i]=bounded(f.i(),SETT.TAREA-1);
   }
   pendingPlannerBlueprint=version>=2?f.chars():null;
   state.nextToken=f.l();int count=bounded(f.i(),SETT.TAREA);
   pending=new ArrayList<>(count);
   for(int i=0;i<count;i++){
    long token=f.l();String blueprint=f.chars();int ox=f.i(),oy=f.i(),phase=f.i(),tx=f.i(),ty=f.i();
    BitSet old=readMask(f),safe=readMask(f),target=readMask(f),safeTarget=readMask(f);
    if(old==null||safe==null||phase<0||phase>=Herd.Phase.CLOSED.ordinal())throw new IOException("Invalid pasture herd");
    Herd h=new Herd(token,blueprint,ox,oy,old,safe);h.phase=Herd.Phase.values()[phase];h.targetX=tx;h.targetY=ty;h.targetMask=target;h.safeTarget=safeTarget;
    int n=bounded(f.i(),SETT.TAREA);List<SavedMember> list=new ArrayList<>(n);
    for(int k=0;k<n;k++)list.add(new SavedMember(f.i(),f.i(),f.i(),f.bool()));
    pending.add(new SavedHerd(h,list));
   }
  }
  void bind(){
   if(pending==null)return;
   FarmUpdates.bind(farmAnchors);
   Set<Long> tokens=new HashSet<>();Set<Integer> ids=new HashSet<>();
   Map<Long,PastureInstance> finished=new HashMap<>();
   // Validate all identities and room markers before mutating entities or emitting resources.
   for(SavedHerd s:pending){
    Herd h=s.herd();
    if(h.token<=0||h.token>=state.nextToken||!tokens.add(h.token))throw new IllegalStateException("Invalid pasture token "+h.token);
    for(SavedMember saved:s.members()){
     if(saved.id()<0||!ids.add(saved.id()))throw new IllegalStateException("Duplicate saved pasture animal "+saved.id());
     var e=SETT.ENTITIES().getByID(saved.id());
     if(!(e instanceof Animal a)||a.isRemoved()||!a.domesticated()||a.species().index()!=saved.species()||a.spot()!=null)throw new IllegalStateException("Saved pasture animal mismatch "+saved.id());
    }
    if(h.phase==Herd.Phase.PLANNING)continue;
    if(h.targetMask==null||h.safeTarget==null||!SETT.IN_BOUNDS(h.targetX,h.targetY))throw new IllegalStateException("Invalid destination "+h.token);
    var room=SETT.ROOMS().map.get(h.targetX,h.targetY);
    if(!(room instanceof settlement.room.main.Room.RoomInstanceImp ri)||!sameArea(ri,h.targetMask))throw new IllegalStateException("Missing pasture footprint "+h.token);
    if(h.phase==Herd.Phase.RELOCATING){
     if(!(room instanceof PastureInstance p)||!p.blueprint().key.equals(h.blueprint))throw new IllegalStateException("Missing finished pasture "+h.token);
     finished.put(h.token,p);
    }else if(h.phase!=Herd.Phase.BUILDING||!(ri.makeState(h.targetX,h.targetY,false) instanceof LiveRoomState ls)||ls.token!=h.token||ri.constructor()==null||!ri.constructor().blue().key.equals(h.blueprint))throw new IllegalStateException("Missing construction marker "+h.token);
   }
   for(SavedHerd s:pending){
    Herd h=s.herd();state.herds.put(h.token,h);
    for(SavedMember saved:s.members()){
     Animal a=(Animal)SETT.ENTITIES().getByID(saved.id());
     Member m=new Member(a,h,EngineBridge.day(),saved.age(),saved.cub());h.members.put(m.id,m);state.members.put(a,m);EngineBridge.restoreAge(a,m,EngineBridge.day());
    }
    if(h.phase==Herd.Phase.PLANNING){HerdRegistry.abandon(h.token);continue;}
    h.finished=finished.get(h.token);
    if(h.finished!=null)HerdRegistry.clampFetch(h.finished);
    HerdRegistry.replan(h);
    HerdRegistry.startTrips(h,(settlement.room.main.Room.RoomInstanceImp)SETT.ROOMS().map.get(h.targetX,h.targetY));
   }
   pending=null;pendingPlannerBlueprint=null;
  }
  private static boolean sameArea(settlement.room.main.Room.RoomInstanceImp room,BitSet mask){
   if(room.area()!=mask.cardinality())return false;
   for(int i=mask.nextSetBit(0);i>=0;i=mask.nextSetBit(i+1))if(i>=SETT.TAREA||!room.is(i%SETT.TWIDTH,i/SETT.TWIDTH))return false;
   return true;
  }
  private static int bounded(int n,int max)throws IOException{if(n<0||n>max)throw new IOException("Invalid pasture count "+n);return n;}
  private static void writeMask(FilePutter f,BitSet b){if(b==null){f.i(-1);return;}long[] words=b.toLongArray();f.i(words.length);for(long w:words)f.l(w);}
  private static BitSet readMask(FileGetter f)throws IOException{int n=f.i();if(n==-1)return null;bounded(n,(SETT.TAREA+63)/64);long[] words=new long[n];for(int i=0;i<n;i++)words[i]=f.l();return BitSet.valueOf(words);}
 }
}



