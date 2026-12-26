package pasturedev.live;
import java.util.*;
public final class FlowField {
 private final int width;
 private final int[] dist,component;
 private final int components,visited;
 private FlowField(PlanMask m,int[] dist,int[] component,int components,int visited){this(m.width,dist,component,components,visited);}
 private FlowField(int width,int[] dist,int[] component,int components,int visited){this.width=width;this.dist=dist;this.component=component;this.components=components;this.visited=visited;}
 public static FlowField build(PlanMask m,BitSet goals){
  int[] d=new int[m.size],c=new int[m.size],q=new int[m.size];Arrays.fill(d,-1);Arrays.fill(c,-1);
  int tail=0, head=0;
  for(int t=goals.nextSetBit(0);t>=0;t=goals.nextSetBit(t+1))if(m.traversable(t)){d[t]=0;q[tail++]=t;}
  while(head<tail){int i=q[head++];for(int dir=0;dir<4;dir++){int n=m.neighbor(i,dir);if(m.traversable(n)&&d[n]<0){d[n]=d[i]+1;q[tail++]=n;}}}
  int reached=tail,components=0;
  for(int i=m.nextWalkable(0);i>=0;i=m.nextWalkable(i+1))if(c[i]<0){
   head=0;tail=0;c[i]=components;q[tail++]=i;
   while(head<tail){int t=q[head++];for(int dir=0;dir<4;dir++){int n=m.neighbor(t,dir);if(m.traversable(n)&&c[n]<0){c[n]=components;q[tail++]=n;}}}components++;
  }
  return new FlowField(m,d,c,components,reached);
 }
 /** Distance-only field for dynamic rerouting; no component pass or fertility copy. */
 public static FlowField route(int width,int height,BitSet walk,BitSet goals){
  int size=Math.multiplyExact(width,height);if(width<=0||height<=0||walk.length()>size||goals.length()>size)throw new IllegalArgumentException("dimensions");
  int[] d=new int[size],q=new int[size];Arrays.fill(d,-1);int head=0,tail=0;
  for(int i=goals.nextSetBit(0);i>=0;i=goals.nextSetBit(i+1))if(walk.get(i)){d[i]=0;q[tail++]=i;}
  while(head<tail){int i=q[head++];for(int dir=0;dir<4;dir++){int n=switch(dir){case 0->i%width>0?i-1:-1;case 1->i%width<width-1?i+1:-1;case 2->i>=width?i-width:-1;default->i<size-width?i+width:-1;};if(n>=0&&walk.get(n)&&d[n]<0){d[n]=d[i]+1;q[tail++]=n;}}}
  return new FlowField(width,d,new int[0],0,tail);
 }
 public int distance(int i){return i>=0&&i<dist.length?dist[i]:-1;}
 public int component(int i){return i>=0&&i<component.length?component[i]:-1;}
 public int next(int i){int d=distance(i);if(d<=0)return d==0?i:-1;for(int dir=0;dir<4;dir++){int n=neighbor(i,dir);if(distance(n)==d-1)return n;}throw new IllegalStateException("no descending path");}
 private int neighbor(int i,int dir){return switch(dir){case 0->i%width>0?i-1:-1;case 1->i%width<width-1?i+1:-1;case 2->i>=width?i-width:-1;case 3->i<dist.length-width?i+width:-1;default->-1;};}
 public int components(){return components;}
 public int visited(){return visited;}
}



