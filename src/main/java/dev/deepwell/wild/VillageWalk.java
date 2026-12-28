package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.ruins.SiteUse;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.Landform;
import dev.deepwell.world.Landmark;
import dev.deepwell.world.Stratum;
import java.util.EnumSet;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.GameRules;

/** A closed circuit with short legs. No point on the circuit leads into
 * the shaft, a merchant's space, the undercroft or a neighbouring cell. */
final class VillageWalk extends Goal {
    static final int LIMIT=6;
    private static final int[][] STOPS={
        {-14,1,-10},{-6,1,-10},{-3,1,-4},{-3,1,1},{-3,4,9},{-12,4,9},
        {-3,4,9},{-1,7,18},{2,7,18},{2,4,9},{13,4,9},{3,4,9},
        {3,1,1},{3,1,-4},{6,1,-10},{14,1,-10},{5,1,-10},{0,1,-12},{-5,1,-10}};
    private final Resident mob;
    private int index=-1,after=4,until;
    private BlockPos target;

    VillageWalk(Resident owner){
        mob=owner;
        setControls(EnumSet.of(Control.MOVE));
    }
    static boolean populate(ServerWorld w,Box area,Landmark site){
        if(!w.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING))return false;
        BlockPos room=site.point(-16,1,-11);
        // Do not infer missing inhabitants from a half-loaded entity index.
        // Wait until the entire street is ticking. Never take a ticket here.
        int cx=site.cx(),cz=site.cz();
        for(int x=(cx-22)>>4;x<=(cx+22)>>4;x++)
            for(int z=(cz-22)>>4;z<=(cz+22)>>4;z++)
                if(w.getChunkManager().getWorldChunk(x,z)==null
                        ||!w.shouldTick(new BlockPos(x*16,site.y(),z*16)))return false;
        if(!w.getBlockState(room).isOf(Catalog.COCOON))return false;
        Species s=Species.site(Ecology.LOCAL);
        int existing=w.getEntitiesByType(s.type,area,Entity::isAlive).size();
        if(existing>=LIMIT)return false;
        int added=0;
        for(int i=0;i<STOPS.length&&existing+added<LIMIT;i++){
            int n=(i*7+existing)%STOPS.length;
            BlockPos feet=stop(site,n);
            if(w.isPlayerInRange(feet.getX()+.5,feet.getY(),feet.getZ()+.5,3))continue;
            var local=s.spawn(w,feet,SpawnReason.NATURAL);
            if(local!=null){
                local.setPersistent();
                ((Resident)local).special((local.getUuid().getLeastSignificantBits()&1)==0);
                added++;
            }
        }
        return added>0;
    }
    private static BlockPos stop(Landmark site,int n){
        var p=STOPS[n];
        return site.point(p[0],p[1],p[2]);
    }
    @Override public boolean canStart(){
        if(mob.age<after||!mob.isOnGround()||!(mob.getWorld() instanceof ServerWorld w)||!Deepwell.inside(w))return false;
        after=mob.age+45+mob.getRandom().nextInt(68);
        var at=mob.getBlockPos();
        if(Stratum.at(at.getY())!=Stratum.CITY)return false;
        long seed=Surveyor.seed(w);
        Landmark site=Landmark.at(seed,new Landform(seed),at.getX(),at.getZ(),Stratum.CITY);
        if(!site.present()||!SiteUse.intact(w,site.marker(),Stratum.CITY)
                ||Math.abs(at.getY()-site.y())>9||at.getY()<site.y())return false;
        // Restore the closest leg after a save or after somebody edits a path.
        if(index<0 || stop(site,index).getSquaredDistance(at)>4){
            double best=81;
            index=-1;
            for(int i=0;i<STOPS.length;i++){
                double d=stop(site,i).getSquaredDistance(at);
                if(d<best){best=d;index=i;}
            }
            if(index<0)return false;
        }
        index=Math.floorMod(index+(mob.special()?-1:1),STOPS.length);
        target=stop(site,index);
        return w.isChunkLoaded(target)&&w.isAir(target)&&w.isAir(target.up())
                &&!w.isAir(target.down());
    }
    @Override public void start(){
        until=mob.age+154;
        if(!mob.getNavigation().startMovingTo(target.getX()+.5,target.getY(),target.getZ()+.5,.66))until=mob.age;
    }
    @Override public boolean shouldContinue(){
        return mob.age<until && !mob.getNavigation().isIdle();
    }
    @Override public void stop(){
        mob.getNavigation().stop();
        after=mob.age+(until<=mob.age?36:55+mob.getRandom().nextInt(110));
    }
}
