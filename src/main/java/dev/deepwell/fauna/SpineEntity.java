package dev.deepwell.fauna;

import dev.deepwell.explore.Catalog;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.World;

public final class SpineEntity extends ThrownItemEntity {
    public SpineEntity(EntityType<? extends SpineEntity> type, World world) { super(type,world); }
    @Override protected Item getDefaultItem() { return Catalog.SPINE; }
    @Override protected float getGravity() { return .016f; }
    @Override protected void onEntityHit(EntityHitResult hit) {
        if (getWorld().isClient || hit.getEntity() instanceof CarapaceEntity
                || dev.deepwell.wild.Shallows.protectedExplorer(hit.getEntity())) return;
        if (hit.getEntity() instanceof LivingEntity target && target.damage(getDamageSources().thrown(this,getOwner()),4))
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON,80));
    }
    @Override protected void onCollision(HitResult result) {
        super.onCollision(result);
        if (getWorld() instanceof ServerWorld server) {
            server.spawnParticles(ParticleTypes.SPORE_BLOSSOM_AIR,getX(),getY(),getZ(),8,.16,.16,.16,.03);
            discard();
        }
    }
    @Override public void tick() {
        super.tick();
        if (age>80) discard();
        if (getWorld().isClient) getWorld().addParticle(ParticleTypes.WITCH,getX(),getY(),getZ(),0,0,0);
    }
}
