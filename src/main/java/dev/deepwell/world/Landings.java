package dev.deepwell.world;

import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.VibrationLamp;
import static java.lang.Math.*;
import static net.minecraft.block.Blocks.*;

/** Local landings. The map's approach point never changes between saves.
 * Each lip meets the existing route to its site at v=-31, headroom intact.
 */
final class Landings {
    private Landings(){}
    static void build(SiteBuilder b,Stratum layer,long seed) {
        b.fill(-3,1,-43,3,5,-32,AIR);
        switch(layer){
            case RIM -> shelf(b,seed);
            case FOREST -> crossing(b);
            case FAULT -> spar(b,seed);
            case GOBLETS -> leaf(b);
            case SEA -> ice(b,seed);
            case CITY -> throat(b);
            case VORTEX -> rib(b);
        }
    }
    private static void shelf(SiteBuilder b,long seed){
        var rock=TUFF.getDefaultState();
        for(int v=-43;v<=-25;v++)for(int x=-7;x<=7;x++){
            int curve=(int)round(1.45*sin((v+43)*.36));
            double edge=(v+43)*.18+3+Noise.n(seed+839,x*.41,v*.28);
            if(abs(x-curve)>edge && abs(x)>1)continue;
            int depth=1+(int)(.28*(v+43)+max(0,edge-abs(x-curve)));
            b.fill(x,-depth,v,x,-2,v,rock);
            b.set(x,-1,v,ROOTED_DIRT);
            long n=Noise.hash(seed+836,x,1,v);
            boolean path=abs(x-curve)<=1&&v< -28 || (abs(x)<=1&&v>=-28);
            b.set(x,0,v,path?((n&3)==0?Catalog.PRAYER:COARSE_DIRT):MOSS_BLOCK);
            if(abs(x)<=1||path)continue;
            if((n&3)==0)b.set(x,1,v,(n&4)==0?FERN:MOSS_CARPET);
            if((n&31)==1)b.set(x,1,v,AZALEA);
            if(abs(x-curve)+1>edge&&(n&7)==3)b.set(x,-depth-1,v,HANGING_ROOTS);
        }
        b.fill(-3,0,-32,-3,2,-32,Catalog.PRAYER);
        b.set(-3,3,-32,Catalog.STONE_LIGHT.getDefaultState().with(VibrationLamp.ON,true));
        b.set(3,0,-39,Catalog.PRAYER);
    }

    private static void crossing(SiteBuilder b){
        // Cable sag, a few replacement boards and a torn strip of cloth
        // visible through the leaves from below the bridge.
        b.fill(-3,-5,-43,3,6,-21,AIR);
        for(int v=-43;v<=-21;v++){
            int t=v+32;
            int height=2+(int)round(3.15*t*t/121);
            for(int u=-1;u<=1;u++)
                b.set(u,0,v,(v+u)%7==0?OAK_PLANKS:(v%4==0?STRIPPED_SPRUCE_WOOD:SPRUCE_PLANKS));
            for(int s:new int[]{-1,1}){
                b.set(2*s,0,v,DARK_OAK_WOOD);
                b.set(2*s,1,v,b.rail(true));
                b.set(3*s,height,v,STRIPPED_DARK_OAK_WOOD);
                if(t%3==0){
                    b.fill(3*s,0,v,3*s,height-1,v,CHAIN);
                    b.fill(min(0,3*s),-1,v,max(0,3*s),-1,v,DARK_OAK_WOOD);
                }
            }
        }
        for(int v:new int[]{-42,-22}){
            for(int s:new int[]{-1,1}){
                b.fill(3*s,-4,v,3*s,6,v,SPRUCE_LOG);
                b.line(3*s,-3,v,0,-1,v,0,SPRUCE_WOOD.getDefaultState());
                b.set(3*s,7,v,WEATHERED_COPPER);
                b.set(2*s,2,v,DARK_OAK_LOG);
                b.set(2*s,3,v,Catalog.STONE_LIGHT.getDefaultState().with(VibrationLamp.ON,true));
            }
            b.fill(-4,6,v,4,6,v,DARK_OAK_WOOD);
            b.fill(4,3,v,4,5,v,RED_WOOL);
            b.set(4,4,v+1,RED_WOOL);
            b.set(-4,5,v,WEATHERED_COPPER);
        }
        b.fill(-3,0,-43,-3,3,-43,SPRUCE_LOG);
        b.fill(3,0,-43,3,3,-43,SPRUCE_LOG);
    }

