package dev.deepwell.explore;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.sound.*;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;

/** There is one socket for a plain, unmodified gold nugget. Emptying it is
 * an atomic block change. Breaking a full nest is covered by its loot table. */
public final class BeakNest extends Block {
    public static final BooleanProperty GLINT=BooleanProperty.of("glint");
    public static final BooleanProperty LINED=BooleanProperty.of("lined");
    public static BlockState wild(){return Catalog.BEAK_NEST.getDefaultState().with(LINED,true);}
    private static final VoxelShape OUTLINE=Block.createCuboidShape(1,0,1,15,7,15);
    private static final MapCodec<BeakNest> CODEC=createCodec(BeakNest::new);
    public BeakNest(Settings settings){
        super(settings);
        setDefaultState(getDefaultState().with(GLINT,false).with(LINED,false));
    }
    @Override public MapCodec<BeakNest> getCodec(){return CODEC;}
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder){builder.add(GLINT,LINED);}
    @Override public VoxelShape getOutlineShape(BlockState state,BlockView view,BlockPos pos,ShapeContext context){
        return OUTLINE;
    }
    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if(!player.getStackInHand(hand).isEmpty())return ActionResult.PASS;
        if(world.isClient)return ActionResult.SUCCESS;
        if(!player.canModifyBlocks()||!world.canPlayerModifyAt(player,pos))return ActionResult.FAIL;
        var here=world.getBlockState(pos);
        if(!here.isOf(this))return ActionResult.FAIL;
        if(!here.get(GLINT)&&!here.get(LINED)){
            player.sendMessage(Text.translatable("deepwell.beak.empty"),true);
        }else if(world.setBlockState(pos,here.with(GLINT,false).with(LINED,false))){
            if(here.get(GLINT))player.getInventory().offerOrDrop(new ItemStack(Items.GOLD_NUGGET));
            if(here.get(LINED)){
                player.getInventory().offerOrDrop(new ItemStack(dev.deepwell.Content.ECHO));
                player.sendMessage(Text.translatable("deepwell.beak.shard"),true);
            }
            world.playSound(null,pos,SoundEvents.ENTITY_ITEM_PICKUP,SoundCategory.BLOCKS,.5f,1.24f);
        }
        return ActionResult.CONSUME;
    }
}
