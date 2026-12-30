package dev.deepwell.explore;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

/** A removed cluster keeps its light but does not multiply. */
public final class CutPrism extends PlantBlock {
    private static final MapCodec<CutPrism> CODEC=createCodec(CutPrism::new);
    private static final VoxelShape SHAPE=createCuboidShape(2,0,2,14,13,14);
    public CutPrism(Settings settings){super(settings);}
    @Override public MapCodec<CutPrism> getCodec(){return CODEC;}
    @Override protected boolean canPlantOnTop(BlockState floor,BlockView world,BlockPos pos){
        return floor.isSideSolidFullSquare(world,pos,Direction.UP);
    }
    @Override public VoxelShape getOutlineShape(BlockState state,BlockView world,BlockPos pos,ShapeContext context){
        return SHAPE;
    }
}
