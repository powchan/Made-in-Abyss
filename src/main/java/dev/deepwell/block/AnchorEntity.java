package dev.deepwell.block;

import dev.deepwell.Content;
import java.util.UUID;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.util.math.BlockPos;

/** Pairing is bidirectional and identified by the original gate, including Y. */
public final class AnchorEntity extends BlockEntity {
    private BlockPos partner;
    private UUID driller;

    public AnchorEntity(BlockPos pos, BlockState state) { super(Content.GATE_TYPE, pos, state); }
    public BlockPos partner() { return partner; }
    public UUID driller() { return driller; }
    public void pair(BlockPos other, UUID owner) {
        partner = other == null ? null : other.toImmutable();
        driller = owner;
        markDirty();
    }

    @Override public void readNbt(NbtCompound data) {
        super.readNbt(data);
        partner = data.contains("Partner", NbtElement.LONG_TYPE) ? BlockPos.fromLong(data.getLong("Partner")) : null;
        driller = data.containsUuid("Driller") ? data.getUuid("Driller") : null;
    }

    @Override protected void writeNbt(NbtCompound data) {
        super.writeNbt(data);
        if (partner != null) data.putLong("Partner", partner.asLong());
        if (driller != null) data.putUuid("Driller", driller);
    }
}
