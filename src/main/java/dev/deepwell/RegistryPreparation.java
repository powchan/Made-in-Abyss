package dev.deepwell;

import io.netty.buffer.Unpooled;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.registry.RegistryAttributeHolder;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.s2c.config.DynamicRegistriesS2CPacket;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.registry.SerializableRegistries;
import net.minecraft.server.MinecraftServer;

/** Fabric dedicated servers on 1.20.2–1.20.4 only. */
public final class RegistryPreparation implements DedicatedServerModInitializer {
    @Override
    public void onInitializeServer() {
        ServerLifecycleEvents.SERVER_STARTED.register(RegistryPreparation::prepare);
    }

    private static void prepare(MinecraftServer server) {
        if (!server.isDedicated()) return;
        // The configuration packet in these releases shares a RegistryOps cache backed
        // by a HashMap. Two simultaneous first joins can both reach computeIfAbsent on
        // network workers. Populate the cache with the actual server registries once
        // on the server thread. No packet is sent or retained and normal sync still runs.
        long start = System.nanoTime();
        var scratch = new PacketByteBuf(Unpooled.buffer());
        try {
            // Fabric registry sync also lazily creates attribute holders in a shared map.
            // Use the public read-only lookup for each registry without changing flags.
            for (var registry : Registries.REGISTRIES) RegistryAttributeHolder.get(registry);
            Deepwell.LOG.info("Prepared Fabric registry attribute lookups: {}", Registries.REGISTRIES.size());
            var entries = SerializableRegistries.streamDynamicEntries(server.getCombinedDynamicRegistries());
            var snapshot = new DynamicRegistryManager.ImmutableImpl(entries).toImmutable();
            new DynamicRegistriesS2CPacket(snapshot).write(scratch);
            Deepwell.LOG.info("Prepared registry snapshot for concurrent joins: {} bytes in {} us",
                    scratch.readableBytes(), (System.nanoTime() - start) / 1000);
        } catch (RuntimeException e) {
            // Other mods may provide a registry codec that needs a live connection.
            Deepwell.LOG.warn("Could not prepare registry lookups at startup. Using normal login sync.", e);
        } finally {
            scratch.release();
        }
    }
}
