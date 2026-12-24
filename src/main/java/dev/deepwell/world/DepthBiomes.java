package dev.deepwell.world;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;

/** Biome sampling uses quart coordinates. The gameplay boundary uses exact block Y. */
public final class DepthBiomes extends BiomeSource {
    public static final Codec<DepthBiomes> CODEC = Biome.REGISTRY_CODEC.listOf()
            .fieldOf("strata").xmap(DepthBiomes::new, b -> b.strata).codec();
    private final List<RegistryEntry<Biome>> strata;

    private DepthBiomes(List<RegistryEntry<Biome>> strata) {
        if (strata.size() != Stratum.values().length) throw new IllegalArgumentException("Expected seven biomes");
        this.strata = List.copyOf(strata);
    }

    @Override protected Codec<? extends BiomeSource> getCodec() { return CODEC; }
    @Override protected Stream<RegistryEntry<Biome>> biomeStream() { return strata.stream(); }

    @Override
    public RegistryEntry<Biome> getBiome(int x, int y, int z, MultiNoiseUtil.MultiNoiseSampler sampler) {
        return strata.get(Stratum.at(y * 4).ordinal());
    }
}
