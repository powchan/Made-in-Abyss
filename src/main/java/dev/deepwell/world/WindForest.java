package dev.deepwell.world;

import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.VibrationLamp;
import net.minecraft.block.LeavesBlock;
import static net.minecraft.block.Blocks.*;
import static java.lang.Math.*;

/** The two sides of the upper ravine open into different habitats. The
 * nests and the suspended wreck are each built once, in the waterfall's
 * coordinates. Neither is generated at the camp or on the central axis. */
final class WindForest {
    private WindForest(){}
    static void build(SiteBuilder b,long seed){
        if(b.intersects(-86,-77,-18,-13))colony(b,seed);
        if(b.intersects(19,-82,92,-14))envelope(b,seed);
    }
    private static void colony(SiteBuilder b,long seed){
        var timber=Catalog.LOG.getDefaultState();
        var leaves=JUNGLE_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT,true);
        var dark=DARK_OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT,true);
        b.grotto(-55,151,-46,25,31,24,14,seed+743);
        // The main bough crosses the ravine, climbing slightly towards
        // the nests. Old roots can be followed back towards the falls.
        for(int t=0;t<=44;t++){
            int u=-24-t,h=156+t/5,v=-59+t/3+(int)round(1.75*sin(t*.24));
            int radius=t%13<=3?3:2;
            b.fill(u,h-2,v-radius,u,h,v+radius,timber);
            b.fill(u,h+1,v-1,u,h+4,v+1,AIR);
            b.fill(u,h,v-1,u,h,v+1,t%6==0?MOSS_BLOCK:STRIPPED_SPRUCE_WOOD);
            if(t%7==0){
                b.disc(u,h-2,v+radius,3,dark);
                b.set(u,h-3,v+radius,SHROOMLIGHT);
                b.set(u,h-3,v-radius,HANGING_ROOTS);
            }
        }
        for(int s:new int[]{1,-1}){
            int z=-47+12*s;
            b.line(-78,142,z,-65,164,z+3,3,timber);
            b.line(-65,165,z+3,-72,184,z-3,2,timber);
            b.line(-65,161,z,-49,157,z,1,timber);
            b.line(-65,167,z+3,-54,174,z,2,timber);
            b.line(-63,167,z,-61,175,-48,1,timber);
            for(int i=0;i<=7;i++)b.disc(-52+i/2,173+i,z,9-i/2,i%3==1?dark:leaves);
            b.set(-50,173,z+1,SHROOMLIGHT);
        }
        // Wide woven nests of differing ages, on three separate branches.
        bowl(b,-56,158,-34,5,seed);
        bowl(b,-58,166,-55,4,seed+7);
        bowl(b,-45,156,-59,3,seed+31);
        b.line(-56,155,-34,-58,159,-48,1,timber);
        b.line(-58,163,-55,-61,165,-49,1,timber);
        b.line(-45,154,-59,-49,158,-52,1,timber);
        for(int z=-49;z<=-37;z++){
            int h=162-(z+49)/4;
            b.fill(-57,h-1,z,-55,h,z,Catalog.LOG);
            b.fill(-57,h+1,z,-55,h+4,z,AIR);
        }
        b.fill(-58,162,-52,-58,165,-48,Catalog.LOG);
        b.fill(-59,164,-51,-58,166,-50,Catalog.LOG);
        b.fill(-58,166,-52,-58,170,-48,AIR);
        b.set(-58,164,-47,Catalog.LOG);
        // Wings need clear space at the rim, even across a chunk border.
        for(int[] n:new int[][]{{-56,158,-34},{-58,166,-55},{-45,156,-59}}){
            int x=n[0],y=n[1],z=n[2];
            b.set(x,y,z,HAY_BLOCK);
            b.fill(x-1,y+1,z-1,x+1,y+4,z+1,AIR);
            b.set(x+2,y+1,z,BONE_BLOCK);
            b.set(x+1,y+1,z+2,ROOTED_DIRT);
        }
    }
    private static void bowl(SiteBuilder b,int x,int h,int z,int radius,long seed){
        for(int i=-radius-1;i<=radius+1;i++)for(int j=-radius-1;j<=radius+1;j++){
            double d=hypot(i,j*.9);
            if(d>radius+.38)continue;
            long pick=Noise.hash(seed,x+i,h,z+j);
            int lip=d>radius-.66?2:d>radius-1.45?1:0;
            b.fill(x+i,h-2+(int)floor(d/radius),z+j,x+i,h+lip,z+j,(pick&3)==1?PACKED_MUD:SPRUCE_WOOD);
            b.set(x+i,h+lip,z+j,(pick&5)==5?MANGROVE_ROOTS:lip==0?HAY_BLOCK:STRIPPED_DARK_OAK_WOOD);
            if(lip>1&&(pick&7)==1)b.set(x+i,h+lip+1,z+j,DEAD_BUSH);
        }
    }
    /** A torn airship envelope caught in the reverse forest. The
     * suspension cables, passenger cabin and propeller remain visible.
     * This is unrelated to the timber hull embedded on layer III. */
    private static void envelope(SiteBuilder b,long seed){
        if(!b.intersects(19,-82,92,-14))return;
        b.grotto(56,116,-50,29,36,29,10,seed+657);
        var copper=WEATHERED_COPPER.getDefaultState();
        var strut=STRIPPED_DARK_OAK_WOOD.getDefaultState();
        var cable=CHAIN.getDefaultState();
        var lamp=Catalog.STONE_LIGHT.getDefaultState().with(VibrationLamp.ON,true);
        for(int u=max(35,b.left);u<=min(77,b.right);u++){
            double t=(u-56)/22.0;
            int cy=133+(u-56)/5,cz=-48+(u-56)/6;
            double r=9.8*sqrt(max(.02,1-t*t));
            for(int z=max(cz-11,b.front);z<=min(cz+11,b.back);z++){
                double x=(z-cz)/r;
                if(abs(x)>1.07)continue;
                int height=(int)round(.87*r*sqrt(max(0,1-x*x)));
                for(int h=-height;h<=height;h++){
                    long n=Noise.hash(seed+658,u,h,z);
                    boolean ring=u%6==2;
                    boolean seam=abs(h)==0||abs(z-cz)==0;
                    boolean hull=abs(h)>=height-1||abs(x)>.95;
                    if(!hull)continue;
                    if((u>55&&u<=71&&x>-.05&&h>-2&&h<6||u<45&&x>-.4)&&!ring&&!seam)continue;
                    if(ring||seam){
                        if(u<44&&h>1&&z<cz-1)continue;
                        b.set(u,h+cy,z,ring?WEATHERED_COPPER:STRIPPED_DARK_OAK_WOOD);
                    }else if((n&31)>2)
                        b.set(u,h+cy,z,u>=49&&u<=51||u==64?RED_WOOL:h< -4?LIGHT_GRAY_WOOL:WHITE_WOOL);
                }
            }
        }
        for(int s:new int[]{-1,1}){
            b.line(76,138,-45,83,139,-45+8*s,1,copper);
            b.line(83,139,-45+8*s,79,140,-45+8*s,0,strut);
            b.line(72,138,-45+s*5,79,142,-45+s*7,0,RED_WOOL.getDefaultState());
            b.line(71,126,-46+s*6,64,119,-47+s*3,0,cable);
            b.line(46,126,-50+s*6,48,119,-49+s*3,0,cable);
        }
        b.fill(46,114,-52,65,115,-46,DARK_OAK_WOOD);
        b.fill(47,116,-51,64,120,-47,AIR);
        b.fill(47,115,-51,64,115,-47,SPRUCE_PLANKS);
        for(int s:new int[]{-1,1}){
            int v=-49+3*s;
            b.fill(46,116,v,65,116,v,WEATHERED_CUT_COPPER);
            for(int i=47;i<=65;i+=6)b.fill(i,116,v,i,120,v,DARK_OAK_LOG);
            b.fill(55,117,v,58,119,v,GLASS);
        }
        b.fill(46,116,-52,46,119,-46,DARK_OAK_PLANKS);
        b.fill(58,120,-52,65,120,-46,OXIDIZED_COPPER);
        b.fill(65,116,-52,65,119,-46,WEATHERED_COPPER);
        b.set(63,116,-50,CARTOGRAPHY_TABLE);b.set(63,116,-51,lamp);
        b.set(59,116,-51,CRAFTING_TABLE);
        b.set(47,116,-51,b.mat("cache"));b.set(47,117,-51,lamp);
        b.fill(46,116,-50,46,118,-48,AIR);
        b.fill(44,115,-50,46,115,-48,SPRUCE_WOOD);
        // A broken airscrew points into the wind.
        b.fill(62,116,-46,62,116,-42,CUT_COPPER);
        b.line(58,113,-42,66,119,-42,0,strut);
        b.line(64,113,-42,60,119,-42,0,strut);
        b.set(62,116,-42,IRON_BLOCK);
        b.fill(57,116,-47,57,125,-47,Catalog.ROPE);
        b.set(57,126,-47,DARK_OAK_WOOD);
        b.fill(56,125,-48,56,130,-46,AIR);
        b.fill(55,125,-46,56,125,-45,SPRUCE_PLANKS);
        // Stranded hanging from a leaning tree over a recessed ledge.
        b.line(68,149,-34,61,128,-36,2,Catalog.LOG.getDefaultState());
        b.line(61,128,-36,72,116,-45,2,Catalog.LOG.getDefaultState());
        b.line(72,116,-45,59,111,-48,1,Catalog.LOG.getDefaultState());
        b.line(69,119,-49,63,111,-53,1,Catalog.LOG.getDefaultState());
        b.line(30,109,-52,42,114,-49,1,Catalog.LOG.getDefaultState());
        for(int i=20;i<=45;i++){
            int v=-54+(i-20)/5,h=110+(i-20)/5;
            b.fill(i,h-2,v-1,i,h,v+1,Catalog.LOG);
            b.fill(i,h+1,v-1,i,h+4,v+1,AIR);
            if(i%7==0)b.set(i,h-1,v+1,SHROOMLIGHT);
        }
        b.fill(43,115,-49,45,115,-49,STRIPPED_DARK_OAK_WOOD);
        b.fill(43,116,-49,45,120,-49,AIR);
    }
}
