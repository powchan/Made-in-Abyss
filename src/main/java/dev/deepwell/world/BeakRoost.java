package dev.deepwell.world;

import dev.deepwell.explore.Catalog;
import net.minecraft.block.LeavesBlock;
import net.minecraft.util.math.BlockPos;

import static net.minecraft.block.Blocks.*;

/** One recognizable perch on each of the four approaches. These coordinates
 * select habitat, never a delivery target. A moved nest works just as well. */
public final class BeakRoost {
    private BeakRoost(){}
    private static int faultV(){return Transect.passV(-44)+3;}
    public static BlockPos marker(Landmark f){
        return switch(f.layer()){
            case RIM -> f.point(30,230,-59);
            case FOREST -> f.point(7,114,-51);
            case FAULT -> f.point(-44,Transect.passY(-44)+3,faultV());
            case GOBLETS -> f.point(12,Transect.gardenY(12,-58)+4,-58);
            default -> null;
        };
    }
    static void build(SiteBuilder b,Stratum layer){
        switch(layer){
            case RIM -> {
                if(!b.intersects(28,-60,32,-54))return;
                b.disc(30,225,-57,2,TUFF.getDefaultState());
                b.disc(30,226,-57,2,MOSS_BLOCK.getDefaultState());
                b.fill(29,227,-60,31,232,-56,AIR);
                b.fill(30,227,-56,30,233,-56,OAK_WOOD);
                b.fill(30,229,-59,30,229,-56,OAK_WOOD);
                b.set(30,228,-57,OAK_WOOD);
                b.fill(29,231,-56,31,231,-56,OAK_WOOD);
                b.disc(30,232,-56,2,AZALEA_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT,true));
                b.disc(30,233,-56,1,FLOWERING_AZALEA_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT,true));
                b.set(30,230,-59,dev.deepwell.explore.BeakNest.wild());
            }
            case FOREST -> {
                if(!b.intersects(5,-53,10,-49))return;
                b.fill(5,113,-52,9,116,-50,AIR);
                b.fill(10,108,-52,10,114,-51,Catalog.LOG);
                b.fill(7,113,-51,10,113,-51,Catalog.LOG);
                b.set(9,112,-51,Catalog.LOG);
                b.set(10,115,-51,MOSS_BLOCK);
                b.set(10,116,-51,AZALEA);
                b.set(7,114,-51,dev.deepwell.explore.BeakNest.wild());
            }
            case FAULT -> {
                int z=faultV(),y=Transect.passY(-44);
                if(!b.intersects(-45,z-1,-43,z+2))return;
                b.fill(-45,y+3,z-1,-43,y+5,z,AIR);
                b.fill(-44,y+2,z,-44,y+2,z+2,Catalog.ROOT);
                b.fill(-44,y+3,z+1,-44,y+6,z+1,Catalog.ROOT);
                b.set(-44,y+3,z,dev.deepwell.explore.BeakNest.wild());
            }
            case GOBLETS -> {
                if(!b.intersects(10,-60,15,-56))return;
                int y=Transect.gardenY(12,-58);
                b.fill(11,y+2,-59,13,y+6,-56,AIR);
                b.fill(14,y-6,-58,14,y+6,-58,JUNGLE_WOOD);
                b.fill(12,y+3,-58,14,y+3,-58,JUNGLE_WOOD);
                b.set(13,y+2,-58,JUNGLE_WOOD);
                b.fill(13,y+6,-58,15,y+6,-58,MOSS_BLOCK);
                b.set(14,y+7,-58,FLOWERING_AZALEA);
                b.set(12,y+4,-58,dev.deepwell.explore.BeakNest.wild());
            }
            default -> {}
        }
    }
}
