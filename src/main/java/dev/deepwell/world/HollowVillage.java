package dev.deepwell.world;

import dev.deepwell.explore.Catalog;
import net.minecraft.block.BlockState;

import static java.lang.Math.*;
import static net.minecraft.block.Blocks.*;

/**
 * A hollow city inside a ribbed shell. The bridge enters from -Z, the stepped
 * street rises towards +Z. Each column is determined in site coordinates, even
 * where a chunk boundary cuts through the membrane, a shop, or a doorway.
 */
final class HollowVillage {
    private final SiteBuilder b;
    private final BlockState road, brick, tile, braid, glyph, timber, wood, window, lantern, cloth;
    private final BlockState ivory=BONE_BLOCK.getDefaultState(), cream=WHITE_TERRACOTTA.getDefaultState(),
        umber=BROWN_TERRACOTTA.getDefaultState(), sienna=RED_TERRACOTTA.getDefaultState(),
        amber=ORANGE_TERRACOTTA.getDefaultState(), rose=PINK_TERRACOTTA.getDefaultState(),
        jade=WAXED_WEATHERED_COPPER.getDefaultState(), wine=RED_WOOL.getDefaultState(),
        honey=ORANGE_STAINED_GLASS.getDefaultState(), pearl=OCHRE_FROGLIGHT.getDefaultState(),
        air=AIR.getDefaultState();

    private HollowVillage(SiteBuilder builder) {
        b=builder;
        road=b.mat("ashlar");brick=b.mat("bricks");tile=b.mat("tiles");braid=b.mat("mosaic");
        glyph=b.mat("glyph");timber=b.mat("log");wood=b.mat("planks");window=b.mat("glass");
        lantern=b.mat("lamp");cloth=b.mat("weave");
    }

    static void build(SiteBuilder builder) {
        new HollowVillage(builder).build();
    }

    private void build() {
        shell();
        gateway();
        for(int s=-1;s<=1;s+=2) {
            stall(s);
            house(s,16,0,-10,5,s<0?cream:amber,s<0?wine:jade);
            house(s,17,3,9,6,s<0?rose:cream,s<0?jade:sienna);
            house(s,9,6,20,5,s<0?amber:cream,s<0?sienna:wine);
        }
        square();
    }

    private static int floorAt(int z) {
        return min(3,max(0,z-3))+min(3,max(0,z-14));
    }

    private void shell() {
        for(int x=max(-31,b.left);x<=min(31,b.right);x++) {
            for(int z=max(-31,b.front);z<=min(31,b.back);z++) {
                int d=x*x+z*z;
                if(d>31*31)continue;
                int h=floorAt(z);
                double r=sqrt(d), a=atan2(x,z);
                // Undulating vault. Twelve bone ribs converge on a luminous iris.
                double wave=cos(a*12);
                int roof=4+(int)round(20*sqrt(max(0,1-d/930.0))+wave);
                int root=wave>.86?-12:-10;
                b.fill(x,root,z,x,h-1,z,r>28?umber:brick);
                BlockState p=road;
                if(abs(x)<3 || abs(z+10)<2 || abs(z-9)<2 || abs(z-20)<2)p=tile;
                if(abs(x)==3 || (abs(z+10)==2&&abs(x)<12))p=braid;
                if((abs(x)==3 && (z&3)==0) || (abs(z+10)==2 && abs(x)==9))p=lantern;
                if(r>27)p=umber;
                b.set(x,h,z,p);
                boolean rib=wave>.90 || r<5 && wave>.3;
                // Outside chords are filled solid so that the far terrace meets the wall.
                if(r>28.5) {
                    int base=max(h+1,roof+1);
                    b.fill(x,h+1,z,x,base,z,rib?ivory:wave<-.58?sienna:umber);
                    if(wave<-.8 && r<30 && h+3<base) {
                        b.set(x,h+2,z,honey);
                        b.set(x,h+3,z,lantern);
                    }
                    continue;
                }
                boolean eye=r<4;
                int y=eye?24:roof;
                BlockState skin=eye?(r<2?pearl:window):r<5?braid:
                    rib?ivory:wave<-.82?(r>11&&r<23?honey:rose):wave<.16?sienna:cream;
                b.fill(x,y,z,x,min(26,y+2),z,rib?cream:umber);
                b.set(x,y,z,skin);
                if(!eye && rib)b.set(x,y-1,z,(int)r%6==0?lantern:ivory);
                if(skin==honey || skin==window)b.set(x,y+1,z,pearl);
            }
        }
    }

