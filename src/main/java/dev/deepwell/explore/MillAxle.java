package dev.deepwell.explore;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.sound.*;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** A removable axle for the mill on the approach to Star Hill.
 * The spars are decorative cloth and wood, never colliding moving blocks. */
public final class MillAxle extends Block implements BlockEntityProvider {
    private static final MapCodec<MillAxle> CODEC=createCodec(MillAxle::new);
    public MillAxle(Settings settings){
        super(settings);
        setDefaultState(getDefaultState().with(Properties.HORIZONTAL_FACING,Direction.NORTH).with(Properties.LOCKED,false));
    }
    @Override public MapCodec<MillAxle> getCodec(){return CODEC;}
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder){
        builder.add(Properties.HORIZONTAL_FACING,Properties.LOCKED);
    }
    @Override public BlockState getPlacementState(ItemPlacementContext c){
        return getDefaultState().with(Properties.HORIZONTAL_FACING,c.getHorizontalPlayerFacing().getOpposite());
    }
    @Override public BlockState rotate(BlockState s,BlockRotation r){
        return s.with(Properties.HORIZONTAL_FACING,r.rotate(s.get(Properties.HORIZONTAL_FACING)));
    }
    @Override public BlockState mirror(BlockState s,BlockMirror m){
        return rotate(s,m.getRotation(s.get(Properties.HORIZONTAL_FACING)));
    }
    @Override public BlockEntity createBlockEntity(BlockPos pos,BlockState state){return new MillSpindle(pos,state);}
    /** The full swept disc, one block thick. Only rendered axles examine
     * it periodically. On a server, check only when somebody touches one. */
    public static boolean room(World world,BlockPos centre,BlockState state){
        boolean x=state.get(Properties.HORIZONTAL_FACING).getAxis()==Direction.Axis.X;
        var p=new BlockPos.Mutable();
        for(int h=-5;h<=5;h++)for(int d=-5;d<=5;d++){
            if(h==0&&d==0||h*h+d*d>36)continue;
            p.set(centre.getX()+(x?0:d),centre.getY()+h,centre.getZ()+(x?d:0));
            if(!world.isInBuildLimit(p)||!world.isChunkLoaded(p))return false;
            var cell=world.getBlockState(p);
            if(!cell.isAir()&&!(cell.isOf(Catalog.GLOW)&&cell.get(GlowBlock.PROJECTED)))return false;
        }
        return true;
    }
    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if(!player.getStackInHand(hand).isEmpty())return ActionResult.PASS;
        if(world.isClient)return ActionResult.SUCCESS;
        if(!player.canModifyBlocks()||!world.canPlayerModifyAt(player,pos))return ActionResult.FAIL;
        if(!room(world,pos,state)){
            player.sendMessage(Text.translatable("deepwell.mill.space"),true);
            return ActionResult.CONSUME;
        }
        var next=state.cycle(Properties.LOCKED);
        if(!world.setBlockState(pos,next))return ActionResult.FAIL;
        player.sendMessage(Text.translatable(next.get(Properties.LOCKED)?"deepwell.mill.brake":"deepwell.mill.turn"),true);
        world.playSound(null,pos,SoundEvents.BLOCK_LEVER_CLICK,SoundCategory.BLOCKS,.74f,.72f);
        return ActionResult.CONSUME;
    }
}
