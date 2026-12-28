package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.world.Stratum;
import java.util.EnumSet;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Difficulty;

/**
 * A young animal crawls to a feeding lip and takes root. The lip is a
 * worldgen block. Maturation never replaces a block or places one in a
 * player's house. An adult can't uproot itself when its lip is cut away.
 */
final class Burrow extends Goal {
    private final Resident animal;
    private int search,call,feeding;
    private BlockPos lip;
    Burrow(Resident animal){
        this.animal=animal;
        setControls(EnumSet.of(Control.MOVE,Control.LOOK,Control.JUMP));
    }
    private boolean mouth(ServerWorld w,BlockPos floor){
        if(!w.isChunkLoaded(floor)||!w.getBlockState(floor).isOf(Catalog.PITCHER))return false;
        return w.getBlockState(floor.up()).getCollisionShape(w,floor.up()).isEmpty();
    }
    @Override public boolean canStart() {
        if(animal.special())return true;
        if(animal.age<60||animal.age<search||animal.hasVehicle())return false;
        search=animal.age+60;
        var w=(ServerWorld)animal.getWorld();
        if(!Deepwell.inside(w)||Stratum.at(animal.getBlockY())!=Stratum.FAULT)return false;
        for(var f:BlockPos.iterateOutwards(animal.getBlockPos().down(),4,1,4)){
            if(mouth(w,f)){
                lip=f.toImmutable();
                return true;
            }
        }
        return false;
    }
    @Override public boolean shouldContinue(){
        return animal.special()||lip!=null&&animal.age<search&&!animal.hasVehicle();
    }
    @Override public void stop(){lip=null;}
    @Override public void start(){
        animal.getNavigation().stop();
        if(!animal.special())animal.getNavigation().startMovingTo(lip.getX()+.5,lip.getY()+1,lip.getZ()+.5,.66);
    }
    @Override public void tick(){
        var w=(ServerWorld)animal.getWorld();
        var floor=animal.getBlockPos().down();
        if(animal.hasVehicle()||animal.isTouchingWater())return;
        if(!mouth(w,floor)){
            // Pathfinding may accept a neighbour of a solid target. The
            // last step must land on the actual mouth, not on the bank.
            if(!animal.special()&&lip!=null&&mouth(w,lip)
                    &&floor.getSquaredDistance(lip)<=2&&lip.getY()==floor.getY())
                animal.getMoveControl().moveTo(lip.getX()+.5,lip.getY()+1,lip.getZ()+.5,.66);
            return;
        }
        if(!animal.special()){
            animal.getNavigation().stop();
            animal.special(true);
            animal.playSound(SoundEvents.BLOCK_ROOTED_DIRT_PLACE,.72f,.62f);
        }
        if(animal.age<call)return;
        call=animal.age+20;
        if(!Deepwell.inside(w)||Stratum.at(floor.getY())!=Stratum.FAULT)return;
        w.spawnParticles(ParticleTypes.FALLING_NECTAR,animal.getX(),animal.getY()+.68,animal.getZ(),3,.35,.1,.35,.013);
        if(w.getDifficulty()==Difficulty.PEACEFUL||animal.age<feeding)return;

        // A single wild mouse can follow the scent. A hand-fed mouse or
        // one following a fruit-bearing player is safe, even with no owner.
        Resident nearest=null;
        double distance=37;
        for(var prey:w.getEntitiesByClass(Resident.class,animal.getBoundingBox().expand(6,1,6),
                m->m.kind().siteIndex()==Ecology.MOUSE&&m.isAlive()&&!m.isPersistent()&&!m.hasCustomName()&&!m.hasVehicle()&&!m.isLeashed())){
            double d=animal.squaredDistanceTo(prey);
            if(d<distance&&animal.canSee(prey)){
                nearest=prey;
                distance=d;
            }
        }
        if(nearest==null)return;
        for(var player:w.getPlayers()){
            if(!player.isSpectator()&&player.squaredDistanceTo(nearest)<64&&player.isHolding(Catalog.FRUIT))return;
        }
        if(distance>1.82){
            nearest.getNavigation().startMovingTo(animal,.82);
            return;
        }
        if(!mouth(w,nearest.getBlockPos().down()))return;
        nearest.discard();
        feeding=animal.age+1000;
        animal.heal(4);
        animal.playSound(SoundEvents.ENTITY_SLIME_SQUISH,.66f,.68f);
        w.spawnParticles(ParticleTypes.COMPOSTER,animal.getX(),animal.getY()+.4,animal.getZ(),8,.31,.2,.31,.025);
    }
}
