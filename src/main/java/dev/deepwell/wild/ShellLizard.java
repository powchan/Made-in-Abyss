package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.field.ExpeditionWeather;
import dev.deepwell.world.Stratum;
import net.minecraft.entity.*;
import net.minecraft.entity.data.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

/** A Daiokaburi lives inside its egg. It defends the few steps within
 * reach of its beak. It won't cross an entire room to reach a visitor. */
public final class ShellLizard extends Resident {
    private static final TrackedData<Byte> STAGE=DataTracker.registerData(ShellLizard.class,TrackedDataHandlerRegistry.BYTE);
    private static final int PERIOD=12000,MAX=3;
    private int activeTicks,rest;
    private int wind;
    private ServerPlayerEntity prey;

    public ShellLizard(EntityType<? extends ShellLizard> type,World w){super(type,w);}
    @Override protected void initGoals(){kind().wander(this,goalSelector);}
    @Override protected void initDataTracker(){
        super.initDataTracker();
        dataTracker.startTracking(STAGE,(byte)0);
    }
    public int stage(){return dataTracker.get(STAGE);}
    private static float factor(int step){return 1+step*.25f;}
    public static float sizeOf(Entity animal){
        return animal instanceof ShellLizard l?factor(l.stage()):1;
    }
    @Override public void onTrackedDataSet(TrackedData<?> data){
        super.onTrackedDataSet(data);
        if(STAGE.equals(data))calculateDimensions();
    }
    @Override public EntityDimensions getDimensions(EntityPose pose){
        if(dataTracker==null||stage()==0)return super.getDimensions(pose);
        var d=kind().data;
        float f=factor(stage());
        return EntityDimensions.changing(d.width()*f,d.height()*f);
    }

    // Only count active ticks. Never expand into a ceiling, another living
    // creature, a vehicle, or a chunk that would have to be brought into range.
    private void grow(ServerWorld w){
        int current=stage();
        if(current==MAX)return;
        activeTicks=Math.min(PERIOD*MAX,activeTicks+1);
        if(activeTicks<(current+1)*PERIOD||age%100!=0)return;
        if(hasVehicle()||hasPassengers())return;
        var d=kind().data;
        double k=factor(current+1);
        double r=d.width()*k*.5;
        var box=new Box(getX()-r,getY(),getZ()-r,getX()+r,getY()+d.height()*k,getZ()+r);
        for(int x=MathHelper.floor(box.minX-1)>>4;x<=MathHelper.floor(box.maxX+1)>>4;x++)
            for(int z=MathHelper.floor(box.minZ-1)>>4;z<=MathHelper.floor(box.maxZ+1)>>4;z++)
                if(w.getChunkManager().getWorldChunk(x,z)==null)return;
        if(!w.getWorldBorder().contains(box)||!w.isSpaceEmpty(this,box)
                ||!w.getOtherEntities(this,box,e->e instanceof LivingEntity).isEmpty())return;
        dataTracker.set(STAGE,(byte)(current+1));
    }
    private boolean reachable(ServerPlayerEntity p,double reach){
        return p!=null&&p.getWorld()==getWorld()&&p.isAlive()&&!p.isRemoved()&&!p.isSpectator()&&!p.isCreative()
                &&!p.getAbilities().invulnerable&&Math.abs(p.getY()-getY())<1.6
                &&squaredDistanceTo(p)<=reach*reach&&canSee(p);
    }
    private void settle(int ticks){
        if(wind!=0||prey!=null){prey=null;wind=0;setAttacking(false);}
        rest=Math.max(rest,ticks);
    }
    @Override protected void mobTick(){
        super.mobTick();
        if(getWorld() instanceof ServerWorld w)defend(w,w.getTime());
    }
    void defend(ServerWorld w,long sky){
        if(rest>0)rest--;
        if(!Deepwell.inside(w)||Stratum.at(getBlockY())!=Stratum.CITY){
            special(false);if(wind>0)settle(40);
            return;
        }
        grow(w);
        if((age+getId())%10==0||wind==1)special(ExpeditionWeather.intensity(w,getBlockPos(),sky)>0);
        if(special()){
            getNavigation().stop();
            settle(32);return;
        }
        if(w.getDifficulty()==Difficulty.PEACEFUL||sated(w)){
            if(wind>0)settle(40);return;
        }
        double reach=1.68+getWidth()*.5;
        if(wind>0){
            getNavigation().stop();
            if(!reachable(prey,reach+.65)){settle(52);return;}
            getLookControl().lookAt(prey,28,22);
            if(--wind==0){
                if(reachable(prey,reach)){
                    prey.damage(getDamageSources().mobAttack(this),kind().data.damage());
                    playSound(SoundEvents.ENTITY_EVOKER_FANGS_ATTACK,.52f,.9f);
                }
                settle(72);
            }
        }else if(rest==0&&(age+getId())%8==0){
            var near=w.getClosestPlayer(this,reach);
            if(!(near instanceof ServerPlayerEntity p)||!reachable(p,reach))return;
            prey=p;wind=20;
            getNavigation().stop();
            setAttacking(true);
            playSound(SoundEvents.ENTITY_TURTLE_HURT,.72f,.62f);
            w.spawnParticles(ParticleTypes.ANGRY_VILLAGER,getX(),getEyeY()+.38,getZ(),3,.25,.05,.25,0);
            p.sendMessage(Text.translatable("deepwell.lizard.warn"),true);
        }
    }
    @Override public void writeCustomDataToNbt(NbtCompound tag){
        super.writeCustomDataToNbt(tag);
        tag.putInt("ShellStage",stage());
        tag.putInt("ShellTime",activeTicks);
        tag.putInt("ShellRest",wind>0?52:rest);
    }
    @Override public void readCustomDataFromNbt(NbtCompound tag){
        super.readCustomDataFromNbt(tag);
        int tier=MathHelper.clamp(tag.getInt("ShellStage"),0,MAX);
        dataTracker.set(STAGE,(byte)tier);
        activeTicks=MathHelper.clamp(tag.getInt("ShellTime"),tier*PERIOD,MAX*PERIOD);
        rest=MathHelper.clamp(tag.getInt("ShellRest"),0,72);
        prey=null;wind=0;setAttacking(false);
    }
}
