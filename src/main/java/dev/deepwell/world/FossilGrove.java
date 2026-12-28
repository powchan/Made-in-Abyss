package dev.deepwell.world;

import dev.deepwell.Content;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.DigBlock;
import net.minecraft.block.BlockState;
import net.minecraft.state.property.Properties;
import static java.lang.Math.*;
import static net.minecraft.block.Blocks.*;

/**
 * A single stand below Orth. The little excavation to the right of the
 * basket is kept open. To the left a fallen bole climbs into the crown of
 * a hollow fossil. Its centre and markings use the same plan as the whistle.
 */
final class FossilGrove {
    private static final BlockState BARK=Catalog.FOSSIL.getDefaultState();
    private FossilGrove(){}

    /**
     * Expose the wheel before its sealed channels are built. Join the
     * lookout clearance all the way to its narrowest two corners. Without
     * this connection one column of the old cliff can hang over the steps.
     */
    static void cutBank(SiteBuilder b,long seed){
        if(!b.intersects(-60,-71,-6,-40))return;
        b.fill(-8,231,-56,-6,273,-40,AIR);
        for(int u=max(-60,b.left);u<=min(b.right,-7);u++){
            int street=Orth.lip(u);
            int rim=max(street+2,-69+(int)round(1.36*sin(.24*u)));
            int stair=230+min(14,max(0,-u-11)/2);
            for(int v=max(b.front,rim);v<=min(b.back,-57);v++){
                int edge=-57-v;
                long rock=Noise.hash(seed+623,u,0,v);
                double ripple=1.61*Noise.n(seed+188,u*.18,v*.23)+.96*sin(u*.59+edge*.32);
                double height=stair-3+edge*(1.24+.22*sin(u*.71))+ripple;
                // Leave room for the axle, spillway and paddles.
                if(u>=-32&&u<=-14)height=min(height,228+edge*.31+ripple);
                int y=min(250,max(226,(int)floor(height)));
                b.fill(u,224,v,u,y-1,v,(rock&7)==1?ANDESITE:(rock&3)==0?MOSSY_COBBLESTONE:TUFF);
                b.set(u,y,v,(rock&7)==4?ROOTED_DIRT:MOSS_BLOCK);
                b.fill(u,y+1,v,u,273,v,AIR);
                if((rock&7)==5)b.set(u,y+1,v,FERN);
                else if((rock&15)==6)b.set(u,y+1,v,AZALEA);
            }
        }
        // Low roots growing out of the lee side leave the wheel in sight.
        for(int i=0;i<6;i++){
            int u=-35-i*3;
            int z=max(Orth.lip(u)+4,-62+i%3);
            int h=242+(int)round(sin(i*2.8)*3);
            b.fill(u,226,z,u,h,z,BARK);
            b.line(u,h,z,u+2,h+4,z-2,0,BARK);
            b.disc(u+2,h+4,z-2,1,MOSS_BLOCK.getDefaultState());
            b.set(u+2,h+5,z-2,FLOWERING_AZALEA);
        }
    }

    static void build(SiteBuilder b,long seed){
        if(!b.intersects(-60,-56,-3,-40))return;
        var span=BARK.with(Properties.AXIS,b.outward().rotateYClockwise().getAxis());
        var across=BARK.with(Properties.AXIS,b.outward().getAxis());
        // Work within the part of the first layer already reserved for Orth.
        // The waterworks and their supports end on the other side of v=-57.
        for(int u=max(-60,b.left);u<=min(b.right,-9);u++)
            for(int v=max(-56,b.front);v<=min(b.back,-40);v++){
                long h=Noise.hash(seed+618,u,0,v);
                double edge=min(min(u+60,-9-u),min(-40-v,v+56))+.78*Noise.n(seed,u*.3,v*.27);
                int top=229+(int)round(Noise.n(seed+37,u*.18,v*.20)*1.62);
                int low=top-3-(int)(max(0,edge)*.75)-(int)((h>>>3)&3);
                b.fill(u,low,v,u,top-1,v,(h&7)==1?ANDESITE:TUFF);
                b.set(u,top,v,(h&3)==1?ROOTED_DIRT:MOSS_BLOCK);
                b.fill(u,top+1,v,u,273,v,AIR);
                if((h&15)==4)b.set(u,top+1,v,FERN);
                else if((h&31)==22)b.set(u,top+1,v,AZALEA);
                if((h&7)==2)b.fill(u,low-1-(int)((h>>>2)&3),v,u,low-1,v,BARK);
            }
        trunk(b,seed,-14,-47,2,241);
        trunk(b,seed,-23,-46,4,251);
        trunk(b,seed,-32,-47,3,243);
        trunk(b,seed,-43,-50,6,257);
        trunk(b,seed,-54,-47,3,248);
        // The exposed forks have broken, mineralised ends instead of leaves.
        b.line(-24,243,-47,-17,247,-45,1,span);
        b.line(-18,246,-45,-15,249,-45,0,span);
        b.line(-22,241,-46,-25,246,-43,1,across);
        b.line(-24,238,-48,-30,239,-48,1,span);
        b.line(-38,247,-49,-32,251,-49,1,span);
        b.fill(-33,251,-49,-33,253,-49,BARK);
        b.line(-45,249,-46,-48,252,-42,1,across);
        b.line(-53,238,-47,-56,244,-50,1,BARK);
        b.line(-55,244,-50,-58,246,-50,0,span);
        b.line(-53,236,-47,-47,238,-48,1,span);
        stair(b,span);
        room(b,across);
    }

