package pasturedev.live;
import settlement.entity.animal.Animal;
public final class Member {
 public final int id,speciesIndex,frozenAgeDays;
 public final boolean frozenCub;
 final Animal animal;
 final Herd herd;
 int lastDay, target=-1, blockedTicks;
 boolean enclosed,spread;
 int[] route;
 int cursor,retries,stalled,lastX,lastY;
 int destination(){return route==null?-1:route[route.length-1];}
 void startTrip(boolean incoming){
  spread=incoming;route=null;cursor=retries=stalled=0;target=-1;enclosed=false;
 }
 Member(Animal a,Herd herd,int day,int age){
  this(a,herd,day,age,a.cub());
 }
 Member(Animal a,Herd herd,int day,int age,boolean cub){
  this.animal=a;this.herd=herd;id=a.id();speciesIndex=a.species().index();frozenCub=cub;frozenAgeDays=age;lastDay=day;
 }
}


