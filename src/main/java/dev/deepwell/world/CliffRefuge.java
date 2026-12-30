package dev.deepwell.world;

import dev.deepwell.depth.Garden;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.CavePlant;
import dev.deepwell.explore.PotBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;

import static java.lang.Math.abs;
import static net.minecraft.block.Blocks.*;

/** A bent tree cradles a small infirmary. The front is hidden by an outlying root. */
final class CliffRefuge {
    private final SiteBuilder b;
    private final BlockState beam, floor, slab, shade, leaves, lamp, bark, cloth, rope, herb, bud, bloom;
    private final BlockState moss=MOSS_BLOCK.getDefaultState(), air=AIR.getDefaultState();

    static void build(SiteBuilder b) {
        var tree=new CliffRefuge(b);
        tree.boughs();
        tree.approach();
        tree.apothecary();
        tree.balcony();
        tree.infirmary();
        RefugeSpring.build(b);
    }

    private CliffRefuge(SiteBuilder b) {
        this.b=b;
        beam=DARK_OAK_WOOD.getDefaultState();
        floor=b.mat("planks");
        slab=b.mat("wood_slab");
        shade=SPRUCE_PLANKS.getDefaultState();
        bark=b.mat("stripped_wood");
        cloth=b.mat("weave");
        lamp=b.mat("lamp");
        rope=Catalog.ROPE.getDefaultState();
        leaves=b.mat("leaves").with(LeavesBlock.PERSISTENT,true);
        herb=b.mat("herb").with(Garden.RIPE,true);
        bud=Catalog.BULB.getDefaultState().with(CavePlant.RIPE,true);
        bloom=Catalog.FLOWER.getDefaultState().with(CavePlant.RIPE,true);
    }

