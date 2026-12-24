package dev.deepwell.block;

import dev.deepwell.Content;
import dev.deepwell.field.FieldModel;
import java.util.concurrent.atomic.AtomicLongArray;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/** A non-ticking marker indexed by the owning chunk, never a global list. */
public final class RelayEntity extends BlockEntity {
    // Fixed-size revision stripes. A collision can only cause an extra rescan.
    // No reference to a chunk or server is stored here. Chunk IO can run off thread.
    private static final AtomicLongArray CHANGES = new AtomicLongArray(4096);
    private static int stripe(int x,int z) { return (x*31+z) & 4095; }
    public static long revision(int x,int z) { return CHANGES.get(stripe(x,z)); }
    private void changed() {
        if (world==null || !world.isClient)
            CHANGES.incrementAndGet(stripe(pos.getX()>>4,pos.getZ()>>4));
    }
    @Override public void markRemoved() { super.markRemoved(); changed(); }
    @Override public void cancelRemoval() { super.cancelRemoval(); changed(); }
    @Override public void setCachedState(BlockState state) {
        boolean update=getCachedState()!=state;
        super.setCachedState(state);
        if (update) changed();
    }

    private BlockState describedState;
    private FieldModel.Relay description;

    public RelayEntity(BlockPos pos, BlockState state) { super(Content.RELAY_TYPE, pos, state); }

    public FieldModel.Relay describe() {
        BlockState state = getCachedState();
        if (isRemoved() || !(state.getBlock() instanceof RelayBlock relay) || state.get(RelayBlock.POWERED)) return null;
        // Block states are immutable. Never retain a world, a list of neighbours
        // or a field value. Rotation invalidates only this marker's description.
        if (state != describedState) {
            description = new FieldModel.Relay(pos.getX(), pos.getY(), pos.getZ(),
                    FieldModel.Bearing.valueOf(state.get(RelayBlock.FACING).name()), relay.tall());
            describedState = state;
        }
        return description;
    }
}
