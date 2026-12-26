package pasturedev.live;

public final class Capacity {
 private Capacity(){}
 static int count(double fertility,double density){return (int)Math.min(Integer.MAX_VALUE,Math.ceil(fertility*density));}
 public static int finalCapacity(PlanMask m){
  double sum=0;for(int i=m.nextTarget(0);i>=0;i=m.nextTarget(i+1))sum+=m.fertilityAt(i);
  return count(sum,m.animalsPerTile);
 }
}
