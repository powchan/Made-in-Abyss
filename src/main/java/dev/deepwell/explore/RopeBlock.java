package dev.deepwell.explore;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;

public final class RopeBlock extends Block {
    private static final MapCodec<RopeBlock> CODEC = createCodec(RopeBlock::new);
    public RopeBlock(Settings settings) { super(settings); }
    @Override public MapCodec<RopeBlock> getCodec() { return CODEC; }
    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return createCuboidShape(5,0,5,11,16,11);
    }
    @Override public boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        var support = world.getBlockState(pos.up());
        return support.isOf(this) || support.isSideSolidFullSquare(world, pos.up(), Direction.DOWN);
    }
    @Override public BlockState getStateForNeighborUpdate(BlockState state, Direction dir, BlockState other, WorldAccess world, BlockPos pos, BlockPos neighbor) {
        if (dir == Direction.UP && !canPlaceAt(state, world, pos)) world.scheduleBlockTick(pos, this, 1);
        return state;
    }
    @Override public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (!canPlaceAt(state, world, pos)) world.breakBlock(pos, true);
    }
    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        var stack = player.getStackInHand(hand);
        if (!stack.isOf(asItem()) || !player.canModifyBlocks()) return ActionResult.PASS;
        if (world.isClient) return ActionResult.SUCCESS;
        var end = pos.down();
        while (!world.isOutOfHeightLimit(end) && world.getBlockState(end).isOf(this)) end = end.down();
        if (world.isOutOfHeightLimit(end) || !world.isAir(end) || !world.canPlayerModifyAt(player, end)
                || !player.canPlaceOn(end, Direction.DOWN, stack)) return ActionResult.FAIL;
        if (world.setBlockState(end, getDefaultState())) {
            if (!player.isCreative()) stack.decrement(1);
            world.playSound(null, pos, SoundEvents.BLOCK_WOOL_PLACE, SoundCategory.BLOCKS, .8f, .85f);
        }
        return ActionResult.CONSUME;
    }
}
