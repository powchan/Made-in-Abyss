package dev.deepwell.world;

import dev.deepwell.explore.Catalog;
import net.minecraft.block.LeavesBlock;
import net.minecraft.util.math.BlockPos;

import static java.lang.Math.*;
import static net.minecraft.block.Blocks.*;

/** Two branches within the original Orth footprint. The steps meet the
 * existing petrified trunk. The rock shelf overlooks the shaft from below
 * the rope platform. There is no second exit or repeated well. */
public final class StoneSteps {
    private StoneSteps(){}
    public static int path(int v){return 253-min(6,max(0,v+71));}
    public static int turn(int u){return 247-min(3,max(0,-u-37));}
    public static int arkStair(int v){return 230-min(6,max(0,v+52));}
    public static int bankStair(int u){return 224-min(10,max(0,u-6));}
    public static BlockPos tidePool(Landmark f){return f.point(19,211,-41);}
    public static BlockPos west(Landmark f){return f.point(-43,244,-60);}
    public static BlockPos ark(Landmark f){return f.point(0,225,-44);}

    static void build(SiteBuilder b,long seed) {
        if(b.intersects(-52,-81,-9,-55))west(b,seed);
        if(b.intersects(-8,-54,24,-39))prow(b,seed);
    }
    private static void floor(SiteBuilder b,long seed,int u,int h,int v,int clear){
        var r=Noise.hash(seed,u,0,v);
        b.fill(u,h-4,v,u,h-1,v,(r&3)==0?ANDESITE:TUFF);
        b.set(u,h,v,(r&15)==0?MOSSY_STONE_BRICKS:(r&3)==0?STONE_BRICKS:POLISHED_ANDESITE);
        b.fill(u,h+1,v,u,h+clear,v,AIR);
    }
    private static void lamp(SiteBuilder b,int u,int y,int v){
        b.set(u,y+1,v,SMOOTH_STONE);
        b.set(u,y+2,v,Catalog.LAMP);
        b.set(u,y+3,v,WEATHERED_CUT_COPPER_SLAB);
    }

