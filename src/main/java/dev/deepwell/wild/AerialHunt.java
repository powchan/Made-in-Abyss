package dev.deepwell.wild;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.*;

/** Server state for the three large aerial predators only. Flight uses actual
 * movement and block collisions, without repeatedly asking a navigator to
 * find ground paths in the shaft. */
final class AerialHunt {
    private final Hunter mob;
    private final boolean dragon,mist;
    private BlockPos home;
    private HuntingGround ground;
    private Vec3d patrol,shards;
    private int burstCooldown,rain,ruptured,dash;

    AerialHunt(Hunter h){
        mob=h;
        dragon=h.kind().skill.equals("turbinid");
        mist=h.kind().skill.equals("mist");
    }
    private HuntingGround ground(ServerWorld w){
        BlockPos p=mob.getBlockPos();
        if(ground==null||!ground.local(p))ground=new HuntingGround(w,p);
        return ground;
    }
    private boolean intruder(ServerWorld w,LivingEntity e){
        if(!e.isAlive()||e.getWorld()!=w||e==mob||e instanceof Resident r&&r.kind().trader
                ||e instanceof PlayerEntity p&&(p.isCreative()||p.isSpectator()))return false;
        if(e instanceof Hunter h&&h.kind()==mob.kind()||!Shallows.allows(mob,e))return false;
        if(mob.squaredDistanceTo(e)>36*36||ground(w).inside(w,e.getBlockPos()))return false;
        if(home==null)return true;
        Vec3d d=e.getPos().subtract(Vec3d.ofCenter(home));
        return dragon?d.lengthSquared()<40*40:mist?d.lengthSquared()<30*30:
                d.horizontalLengthSquared()<32*32&&Math.abs(d.y)<49;
    }
    boolean canReach(ServerWorld w,LivingEntity e) {
        return intruder(w,e)&&ground(w).clear(w,mob,mob.getEyePos(),e.getEyePos());
    }
    private void acquire(ServerWorld w){
        if(Shallows.rimJaw(mob))return;
        PlayerEntity nearest=null;
        double distance=mist?26*26:34*34;
        for(var p:w.getPlayers()){
            double d=mob.squaredDistanceTo(p);
            if(d>=distance||p.isSneaking()&&d>7*7||!canReach(w,p))continue;
            nearest=p;distance=d;
        }
        if(nearest!=null)mob.setTarget(nearest);
    }
    void travel(ServerWorld w) {
        Vec3d velocity=mob.getVelocity();
        if(velocity.lengthSquared()<1.0e-6)return;
        Vec3d from=mob.getPos(),to=from.add(velocity);
        var next=new BlockPos(MathHelper.floor(to.x),MathHelper.floor(to.y),MathHelper.floor(to.z));
        if(!w.isInBuildLimit(next)||!w.getWorldBorder().contains(next)||ground(w).inside(w,next)
                ||!HuntingGround.loaded(w,from,to,mob.getWidth()*.5)){
            mob.setVelocity(Vec3d.ZERO);dash=0;return;
        }
        mob.move(MovementType.SELF,velocity);
        mob.setVelocity(mob.getVelocity().multiply(.86));
    }
    void launch(Vec3d aim){
        dash=8;
        mob.setVelocity(aim.subtract(mob.getPos()).normalize().multiply(dragon?1.75:1.48));
        mob.velocityModified=true;
    }
    // A staggered or interrupted warning must not turn into an unmarked hit.
    void update(ServerWorld w,boolean busy,boolean pinching){
        if(home==null)home=mob.getBlockPos().toImmutable();
        if(dragon)scales(w);
        if(mist){
            if(mob.isOnFire())rupture();
            else if(ruptured>0)ruptured--;
        }
        if(ground(w).inside(w,mob.getBlockPos())){
            mob.setTarget(null);mob.setVelocity(Vec3d.ZERO);return;
        }
        var target=mob.getTarget();
        if(target!=null&&!intruder(w,target)){mob.setTarget(null);target=null;}
        if(busy){mob.setVelocity(Vec3d.ZERO);dash=0;return;}
        if(dash>0){dash--;return;}
        int phase=mob.age+mob.getId();
        if(target==null&&phase%12==0){acquire(w);target=mob.getTarget();}
        Vec3d destination;
        double speed;
        if(target!=null){
            mob.getLookControl().lookAt(target);
            Vec3d to=target.getPos().subtract(mob.getPos());
            double range=pinching?3:mist?6:dragon?8:7;
            if(to.lengthSquared()<range*range){mob.setVelocity(mob.getVelocity().multiply(.45));return;}
            destination=target.getPos();
            speed=mist?.19:dragon?.4:.49;
        }else{
            // The splitjaw patrols its own stretch of cliff vertically. The
            // others wheel over their territory instead of following the shaft.
            if(patrol==null||phase%32==0){
                double a=phase*.021;
                patrol=Vec3d.ofCenter(home).add(Math.cos(a)*(dragon?8:3),
                        Math.sin(a*1.7)*(dragon||mist?3:10),Math.sin(a)*(dragon?8:3));
            }
            destination=patrol;
            speed=mist?.075:.15;
        }
        Vec3d desired=destination.subtract(mob.getPos()).normalize().multiply(speed);
        mob.setVelocity(mob.getVelocity().multiply(.64).add(desired.multiply(.36)));
    }
    private void rupture(){
        if(ruptured==0){
            mob.playSound(SoundEvents.BLOCK_GLASS_BREAK,.7f,.64f);
            if(mob.getWorld() instanceof ServerWorld w)
                w.spawnParticles(ParticleTypes.CLOUD,mob.getX(),mob.getEyeY(),mob.getZ(),18,.85,.6,.85,.04);
        }
        ruptured=100;
    }
    float absorb(float amount){
        if(!mist)return amount;
        if(mob.isOnFire())rupture();
        return ruptured>0?amount:amount*.38f;
    }
    void impact(ServerWorld w,float amount){
        if(!dragon||amount<6||burstCooldown>0||ground(w).inside(w,mob.getBlockPos()))return;
        burstCooldown=120;rain=30;shards=mob.getEyePos();
        mob.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_BREAK,1.6f,.56f);
        w.spawnParticles(ParticleTypes.CRIT,shards.x,shards.y,shards.z,36,.8,.7,.8,.16);
        if(!mob.isAlive())spray(w);
    }
    private void scales(ServerWorld w){
        if(burstCooldown>0)burstCooldown--;
        if(rain>0){
            --rain;
            if(rain%5==0)w.spawnParticles(ParticleTypes.FALLING_SPORE_BLOSSOM,
                    shards.x,shards.y+1,shards.z,32,3.5,.3,3.5,.02);
            if(rain%10==0)spray(w);
        }
        if(burstCooldown>0||mob.getVelocity().lengthSquared()<.04||(mob.age+mob.getId())%3!=0)return;
        for(var near:w.getEntitiesByType(mob.kind().type,mob.getBoundingBox().expand(.15),LivingEntity::isAlive)){
            if(near==mob||!(near instanceof Hunter h)||h.flight==null||h.flight.burstCooldown>0)continue;
            Vec3d apart=h.getPos().subtract(mob.getPos());
            if(apart.dotProduct(mob.getVelocity().subtract(h.getVelocity()))<=0||!canCollide(w,h))continue;
            impact(w,6);
            h.flight.burstCooldown=120;
            Vec3d push=apart.normalize().multiply(.66);
            mob.setVelocity(push.multiply(-1));h.setVelocity(push);
            break;
        }
    }
    private boolean canCollide(ServerWorld w,Hunter other){
        return !ground(w).inside(w,mob.getBlockPos())&&!ground(w).inside(w,other.getBlockPos())
                &&ground(w).clear(w,mob,mob.getEyePos(),other.getEyePos());
    }
    private void spray(ServerWorld w){
        // The spill stays where the scales burst. Both the outward spray and
        // the final fall from above must be clear, so walls and roofs work.
        Box zone=new Box(shards.x-7,shards.y-7,shards.z-7,shards.x+7,shards.y+3,shards.z+7);
        for(var e:w.getEntitiesByClass(LivingEntity.class,zone,LivingEntity::isAlive)){
            if(!Shallows.allows(mob,e))continue;
            if(e instanceof Hunter h&&h.kind()==mob.kind()||e instanceof Resident r&&r.kind().trader
                    ||e instanceof PlayerEntity p&&(p.isCreative()||p.isSpectator()))continue;
            Vec3d eye=e.getEyePos();
            if(eye.squaredDistanceTo(shards)>49||ground(w).inside(w,e.getBlockPos())
                    ||!ground(w).clear(w,mob,shards,eye)||!ground(w).clear(w,mob,eye.add(0,3,0),eye))continue;
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON,100,1));
            w.spawnParticles(ParticleTypes.WITCH,eye.x,eye.y,eye.z,4,.4,.4,.4,.02);
        }
    }
    void write(NbtCompound tag){
        if(home!=null)tag.putLong("HuntingGround",home.asLong());
        if(dragon)tag.putInt("ScaleRecovery",burstCooldown);
        if(mist)tag.putInt("MembraneRecovery",ruptured);
    }
    void read(NbtCompound tag){
        if(tag.contains("HuntingGround",net.minecraft.nbt.NbtElement.LONG_TYPE))
            home=BlockPos.fromLong(tag.getLong("HuntingGround"));
        burstCooldown=MathHelper.clamp(tag.getInt("ScaleRecovery"),0,120);
        ruptured=MathHelper.clamp(tag.getInt("MembraneRecovery"),0,100);
    }
}
