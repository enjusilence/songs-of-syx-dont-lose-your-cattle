package pasturedev;

import java.io.Serializable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import game.time.TIME;
import init.resources.RESOURCES;
import settlement.entity.animal.Animal;
import settlement.main.SETT;
import settlement.room.food.pasture.PastureInstance;
import settlement.room.main.Room;
import settlement.room.main.Room.RoomInstanceImp;
import settlement.room.main.ROOMA;
import settlement.room.main.util.RoomState;
import settlement.path.AVAILABILITY;

/** Serialized by vanilla as part of ConstructionInstance's RoomState. */
public final class HerdState extends RoomState {
    private static final long serialVersionUID = 1L;
    private final RoomState vanilla;
    private final String blueprint;
    private final int originX, originY;
    private final ArrayList<AnimalState> herd = new ArrayList<>();
    private boolean handedOff;
    private record AnimalState(int x,int y,int age,boolean cub,double mass,float damage) implements Serializable {
        private static final long serialVersionUID = 1L;
    }
    private static final Field CUB=field(Animal.class,"cub"), BIRTH=field(Animal.class,"birthDay"), DAMAGE=field(Animal.class,"damage");
    private static final Field MAX=field(PastureInstance.class,"animalsMax"), CURRENT=field(PastureInstance.class,"animalsCurrent"), CUBS=field(PastureInstance.class,"animalsCubs"), FETCH=field(PastureInstance.class,"animalsToFetch");
    private static final Method FENCE=fenceMethod(), AVAIL=method(PastureInstance.class,"getAvailability",int.class);
    private HerdState(PastureInstance p,RoomState original){vanilla=original; blueprint=p.blueprint().key; originX=p.mX(); originY=p.mY();}
    private static Field field(Class<?> c,String name){try{var f=c.getDeclaredField(name);f.setAccessible(true);return f;}catch(Exception e){throw new IllegalStateException(e);}}
    private static Method method(Class<?> c,String name,Class<?>... params){try{var m=c.getDeclaredMethod(name,params);m.setAccessible(true);return m;}catch(Exception e){throw new IllegalStateException(e);}}
    private static Method fenceMethod(){try{return method(Class.forName("settlement.room.food.pasture.Constructor"),"isFence",ROOMA.class,int.class,int.class);}catch(Exception e){throw new IllegalStateException(e);}}
    public static RoomState capture(RoomInstanceImp room,int x,int y,boolean repair){
        var original=room.makeState(x,y,repair);
        if(!(room instanceof PastureInstance p)||repair||p.animalsCurrent()==0)return original;
        var result=new HerdState(p,original);
        var entities=new ArrayList<Animal>();
        int day=TIME.days().bitsSinceStart();
        try{
            for(var entity:SETT.ENTITIES().fillTiles(p.body()))if(entity instanceof Animal a && a.domesticated() && !a.isRemoved() && p.is(a.tc()) && a.species()==p.blueprintI().species){
                entities.add(a); result.herd.add(new AnimalState(a.tc().x(),a.tc().y(),day-BIRTH.getInt(a),a.cub(),a.physics.getMass(),DAMAGE.getFloat(a)));
            }
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        if(entities.size()!=p.animalsCurrent()) {System.out.println("[Pasture] count mismatch; vanilla fallback");return original;}
        // Native removal decrements the room's counters; dispose then sees no animals to convert to livestock.
        for(var a:entities)a.helloMyNameIsInigoMontoyaYouKilledMyFatherPrepareToDie();
        System.out.println("[Pasture] captured "+result.herd.size()+" at "+x+","+y);
        return result;
    }
    public int pending(){return herd.size();}
    public void handOff(){handedOff=true;}
    public void beginPlanning(){handedOff=false;}
    public void planningAbandoned(){if(!handedOff)release(originX,originY);}
    public void release(int x,int y){if(herd.isEmpty())return;SETT.THINGS().resources.create(x,y,RESOURCES.LIVESTOCK(),herd.size());herd.clear();}
    @Override public void apply(Room room,int x,int y){vanilla.apply(room,x,y);restore(room,x,y);}
    @Override public void applyRepaired(Room room,int x,int y){vanilla.applyRepaired(room,x,y);restore(room,x,y);}
    private static boolean safe(PastureInstance p,int x,int y)throws ReflectiveOperationException {
        if(!SETT.IN_BOUNDS(x,y)||!p.is(x,y))return false;
        return !(Boolean)FENCE.invoke(p.constructor(),p,x,y) && !((AVAILABILITY)AVAIL.invoke(p,x+y*SETT.TWIDTH)).tileCollide;
    }
    private void restore(Room room,int x,int y){
        if(herd.isEmpty()||!(room instanceof PastureInstance p)||!blueprint.equals(p.blueprint().key))return;
        try{
            var tiles=new ArrayList<Integer>();
            for(var tile:p.body())if(safe(p,tile.x(),tile.y()))tiles.add(tile.x()+tile.y()*SETT.TWIDTH);
            int cap=MAX.getShort(p), current=p.animalsCurrent(), cubs=CUBS.getShort(p), restored=0;
            int day=TIME.days().bitsSinceStart();
            while(!herd.isEmpty() && current<cap && !tiles.isEmpty()){
                var a=herd.getLast();
                int tile=safe(p,a.x(),a.y())?a.x()+a.y()*SETT.TWIDTH:tiles.get(restored%tiles.size());
                var entity=new Animal((tile%SETT.TWIDTH)*64+32,(tile/SETT.TWIDTH)*64+32,p.blueprintI().species,null,0);
                if(entity.isRemoved())break;
                entity.domesticate(); CUB.setBoolean(entity,a.cub()); BIRTH.setInt(entity,day-a.age()); DAMAGE.setFloat(entity,a.damage()); entity.physics.setMass(a.mass());
                current++; if(a.cub())cubs++; CURRENT.setShort(p,(short)current); CUBS.setShort(p,(short)cubs); FETCH.setShort(p,(short)Math.max(0,cap-current));
                herd.removeLast(); restored++;
            }
            int excess=herd.size(); if(excess>0)release(x,y);
            System.out.println("[Pasture] restored="+restored+" livestock="+excess+" cap="+cap+" total="+current+" cubs="+cubs);
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
}

