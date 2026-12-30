package dev.deepwell.world;

import dev.deepwell.explore.Catalog;
import net.minecraft.block.BlockState;

import static java.lang.Math.abs;
import static java.lang.Math.round;
import static java.lang.Math.sqrt;
import static net.minecraft.block.Blocks.*;

/** A black ring fort built around a well. Its observation galleries are below the waterline. */
final class LastDive {
    private final SiteBuilder b;
    private final BlockState tile, seam, cold, light, wall, crest;
    private final BlockState basalt=POLISHED_BLACKSTONE_BRICKS.getDefaultState();
    private final BlockState iron=POLISHED_DEEPSLATE.getDefaultState();
    private final BlockState black=DEEPSLATE_TILES.getDefaultState();
    private final BlockState clear=GLASS.getDefaultState();
    private final BlockState blue=CYAN_STAINED_GLASS.getDefaultState();
    private final BlockState brass=WAXED_CUT_COPPER.getDefaultState();
    private final BlockState air=AIR.getDefaultState();

    static void build(SiteBuilder b) {
        var fort=new LastDive(b);
        fort.outerRing();
        fort.rotunda();
        for(int side=-1;side<=1;side+=2) {
            fort.laboratory(side);
            fort.pool(side);
        }
        fort.capsule();
        fort.entrance();
    }

    private LastDive(SiteBuilder b) {
        this.b=b;
        tile=b.mat("tiles");
        seam=b.mat("mosaic");
        cold=b.mat("glass");
        light=b.mat("lamp");
        wall=b.mat("bricks");
        crest=b.mat("glyph");
    }

    // Use horizontal runs rather than polar samples. Even the smallest circles have no corner gaps.
    private void ring(int cx,int y,int cz,int outer,int width,BlockState material) {
        int inner=outer-width;
        for(int dz=-outer;dz<=outer;dz++) {
            int z=cz+dz;
            int end=(int)round(sqrt(outer*outer-dz*dz));
            if(abs(dz)>inner)b.fill(cx-end,y,z,cx+end,y,z,material);
            else {
                int cut=1+(int)round(sqrt(inner*inner-dz*dz));
                if(cut<=end) {
                    b.fill(cx-end,y,z,cx-cut,y,z,material);
                    b.fill(cx+cut,y,z,cx+end,y,z,material);
                }
            }
        }
    }

    private void outerRing() {
        ring(0,-2,0,28,7,black);
        ring(0,-1,0,28,7,iron);
        ring(0,0,0,28,7,basalt);
        ring(0,0,0,25,1,seam);
        ring(0,1,0,28,2,iron);
        ring(0,2,0,28,1,wall);
        // Tall pylons mark the path from the lower entry to the winch.
        for(int side=-1;side<=1;side+=2) {
            for(int sign=-1;sign<=1;sign+=2) {
                int x=side*16,z=sign*19;
                int height=sign<0?14:20;
                b.disc(x,-8,z,5,basalt);
                b.fill(x-3,-9,z-3,x+3,-2,z+3,black);
                b.fill(x-2,1,z-2,x+2,height,z+2,black);
                for(int px:new int[]{x-2,x+2}) {
                    b.fill(px,1,z-2,px,height+1,z-2,iron);
                    b.fill(px,1,z+2,px,height+1,z+2,iron);
                }
                b.fill(x,2,z-2*sign,x,height-1,z-2*sign,light);
                b.fill(x,3,z+2*sign,x,height-1,z+2*sign,cold);
                for(int h:new int[]{4,height-3,height})b.disc(x,h,z,4,h==height-3?brass:basalt);
                b.disc(x,height+1,z,3,iron);
                b.disc(x,height+2,z,2,light);
                b.disc(x,height+3,z,1,black);
                b.set(x,height+4,z,crest);
                // The bypass sits inside the pylons, so neither tower closes the circuit.
                int l=side<0?-19:9;
                b.fill(l,-1,z-3,l+10,-1,z+3,basalt);
                b.fill(l,0,z-3,l+10,0,z+3,iron);
                b.fill(l+4,0,z,l+6,0,z,light);
                b.fill(side*12,0,z-2,side*12,0,z+2,tile);
                b.fill(side*12,1,z-4,side*12,3,z+4,air);
            }
            // Long trusses hold a broken crown over the two halves of the fort.
            b.line(side*16,13,-19,side*25,11,-6,1,iron);
            b.line(side*25,11,-6,side*25,11,6,1,iron);
            b.line(side*25,11,6,side*16,19,19,1,iron);
            for(int z:new int[]{-6,6}) {
                b.fill(side*25,1,z,side*25,10,z,basalt);
                b.set(side*25,7,z,light);
            }
        }
        ring(0,11,0,26,2,basalt);
        ring(0,12,0,26,1,brass);
    }

