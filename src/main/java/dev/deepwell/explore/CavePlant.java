package dev.deepwell.explore;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class CavePlant extends PlantBlock {
    public static final BooleanProperty RIPE = BooleanProperty.of("ripe");
    private static final MapCodec<CavePlant> CODEC = createCodec(CavePlant::new);
    private static final VoxelShape SHAPE = createCuboidShape(2,0,2,14,14,14);
    public CavePlant(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(RIPE, false));
    }
    @Override public MapCodec<CavePlant> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder) { builder.add(RIPE); }
    @Override protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
        return floor.isSideSolidFullSquare(world, pos, Direction.UP);
    }
    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return SHAPE;
    }
    @Override public boolean hasRandomTicks(BlockState state) { return !state.get(RIPE); }
    @Override public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (random.nextInt(3) == 0) world.setBlockState(pos, state.with(RIPE, true), NOTIFY_LISTENERS);
    }
    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!state.get(RIPE) || !player.canModifyBlocks()) return ActionResult.PASS;
        if (!world.isClient) {
            world.setBlockState(pos, state.with(RIPE, false), NOTIFY_LISTENERS);
            if (this == Catalog.BUSH) dev.deepwell.fauna.Fauna.forage((ServerWorld)world,pos);
            player.getInventory().offerOrDrop(this == Catalog.BUSH ? new ItemStack(Catalog.BERRY, 2)
                    : this == Catalog.BULB ? new ItemStack(Catalog.DEW) : new ItemStack(this));
        }
        return ActionResult.success(world.isClient);
    }
}
