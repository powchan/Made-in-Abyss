package dev.deepwell.explore;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** A strike lights the stone. Light exposes the threads in a sample. */
public final class VibrationLamp extends Block {
    public static final BooleanProperty ON=BooleanProperty.of("lit");
    private static final MapCodec<VibrationLamp> CODEC=createCodec(VibrationLamp::new);
    public VibrationLamp(Settings settings){
        super(settings);
        setDefaultState(getDefaultState().with(ON,false));
    }
    @Override public MapCodec<VibrationLamp> getCodec(){return CODEC;}
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder){builder.add(ON);}
    /** The comparator reads the same latch as the light. Block updates
     * on the two edges suffice, including after a save and reload. */
    @Override public boolean hasComparatorOutput(BlockState state){return true;}
    @Override public int getComparatorOutput(BlockState state,World world,BlockPos pos){return state.get(ON)?15:0;}
    /** A short whistle note starts a stationary lamp. Only inspect nearby
     * loaded blocks when somebody actually plays a note. No area timer. */
    public static void ring(ServerWorld w,ServerPlayerEntity p){
        if(!p.canModifyBlocks())return;
        var center=p.getBlockPos();
        for(var pos:BlockPos.iterateOutwards(center,4,4,4)){
            if(pos.getSquaredDistance(center)>16||!w.isChunkLoaded(pos))continue;
            var state=w.getBlockState(pos);
            if(state.isOf(Catalog.STONE_LIGHT)&&!state.get(ON)&&w.canPlayerModifyAt(p,pos))
                w.setBlockState(pos.toImmutable(),state.with(ON,true));
        }
    }
    /** Express pressure on a lit lamp with a local shatter. Only the lamp
     * breaks. No fire, blast damage to builds, or chain reaction. */
    @Override public void onLandedUpon(World world,BlockState state,BlockPos pos,net.minecraft.entity.Entity entity,float distance) {
        super.onLandedUpon(world,state,pos,entity,distance);
        if(!(world instanceof ServerWorld w)||!dev.deepwell.Deepwell.inside(w)||distance<4||!state.get(ON)
                ||!(entity instanceof net.minecraft.entity.FallingBlockEntity falling)
                ||!falling.getBlockState().isIn(net.minecraft.registry.tag.BlockTags.ANVIL))return;
        if(!w.getBlockState(pos).isOf(this) || !w.breakBlock(pos,false))return;
        w.spawnParticles(net.minecraft.particle.ParticleTypes.FLASH,pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,1,0,0,0,.02);
        w.playSound(null,pos,SoundEvents.BLOCK_GLASS_BREAK,SoundCategory.BLOCKS,1f,.58f);
    }
    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        var held=player.getStackInHand(hand);
        boolean test=held.isOf(Catalog.SAMPLE);
        if(!test&&!held.isEmpty())return ActionResult.PASS;
        if(world.isClient)return ActionResult.SUCCESS;
        if(!(world instanceof ServerWorld w) || !(player instanceof ServerPlayerEntity p) ||
                !player.canModifyBlocks()||!w.canPlayerModifyAt(player,pos))return ActionResult.FAIL;
        if(test){
            if(state.get(ON)){
                if(!player.isCreative())held.decrement(1);
                player.getInventory().offerOrDrop(new ItemStack(Catalog.CYST));
                if(!player.isCreative())player.getInventory().offerOrDrop(new ItemStack(net.minecraft.item.Items.GLASS_BOTTLE));
                FieldBlock.say(p,"tested");
            }else FieldBlock.say(p,"tap");
        }else {
            if(!w.setBlockState(pos,state.cycle(ON)))return ActionResult.FAIL;
            w.playSound(null,pos,SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,SoundCategory.BLOCKS,.55f,state.get(ON)?.68f:1.35f);
        }
        return ActionResult.CONSUME;
    }
}
