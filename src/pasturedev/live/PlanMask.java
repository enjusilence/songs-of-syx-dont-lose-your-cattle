package pasturedev.live;
import java.util.BitSet;
public final class PlanMask {
 final int width,height,size;
 private final BitSet old,target,safeInterior,traversable;
 private final double[] fertility;
 final double animalsPerTile;
 public PlanMask(int width,int height,BitSet old,BitSet target,BitSet safeInterior,BitSet traversable,double[] fertility,double animalsPerTile){
  if(width<=0||height<=0||(long)width*height>4_194_304L)throw new IllegalArgumentException("dimensions");
  this.width=width;this.height=height;size=width*height;
  if(fertility.length!=size||!Double.isFinite(animalsPerTile)||animalsPerTile<0)throw new IllegalArgumentException("capacity");
  this.old=copy(old);this.target=copy(target);this.safeInterior=copy(safeInterior);this.traversable=copy(traversable);
  this.safeInterior.and(this.target);this.safeInterior.and(this.traversable);
  this.fertility=fertility.clone();this.animalsPerTile=animalsPerTile;
  for(double f:this.fertility)if(!Double.isFinite(f)||f<0)throw new IllegalArgumentException("fertility");
 }
 private BitSet copy(BitSet b){if(b.length()>size)throw new IllegalArgumentException("mask outside bounds");return (BitSet)b.clone();}
 int neighbor(int i,int dir){return switch(dir){case 0->i%width>0?i-1:-1;case 1->i%width<width-1?i+1:-1;case 2->i>=width?i-width:-1;case 3->i<size-width?i+width:-1;default->-1;};}
 int nextSafe(int from){return safeInterior.nextSetBit(from);} int nextTarget(int from){return target.nextSetBit(from);} int nextWalkable(int from){return traversable.nextSetBit(from);} double fertilityAt(int i){return fertility[i];}
 public int width(){return width;}public int height(){return height;}
 public boolean safe(int i){return i>=0&&i<size&&safeInterior.get(i);}
 public boolean traversable(int i){return i>=0&&i<size&&traversable.get(i);}
 public BitSet target(){return (BitSet)target.clone();}
 public BitSet old(){return (BitSet)old.clone();}
 public BitSet safeInterior(){return (BitSet)safeInterior.clone();}
}

