package dev.deepwell.explore;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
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

/** A delver's heat relic. It warms a pot without an exposed flame and
 * has no ticking block entity, inventory, fuel, or free food. */
public final class HeatStone extends Block {
    public static final BooleanProperty ON=BooleanProperty.of("lit");
    private static final MapCodec<HeatStone> CODEC=createCodec(HeatStone::new);
    public HeatStone(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(ON,false));
    }
    @Override public MapCodec<HeatStone> getCodec(){return CODEC;}
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder){builder.add(ON);}
    public static boolean heated(BlockState state) {
        return CampfireBlock.isLitCampfire(state) || state.isOf(Catalog.HEATER) && state.get(ON);
    }
    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit){
        if(!player.getStackInHand(hand).isEmpty())return ActionResult.PASS;
        if(world.isClient)return ActionResult.SUCCESS;
        if(!(world instanceof ServerWorld w)||!(player instanceof ServerPlayerEntity p)
                ||!p.canModifyBlocks()||!w.canPlayerModifyAt(p,pos))return ActionResult.FAIL;
        boolean cold=state.get(ON);
        if(!w.setBlockState(pos,state.cycle(ON)))return ActionResult.FAIL;
        w.playSound(null,pos,SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,SoundCategory.BLOCKS,.45f,cold?.6f:1.18f);
        FieldBlock.say(p,cold?"cool":"heat");
        return ActionResult.CONSUME;
    }
}
