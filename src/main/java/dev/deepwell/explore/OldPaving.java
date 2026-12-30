package dev.deepwell.explore;

import com.mojang.serialization.MapCodec;
import dev.deepwell.Deepwell;
import dev.deepwell.depth.Band;
import dev.deepwell.world.Stratum;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;

/** Residue growing from one exposed piece of ancient footing. Only that
 * block changes. No search for missing walls, repairs over builds, or timers. */
public final class OldPaving extends PlantBlock {
    private static final MapCodec<OldPaving> CODEC=createCodec(OldPaving::new);
    public static final IntProperty MEND=IntProperty.of("mend",0,3);
    private static final VoxelShape[] SHAPE={
        createCuboidShape(1,0,1,15,3,15),createCuboidShape(1,0,1,15,4,15),
        createCuboidShape(1,0,1,15,9,15),createCuboidShape(1,0,1,15,15,15)};
    public OldPaving(Settings settings){
        super(settings);
        setDefaultState(getDefaultState().with(MEND,0));
    }
    @Override public MapCodec<OldPaving> getCodec(){return CODEC;}
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder){builder.add(MEND);}
    @Override protected boolean canPlantOnTop(BlockState floor,BlockView world,BlockPos pos){
        return floor.isSideSolidFullSquare(world,pos,Direction.UP);
    }
    @Override public VoxelShape getOutlineShape(BlockState state,BlockView world,BlockPos pos,ShapeContext context){
        return SHAPE[state.get(MEND)];
    }
    @Override public boolean hasRandomTicks(BlockState state){return state.get(MEND)<3;}
    @Override public boolean hasComparatorOutput(BlockState state){return true;}
    @Override public int getComparatorOutput(BlockState state,World world,BlockPos pos){return state.get(MEND)*5;}
    private boolean anchored(World w,BlockPos p){
        return Deepwell.inside(w)&&Stratum.at(p.getY())==Stratum.SEA
                &&w.getBlockState(p.down()).isOf(Band.of(Stratum.SEA).block("tiles"));
    }
    @Override public void randomTick(BlockState state,ServerWorld world,BlockPos pos,Random random){
        int n=state.get(MEND);
        if(n>=3||!anchored(world,pos)||!world.getBlockState(pos).equals(state))return;
        world.setBlockState(pos,state.with(MEND,n+1),NOTIFY_ALL);
    }
    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if(hand!=Hand.MAIN_HAND||!player.getStackInHand(hand).isEmpty())return ActionResult.PASS;
        if(!player.canModifyBlocks()||!world.canPlayerModifyAt(player,pos))return ActionResult.PASS;
        if(world instanceof ServerWorld w){
            int n=state.get(MEND);
            if(n<3){
                String key=anchored(w,pos)?"phase_"+n:"floor";
                player.sendMessage(Text.translatable("deepwell.paving."+key),true);
            }else{
                if(!w.getBlockState(pos).equals(state)
                        ||!w.setBlockState(pos,state.with(MEND,0),NOTIFY_ALL))return ActionResult.FAIL;
                player.getInventory().offerOrDrop(new ItemStack(Catalog.PRISM));
                w.playSound(null,pos,SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,SoundCategory.BLOCKS,.84f,1.16f);
                w.spawnParticles(ParticleTypes.END_ROD,pos.getX()+.5,pos.getY()+.38,pos.getZ()+.5,6,.15,.25,.15,.012);
            }
        }
        return ActionResult.success(world.isClient);
    }
}
