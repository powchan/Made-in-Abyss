package dev.deepwell.depth;

import dev.deepwell.explore.CavePlant;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.state.StateManager;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;

/** Harvesting never replaces the root. A planted root starts unripe, even after silk touch. */
public final class Garden extends PlantBlock implements Fertilizable {
    @Override public com.mojang.serialization.MapCodec<Garden> getCodec() {
        return com.mojang.serialization.MapCodec.unit(this);
    }
    public static final net.minecraft.state.property.BooleanProperty RIPE=CavePlant.RIPE;
    private static final VoxelShape SHAPE=createCuboidShape(2,0,2,14,13,14);
    private final Band band;
    private final String product;
    Garden(Band band,String kind) {
        super(Settings.copy(Blocks.FERN).ticksRandomly().luminance(s->s.get(RIPE)?6:2));
        this.band=band;
        product=switch(kind) {
            case "berry" -> "fruit";
            case "herb" -> "leaf";
            case "cap" -> "mushroom";
            default -> throw new IllegalArgumentException(kind);
        };
        setDefaultState(getDefaultState().with(RIPE,false));
    }
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> b) { b.add(RIPE); }
    @Override protected boolean canPlantOnTop(BlockState floor, BlockView w, BlockPos p) {
        return floor.isSideSolidFullSquare(w,p,Direction.UP);
    }
    @Override public VoxelShape getOutlineShape(BlockState s,BlockView w,BlockPos p,ShapeContext c) {return SHAPE;}
    @Override public boolean isFertilizable(WorldView w,BlockPos p,BlockState s) {return !s.get(RIPE);}
    @Override public boolean canGrow(World w,Random r,BlockPos p,BlockState s) {return true;}
    @Override public boolean hasRandomTicks(BlockState s) {return !s.get(RIPE);}
    @Override public void randomTick(BlockState s,ServerWorld w,BlockPos p,Random r) {
        if(r.nextInt(4)==0) grow(w,r,p,s);
    }
    @Override public void grow(ServerWorld w,Random r,BlockPos p,BlockState s) {
        w.setBlockState(p,s.with(RIPE,true),NOTIFY_LISTENERS);
    }
    @Override public ActionResult onUse(BlockState s,World w,BlockPos p,PlayerEntity user,Hand h,BlockHitResult hit) {
        if(!s.get(RIPE)||!user.canModifyBlocks())return ActionResult.PASS;
        if(!w.isClient && w.setBlockState(p,s.with(RIPE,false),NOTIFY_LISTENERS)) {
            user.getInventory().offerOrDrop(band.stack(product,product.equals("fruit")?2:1));
            w.playSound(null,p,SoundEvents.BLOCK_SWEET_BERRY_BUSH_PICK_BERRIES,SoundCategory.BLOCKS,.8f,.93f);
        }
        return ActionResult.success(w.isClient);
    }
}
