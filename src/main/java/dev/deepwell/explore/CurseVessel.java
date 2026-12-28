package dev.deepwell.explore;

import com.mojang.serialization.MapCodec;
import dev.deepwell.Deepwell;
import dev.deepwell.fauna.Fauna;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.Landform;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.*;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.*;
import net.minecraft.world.*;

/** The camp's white box. No inventory, scheduled work, player resurrection or curse exemption. */
public final class CurseVessel extends Block {
    private static final MapCodec<CurseVessel> CODEC=createCodec(CurseVessel::new);
    private static final VoxelShape NS=createCuboidShape(2,0,0,14,12,16);
    private static final VoxelShape EW=createCuboidShape(0,0,2,16,12,14);

    public CurseVessel(Settings settings){
        super(settings);
        setDefaultState(getDefaultState().with(Properties.HORIZONTAL_FACING,Direction.NORTH));
    }
    @Override public MapCodec<CurseVessel> getCodec(){return CODEC;}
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
    private static boolean fresh(ItemStack s){
        return s.isOf(Items.BEEF)||s.isOf(Items.PORKCHOP)||s.isOf(Items.MUTTON)||s.isOf(Items.RABBIT)
                ||s.isOf(Items.CHICKEN)||s.isOf(Catalog.CUT)||s.isOf(Catalog.STEAK);
    }
    private static ActionResult tell(PlayerEntity p,String key){
        p.sendMessage(Text.translatable("deepwell.vessel."+key),true);
        return ActionResult.CONSUME;
    }
    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        var held=player.getStackInHand(hand);
        if(!held.isEmpty()&&!fresh(held))return ActionResult.PASS;
        if(held.isEmpty()&&hand==Hand.MAIN_HAND&&fresh(player.getOffHandStack()))return ActionResult.PASS;
        if(world.isClient)return ActionResult.SUCCESS;
        if(!(player instanceof ServerPlayerEntity p)||p.isSpectator())return ActionResult.PASS;
        if(held.isEmpty())return tell(p,"hint");
        if(!Deepwell.inside(world))return tell(p,"away");
        if(p.getItemCooldownManager().isCoolingDown(this.asItem()))return ActionResult.CONSUME;
        if(!world.isAir(pos.up()))return tell(p,"covered");
        if(!world.getEntitiesByClass(RemnantEntity.class,new Box(pos).expand(10),e->e.isAlive()).isEmpty())
            return tell(p,"busy");
        var axis=new Landform(Surveyor.seed(p.getServerWorld())).axis(0,0);
        var remnant=new RemnantEntity(Fauna.REMNANT,world);
        remnant.start(pos,axis);
        if(!world.spawnEntity(remnant))return tell(p,"covered");
        if(!p.getAbilities().creativeMode)held.decrement(1);
        p.getItemCooldownManager().set(this.asItem(),100);
        world.playSound(null,pos,SoundEvents.BLOCK_BONE_BLOCK_HIT,SoundCategory.BLOCKS,.8f,.67f);
        return tell(p,"moved");
    }
}
