package dev.deepwell.explore;

import dev.deepwell.world.Landform;
import net.minecraft.entity.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

/** A short-lived piece of food. Block collision and the single real axis,
 * never the orientation of its box or the direction the player is facing. */
public final class RemnantEntity extends Entity {
    private int targetX,targetZ;
    private double fall;

    public RemnantEntity(EntityType<? extends RemnantEntity> type, World world) { super(type, world); }
    @Override protected void initDataTracker() {}
    @Override protected void readCustomDataFromNbt(NbtCompound tag) {}
    @Override protected void writeCustomDataToNbt(NbtCompound tag) {}
    public void start(BlockPos pos,Landform.Axis axis){
        setPosition(pos.getX()+.5,pos.getY()+.76,pos.getZ()+.5);
        targetX=axis.x();targetZ=axis.z();
    }
    @Override public void tick(){
        super.tick();
        if(getWorld().isClient)return;
        if(age>=122 || isSubmergedInWater()){discard();return;}
        double dx=targetX+.5-getX(),dz=targetZ+.5-getZ();
        double distance=Math.hypot(dx,dz);
        double stride=age<12||age>105?0:.087+.024*Math.sin(age*.58);
        double amount=Math.min(stride,distance)/Math.max(distance,.001);
        boolean leap=stride>0&&isOnGround()&&age%11==1&&distance>.2;
        fall=leap?.122:Math.max(-.52,fall-.049);
        if(!getWorld().isChunkLoaded(new BlockPos(MathHelper.floor(getX()+dx*amount),getBlockY(),MathHelper.floor(getZ()+dz*amount)))){
            discard();return;
        }
        move(MovementType.SELF,new Vec3d(dx*amount,fall,dz*amount));
        if(verticalCollision)fall=0;
    }
}
