package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.*;
import java.util.EnumSet;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.effect.*;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;

/** A bath is effective only in the warm pool. Fish use their own swim
 * controls and abandon the approach if the bather moves out of the water. */
public final class SpringSchool extends Goal {
    private final Resident fish;
    private ServerPlayerEntity guest;
    private BlockPos vent;
    private int next,near,check;
    private Vec3d feet;
    SpringSchool(Resident animal){
        fish=animal;
        setControls(EnumSet.of(Control.MOVE,Control.LOOK));
    }

    private static boolean warm(ServerWorld w,BlockPos at){
        return w.isChunkLoaded(at)&&w.getBlockState(at).isOf(Catalog.STEAM)
                &&w.getBlockState(at.down()).isOf(Catalog.TERRACE)
                &&w.getBlockState(at.up()).isOf(net.minecraft.block.Blocks.WATER);
    }
    private boolean bathing(ServerPlayerEntity p){
        return p.isAlive()&&!p.isSpectator()&&p.getWorld()==fish.getWorld()&&p.isTouchingWater()
                &&p.getBlockPos().getSquaredDistance(vent)<=32&&p.squaredDistanceTo(fish)<=7*7;
    }

    @Override public boolean canStart(){
        if(next>fish.age||!fish.isTouchingWater()||!(fish.getWorld() instanceof ServerWorld w)
                ||!Deepwell.inside(w)||Stratum.at(fish.getBlockY())!=Stratum.GOBLETS)return false;
        next=fish.age+16;
        if(vent==null){
            long seed=Surveyor.seed(w);
            vent=RefugeSpring.vent(Landmark.forCell(seed,new Landform(seed),0,0,Stratum.GOBLETS));
        }
        if(fish.getBlockPos().getSquaredDistance(vent)>49||!warm(w,vent))return false;
        double best=50;
        guest=null;
        for(var p:w.getPlayers()){
            if(!bathing(p))continue;
            double d=p.squaredDistanceTo(fish);
            if(d>=best||!fish.canSee(p))continue;
            best=d;guest=p;
        }
        return guest!=null;
    }
    @Override public void start(){
        fish.getNavigation().stop();
        feet=guest.getPos();near=fish.age;check=fish.age;
    }
    @Override public boolean shouldContinue(){
        if(guest==null||!bathing(guest)||!fish.isTouchingWater())return false;
        if(fish.age<check)return true;
        check=fish.age+12;
        return warm((ServerWorld)fish.getWorld(),vent)&&fish.canSee(guest);
    }
    @Override public void stop(){
        guest=null;feet=null;fish.special(false);
        fish.getNavigation().stop();
    }
    @Override public void tick(){
        double angle=(fish.getId()&15)*Math.PI/8+fish.age*.054;
        var aim=guest.getPos().add(Math.cos(angle)*.55,.22,Math.sin(angle)*.55);
        fish.getLookControl().lookAt(aim.x,aim.y,aim.z);
        // AquaticMoveControl won't move without a path, and a full path to
        // the eye of a bather can fail on a one-block shelf. Steer gently
        // through water here, retaining normal collision in Resident.travel.
        Vec3d d=aim.subtract(fish.getPos());
        if(fish.horizontalCollision&&d.y>.1)d=new Vec3d(d.x*.18,Math.max(d.y,.6),d.z*.18);
        double distance=d.length();
        Vec3d thrust=distance<.005?Vec3d.ZERO:d.multiply(Math.min(.085/distance,.12));
        fish.setVelocity(fish.getVelocity().multiply(.52).add(thrust));
        if(guest.squaredDistanceTo(feet)>.16||guest.squaredDistanceTo(fish)>2.6){
            feet=guest.getPos();near=fish.age;fish.special(false);
            return;
        }
        fish.special(true);
        if(fish.age-near<60||guest.getHealth()>=guest.getMaxHealth()||guest.hasStatusEffect(StatusEffects.REGENERATION))return;
        if(!warm((ServerWorld)fish.getWorld(),vent)||!fish.canSee(guest))return;
        // The effect itself limits healing from a whole school. Never remove
        // poison, hollowing or strain; the hut still has its own uses.
        near=fish.age;
        guest.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION,100,0));
        guest.getServerWorld().spawnParticles(ParticleTypes.HAPPY_VILLAGER,aim.x,aim.y+.5,aim.z,5,.25,.14,.25,.02);
    }
}
