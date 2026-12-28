package dev.deepwell.explore;

import com.mojang.serialization.MapCodec;
import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.*;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.*;
import net.minecraft.world.*;

/** A seated burial. Cleaning changes the shared block once. Its description
 * belongs to the stratum, not the explorer. No entity, timer or loot. */
public final class PrayerRemains extends Block {
    private static final MapCodec<PrayerRemains> CODEC=createCodec(PrayerRemains::new);
    public static final BooleanProperty EXPOSED=BooleanProperty.of("exposed");
    private static final VoxelShape SHAPE=VoxelShapes.union(
            createCuboidShape(1,0,1,15,5,15),createCuboidShape(2,4,3,14,10,13),createCuboidShape(4,9,4,12,16,12));

    public PrayerRemains(Settings settings){
        super(settings);
        setDefaultState(getDefaultState().with(Properties.HORIZONTAL_FACING,Direction.NORTH).with(EXPOSED,false));
    }
    @Override public MapCodec<PrayerRemains> getCodec(){return CODEC;}
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder){
        builder.add(Properties.HORIZONTAL_FACING,EXPOSED);
    }
    @Override public BlockState getPlacementState(ItemPlacementContext c){
        return getDefaultState().with(Properties.HORIZONTAL_FACING,c.getHorizontalPlayerFacing().getOpposite());
    }
    @Override public BlockState rotate(BlockState s,BlockRotation rot){
        return s.with(Properties.HORIZONTAL_FACING,rot.rotate(s.get(Properties.HORIZONTAL_FACING)));
    }
    @Override public BlockState mirror(BlockState s,BlockMirror mirror){
        return rotate(s,mirror.getRotation(s.get(Properties.HORIZONTAL_FACING)));
    }
    @Override public VoxelShape getOutlineShape(BlockState s,BlockView w,BlockPos pos,ShapeContext ctx){return SHAPE;}

    private static String trace(ServerWorld w,BlockPos pos){
        if(!Deepwell.inside(w))return "surface";
        long seed=Surveyor.seed(w);
        var site=Landmark.forCell(seed,new Landform(seed),0,0,Stratum.RIM);
        int u=site.u(pos.getX(),pos.getZ()),v=site.v(pos.getX(),pos.getZ());
        int h=pos.getY()-site.y();
        if(Math.abs(u)<=7&&v>=14&&v<=28){
            if(h==-12)return "lower";
            if(h==-5)return "middle";
            if(h==2)return "upper";
        }
        return "surface";
    }
    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        var tool=player.getStackInHand(hand);
        if(!tool.isEmpty()&&!tool.isOf(Items.BRUSH))return ActionResult.PASS;
        if(!(world instanceof ServerWorld w))return ActionResult.SUCCESS;
        if(player.isSpectator())return ActionResult.PASS;
        if(!state.get(EXPOSED)){
            if(tool.isEmpty()){
                player.sendMessage(Text.translatable("deepwell.burial.dust"),true);
                return ActionResult.CONSUME;
            }
            if(!player.canModifyBlocks()||!world.canPlayerModifyAt(player,pos))return ActionResult.FAIL;
            if(player.getItemCooldownManager().isCoolingDown(Items.BRUSH))return ActionResult.CONSUME;
            if(!w.setBlockState(pos,state.with(EXPOSED,true)))return ActionResult.FAIL;
            tool.damage(1, player, p -> p.sendToolBreakStatus(hand));
            player.getItemCooldownManager().set(Items.BRUSH,7);
            w.spawnParticles(ParticleTypes.POOF,pos.getX()+.5,pos.getY()+.4,pos.getZ()+.5,5,.25,.1,.25,.01);
            w.playSound(null,pos,SoundEvents.ITEM_BRUSH_BRUSHING_GRAVEL,SoundCategory.BLOCKS,.65f,.83f);
        }
        player.sendMessage(Text.translatable("deepwell.burial."+trace(w,pos)),false);
        return ActionResult.CONSUME;
    }
}
