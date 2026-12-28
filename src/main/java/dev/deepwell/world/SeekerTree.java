package dev.deepwell.world;

import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.VibrationLamp;
import static net.minecraft.block.Blocks.*;
import static java.lang.Math.*;

/** The living trunk grows through an overhang. The watch has a low dock
 * and a second deck inside the hollow, twenty blocks above it. */
final class SeekerTree {
    private SeekerTree(){}
    /** The platform reaches beyond the main trunk's protection rectangle.
     * Account for both lateral brush sites and their two air blocks. */
    static boolean overlapsPerch(Landmark tree, Prospect p){
        int u=tree.u(p.x(),p.z()),v=tree.v(p.x(),p.z());
        int y=p.y()-tree.y();
        return u>=-37&&u<=-7&&v>=-64&&v<=-4&&y>=10&&y<=34;
    }

    /** A troop can be seen from the high balcony, beyond the journal's
     * usual range. The fork grows from the western root into the open pit. */
    private static void perch(SiteBuilder b,long seed){
        if(!b.intersects(-35,-62,-9,-6))return;
        var wood=Catalog.LOG.getDefaultState();
        var leaf=JUNGLE_LEAVES.getDefaultState().with(net.minecraft.block.LeavesBlock.PERSISTENT,true);
        b.line(-16,32,-11,-28,28,-25,2,wood);
        b.line(-28,28,-25,-27,18,-43,2,wood);
        b.line(-27,18,-43,-20,17,-55,1,wood);
        b.line(-27,21,-40,-31,17,-51,1,wood);
        b.line(-31,17,-51,-29,14,-57,1,wood);
        for(int x=-32;x<=-17;x+=3){
            int z=-56+(int)round(2.7*sin(x*.9));
            int y=x< -25?13:15;
            b.disc(x,y,z,3,leaf);b.disc(x,y+1,z,2,leaf);
            b.set(x,y-1,z,SHROOMLIGHT);
            b.set(x,y-1,z+1,HANGING_ROOTS);
        }
        for(int u=-25;u<=-15;u++)for(int v=-60;v<=-50;v++){
            double d=hypot((u+20)*.8,v+55);
            if(d>3.6+Noise.n(seed+108,u*.51,v*.32))continue;
            b.set(u,17,v,wood);
            b.set(u,18,v,d<2.3?MOSS_BLOCK.getDefaultState():leaf);
            b.fill(u,19,v,u,22,v,AIR);
        }
        b.set(-21,18,-55,STRIPPED_SPRUCE_WOOD);
        b.set(-19,18,-55,STRIPPED_SPRUCE_WOOD);
    }
    static void build(SiteBuilder b,long seed){
        perch(b,seed);
        if(!b.intersects(-33,-36,33,27))return;
        var bark=Catalog.LOG.getDefaultState();
        var branch=STRIPPED_DARK_OAK_WOOD.getDefaultState();
        var lamp=Catalog.STONE_LIGHT.getDefaultState().with(VibrationLamp.ON,true);
        // Broad taproot and fluted bole, with a skylight on the well side.
        for(int u=max(-17,b.left);u<=min(17,b.right);u++)
            for(int v=max(-28,b.front);v<=min(13,b.back);v++){
                double d=hypot(u,(v+7)*.84);
                double angle=atan2(u,v+7);
                double grow=1.2*cos(angle*7)+.7*sin(angle*4)+Noise.n(seed+872,u*.17,v*.17);
                if(d>15+grow)continue;
                for(int h=12;h<=45;h++){
                    double r=11+grow+(h>=28?min(3,(h-28)*.25):max(0,19-h)*.26);
                    if(d>r)continue;
                    b.set(u,h,v,d>r-2?bark:d>r-3?branch:SPRUCE_WOOD.getDefaultState());
                    if(v<=-12&&abs(u)<=5&&h>=20&&h<28)b.set(u,h,v,AIR);
                }
            }
        for(int side:new int[]{-1,1}){
            for(int i=0;i<4;i++){
                int z=i*8-17,h=i*3;
                b.line(side*8,24+h,z/2-4,side*(22+i),35+h,z,2,bark);
                b.line(side*(22+i),35+h,z,side*(30-i),42+h,z+5,1,branch);
            }
            b.line(side*10,19,3,side*19,12,0,1,bark);
        }
        for(int h=21;h<=28;h++)b.disc(0,h,-7,9-max(0,h-26),AIR.getDefaultState());
        b.disc(0,20,-7,9,SPRUCE_PLANKS.getDefaultState());
        // Work tables, a cupboard for charts, and a window onto the bridge.
        for(int s:new int[]{-1,1}){
            b.fill(s*7,21,-9,s*7,21,-4,DARK_OAK_WOOD);
            b.fill(s*7,22,-6,s*7,24,-4,BOOKSHELF);
            b.set(s*7,22,-9,lamp);
            b.set(s*7,22,-8,s>0?CARTOGRAPHY_TABLE:CRAFTING_TABLE);
            b.fill(s*6,21,-11,s*6,25,-11,STRIPPED_SPRUCE_WOOD);
            b.set(s*6,25,-10,lamp);
            b.fill(s*5,21,-17,s*5,21,-10,b.rail(true));
            b.fill(s*3,20,-18,s*3,21,-18,DARK_OAK_LOG);
        }
        b.fill(-3,21,-4,3,21,-3,SPRUCE_SLAB);
        b.set(-3,21,-6,Catalog.VESSEL.getDefaultState().with(net.minecraft.state.property.Properties.HORIZONTAL_FACING,b.outward()));
        b.fill(-5,21,-2,5,21,-1,BROWN_CARPET);
        b.set(-1,26,-8,lamp);b.set(1,26,-8,lamp);
        b.fill(-1,27,-8,1,29,-8,CHAIN);
        b.fill(-5,20,-18,5,20,-11,SPRUCE_PLANKS);
        // The outer lip of the overhang used to meet the sightline
        // three blocks beyond the eyepiece. Leave the full aperture open.
        b.fill(-4,21,-25,4,25,-11,AIR);
        b.fill(-6,21,-25,-5,24,-19,AIR);
        // Leave the cable clear even where the ceiling meets another chunk.
        b.fill(-1,1,-17,1,23,-15,AIR);
        b.fill(-1,21,-16,1,23,-11,AIR);
        b.fill(-1,20,-14,1,20,-10,SPRUCE_PLANKS);
        b.fill(-4,21,-18,4,21,-18,b.rail(false));
        for(int s:new int[]{-1,1}){
            b.fill(2*s,1,-17,s*2,24,-17,DARK_OAK_WOOD);
            b.fill(2*s,2,-15,s*2,24,-15,CHAIN);
            b.fill(2*s,5,-17,s*2,5,-14,SPRUCE_WOOD);
            b.set(2*s,3,-17,lamp);
            b.set(2*s,23,-17,lamp);
            b.fill(s*2,0,-18,s*2,0,-14,SPRUCE_PLANKS);
            b.set(s,0,-16,CUT_COPPER);
            b.set(s,20,-12,CUT_COPPER);
        }
        b.fill(-2,24,-17,2,24,-15,STRIPPED_DARK_OAK_WOOD);
        b.fill(-1,25,-16,1,25,-16,WEATHERED_COPPER);
        b.fill(0,3,-16,0,23,-15,Catalog.ROPE.getDefaultState()
                .with(dev.deepwell.explore.RopeBlock.GUIDED,true));
        b.set(0,0,-16,Catalog.HOIST);
        b.set(0,20,-12,Catalog.HOIST);
        // The eyepiece sits at standing eye level, facing the Great Pit.
        b.set(-3,21,-18,STRIPPED_DARK_OAK_LOG);
        b.set(-3,22,-18,Catalog.SCOPE.getDefaultState().with(net.minecraft.state.property.Properties.HORIZONTAL_FACING,b.outward()));
    }
}
