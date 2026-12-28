package dev.deepwell.depth;

import net.minecraft.block.*;
import net.minecraft.entity.*;
import net.minecraft.entity.effect.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class Vent extends Block {
    private final Band band;
    private final boolean thorn;
    Vent(Band b,boolean harm) {
        super(Settings.copy(Blocks.STONE).strength(1.5f,4).requiresTool().luminance(s->harm?4:8));
        this.band=b;this.thorn=harm;
    }
    @Override public void onLandedUpon(World w,BlockState s,BlockPos p,Entity e,float fall) {
        if(!thorn&&band.index()<3&&!e.isSneaking())e.handleFallDamage(fall,0,e.getDamageSources().fall());
        else super.onLandedUpon(w,s,p,e,fall);
    }
    private static void apply(LivingEntity e,StatusEffect effect,int ticks,int power) {
        StatusEffectInstance active=e.getStatusEffect(effect);
        if(active==null||active.getDuration()<ticks/2)e.addStatusEffect(new StatusEffectInstance(effect,ticks,power,true,true));
    }
    @Override public void onSteppedOn(World w,BlockPos p,BlockState s,Entity entity) {
        if(w.isClient || !(entity instanceof LivingEntity e)||e.isSneaking()||e.isSpectator()||e instanceof PlayerEntity user&&user.isCreative())return;
        if(thorn) {
            switch(band.layer) {
            case RIM -> apply(e,StatusEffects.SLOWNESS,10,0);
                case FOREST -> apply(e,StatusEffects.SLOWNESS,55,2);
                case FAULT -> {if(e.timeUntilRegen<=10)e.damage(w.getDamageSources().stalagmite(),3);}
                case GOBLETS -> apply(e,StatusEffects.POISON,80,0);
                case SEA -> {e.setFrozenTicks(Math.min(260,e.getFrozenTicks()+16));apply(e,StatusEffects.SLOWNESS,50,1);}
                case CITY -> apply(e,StatusEffects.WEAKNESS,100,1);
                case VORTEX -> {apply(e,StatusEffects.SLOWNESS,70,3);apply(e,StatusEffects.DARKNESS,70,0);}
            }
            return;
        }
        switch(band.layer) {
            case RIM -> {
                // A small hop clears one block without pushing a stationary
                // explorer off the ledge or causing fall damage on level ground.
                if(e.getVelocity().y>.1||!e.isOnGround())return;
                var v=e.getVelocity();
                e.setVelocity(v.x,.48,v.z);
                e.velocityModified=true;
            }
            case FAULT -> {
                if(e.getVelocity().y>.1||!e.isOnGround())return;
                var v=e.getRotationVector().multiply(1,0,1).normalize().multiply(1.05);
                e.setVelocity(v.x,.59,v.z);
                e.velocityModified=true;
            }
            case FOREST -> apply(e,StatusEffects.SLOW_FALLING,100,0);
            case GOBLETS -> {if(e.isOnFire())e.extinguish();}
            case SEA -> {if(e.isSubmergedInWater())e.setAir(Math.min(e.getMaxAir(),e.getAir()+12));}
            case CITY -> {if(e.getFrozenTicks()>0)e.setFrozenTicks(Math.max(0,e.getFrozenTicks()-15));}
            case VORTEX -> {
                // Do not throw a visitor upwards into the lethal field.
                // Only a deliberate jump gets the small horizontal boost.
                var v=e.getVelocity();
                if(v.y>0&&v.y<.43&&v.horizontalLength()>.02&&v.horizontalLength()<.45){
                    e.setVelocity(v.x*1.3,v.y,v.z*1.3);
                    e.velocityModified=true;
                }
            }
        }
    }
}
