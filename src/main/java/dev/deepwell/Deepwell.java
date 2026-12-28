package dev.deepwell;

import dev.deepwell.block.GateTransfers;
import dev.deepwell.field.Expeditions;
import dev.deepwell.world.AbyssGenerator;
import dev.deepwell.world.DepthBiomes;
import net.fabricmc.api.ModInitializer;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Deepwell implements ModInitializer {
    public static final String ID = "deepwell";
    public static final Logger LOG = LoggerFactory.getLogger(ID);
    public static final RegistryKey<World> ABYSS = RegistryKey.of(RegistryKeys.WORLD, id("abyss"));
    public static final Identifier TERRAIN = id("terrain");
    public static final Identifier TELEMETRY = id("readout");
    public static final Identifier SCAN = id("scan");
    public static final Identifier GUIDE = id("guide");
    public static final Identifier JOURNAL = id("field_journal");

    public static Identifier id(String path) { return new Identifier(ID, path); }
    public static boolean inside(World world) { return world.getRegistryKey().equals(ABYSS); }

    @Override public void onInitialize() {
        ExpeditionSounds.init();
        Content.init();
        Registry.register(Registries.BIOME_SOURCE, id("depth"), DepthBiomes.CODEC);
        Registry.register(Registries.CHUNK_GENERATOR, id("abyss"), AbyssGenerator.CODEC);
        Expeditions.init(Tuning.load());
        GateTransfers.init();
        dev.deepwell.wild.Habitat.init();
        dev.deepwell.wild.FieldJournal.init();
        LOG.info("来自深渊 (deepwell) ready: seven strata, Y -384 to 287.");
    }
}
