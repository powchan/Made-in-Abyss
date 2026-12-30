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
    // PROJECTED is never placed by the server. The original, placeable
    // spore state in older saves keeps its own shape and 90-second life.
    public static final net.minecraft.state.property.BooleanProperty PROJECTED=
            net.minecraft.state.property.BooleanProperty.of("projected");
    public GlowBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(PROJECTED,false));
    }
    @Override protected void appendProperties(net.minecraft.state.StateManager.Builder<Block,BlockState> builder){
        builder.add(PROJECTED);
    }
    @Override public MapCodec<GlowBlock> getCodec() { return CODEC; }
    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return state.get(PROJECTED)?net.minecraft.util.shape.VoxelShapes.empty():createCuboidShape(5,5,5,11,11,11);
    }
    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState old, boolean notify) {
        if (!world.isClient) world.scheduleBlockTick(pos, this, 20 * 90);
    }
    @Override public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        world.removeBlock(pos, false);
    }
}
