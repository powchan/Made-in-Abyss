package dev.deepwell.world;

import dev.deepwell.explore.Catalog;
import net.minecraft.util.math.BlockPos;
import static java.lang.Math.*;
import static net.minecraft.block.Blocks.*;

/** The short path beyond the drying racks has just two steps down. Leave
 * the three existing cups, workshop supplies and all routes to the hut intact. */
public final class RefugeSpring {
    private RefugeSpring(){}
    public static BlockPos vent(Landmark s){return s.point(-11,-5,18);}
    public static BlockPos edge(Landmark s){return s.point(-12,-1,14);}
    public static BlockPos bath(Landmark s){return s.point(-12,-2,15);}
    public static BlockPos deep(Landmark s){return s.point(-11,-4,18);}
    static void build(SiteBuilder b) {
        if(!b.intersects(-18,6,-4,25))return;
        for(int u=max(-18,b.left);u<=min(-4,b.right);u++){
            for(int v=max(11,b.front);v<=min(25,b.back);v++){
                int x=u+11,z=v-18;
                double angle=atan2(x,z);
                double radius=hypot(x*.97,z)+sin(3*angle)*.42+cos(7*angle)*.19;
                if(radius>6.8||u<=-18&&v<18)continue;
                long r=Noise.hash(2456,x,v,u);
                int base=-7-(int)((r>>3)&1);
                if(radius<=4.18&&v>14){
                    int h=radius<=2.55?-5:radius<=3.25?-4:-3;
                    if((u==-12||u==-11)&&v==15)h=-3;
                    b.fill(u,base,v,u,h-1,v,TUFF);
                    b.set(u,h,v,r%4==0?SMOOTH_SANDSTONE:(r&2)==0?CALCITE:PRISMARINE);
                    b.fill(u,h+1,v,u,-2,v,WATER);
                    b.fill(u,-1,v,u,3,v,AIR);
                }else{
                    int top=radius<5?-2:-1;
                    if(radius>=5.5&&x*x+z*z>30&&v>=16)top+=(int)(r&3);
                    b.fill(u,base,v,u,top-1,v,(r&1)==0?ANDESITE:TUFF);
                    b.set(u,top,v,radius<5.4?CALCITE:(r&1)==0?MOSS_BLOCK:MOSSY_COBBLESTONE);
                    if(v>=15&&radius>5.4&&(r&3)==0)b.set(u,top+1,v,AZALEA);
                    else if(v>=15&&radius>5.4&&(r&3)==2)b.set(u,top+1,v,FERN);
                }
            }
        }
        for(int[] pair:new int[][]{{-11,18},{-13,18},{-10,19},{-12,19}}){
            int u=pair[0],v=pair[1];
            b.set(u,-6,v,Catalog.TERRACE);
            b.set(u,-5,v,Catalog.STEAM);
            b.fill(u,-4,v,u,-2,v,WATER);
        }
        // Two shallow entry shelves, room for a companion to stand in the water.
        for(int v=7;v<=14;v++){
            int h=v<9?0:v<12?-1:-2;
            b.fill(-13,h-2,v,-11,h-1,v,DARK_OAK_WOOD);
            b.fill(-13,h,v,-11,h,v,v<12?SPRUCE_PLANKS:CALCITE);
            b.fill(-13,h+1,v,-11,h+4,v,AIR);
            if(v<=11)for(int side:new int[]{-14,-10}){
                b.fill(side,h-2,v,side,h,v,STRIPPED_SPRUCE_WOOD);
                b.set(side,h+1,v,b.rail(true));
                if(v==10){b.set(side,h+1,v,SPRUCE_LOG);b.set(side,h+2,v,b.mat("lamp"));}
            }
        }
        b.fill(-13,-4,15,-11,-3,15,CALCITE);
        b.fill(-13,-2,15,-11,-2,15,WATER);
        b.fill(-13,-1,15,-11,1,15,AIR);
        b.fill(-12,-4,16,-11,-4,16,CALCITE);
        b.fill(-12,-3,16,-11,-2,16,WATER);
        // Irregular outcrop on the far shore and an overhanging bough.
        b.line(-16,-6,23,-14,3,23,1,DARK_OAK_WOOD.getDefaultState());
        b.line(-14,3,23,-10,5,23,1,DARK_OAK_WOOD.getDefaultState());
        b.line(-11,5,23,-8,6,20,0,DARK_OAK_WOOD.getDefaultState());
        var canopy=FLOWERING_AZALEA_LEAVES.getDefaultState().with(net.minecraft.block.LeavesBlock.PERSISTENT,true);
        b.disc(-10,6,22,3,canopy);
        b.disc(-10,7,22,2,canopy);
        b.set(-8,5,21,SHROOMLIGHT);
        b.set(-10,4,22,SPORE_BLOSSOM);
    }
}
