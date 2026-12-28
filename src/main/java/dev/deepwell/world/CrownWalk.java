package dev.deepwell.world;

import dev.deepwell.explore.Catalog;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import static java.lang.Math.*;

/**
 * The roof of the ruined city juts out beneath the last dive. The temple and
 * the settlement face independent directions in old saves. Fit the upper
 * cornice to both, keeping the shaft, the upper spring and the village intact.
 * All coordinates use the VI terrain frame. Heights are floors, not feet.
 */
public final class CrownWalk {
    private CrownWalk(){}
    public record Step(int u,int y,int v){}
    private static final int[][] DIRECTIONS={{1,0},{0,1},{-1,0},{0,-1}};
    private static final List<List<Step>> CORNICES=java.util.stream.IntStream.range(0,4)
            .mapToObj(CrownWalk::trace).toList();

    public static List<Step> upper(Landmark sea,Landmark city){
        int u=sea.dx()*city.dz()-sea.dz()*city.dx();
        int v=sea.dx()*city.dx()+sea.dz()*city.dz();
        return CORNICES.get(u==1?0:v==1?1:u==-1?2:3);
    }
    public static List<Step> lower(int villageFloor){
        var path=new ArrayList<Step>();
        path.add(new Step(57,-225,-4));
        go(path,56,-225,1);
        go(path,51,-225,3);
        go(path,45,-226,8);
        go(path,33,-229,9);
        go(path,25,-231,15);
        go(path,14,-237,18);
        go(path,9,-237,15);
        go(path,0,villageFloor,16);
        return List.copyOf(path);
    }
    private static List<Step> trace(int index){
        int u=DIRECTIONS[index][0],v=DIRECTIONS[index][1];
        var path=new ArrayList<Step>();
        path.add(new Step(49*u,-197,49*v));
        go(path,44*u,-197,44*v);
        go(path,32*u,-204,32*v);
        go(path,26*u,-205,26*v);
        if(u<0){
            go(path,-22,-206,-10);
            go(path,-14,-207,-21);
            go(path,-2,-209,-25);
            go(path,14,-210,-23);
            go(path,24,-211,-18);
        }else if(v<0){
            go(path,11,-208,-24);
            go(path,21,-211,-19);
        }else if(v>0){
            go(path,13,-206,23);
            go(path,22,-207,15);
            go(path,27,-209,2);
            go(path,26,-211,-8);
        }else go(path,26,-210,-11);
        go(path,30,-213,-17);
        go(path,39,-216,-22);
        go(path,46,-218,-21);
        go(path,53,-221,-15);
        go(path,57,-225,-7);
        go(path,57,-225,-4);
        return List.copyOf(path);
    }
    private static void go(List<Step> path,int x,int y,int z) {
        Step a=path.get(path.size()-1);
        int n=max(abs(x-a.u),abs(z-a.v));
        if(y>a.y||a.y-y>n)throw new IllegalStateException("Climb in the capital at "+x+" "+z);
        for(int i=1;i<=n;i++){
            double t=(double)i/n;
            path.add(new Step(a.u+(int)round((x-a.u)*t),a.y+(int)round((y-a.y)*t),a.v+(int)round((z-a.v)*t)));
        }
    }

    // From the V/VI crossing to the spring the path can enter on any
    // of four axes. Include the opening and the walk back towards the
    // village, not just the two terraces flanking the central well.
    // The lowest village floor is -245. The footings descend six more
    // blocks and a brushable patch needs two unobstructed blocks above it.
    static boolean reserved(int u,int v,int y){
        return y>=-253 && abs(u)<=56 && abs(v)<=56;
    }

    static void build(SiteBuilder b,Landmark sea,Landmark city,int villageFloor,long seed){
        if(!b.intersects(-56,-56,62,56))return;
        var top=upper(sea,city);
        Step axis=top.get(0);
        int du=axis.u/49,dv=axis.v/49;
        if(!b.intersects(-34,-34,61,36)
                &&!b.intersects(41*du-15,41*dv-15,41*du+15,41*dv+15))return;
        // Broad breach in the cliff, looking into open air. Never carve
        // the chamber that contains the submerged glass well above us.
        b.grotto(30*du,-204,30*dv,16,12,16,5,seed+4434);
        b.grotto(17*du,-210,17*dv,15,17,15,4,seed+4421);
        for(int side:new int[]{1,-1}){
            arch(b,du,dv,side,37,5,side>0?9:6);
            arch(b,du,dv,side,28,9,side>0?6:12);
            arch(b,du,dv,side,20,13,side>0?12:8);
        }
        surface(b,top,du,dv,seed,false);
        if(b.intersects(-6,-10,63,24))surface(b,lower(villageFloor),0,0,seed+331,true);
    }

