package dev.deepwell.explore;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class GlowBlock extends Block {
    public static final MapCodec<GlowBlock> CODEC = createCodec(GlowBlock::new);
    public GlowBlock(Settings settings) { super(settings); }
    @Override public MapCodec<GlowBlock> getCodec() { return CODEC; }
    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return createCuboidShape(5,5,5,11,11,11);
    }
    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState old, boolean notify) {
        if (!world.isClient) world.scheduleBlockTick(pos, this, 20 * 90);
    }
    @Override public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        world.removeBlock(pos, false);
    }
}
