package dev.deepwell.explore;

import com.mojang.serialization.MapCodec;
import dev.deepwell.wild.FieldJournal;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.*;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.*;
import net.minecraft.world.*;

/** A fixed field of view above the outer rail. No block entity or ticking scan. */
public final class CampScope extends Block {
    private static final MapCodec<CampScope> CODEC=createCodec(CampScope::new);
    private static final VoxelShape BASE=createCuboidShape(3,0,3,13,7,13);
    private static final VoxelShape NS=VoxelShapes.union(BASE,createCuboidShape(4,6,0,12,14,16));
    private static final VoxelShape EW=VoxelShapes.union(BASE,createCuboidShape(0,6,4,16,14,12));

    public CampScope(Settings settings){
        super(settings);
        setDefaultState(getDefaultState().with(Properties.HORIZONTAL_FACING,Direction.NORTH));
    }
    @Override public MapCodec<CampScope> getCodec(){return CODEC;}
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder){
        builder.add(Properties.HORIZONTAL_FACING);
    }
    @Override public BlockState getPlacementState(ItemPlacementContext c){
        return getDefaultState().with(Properties.HORIZONTAL_FACING,c.getHorizontalPlayerFacing());
    }
    @Override public BlockState rotate(BlockState s,BlockRotation rot){
        return s.with(Properties.HORIZONTAL_FACING,rot.rotate(s.get(Properties.HORIZONTAL_FACING)));
    }
    @Override public BlockState mirror(BlockState s,BlockMirror mirror){
        return rotate(s,mirror.getRotation(s.get(Properties.HORIZONTAL_FACING)));
    }
    @Override public VoxelShape getOutlineShape(BlockState s,BlockView w,BlockPos pos,ShapeContext ctx){
        return s.get(Properties.HORIZONTAL_FACING).getAxis()==Direction.Axis.X ? EW : NS;
    }
    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        var held=player.getStackInHand(hand);
        boolean survey=held.isOf(Catalog.LENS);
        boolean record=held.isOf(FieldJournal.BOOK)||survey&&player.getInventory().count(FieldJournal.BOOK)>0;
        if(!record&&!survey&&!held.isEmpty())return ActionResult.PASS;
        if(world.isClient)return ActionResult.SUCCESS;
        if(!(player instanceof ServerPlayerEntity p)||p.isSpectator())return ActionResult.PASS;
        if(p.getItemCooldownManager().isCoolingDown(this.asItem()))return ActionResult.CONSUME;
        p.getItemCooldownManager().set(this.asItem(),16);
        Direction facing=state.get(Properties.HORIZONTAL_FACING);
        FieldJournal.watch(p,pos,facing,record,survey);
        world.playSound(null,pos,SoundEvents.ITEM_SPYGLASS_USE,SoundCategory.BLOCKS,.7f,1.15f);
        return ActionResult.CONSUME;
    }
}
