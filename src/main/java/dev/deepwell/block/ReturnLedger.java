package dev.deepwell.block;

import java.util.HashMap;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;

/** Both the departure position and its matching landing belong to the explorer. */
public final class ReturnLedger extends PersistentState {
    private static final Type<ReturnLedger> TYPE = new Type<>(ReturnLedger::new, ReturnLedger::read, null);
    private final HashMap<UUID, BlockPos> arrivals = new HashMap<>();

    private final HashMap<UUID, BlockPos> origins = new HashMap<>();
    private final HashMap<Long, BlockPos> landings = new HashMap<>();

    public BlockPos origin(UUID id) { return origins.get(id); }
    public BlockPos landing(long cell) { return landings.get(cell); }

    public void rememberCompass(UUID id, BlockPos gate, BlockPos origin, long cell) {
        arrivals.put(id, gate.toImmutable());
        origins.put(id, origin.toImmutable());
        landings.put(cell, gate.toImmutable());
        markDirty();
    }

    public static ReturnLedger get(ServerWorld abyss) {
        return abyss.getPersistentStateManager().getOrCreate(TYPE, "deepwell_arrivals");
    }

    public BlockPos arrival(UUID id) { return arrivals.get(id); }

    public void remember(UUID id, BlockPos pos) {
        origins.remove(id);
        arrivals.put(id, pos.toImmutable());
        markDirty();
    }

    public void forget(UUID id) {
        origins.remove(id);
        if (arrivals.remove(id) != null) markDirty();
    }

    public boolean inUse(BlockPos pos) {
        return pos != null && arrivals.containsValue(pos);
    }

    private static ReturnLedger read(NbtCompound root) {
        ReturnLedger ledger = new ReturnLedger();
        NbtList data = root.getList("Arrivals", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < data.size(); i++) {
            NbtCompound entry = data.getCompound(i);
            if (entry.containsUuid("Explorer") && entry.contains("Gate", NbtElement.LONG_TYPE)) {
                UUID id = entry.getUuid("Explorer");
                ledger.arrivals.put(id, BlockPos.fromLong(entry.getLong("Gate")));
                if (entry.contains("Origin", NbtElement.LONG_TYPE))
                    ledger.origins.put(id, BlockPos.fromLong(entry.getLong("Origin")));
            }
        }
        NbtList sites = root.getList("CompassLandings", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < sites.size(); i++) {
            NbtCompound entry = sites.getCompound(i);
            if (entry.contains("Cell", NbtElement.LONG_TYPE) && entry.contains("Gate", NbtElement.LONG_TYPE))
                ledger.landings.put(entry.getLong("Cell"), BlockPos.fromLong(entry.getLong("Gate")));
        }
        return ledger;
    }

    @Override public NbtCompound writeNbt(NbtCompound root) {
        NbtList data = new NbtList();
        arrivals.forEach((id, pos) -> {
            NbtCompound entry = new NbtCompound();
            entry.putUuid("Explorer", id);
            entry.putLong("Gate", pos.asLong());
            BlockPos origin = origins.get(id);
            if (origin != null) entry.putLong("Origin", origin.asLong());
            data.add(entry);
        });
        root.put("Arrivals", data);
        NbtList sites = new NbtList();
        landings.forEach((cell, gate) -> {
            NbtCompound entry = new NbtCompound();
            entry.putLong("Cell", cell);
            entry.putLong("Gate", gate.asLong());
            sites.add(entry);
        });
        root.put("CompassLandings", sites);
        return root;
    }
}
