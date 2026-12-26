package pasturedev.live;

import java.util.*;
import java.util.function.IntPredicate;

/** One reusable search workspace per enclosure. All indices on paths are world tiles. */
final class PastureRoutes {
 private final int width;
 private final int[] tiles,queue,parent;
 private final IntPredicate open;

 PastureRoutes(int width,BitSet area,IntPredicate open){
  this.width=width;
  this.open=open;
  tiles=area.stream().toArray();
  queue=new int[tiles.length];
  parent=new int[tiles.length];
 }

 private int distance2(int a,int b){
  int dx=a%width-b%width,dy=a/width-b/width;
  return dx*dx+dy*dy;
 }

 // Choose among up to eight distinct free cells. Never modify the game's RNG.
 private int choose(int start,int[] occupied,Random rng,int[] pool,int size,boolean indexed){
  int best=-1,score=-1,accepted=0;
  for(int n=0;n<size && accepted<8;n++){
   int k=n+rng.nextInt(size-n);
   int cell=pool[k];pool[k]=pool[n];pool[n]=cell;
   int t=indexed?tiles[cell]:cell;
   if(t==start||!open.test(t))continue;
   int nearest=distance2(start,t);
   for(int other:occupied)nearest=Math.min(nearest,distance2(t,other));
   if(nearest==0)continue;
   accepted++;
   if(nearest>score){best=t;score=nearest;}
  }
  return best;
 }

 int[] assign(int start,int[] occupied,Random rng){
  if(!open.test(start))return null;
  System.arraycopy(tiles,0,queue,0,tiles.length);
  int goal=choose(start,occupied,rng,queue,tiles.length,false);
  if(goal<0)return null;
  int[] path=direct(start,goal);
  if(path!=null)return path;
  // Only flood the connected part of this pasture if the direct route is blocked.
  Arrays.fill(parent,-1);
  int root=Arrays.binarySearch(tiles,start);
  if(root<0)return null;
  queue[0]=root;parent[root]=root;
  int count=1;
  for(int q=0;q<count;q++){
   int idx=queue[q],t=tiles[idx];
   for(int d=0;d<4;d++){
    int next=switch(d){case 0->t-1;case 1->t+1;case 2->t-width;default->t+width;};
    if(d<2&&next/width!=t/width)continue;
    int j=Arrays.binarySearch(tiles,next);
    if(j<0||parent[j]>=0||!open.test(next))continue;
    parent[j]=idx;queue[count++]=j;
   }
  }
  int dest=Arrays.binarySearch(tiles,goal);
  if(parent[dest]<0){
   goal=choose(start,occupied,rng,queue,count,true);
   if(goal<0)return null;
   dest=Arrays.binarySearch(tiles,goal);
  }
  int len=0;
  for(int j=dest;j!=root;j=parent[j])len++;
  path=new int[len];
  for(int j=dest;j!=root;j=parent[j])path[--len]=tiles[j];
  return path;
 }

 // Follow the line as cardinal steps. This also keeps wide bodies from cutting corners.
 private int[] direct(int start,int end){
  int dx=end%width-start%width,dy=end/width-start/width;
  int ax=Math.abs(dx),ay=Math.abs(dy),t=start,x=0,y=0;
  int[] route=new int[ax+ay];
  for(int i=0;i<route.length;i++){
   if((2*x+1)*ay<(2*y+1)*ax){t+=Integer.signum(dx);x++;}
   else{t+=Integer.signum(dy)*width;y++;}
   if(!open.test(t))return null;
   route[i]=t;
  }
  return route;
 }
}
