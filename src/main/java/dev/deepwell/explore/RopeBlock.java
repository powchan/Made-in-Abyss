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
    public static final net.minecraft.state.property.BooleanProperty GUIDED =
            net.minecraft.state.property.BooleanProperty.of("guided");
    private static final VoxelShape CABLE=net.minecraft.util.shape.VoxelShapes.union(
            createCuboidShape(0,0,0,3,16,3),createCuboidShape(13,0,0,16,16,3),
            createCuboidShape(0,0,13,3,16,16),createCuboidShape(13,0,13,16,16,16));
    public RopeBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(GUIDED,false));
    }
    @Override protected void appendProperties(net.minecraft.state.StateManager.Builder<Block,BlockState> b) {
        b.add(GUIDED);
    }
    @Override public MapCodec<RopeBlock> getCodec() { return CODEC; }
    @Override public boolean isSideInvisible(BlockState state,BlockState adjacent,Direction side) {
        if(side.getAxis()==Direction.Axis.Y && adjacent.isOf(this) && state.get(GUIDED).equals(adjacent.get(GUIDED)))return true;
        return super.isSideInvisible(state,adjacent,side);
    }
    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        if(state.get(GUIDED))return CABLE;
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
    /** A rope never leaves its x/z column. Resolve the clicked, loaded
     * chunk once, without retaining a cache that edits, explosions
     * or bottom-up breaks could invalidate. Never pass a mutable cursor on. */
    static BlockPos tail(World world,BlockPos pos) {
        var column=world.getChunk(pos);
        var cursor=pos.mutableCopy().move(Direction.DOWN);
        while(!world.isOutOfHeightLimit(cursor)&&column.getBlockState(cursor).isOf(Catalog.ROPE))
            cursor.move(Direction.DOWN);
        return cursor.toImmutable();
    }
    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        var stack = player.getStackInHand(hand);
        if (!stack.isOf(asItem()) || !player.canModifyBlocks()) return ActionResult.PASS;
        if (world.isClient) return ActionResult.SUCCESS;
        var end = tail(world,pos);
        if (world.isOutOfHeightLimit(end) || !world.isAir(end) || !world.canPlayerModifyAt(player, end)
                || !player.canPlaceOn(end, Direction.DOWN, stack)) return ActionResult.FAIL;
        if (world.setBlockState(end, getDefaultState())) {
            if (!player.isCreative()) stack.decrement(1);
            world.playSound(null, pos, SoundEvents.BLOCK_WOOL_PLACE, SoundCategory.BLOCKS, .8f, .85f);
        }
        return ActionResult.CONSUME;
    }
}
