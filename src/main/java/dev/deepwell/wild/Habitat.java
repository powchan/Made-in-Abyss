package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.depth.Band;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.Landform;
import dev.deepwell.world.Landmark;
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
        if(encounter(w,p,b))return;
        var zone=p.getBoundingBox().expand(48,26,48);
        if(hostile?w.getEntitiesByClass(HostileEntity.class,zone,Entity::isAlive).size()>=7
                 :w.getEntitiesByClass(Resident.class,zone,Entity::isAlive).size()>=8)return;
        Species s=Species.get(b,(hostile?4:0)+w.random.nextInt(4));
        if(hostile&&w.random.nextInt(4)==0){
            if(b.layer==Stratum.FOREST)s=Species.site(0);
            else if(b.layer==Stratum.GOBLETS)s=Species.site(1);
            else if(b.layer==Stratum.SEA)s=Species.site(2);
        }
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
    /** Checked once every six seconds, staggered per player. Old or modified
     * chunks without the original marker cannot acquire a settlement. */
    private static boolean encounter(ServerWorld w,ServerPlayerEntity p,Band b) {
        if(b.layer!=Stratum.CITY&&b.layer!=Stratum.GOBLETS&&b.layer!=Stratum.SEA&&b.layer!=Stratum.FOREST)return false;
        if(b.layer!=Stratum.CITY&&(p.isCreative()||w.getDifficulty()==Difficulty.PEACEFUL))return false;
        long seed=Surveyor.seed(w);
        BlockPos here=p.getBlockPos();
        Landmark site=Landmark.at(seed,new Landform(seed),here.getX(),here.getZ(),b.layer);
        if(!site.present()||!site.overlaps(here.getX(),here.getY(),here.getZ()))return false;
        BlockPos marker=site.marker();
        var chunk=w.getChunkManager().getWorldChunk(marker.getX()>>4,marker.getZ()>>4);
        if(chunk==null||!chunk.getBlockState(marker).isOf(b.block("landmark")))return false;
        Box area=new Box(marker).expand(42,26,42);
        if(b.layer==Stratum.CITY){
            // Try both stalls on the same tick, never spawn a second copy of an occupied stall.
            boolean weaver=stall(w,area,Species.site(3),site,-1);
            boolean cook=stall(w,area,Species.site(4),site,1);
            return weaver||cook;
        }
        Species s=Species.site(b.layer==Stratum.FOREST?0:b.layer==Stratum.GOBLETS?1:2);
        if(!w.getEntitiesByType(s.type,area,Entity::isAlive).isEmpty()||
                w.getEntitiesByClass(HostileEntity.class,area,Entity::isAlive).size()>=7)return false;
        int side=w.random.nextBoolean()?1:-1;
        for(int trial=0;trial<2;trial++,side=-side){
            BlockPos pos=switch(b.layer){
                case SEA -> site.point(side*18,-2,0);
                case GOBLETS -> site.point(-18+side*2,1,-23);
                // Perch on the wooden parapet, halfway between lamp posts.
                default -> site.point(side*2,2,-19);
            };
            if(!w.isPlayerInRange(pos.getX()+.5,pos.getY(),pos.getZ()+.5,16)
                    &&s.spawn(w,pos,SpawnReason.NATURAL)!=null)return true;
        }
        return false;
    }
    private static boolean stall(ServerWorld w,Box area,Species s,Landmark site,int side){
        if(!w.getEntitiesByType(s.type,area,Entity::isAlive).isEmpty())return false;
        return s.spawn(w,site.point(5*side,1,-2),SpawnReason.NATURAL)!=null
                ||s.spawn(w,site.point(8*side,1,2),SpawnReason.NATURAL)!=null;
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