    private void rotunda() {
        b.disc(0,-6,0,9,basalt);
        b.disc(0,-5,0,10,iron);
        for(int h=-4;h<0;h++)b.disc(0,h,0,11,black);
        b.disc(0,0,0,11,tile);
        ring(0,0,0,8,2,iron);
        ring(0,0,0,6,1,seam);
        for(int h=1;h<=8;h++) {
            ring(0,h,0,10,2,h<3||h>6?black:blue);
            if(h==1||h==6||h==8)ring(0,h,0,11,1,h==6?brass:iron);
        }
        for(int h=0;h<6;h++) {
            int r=10-h;
            ring(0,9+h,0,r,3,(h&1)==0?basalt:iron);
        }
        b.disc(0,14,0,4,cold);
        ring(0,15,0,5,2,brass);
        ring(0,16,0,4,1,light);
        for(int side=-1;side<=1;side+=2) {
            for(int sign=-1;sign<=1;sign+=2) {
                int x=side*6,z=sign*6;
                b.fill(x,1,z,x,9,z,iron);
                b.set(x,4,z,light);
                b.line(x,9,z,side*3,14,sign*3,0,light);
            }
        }
        b.fill(-2,1,-11,2,5,11,air);
        b.fill(-11,1,-1,11,4,1,air);
        b.fill(-1,0,-10,1,0,11,iron);
        for(int z:new int[]{-8,-5,-2,2,6,9})b.set(0,0,z,light);
        // The reader is freestanding, so the aisle to the capsule splits around it.
        b.set(0,0,0,crest);
        b.set(0,0,3,brass);
        b.set(0,1,3,b.trim());
        b.fill(-1,9,3,1,9,3,iron);
        b.fill(0,10,3,0,13,3,iron);
        b.set(0,8,3,light);
    }

    private void laboratory(int side) {
        int x=side*5;
        b.fill(x-1,1,-5,x+1,1,-3,wall);
        b.fill(x-1,2,-5,x+1,5,-5,blue);
        b.fill(x-1,5,-5,x+1,5,-4,iron);
        b.set(x,4,-5,light);
        b.set(x-side,2,-3,side<0?Catalog.BENCH.getDefaultState():Catalog.STONE_LIGHT.getDefaultState());
        b.set(x+side,2,-3,side<0?CRAFTING_TABLE.getDefaultState():Catalog.POT.getDefaultState());
        b.set(x,2,-4,(side<0?WATER_CAULDRON:CAULDRON).getDefaultState());
        b.fill(x-1,1,3,x+1,1,5,wall);
        b.fill(x-1,2,5,x+1,4,5,BOOKSHELF.getDefaultState());
        b.set(x-side,2,3,side<0?BOOKSHELF.getDefaultState():Catalog.SALT_ROCK.getDefaultState());
        b.set(x+side,2,3,light);
        b.set(x,2,4,side<0?Catalog.FLOE.getDefaultState():AMETHYST_BLOCK.getDefaultState());
    }

