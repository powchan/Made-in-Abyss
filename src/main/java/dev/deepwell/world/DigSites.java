package dev.deepwell.world;

import dev.deepwell.explore.DigBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;

import static dev.deepwell.explore.Catalog.bed;
import static net.minecraft.block.Blocks.*;

/** Irregular exposed deposits. All writes stay in the locked chunk's 16x16 footprint. */
final class DigSites {
    private final ChunkSection[] sections;
    private final Prospect site;

    private DigSites(ChunkSection[] sections, Prospect site) {
        this.sections = sections;
        this.site = site;
    }
    static void generate(Chunk chunk, Landform land, long seed) {
        int cx = chunk.getPos().x, cz = chunk.getPos().z;
        for (Stratum layer : Stratum.values()) {
            var site = Prospect.plan(seed,land,cx,cz,layer);
            if (site != null) new DigSites(chunk.getSectionArray(),site).expose(seed);
        }
    }
    private void put(int x,int dy,int z,BlockState state) {
        int y = site.y()+dy;
        sections[(y - Stratum.MIN_Y) >> 4].setBlockState(site.px(x,z) & 15, y & 15, site.pz(x,z) & 15, state,false);
    }
    private void put(int x,int y,int z,Block block) { put(x,y,z,block.getDefaultState()); }
    private void expose(long seed) {
        Stratum layer = site.layer();
        Block base = switch(layer) {
            case RIM -> ROOTED_DIRT;
            case FOREST -> MOSS_BLOCK;
            case FAULT -> ANDESITE;
            case GOBLETS -> CALCITE;
            case SEA -> PACKED_ICE;
            case CITY -> TUFF;
            case VORTEX -> BLACKSTONE;
        };
        // The two brushable patches have stable whistle coordinates. Weathering
        // follows the seed, without stamping a building on every ledge.
        for (int x=-5;x<=5;x++) for (int z=-4;z<=5;z++) {
            long v=Noise.hash(seed+31,site.px(x,z),site.y(),site.pz(x,z));
            int d=x*x+2*(z-1)*(z-1);
            if(d>10+(v&15))continue;
            for(int h=1;h<=3;h++)put(x,h,z,AIR);
            Block patch=(v&48)==0? (layer==Stratum.SEA?BLUE_ICE:layer.ordinal()<2?COARSE_DIRT:STONE):base;
            put(x,0,z,patch);
            if(d<9 || (v&64)==0)put(x,-1,z,base);
            if(d<=4)put(x,-2,z,base);
        }
        put(-2,0,1,bed(layer).getDefaultState());
        put(2,0,1,bed(layer).getDefaultState().with(DigBlock.MOON,true));
    }
}
