package pasturedev.live;
import java.lang.reflect.*;
import java.util.*;
import settlement.entity.animal.Animal;
import settlement.main.SETT;
import settlement.room.food.pasture.PastureInstance;
import settlement.room.main.ROOMA;
import game.time.TIME;
public final class EngineBridge {
 private EngineBridge(){}
 static final Field MAX=field(PastureInstance.class,"animalsMax"), CURRENT=field(PastureInstance.class,"animalsCurrent"), CUBS=field(PastureInstance.class,"animalsCubs"), FETCH=field(PastureInstance.class,"animalsToFetch");
 static int max(PastureInstance p){try{return MAX.getShort(p);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
 static void clampFetch(PastureInstance p,int incoming){try{FETCH.setShort(p,(short)Math.min(FETCH.getShort(p),Math.max(0,max(p)-p.animalsCurrent()-incoming)));}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
 static void unreserve(PastureInstance p,int incoming){try{FETCH.setShort(p,(short)Math.min(FETCH.getShort(p)+1,Math.max(0,max(p)-p.animalsCurrent()-incoming)));}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
 static void attach(PastureInstance p,Member m){try{CURRENT.setShort(p,(short)(p.animalsCurrent()+1));if(m.frozenCub)CUBS.setShort(p,(short)(CUBS.getShort(p)+1));restoreAge(m.animal,m,day());setState(m.animal,STAND);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
 static final Field BIRTH=field(Animal.class,"birthDay"),CUB=field(Animal.class,"cub"),DAMAGE=field(Animal.class,"damage"),STATE=field(Animal.class,"state");
 static final Class<?> STATE_CLASS=STATE.getType();
 static final Method SET_STATE=method(Animal.class,"setState",STATE_CLASS,float.class),KILL=method(Animal.class,"kill",boolean.class,boolean.class);
 static final Object GRAZE=state("GRACE"),WALK=state("WALK_RANDOM"),STAND=state("STAND"),UNCONSCIOUS=state("UNCONSIOUS");
 static final Method STATE_UPDATE=method(STATE_CLASS,"update",Animal.class,double.class);
 static final Method FENCE=method(cls("settlement.room.food.pasture.Constructor"),"isFence",ROOMA.class,int.class,int.class);
 static Class<?> cls(String s){try{return Class.forName(s);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
 static Field field(Class<?> c,String s){try{Field f=c.getDeclaredField(s);f.setAccessible(true);return f;}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
 static Method method(Class<?> c,String s,Class<?>... params){try{Method m=c.getDeclaredMethod(s,params);m.setAccessible(true);return m;}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
 static Object state(String key){for(Object v:STATE_CLASS.getEnumConstants())if(((Enum<?>)v).name().equals(key))return v;throw new IllegalStateException(key);}
 static Object invoke(Method m,Object o,Object...args){try{return m.invoke(o,args);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
 public static List<Animal> collect(PastureInstance p){
  List<Animal> out=new ArrayList<>();Set<Animal> seen=Collections.newSetFromMap(new IdentityHashMap<>());
  for(var e:SETT.ENTITIES().fillTiles(p.body()))if(e instanceof Animal a&&a.domesticated()&&!a.isRemoved()&&p.is(a.tc())&&seen.add(a))out.add(a);
  return out;
 }
 static int day(){return TIME.days().bitsSinceStart();}
 static Member freeze(Animal a,Herd h,int day){try{return new Member(a,h,day,day-BIRTH.getInt(a));}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
 static void restoreAge(Animal a,Member m,int day){try{BIRTH.setInt(a,day-m.frozenAgeDays);CUB.setBoolean(a,m.frozenCub);m.lastDay=day;}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
 static Object currentState(Animal a){try{return STATE.get(a);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
 static void setState(Animal a,Object s){if(currentState(a)!=s)invoke(SET_STATE,a,s,1f);}
 static boolean killIfInjured(Animal a){try{float d=DAMAGE.getFloat(a);if(d>1){invoke(KILL,a,d==2f,false);return true;}return false;}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
}



