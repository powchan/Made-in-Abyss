package dev.deepwell.block;

import java.util.HashMap;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;

/** Wayfinding only. A physical gate always returns to its own partner. */
public final class ReturnLedger extends PersistentState {
    private static final Type<ReturnLedger> TYPE = new Type<>(ReturnLedger::new, ReturnLedger::read, null);
    private final HashMap<UUID, BlockPos> arrivals = new HashMap<>();

    public static ReturnLedger get(ServerWorld abyss) {
        return abyss.getPersistentStateManager().getOrCreate(TYPE, "deepwell_arrivals");
    }

    public BlockPos arrival(UUID id) { return arrivals.get(id); }

    public void remember(UUID id, BlockPos pos) {
        arrivals.put(id, pos.toImmutable());
        markDirty();
    }

    public void forget(UUID id) {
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
            if (entry.containsUuid("Explorer") && entry.contains("Gate", NbtElement.LONG_TYPE))
                ledger.arrivals.put(entry.getUuid("Explorer"), BlockPos.fromLong(entry.getLong("Gate")));
        }
        return ledger;
    }

    @Override public NbtCompound writeNbt(NbtCompound root) {
        NbtList data = new NbtList();
        arrivals.forEach((id, pos) -> {
            NbtCompound entry = new NbtCompound();
            entry.putUuid("Explorer", id);
            entry.putLong("Gate", pos.asLong());
            data.add(entry);
        });
        root.put("Arrivals", data);
        return root;
    }
}
