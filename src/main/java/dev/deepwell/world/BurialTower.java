package dev.deepwell.world;

import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.PrayerRemains;
import net.minecraft.block.Block;
import net.minecraft.state.property.Properties;
import static java.lang.Math.*;
import static net.minecraft.block.Blocks.*;

/** One cut through three burial horizons. Local +v leads away from the lip.
 * The turns at the ends of the two flights lead back out the same way.
 * All positions (including the stair facings) are clipped per output chunk. */
final class BurialTower {
    private BurialTower(){}
    static void figure(SiteBuilder b,int u,int y,int v,int sign,boolean exposed){
        var d=b.outward();
        b.set(u,y,v,Catalog.REMAINS.getDefaultState().with(PrayerRemains.EXPOSED,exposed)
                .with(Properties.HORIZONTAL_FACING,sign<0?d.rotateYClockwise():d.rotateYCounterclockwise()));
    }

    static void build(SiteBuilder b){
        if(!b.intersects(-11,10,11,32))return;
        for(int x=max(-10,b.left);x<=min(10,b.right);x++)
            for(int z=max(11,b.front);z<=min(31,b.back);z++){
                double r=hypot(x,z-21);
                if(r>9.8)continue;
                long a=Noise.hash(24,x,1,z);
                int ceiling=5+(int)floor(3*cos(.44*x+.13*z)+1.2*sin(z*.7)+.28*(z-18));
                if(r<=9.2)b.fill(x,-17,z,x,0,z,TUFF);
                if(r>8.87){
                    if(abs(x)>4&&r<9.7){
                        int bank=2+(int)(a&3);
                        b.fill(x,-3,z,x,bank-1,z,ROOTED_DIRT);
                        b.set(x,bank,z,MOSS_BLOCK);
                        if((a&15)==2)b.set(x,bank+1,z,FLOWERING_AZALEA);
                    }
                    continue;
                }
                // The rear of the tower grows out of the slope. Leave the
                // smaller front wall broken so that the entrance is visible.
                boolean mouth=z<=15&&abs(x)<=2;
                if(mouth)ceiling=max(ceiling,7);
                if(r<=7.36)b.fill(x,-13,z,x,max(12,ceiling+2),z,AIR);
                else {
                    b.fill(x,-14,z,x,-9,z,(a&1)==0?DEEPSLATE_BRICKS:POLISHED_BASALT);
                    b.fill(x,-8,z,x,-6,z,(a&4)==0?CALCITE:TUFF);
                    b.fill(x,-5,z,x,-1,z,(a&2)==0?STONE_BRICKS:CRACKED_STONE_BRICKS);
                    b.fill(x,0,z,x,ceiling,z,(a&3)==0?MOSSY_STONE_BRICKS:STONE_BRICKS);
                    if(ceiling>=3)b.set(x,3,z,(a&3)==1?MOSSY_COBBLESTONE:CHISELED_STONE_BRICKS);
                    if(ceiling>=6)b.set(x,6,z,SMOOTH_STONE);
                    b.set(x,ceiling+1,z,(a&7)==1?AZALEA:MOSS_BLOCK);
                    if((z>=20&&z<=22&&abs(x)>6)||(abs(x)<=1&&z>26&&z<31)){
                        b.fill(x,2,z,x,4,z,AIR);
                        b.set(x,1,z,SMOOTH_STONE);
                        if(ceiling>=7)b.set(x,5,z,CHISELED_STONE_BRICKS);
                    }
                }
                if(r<=7.36||mouth){
                    b.set(x,0,z,r>5.8?POLISHED_ANDESITE:(a&3)==0?MOSSY_STONE_BRICKS:STONE_BRICKS);
                    b.set(x,-7,z,r>5.8?CALCITE:(a&7)<=2?TUFF:POLISHED_ANDESITE);
                    b.set(x,-14,z,r>5.8?BASALT:(a&3)==0?CRACKED_DEEPSLATE_BRICKS:DEEPSLATE_TILES);
                }
                if(mouth)b.fill(x,1,z,x,5,z,AIR);
            }
        // Keep the marker, the case and the pond untouched. A shaft of
        // light falls on the opening and another shines down the turn.
        b.fill(-2,-2,11,2,0,15,STONE_BRICKS);
        b.fill(-2,1,11,2,5,15,AIR);
        for(int x:new int[]{-3,3}){
            b.fill(x,0,13,x,7,13,MOSSY_STONE_BRICKS);
            b.set(x,1,13,CHISELED_STONE_BRICKS);
            b.set(x,4,13,SHROOMLIGHT);
            b.fill(x,5,13,x,6,13,CALCITE);
            b.set(x,8,13,AZALEA);
            b.set(x/3,5,13,CHISELED_STONE_BRICKS);
        }
        b.fill(-2,6,13,2,6,13,SMOOTH_STONE);
        b.fill(-2,7,13,2,7,13,MOSS_BLOCK);
        b.set(-2,5,13,CALCITE);
        b.set(2,5,13,CALCITE);
        for(int level=0;level<3;level++){
            int y=-7*level;
            Block foot=level==0?CUT_SANDSTONE:level==1?CALCITE:POLISHED_BASALT;
            Block arch=level==0?MOSSY_STONE_BRICKS:level==1?TUFF:DEEPSLATE_BRICKS;
            for(int side:new int[]{-1,1}){
                int x=6*side;
                for(int v=18;v<=24;v++){
                    b.fill(x,y,v,x,y+4,v,arch);
                    b.set(x,y+5,v,level==0?MOSS_BLOCK:foot);
                    if((v&1)==0) {
                        b.set(x,y+1,v,foot);
                        b.set(x,y+3,v,level==2?CHISELED_DEEPSLATE:CHISELED_STONE_BRICKS);
                    } else {
                        b.set(x,y+1,v,foot);
                        b.set(x,y+3,v,AIR);
                        figure(b,x,y+2,v,side,v==21&&level==0);
                        b.set(x,y+4,v,v==21||level>0?SHROOMLIGHT:foot);
                    }
                }
                b.fill(side*4,y+1,26,side*4,y+3,26,arch);
                b.set(side*4,y+2,26,SHROOMLIGHT);
                b.set(side*4,y+4,26,foot);
            }
            b.set(0,y,25,level==2?CHISELED_DEEPSLATE:Catalog.PRAYER);
            b.set(-1,y,15,level==2?CHISELED_DEEPSLATE:Catalog.PRAYER);
            if(level==2) {
                b.fill(-2,y+1,27,2,y+3,27,CHISELED_DEEPSLATE);
                b.fill(-1,y+1,27,1,y+2,27,DRIPSTONE_BLOCK);
                b.set(0,y+3,27,SHROOMLIGHT);
                b.set(0,y+4,27,BONE_BLOCK);
            }
        }
        for(int flight=0;flight<=1;flight++){
            int y=-7*flight,left=3*flight-1;
            var dir=flight==0?b.outward():b.outward().getOpposite();
            var tread=(flight==0?STONE_BRICK_STAIRS:POLISHED_ANDESITE_STAIRS)
                    .getDefaultState().with(Properties.HORIZONTAL_FACING,dir);
            for(int n=1;n<=7;n++){
                int v=flight==0?15+n:23-n;
                b.fill(left,y-7,v,left+1,y-n,v,STONE_BRICKS);
                b.fill(left,y-n+1,v,left+1,y,v,AIR);
                // The high half of the first step is flush with the upper
                // landing. Dropping this run by one would require a jump.
                b.fill(left,y-n+1,v,left+1,y-n+1,v,tread);
                // Low walls above the opening. Keep the lower landing clear.
                for(int u:new int[]{left-1,left+2}){
                    b.set(u,y+1,v,n==1||n==7?SMOOTH_STONE:STONE_BRICK_SLAB);
                    if(n==1||n==7)b.set(u,y+2,v,n==1?SHROOMLIGHT:MOSS_BLOCK);
                }
            }
            int end=flight==0?23:15;
            b.fill(left,y+1,end,left+1,y+1,end,STONE_BRICK_SLAB);
        }
    }
}
