package dev.deepwell.wild;

import dev.deepwell.Content;
import dev.deepwell.depth.Garden;
import dev.deepwell.explore.Catalog;
import net.minecraft.block.*;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.*;
import net.minecraft.entity.mob.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.recipe.Ingredient;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

public final class Resident extends PathAwareEntity {
    private long ready;

    public Resident(EntityType<? extends Resident> type,World w) {
        super(type,w);
        moveControl=kind().movement(this,moveControl);
    }
    public Species kind(){return Species.of(getType());}
    @Override protected EntityNavigation createNavigation(World w) {return Species.navigation(this,w);}
    @Override public boolean handleFallDamage(float f,float multiplier,DamageSource d) {
        return !kind().flier&&super.handleFallDamage(f,multiplier,d);
    }
    @Override public boolean canSpawn(WorldView w) {return kind().swimmer?w.doesNotIntersectEntities(this):super.canSpawn(w);}
    @Override public void travel(Vec3d v) {
        if(kind().swimmer&&isTouchingWater()&&canMoveVoluntarily()){
            updateVelocity(getMovementSpeed(),v);move(MovementType.SELF,getVelocity());setVelocity(getVelocity().multiply(.9));
        }else super.travel(v);
    }
    @Override protected void initGoals() {
        Species s=kind();
        if(s.trader){
            goalSelector.add(0,new SwimGoal(this));
            goalSelector.add(1,new LookAtEntityGoal(this,PlayerEntity.class,9));
            goalSelector.add(2,new LookAroundGoal(this));
            return;
        }
        s.wander(this,goalSelector);
        if(s.data.damage()>0){
            goalSelector.add(1,new MeleeAttackGoal(this,1.1,false));
            targetSelector.add(1,new RevengeGoal(this));
        }else goalSelector.add(1,new FleeEntityGoal<>(this,Hunter.class,8,1.1,1.25));
        goalSelector.add(3,new TemptGoal(this,1.12,Ingredient.ofItems(s.food()),false));
    }
    @Override public boolean damage(DamageSource src,float amount) {
        boolean hit=super.damage(src,amount);
        if(hit&&amount>0&&kind().trader&&src.getAttacker() instanceof ServerPlayerEntity p
                &&!src.isOf(net.minecraft.entity.damage.DamageTypes.THORNS))
            dev.deepwell.ruins.SiteUse.owe(p);
        return hit;
    }
    @Override protected SoundEvent getAmbientSound() {
        if(kind().trader)return SoundEvents.ENTITY_VILLAGER_AMBIENT;
        if(kind().swimmer)return SoundEvents.ENTITY_COD_AMBIENT;
        if(kind().flier)return SoundEvents.ENTITY_PARROT_AMBIENT;
        return switch(kind().data.slot()) {
            case 0 -> SoundEvents.ENTITY_RABBIT_AMBIENT;
            case 1 -> SoundEvents.ENTITY_FOX_AMBIENT;
            case 2 -> SoundEvents.ENTITY_TURTLE_AMBIENT_LAND;
            default -> SoundEvents.ENTITY_GOAT_AMBIENT;
        };
    }
    @Override public int getLimitPerChunk(){return 3;}
    @Override protected void mobTick(){
        super.mobTick();
        if(!isPersistent()&&!kind().hunter&&(age+getId())%140==0&&kind().skill.equals("bloom")&&random.nextInt(4)==0)
            cultivate((ServerWorld)getWorld(),2,1);
    }
    private void cultivate(ServerWorld w,int radius,int limit) {
        for(var p:BlockPos.iterateOutwards(getBlockPos(),radius,2,radius)) {
            if(!w.isChunkLoaded(p))continue;
            var state=w.getBlockState(p);
            if(state.getBlock() instanceof Garden g && !state.get(Garden.RIPE)) {
                g.grow(w,random,p,state);
                w.spawnParticles(ParticleTypes.HAPPY_VILLAGER,p.getX()+.5,p.getY()+.8,p.getZ()+.5,6,.23,.18,.23,.01);
                if(--limit==0)return;
            }
        }
    }
    private void light(ServerWorld w,PlayerEntity p,boolean all) {
        for(var mob:w.getEntitiesByClass(HostileEntity.class,getBoundingBox().expand(20),
                e->all||e instanceof Hunter h&&h.kind().skill.equals("mimic")))effect(mob,StatusEffects.GLOWING,180);
    }
    private void find(ServerWorld w) {
        for(var p:BlockPos.iterateOutwards(getBlockPos(),6,4,6)) {
            if(!w.isChunkLoaded(p))continue;
            var s=w.getBlockState(p);
            if(s.isOf(kind().band.block("ore"))||s.isOf(Content.STAR_ORE)) {
                Vec3d v=p.toCenterPos().subtract(getEyePos());
                for(int i=1;i<=16;i++){
                    Vec3d a=getEyePos().add(v.multiply(i/16.0));
                    w.spawnParticles(ParticleTypes.END_ROD,a.x,a.y,a.z,1,0,0,0,0);
                }
                return;
            }
        }
    }
    private static void effect(LivingEntity e,StatusEffect type,int ticks) {
        e.addStatusEffect(new StatusEffectInstance(type,ticks,0));
    }
    private void share(ServerWorld w,PlayerEntity p) {
        switch(kind().skill) {
            case "bloom" -> cultivate(w,5,6);
            case "glow" -> light(w,p,true);
            case "dig" -> p.getInventory().offerOrDrop(new ItemStack(random.nextInt(4)==0?Content.ECHO:random.nextBoolean()?Items.CLAY_BALL:Items.FLINT));
            case "ward" -> effect(p,StatusEffects.ABSORPTION,600);
            case "quiet" -> effect(p,StatusEffects.INVISIBILITY,400);
            case "honey" -> {p.getInventory().offerOrDrop(new ItemStack(Items.SUGAR,2));cultivate(w,4,3);}
            case "feather" -> effect(p,StatusEffects.SLOW_FALLING,430);
            case "reveal" -> light(w,p,false);
            case "twine" -> p.getInventory().offerOrDrop(new ItemStack(Catalog.ROPE,4));
            case "leap" -> {effect(p,StatusEffects.JUMP_BOOST,300);effect(p,StatusEffects.SLOW_FALLING,400);}
            case "find" -> find(w);
            case "steadfast" -> effect(p,StatusEffects.RESISTANCE,320);
            case "cleanse" -> {p.removeStatusEffect(StatusEffects.POISON);p.removeStatusEffect(StatusEffects.WITHER);}
            case "mend" -> p.heal(6);
            case "nectar" -> p.getInventory().offerOrDrop(new ItemStack(Catalog.DEW));
            case "aura" -> {
                for(var ally:w.getPlayers())if(!ally.isSpectator()&&squaredDistanceTo(ally)<81)effect(ally,StatusEffects.REGENERATION,200);
            }
            case "air" -> {p.setAir(p.getMaxAir());effect(p,StatusEffects.WATER_BREATHING,600);}
            case "swim" -> effect(p,StatusEffects.DOLPHINS_GRACE,360);
            case "night" -> effect(p,StatusEffects.NIGHT_VISION,1200);
            case "warm" -> {p.setFrozenTicks(0);p.removeStatusEffect(StatusEffects.SLOWNESS);effect(p,StatusEffects.REGENERATION,160);}
            case "barter" -> p.getInventory().offerOrDrop(new ItemStack(Items.GOLD_NUGGET,1+random.nextInt(3)));
            case "lucky" -> effect(p,StatusEffects.LUCK,1400);
            case "value" -> p.getInventory().offerOrDrop(new ItemStack(random.nextInt(4)==0?Catalog.PEARL:Catalog.SHARD));
            case "watch" -> {
                for(var mob:w.getEntitiesByClass(Hunter.class,getBoundingBox().expand(12),e->!e.kind().boss&&e.getTarget()==p))
                    if(mob.canSee(this))mob.setTarget(this);
                effect(this,StatusEffects.RESISTANCE,220);
            }
            case "light" -> p.getInventory().offerOrDrop(new ItemStack(Items.TORCH,5));
            case "survey" -> {find(w);light(w,p,true);}
            case "salvage" -> p.getInventory().offerOrDrop(new ItemStack(random.nextInt(6)==0?Content.STAR:Items.AMETHYST_SHARD));
            case "anchor" -> {p.removeStatusEffect(StatusEffects.LEVITATION);effect(p,StatusEffects.SLOW_FALLING,360);}
            default -> throw new IllegalStateException(kind().skill);
        }
    }
    /** Shop offers are one-way and explicit. Empty hand only asks the price.
     * Reuse the per-entity saved restock tick, so relogging cannot refill a stall. */
    private ActionResult trade(PlayerEntity p,Hand hand,Species s) {
        var held=p.getStackInHand(hand);
        boolean weaver=s.skill.equals("weaver");
        Item desired=weaver?Catalog.FLUFF:Catalog.SALT;
        boolean buying=held.isOf(Catalog.PEARL);
        if(!buying&&!held.isOf(desired)&&!held.isEmpty())return super.interactMob(p,hand);
        if(getWorld() instanceof ServerWorld w) {
            int cost=buying?1:weaver?4:2;
            if(held.isEmpty()||held.getCount()<cost) {
                p.sendMessage(Text.translatable("deepwell.wild."+s.skill),true);
            } else if(!(p instanceof ServerPlayerEntity customer)||!dev.deepwell.ruins.SiteUse.settled(customer)){
                return ActionResult.success(false);
            } else if(ready>w.getTime()){
                p.sendMessage(Text.translatable("deepwell.wild.restock",(ready-w.getTime()+19)/20),true);
            } else {
                Item payment=held.getItem();
                Item output=buying?s.reward():Catalog.PEARL;
                int count=buying&&weaver?2:1;
                ready=w.getTime()+100;
                if(!p.isCreative())held.decrement(cost);
                p.getInventory().offerOrDrop(new ItemStack(output,count));
                FieldJournal.study(p,this);
                p.sendMessage(Text.translatable("deepwell.wild.deal",payment.getName(),cost,output.getName(),count),true);
                w.spawnParticles(ParticleTypes.HAPPY_VILLAGER,getX(),getEyeY(),getZ(),4,.28,.14,.28,.02);
                playSound(SoundEvents.ENTITY_VILLAGER_YES,.75f,weaver?1.35f:.78f);
            }
        }
        return ActionResult.success(getWorld().isClient);
    }
    @Override public boolean isPushable(){return !kind().trader&&super.isPushable();}
    @Override protected ActionResult interactMob(PlayerEntity p,Hand hand) {
        var s=kind();
        if(s.trader)return trade(p,hand,s);
        var food=p.getStackInHand(hand);
        if(!food.isOf(s.food())) {
            if(food.isEmpty()&&!getWorld().isClient)p.sendMessage(Text.translatable("deepwell.wild.prefers",s.food().getName()),true);
            return super.interactMob(p,hand);
        }
        if(getWorld() instanceof ServerWorld w) {
            long wait=ready-w.getTime();
            if(wait>0)p.sendMessage(Text.translatable("deepwell.wild.cool",(wait+19)/20),true);
            else {
                ready=w.getTime()+1200;
                setPersistent();heal(6);
                if(!p.isCreative())food.decrement(1);
                share(w,p);
                    FieldJournal.study(p,this);
                p.getInventory().offerOrDrop(new ItemStack(s.reward()));
                p.sendMessage(Text.translatable("deepwell.wild.gift",getDisplayName(),s.reward().getName()),true);
                w.spawnParticles(ParticleTypes.HEART,getX(),getEyeY(),getZ(),5,.26,.13,.26,.03);
                playSound(SoundEvents.ENTITY_FOX_EAT,.8f,1.18f);
            }
        }
        return ActionResult.success(getWorld().isClient);
    }
    @Override public void writeCustomDataToNbt(NbtCompound tag){super.writeCustomDataToNbt(tag);tag.putLong("DepthsMeal",ready);}
    @Override public void readCustomDataFromNbt(NbtCompound tag){super.readCustomDataFromNbt(tag);ready=tag.getLong("DepthsMeal");}
}
