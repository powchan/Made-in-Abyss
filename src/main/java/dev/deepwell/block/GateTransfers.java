package dev.deepwell.block;

import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;

/** Only paired, unloaded destinations need a wait. All checks and world changes
 * stay on the server thread. A short, expiring ticket lets vanilla stream the
 * chunk while other players continue to tick. No reservation until arrival. */
public final class GateTransfers {
    private static final int LIMIT = 200;
    private static final ChunkTicketType<Integer> TICKET =
            ChunkTicketType.create("deepwell:gate", Integer::compare, 5);
    // Resolve simultaneous uses of a cold gate in click order, including a
    // legacy owner trying to close it just after a companion starts their descent.
    private static final Map<ServerPlayerEntity, Request> REQUESTS = new LinkedHashMap<>();
    enum Action { TRAVEL, SEAL }

    private GateTransfers() {}

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(GateTransfers::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> REQUESTS.remove(handler.player));
        ServerLifecycleEvents.SERVER_STOPPED.register(server ->
                REQUESTS.values().removeIf(r -> r.source.getServer() == server));
    }

    static boolean defer(ServerPlayerEntity player, ServerWorld source, AnchorEntity gate,
                         ServerWorld target, Action action) {
        Request previous = REQUESTS.get(player);
        BlockPos dest = AnchorBlock.destination(player, source, gate);
        if (previous != null && previous.action == action && previous.gate == gate
                && previous.dest.equals(dest)) return true;
        REQUESTS.remove(player);
        if (dest == null || !target.isInBuildLimit(dest) || !target.getWorldBorder().contains(dest)
                || loaded(target, dest)) return false;
        Request r = new Request(player, source, gate, target, dest, source.getServer().getTicks(), player.isSneaking(), action);
        REQUESTS.put(player, r);
        r.keepLoaded();
        return true;
    }

    private static boolean loaded(ServerWorld world, BlockPos p) {
        return world.getChunkManager().getWorldChunk(p.getX() >> 4, p.getZ() >> 4) != null;
    }

    private static void tick(MinecraftServer server) {
        if (REQUESTS.isEmpty()) return;
        // A teleport can itself fire world-change or disconnect handlers.
        for (Request r : REQUESTS.values().toArray(Request[]::new)) {
            if (r.source.getServer() != server || REQUESTS.get(r.player) != r) continue;
            int age = server.getTicks() - r.start;
            if (!r.valid()) {
                REQUESTS.remove(r.player);
            } else if (loaded(r.target, r.dest)) {
                REQUESTS.remove(r.player);
                if (r.action == Action.SEAL) {
                    // Recheck ownership and the live ledger after any earlier
                    // arrivals. The partner is already resident at this point.
                    AnchorBlock.seal(r.source, r.gate.getPos(), r.player);
                } else {
                    AnchorBlock.travel(r.player, r.source, r.gate, r.target, r.emergency);
                }
            } else if (age >= LIMIT) {
                REQUESTS.remove(r.player);
                AnchorBlock.warn(r.player, "unavailable");
            } else if (age > 0 && age % 3 == 0) {
                r.keepLoaded();
            }
        }
    }

    private record Request(ServerPlayerEntity player, ServerWorld source, AnchorEntity gate,
                           ServerWorld target, BlockPos dest, int start, boolean emergency, Action action) {
        void keepLoaded() {
            // Radius zero requests only the destination at FULL status.
            target.getChunkManager().addTicket(TICKET, new ChunkPos(dest), 0, player.getId());
        }

        boolean valid() {
            BlockPos pos = gate.getPos();
            return player.getWorld() == source && player.isAlive() && !player.isRemoved()
                    && !player.isDisconnected() && !player.isSpectator()
                    && source.getServer().getPlayerManager().getPlayer(player.getUuid()) == player
                    && player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(pos))
                            <= ServerPlayNetworkHandler.MAX_BREAK_SQUARED_DISTANCE
                    && !gate.isRemoved() && loaded(source, pos) && source.getBlockEntity(pos) == gate
                    && dest.equals(AnchorBlock.destination(player, source, gate)) && target.getWorldBorder().contains(dest)
                    && (action != Action.SEAL || (AnchorBlock.holdingCompass(player)
                        && player.canModifyBlocks() && player.canModifyAt(source, pos)
                        && source.getWorldBorder().contains(pos)));
        }
    }
}
