package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.depth.Band;
import dev.deepwell.world.Stratum;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Blocks;
import net.minecraft.entity.*;
import net.minecraft.entity.mob.*;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

/** A second, bounded spawn path for ledges far below the vanilla surface heightmap. */
public final class Habitat {
    private Habitat() {}
    public static void init() {
        ServerTickEvents.END_WORLD_TICK.register(w->{
            if(!Deepwell.inside(w)||!w.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING))return;
            for(var p:w.getPlayers()) {
                if(!p.isAlive()||p.isSpectator()||Math.floorMod(w.getTime()+p.getId()*37L,120)!=0)continue;
                nearby(w,p);
            }
        });
    }
    private static void nearby(ServerWorld w,ServerPlayerEntity p) {
        boolean hostile=w.random.nextInt(5)<2 && w.getDifficulty()!=Difficulty.PEACEFUL && !p.isCreative();
        var here=p.getBlockPos();
        var b=Band.of(Stratum.at(here.getY()));
        var zone=p.getBoundingBox().expand(48,26,48);
        if(hostile?w.getEntitiesByClass(HostileEntity.class,zone,Entity::isAlive).size()>=7
                 :w.getEntitiesByClass(Resident.class,zone,Entity::isAlive).size()>=8)return;
        Species s=Species.get(b,(hostile?4:0)+w.random.nextInt(4));
        if(w.getEntitiesByType(s.type,zone,Entity::isAlive).size()>=2)return;
        for(int n=0;n<12;n++) {
            double a=w.random.nextDouble()*6.283185;
            int r=(hostile?26:14)+w.random.nextInt(14);
            int x=here.getX()+(int)(r*Math.cos(a)),z=here.getZ()+(int)(r*Math.sin(a));
            var chunk=w.getChunkManager().getWorldChunk(x>>4,z>>4);
            if(chunk==null)continue;
            var cell=new BlockPos.Mutable();
            for(int y=here.getY()+10;y>=here.getY()-10;y--) {
                if(Stratum.at(y)!=b.layer||w.isOutOfHeightLimit(y))continue;
                var base=chunk.getBlockState(cell.set(x,y-1,z)).getBlock();
                if(s.swimmer?!chunk.getFluidState(cell).isIn(FluidTags.WATER)
                    :base!=Blocks.GRASS_BLOCK&&base!=Blocks.MOSS_BLOCK&&base!=Blocks.COARSE_DIRT&&base!=Blocks.PODZOL
                    &&base!=Blocks.DRIPSTONE_BLOCK&&base!=Blocks.PINK_TERRACOTTA&&base!=Blocks.PACKED_ICE
                    &&base!=Blocks.SNOW_BLOCK&&base!=Blocks.SMOOTH_SANDSTONE&&base!=Blocks.CUT_RED_SANDSTONE
                    &&base!=Blocks.BLACKSTONE&&base!=Blocks.AMETHYST_BLOCK&&base!=b.block("crag"))continue;
                cell.setY(y);
                if(hostile&&w.getLightLevel(LightType.BLOCK,cell)>5)continue;
                if(w.isPlayerInRange(x+.5,y,z+.5,hostile?24:10))continue;
                if(s.spawn(w,cell.toImmutable(),SpawnReason.NATURAL)!=null)return;
            }
        }
    }
    public static Resident lure(ServerWorld w,Band b,BlockPos origin) {
        if(!w.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING))return null;
        if(w.getEntitiesByClass(Resident.class,new Box(origin).expand(12),Entity::isAlive).size()>=5)return null;
        int first=w.random.nextInt(4);
        for(int n=0;n<4;n++) {
            Species s=Species.get(b,(first+n)%4);
            for(int radius=1;radius<=2;radius++)for(Direction d:Direction.Type.HORIZONTAL) {
                var p=origin.offset(d,radius);
                for(int dy:new int[]{0,1,-1,-2}) {
                    if(Stratum.at(p.getY()+dy)!=b.layer)continue;
                    if(s.spawn(w,p.up(dy),SpawnReason.MOB_SUMMONED) instanceof Resident animal)return animal;
                }
            }
        }
        return null;
    }
}
