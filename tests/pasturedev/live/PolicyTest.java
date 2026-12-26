package pasturedev.live;
import java.util.*;
import static pasturedev.live.RelocationCheck.*;
public final class PolicyTest {
 static BitSet bits(int... a){BitSet b=new BitSet();for(int i:a)b.set(i);return b;}
 static BitSet range(int a,int b){BitSet v=new BitSet();v.set(a,b);return v;}
 static void rejects(Runnable action){try{action.run();throw new AssertionError("invalid input accepted");}catch(IllegalArgumentException expected){}}
 static void eq(int a,int b){if(a!=b)throw new AssertionError(a+" != "+b);}
 static PlanMask mask(int w,int h,BitSet old,BitSet target,BitSet safe,BitSet walk,double[] fert,double density){return new PlanMask(w,h,old,target,safe,walk,fert,density);}
 static List<Candidate> herd(int n,int tile){List<Candidate> l=new ArrayList<>();for(int i=n;i>0;i--)l.add(new Candidate(i,tile));return l;}
 public static void main(String[] args){
  double[] f=new double[64];Arrays.fill(f,1);var all=range(0,32);var walk=range(0,64);
  var m=mask(8,8,all,all,all,walk,f,1);var r=evaluate(m,herd(32,0));eq(r.keep().length,32);eq(r.finalCapacity(),32);
  var partial=range(0,26);r=evaluate(mask(8,8,all,all,partial,walk,f,1),herd(32,0));eq(r.keep().length,32);eq(r.toLivestock().length,0);
  r=evaluate(mask(8,8,all,all,new BitSet(),walk,f,1),herd(32,0));eq(r.keep().length,0);
  double[] aur=new double[39];Arrays.fill(aur,1);
  r=evaluate(mask(39,1,range(0,39),range(0,39),range(0,23),range(0,39),aur,1),herd(38,0));
  eq(r.finalCapacity(),39);eq(r.keep().length,38);
  double[] f2={1,1,0,1,1,1,1};var split=bits(0,1,3,4,5,6);
  r=evaluate(mask(7,1,bits(0,1),split,split,split,f2,1),herd(4,0));eq(r.keep().length,4);eq(r.keep()[0],1);eq(r.keep()[1],2);
  r=evaluate(mask(7,1,bits(0,1),bits(3,4,5,6),bits(3,4,5,6),split,f2,1),herd(2,0));eq(r.keep().length,0);
  var mixed=herd(4,0);mixed.add(new Candidate(99,4));r=evaluate(mask(7,1,bits(0,1,4),split,split,split,f2,1),mixed);eq(r.keep().length,5);eq(r.toLivestock().length,0);if(!Arrays.stream(r.keep()).anyMatch(x->x==99))throw new AssertionError("reachable other component lost");
  rejects(()->evaluate(m,List.of(new Candidate(1,-1))));rejects(()->evaluate(m,List.of(new Candidate(1,64))));rejects(()->evaluate(m,List.of(new Candidate(1,0),new Candidate(1,1))));
  double[] tiny={1,1,1,1,1};r=evaluate(mask(5,1,bits(0,4),range(0,5),bits(0,4),bits(0,4),tiny,0.25),List.of(new Candidate(1,0),new Candidate(2,4)));eq(r.finalCapacity(),2);eq(r.keep().length,2);
  double[] f3={1,1,1,1};r=evaluate(mask(2,2,bits(0),bits(3),bits(3),bits(0,3),f3,1),herd(1,0));eq(r.field().distance(0),-1);eq(r.keep().length,0);
  r=evaluate(mask(2,2,bits(0),bits(3),bits(3),bits(0,1,3),f3,1),herd(1,0));eq(r.field().distance(0),2);eq(r.field().next(0),1);eq(r.keep().length,1);
  // Defensive copies, nonrectangular target & no diagonal cut.
  BitSet target=bits(0,1,3);var small=mask(2,2,bits(2),target,target,range(0,4),f3,0.5);target.clear();f3[0]=0;eq(Capacity.finalCapacity(small),2);
  var r2=evaluate(small,List.of(new Candidate(9,2),new Candidate(10,1),new Candidate(1,2)));eq(r2.keep().length,2);eq(r2.keep()[0],10);eq(r2.keep()[1],1);int[] returned=r2.keep();returned[0]=100;eq(r2.keep()[0],10);
  int w=768,n=w*w;double[] big=new double[n];Arrays.fill(big,1);var bigwalk=range(0,n);var goals=bits(n-1);long t=System.nanoTime();var field=FlowField.build(mask(w,w,bits(0),goals,goals,bigwalk,big,1),goals);eq(field.distance(0),2*(w-1));int at=0;while(field.distance(at)>0){int next=field.next(at);eq(field.distance(next),field.distance(at)-1);at=next;}eq(at,n-1);System.out.println("full grid ms="+(System.nanoTime()-t)/1e6);
  var route=FlowField.route(2,2,bits(0,1,3),bits(3));eq(route.distance(0),2);eq(route.next(0),1);eq(route.distance(2),-1);
  long rt=System.nanoTime();var routeBig=FlowField.route(w,w,bigwalk,goals);eq(routeBig.distance(0),field.distance(0));System.out.println("route-only ms="+(System.nanoTime()-rt)/1e6);
  var pen=range(0,100);var open=(BitSet)pen.clone();
  for(int y=0;y<9;y++)open.clear(5+10*y);
  var routes=new PastureRoutes(10,pen,open::get);
  Random random=new Random(25);
  int[] busy=open.stream().filter(i->i!=9).toArray();
  int[] path=routes.assign(0,busy,random);
  eq(path[path.length-1],9);
  int previous=0;
  for(int i:path){eq(Math.abs(i%10-previous%10)+Math.abs(i/10-previous/10),1);if(!open.get(i))throw new AssertionError("blocked");previous=i;}
  open.clear(95);
  if(routes.assign(0,busy,random)!=null)throw new AssertionError("island reached");
  open.set(95);open.clear(9);
  if(routes.assign(0,busy,random)!=null)throw new AssertionError("occupied or blocked goal");
  System.out.println("PASS policy");
 }
}



