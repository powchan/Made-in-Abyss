package dev.deepwell.explore;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;

/** The fused bill is both a striker and a small pan. The seven states
 * (empty, three raw, three ready) are the entire inventory. No block ticker. */
public final class BeakSkull extends Block {
    public static final net.minecraft.state.property.BooleanProperty RACK=net.minecraft.state.property.BooleanProperty.of("rack");
    public static final IntProperty MEAL=IntProperty.of("meal",0,6);
    private static final VoxelShape OUTLINE=Block.createCuboidShape(2,0,0,14,9,15);
    private static final MapCodec<BeakSkull> CODEC=createCodec(BeakSkull::new);
    public BeakSkull(Settings settings){
        super(settings);
        setDefaultState(getDefaultState().with(MEAL,0).with(RACK,false));
    }
    @Override public MapCodec<BeakSkull> getCodec(){return CODEC;}
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder){builder.add(MEAL,RACK);}
    @Override public BlockState getPlacementState(net.minecraft.item.ItemPlacementContext ctx){
        boolean fire=ctx.getWorld().getBlockState(ctx.getBlockPos().down()).getBlock() instanceof CampfireBlock;
        return getDefaultState().with(RACK,fire);
    }
    @Override public VoxelShape getOutlineShape(BlockState state,BlockView world,BlockPos pos,ShapeContext context){
        return OUTLINE;
    }
    private boolean light(ServerWorld w,BlockPos below,BlockState heat,PlayerEntity p,ItemStack down){
        if(!(heat.getBlock() instanceof CampfireBlock)||heat.get(Properties.LIT)||heat.get(Properties.WATERLOGGED)
                ||!w.canPlayerModifyAt(p,below)||!w.setBlockState(below,heat.with(Properties.LIT,true)))return false;
        if(!p.isCreative())down.decrement(1);
        w.playSound(null,below,SoundEvents.ITEM_FLINTANDSTEEL_USE,SoundCategory.BLOCKS,.92f,.84f);
        w.spawnParticles(ParticleTypes.ELECTRIC_SPARK,below.getX()+.5,below.getY()+.66,below.getZ()+.5,12,.16,.14,.16,.12);
        return true;
    }
    private static int dish(ItemStack main,ItemStack off){
        if(main.isOf(Catalog.TROUT)&&off.isOf(Items.WHEAT))return 1;
        if(main.isOf(Catalog.POULTRY))return 2;
        if(main.isOf(Catalog.HAMA)&&off.isOf(Catalog.SALT))return 3;
        return 0;
    }
    private static ItemStack serving(int meal){
        return switch(meal){
            case 4 -> new ItemStack(Catalog.FRIED_TROUT);
            case 5 -> new ItemStack(Catalog.ROAST_BIRD);
            case 6 -> new ItemStack(Catalog.SASHIMI,2);
            default -> ItemStack.EMPTY;
        };
    }
    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if(hand!=Hand.MAIN_HAND)return ActionResult.PASS;
        if(world.isClient)return ActionResult.SUCCESS;
        if(!(world instanceof ServerWorld w)||!player.canModifyBlocks()||!w.canPlayerModifyAt(player,pos))return ActionResult.FAIL;
        var here=w.getBlockState(pos);
        if(!here.isOf(this))return ActionResult.FAIL;
        var main=player.getMainHandStack();
        var off=player.getOffHandStack();
        var below=w.getBlockState(pos.down());
        int meal=here.get(MEAL);
        boolean hot=HeatStone.heated(below);
        String note;
        if(main.isOf(Catalog.QUILL)){
            note=light(w,pos.down(),below,player,main)?"lit":"fuel";
        }else if(meal>=4){
            if(!main.isEmpty())note="take";
            else {
                if(!w.setBlockState(pos,here.with(MEAL,0)))return ActionResult.FAIL;
                player.getInventory().offerOrDrop(serving(meal));
                w.playSound(null,pos,SoundEvents.ENTITY_ITEM_PICKUP,SoundCategory.BLOCKS,.63f,.96f);
                return ActionResult.CONSUME;
            }
        }else if(meal!=0)note=meal==3?(hot?"cold":"salt"):hot?"wait":"fire";
        else {
            int kind=dish(main,off);
            if(kind==0)note=main.isOf(Catalog.TROUT)?"wheat":main.isOf(Catalog.HAMA)?"cure":"menu";
            else if(kind!=3&&!hot)note="fire";
            else if(kind==3&&hot)note="cold";
            else {
                if(!w.setBlockState(pos,here.with(MEAL,kind)))return ActionResult.FAIL;
                if(!player.isCreative()){
                    main.decrement(1);
                    if(kind!=2)off.decrement(1);
                }
                w.scheduleBlockTick(pos,this,kind==3?80:160);
                w.playSound(null,pos,kind==3?SoundEvents.BLOCK_GRAVEL_HIT:SoundEvents.BLOCK_FIRE_EXTINGUISH,
                        SoundCategory.BLOCKS,.45f,1.38f);
                note=kind==3?"salt":"wait";
            }
        }
        player.sendMessage(Text.translatable("deepwell.skull."+note),true);
        return ActionResult.CONSUME;
    }
    @Override public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos other) {
        int raw=state.get(MEAL);
        if(direction==Direction.DOWN&&raw>=1&&raw<=3&&HeatStone.heated(neighbor)!=(raw==3))
            world.scheduleBlockTick(pos,this,raw==3?80:160);
        return direction==Direction.DOWN?state.with(RACK,neighbor.getBlock() instanceof CampfireBlock):state;
    }
    @Override public void scheduledTick(BlockState state,ServerWorld world,BlockPos pos,Random random){
        int meal=state.get(MEAL);
        if(meal<1||meal>3||HeatStone.heated(world.getBlockState(pos.down()))==(meal==3))return;
        if(!world.setBlockState(pos,state.with(MEAL,meal+3)))return;
        world.playSound(null,pos,SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,SoundCategory.BLOCKS,.74f,1.68f);
        if(meal!=3)world.spawnParticles(ParticleTypes.CLOUD,pos.getX()+.5,pos.getY()+.7,pos.getZ()+.5,5,.12,.1,.12,.017);
    }
}
