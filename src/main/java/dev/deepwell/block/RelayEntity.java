package dev.deepwell.block;

import dev.deepwell.Content;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/** Empty compatibility shell for old chunks. No tick, index or field effect. */
public final class RelayEntity extends BlockEntity {
    public RelayEntity(BlockPos pos, BlockState state) { super(Content.RELAY_TYPE, pos, state); }
}
