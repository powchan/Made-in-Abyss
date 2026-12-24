package dev.deepwell.explore;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;

public final class PotBlock extends Block {
    public static final IntProperty MEAL = IntProperty.of("meal", 0, 6);
    private static final MapCodec<PotBlock> CODEC = createCodec(PotBlock::new);
    public PotBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(MEAL, 0));
    }
    @Override public MapCodec<PotBlock> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder) { builder.add(MEAL); }
    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return createCuboidShape(1,0,1,15,12,15);
    }

    private static int recipe(ItemStack stack) {
        if (stack.isOf(Catalog.FLOWER.asItem())) return 1;
        if (stack.isOf(Catalog.SALT)) return 2;
        if (stack.isOf(Catalog.SHELL)) return 3;
        return 0;
    }
    private static Item side(int meal) {
        return switch (meal) { case 1 -> Catalog.DEW; case 2 -> Items.BEEF; default -> Catalog.BERRY; };
    }
    private static Item result(int meal) {
        return switch (meal) { case 4 -> Catalog.HERB_SOUP; case 5 -> Catalog.SALT_STEW; default -> Catalog.CRAB_POT; };
    }
    private static boolean heated(WorldView world, BlockPos pos) {
        return CampfireBlock.isLitCampfire(world.getBlockState(pos.down()));
    }

    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (hand != Hand.MAIN_HAND || !player.canModifyBlocks()) return ActionResult.PASS;
        if (world.isClient) return ActionResult.SUCCESS;
        var stack = player.getMainHandStack();
        int meal = state.get(MEAL);
        String message;
        if (meal >= 4) {
            if (stack.isOf(Items.BOWL)) {
                if (world.setBlockState(pos, state.with(MEAL, 0))) {
                    if (!player.isCreative()) stack.decrement(1);
                    player.getInventory().offerOrDrop(new ItemStack(result(meal)));
                }
                return ActionResult.CONSUME;
            }
            message = "ready";
        } else if (!heated(world, pos)) {
            message = "cold";
        } else if (meal > 0) {
            message = "wait";
        } else {
            int dish = recipe(stack);
            if (dish == 0 || !player.getOffHandStack().isOf(side(dish))) message = "recipe";
            else {
                if (world.setBlockState(pos, state.with(MEAL, dish))) {
                    if (!player.isCreative()) {
                        stack.decrement(1);
                        player.getOffHandStack().decrement(1);
                    }
                    world.scheduleBlockTick(pos, this, 160);
                    world.playSound(null,pos,SoundEvents.ITEM_BUCKET_EMPTY,SoundCategory.BLOCKS,.65f,1f);
                }
                message = "start";
            }
        }
        player.sendMessage(Text.translatable("deepwell.pot." + message), true);
        return ActionResult.CONSUME;
    }

    @Override public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos other) {
        if (direction == Direction.DOWN && state.get(MEAL) > 0 && state.get(MEAL) < 4 && CampfireBlock.isLitCampfire(neighbor))
            world.scheduleBlockTick(pos, this, 160);
        return state;
    }
    @Override public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        int meal = state.get(MEAL);
        if (meal > 0 && meal < 4 && heated(world, pos)) {
            world.setBlockState(pos, state.with(MEAL, meal + 3));
            world.playSound(null, pos, SoundEvents.BLOCK_BREWING_STAND_BREW, SoundCategory.BLOCKS, .7f, 1.35f);
            world.spawnParticles(ParticleTypes.CLOUD, pos.getX()+.5, pos.getY()+1, pos.getZ()+.5, 8, .13,.15,.13,.02);
        }
    }
    @Override public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        int meal = state.get(MEAL);
        if (meal > 0 && (meal >= 4 || heated(world,pos)))
            world.addParticle(meal >= 4 ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.CLOUD, pos.getX()+.5,
                    pos.getY()+.95, pos.getZ()+.5, 0,.035,0);
    }
    @Override public boolean hasComparatorOutput(BlockState state) { return true; }
    @Override public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
        return state.get(MEAL) >= 4 ? 15 : state.get(MEAL) == 0 ? 0 : 4;
    }
}
