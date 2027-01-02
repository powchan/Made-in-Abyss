package dev.deepwell.explore;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.PotionUtil;
import net.minecraft.potion.Potions;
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
    @Override public boolean canPlaceAt(BlockState state, net.minecraft.world.WorldView world, BlockPos pos) {
        if (this == Catalog.FRUIT_VINE)
            return world.getBlockState(pos.up()).isSideSolidFullSquare(world,pos.up(),Direction.DOWN);
        return super.canPlaceAt(state,world,pos);
    }
    @Override protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
        return floor.isSideSolidFullSquare(world, pos, Direction.UP);
    }
    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return SHAPE;
    }
    @Override public boolean hasRandomTicks(BlockState state) { return !state.get(RIPE); }
    @Override public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (random.nextInt(3) != 0)return;
        if (this == Catalog.NEST || this == Catalog.THERMAL) {
            var bird = dev.deepwell.wild.Species.site(this==Catalog.NEST?
                    dev.deepwell.wild.Ecology.ONI:dev.deepwell.wild.Ecology.MIZOU);
            if (world.getEntitiesByType(bird.type, new net.minecraft.util.math.Box(pos).expand(18),
                    net.minecraft.entity.Entity::isAlive).isEmpty())return;
        }
        world.setBlockState(pos, state.with(RIPE, true), NOTIFY_LISTENERS);
    }
    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if ((this==Catalog.NEST || this==Catalog.THERMAL) && !player.getStackInHand(hand).isEmpty())return ActionResult.PASS;
        if (!state.get(RIPE) || !player.canModifyBlocks() || !world.canPlayerModifyAt(player,pos)) return ActionResult.PASS;
        if (!world.isClient) {
            if(!world.setBlockState(pos, state.with(RIPE, false), NOTIFY_LISTENERS))return ActionResult.FAIL;
            var held=player.getStackInHand(hand);
            if(this==Catalog.WATER_CAP&&held.isOf(Items.GLASS_BOTTLE)){
                if(!player.isCreative())held.decrement(1);
                var water=PotionUtil.setPotion(new ItemStack(Items.POTION),Potions.WATER);
                if(held.isEmpty())player.setStackInHand(hand,water);
                else player.getInventory().offerOrDrop(water);
                if(player instanceof net.minecraft.server.network.ServerPlayerEntity pupil)
                    dev.deepwell.wild.FieldPractice.lesson(pupil,1);
                return ActionResult.CONSUME;
            }
            if(this==Catalog.FLOWER)player.getInventory().offerOrDrop(new ItemStack(Catalog.SPICE));
            player.getInventory().offerOrDrop(this == Catalog.BUSH ? new ItemStack(Catalog.BERRY, 2)
                    : this == Catalog.NEST ? new ItemStack(Catalog.EGG)
                    : this == Catalog.THERMAL ? new ItemStack(Catalog.SPRING_EGG)
                    : this == Catalog.FRUIT_VINE ? new ItemStack(Catalog.FRUIT, 2)
                    : this == Catalog.WATER_CAP ? new ItemStack(Catalog.MUSHROOM, 2)
                    : this == Catalog.BULB ? new ItemStack(Catalog.DEW) : new ItemStack(this));
        }
        return ActionResult.success(world.isClient);
    }
}