    private void pool(int side) {
        // Solid walls and an unbroken bottom enclose all sources. Ice is only used as a specimen.
        int x=18*side;
        b.fill(x-7,-6,-9,x+7,-5,9,black);
        b.fill(x-7,-4,-9,x+7,-1,9,basalt);
        b.fill(x-7,0,-9,x+7,0,9,wall);
        b.fill(x-5,-4,-7,x+5,-1,7,WATER.getDefaultState());
        b.fill(x-5,0,-7,x+5,0,7,air);
        for(int z:new int[]{-6,-3,0,3,6}) {
            b.set(x,-5,z,light);
            b.set(x-4,-5,z,cold);
            b.set(x+4,-5,z,cold);
        }
        b.fill(side*12,-4,-4,side*12,-1,4,clear);
        // The bridge crosses the surface. Players can climb out from either end of the tank.
        b.fill(x-6,0,-1,x+6,0,1,clear);
        b.fill(x-6,0,0,x+6,0,0,seam);
        for(int sign=-1;sign<=1;sign+=2) {
            for(int i=0;i<3;i++)b.fill(x-2,-4,(7-i)*sign,x+2,-1-i,(7-i)*sign,wall);
            b.set(x,0,sign*8,light);
        }
        // A four-step stair drops into a dry gallery behind the inboard glass.
        int g=side*10;
        b.fill(g-1,-5,-10,g+1,-5,5,iron);
        b.fill(g-1,-3,-6,g+1,-1,4,air);
        b.fill(g-1,-4,-6,g+1,-4,4,iron);
        b.fill(g-1,0,-10,g+1,0,-6,tile);
        for(int i=0;i<4;i++) {
            int z=-9+i;
            b.fill(g-1,-4,z,g+1,-i-1,z,wall);
            b.fill(g-1,-i,z,g+1,3,z,air);
        }
        // Close the outer edges around the lower walk and light it from beneath.
        b.fill(side*8,-4,-9,side*8,-1,4,iron);
        b.fill(g-1,-4,5,g+1,-1,5,basalt);
        b.fill(g-1,-4,-10,g+1,-1,-10,basalt);
        for(int z:new int[]{-4,0,4})b.set(g,-4,z,light);
        b.fill(g-1,0,-5,g+1,0,-2,iron);
        b.fill(g-1,0,2,g+1,0,5,iron);
        b.fill(g-1,0,-1,g+1,0,1,tile);
        // The public deck is kept clean. A few older patches survive in
        // the dry gallery under it, on the wall side opposite the glass.
        for(int n=0;n<=3;n++){
            int u=side*9,v=-3+n*2;
            b.set(u,-4,v,tile);
            b.set(u,-3,v,Catalog.PAVING.getDefaultState().with(dev.deepwell.explore.OldPaving.MEND,side<0?n:3-n));
        }
        // This high path connects the mouth of the gallery to the entrance deck and both pylons.
        b.fill(g-3,-1,-16,g+3,-1,-11,black);
        b.fill(g-3,0,-16,g+3,0,-11,iron);
        b.fill(x-4,-1,-16,x+4,-1,-10,black);
        b.fill(x-4,0,-16,x+4,0,-10,tile);
        b.fill(x-5,-1,10,x+5,-1,16,black);
        b.fill(x-5,0,10,x+5,0,16,tile);
        b.set(g,0,-11,light);
        b.set(g,1,-12,crest);
        b.set(x+3*side,1,-12,PACKED_ICE.getDefaultState());
        b.fill(x+3*side,2,-12,x+3*side,3,-12,blue);
        b.set(x+3*side,4,-12,light);
    }

    /** A water-filled chamber under the installation. It is closed above
     * and below, including along chunk edges. The glass shaft is cut last. */
    private void submerged(int z){
        if(!b.intersects(-15,z-15,15,z+14))return;
        for(int u=Math.max(-15,b.left);u<=Math.min(15,b.right);u++)
            for(int v=Math.max(z-15,b.front);v<=Math.min(z+14,b.back);v++){
                double d=Math.hypot(u,v-z);
                if(d>14.6)continue;
                double ridge=Math.sin(.48*u+.1*v)+Math.cos(.57*v-.2*u);
                int bottom=-37+(int)round(1.3*ridge+Math.max(0,d-10)*.75);
                int ceiling=-11-(int)round(Math.max(0,2-ridge)+Math.max(0,d-8)*.7);
                b.fill(u,-40,v,u,-9,v,basalt);
                if(d>12.7)continue;
                b.fill(u,-39,v,u,bottom,v,PACKED_ICE);
                b.fill(u,bottom+1,v,u,ceiling-1,v,WATER);
                b.fill(u,ceiling,v,u,-9,v,BLUE_ICE);
                if(d>8.4&&d<11.2&&ridge>.82)b.fill(u,bottom-1,v,u,bottom+2,v,Catalog.FLOE);
                if((u*u+v*7)%31==0 && d>6)b.set(u,ceiling,v,SEA_LANTERN);
                if((u*17-v*3)%41==0 && d>5)b.set(u,bottom,v,SEA_LANTERN);
            }
        // The split ribs, ice and old masonry slide by at window height.
        for(int side:new int[]{-1,1}){
            for(int i=0;i<5;i++){
                int v=z-7+3*i,p=side*(7+(i%2)),h=-27+i*2;
                b.line(p,-36,v,p+2*side,h-3,v+1,0,BONE_BLOCK.getDefaultState());
                b.line(p+2*side,h-3,v+1,p,h,v+2,0,BONE_BLOCK.getDefaultState());
                b.line(p,h,v+2,p-2*side,h+1,v+1,0,CALCITE.getDefaultState());
            }
            for(int i=-2;i<=2;i++) {
                int u=i*3,v=z+side*9,h=-33+(i+2)*3;
                b.fill(u,-38,v,u,h,v,BONE_BLOCK);
                b.line(u,h,v,u+2,h+2,v-side,0,CALCITE.getDefaultState());
                b.set(u+2,h+3,v-side,SEA_LANTERN);
                if(i%2==0)b.fill(u,-21+Math.abs(i),v+side,u,-11,v+side,BLUE_ICE);
            }
            b.fill(side*5,-38,z-5,side*5,-9,z-5,iron);
            b.fill(side*5,-38,z+5,side*5,-9,z+5,iron);
            for(int v:new int[]{z-5,z+5})for(int h=-35;h<=-13;h+=7){
                b.set(side*5,h,v,brass);
                b.set(side*5,h+1,v,light);
            }
        }
    }

