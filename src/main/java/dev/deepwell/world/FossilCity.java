package dev.deepwell.world;

import net.minecraft.block.BlockState;
import static net.minecraft.block.Blocks.*;
import static java.lang.Math.*;

/** A fossilised hillside on the far side of the well. No independent feature
 * rolls or cross-chunk reads: every terrace belongs to the same village plan. */
public final class FossilCity {
    private final SiteBuilder b;
    private final long key;
    private final BlockState rock,brick,tiles,inlay,rib,lamp,wood;
    private final BlockState VOID=AIR.getDefaultState(), BONE=CALCITE.getDefaultState(),
            SHADE=DEEPSLATE_TILES.getDefaultState(), ASH=TUFF.getDefaultState(),
            MOSS=MOSS_BLOCK.getDefaultState(), PATINA=WAXED_OXIDIZED_COPPER.getDefaultState();

    /** The village is 55 blocks off axis. Go back to the axis and 48 past it.
     * Even at the near lip, 48-18-16 (max. terrain warp) leaves the core open. */
    public static Landmark plan(Landmark site) {
        return new Landmark(Stratum.CITY,site.cx()-103*site.dx(),site.y()-28,
                site.cz()-103*site.dz(),-site.dx(),-site.dz(),site.present() && site.layer()==Stratum.CITY);
    }
    static boolean overlaps(Landmark village,int x,int y,int z) {
        if(!village.present() || village.layer()!=Stratum.CITY)return false;
        // Reserve the entire archaeological patch, including its underground
        // footings and the six blocks it clears above the sampled floor.
        Landmark p=plan(village);
        return abs(y-p.y()-8)<=28 && abs(p.u(x,z))<=23 && p.v(x,z)>=-24 && p.v(x,z)<=27;
    }
    private FossilCity(SiteBuilder builder,Landmark p){
        b=builder;
        key=Noise.hash(0xcc623da41L,p.cx(),p.y(),p.cz());
        rock=b.mat("crag");brick=b.mat("bricks");tiles=b.mat("tiles");
        inlay=b.mat("mosaic");rib=b.mat("pillar");lamp=b.mat("lamp");wood=b.mat("planks");
    }
    static void build(SiteBuilder builder,Landmark p) {
        FossilCity c=new FossilCity(builder,p);
        c.shelf();
        // Staggered cliff dwellings, not a ring. The gap in the west row is a
        // covered passage, and the two eastern towers share an elevated street.
        c.stack(-12,1,4,26,-1);
        c.stack(-13,-10,3,13,1);
        c.stack(-9,15,4,18,-1);
        c.stack(2,17,3,28,1);
        c.stack(12,11,4,17,1);
        c.stack(12,-10,3,22,1);
        c.stack(14,0,2,9,-1);
        c.porch(-10,-6,-10,7,5);
        c.porch(6,11,-4,6,4);
        c.walks();
    }
    private void shelf() {
        // Eroded cornice: on the well side, leave thin ledges and broken
        // overhangs. At the rear, blend the bases of the stacks into the cliff.
        for(int u=max(-17,b.left);u<=min(17,b.right);u++)
            for(int v=max(-18,b.front);v<=min(21,b.back);v++){
                long grain=Noise.hash(key,u,1,v);
                int edge=max(abs(u)-11,max(-v-12,v-15));
                int floor=max(0,edge-2);
                if(v< -11 && abs(u)<=8)floor=0;
                if(edge>0 && (grain&7)==0 && (v>0||abs(u)>10))floor++;
                int base=-min(13,max(3,11-edge+(int)((grain>>>6)&3)));
                int top=30-max(0,edge-1)*2-(int)((grain>>>9)&1);
                if(abs(u)<=5 && v>=-16 && v<=8)top=30;
                b.fill(u,floor+1,v,u,top,v,VOID);
                b.fill(u,base,v,u,floor-2,v,(grain&3)==1?ASH:rock);
                b.set(u,floor-1,v,brick);
                BlockState surface=switch((int)(grain&15)){
                    case 0,1 -> MOSS;
                    case 2,3,4 -> ASH;
                    case 5 -> brick;
                    default -> edge>0?rock:tiles;
                };
                // Remnants of two old streets continue under the colonnade.
                int bend=(int)round(2*sin((v+3)*.32));
                if(abs(u-bend)<2 || abs(v-3)==1)surface=(grain&7)==0?inlay:brick;
                b.set(u,floor,v,surface);
            }
        // A tapered, low tongue of paving meets the open shaft.
        b.fill(-3,0,-18,3,0,-12,tiles);
        for(int i=-17;i<10;i+=5)b.set(0,0,i,lamp);
        for(int u:new int[]{-4,4}){
            b.fill(u,0,-16,u,2,-16,rib);
            b.set(u,3,-16,lamp);
        }
    }
    private void stack(int x,int z,int radius,int top,int lean){
        int reach=radius+3;
        if(!b.intersects(x-reach,z-reach,x+reach,z+reach))return;
        long id=Noise.hash(key,x,top,z);
        int height=top+(int)((id>>>9)%4)-1;
        for(int h=0;h<=height;h++){
            int shift=h*2/max(1,height),cx=x+lean*shift;
            int story=(h+(int)(id&3))%5;
            int r=max(1,radius-(h>height-5?1:0)-(h>height-2?1:0));
            int lip=(story==0||h==height-3)?1:0;
            int bound=r+lip;
            for(int u=max(max(-17,b.left),cx-bound);u<=min(min(17,b.right),cx+bound);u++)
                for(int v=max(max(-18,b.front),z-bound);v<=min(min(21,b.back),z+bound);v++){
                    int a=u-cx,d=v-z,q=a*a+d*d;
                    long n=Noise.hash(id,u,h/4,v);
                    if(q>bound*bound+bound/2 || (h>=height-2 && h>height-(int)(n&3)))continue;
                    BlockState state=rock;
                    if(q<=(r-1)*(r-1) && story!=0 && h>3)state=VOID;
                    else if(story==0)state=q>r*r?PATINA:tiles;
                    else if((abs(a)==1||abs(d)==1)&&h>4&&story>=2&&story<=3){
                        // Rows of slit windows and a few warm, inset light wells.
                        state=(n&7)==0?lamp:(n&3)==0?VOID:SHADE;
                    }else if(a==0||d==0)state=rib;
                    else state=(n&7)==0?BONE:(n&3)==0?ASH:brick;
                    b.set(u,h,v,state);
                }
        }
        // Wind-swept stone ribs, fractured at different heights.
        for(int side:new int[]{-1,1}){
            int stem=x+side*(radius-1),back=z-radius+1;
            int peak=height-3-(int)((id>>>(side<0?4:6))&3);
            b.line(stem,1,back,stem+lean,peak,back,0,rib);
            b.line(stem+lean,peak,back,stem+lean,peak+2,back+1,0,BONE);
            for(int h=4;h<peak;h+=5) {
                b.set(stem,h,back-1,MOSS);
                if((Noise.hash(id,stem,h,z)&1)==0)b.set(stem,h-1,back-1,MOSS);
            }
        }
    }
    private void porch(int x,int X,int z,int Z,int roof) {
        if(!b.intersects(x,z,X,Z))return;
        b.fill(x,0,z,X,0,Z,brick);
        b.fill(x,1,z,X,roof-1,Z,VOID);
        b.fill(x,roof,z,X,roof,Z,tiles);
        int outer=x<0?x:X,inner=x<0?X:x;
        b.fill(outer,1,z,outer,roof-1,Z,rock);
        b.fill(inner,roof,z,inner,roof,Z,PATINA);
        for(int v=z;v<=Z;v+=5){
            b.fill(inner,1,v,inner,roof-1,v,rib);
            b.fill(x,roof-1,v,X,roof-1,v,wood);
            b.set(outer,2,v,lamp);
            b.set(inner,roof,v,MOSS);
        }
    }
    private void walks(){
        // A continuous walkable switchback. Clear the headroom only above each
        // tread, preserving the full stone eaves covering the street below.
        b.fill(4,0,-16,8,0,-15,tiles);
        for(int i=0;i<8;i++)stair(6,-14+i,i+1);
        deck(6,-6,9,10,8);
        deck(-9,8,6,10,8);
        for(int i=0;i<8;i++)stair(-8,7-i,9+i);
        deck(-9,-4,-6,-1,16);
        for(int u=-8;u<=8;u+=4){
            b.fill(u,7,8,u,7,10,rib);
            if(u%8==0) {
                b.fill(u,9,10,u,10,10,wood);
                b.set(u,11,10,lamp);
            }
        }
        for(int v=-5;v<=7;v+=4){
            b.fill(9,7,v,12,7,v,wood);
            b.set(9,9,v,rib);
            b.set(9,10,v,lamp);
        }
        // Broken stone arches hanging over the far side of the court.
        for(int u:new int[]{-7,7}){
            b.fill(u,0,10,u,6,10,rib);
            b.line(u,3,10,u/2,7,10,0,rib);
            b.line(u,4,10,u/2,8,10,0,brick);
        }
        b.line(-10,13,2,-7,15,-3,0,wood);
        b.fill(-9,17,-4,-9,18,-4,rib);
        b.set(-9,19,-4,lamp);
    }
    private void stair(int u,int v,int h){
        b.fill(u,h-1,v,u+2,h-1,v,wood);
        b.fill(u,h,v,u+2,h,v,tiles);
        b.fill(u,h+1,v,u+2,h+3,v,VOID);
        if((h&3)==0)b.set(u+2,h,v,inlay);
    }
    private void deck(int x,int z,int X,int Z,int h){
        b.fill(x,h+1,z,X,h+3,Z,VOID);
        b.fill(x,h,z,X,h,Z,wood);
        b.fill(x,h,z,x,h,Z,tiles);
    }
}
