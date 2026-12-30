package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.world.Stratum;
import java.util.EnumSet;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.*;

/** A wild group may bunch up under Baracocha roots when a visible
 * Madokajack approaches. Solitary or stranded animals still have to flee. */
final class NestGuard extends Goal {
    private final Resident mouse;
    private PathAwareEntity bird;
    private BlockPos floor;
    private Resident neighbour;
    private int next,check,again,started,call;
    NestGuard(Resident mouse){
        this.mouse=mouse;
        setControls(EnumSet.of(Control.MOVE,Control.LOOK));
    }
    private static boolean wild(Resident a){
        return a.isAlive()&&!a.hasCustomName()&&!a.isPersistent()&&!a.isLeashed()&&!a.hasVehicle()&&!a.isAiDisabled();
    }
    private boolean live(PathAwareEntity e,double limit){
        return e!=null&&e.isAlive()&&e.getWorld()==mouse.getWorld()&&mouse.squaredDistanceTo(e)<=limit*limit;
    }
    private Resident companion(ServerWorld w){
        double best=49;
        Resident friend=null;
        for(var a:w.getEntitiesByType(mouse.getType(),mouse.getBoundingBox().expand(7,2,7),e->e!=mouse&&e.isAlive())){
            if(!(a instanceof Resident r)||!wild(r))continue;
            double dist=mouse.squaredDistanceTo(r);
            if(dist<best&&mouse.canSee(r)){friend=r;best=dist;}
        }
        return friend;
    }
    private boolean root(ServerWorld w,BlockPos p){
        return w.isChunkLoaded(p)&&w.getBlockState(p.up(2)).isOf(Catalog.FRUIT_VINE)
                &&w.getBlockState(p.up(3)).isOf(Catalog.ROOT)
                &&w.isAir(p)&&w.getBlockState(p.down()).isSideSolidFullSquare(w,p.down(),Direction.UP);
    }
    private BlockPos nest(ServerWorld w){
        // Only on an alarm, once per approach. One horizontal plane, no
        // unloaded columns and no scans through the whole vertical cave.
        BlockPos best=null;
        double score=Double.NEGATIVE_INFINITY;
        var p=mouse.getBlockPos();
        for(var test:BlockPos.iterate(p.add(-5,0,-5),p.add(5,0,5))){
            if(!root(w,test))continue;
            // Prefer the back of the cluster. Both animals consider the
            // same pair of positions even if they approach from opposite sides.
            var v=Vec3d.ofBottomCenter(test);
            double candidate=v.distanceTo(bird.getPos())-.24*(v.distanceTo(mouse.getPos())+v.distanceTo(neighbour.getPos()));
            if(candidate>score){score=candidate;best=test.toImmutable();}
        }
        return best;
    }
    @Override public boolean canStart(){
        if(mouse.age<next||!wild(mouse)||!(mouse.getWorld() instanceof ServerWorld w)
                ||!Deepwell.inside(w)||Stratum.at(mouse.getBlockY())!=Stratum.FAULT)return false;
        next=mouse.age+14+(mouse.getId()&3);
        bird=null;
        double distance=18*18;
        for(var h:w.getEntitiesByType(Species.site(Ecology.JACK).type,mouse.getBoundingBox().expand(18,12,18),
                e->e.isAlive()&&e.isAttackable())){
            double d=mouse.squaredDistanceTo(h);
            if(d<distance&&mouse.canSee(h)){distance=d;bird=h;}
        }
        if(bird==null)return false;
        neighbour=companion(w);
        if(neighbour==null){bird=null;return false;}
        floor=nest(w);
        if(floor==null){bird=null;neighbour=null;return false;}
        return true;
    }
    @Override public void start(){
        started=check=again=mouse.age;
        mouse.getNavigation().stop();
        if(mouse.getId()<neighbour.getId()&&mouse.age>=call){
            mouse.playSound(SoundEvents.ENTITY_RABBIT_AMBIENT,.74f,1.62f);
            call=mouse.age+120;
        }
    }
    private boolean together(){
        Vec3d here=Vec3d.ofBottomCenter(floor);
        return here.squaredDistanceTo(mouse.getPos())<2.25&&here.squaredDistanceTo(neighbour.getPos())<2.25
                &&mouse.squaredDistanceTo(neighbour)<3.3;
    }
    @Override public boolean shouldContinue(){
        if(!wild(mouse)||!live(bird,21)||!live(neighbour,8)||!wild(neighbour))return false;
        if(mouse.age<check)return true;
        check=mouse.age+8;
        if(!root((ServerWorld)mouse.getWorld(),floor)||!mouse.canSee(neighbour))return false;
        return mouse.age-started<64||together();
    }
    @Override public void tick(){
        mouse.getLookControl().lookAt(bird,36,36);
        var here=Vec3d.ofBottomCenter(floor);
        if(mouse.squaredDistanceTo(here)<.68){
            mouse.getNavigation().stop();
        }else if(mouse.age>=again){
            mouse.getNavigation().startMovingTo(here.x,here.y,here.z,1.16);
            again=mouse.age+10;
        }
        mouse.special(together());
    }
    @Override public void stop(){
        mouse.special(false);mouse.getNavigation().stop();
        neighbour=null;bird=null;floor=null;next=mouse.age+21;
    }
}