    private void capsule() {
        // A suspended, walk-in diving bell above a glass-bottomed shaft.
        int z=17;
        for(int i=0;i<=6;i++)ring(0,-8+i,z,2+i,2,(i&1)==0?iron:light);
        b.disc(0,-8,z,1,light);
        ring(0,-1,z,8,3,black);
        ring(0,0,z,8,3,iron);
        b.disc(0,0,z,5,clear);
        ring(0,0,z,5,1,brass);
        ring(0,0,z,3,1,light);
        for(int h=1;h<=9;h++) {
            int r=h<6?6:h<8?5:4;
            ring(0,h,z,r,2,h>=2&&h<=5?cold:h==7?brass:basalt);
        }
        b.disc(0,10,z,4,iron);
        b.disc(0,11,z,3,brass);
        b.disc(0,12,z,2,light);
        b.fill(-1,13,z-1,1,20,z+1,black);
        for(int side=-1;side<=1;side+=2) {
            for(int direction=-1;direction<=1;direction+=2) {
                int x=side*4,p=z+direction*4;
                b.fill(x,1,p,x,6,p,iron);
                b.line(x,7,p,side,10,z+direction,0,light);
            }
            b.line(0,19,z,side*16,19,z+2,1,iron);
            b.line(0,18,z,side*15,12,z+2,0,brass);
            b.set(side*4,1,z,crest);
        }
        b.fill(-1,1,10,1,4,24,air);
        b.fill(-2,0,9,2,0,12,tile);
        b.fill(-2,0,22,2,0,25,tile);
        // A sealed glass well with a breakwater just inside the sixth
        // layer. The bell and all of its occupants ride the full descent.
        submerged(z);
        b.fill(-3,-45,z-3,3,-1,z+3,clear);
        b.fill(-2,-43,z-2,2,-1,z+2,air);
        b.fill(-2,-44,z-2,2,-44,z+2,WATER);
        for(int h=-40;h<0;h+=8)for(int i:new int[]{-3,3}) {
            b.fill(i,h,z-2,i,h,z+2,brass);
            b.set(i,h,z,light);
        }
        b.fill(-2,-45,z-23,2,-44,z-3,basalt);
        b.fill(-2,-43,z-23,2,-40,z-3,air);
        for(int i=4;i<=22;i+=6) {
            b.set(-2,-43,z-i,light);b.set(2,-43,z-i,light);
        }
        b.fill(-1,0,z-1,1,0,z+1,Catalog.HATCH);
        b.set(0,0,z,Catalog.CRADLE);
    }

    private void entrance() {
        b.fill(-3,-1,-31,3,-1,-9,black);
        b.fill(-3,0,-31,3,0,-9,iron);
        b.fill(-2,1,-31,2,5,-9,air);
        b.fill(-1,0,-31,1,0,-9,tile);
        b.fill(-11,0,-15,11,0,-11,iron);
        b.fill(-11,0,-14,11,0,-12,tile);
        for(int z=-30;z<=-9;z+=3)b.set(0,0,z,light);
        for(int side=-1;side<=1;side+=2) {
            int x=side*4;
            b.fill(x,1,-25,x,8,-25,iron);
            b.fill(x,1,-19,x,8,-19,iron);
            b.fill(x,7,-25,x,8,-19,black);
            b.fill(x,2,-26,x,6,-26,light);
            b.fill(side*3,1,-31,side*3,1,-26,wall);
            b.fill(side*3,1,-21,side*3,1,-16,wall);
            b.fill(-5,0,-20,5,0,-18,iron);
            b.set(side*3,1,-17,light);
            b.set(side*3,1,-23,crest);
        }
        for(int z:new int[]{-25,-19}) {
            b.fill(-5,8,z,5,9,z,basalt);
            b.fill(-3,7,z,3,7,z,brass);
            b.set(0,6,z,light);
        }
    }
}
