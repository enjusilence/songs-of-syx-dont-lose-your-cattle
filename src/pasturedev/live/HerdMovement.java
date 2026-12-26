package pasturedev.live;
import settlement.entity.animal.Animal;
import settlement.entity.ResolverTile;
import settlement.main.SETT;
import snake2d.util.rnd.RND;
public final class HerdMovement {
 private HerdMovement(){}
 private static void stop(Animal a){a.speed.magnitudeTargetSet(0);a.speed.setRawNormalized(0,-1,0);}
 static boolean safe(Herd h,int x,int y){
  if(!SETT.IN_BOUNDS(x,y))return false;
  int i=x+y*SETT.TWIDTH;
  if(h.phase==Herd.Phase.PLANNING)return h.safeOld.get(i)&&PlanBridge.walkable(h,i,h.oldMask);
  if(!h.targetMask.get(i)||!PlanBridge.walkable(h,i,h.targetMask))return false;
  if(h.safeTarget.get(i))return true;
  // A previously blocked tile may have been cleared by builders.
  var room=SETT.ROOMS().map.get(x,y);
  if(room instanceof settlement.room.main.Room.RoomInstanceImp area && room.constructor()!=null
    && PlanBridge.cleared(room.constructor(),x,y)&&SETT.ROOMS().fData.tile.get(x,y)==null
    && !(Boolean)EngineBridge.invoke(EngineBridge.FENCE,room.constructor(),area,x,y)){
   h.safeTarget.set(i);return true;
  }
  return false;
 }
 static boolean clearBody(Animal a,Herd h){return footprint(a,h,0,0);}
 public static boolean wall(Animal a,int x,int y){
  Member m=HerdRegistry.find(a);
  return m!=null && m.enclosed && !safe(m.herd,x,y);
 }
 static boolean inside(Animal a,Herd h){
  var b=a.body();
  for(int y=b.y1()>>6;y<=b.y2()>>6;y++)
   for(int x=b.x1()>>6;x<=b.x2()>>6;x++)
    if(!safe(h,x,y))return false;
  return true;
 }
 // Same state probabilities and timers as the domestic branch of Animal.update.
 private static boolean wander(Animal a,Member m,double dt){
  m.enclosed=true;
  m.target=-1;
  a.physics.move(a,a.speed,dt);
  Object state=EngineBridge.currentState(a);
  if(!(Boolean)EngineBridge.invoke(EngineBridge.STATE_UPDATE,state,a,dt)){
   if(!a.speed.isZero()) EngineBridge.invoke(EngineBridge.SET_STATE,a,EngineBridge.STAND,1f);
   else if(RND.rInt(4)==0) EngineBridge.invoke(EngineBridge.SET_STATE,a,EngineBridge.WALK,0.25f+RND.rFloat());
   else if(RND.rBoolean()){
    a.speed.turnRandom();
    EngineBridge.invoke(EngineBridge.SET_STATE,a,EngineBridge.STAND,5f+RND.rFloat(5));
   }else EngineBridge.invoke(EngineBridge.SET_STATE,a,EngineBridge.GRAZE,8f+RND.rFloat(8));
  }
  ResolverTile.collide(a);
  return !a.isRemoved();
 }
 private static boolean footprint(Animal a,Herd h,double dx,double dy){
  var r=a.body();int x1=(int)Math.floor((r.x1()+dx)/64.0),y1=(int)Math.floor((r.y1()+dy)/64.0),x2=(int)Math.floor((r.x2()+Math.ceil(dx))/64.0),y2=(int)Math.floor((r.y2()+Math.ceil(dy))/64.0);
  for(int y=y1;y<=y2;y++)for(int x=x1;x<=x2;x++){
   if(!SETT.IN_BOUNDS(x,y)||!PlanBridge.walkable(h,x+y*SETT.TWIDTH,h.phase==Herd.Phase.PLANNING?h.oldMask:h.targetMask))return false;
   if(h.phase==Herd.Phase.PLANNING&&!h.contains(x,y))return false;
  }return true;
 }
 private static double blockedOverlap(Animal a,Herd h,double dx,double dy){
  var r=a.body();double x1=r.x1()+dx,y1=r.y1()+dy,x2=r.x2()+dx,y2=r.y2()+dy;double total=0;
  for(int y=(int)Math.floor(y1/64);y<=(int)Math.floor(y2/64);y++)for(int x=(int)Math.floor(x1/64);x<=(int)Math.floor(x2/64);x++){
   if(!SETT.IN_BOUNDS(x,y)||!PlanBridge.walkable(h,x+y*SETT.TWIDTH,h.phase==Herd.Phase.PLANNING?h.oldMask:h.targetMask)||(h.phase==Herd.Phase.PLANNING&&!h.contains(x,y))){
    total+=Math.max(0,Math.min(x2,(x+1)*64)-Math.max(x1,x*64))*Math.max(0,Math.min(y2,(y+1)*64)-Math.max(y1,y*64));
   }
  }return total;
 }
 private static boolean escapeOverlap(Animal a,Member m,double dt){
  Herd h=m.herd;int x=a.tc().x(),y=a.tc().y(),i=x+y*SETT.TWIDTH;
  if(!PlanBridge.walkable(h,i,h.phase==Herd.Phase.PLANNING?h.oldMask:h.targetMask))return false;
  double dx=x*64+32-a.body().cX(),dy=y*64+32-a.body().cY(),dist=Math.hypot(dx,dy);if(dist<0.01)return false;
  double speed=Math.min(a.speed.magnitudeMax()*0.55,Math.min(dist,4)/dt),sx=dx/dist*speed*dt,sy=dy/dist*speed*dt;
  if(blockedOverlap(a,h,sx,sy)>blockedOverlap(a,h,0,0))return false;
  EngineBridge.setState(a,EngineBridge.WALK);m.target=i;a.speed.setRawNormalized(dx/dist,dy/dist,speed);a.physics.move(a,a.speed,dt);ResolverTile.collide(a);return true;
 }
 public static boolean tick(Animal a,Member m,double dt){
  int day=EngineBridge.day();if(day!=m.lastDay)EngineBridge.restoreAge(a,m,day);
  if(EngineBridge.killIfInjured(a))return false;
  if(EngineBridge.currentState(a)==EngineBridge.UNCONSCIOUS){if(!(Boolean)EngineBridge.invoke(EngineBridge.STATE_UPDATE,EngineBridge.UNCONSCIOUS,a,dt)){EngineBridge.setState(a,EngineBridge.STAND);m.target=-1;}return !a.isRemoved();}
  Herd h=m.herd;int x=a.tc().x(),y=a.tc().y(),w=SETT.TWIDTH,i=x+y*w;
  if(dt<=0){stop(a);return !a.isRemoved();}
  boolean planning=h.phase==Herd.Phase.PLANNING;
  if(planning&&!h.contains(x,y)){stop(a);return !a.isRemoved();}
  if(!planning&&HerdRegistry.arrived(m)){HerdRegistry.attach(m);stop(a);return !a.isRemoved();}
  if(h.finished==null && inside(a,h)){
   if(!planning && m.spread){
    m.enclosed=true;
    if(Distribution.steer(m,dt)){
     a.physics.move(a,a.speed,dt);
     ResolverTile.collide(a);
     return !a.isRemoved();
    }
   }
   return wander(a,m,dt);
  }
  // A changed footprint must be able to enter the enclosure from outside.
  m.enclosed=false;
  double px=a.body().cX(),py=a.body().cY();
  boolean travelling=!planning&&!safe(h,x,y);
  if(!planning&&h.finished!=null&&!travelling){m.target=i;}
  else if(travelling){
   // Builders may displace a resident after the plan was confirmed.
   m.spread=true;
   if(m.target<0&&Math.hypot(x*64+32-px,y*64+32-py)>=2&&PlanBridge.walkable(h,i,h.targetMask))m.target=i;
   int next=m.target>=0&&PlanBridge.walkable(h,m.target,h.targetMask)&&Math.hypot((m.target%w)*64+32-px,(m.target/w)*64+32-py)>=2?m.target:h.flow.next(i);
   if(next<0||!PlanBridge.walkable(h,next,h.targetMask)){HerdRegistry.replan(h);next=h.flow.next(i);}
   if(next<0){HerdRegistry.release(m);return false;}
   m.target=next;
  }else m.target=i;
  if(m.target<0){if(!planning&&Math.hypot(x*64+32-px,y*64+32-py)>=2)m.target=i;else{EngineBridge.setState(a,EngineBridge.STAND);stop(a);return true;}}
  double tx=(m.target%w)*64+32,ty=(m.target/w)*64+32,dx=tx-px,dy=ty-py,dist=Math.hypot(dx,dy);
  if(dist<0.01)return true;
  EngineBridge.setState(a,EngineBridge.WALK);double speed=Math.min(a.speed.magnitudeMax()*0.55,Math.min(dist,4)/dt);
  if(!footprint(a,h,0,0)){
   if(escapeOverlap(a,m,dt))return !a.isRemoved();
   stop(a);m.target=-1;ResolverTile.collide(a);return !a.isRemoved();
  }
  if(!footprint(a,h,dx/dist*speed*dt,dy/dist*speed*dt)){
   stop(a);m.target=-1;
   if(!planning&&travelling){m.target=i;}
   return true;
  }
  m.blockedTicks=0;
  a.speed.setRawNormalized(dx/dist,dy/dist,speed);
  a.physics.move(a,a.speed,dt);ResolverTile.collide(a);
  return !a.isRemoved();
 }
}





