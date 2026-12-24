package dev.deepwell.block;

import dev.deepwell.Content;
import dev.deepwell.field.FieldModel;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/** A non-ticking marker indexed by the owning chunk, never a global list. */
public final class RelayEntity extends BlockEntity {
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
