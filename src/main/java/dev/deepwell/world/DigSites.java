package dev.deepwell.world;

import dev.deepwell.explore.CavePlant;
import dev.deepwell.explore.DigBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;

import static dev.deepwell.explore.Catalog.*;
import static dev.deepwell.explore.Catalog.BELL;
import static dev.deepwell.explore.Catalog.BRICKS;
import static net.minecraft.block.Blocks.*;

/** Small, hand-built landmarks. All writes stay in the locked chunk's 16x16 footprint. */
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
            if (site != null) new DigSites(chunk.getSectionArray(),site).build();
        }
    }
    private void put(int x,int dy,int z,BlockState state) {
        int y = site.y()+dy;
        sections[(y - Stratum.MIN_Y) >> 4].setBlockState(site.px(x,z) & 15, y & 15, site.pz(x,z) & 15, state,false);
    }
    private void put(int x,int y,int z,Block block) { put(x,y,z,block.getDefaultState()); }
    private void plant(int x,int z,Block block) { put(x,1,z,block.getDefaultState().with(CavePlant.RIPE,true)); }
    private void pillar(int x,int z,int height,Block block) {
        for (int h=1;h<=height;h++) put(x,h,z,block);
    }
    private void arch(int w, int h, int z, Block stone) {
        pillar(-w,z,h,stone); pillar(w,z,h,stone);
        for (int x=-w;x<=w;x++) put(x,h,z,Math.abs(x)==1 ? INLAY : stone);
        put(0,h-1,z,LAMP);
    }
    private void build() {
        Stratum layer = site.layer();
        Block base = switch(layer) {
            case RIM -> MOSSY_STONE_BRICKS;
            case FOREST -> PLANKS;
            case FAULT -> POLISHED_ANDESITE;
            case GOBLETS -> CALCITE;
            case SEA -> BRICKS;
            case CITY -> TILE;
            case VORTEX -> POLISHED_BLACKSTONE;
        };
        int radius = layer == Stratum.VORTEX ? 5 : 4;
        for (int x=-radius; x<=radius; x++) for (int z=-radius; z<=radius; z++) {
            int r2=x*x+z*z;
            if (r2 > radius * radius + 3) continue;
            for (int y=1; y<=6; y++) put(x,y,z,Blocks.AIR);
            boolean edge = r2 >= radius * radius - 2;
            put(x,0,z, edge ? (layer == Stratum.FOREST ? LOG : ENGRAVED) : base);
            if (r2 < 10 || (Math.abs(x) == 2 && Math.abs(z) == 2)) put(x,-1,z,base);
            if (Math.abs(x)==2 && Math.abs(z)==2) put(x,-2,z,base);
        }
        switch(layer) {
            case RIM -> {
                for (int i=-1;i<=1;i++) {
                    pillar(i*2,-2,i==0?3:2,PRAYER);
                    plant(i*2,-1,FLOWER);
                    plant(i*2,3,FLOWER);
                }
                put(0,4,-2,LAMP);
                put(0,1,0,ENGRAVED);
            }
            case FOREST -> {
                for (int x : new int[]{-3,3}) {
                    pillar(x,-2,5,LOG); pillar(x,2,5,LOG);
                    for (int z=-2;z<=2;z++) put(x,5,z,PLANKS);
                    for (int y=4;y>0;y--) put(x,y,0,ROPE);
                    plant(x,1,BUSH);
                }
                for (int x=-2;x<=2;x++) for (int z=-2;z<=2;z++) put(x,6-Math.abs(x)/2,z,PLANKS);
                put(0,5,0,LAMP);
                put(0,1,-2,BENCH);
            }
            case FAULT -> {
                for (int z : new int[]{-2,2}) {
                    arch(3,5,z,DEEPSLATE_TILES);
                    for (int x : new int[]{-2,2}) {
                        put(x,4,z,ROPE); put(x,3,z,ROPE);
                        put(x,2,z,COBWEB);
                    }
                }
                for (int z=-1;z<=1;z++) put(0,5,z,PLANKS);
                put(0,1,0,LOOM);
            }
            case GOBLETS -> {
                for (int x=-2;x<=2;x++) {
                    put(x,0,-2,WATER); put(x,-1,-2,CALCITE);
                    put(x,1,-3,PINK_CONCRETE);
                    plant(x,2,x%2==0 ? BULB : FLOWER);
                }
                for (int x: new int[]{-3,3}) {
                    pillar(x,-1,3,PINK_CONCRETE);
                    put(x,4,-1,LAMP);
                    plant(x,0,BULB);
                }
                put(0,1,0,POT);
            }
            case SEA -> {
                arch(3,5,-1,BRICKS);
                for (int x : new int[]{-3,3}) {
                    pillar(x,1,2,SALT_ROCK); put(x,1,2,SALT_ROCK);
                    put(x,3,1,SEA_LANTERN);
                }
                for (int z=-3;z<4;z++) put(0,0,z,BLUE_ICE);
                put(0,1,-2,ENGRAVED);
            }
            case CITY -> {
                arch(2,5,-2,TILE);
                for (int x : new int[]{-3,3}) {
                    pillar(x,0,3,INLAY); put(x,4,0,LAMP);
                    put(x,1,1,BRICKS);
                }
                put(0,1,0,SCALE);
                for (int i=-2;i<=2;i++) put(i,0,3,INLAY);
            }
            case VORTEX -> {
                for (int x : new int[]{-3,3}) for (int z : new int[]{-3,3}) {
                    pillar(x,z,4,CRYING_OBSIDIAN);
                    put(x,5,z,LAMP);
                }
                for (int i=-4;i<=4;i++) {
                    put(i,0,0,INLAY); put(0,0,i,INLAY);
                }
                put(0,1,0,BELL);
            }
        }
        put(-2,0,1,bed(layer).getDefaultState());
        put(2,0,1,bed(layer).getDefaultState().with(DigBlock.MOON,true));
    }
}