    /** A double collar at the mouth of the village, open at ground level. */
    private void gateway() {
        if(!b.intersects(-11,-31,11,-14))return;
        b.fill(-4,-3,-31,4,0,-23,brick);
        b.fill(-3,0,-31,3,0,-23,tile);
        b.fill(-3,1,-31,3,6,-24,air);
        for(int s=-1;s<=1;s+=2) {
            b.fill(s*4,1,-31,s*4,1,-25,braid);
            b.set(s*4,2,-31,lantern);
            for(int z=-27;z<=-23;z+=4) {
                b.line(s*5,0,z,s*6,4,z,1,ivory);
                b.line(s*6,4,z,s*4,8,z,1,ivory);
                b.line(s*4,8,z,0,10,z,1,ivory);
                b.line(s*4,1,z-1,s*5,4,z-1,0,sienna);
                b.line(s*5,4,z-1,s*3,8,z-1,0,sienna);
                b.line(s*3,8,z-1,0,9,z-1,0,braid);
                b.set(s*5,4,z-1,lantern);
            }
            // Tapered teeth and a line of lamps frame the first view of the market.
            b.line(s*6,6,-22,s*9,12,-20,0,ivory);
            b.line(s*9,12,-20,s*8,13,-18,0,ivory);
            b.set(s*8,12,-18,lantern);
            b.fill(s*7,1,-19,s*7,2,-19,timber);
            b.set(s*7,3,-19,glyph);
            b.set(s*7,4,-19,lantern);
            b.line(s*7,0,-19,s*11,0,-14,0,braid);
        }
        b.fill(0,8,-27,0,8,-23,lantern);
        b.set(0,9,-28,glyph);
    }

    /** The front counters face the thoroughfare, with a passage behind each stall. */
    private void stall(int s) {
        if(!b.intersects(s<0?-11:6,-5,s<0?-6:11,1))return;
        for(int z=-5;z<=1;z++) {
            int h=6-abs(z+2)/2;
            BlockState dye=(z&1)==0?cloth:s<0?wine:jade;
            b.line(s*6,h,z,s*11,h+1,z,0,dye);
            b.set(s*6,h-1,z,dye);
            if(z==-5||z==1) {
                b.fill(s*7,1,z,s*7,h,z,timber);
                b.fill(s*11,1,z,s*11,h+1,z,timber);
                b.set(s*6,h-1,z,lantern);
            } else if(z!=-2) {
                b.set(s*7,1,z,wood);
            }
        }
        b.set(s*7,1,-2,s<0?b.mat("workshop"):Catalog.SCALE.getDefaultState());
        b.set(s*7,0,-2,glyph);
        b.set(s*7,1,-4,s<0?CRAFTING_TABLE.getDefaultState():Catalog.BENCH.getDefaultState());
        b.set(s*10,1,-4,s<0?LOOM.getDefaultState():BOOKSHELF.getDefaultState());
        b.set(s*10,1,0,s<0?cloth:braid);
        b.fill(s*9,5,-2,s*9,6,-2,lantern);
    }