    private static void spar(SiteBuilder b,long seed){
        for(int v=-43;v<=-12;v++){
            long bits=Noise.hash(seed+815,0,3,v);
            b.fill(-1,0,v,1,0,v,v%6==0?STRIPPED_DARK_OAK_WOOD:SPRUCE_PLANKS);
            b.set(0,-1,v,DARK_OAK_WOOD);
            for(int s:new int[]{-1,1}){
                if((bits&(s==1?3:12))!=0)b.set(2*s,0,v,SPRUCE_SLAB);
                else b.set(2*s,0,v,AIR);
                if(v%6==0){
                    b.set(s*2,0,v,DARK_OAK_WOOD);
                    b.fill(s*2,-2,v,s*2,1,v,SPRUCE_LOG);
                    b.line(s*2,-2,v,0,-1,v,0,STRIPPED_DARK_OAK_WOOD.getDefaultState());
                }
            }
        }
        b.line(-3,2,-40,-4,7,-20,0,DARK_OAK_WOOD.getDefaultState());
        b.line(-4,7,-20,-7,0,-10,0,SPRUCE_WOOD.getDefaultState());
        b.fill(-4,-3,-20,-4,9,-20,DARK_OAK_LOG);
        b.line(-4,-2,-20,0,-1,-20,0,SPRUCE_WOOD.getDefaultState());
        for(int v=-36;v<=-23;v++){
            int h=6+(v+26)/5;
            if(v%4!=0)b.fill(-4,h-2-(v&1),v,-4,h,v,v%5==0?GRAY_WOOL:WHITE_WOOL);
        }
        b.fill(2,-9,-36,2,-3,-36,CHAIN);
        b.set(2,-10,-36,OXIDIZED_COPPER);
    }
    private static void leaf(SiteBuilder b){
        for(int v=-43;v<=-32;v++){
            int t=v+43;
            int radius=2+(int)round(3.8*sin(t*PI/12));
            int mid=(int)round(1.2*sin(t*.47));
            b.fill(mid,-3,v,mid,-1,v,MUSHROOM_STEM);
            for(int x=mid-radius;x<=mid+radius;x++){
                int d=abs(x-mid);
                boolean vein=d==0||(v+d)%5==0;
                b.set(x,-1,v,vein?MUSHROOM_STEM:GREEN_TERRACOTTA);
                b.set(x,0,v,vein?STRIPPED_BIRCH_WOOD:Catalog.CUP_SKIN);
                if(d==radius&&abs(x)>1){
                    b.set(x,1,v,t%4==2?PEARLESCENT_FROGLIGHT:Catalog.CUP_SKIN);
                    if(t>=5&&t<9)b.set(x,2,v,PINK_TERRACOTTA);
                }
            }
        }
        b.line(0,-2,-42,-8,-8,-23,1,MUSHROOM_STEM.getDefaultState());
    }
    private static void ice(SiteBuilder b,long seed){
        for(int v=-43;v<=-32;v++){
            int width=v< -38?2:3;
            b.fill(-width,-1,v,width,-1,v,DEEPSLATE_TILES);
            b.fill(-width,0,v,width,0,v,POLISHED_DEEPSLATE);
            b.set(0,0,v,v%4==0?SEA_LANTERN:Catalog.FLOE);
            for(int s:new int[]{1,-1}){
                long q=Noise.hash(seed+103,s,5,v);
                int x=width*s;
                b.set(x,1,v,v%6==0?WEATHERED_COPPER:POLISHED_BLACKSTONE_WALL);
                int icicle=(int)(q&3);
                b.fill(x,-3-icicle,v,x,-2,v,PACKED_ICE);
                if(icicle==3)b.set(x,-7,v,BLUE_ICE);
                if(v>=-39)b.set(s*4,0,v,OXIDIZED_COPPER);
                if(v%6==0)b.fill(x,2,v,x,3,v,CUT_COPPER);
            }
        }
        for(int s:new int[]{1,-1})b.fill(s*4,-2,-37,s*4,2,-37,BLUE_ICE);
    }
    private static void throat(SiteBuilder b){
        b.fill(-4,1,-43,4,7,-32,AIR);
        for(int v=-43;v<=-32;v++){
            int r=3+(v+44)/7;
            b.fill(-r,-1,v,r,-1,v,RED_TERRACOTTA);
            b.fill(-r,0,v,r,0,v,v%3==0?BONE_BLOCK:WHITE_TERRACOTTA);
            b.set(0,0,v,v%5==0?b.mat("lamp"):b.mat("mosaic"));
            for(int s:new int[]{-1,1}){
                b.fill(r*s,-2,v,r*s,1,v,PINK_TERRACOTTA);
                if(v%3==0){
                    b.line(s*r,-2,v,s*(r+1),2,v,0,BONE_BLOCK.getDefaultState());
                    b.line(s*(r+1),2,v,s*3,4+(v+42)/4,v+1,0,BONE_BLOCK.getDefaultState());
                    b.set(3*s,5+(v+42)/4,v+1,SHROOMLIGHT);
                }
            }
        }
    }
    private static void rib(SiteBuilder b){
        for(int v=-43;v<=-23;v++){
            int x=(int)round(1.6*sin((v+31)*.34)),w=v%7==0?3:2;
            int radius=w+abs(x);
            for(int u=-radius;u<=radius;u++){
                if(abs(u-x)>w&&abs(u)>1)continue;
                int h=-2-(int)(1.7*(w-abs(u-x)));
                b.fill(u,min(-1,h),v,u,-1,v,BLACKSTONE);
                b.set(u,0,v,u==x||v%5==0?Catalog.RIB:Catalog.VEIN);
            }
            if(v%5==0){
                int s=v%10==0?1:-1;
                b.line(s*3,0,v,s*7,4,v-2,0,Catalog.RIB.getDefaultState());
                b.line(7*s,4,v-2,6*s,7,v-1,0,Catalog.RIB.getDefaultState());
            }
        }
    }
}
