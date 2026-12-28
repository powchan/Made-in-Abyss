package dev.deepwell.world;

import dev.deepwell.explore.Catalog;
import net.minecraft.block.Block;
import static java.lang.Math.*;
import static net.minecraft.block.Blocks.*;

/** The hot spring occupies an exposed cut through the growing city. Some
 * walls face the cliff, others the floor. The path runs below the old roofs.
 * All forms are clipped per chunk. No decoration needs a block entity. */
final class SpringRuins {
    private SpringRuins(){}
    private static final int FLOOR=-225;
    private static final int[] PIERS={51,60,66,72};

    static void build(SiteBuilder b,long seed){
        if(!b.intersects(38,-24,86,25))return;
        // Partly buried stone houses. The rim eats away at different heights.
        flute(b,seed,49,13,4,15,-1);
        flute(b,seed,60,17,5,19,1);
        flute(b,seed,70,14,4,12,1);
        flute(b,seed,75,8,3,17,-1);
        flute(b,seed,79,-6,4,13,1);
        flute(b,seed,71,-20,3,18,-1);
        flute(b,seed,45,-14,4,12,1);
        if(!b.intersects(49,1,75,13))return;
        for(int u=max(b.left,50);u<=min(b.right,73);u++){
            for(int v=max(b.front,2);v<=min(b.back,12);v++){
                double wave=Noise.n(seed+851,u*.23,v*.19);
                double slim=hypot((u-61.4)*.42,v-7.8)+wave*.85;
                long p=Noise.hash(seed+938,u,6,v);
                if(v>=4&&v<=11&&slim<6.5){
                    // The old tessellated floor follows the waterline.
                    double ring=hypot((u-58)*.69,v-7.6);
                    Block floor=abs(ring-2.9)<.46?CUT_RED_SANDSTONE:
                            abs(ring-4.2)<.55?CUT_SANDSTONE:wave<-.37?TERRACOTTA:
                            (p&15)==2?b.mat("lamp").getBlock():SMOOTH_SANDSTONE;
                    b.fill(u,FLOOR-4,v,u,FLOOR-1,v,RED_SANDSTONE);
                    b.set(u,FLOOR,v,floor);
                    b.fill(u,FLOOR+1,v,u,FLOOR+5,v,AIR);
                }
                boolean shelter=v>=5&&v<=10&&u>=52&&u<=70;
                if(!shelter&&slim>5.52+.48*sin(u*.85))continue;
                int gap=100;
                for(int rib:PIERS)gap=min(gap,abs(u-rib));
                int h=6+min(gap,3)+(v>7?1:0);
                int stone=FLOOR+h;
                // The arches grow out of a fluted shoulder, exposing dark
                // bands and a pale calcium lip where the roof has flaked off.
                int top=FLOOR+11+(int)floor(1.35*wave+.56*cos(u*.52+v*.36));
                top=max(top,stone+1);
                b.fill(u,stone,v,u,top,v,v<=4?CUT_RED_SANDSTONE:RED_SANDSTONE);
                b.set(u,stone,v,v==4||v==10?CUT_SANDSTONE:v==6&&gap==0?SHROOMLIGHT:MUD_BRICKS);
                b.set(u,top,v,slim>4.5&&wave>.12?CALCITE:Catalog.TERRACE);
                if(v<=4||v==11){
                    if((p&3)!=0)b.set(u,top-1,v,WAXED_EXPOSED_CUT_COPPER);
                    if(slim>4.2&&wave>.21)b.set(u,stone-1,v,DRIPSTONE_BLOCK);
                }
            }
        }
        for(int rib:PIERS){
            for(int v:new int[]{5,10}){
                int side=v==5?-1:1;
                b.fill(rib,FLOOR-2,v,rib,FLOOR+7,v,RED_SANDSTONE);
                b.fill(rib,FLOOR+1,v+side,rib,FLOOR+5,v+side,CUT_RED_SANDSTONE);
                b.fill(rib,FLOOR+1,v-1,rib,FLOOR+1,v+1,CHISELED_SANDSTONE);
                b.fill(rib,FLOOR+2,v+side,rib,FLOOR+4,v+side,MUD_BRICKS);
                b.set(rib,FLOOR+3,v+side,DARK_PRISMARINE);
                b.fill(rib-1,FLOOR+5,v,rib+1,FLOOR+5,v,CUT_SANDSTONE);
                b.fill(rib-1,FLOOR+6,v,rib+1,FLOOR+6,v,RED_SANDSTONE);
                b.set(rib,FLOOR+5,v+side,OCHRE_FROGLIGHT);
                b.set(rib,FLOOR+6,v+side,CHISELED_RED_SANDSTONE);
                for(int d:new int[]{-1,1}){
                    b.set(rib+d,FLOOR+7,v,RED_SANDSTONE);
                    b.set(rib+d*2,FLOOR+7,v,CUT_SANDSTONE);
                }
            }
        }
        for(int x:new int[]{54,55,63,70}){
            b.fill(x,FLOOR+1,11,x,FLOOR+2,11,CUT_RED_SANDSTONE);
            b.set(x,FLOOR+3,11,SMOOTH_SANDSTONE);
        }
        b.fill(55,-226,3,59,-225,4,SMOOTH_SANDSTONE);
        b.fill(55,-224,3,59,-222,4,AIR);
        b.set(52,-224,8,Catalog.CASE);
        b.set(56,-224,10,Catalog.STONE_LIGHT);
    }

    private static void flute(SiteBuilder b,long seed,int x,int z,int r,int height,int slope){
        if(!b.intersects(x-r-3,z-r-1,x+r+3,z+r+1))return;
        for(int u=max(x-r-3,b.left);u<=min(x+r+3,b.right);u++){
            for(int v=max(z-r-1,b.front);v<=min(z+r+1,b.back);v++){
                double stone=Noise.n(seed+8481,u*.23,v*.23);
                int broken=height+(int)floor(2.4*stone+.4*(v-z));
                for(int h=-3;h<=broken;h++){
                    int across=u-x-slope*max(0,h-3)/7,along=v-z;
                    double reach=r+(h<=1?.74:h==6||h==11?.67:0)+stone*.33;
                    double d=hypot(across,along);
                    if(d>reach)continue;
                    int y=FLOOR+h;
                    int course=Math.floorMod(h-1,5);
                    boolean slit=(abs(across)==1||along==0)&&course>=2&&course<=3;
                    Block wall;
                    if(h<1)wall=RED_SANDSTONE;
                    else if(d<r-1.2)wall=AIR;
                    else if(h==broken)wall=stone<0?Catalog.TERRACE:CALCITE;
                    else if(slit&&d<=r)wall=course==3&&along<=0?SHROOMLIGHT:TINTED_GLASS;
                    else if(course==0)wall=h==6?WAXED_WEATHERED_CUT_COPPER:CUT_SANDSTONE;
                    else if(course==1)wall=CHISELED_RED_SANDSTONE;
                    else wall=stone<0?TERRACOTTA:CUT_RED_SANDSTONE;
                    b.set(u,y,v,wall);
                }
            }
        }
    }
}