    private static void trunk(SiteBuilder b,long seed,int x,int z,int r,int crown){
        int margin=r+3;
        if(!b.intersects(x-margin,z-margin,x+margin,z+margin))return;
        boolean hollow=r==6;
        for(int i=max(b.left,x-margin);i<=min(b.right,x+margin);i++)
            for(int j=max(max(z-margin,-56),b.front);j<=min(min(z+margin,-40),b.back);j++){
                double dx=i-x,dz=j-z,angle=atan2(dz,dx);
                double d=hypot(dx,dz);
                double radius=r+.29*cos(5*angle)+.25*sin(8*angle);
                long h=Noise.hash(seed+336,i,r,j);
                if(d>radius+.36){
                    if(d-radius<1.45+1.34*cos(6*angle)){
                        b.fill(i,227,j,i,231+(int)(h&1),j,BARK);
                        b.set(i,232+(int)(h&1),j,MOSS_BLOCK);
                    }
                    continue;
                }
                int end=crown+(int)round(1.31*cos(2.5*angle)+.45*sin(angle*7))-(int)((h>>>4)&1);
                if(hollow&&d<4.4){
                    b.fill(i,226,j,i,242,j,BARK);
                    b.fill(i,245,j,i,260,j,AIR);
                    continue;
                }
                b.fill(i,226,j,i,end,j,BARK);
                if((h&7)==3)b.set(i,end+1,j,MOSS_CARPET);
                if(d<radius-.91)continue;
                if((h&15)<4)b.fill(i,end-6,j,i,end-3,j,(h&1)==0?CALCITE:MOSS_BLOCK);
                if((h&7)==6)b.fill(i,232,j,i,235,j,DRIPSTONE_BLOCK);
            }
        if(!hollow&&r>=3){
            // Weathered knots open onto the sunlit side of the cliff.
            int cut=crown-6;
            b.fill(x-1,cut,z,x+1,cut+2,z+r,AIR);
            b.set(x,cut-1,z+1,Catalog.LAMP);
            b.fill(x-1,cut-1,z+r-1,x+1,cut-1,z+r-1,MOSS_BLOCK);
        }
    }

    private static void stair(SiteBuilder b,BlockState span){
        if(!b.intersects(-43,-56,-3,-52))return;
        b.fill(-3,231,-55,-3,233,-54,AIR);
        for(int d=max(4,-b.right);d<=min(43,-b.left);d++){
            int n=min(28,max(0,d-11)),y=230+n/2;
            int u=-d;
            boolean half=n%2==1;
            b.fill(u,y-2,-55,u,y,-53,span);
            b.fill(u,y+1,-55,u,y+5,-53,AIR);
            if(half)b.fill(u,y+1,-55,u,y+1,-53,ANDESITE_SLAB);
            else if(n>0)b.set(u,y,-54,POLISHED_ANDESITE);
            if(d>39)continue;
            for(int v:new int[]{-56,-52}){
                b.fill(u,y-1,v,u,y,v,span);
                b.set(u,y+1,v,d<12?b.rail(false):BARK);
                if(half)b.set(u,y+2,v,ANDESITE_SLAB);
                if(d==9||d==20||d==32||d==38){
                    b.set(u,y+1,v,BARK);b.set(u,y+2,v,Catalog.LAMP);
                }
            }
        }
    }

    private static void room(SiteBuilder b,BlockState grain){
        if(!b.intersects(-50,-56,-36,-43))return;
        b.disc(-43,243,-50,5,BARK);
        b.disc(-43,244,-50,5,grain);
        b.fill(-46,245,-54,-40,249,-48,AIR);
        b.fill(-46,244,-54,-40,244,-47,grain);
        b.fill(-45,245,-51,-41,250,-47,AIR);
        b.fill(-44,246,-46,-42,248,-43,AIR);
        b.fill(-48,246,-51,-46,247,-49,AIR);
        b.fill(-40,247,-50,-36,249,-49,AIR);
        b.fill(-45,245,-46,-41,245,-46,MOSS_BLOCK);
        b.fill(-46,245,-52,-46,245,-49,TUFF);
        b.set(-46,246,-50,Content.ECHO_ORE);
        b.set(-46,245,-51,Content.ECHO_ORE);
        b.set(-40,245,-49,Catalog.LAMP);
        b.set(-45,245,-47,AZALEA);
        b.set(-42,245,-47,FERN);
        for(boolean moon:new boolean[]{false,true}){
            int u=Transect.fossilU(moon);
            b.set(u,243,-49,ROOTED_DIRT);
            b.set(u,244,-49,Catalog.bed(Stratum.RIM).getDefaultState().with(DigBlock.MOON,moon));
        }
    }
}