    /**
     * Freestanding seed pods. The outer rings inflate at shoulder height, pinch
     * into a neck and turn into a swan-neck chimney. A wide arch faces inwards.
     */
    private void house(int s,int offset,int y,int z,int radius,BlockState body,BlockState cap) {
        int x=s*offset;
        if(!b.intersects(x-radius-1,z-radius,x+radius+1,z+radius))return;
        for(int dx=max(-radius,b.left-x);dx<=min(radius,b.right-x);dx++) {
            for(int dz=max(-radius,b.front-z);dz<=min(radius,b.back-z);dz++) {
                int d=dx*dx+dz*dz;
                if(d>radius*radius+radius)continue;
                int r=(int)round(sqrt(d));
                int i=x+dx,k=z+dz;
                b.fill(i,y-3,k,i,y-1,k,brick);
                b.set(i,y,k,r==radius?braid:r<=1?cloth:wood);
                if(r==radius) {
                    boolean slit=abs(dx)<=1 && abs(dz)>2 || s*dx>0 && abs(dz)<=1;
                    b.fill(i,y+1,k,i,y+4,k,body);
                    b.set(i,y+1,k,brick);
                    if(slit)b.fill(i,y+2,k,i,y+3,k,window);
                    if(abs(dx)==abs(dz) || abs(dx)+1==abs(dz)) {
                        b.fill(i,y+1,k,i,y+4,k,ivory);
                        b.set(i,y+3,k,lantern);
                    }
                }
                int roof=y+5+(radius-r)*2/3;
                b.fill(i,roof,k,i,roof+1,k,r==radius?braid:r<=1?cream:cap);
                if(r==2 && (dx==0||dz==0))b.set(i,roof,k,lantern);
            }
        }
        int face=x-s*radius;
        b.fill(face,y+1,z-1,face,y+3,z+1,air);
        for(int side=-1;side<=1;side+=2) {
            b.fill(face,y+1,z+side*2,face,y+3,z+side*2,timber);
            b.set(face,y+3,z+side*2,lantern);
            b.set(face,y+4,z+side,ivory);
        }
        b.set(face,y+4,z,glyph);
        b.set(face-s,y,z,braid);
        int neck=y+5+radius*2/3;
        b.line(x,neck,z,x+s,neck+2,z,0,body);
        b.line(x+s,neck+2,z,x+2*s,neck+2,z+1,0,body);
        b.set(x+2*s,neck+3,z+1,lantern);
        // The upper houses contain books and maps, the middle row is a textile
        // workshop and smithy, and the two lower dwellings share a dining court.
        BlockState station=y==6?(s<0?BOOKSHELF:CARTOGRAPHY_TABLE).getDefaultState()
            :y==3?(s<0?LOOM:SMITHING_TABLE).getDefaultState()
            :(s<0?CRAFTING_TABLE:CAULDRON).getDefaultState();
        int wall=x+s*(radius-2);
        b.fill(wall,y+1,z-2,wall,y+1,z+2,wood);
        b.set(wall,y+1,z,station);
        b.set(wall,y+2,z+2,lantern);
        b.set(wall,y+2,z-2,y==6?BOOKSHELF.getDefaultState():cloth);
        b.line(x-s,y+1,z+radius-2,x+s,y+1,z+radius-2,0,cap);
        b.line(x-s,y+1,z-radius+2,x+s,y+1,z-radius+2,0,cloth);
    }

    private void square() {
        if(!b.intersects(-8,-8,8,26))return;
        // A pearl over the market. The suspension is open on the sight line from
        // the bridge. The active marker sits on the far edge of the floor emblem.
        b.disc(0,0,0,4,braid);
        b.disc(0,0,0,3,tile);
        b.disc(0,0,0,1,glyph);
        b.set(0,1,3,b.trim());
        for(int s=-1;s<=1;s+=2) {
            b.set(3*s,0,0,lantern);
            b.set(4*s,0,-4,lantern);
            b.fill(4*s,1,3,4*s,2,3,timber);
            b.set(4*s,3,3,lantern);
            for(int t=-1;t<=1;t+=2) {
                b.line(s*2,10,t*2,s*4,15,t*4,0,braid);
                b.line(s*4,15,t*4,s*8,22,t*8,0,braid);
                b.set(s*4,15,t*4,lantern);
            }
        }
        for(int y=8;y<=14;y++) {
            int r=y==8||y==14?1:y==9||y==13?2:3;
            b.disc(0,y,0,r,y==8||y==14?braid:honey);
            if(y>8 && y<14)b.disc(0,y,0,r-1,pearl);
        }
        b.set(0,7,0,lantern);
        b.set(0,0,-4,lantern);

        // Recessed seats on the top landing overlook the two market stalls.
        for(int s=-1;s<=1;s+=2) {
            b.line(s*3,4,15,s*3,7,18,0,braid);
            b.fill(s*3,7,18,s*3,7,24,braid);
            b.set(s*3,8,18,lantern);
            b.fill(s*3,8,24,s*3,11,24,ivory);
            b.set(s*3,12,24,lantern);
            b.line(s*3,11,24,0,14,24,0,ivory);
            b.line(s*2,7,24,s*2,7,26,0,cloth);
        }
        b.fill(-1,7,26,1,10,26,braid);
        b.set(0,9,25,glyph);
        b.set(0,10,25,lantern);
    }
}
