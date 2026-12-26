package pasturedev.live;

import java.util.Arrays;
import settlement.entity.animal.Animal;
import settlement.main.SETT;

/** Optional second leg. A failed walk never changes livestock or arrival accounting. */
public final class Distribution {
 private Distribution(){}
 static int tile(Animal a){return a.tc().x()+a.tc().y()*SETT.TWIDTH;}
 private static boolean open(Herd h,int i){
  return i>=0&&HerdMovement.safe(h,i%SETT.TWIDTH,i/SETT.TWIDTH);
 }
 private static int[] occupied(Member self){
  Herd h=self.herd;
  var guides=HerdRegistry.session().guides;
  var residents=h.finished==null?null:EngineBridge.collect(h.finished);
  int[] out=new int[h.members.size()+guides.size()+(residents==null?0:residents.size())];
  int n=0;
  for(Member m:h.members.values()){
   if(m==self)continue;
   if(m.destination()>=0)out[n++]=m.destination();
   else if(h.targetMask.get(tile(m.animal)))out[n++]=tile(m.animal);
  }
  if(residents!=null){
   for(var a:residents)if(a!=self.animal)out[n++]=tile(a);
   for(var m:guides.values())if(m!=self&&m.herd==h&&m.destination()>=0)out[n++]=m.destination();
  }
  return Arrays.copyOf(out,n);
 }
 private static boolean end(Member m){
  m.spread=false;m.route=null;m.target=-1;
  m.animal.speed.magnitudeTargetSet(0);
  EngineBridge.setState(m.animal,EngineBridge.STAND);
  return false;
 }
 // Already counted in the pasture. Vanilla still runs its normal update and life cycle.
 public static void steerRegistered(Member m,double dt){
  Animal a=m.animal;var p=m.herd.finished;
  if(dt<=0)return;
  if(a.isRemoved()||a.id()!=m.id||!p.exists()||!p.is(a.tc())||!a.domesticated()
     ||EngineBridge.currentState(a)==EngineBridge.UNCONSCIOUS||!steer(m,dt))
   HerdRegistry.forgetGuide(a);
 }

 static boolean steer(Member m,double dt){
  Animal a=m.animal;Herd h=m.herd;
  int i=tile(a),w=SETT.TWIDTH,x=a.body().cX(),y=a.body().cY();
  if(m.lastX==x&&m.lastY==y)m.stalled++;else m.stalled=0;
  m.lastX=x;m.lastY=y;
  if(m.stalled>40)return end(m);
  int next;
  if(!open(h,i)){
   // Cross the entrance before selecting an interior destination.
   next=h.flow.next(i);
   if(next<0||next==i||!h.targetMask.get(next)||!PlanBridge.walkable(h,next,h.targetMask))return end(m);
  }else{
   if(m.route!=null&&(!open(h,m.destination())||!open(h,m.route[m.cursor]))){
    m.route=null;
    if(++m.retries>3)return end(m);
   }
   if(m.route==null){
    if(h.routes==null)h.routes=new PastureRoutes(w,h.targetMask,t->open(h,t));
    m.route=h.routes.assign(i,occupied(m),h.sampling);
    if(m.route==null)return end(m);
    m.cursor=0;
   }
   next=m.route[m.cursor];
   if(next==i&&Math.hypot(x-(i%w*64+32),y-(i/w*64+32))<2){
    if(++m.cursor==m.route.length)return end(m);
    next=m.route[m.cursor];
    if(!open(h,next)){
     m.route=null;
     if(++m.retries>3)return end(m);
     a.speed.magnitudeInit(0);
     return true;
    }
   }
  }
  int dx=next%w*64+32-x,dy=next/w*64+32-y;
  double dist=Math.hypot(dx,dy);
  if(dist<0.01)return end(m);
  EngineBridge.setState(a,EngineBridge.WALK);
  double speed=Math.min(a.speed.magnitudeMax()*0.55,Math.min(dist,4)/dt);
  a.speed.setRawNormalized(dx/dist,dy/dist,speed);
  return true;
 }
}
