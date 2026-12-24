package dev.deepwell.depth;

import net.minecraft.block.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;

/** Local tree shapes shared by world generation and player-grown groves. */
public final class Nursery extends PlantBlock implements Fertilizable {
    @Override public com.mojang.serialization.MapCodec<Nursery> getCodec() {
        return com.mojang.serialization.MapCodec.unit(this);
    }
    private final Band band;
    private static final VoxelShape SHAPE=createCuboidShape(2,0,2,14,14,14);
    Nursery(Band b) {super(Settings.copy(Blocks.OAK_SAPLING).ticksRandomly());band=b;}
    @Override protected boolean canPlantOnTop(BlockState s,BlockView w,BlockPos p) {return s.isSideSolidFullSquare(w,p,Direction.UP);}
    @Override public VoxelShape getOutlineShape(BlockState s,BlockView w,BlockPos p,ShapeContext c) {return SHAPE;}
    @Override public boolean isFertilizable(WorldView w,BlockPos p,BlockState s) {return true;}
    @Override public boolean canGrow(World w,Random r,BlockPos p,BlockState s) {return true;}
    @Override public void randomTick(BlockState s,ServerWorld w,BlockPos p,Random r) {
        if(r.nextInt(7)==0)grow(w,r,p,s);
    }
    public interface Brush { boolean plot(int x,int y,int z,BlockState state); }
    public static boolean tree(Band b,int h,Brush brush) {
        var trunk=b.state("log");
        for(int y=0;y<h;y++)if(!brush.plot(0,y,0,trunk))return false;
        var leaf=b.state("leaves");
        for(int y=h-4;y<=h;y++)for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++) {
            if(x==0&&z==0&&y<h)continue;
            int a=Math.abs(x)+Math.abs(z),d=h-y,r=x*x+z*z;
            boolean visible=switch(b.layer) {
                case RIM -> a<=(d==0?0:d%2==1?2:1);
                case FOREST -> d<3?r<=5-d:r==4;
                case FAULT -> r<=(d==0?0:d==4?1:2);
                case GOBLETS -> d==0?r<=1:d<3?r<=5:d==3&&r>=2&&r<=4;
                case SEA -> d==0?r<=1:d==1?r<=5:r==5;
                case CITY -> (d<2&&(x==0||z==0)) || (d==2&&x*x==z*z&&r>0);
                case VORTEX -> d<4&&((x==0&&z==0)||(r>0&&r<=5&&Math.floorMod(x-z+d,3)!=0));
            };
            if(visible&&!brush.plot(x,y,z,leaf.with(LeavesBlock.DISTANCE,Math.max(1,a+(d==0?1:0)))))return false;
        }
        return true;
    }
    @Override public void grow(ServerWorld w,Random r,BlockPos p,BlockState s) {
        int height=5+r.nextInt(2);
        if(w.isOutOfHeightLimit(p.up(height)))return;
        boolean clear=tree(band,height,(x,y,z,state)->{
            var target=p.add(x,y,z);
            return target.equals(p)||(w.isChunkLoaded(target)&&w.isAir(target));
        });
        if(!clear)return;
        tree(band,height,(x,y,z,state)->w.setBlockState(p.add(x,y,z),state,NOTIFY_ALL));
    }
}