    // The mineral ribs grow out of old brickwork. Several have collapsed,
    // leaving hollow, uneven tips with the bright stone still exposed.
    private static void arch(SiteBuilder b,int du,int dv,int side,int at,int offset,int height){
        int x=du*at+dv*side*offset,z=dv*at-du*side*offset;
        if(!b.intersects(x-6,z-6,x+6,z+6))return;
        int y=at==37?-202:-208;
        for(int h=-6;h<=height;h++){
            int lean=h<=2?0:(int)round(3.2*pow((double)(h-2)/(height-2),2));
            int u=x-lean*side*dv,v=z+lean*side*du;
            if(h==height)b.set(u,y+h,v,b.mat("lamp"));
            else {
                b.fill(u-1,y+h,v-1,u+1,y+h,v+1,h<0?Blocks.RED_SANDSTONE:
                        h%4==0?Blocks.WAXED_WEATHERED_CUT_COPPER:Blocks.CUT_RED_SANDSTONE);
                b.set(u-side*dv,y+h,v+side*du,h%4==0?Blocks.SHROOMLIGHT:Blocks.CALCITE);
                b.set(u-du,y+h,v-dv,h>0&&h%5==1?Blocks.TINTED_GLASS:Blocks.SMOOTH_SANDSTONE);
                if(h>0)b.set(u,y+h,v,Blocks.AIR);
            }
        }
    }
    // Extrude each column only once. The closest point is computed from
    // the whole curve, even at a section seam. The narrow inner strip stays
    // clear while broken shoulders, columns and eroded stone vary by seed.
    private static void surface(SiteBuilder b,List<Step> path,int du,int dv,long seed,boolean low){
        int[] distance=new int[256];
        java.util.Arrays.fill(distance,37);
        int[] nearest=new int[256];
        boolean touched=false;
        for(int n=0;n<path.size();n++){
            var a=path.get(n);
            if(!b.intersects(a.u-6,a.v-6,a.u+6,a.v+6))continue;
            for(int u=max(a.u-6,b.left);u<=min(a.u+6,b.right);u++)
                for(int v=max(a.v-6,b.front);v<=min(a.v+6,b.back);v++){
                    int d=(a.u-u)*(a.u-u)+(a.v-v)*(a.v-v);
                    int k=(u-b.left)*16+(v-b.front);
                    if(d<distance[k]){touched=true;nearest[k]=n;distance[k]=d;}
                }
        }
        if(!touched)return;
        for(int k=0;k<256;k++){
            if(distance[k]>36)continue;
            int u=b.left+k/16,v=b.front+k%16;
            int forward=u*du+v*dv;
            if(!low && forward>49 && nearest[k]<12 || low && (v>20 || v>16&&u<5))continue;
            int n=nearest[k];
            var a=path.get(n);
            int y=a.y;
            boolean merge=u>=48&&y<=-223;
            if(merge && (distance[k]>2 || v>=4 && u>=51))continue;
            if(merge && (1.69*(u-49)*(u-49)+(v+1)*(v+1)<16))continue;
            if(low&&u<6&&distance[k]>4)continue;
            long h=Noise.hash(seed,u,5,v);
            double edge=3.55+Noise.n(seed+700,u*.29,v*.23)*1.6+.63*sin(n*.42);
            int across=abs(u*dv-v*du);
            if(!low && forward>42 && n<12)edge=2.65;
            double d=sqrt(distance[k]);
            if(d>edge && d>1.8)continue;
            int head=merge?3:max(4,(int)(7-d));
            int depth=merge?1:(int)min(6,max(1,edge-d+1));
            int base=y-depth;
            b.fill(u,base,v,u,y-1,v,(h&7)<3?Blocks.TERRACOTTA:Blocks.RED_SANDSTONE);
            b.fill(u,y+1,v,u,min(-193,y+head),v,Blocks.AIR);
            Block top=merge?Catalog.TERRACE:(h&3)==1?Blocks.ORANGE_TERRACOTTA:Blocks.CUT_RED_SANDSTONE;
            if(d<1)top=n%9==2?Blocks.SHROOMLIGHT:(h&7)==0?Blocks.CUT_COPPER:Blocks.SMOOTH_SANDSTONE;
            if(d>2 && !merge){
                if((h&7)==0)b.fill(u,y+1,v,u,y+1+(int)(h>>>12&1),v,Blocks.CALCITE);
                if((h&15)==3)b.set(u,y+1,v,Blocks.WAXED_OXIDIZED_COPPER);
                if((h&7)==1)top=Blocks.YELLOW_TERRACOTTA;
            }
            b.set(u,y,v,top);
            if(!low && forward>=40 && n<15 && across==2 && forward%4==0)
                b.set(u,y+1,v,b.mat("lamp"));
        }
    }
}
