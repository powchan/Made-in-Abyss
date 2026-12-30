package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import java.util.EnumSet;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.RaycastContext;

final class Angling extends Goal {
    private final Resident fish;
    private FishingBobberEntity line;
    private int next,check,timeout,bite;
    Angling(Resident fish){
        this.fish=fish;
        setControls(EnumSet.of(Control.MOVE,Control.LOOK));
    }
    static boolean baited(ServerPlayerEntity p,FishingBobberEntity line){
        if(p.fishHook!=line||p.isSpectator()||!p.isAlive()||line.isRemoved()||line.getOwner()!=p
                ||p.getWorld()!=line.getWorld()||!p.getMainHandStack().isOf(Catalog.BAIT)
                ||!p.getOffHandStack().isOf(Items.FISHING_ROD)||line.getHookedEntity()!=null
                ||line.squaredDistanceTo(p)>32*32)return false;
        var w=p.getServerWorld();
        var pos=line.getBlockPos();
        return w.isChunkLoaded(pos)&&(w.getFluidState(pos).isIn(FluidTags.WATER)
                ||w.isAir(pos)&&line.getY()<pos.getY()+.22&&w.getFluidState(pos.down()).isIn(FluidTags.WATER));
    }
    static boolean clear(ServerWorld w,Entity e,Vec3d from,Vec3d to){
        return HuntingGround.loaded(w,from,to,0)&&w.raycast(new RaycastContext(
                from,to,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,e)).getType()==HitResult.Type.MISS;
    }
    private boolean wild(){
        return fish.isAlive()&&!fish.isPersistent()&&!fish.hasCustomName()&&!fish.isLeashed()&&!fish.hasVehicle()
                &&!fish.isInvulnerable()&&!fish.isAiDisabled()&&fish.isTouchingWater();
    }
    private static Vec3d food(FishingBobberEntity hook){return hook.getPos().add(0,-.32,0);}
    boolean atHook(FishingBobberEntity hook){
        return bite!=0&&fish.age<bite&&hook==line&&wild()&&fish.squaredDistanceTo(food(line))<1.44
                &&clear((ServerWorld)fish.getWorld(),fish,fish.getEyePos(),food(line));
    }
    @Override public boolean canStart(){
        if(fish.age<next||!(fish.getWorld() instanceof ServerWorld w)||!Deepwell.inside(w)||!wild())return false;
        next=fish.age+16+(fish.getId()&7);
        double nearest=12*12;
        line=null;
        for(var p:w.getPlayers()){
            var hook=p.fishHook;
            if(hook==null||!baited(p,hook))continue;
            double distance=fish.squaredDistanceTo(hook);
            if(distance>=nearest||!clear(w,fish,fish.getEyePos(),food(hook)))continue;
            nearest=distance;
            line=hook;
        }
        return line!=null;
    }
    @Override public void start(){
        fish.getNavigation().stop();
        timeout=fish.age+190;check=fish.age;bite=0;
    }
    @Override public boolean shouldContinue(){
        if(line==null||line.isRemoved()||fish.age>timeout||!wild())return false;
        if(fish.age<check)return true;
        check=fish.age+6;
        return line.getOwner() instanceof ServerPlayerEntity p&&baited(p,line)&&fish.squaredDistanceTo(line)<=14*14
                &&clear(p.getServerWorld(),fish,fish.getEyePos(),food(line));
    }
    @Override public void stop(){
        line=null;bite=0;next=fish.age+41;
        fish.getNavigation().stop();
    }
    @Override public void tick(){
        var w=(ServerWorld)fish.getWorld();
        Vec3d target=food(line);
        fish.getLookControl().lookAt(target.x,target.y,target.z);
        Vec3d d=target.subtract(fish.getPos());
        var delta=d.multiply(Math.min(.07/Math.max(.01,d.length()),.1));
        fish.setVelocity(fish.getVelocity().multiply(.58).add(delta));
        if(d.lengthSquared()>.76)return;
        if(bite==0&&line.getOwner() instanceof ServerPlayerEntity p){
            // Let just one of the nearby shoal take the bait. A competing
            // angler must have their own line to catch a second fish.
            for(var other:w.getEntitiesByClass(Resident.class,line.getBoundingBox().expand(2),
                    e->e!=fish&&e.angling!=null&&e.angling.atHook(line))){
                timeout=fish.age;return;
            }
            bite=timeout=fish.age+80;
            w.playSound(null,line.getBlockPos(),SoundEvents.ENTITY_FISHING_BOBBER_SPLASH,SoundCategory.NEUTRAL,.7f,1.08f);
            p.sendMessage(Text.translatable("deepwell.fish.bite",fish.getType().getName()),true);
        }
        if(bite>0&&(bite-fish.age)%6<2){
            w.spawnParticles(ParticleTypes.SPLASH,target.x,line.getY()+.1,target.z,7,.17,.09,.17,.05);
            w.spawnParticles(ParticleTypes.BUBBLE,target.x,target.y,target.z,4,.13,.08,.13,.03);
        }
    }
}
