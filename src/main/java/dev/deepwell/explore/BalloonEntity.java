package dev.deepwell.explore;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** A brief visual only. The parcel is already safe in the server ledger when this entity appears. */
public final class BalloonEntity extends Entity {
    public BalloonEntity(EntityType<? extends BalloonEntity> type, World world) { super(type, world); }
    @Override protected void initDataTracker() {}
    @Override protected void readCustomDataFromNbt(NbtCompound tag) {}
    @Override protected void writeCustomDataToNbt(NbtCompound tag) {}
    @Override public void tick() {
        super.tick();
        double y=getY()+.028+Math.min(.179,.0021*age);
        // Keep the launch within its tested column. The visual can end
        // under an overhang, but delivery never depends on loaded chunks.
        if(age>118 || (!getWorld().isClient && !getWorld().isAir(
                new BlockPos(getBlockX(),(int)Math.floor(y+.91),getBlockZ())))){
            discard();
            return;
        }
        setPosition(getX()+Math.sin(age*.119)*.009,y,getZ()+Math.cos(age*.106)*.009);
    }
}
