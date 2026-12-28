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
    // All parties share one shaft. Use game time, never player count, for
    // shallow encounters. Weak keys leave no references to closed servers.
    private static final java.util.Map<ServerWorld,Cadence> SHALLOW=new java.util.WeakHashMap<>();
    private static final class Cadence {
        long nextRim,nextForest;
        boolean due(boolean rim,long now){
            if(now<(rim?nextRim:nextForest))return false;
            if(rim)nextRim=now+600;
            else nextForest=now+240;
            return true;
        }
    }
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
        if(b.layer==Stratum.RIM||b.layer==Stratum.FOREST){
            if(!p.isCreative()&&w.getDifficulty()!=Difficulty.PEACEFUL&&shallow(w,p,b,here))return;
            hostile=false;
        }else if(encounter(w,p,b))return;
        if(new Niches(w,p,b.layer).visit())return;
        var zone=p.getBoundingBox().expand(48,26,48);
        if(hostile?w.getEntitiesByClass(HostileEntity.class,zone,Entity::isAlive).size()>=7
                 :w.getEntitiesByClass(Resident.class,zone,Entity::isAlive).size()>=8)return;
        if(hostile&&aerial(w,here,b.layer))return;
        Species s=background(w,b);
        if(s!=null)ledge(w,b,here,s,s.hunter,zone);
    }
    private static boolean shallow(ServerWorld w,ServerPlayerEntity p,Band b,BlockPos here){
        boolean rim=b.layer==Stratum.RIM;
        if(rim&&!Shallows.clearOfLanding(w,here))return false;
        long now=w.getTime();
        Cadence cadence=SHALLOW.computeIfAbsent(w,key->new Cadence());
        if(!cadence.due(rim,now)||w.random.nextInt(rim?8:2)!=0)return false;
        if(rim){
            if(!aerial(w,here,b.layer))return false;
            cadence.nextRim=now+6000;
        }else{
            Species bird=Species.site(0);
            var zone=new Box(here).expand(64,48,64);
            if(!w.getEntitiesByType(bird.type,zone,Entity::isAlive).isEmpty())return false;
            if(!new Niches(w,p,b.layer).roost()&&!ledge(w,b,here,bird,true,zone))return false;
            cadence.nextForest=now+1200;
        }
        return true;
    }
    private static boolean ledge(ServerWorld w,Band b,BlockPos here,Species s,boolean hostile,Box zone){
        if(w.getEntitiesByType(s.type,zone,Entity::isAlive).size()>=2)return false;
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
                if(s.spawn(w,cell.toImmutable(),SpawnReason.NATURAL)!=null)return true;
            }
        }
        return false;
    }
    private static Species background(ServerWorld w,Band band){
        return switch(band.layer){
            case RIM -> Species.site(Ecology.HAMMER);
            case GOBLETS -> Species.site(w.random.nextBoolean()?Ecology.BEAR:Ecology.TROUT);
            case SEA -> Species.site(Ecology.HAMA);
            case CITY -> Species.site(Ecology.YADONE);
            default -> null;
        };
    }
    /** Keep the central descent open. In layer six the lower ledges around
     * the shaft are dragon territory. Old terrain needs no special blocks. */
    private static boolean aerial(ServerWorld w,BlockPos here,Stratum layer){
        int y=here.getY();
        boolean city=layer==Stratum.CITY;
        boolean rim=layer==Stratum.RIM;
        if(!city&&layer!=Stratum.FAULT&&!rim)return false;
        if(!rim&&w.random.nextInt(city?2:3)!=0)return false;
        if(city&&HuntingGround.sheltered(w,here))return false;
        boolean nest=city&&y<=-256;
        int choice=city?(w.random.nextInt(4)<(nest?3:1)?5:7):6;
        var species=Species.site(choice);
        var region=new Box(here).expand(64,56,64);
        var nearby=w.getEntitiesByClass(Hunter.class,region,h->h.isAlive()&&h.kind().aerial);
        if(nearby.size()>=2||nearby.stream().anyMatch(h->h.kind()==species))return false;
        Landform land=new Landform(Surveyor.seed(w));
        var axis=land.axis(here.getX(),here.getZ());
        for(int attempt=0;attempt<9;attempt++){
            double angle=w.random.nextDouble()*Math.PI*2;
            int radius=(city?22:23)+w.random.nextInt(city?14:23);
            int x=axis.x()+(int)Math.round(Math.cos(angle)*radius);
            int z=axis.z()+(int)Math.round(Math.sin(angle)*radius);
            int h=rim?Stratum.RIM.bottom()+w.random.nextInt(Shallows.RIM_CEILING-Stratum.RIM.bottom()):
                    choice==5&&nest?-274+w.random.nextInt(10):y+w.random.nextInt(23)-11;
            var spot=new BlockPos(x,h,z);
            if(Stratum.at(h)!=layer||spot.getSquaredDistance(here)>40*40||w.isPlayerInRange(x+.5,h,z+.5,rim?30:24))continue;
            var chunk=w.getChunkManager().getWorldChunk(x>>4,z>>4);
            if(chunk==null||!chunk.getBlockState(spot).isAir()||w.getLightLevel(LightType.BLOCK,spot)>5)continue;
            if(!city){
                int wallX=x+(int)Math.round(Math.cos(angle)*10);
                int wallZ=z+(int)Math.round(Math.sin(angle)*10);
                if(!land.column(wallX,wallZ).rock(h))continue;
            }
            var arrival=species.spawn(w,spot,SpawnReason.NATURAL);
            if(arrival!=null){
                if(nest&&choice==Ecology.DRAGON&&nearby.isEmpty()&&w.random.nextInt(3)==0&&arrival instanceof Hunter first)
                    challenge(w,first,here);
                return true;
            }
        }
        return false;
    }
    /** The rare lower-city contest uses both existing aerial slots. No
     * extra attempts near a player, on a blocked flight path or in a sheltered settlement. */
    public static boolean challenge(ServerWorld w,Hunter first,BlockPos observer){
        if(!Deepwell.inside(w)||w.getDifficulty()==Difficulty.PEACEFUL||
                !w.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING)||
                first.getWorld()!=w||!first.isAlive()||first.age>1||first.kind()!=Species.site(Ecology.DRAGON)
                ||first.flight==null||first.flight.displaying()||first.getTarget()!=null)return false;
        var here=first.getBlockPos();
        if(here.getY()<-275||here.getY()>-264||HuntingGround.sheltered(w,here)
                ||w.isPlayerInRange(first.getX(),first.getY(),first.getZ(),24))return false;
        var ground=new HuntingGround(w,here);
        if(!w.getEntitiesByClass(Hunter.class,new Box(here).expand(64,56,64),
                h->h!=first&&h.isAlive()&&h.kind().aerial).isEmpty())return false;
        int start=w.random.nextInt(8);
        for(int n=0;n<8;n++){
            double angle=(start+n)*Math.PI*.25;
            int dx=(int)Math.round(16*Math.cos(angle)),dz=(int)Math.round(16*Math.sin(angle));
            var p=here.add(dx,0,dz);
            if(p.getSquaredDistance(observer)>40*40||!w.isChunkLoaded(p)
                    ||w.isPlayerInRange(p.getX()+.5,p.getY(),p.getZ()+.5,24)
                    ||w.getLightLevel(LightType.BLOCK,p)>5)continue;
            var destination=first.getEyePos().add(dx,0,dz);
            if(!HuntingGround.loaded(w,first.getPos(),destination,first.getWidth()*.5)
                    ||!ground.clear(w,first,first.getEyePos(),destination)
                    ||!w.isSpaceEmpty(first.getBoundingBox().stretch(dx,0,dz)))continue;
            if(first.kind().spawn(w,p,SpawnReason.NATURAL) instanceof Hunter second){
                first.flight.faceOff(second,false);
                second.flight.faceOff(first,true);
                return true;
            }
        }
        return false;
    }
    /** Checked once every six seconds, staggered per player. Old or modified
     * chunks without the original marker cannot acquire a settlement. */
    private static boolean encounter(ServerWorld w,ServerPlayerEntity p,Band b) {
        if(b.layer!=Stratum.CITY)return false;
        long seed=Surveyor.seed(w);
        BlockPos here=p.getBlockPos();
        Landmark site=Landmark.at(seed,new Landform(seed),here.getX(),here.getZ(),b.layer);
        if(!site.present()||!site.overlaps(here.getX(),here.getY(),here.getZ()))return false;
        BlockPos marker=site.marker();
        var chunk=w.getChunkManager().getWorldChunk(marker.getX()>>4,marker.getZ()>>4);
        if(chunk==null||!chunk.getBlockState(marker).isOf(b.block("landmark")))return false;
        Box area=new Box(marker).expand(42,26,42);
        // Try both stalls on the same tick, never spawn a second copy of an occupied stall.
        boolean weaver=stall(w,area,Species.site(3),site,-1);
        boolean cook=stall(w,area,Species.site(4),site,1);
        boolean villagers=VillageWalk.populate(w,area,site);
        return villagers||weaver||cook;
    }
    private static boolean stall(ServerWorld w,Box area,Species s,Landmark site,int side){
        if(!w.getEntitiesByType(s.type,area,Entity::isAlive).isEmpty())return false;
        return s.spawn(w,site.point(5*side,1,-2),SpawnReason.NATURAL)!=null
                ||s.spawn(w,site.point(8*side,1,2),SpawnReason.NATURAL)!=null;
    }
    /** Old roosts only attract nearby animals. A bait block can no longer
     * introduce an extinct species, clone a traveller's pet or create stock. */
    public static Resident lure(ServerWorld w,Band band,BlockPos origin) {
        if(!w.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING))return null;
        double best=16*16;
        Resident visitor=null;
        for(var r:w.getEntitiesByClass(Resident.class,new Box(origin).expand(16),Entity::isAlive)){
            if(!r.kind().current()||r.kind().trader||r.isPersistent()||r.hasCustomName()
                    ||r.kind().band!=band||Stratum.at(r.getBlockY())!=band.layer)continue;
            double d=origin.getSquaredDistance(r.getBlockPos());
            if(d<best){best=d;visitor=r;}
        }
        if(visitor!=null)visitor.getNavigation().startMovingTo(origin.getX()+.5,origin.getY()+1,origin.getZ()+.5,1.0);
        return visitor;
    }
}
