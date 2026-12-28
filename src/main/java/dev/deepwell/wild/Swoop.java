package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.world.Stratum;
import java.util.EnumSet;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.*;
import net.minecraft.world.Difficulty;

/**
 * The passing bird at the rim is also a predator of wild lodgers in VI.
 * This never puts a player in the mob's attack slot. An animal led into
 * cover or given a bowl is safe even after the bird starts its descent.
 */
final class Swoop extends Goal {
    private final Resident bird;
    private Resident prey;
    private long next;
    private int flight;
    Swoop(Resident owner){
        bird=owner;
        setControls(EnumSet.of(Control.MOVE,Control.LOOK));
    }
    long next(){return next;}
    void restore(long after){
        prey=null;
        bird.special(false);
        next=Math.max(0L,Math.min(after,bird.getWorld().getTime()+1600));
    }
    private static boolean wild(Resident e){
        return e.isAlive()&&!e.isRemoved()&&!e.isPersistent()&&!e.hasCustomName()&&!e.isLeashed()
                &&!e.isAiDisabled()&&!e.hasVehicle()&&!e.hasPassengers()&&!e.isInvulnerable();
    }
    private boolean allowed(ServerWorld w){
        return Deepwell.inside(w)&&Stratum.at(bird.getBlockY())==Stratum.CITY
                &&w.getDifficulty()!=Difficulty.PEACEFUL&&!bird.sated(w)&&!bird.isLeashed()
                &&!bird.hasVehicle()&&!bird.hasPassengers()&&!bird.isTouchingWater();
    }
    private boolean exposed(ServerWorld w,Resident e){
        if(e==null||e.getWorld()!=w||!wild(e)||Stratum.at(e.getBlockY())!=Stratum.CITY
                ||bird.squaredDistanceTo(e)>22*22||e.isTouchingWater())return false;
        for(var p:w.getPlayers()){
            if(p.isSpectator())continue;
            if((p.squaredDistanceTo(e)<64&&p.isHolding(Items.BOWL))
                    ||(p.squaredDistanceTo(bird)<64&&p.isHolding(Catalog.TROUT)))return false;
        }
        // Check the whole short ray's chunk span. Looking for food must
        // not generate or load terrain beyond the simulation distance.
        var c=w.getChunkManager();
        int x=bird.getBlockX()>>4,z=bird.getBlockZ()>>4,tx=e.getBlockX()>>4,tz=e.getBlockZ()>>4;
        for(int u=Math.min(x,tx);u<=Math.max(x,tx);u++)
            for(int v=Math.min(z,tz);v<=Math.max(z,tz);v++)if(c.getWorldChunk(u,v)==null)return false;
        return bird.canSee(e);
    }
    @Override public boolean canStart(){
        if(!(bird.getWorld() instanceof ServerWorld w)||w.getTime()<next)return false;
        next=w.getTime()+50;
        if(!allowed(w))return false;
        double best=20*20;
        prey=null;
        for(var e:w.getEntitiesByClass(Resident.class,bird.getBoundingBox().expand(20,12,20),
                a->a.kind().siteIndex()==Ecology.YADONE)){
            double distance=bird.squaredDistanceTo(e);
            if(distance<best&&bird.getY()>e.getY()+1.75&&exposed(w,e)){
                prey=e;
                best=distance;
            }
        }
        return prey!=null;
    }
    @Override public boolean shouldContinue(){return prey!=null&&flight<85;}
    @Override public boolean shouldRunEveryTick(){return true;}
    @Override public void start(){
        bird.getNavigation().stop();
        bird.special(true);
        flight=0;
        bird.playSound(SoundEvents.ENTITY_PHANTOM_FLAP,1.08f,.66f);
    }
    @Override public void stop(){
        prey=null;
        bird.special(false);
        next=Math.max(next,bird.getWorld().getTime()+180);
    }
    @Override public void tick(){
        if(!(bird.getWorld() instanceof ServerWorld w)||!allowed(w)||!exposed(w,prey)){
            stop();return;
        }
        var toward=prey.getPos().subtract(bird.getPos());
        bird.getLookControl().lookAt(prey,28,22);
        bird.setYaw((float)Math.toDegrees(Math.atan2(-toward.x,toward.z)));
        if(++flight<=22){
            bird.setVelocity(bird.getVelocity().multiply(.36));
            if(flight==12)bird.playSound(SoundEvents.ENTITY_PHANTOM_FLAP,.97f,.81f);
            return;
        }
        if(toward.horizontalLengthSquared()<2.65&&Math.abs(toward.y)<1.42){
            // Attack a wild animal only. A check at the beak prevents taking
            // it through a low wall that the high eye can see over.
            var from=bird.getPos().add(0,.78,0);
            var to=prey.getPos().add(0,.42,0);
            var hit=w.raycast(new net.minecraft.world.RaycastContext(from,to,
                    net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                    net.minecraft.world.RaycastContext.FluidHandling.NONE,bird));
            if(hit.getType()==net.minecraft.util.hit.HitResult.Type.MISS){
                w.spawnParticles(ParticleTypes.CLOUD,to.x,to.y,to.z,6,.31,.17,.31,.02);
                bird.playSound(SoundEvents.ENTITY_FOX_EAT,.81f,.68f);
                prey.discard();bird.heal(3);
                next=w.getTime()+1600;
            }
            retreat();return;
        }
        var goal=toward.add(0,.69,0).normalize().multiply(.54);
        var step=bird.getVelocity().lerp(goal,.33);
        var box=bird.getBoundingBox().offset(step);
        for(int x=MathHelper.floor(box.minX-1)>>4;x<=MathHelper.floor(box.maxX+1)>>4;x++)
            for(int z=MathHelper.floor(box.minZ-1)>>4;z<=MathHelper.floor(box.maxZ+1)>>4;z++)
                if(w.getChunkManager().getWorldChunk(x,z)==null){retreat();return;}
        if(!w.getWorldBorder().contains(box)||!w.isSpaceEmpty(bird,box)){
            retreat();return;
        }
        bird.setVelocity(step);
    }
    private void retreat(){
        bird.setVelocity(0,.43,0);
        stop();
    }
}