    private static void west(SiteBuilder b,long seed){
        // The bottom street doubles back above the stone steps. A line
        // of cut copper leads from the existing innermost promenade.
        for(int u=max(-36,b.left);u<=min(-9,b.right);u++){
            int v=Orth.lip(u)-2;
            b.set(u,253,v,WEATHERED_CUT_COPPER);
            if(u< -9&&v!=Orth.lip(u+1)-2)b.set(u,253,v-1,WEATHERED_CUT_COPPER);
        }
        for(int v=-73;v<=-63;v++){
            int h=path(v);
            for(int u=-38;u<=-34;u++){
                floor(b,seed,u,h,v,8);
                if(u==-34&&v>=-71 || u==-38&&v<-65){
                    b.set(u,h+1,v,STONE_BRICK_WALL);
                    if(v==-71||v==-66)lamp(b,u,h,v);
                }
            }
            b.set(-36,h,v,((v&1)==0?ANDESITE:WEATHERED_CUT_COPPER));
        }
        for(int u=-48;u<=-36;u++){
            int h=turn(u);
            for(int v=-65;v<=-62;v++){
                floor(b,seed,u,h,v,11);
                if(v==-65&&u<=-38)b.set(u,h+1,v,STONE_BRICK_WALL);
                if(v==-62&&u>=-39)b.set(u,h+1,v,MOSSY_STONE_BRICK_WALL);
            }
        }
        // Park-side spring and a low seat. No scheduled flowing water.
        for(int u=-49;u<=-39;u++)for(int v=-62;v<=-57;v++){
            floor(b,seed,u,244,v,10);
            if(u<=-47||v==-57&&u<=-43){
                b.set(u,244,v,MOSS_BLOCK);
                if((u+v)%4==0)b.set(u,245,v,FLOWERING_AZALEA);
            }
        }
        b.fill(-47,242,-62,-42,244,-57,STONE_BRICKS);
        b.fill(-46,244,-61,-43,244,-58,WATER);
        b.set(-44,243,-59,SEA_LANTERN);
        for(int u=-46;u<=-43;u++)b.set(u,244,-57,CUT_COPPER);
        b.fill(-38,243,-61,-37,244,-57,STONE_BRICKS);
        b.fill(-38,245,-61,-38,245,-58,SPRUCE_SLAB);
        b.fill(-37,245,-61,-37,245,-58,STRIPPED_SPRUCE_WOOD);
        b.fill(-38,246,-61,-37,252,-58,AIR);
        lamp(b,-38,244,-57);
        lamp(b,-47,244,-62);
        b.fill(-49,244,-60,-49,251,-60,STRIPPED_OAK_LOG);
        var leaves=FLOWERING_AZALEA_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT,true);
        for(int y=249;y<=253;y++)b.disc(-49,y,-60,3-abs(y-251),leaves);
        // Open the rear of the trunk without moving the two dig sites.
        b.fill(-42,242,-56,-40,244,-55,Catalog.FOSSIL);
        b.fill(-42,245,-56,-40,248,-55,AIR);
    }

    private static void prow(SiteBuilder b,long seed){
        // Broken chalk ribs taper around a solid stone projection.
        for(int u=max(-8,b.left);u<=min(9,b.right);u++)
            for(int v=max(-50,b.front);v<=min(-39,b.back);v++){
                int n=v+44;
                double tip=max(0,n);
                double r=hypot((u-1)*.116,n<0?n*.19:tip*.156);
                if(r>1.07+.1*Noise.n(seed,u*.31,v*.32))continue;
                long roll=Noise.hash(seed+435,u,1,v);
                int bottom=212+(int)Math.floor(9*r)+(int)(roll&1);
                int h=224;
                if(v>=-42&&abs(u)<4)h+=v+42;
                else if(r>.84&&(roll&1)==1)h++;
                b.fill(u,bottom,v,u,h-1,v,(roll&3)==1?ANDESITE:TUFF);
                for(int y=bottom+1;y<h;y++){
                    int rib=abs(u-1)+y/3-n;
                    if(rib%6==0||y==h-1)b.set(u,y,v,r>.52?CALCITE:DIORITE);
                }
                b.set(u,h,v,(roll&3)==0?CALCITE:(roll&7)==1?ROOTED_DIRT:MOSS_BLOCK);
                b.fill(u,h+1,v,u,238,v,AIR);
                if((roll&3)==3&&r>.6)b.set(u,h+1,v,FERN);
            }
        for(int v=-53;v<=-44;v++){
            int h=arkStair(v);
            for(int u=-7;u<=-5;u++)floor(b,seed,u,h,v,6);
            b.set(-7,h+1,v,b.rail(true));
        }
        b.set(-6,230,-52,STRIPPED_SPRUCE_WOOD);
        b.fill(-7,231,-52,-5,234,-52,AIR);
        b.set(-7,231,-52,b.rail(true));
        lamp(b,-7,230,-52);
        lamp(b,-7,224,-44);
        for(int u=-6;u<=18;u++){
            int h=bankStair(u);
            for(int v=-45;v<=-43;v++){
                floor(b,seed,u,h,v,5);
                if(u<7)b.set(u,h,v,(u+v)%3==0?CALCITE:MOSS_BLOCK);
                if(u>6&&u<16&&v==-43)b.set(u,h+1,v,b.rail(false));
            }
        }
        for(int v=-43;v<=-39;v++){
            int h=224+max(0,v+42);
            b.fill(-1,h,v,1,h,v,CALCITE);
            b.fill(-1,h+1,v,1,h+7,v,AIR);
        }
        for(int side:new int[]{-1,1}){
            // A continuous succession of stone fins, anchored into the
            // shelf even where erosion has cut into the sides.
            for(int k=0;k<5;k++){
                int v=-43+k;
                int u=(6-k)*side;
                int cap=225+k+(k>=3?1:0);
                b.fill(u,221,v,u,cap-2,v,TUFF);
                b.fill(u,cap-1,v,u,cap,v,CALCITE);
                if(k<4){
                    b.fill(u-side,222,v,u-side,cap-2,v,DIORITE);
                    b.set(u-side,cap-1,v,k%2==0?MOSS_BLOCK:CALCITE);
                }
                if(k==1||k==3)b.set(u-side,cap,v,FERN);
                if(k<4){
                    b.fill(u,222,v+1,u,cap-1,v+1,ANDESITE);
                    b.set(u,cap,v+1,CALCITE);
                }
            }
        }
        // The lower bank is about 820 m on the layer scale. Its water
        // cannot spill over the edge as neighbouring chunks arrive.
        for(int u=15;u<=24;u++)for(int v=-43;v<=-39;v++){
            if(u==15&&v==-43)continue;
            long rock=Noise.hash(seed+515,u,0,v);
            double radius=hypot((u-19.5)*.23,(v+41)*.49);
            int rockTop=214;
            if(v!=-43&&radius>1&&v>=-41)rockTop+=1+(int)(rock&1);
            b.fill(u,207+abs(19-u)/2,v,u,rockTop-1,v,(rock&2)==0?ANDESITE:TUFF);
            b.set(u,rockTop,v,(rock&3)==0?MOSSY_COBBLESTONE:MOSS_BLOCK);
            b.fill(u,rockTop+1,v,u,220,v,AIR);
            if(radius<=1 || v==-43&&u>=18&&u<=20){
                int bed=v==-41||radius<.78?211:212;
                b.set(u,bed,v,(rock&3)==0?GRAVEL:CLAY);
                b.fill(u,bed+1,v,u,214,v,WATER);
            }else if(v>=-41){
                if((rock&1)==1)b.set(u,rockTop+1,v,FERN);
                else if((rock&7)==0)b.set(u,rockTop+1,v,AZALEA);
            }
        }
        for(int u=18;u<=24;u++)for(int v=-45;v<=-44;v++)floor(b,seed,u,214,v,5);
        for(int u:new int[]{15,24}){
            b.fill(u,213,-40,u,216,-40,ANDESITE);
            b.set(u,217,-40,MOSS_BLOCK);
            b.set(u,218,-40,FLOWERING_AZALEA);
        }
        b.set(19,211,-41,SEA_LANTERN);
        b.set(17,215,-40,LILY_PAD);
        b.set(22,215,-42,LILY_PAD);
        b.set(21,215,-40,LILY_PAD);
        b.set(20,214,-45,MOSS_BLOCK);
        b.set(20,215,-45,Catalog.SAINONA.getDefaultState().with(dev.deepwell.explore.CavePlant.RIPE,true));
        b.set(22,214,-45,MOSS_BLOCK);
        b.set(22,215,-45,Catalog.FLOWER.getDefaultState().with(dev.deepwell.explore.CavePlant.RIPE,true));
    }
}
