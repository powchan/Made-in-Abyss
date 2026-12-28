package dev.deepwell.world;

import com.mojang.serialization.Codec;
import dev.deepwell.Deepwell;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.world.ChunkRegion;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.source.BiomeAccess;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.Blender;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.chunk.VerticalBlockSample;
import net.minecraft.world.gen.noise.NoiseConfig;

import static dev.deepwell.world.Stratum.*;

/** Chunk-local, order-independent population. Never loads the adjacent chunk. */
public final class AbyssGenerator extends ChunkGenerator {
    public static final Codec<AbyssGenerator> CODEC = BiomeSource.CODEC.fieldOf("biome_source")
            .xmap(AbyssGenerator::new, AbyssGenerator::getBiomeSource).codec();

    public AbyssGenerator(BiomeSource source) { super(source); }
    @Override protected Codec<AbyssGenerator> getCodec() { return CODEC; }
    @Override public int getWorldHeight() { return HEIGHT; }
    @Override public int getMinimumY() { return MIN_Y; }
    @Override public int getSeaLevel() { return Landform.SEA_Y; }

    public static long seed(NoiseConfig noise) {
        return noise.getOrCreateRandomDeriver(Deepwell.TERRAIN).split(0, 0, 0).nextLong();
    }

    public static Landform land(NoiseConfig noise) { return new Landform(seed(noise)); }

    @Override
    public CompletableFuture<Chunk> populateNoise(Executor executor, Blender blender, NoiseConfig noise,
                                                  StructureAccessor structures, Chunk chunk) {
        long seed = seed(noise);
        return CompletableFuture.supplyAsync(() -> {
            var sections = chunk.getSectionArray();
            for (ChunkSection section : sections) section.lock();
            try {
                var land = new Landform(seed);
                var terrain = new RockPalette(seed);
                var scene = new Scenery(chunk, land, seed);
                var understory = new Understory(chunk, seed);
                BlockState[] column = new BlockState[HEIGHT];
                for (int lz = 0; lz < 16; lz++) {
                    for (int lx = 0; lx < 16; lx++) {
                        int x = chunk.getPos().getStartX() + lx;
                        int z = chunk.getPos().getStartZ() + lz;
                        var shape = land.column(x, z);
                        understory.remember(lx,lz,shape);
                        terrain.fill(shape, column);
                        for (int i = 0; i < HEIGHT; i++) {
                            BlockState state = column[i];
                            if (!state.isAir()) sections[i >> 4].setBlockState(lx, i & 15, lz, state, false);
                        }
                    }
                }
                scene.decorate();
                understory.populate();
                DigSites.generate(chunk, land, seed);
                SiteBuilder.generate(chunk,land,seed);
                NaturalSites.generate(chunk,land,seed);
                Heightmap.populateHeightmaps(chunk, EnumSet.of(Heightmap.Type.OCEAN_FLOOR_WG, Heightmap.Type.WORLD_SURFACE_WG));
                return chunk;
            } finally {
                for (ChunkSection section : sections) section.unlock();
            }
        }, executor);
    }

    @Override public int getHeight(int x, int z, Heightmap.Type type, HeightLimitView view, NoiseConfig noise) {
        long seed = seed(noise);
        var column = new Landform(seed).column(x, z);
        int y = column.topSurface();
        if (y < Landform.SEA_Y && column.basin() && type.getBlockPredicate().test(Blocks.WATER.getDefaultState()))
            y = Landform.SEA_Y;
        return y + 1;
    }

    @Override public VerticalBlockSample getColumnSample(int x, int z, HeightLimitView view, NoiseConfig noise) {
        long seed = seed(noise);
        BlockState[] states = new BlockState[HEIGHT];
        new RockPalette(seed).fill(new Landform(seed).column(x, z), states);
        return new VerticalBlockSample(MIN_Y, states);
    }

    @Override public void buildSurface(ChunkRegion region, StructureAccessor sa, NoiseConfig config, Chunk chunk) {}
    @Override public void carve(ChunkRegion region, long seed, NoiseConfig config, BiomeAccess biomes,
                                StructureAccessor sa, Chunk chunk, GenerationStep.Carver step) {}
    @Override public void populateEntities(ChunkRegion region) {}
    @Override public void getDebugHudText(List<String> text, NoiseConfig noise, BlockPos pos) {
        text.add("来自深渊 " + Stratum.at(pos.getY()).numeral + " / " + (Stratum.at(pos.getY())==Stratum.VORTEX?"15,500+":"~"+Transect.depth(pos.getY())) + " m");
    }
}
