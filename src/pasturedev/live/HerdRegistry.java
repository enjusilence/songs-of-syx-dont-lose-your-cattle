package pasturedev.live;
import settlement.entity.animal.Animal;
import settlement.main.SETT;
import settlement.room.food.pasture.PastureInstance;
import settlement.room.main.util.RoomState;
import java.util.*;
public final class HerdRegistry {
 static final class Session {
  final IdentityHashMap<Animal,Member> members=new IdentityHashMap<>();
  final Map<Long,Herd> herds=new LinkedHashMap<>();
  // Registered animals are never included in the pending count or saved twice.
  final IdentityHashMap<Animal,Member> guides=new IdentityHashMap<>();
  long nextToken=1;
 }
 private static Session session;
 static void use(Session s){session=s;}
 static Session session(){if(session==null)throw new IllegalStateException("Herder script not initialized");return session;}
 private HerdRegistry(){}
 public static boolean active(){return session!=null&&!session.members.isEmpty();}
 public static Member guide(Animal a){return session==null||session.guides.isEmpty()?null:session.guides.get(a);}
 public static void forgetGuide(Animal a){if(session!=null)session.guides.remove(a);}
 static void endGuides(PastureInstance p){
  if(session!=null&&!session.guides.isEmpty())session.guides.values().removeIf(m->m.herd.finished==p);
 }
 public static Member find(Animal a){Member m=session().members.get(a);return m!=null&&m.id==a.id()?m:null;}
 public static boolean canBegin(PastureInstance p){
  if(incoming(p)>0)return false;var list=EngineBridge.collect(p);if(list.size()!=p.animalsCurrent())return false;
  for(Animal a:list)if(session().members.containsKey(a)||a.spot()!=null||a.species()!=p.blueprintI().species||a.id()<0||SETT.ENTITIES().getByID(a.id())!=a||!p.is(a.ssx(),a.ssy()))return false;return true;
 }
 public static RoomState begin(PastureInstance p,RoomState original){
  if(!canBegin(p))throw new IllegalStateException("inconsistent pasture herd");
  endGuides(p);
  if(p.animalsCurrent()==0)return original;
  BitSet old=new BitSet(SETT.TAREA),safe=new BitSet(SETT.TAREA);
  for(var t:p.body())if(p.is(t)){int x=t.x(),y=t.y(),i=y*SETT.TWIDTH+x;old.set(i);
   if(!settlement.room.food.pasture.ROOM_PASTURE.isGate(x,y)&&!(Boolean)EngineBridge.invoke(EngineBridge.FENCE,p.constructor(),p,x,y)&&!SETT.PATH().solidity.is(x,y))safe.set(i);
  }
  Herd h=new Herd(session().nextToken++,p.blueprint().key,p.mX(),p.mY(),old,safe);
  int day=EngineBridge.day();
  for(Animal a:EngineBridge.collect(p)){Member m=EngineBridge.freeze(a,h,day);if(h.members.put(m.id,m)!=null)throw new IllegalStateException("duplicate id");}
  session().herds.put(h.token,h);for(Member m:h.members.values())session().members.put(m.animal,m);
  return new LiveRoomState(original,h.token);
 }
 public static void onRemoved(Animal a){detach(a,true);}
 private static void detach(Animal a,boolean lost){Member m=session().members.remove(a);if(m!=null){Herd h=m.herd;h.members.remove(m.id);closeIfEmpty(h);if(lost&&h.finished!=null&&h.finished.exists())EngineBridge.unreserve(h.finished,incoming(h.finished));}}
 private static void closeIfEmpty(Herd h){if(h.members.isEmpty()){h.phase=Herd.Phase.CLOSED;session().herds.remove(h.token);}}
 public static void release(Member m){Animal a=m.animal;if(a.isRemoved()){onRemoved(a);return;}int x=a.tc().x(),y=a.tc().y();a.helloMyNameIsInigoMontoyaYouKilledMyFatherPrepareToDie();SETT.THINGS().resources.create(x,y,init.resources.RESOURCES.LIVESTOCK(),1);}
 public static void reopen(long token){Herd h=get(token);if(h==null)return;h.phase=Herd.Phase.PLANNING;h.oldMask.clear();h.oldMask.or(h.targetMask);h.safeOld.clear();h.safeOld.or(h.safeTarget);h.finished=null;h.routes=null;for(Member m:h.members.values())m.startTrip(false);}
 public static void abandon(long token){Herd h=get(token);if(h!=null)for(Member m:new ArrayList<>(h.members.values()))release(m);}
 static void startTrips(Herd h,settlement.room.main.Room.RoomInstanceImp area){
  for(Member m:h.members.values()){
   var t=m.animal.tc();
   m.startTrip(h.finished!=null||!PlanBridge.interior(area,t.x(),t.y()));
  }
 }
 public static void commit(Herd h,PlanMask mask,RelocationCheck.Result result,settlement.room.main.Room.RoomInstanceImp area){
  if(h.phase!=Herd.Phase.PLANNING)throw new IllegalStateException("not planning");
  h.lastReplan=Double.NEGATIVE_INFINITY;h.targetMask=mask.target();h.safeTarget=mask.safeInterior();h.flow=result.field();int anchor=h.targetMask.nextSetBit(0);if(anchor<0)throw new IllegalStateException("empty destination");h.targetX=anchor%SETT.TWIDTH;h.targetY=anchor/SETT.TWIDTH;h.phase=Herd.Phase.BUILDING;
  h.routes=null;startTrips(h,area);
  for(int id:result.toLivestock()){Member m=h.members.get(id);if(m!=null)release(m);}
 }
 public static void complete(long token,settlement.room.main.Room r){
  Herd h=get(token);if(h==null||h.finished!=null)return;
  if(!(r instanceof PastureInstance p)||!p.blueprint().key.equals(h.blueprint))throw new IllegalStateException("wrong destination pasture");
  h.finished=p;h.phase=Herd.Phase.RELOCATING;
  for(Member m:new ArrayList<>(h.members.values()))if(arrived(m))attach(m);
  EngineBridge.clampFetch(p,incoming(p));
  if(!h.members.isEmpty()){h.lastReplan=Double.NEGATIVE_INFINITY;replan(h);}
 }
 static boolean arrived(Member m){
  Herd h=m.herd;Animal a=m.animal;var p=h.finished;
  if(p==null||!p.exists()||!PlanBridge.interior(p,a.ssx(),a.ssy()))return false;
  // The spatial index can lag behind physics. Wait until the entire body clears the entrance.
  var b=a.body();
  for(int y=b.y1()>>6;y<=b.y2()>>6;y++)
   for(int x=b.x1()>>6;x<=b.x2()>>6;x++)
    if(!PlanBridge.interior(p,x,y))return false;
  return HerdMovement.clearBody(a,h);
 }
 static void attach(Member m){Herd h=m.herd;PastureInstance p=h.finished;if(p.animalsCurrent()>=EngineBridge.max(p)){release(m);return;}EngineBridge.attach(p,m);detach(m.animal,false);if(m.spread)session.guides.put(m.animal,m);EngineBridge.clampFetch(p,incoming(p));}
 public static int incoming(PastureInstance p){int n=0;for(Herd h:session().herds.values())if(h.finished==p)n+=h.members.size();return n;}
 public static void clampFetch(PastureInstance p){int n=incoming(p);if(n>0)EngineBridge.clampFetch(p,n);}
 public static boolean reservedFull(PastureInstance p){int n=incoming(p);return n>0&&p.animalsCurrent()+n>=EngineBridge.max(p);}
 public static void cancelForRoom(PastureInstance p){endGuides(p);if(!active())return;for(Herd h:new ArrayList<>(session().herds.values()))if(h.finished==p)abandon(h.token);}
 public static void replan(Herd h){double now=game.time.TIME.currentSecond();if(now==h.lastReplan)return;h.lastReplan=now;BitSet walks=PlanBridge.walkable(h,h.targetMask);BitSet goals=PlanBridge.goals(h,walks);h.safeTarget=goals;h.flow=FlowField.route(SETT.TWIDTH,SETT.THEIGHT,walks,goals);}

 public static Herd get(long token){return session().herds.get(token);}
 public static void rollbackIfStillExists(PastureInstance p){if(!p.exists())return;var it=session().herds.values().iterator();while(it.hasNext()){Herd h=it.next();if(h.phase==Herd.Phase.PLANNING&&h.originX==p.mX()&&h.originY==p.mY()&&h.blueprint.equals(p.blueprint().key)){for(Member m:h.members.values())session().members.remove(m.animal);h.members.clear();h.phase=Herd.Phase.CLOSED;it.remove();}}}
 public static void clear(){if(session!=null){session.members.clear();session.guides.clear();session.herds.clear();session.nextToken=1;}}
}












