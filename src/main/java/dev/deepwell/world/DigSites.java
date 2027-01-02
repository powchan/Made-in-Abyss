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
        int profile=site.deposit(seed);
        long wear=Noise.hash(seed+6139,site.x(),site.y(),site.z());
        int side=(wear&1)==0?1:-1;
        // A local fragment, not an intact building. Keep both approach lanes
        // open. Don't attach blocks that would need scheduled water or AI ticks.
        switch(profile){
            case 1 -> { // Flooring and the last corner of a wall
                Block brick=layer.ordinal()<3?STONE_BRICKS:DEEPSLATE_BRICKS;
                Block worn=layer.ordinal()<3?CRACKED_STONE_BRICKS:CRACKED_DEEPSLATE_BRICKS;
                for(int x=-3;x<=3;x++)for(int z=-1;z<=2;z++)
                    if((Noise.hash(wear,x,0,z)&3)!=0)put(x,0,z,(x+z)%2==0?worn:brick);
                for(int i=-1;i<3;i++){
                    put(side*i,0,-1,brick);
                    if((wear&(4<<(i+1)))==0||i==2)put(side*i,1,-1,worn);
                }
                put(2*side,2,-1,brick);
            }
            case 2 -> { // Encased in roots, or a mineral cast of the same roots
                boolean live=layer.ordinal()<4;
                Block root=live?DARK_OAK_WOOD:SMOOTH_BASALT;
                for(int i=-3;i<=3;i++){
                    int z=i<0?0:2;
                    put(i,0,z,root);
                    if(i*side>=2){put(i,1,z,root);if(i*side==3)put(i,2,z,root);}
                    if((wear&(1L<<(12+i)))!=0)put(i,0,3-z,live?ROOTED_DIRT:CALCITE);
                }
                put(0,0,1,root);
                put(-side,0,1,live?MOSS_BLOCK:AMETHYST_BLOCK);
            }
            case 3 -> { // Cold hearth, worn canvas and one end of a camp
                put(0,0,-1,BLACKSTONE);
                put(-1,0,-1,TUFF);put(1,0,-1,TUFF);
                put(0,0,0,BASALT);
                put(0,1,-1,POLISHED_BLACKSTONE_BRICK_SLAB);
                for(int x=-1;x<=2;x++){
                    int z=2+(x>0?1:0);
                    put(x*side,0,z,x==1?GRAY_WOOL:BROWN_WOOL);
                }
                put(3*side,0,0,SPRUCE_PLANKS);
                put(3*side,1,0,STRIPPED_SPRUCE_LOG);
            }
            default -> {}
        }
        var patch=bed(layer).getDefaultState().with(DigBlock.DEPOSIT,profile);
        put(-2,0,1,patch);
        put(2,0,1,patch.with(DigBlock.MOON,true));
    }
}
