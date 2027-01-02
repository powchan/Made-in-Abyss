package dev.deepwell.explore;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class StandBlock extends Block implements BlockEntityProvider {
    private static final MapCodec<StandBlock> CODEC = createCodec(StandBlock::new);
    public StandBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(net.minecraft.state.property.Properties.LIT,false));
    }
    @Override protected void appendProperties(net.minecraft.state.StateManager.Builder<Block,BlockState> b) {
        b.add(net.minecraft.state.property.Properties.LIT);
    }
    @Override public MapCodec<StandBlock> getCodec() { return CODEC; }
    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return createCuboidShape(1,0,1,15,12,15);
    }
    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) { return new StandEntity(pos, state); }
    @Override public boolean hasComparatorOutput(BlockState state) { return true; }
    @Override public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
        return world.getBlockEntity(pos) instanceof StandEntity stand && stand.display().getItem() instanceof RelicItem item
                ? item.relic.signal() : 0;
    }
    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!player.canModifyBlocks()) return ActionResult.PASS;
        if (world.isClient) return ActionResult.SUCCESS;
        if (!(world.getBlockEntity(pos) instanceof StandEntity stand)) return ActionResult.FAIL;
        ItemStack stack = player.getStackInHand(hand);
        if(player instanceof net.minecraft.server.network.ServerPlayerEntity guest){
            if(stand.house()!=0){dev.deepwell.wild.Gallery.read(stand,guest);return ActionResult.CONSUME;}
            if(dev.deepwell.wild.Gallery.repair(stand,guest))return ActionResult.CONSUME;
        }
        if (stand.display().isEmpty() && stack.getItem() instanceof RelicItem) {
            stand.set(player.isCreative() ? stack.copyWithCount(1) : stack.split(1));
        } else if (!stand.display().isEmpty() && stack.isEmpty()) {
            player.setStackInHand(hand, stand.display());
            stand.set(ItemStack.EMPTY);
        } else player.sendMessage(Text.translatable("deepwell.station.stand"), true);
        return ActionResult.CONSUME;
    }
    @Override public void afterBreak(World world,PlayerEntity player,BlockPos pos,BlockState state,BlockEntity existing,ItemStack tool){
        if(existing instanceof StandEntity stand&&stand.house()>0&&player instanceof net.minecraft.server.network.ServerPlayerEntity guest)
            dev.deepwell.wild.Gallery.broken(stand,guest,pos);
        super.afterBreak(world,player,pos,state,existing,tool);
    }
    @Override public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
        if (!next.isOf(this) && world.getBlockEntity(pos) instanceof StandEntity stand) {
            if (stand.house()==0&&!stand.display().isEmpty()) dropStack(world, pos, stand.display());
            world.updateComparators(pos, this);
        }
        super.onStateReplaced(state, world, pos, next, moved);
    }
}
