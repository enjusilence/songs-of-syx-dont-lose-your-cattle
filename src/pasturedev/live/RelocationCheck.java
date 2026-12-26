package pasturedev.live;
import java.util.*;
public final class RelocationCheck {
 private RelocationCheck(){}
 public record Candidate(int id,int tile){}
 public record Result(int finalCapacity,int[] keep,int[] toLivestock,FlowField field){
  public Result{keep=keep.clone();toLivestock=toLivestock.clone();}
  @Override public int[] keep(){return keep.clone();}
  @Override public int[] toLivestock(){return toLivestock.clone();}
 }
 public static Result evaluate(PlanMask m,List<Candidate> members){
  List<Candidate> sorted=new ArrayList<>(members);Set<Integer> ids=new HashSet<>();
  for(Candidate c:sorted)if(c.id()<0||c.tile()<0||c.tile()>=m.size||!ids.add(c.id()))throw new IllegalArgumentException("invalid or duplicate candidate");
  FlowField field=FlowField.build(m,m.safeInterior());int max=Capacity.finalCapacity(m);
  sorted.sort(Comparator.comparing((Candidate c)->!m.safe(c.tile())).thenComparingInt(c->field.distance(c.tile())<0?Integer.MAX_VALUE:field.distance(c.tile())).thenComparingInt(Candidate::id));
  int[] keep=new int[sorted.size()],lost=new int[sorted.size()];int k=0,l=0;
  for(Candidate a:sorted){
   if(k<max&&field.distance(a.tile())>=0){keep[k++]=a.id();}else lost[l++]=a.id();
  }
  return new Result(max,Arrays.copyOf(keep,k),Arrays.copyOf(lost,l),field);
 }
}