    private void canopy(int x,int y,int z,int r) {
        b.disc(x,y-1,z,r-2,leaves);
        b.disc(x,y,z,r,leaves);
        b.disc(x-1,y+1,z+1,r-1,leaves);
        b.disc(x-1,y+2,z+1,r-3,FLOWERING_AZALEA_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT,true));
        for(int side=-1;side<=1;side+=2) {
            int edge=x+side*(r-1);
            b.fill(edge,y-3,z,edge,y-1,z,leaves);
            b.fill(edge-side,y-2,z+1,edge-side,y-1,z+1,leaves);
            b.set(edge,y-4,z,lamp);
        }
    }

    private void boughs() {
        // Offset the trunk behind the gable. Forks brace all three decks from below.
        b.disc(2,-8,12,10,b.mat("crag"));
        for(int h=-10;h<=19;h++) {
            int r=h<0?7:h<8?5:h<15?4:3;
            b.disc(h<9?2:0,h,12,r,beam);
        }
        for(int side=-1;side<=1;side+=2) {
            b.line(2,-5,12,side*18,-10,24,2,beam);
            b.line(0,-5,12,side*19,-3,1,2,beam);
            b.line(0,-5,10,side*6,-3,-6,2,beam);
            b.line(0,10,12,side*11,13,4,2,beam);
            b.line(side*11,13,4,side*18,16,1,1,beam);
            b.line(side*11,13,4,side*9,15,-9,1,beam);
            b.line(1,16,12,side*9,20,17,1,beam);
            canopy(side*18,16,1,8);
            canopy(side*10,16,-8,6);
            canopy(side*9,21,17,7);
            // The rope blocks hang from solid branches rather than unsupported foliage.
            b.fill(side*18,1,1,side*18,14,1,rope);
            b.fill(side*9,1,-8,side*9,13,-8,rope);
        }
        b.line(0,16,12,-2,21,0,2,beam);
        canopy(-1,22,7,9);
        canopy(3,20,-1,7);
        // Tall, cup-shaped flowers frame the gap beyond the balcony.
        giantCup(20,16,6);
        giantCup(-23,13,3);
        giantCup(15,-18,2);
    }

    private void giantCup(int x,int z,int y) {
        b.fill(x-1,-10,z-1,x+1,y-1,z+1,STRIPPED_JUNGLE_WOOD.getDefaultState());
        for(int h=0;h<4;h++) {
            b.disc(x,y+h,z,h+2,h==3?Catalog.CUP_SKIN.getDefaultState():cloth);
            if(h>0) b.disc(x,y+h,z,h+1,air);
        }
        b.set(x,y,z,Catalog.STEAM);
        b.disc(x,y+1,z,2,WATER.getDefaultState());
        b.disc(x,y+2,z,3,WATER.getDefaultState());
        b.set(x+2,y+1,z,lamp);
        for(int side=-1;side<=1;side+=2) {
            b.set(x+side*5,y+4,z,cloth);
            b.set(x,y+4,z+side*5,cloth);
        }
    }

    private void approach() {
        // The exposed lip connects the garden to the sheltered approach.
        b.disc(-18,-9,-23,4,b.mat("crag"));
        b.disc(-18,-8,-23,5,b.mat("crag"));
        b.fill(-21,-7,-25,-15,-2,-20,b.mat("crag"));
        b.disc(-18,-1,-23,7,b.mat("crag"));
        b.disc(-18,0,-23,7,moss);
        b.fill(-22,0,-28,-14,0,-28,beam);
        b.fill(-22,1,-28,-14,1,-28,bark);
        b.fill(-24,1,-26,-24,1,-20,bark);
        b.fill(-22,1,-18,-14,1,-18,bark);
        b.set(-22,2,-28,bud);
        b.set(-15,2,-18,bud);
        b.set(-20,1,-27,b.mat("nest"));
        b.fill(-14,0,-24,-6,0,-22,shade);
        b.fill(-14,0,-23,-6,0,-23,floor);
        // A five-wide dog-leg under an arch formed by the root and the cliff.
        b.line(-9,-10,-18,-8,5,-19,2,beam);
        b.line(-8,5,-19,-1,6,-21,2,beam);
        b.line(-1,6,-21,6,-8,-22,2,beam);
        canopy(-5,9,-20,6);
        b.fill(-2,0,-31,2,0,-23,shade);
        b.fill(-6,0,-26,2,0,-22,shade);
        b.fill(-6,0,-23,-2,0,-13,shade);
        b.fill(-6,0,-15,3,0,-11,shade);
        b.fill(-3,0,-11,3,0,-6,floor);
        b.fill(-1,0,-31,1,0,-24,floor);
        b.fill(-5,0,-25,0,0,-23,floor);
        b.fill(-5,0,-22,-3,0,-12,floor);
        b.fill(-3,0,-14,1,0,-12,floor);
        for(int z:new int[]{-29,-25,-17,-12,-8}) {
            int x=z==-25||z==-17?-4:0;
            b.fill(x-2,-1,z,x+2,-1,z,beam);
            for(int side=-1;side<=1;side+=2) {
                int p=x+side*2;
                b.fill(p,-3,z,p,1,z,beam);
                b.set(p,2,z,z==-17||z==-12?bloom:lamp);
            }
        }
        // Short rails leave both bends clear.
        b.fill(-2,1,-31,-2,1,-27,slab);
        b.fill(2,1,-31,2,1,-22,slab);
        b.fill(-6,1,-26,-6,1,-12,slab);
        b.fill(-6,1,-24,-6,1,-23,air);
        b.fill(-2,1,-21,-2,1,-16,slab);
        b.fill(-3,1,-10,-3,1,-7,slab);
        b.fill(3,1,-10,3,1,-7,slab);
        b.fill(-5,2,-21,-3,4,-21,air);
        b.set(-4,4,-21,lamp);
        b.set(-4,0,-21,b.mat("mosaic"));
        b.set(0,0,-13,b.mat("mosaic"));
    }

    private void apothecary() {
        // Two herb rows supply the extracting trough. The inner paths remain two blocks wide.
        b.fill(-23,-1,-7,-11,-1,7,beam);
        b.fill(-23,0,-7,-11,0,7,floor);
        b.fill(-11,0,-3,-7,0,3,floor);
        b.fill(-23,1,-7,-23,1,7,bark);
        b.fill(-22,1,-7,-11,1,-7,slab);
        b.fill(-22,1,7,-11,1,7,slab);
        for(int sign=-1;sign<=1;sign+=2) {
            int z=sign*4;
            b.fill(-22,0,z-1,-15,0,z+1,moss);
            b.fill(-21,1,z,-16,1,z,herb);
            b.set(-22,1,z,bud);
            b.set(-15,1,z,bud);
            for(int x:new int[]{-22,-15}) {
                b.fill(x,0,z+sign*2,x,4,z+sign*2,beam);
                b.set(x,3,z+sign*2,lamp);
            }
            b.fill(-22,5,z+sign*2,-15,5,z+sign*2,bark);
        }
        // Drying racks, broad strips of fabric over the outer rows.
        for(int x=-22;x<=-15;x++) {
            int h=(x&1)==0?5:6;
            b.fill(x,h,-5,x,h,-3,(x&1)==0?cloth:b.mat("glass"));
            b.fill(x,h,3,x,h,5,(x&1)==0?cloth:b.mat("glass"));
        }
        for(int x:new int[]{-22,-18,-15}) {
            b.fill(x,5,-6,x,5,6,beam);
            b.set(x,4,0,lamp);
        }
        b.set(-22,1,0,b.mat("workshop"));
        b.set(-22,1,1,CRAFTING_TABLE.getDefaultState());
        b.set(-22,1,-1,b.mat("cache"));
        b.set(-12,1,-6,b.mat("ward"));
    }

    private void balcony() {
        b.disc(16,-1,0,8,beam);
        b.disc(16,0,0,8,shade);
        b.disc(16,0,0,7,floor);
        b.fill(7,0,-3,12,0,3,floor);
        for(int side=-1;side<=1;side+=2) {
            b.fill(13,1,side*7,19,1,side*7,bark);
            b.fill(20,1,side*5,22,1,side*5,slab);
            b.set(19,2,side*7,lamp);
            b.set(14,2,side*7,bloom);
            b.set(15,2,side*7,bloom);
            b.set(16,2,side*7,bud);
        }
        b.fill(23,1,-3,23,1,3,slab);
        // A bowlful is left on the hearth. Players can supply a campfire in the gap below.
        b.fill(12,1,4,16,1,4,b.mat("bricks"));
        b.fill(12,1,3,16,1,3,b.mat("tiles"));
        b.set(14,1,3,air);
        b.set(14,2,3,Catalog.POT.getDefaultState().with(PotBlock.MEAL,4));
        b.set(12,2,3,Catalog.BENCH.getDefaultState());
        b.set(16,2,3,CRAFTING_TABLE.getDefaultState());
        b.fill(13,1,-4,17,1,-4,slab);
        b.fill(13,1,-5,17,1,-5,bark);
        b.fill(13,2,-5,17,2,-5,b.mat("carpet"));
    }

    private void infirmary() {
        // The main room is a hollow ribbed seedpod. A band of glass runs along its ridge.
        b.fill(-9,-1,-8,9,-1,7,beam);
        b.fill(-9,0,-8,9,0,7,floor);
        for(int side=-1;side<=1;side+=2) {
            b.fill(side*7,1,-6,side*7,5,6,bark);
            b.fill(side*7,2,-5,side*7,4,5,b.mat("glass"));
            b.fill(side*7,1,-1,side*7,4,1,air);
            for(int z:new int[]{-6,-2,2,6})b.fill(side*7,1,z,side*7,5,z,beam);
            b.fill(side*8,1,-6,side*8,1,-3,slab);
            b.fill(side*8,1,3,side*8,1,6,slab);
        }
        for(int x=-8;x<=8;x++) {
            int y=10-(x*x+5)/12;
            if(abs(x)<=6) {
                b.fill(x,1,-6,x,y-1,-6,bark);
                b.fill(x,1,6,x,y-1,6,shade);
                if(abs(x)>=3&&abs(x)<=5)b.fill(x,2,-6,x,4,-6,HONEYCOMB_BLOCK.getDefaultState());
            }
            b.fill(x,y,-8,x,y,7,abs(x)<2?b.mat("glass"):moss);
            if(abs(x)>=2)b.fill(x,y-1,-8,x,y-1,7,shade);
            for(int z:new int[]{-7,-2,2,7})b.set(x,y,z,beam);
            if(abs(x)==6) {
                b.set(x,y+1,-4,bloom);
                b.set(x,y+1,4,bloom);
            }
        }
        for(int sign=-1;sign<=1;sign+=2) {
            b.fill(sign*2,1,-7,sign*2,5,-7,beam);
            b.set(sign*2,3,-7,lamp);
            b.fill(sign*4,2,-6,sign*4,4,-6,YELLOW_STAINED_GLASS.getDefaultState());
            b.set(sign*4,1,-7,moss);
            b.set(sign*4,2,-7,bloom);
            b.fill(sign*5,1,2,sign*5,1,4,WHITE_WOOL.getDefaultState());
            b.set(sign*5,2,4,WHITE_CARPET.getDefaultState());
            b.fill(sign*6,1,5,sign*6,4,5,BOOKSHELF.getDefaultState());
            b.fill(sign*4,1,-4,sign*4,1,-3,slab);
            b.set(sign*4,1,1,lamp);
        }
        b.fill(-2,5,-7,2,5,-7,beam);
        b.fill(-1,1,-6,1,4,-6,air);
        b.fill(-2,1,4,2,1,5,bark);
        b.fill(-2,2,5,2,3,5,BOOKSHELF.getDefaultState());
        b.set(-2,2,4,b.mat("cap").with(Garden.RIPE,true));
        b.set(2,2,4,herb);
        b.set(0,2,4,lamp);
        b.fill(-1,0,-5,1,0,3,cloth);
        b.set(0,0,0,b.mat("mosaic"));
        b.set(0,1,3,b.trim());
    }
}
