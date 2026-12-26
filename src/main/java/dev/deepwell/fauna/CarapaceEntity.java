package dev.deepwell.fauna;

import dev.deepwell.wild.Shallows;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** A visible wind-up locks the attack, leaving a real dodge/whistle window. */
public final class CarapaceEntity extends HostileEntity {
    private static final TrackedData<Byte> POSTURE = DataTracker.registerData(CarapaceEntity.class, TrackedDataHandlerRegistry.BYTE);
    private final ServerBossBar bar;
    private int windup, stunned, cooldown = 32, refractory;
    private Vec3d aim = Vec3d.ZERO;
    private boolean volley;

    public CarapaceEntity(EntityType<? extends CarapaceEntity> type, World world) {
        super(type,world);
        bar = emperor() && !world.isClient ? new ServerBossBar(getDisplayName(),BossBar.Color.PURPLE,BossBar.Style.NOTCHED_10) : null;
        experiencePoints = emperor() ? 65 : 7;
    }
    public boolean emperor() { return getType()==Fauna.EMPEROR; }
    public boolean spined() { return getType()==Fauna.SPINEBACK; }
    public boolean charging() { return dataTracker.get(POSTURE)==1; }
    public boolean exposed() { return dataTracker.get(POSTURE)==-1; }
    @Override protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(POSTURE,(byte)0);
    }
    @Override protected void initGoals() {
        goalSelector.add(0,new SwimGoal(this));
        goalSelector.add(2,new MeleeAttackGoal(this,1.05,false));
        goalSelector.add(4,new WanderAroundFarGoal(this,.88));
        goalSelector.add(5,new LookAtEntityGoal(this,PlayerEntity.class,10));
        goalSelector.add(6,new LookAroundGoal(this));
        targetSelector.add(1,new RevengeGoal(this));
        targetSelector.add(2,new ActiveTargetGoal<>(this,PlayerEntity.class,true,
                target -> !Shallows.protectedExplorer(target)&&(!spined() || !target.isSneaking() || target.squaredDistanceTo(this)<25)));
    }
    @Override public void setTarget(LivingEntity target) {
        if(!Shallows.protectedExplorer(target))super.setTarget(target);
    }
    @Override public boolean tryAttack(Entity target) {
        return stunned <= 0 && windup <= 0 && !Shallows.protectedExplorer(target) && super.tryAttack(target);
    }
    @Override public boolean damage(DamageSource source, float amount) {
        if (source.getAttacker() instanceof LivingEntity && !spined()) amount *= exposed() ? 1.45f : .72f;
        return super.damage(source,amount);
    }
    @Override protected SoundEvent getAmbientSound() { return spined()?SoundEvents.ENTITY_FOX_AGGRO:SoundEvents.ENTITY_SHULKER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource damage) { return SoundEvents.ENTITY_TURTLE_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_RAVAGER_DEATH; }
    @Override public void onStartedTrackingBy(ServerPlayerEntity player) {
        super.onStartedTrackingBy(player);
        if (bar != null) bar.addPlayer(player);
    }
    @Override public void onStoppedTrackingBy(ServerPlayerEntity player) {
        super.onStoppedTrackingBy(player);
        if (bar != null) bar.removePlayer(player);
    }

    public boolean interrupt(boolean white) {
        if (refractory>0 || stunned>0 || (emperor() && windup==0)) return false;
        windup = 0;
        stunned = white ? 68 : 42;
        refractory = 120;
        cooldown = stunned+28;
        dataTracker.set(POSTURE,(byte)-1);
        getNavigation().stop();
        playSound(SoundEvents.BLOCK_GLASS_BREAK,1f,.63f);
        if (getWorld() instanceof ServerWorld world)
            world.spawnParticles(ParticleTypes.CRIT,getX(),getEyeY(),getZ(),28,.5,.3,.5,.1);
        return true;
    }

    @Override protected void mobTick() {
        super.mobTick();
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (bar!=null) bar.setPercent(Math.min(1,getHealth()/getMaxHealth()));
        if (refractory>0) refractory--;
        if (cooldown>0) cooldown--;
        if (Shallows.protectedExplorer(getTarget())) {
            setTarget(null);
            getNavigation().stop();
            windup=0;
            if(stunned==0)dataTracker.set(POSTURE,(byte)0);
        }
        if (stunned>0) {
            getNavigation().stop();
            if (--stunned==0) dataTracker.set(POSTURE,(byte)0);
            return;
        }
        if (windup>0) {
            getNavigation().stop();
            if (windup%4==0) {
                if (volley) world.spawnParticles(ParticleTypes.WITCH,aim.x,aim.y,aim.z,10,.32,.24,.32,.01);
                else circle(world,radius(),.16,false);
            }
            if (--windup==0) {
                dataTracker.set(POSTURE,(byte)0);
                if (volley) shoot(world); else quake(world);
                cooldown = emperor() ? (getHealth() < getMaxHealth()/2 ? 47 : 69) : 76;
            }
            return;
        }
        LivingEntity target = getTarget();
        if (cooldown>0 || target==null || !target.isAlive() || !canSee(target)) return;
        double range=squaredDistanceTo(target);
        volley = spined() || emperor() && range>81;
        if (range > (volley ? 22*22 : radius()*radius())) return;
        windup = spined()? 17 : emperor()? 32 : 22;
        dataTracker.set(POSTURE,(byte)1);
        getNavigation().stop();
        aim = target.getPos().add(0,target.getHeight()*.52,0).add(target.getVelocity().multiply(5,0,5));
        playSound(volley ? SoundEvents.ENTITY_SPIDER_AMBIENT : SoundEvents.ENTITY_IRON_GOLEM_REPAIR,1.5f,.6f);
        if (emperor()) {
            for (var player : world.getPlayers()) if (squaredDistanceTo(player)<32*32)
                player.sendMessage(Text.translatable(volley?"deepwell.bell.volley":"deepwell.bell.quake"),true);
        }
    }
    private double radius() { return emperor() ? 9 : 4.5; }
    private void circle(ServerWorld world, double r, double y, boolean blast) {
        for (int i=0; i<24; i++) {
            double angle = i*Math.PI/12;
            world.spawnParticles(blast ? ParticleTypes.CLOUD : ParticleTypes.FLAME,
                    getX()+Math.cos(angle)*r,getY()+y,getZ()+Math.sin(angle)*r,1,0,0,0,0);
        }
    }
    private void quake(ServerWorld world) {
        double r=radius();
        circle(world,r,.4,true);
        circle(world,r*.5,.4,true);
        playSound(SoundEvents.ENTITY_GENERIC_EXPLODE,1f,.52f);
        for (PlayerEntity p : world.getPlayers()) {
            if (p.isCreative() || p.isSpectator() || Shallows.protectedExplorer(p) || !p.isOnGround() || Math.abs(p.getY()-getY())>2.5
                    || p.squaredDistanceTo(this)>r*r || !canSee(p)) continue;
            if (p.damage(getDamageSources().mobAttack(this),emperor()? 11:6)) {
                p.takeKnockback(.94,getX()-p.getX(),getZ()-p.getZ());
                p.velocityModified = true;
            }
        }
    }
    private void shoot(ServerWorld world) {
        int count=emperor()?2:1;
        Vec3d delta=aim.subtract(getEyePos());
        for (int i=-count;i<=count;i++) {
            var bolt=new SpineEntity(Fauna.SPINE,world);
            bolt.setOwner(this);
            bolt.setPosition(getEyePos());
            var direction=delta.rotateY(i*.145f);
            bolt.setVelocity(direction.x,direction.y+.006*delta.lengthSquared(),direction.z,1.32f,.4f);
            world.spawnEntity(bolt);
        }
        playSound(SoundEvents.ENTITY_ARROW_SHOOT,1.3f,.78f);
    }
    @Override public void writeCustomDataToNbt(NbtCompound tag) {
        super.writeCustomDataToNbt(tag);
        tag.putInt("Interrupted",stunned);
        tag.putInt("Refractory",refractory);
        tag.putInt("Rest",cooldown);
    }
    @Override public void readCustomDataFromNbt(NbtCompound tag) {
        super.readCustomDataFromNbt(tag);
        stunned = tag.getInt("Interrupted");
        refractory = tag.getInt("Refractory");
        cooldown = Math.max(20,tag.getInt("Rest"));
        dataTracker.set(POSTURE,stunned>0?(byte)-1:(byte)0);
        if (bar!=null) bar.setName(getDisplayName());
    }
}
