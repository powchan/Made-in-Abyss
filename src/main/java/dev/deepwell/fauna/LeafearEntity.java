package dev.deepwell.fauna;

import dev.deepwell.explore.Catalog;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.recipe.Ingredient;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

public final class LeafearEntity extends PathAwareEntity {
    private long nextCoat;
    public LeafearEntity(EntityType<? extends LeafearEntity> type, World world) { super(type, world); }
    @Override protected void initGoals() {
        goalSelector.add(0,new SwimGoal(this));
        goalSelector.add(1,new EscapeDangerGoal(this,1.35));
        goalSelector.add(2,new TemptGoal(this,1.1, Ingredient.ofItems(Catalog.BERRY),false));
        goalSelector.add(3,new WanderAroundFarGoal(this,1.0));
        goalSelector.add(4,new LookAtEntityGoal(this, PlayerEntity.class,7));
        goalSelector.add(5,new LookAroundGoal(this));
    }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_RABBIT_AMBIENT; }
    @Override protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack stack=player.getStackInHand(hand);
        if (!stack.isOf(Catalog.BERRY)) return super.interactMob(player,hand);
        if (getWorld() instanceof ServerWorld server) {
            long wait = nextCoat - server.getTime();
            if (wait > 0) player.sendMessage(Text.translatable("deepwell.leafear.wait",(wait+19)/20),true);
            else {
                nextCoat = server.getTime()+1200;
                setPersistent();
                heal(5);
                if (!player.isCreative()) stack.decrement(1);
                player.getInventory().offerOrDrop(new ItemStack(Catalog.FLUFF,1+random.nextInt(2)));
                dev.deepwell.wild.FieldJournal.study(player,this);
                server.spawnParticles(ParticleTypes.HEART,getX(),getY()+.9,getZ(),5,.2,.15,.2,.02);
                playSound(SoundEvents.ENTITY_FOX_EAT,.7f,1.45f);
            }
        }
        return ActionResult.success(getWorld().isClient);
    }
    @Override public void writeCustomDataToNbt(NbtCompound tag) {
        super.writeCustomDataToNbt(tag);
        tag.putLong("NextCoat",nextCoat);
    }
    @Override public void readCustomDataFromNbt(NbtCompound tag) {
        super.readCustomDataFromNbt(tag);
        nextCoat = tag.getLong("NextCoat");
    }
}
