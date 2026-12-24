package dev.deepwell.explore;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.FlyingItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.world.World;

/** A brief visual only. The parcel is already safe in the server ledger when this entity appears. */
public final class BalloonEntity extends Entity implements FlyingItemEntity {
    private final ItemStack image = new ItemStack(Catalog.BOAT);
    public BalloonEntity(EntityType<? extends BalloonEntity> type, World world) { super(type, world); }
    @Override protected void initDataTracker() {}
    @Override protected void readCustomDataFromNbt(NbtCompound tag) {}
    @Override protected void writeCustomDataToNbt(NbtCompound tag) {}
    @Override public ItemStack getStack() { return image; }
    @Override public void tick() {
        super.tick();
        if (age > 40) { discard(); return; }
        setPosition(getX() + Math.sin(age*.2)*.008, getY() + .07 + .0022 * age, getZ());
        if (getWorld().isClient) getWorld().addParticle(ParticleTypes.END_ROD, getX(), getY()-.25, getZ(), 0, -.02, 0);
    }
}
