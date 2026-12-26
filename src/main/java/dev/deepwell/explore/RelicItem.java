package dev.deepwell.explore;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.item.ExplorerItem;
import dev.deepwell.world.AbyssGenerator;
import java.util.List;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.RaycastContext;

public final class RelicItem extends ExplorerItem {
    public final Relic relic;
    public RelicItem(Relic relic) {
        super(new Settings().maxCount(1).rarity(relic.grade == 0 ? Rarity.EPIC : relic.grade < 3 ? Rarity.RARE : Rarity.UNCOMMON));
        this.relic = relic;
    }
    public static void init() {
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity,source,damage) -> {
            if (!(entity instanceof ServerPlayerEntity player) || !Deepwell.inside(player.getWorld())
                    || source.isOf(DamageTypes.GENERIC_KILL) || source.isOf(DamageTypes.OUT_OF_WORLD)) return true;
            for (Hand hand : Hand.values()) {
                var stack = player.getStackInHand(hand);
                if (stack.isOf(Catalog.relic(Relic.SOUL_LAMP))) {
                    stack.decrement(1);
                    player.setHealth(6);
                    player.extinguish();
                    player.fallDistance = 0;
                    effect(player,StatusEffects.FIRE_RESISTANCE,200,0);
                    effect(player,StatusEffects.RESISTANCE,100,3);
                    effect(player,StatusEffects.REGENERATION,160,1);
                    player.getServerWorld().spawnParticles(ParticleTypes.TOTEM_OF_UNDYING,player.getX(),player.getY()+1,
                            player.getZ(),60,.35,.6,.35,.2);
                    player.getWorld().playSound(null,player.getBlockPos(),SoundEvents.ITEM_TOTEM_USE,SoundCategory.PLAYERS,1,.8f);
                    player.sendMessage(Text.translatable("deepwell.power.saved"),true);
                    return false;
                }
            }
            return true;
        });
    }

    @Override public void appendTooltip(ItemStack stack, World world, List<Text> lines, TooltipContext context) {
        lines.add(Text.translatable("deepwell.grade." + relic.grade).formatted(Formatting.GOLD));
        super.appendTooltip(stack,world,lines,context);
        if (relic.grade<=1 && relic!=Relic.ABYSS_CROWN)
            lines.add(Text.translatable("deepwell.dive.tip").formatted(Formatting.GOLD));
        if (relic.seconds > 0) lines.add(Text.translatable("deepwell.power.cooldown",relic.seconds).formatted(Formatting.DARK_AQUA));
    }
    @Override public ActionResult useOnBlock(net.minecraft.item.ItemUsageContext context) {
        return relic == Relic.STAR_COMPASS
            ? dev.deepwell.block.AnchorBlock.compassOnBlock(context) : ActionResult.PASS;
    }

    @Override public TypedActionResult<ItemStack> use(World level, PlayerEntity user, Hand hand) {
        var stack = user.getStackInHand(hand);
        if (!(user instanceof ServerPlayerEntity player)) return TypedActionResult.success(stack,true);
        if (player.isSneaking() && hand==Hand.MAIN_HAND && relic.grade<=1 && relic!=Relic.ABYSS_CROWN
                && dev.deepwell.field.Expeditions.offer(player,stack))
            return TypedActionResult.consume(stack);
        if (relic == Relic.STAR_COMPASS && level.getRegistryKey().equals(World.OVERWORLD)) {
            if (!dev.deepwell.block.AnchorBlock.descend(player)) return TypedActionResult.fail(stack);
            return TypedActionResult.consume(stack);
        }
        if (!Deepwell.inside(level)) {
            player.sendMessage(Text.translatable("deepwell.outside"),true);
            return TypedActionResult.fail(stack);
        }
        if (player.getItemCooldownManager().isCoolingDown(this) || !activate(player,hand)) return TypedActionResult.fail(stack);
        int cooldown = relic.seconds * (WhistleItem.recognizes(player.getOffHandStack(), player) ? 13 : 20);
        player.getItemCooldownManager().set(this,cooldown);
        level.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS,1,.8f+.18f*relic.grade);
        return TypedActionResult.consume(stack);
    }

    private boolean activate(ServerPlayerEntity p, Hand hand) {
        var world = p.getServerWorld();
        var pos = p.getBlockPos();
        switch (relic) {
            case STAR_COMPASS -> {
                var axis = AbyssGenerator.land(world.getChunkManager().getNoiseConfig()).axis(pos.getX(),pos.getZ());
                var center = new Vec3d(axis.x()+.5,p.getEyeY(),axis.z()+.5);
                Vec3d delta = center.subtract(p.getEyePos());
                trail(world,p.getEyePos(),p.getEyePos().add(delta.normalize().multiply(Math.min(12,delta.length()))),ParticleTypes.END_ROD);
                p.sendMessage(Text.translatable("deepwell.power.axis",axis.x(),axis.z(),(int)Math.round(delta.length())),true);
            }
            case EMBER_LENS -> {
                var hit=trace(p,22);
                if (hit.getType()!=HitResult.Type.BLOCK) return hint(p,"wall");
                var target = hit.getBlockPos().offset(hit.getSide());
                if (!world.isInBuildLimit(target) || !world.isAir(target) || !world.canPlayerModifyAt(p,target)
                        || !p.canModifyBlocks() || !world.setBlockState(target,Catalog.GLOW.getDefaultState())) return hint(p,"wall");
                trail(world,p.getEyePos(),target.toCenterPos(),ParticleTypes.FLAME);
            }
            case WIND_MANTLE -> {
                effect(p,StatusEffects.SLOW_FALLING,220,0);
                var forward = p.getRotationVector().multiply(.86,0,.86);
                p.setVelocity(forward.x,.27,forward.z);
                p.velocityModified = true;
                p.fallDistance = 0;
                world.spawnParticles(ParticleTypes.CLOUD,p.getX(),p.getY(),p.getZ(),20,.35,.25,.35,.08);
            }
            case SILK_SPINDLE -> {
                int slot = -1;
                for (int i=0;i<p.getInventory().main.size();i++) {
                    if (p.getInventory().getStack(i).isOf(Items.STRING)) { slot=i; break; }
                }
                if (slot < 0 && !p.isCreative()) return hint(p,"thread");
                if (!p.isCreative()) p.getInventory().getStack(slot).decrement(1);
                p.getInventory().offerOrDrop(new ItemStack(Catalog.ROPE,8));
            }
            case CLIFF_HOOK -> {
                var hit = trace(p,24);
                if (hit.getType()!=HitResult.Type.BLOCK || hit.getPos().squaredDistanceTo(p.getEyePos()) < 4) return hint(p,"wall");
                Vec3d pull = hit.getPos().subtract(p.getEyePos()).normalize().multiply(1.45);
                trail(world,p.getEyePos(),hit.getPos(),ParticleTypes.CRIT);
                effect(p,StatusEffects.SLOW_FALLING,65,0);
                p.fallDistance = 0;
                p.setVelocity(pull.x,pull.y+.26,pull.z);
                p.velocityModified = true;
                world.playSound(null,pos,SoundEvents.ENTITY_FISHING_BOBBER_RETRIEVE,SoundCategory.PLAYERS,1,.65f);
            }
            case SOUNDING_PICK -> {
                BlockPos ore = locateOre(world,pos);
                if (ore == null) return hint(p, "no_ore");
                trail(world,p.getEyePos(),ore.toCenterPos(),ParticleTypes.GLOW);
                p.sendMessage(Text.translatable("deepwell.power.ore",world.getBlockState(ore).getBlock().getName(),
                        ore.getX(),ore.getY(),ore.getZ()),true);
            }
            case THORN_SALVE -> {
                p.removeStatusEffect(StatusEffects.POISON);
                p.removeStatusEffect(StatusEffects.WITHER);
                p.heal(7);
                effect(p,StatusEffects.REGENERATION,100,0);
            }
            case WARD_SHELL -> {
                for (var mob : world.getEntitiesByClass(HostileEntity.class,p.getBoundingBox().expand(6),m -> m.squaredDistanceTo(p)<36)) {
                    mob.takeKnockback(1.7,p.getX()-mob.getX(),p.getZ()-mob.getZ());
                    effect(mob,StatusEffects.SLOWNESS,50,2);
                }
                effect(p,StatusEffects.RESISTANCE,120,1);
                world.spawnParticles(ParticleTypes.ENCHANTED_HIT,p.getX(),p.getY()+1,p.getZ(),55,1.3,.6,1.3,.05);
            }
            case TIDE_LUNG -> {
                effect(p,StatusEffects.WATER_BREATHING,900,0);
                effect(p,StatusEffects.NIGHT_VISION,900,0);
                effect(p,StatusEffects.DOLPHINS_GRACE,300,0);
                p.setAir(p.getMaxAir());
            }
            case FROST_EYE, SUN_CANNON -> {
                boolean sun = relic == Relic.SUN_CANNON;
                Vec3d start = p.getEyePos();
                Vec3d stop = trace(p,sun ? 40 : 26).getPos();
                var hit = ProjectileUtil.raycast(p,start,stop,p.getBoundingBox().stretch(stop.subtract(start)).expand(1),
                        other -> other instanceof HostileEntity && other.isAlive() && !p.isTeammate(other),start.squaredDistanceTo(stop));
                if (hit == null || !(hit.getEntity() instanceof HostileEntity mob)) return hint(p,"target");
                trail(world,start,hit.getPos(),sun ? ParticleTypes.FLAME : ParticleTypes.SNOWFLAKE);
                mob.damage(p.getDamageSources().playerAttack(p),sun? 24:7);
                if (sun) {
                    p.addExhaustion(4);
                    p.addVelocity(p.getRotationVector().multiply(-.42));
                    p.velocityModified = true;
                } else {
                    effect(mob,StatusEffects.SLOWNESS,120,4);
                    mob.setFrozenTicks(135);
                }
                world.playSound(null,pos,SoundEvents.ENTITY_GUARDIAN_ATTACK,SoundCategory.PLAYERS,.85f,sun?.55f:1.65f);
            }
            case FATE_MIRROR -> {
                for (var effect : List.of(Catalog.NUMB,StatusEffects.NAUSEA,StatusEffects.DARKNESS,
                        StatusEffects.BLINDNESS,StatusEffects.WEAKNESS,StatusEffects.SLOWNESS,StatusEffects.MINING_FATIGUE))
                    p.removeStatusEffect(effect);
            }
            case SOUL_LAMP -> { return hint(p,"lamp"); }
            case ABYSS_CROWN -> { return false; }
            case LIFE_STONE -> {
                for (var ally : world.getPlayers()) {
                    if (p.squaredDistanceTo(ally) > 64 || ally.isSpectator()) continue;
                    effect(ally,StatusEffects.REGENERATION,180,1);
                    world.spawnParticles(ParticleTypes.HAPPY_VILLAGER,ally.getX(),ally.getY()+1,ally.getZ(),15,.4,.6,.4,.12);
                }
                world.playSound(null,pos,SoundEvents.BLOCK_BEACON_ACTIVATE,SoundCategory.PLAYERS,.8f,.9f);
            }
        }
        return true;
    }
    // Entity.raycast() uses the living entity's interpolated head pose. Between a look packet
    // and the next tick that may still be the previous direction. Use the current view here.
    private static BlockHitResult trace(ServerPlayerEntity player, double range) {
        Vec3d start=player.getEyePos();
        Vec3d end=start.add(player.getRotationVector().multiply(range));
        return player.getWorld().raycast(new RaycastContext(start,end,RaycastContext.ShapeType.OUTLINE,
                RaycastContext.FluidHandling.NONE,player));
    }
    private static void effect(LivingEntity target, StatusEffect effect, int ticks, int amplifier) {
        target.addStatusEffect(new StatusEffectInstance(effect,ticks,amplifier,false,false,true));
    }
    private static boolean hint(PlayerEntity player, String key) {
        player.sendMessage(Text.translatable("deepwell.power." + key),true);
        return false;
    }
    private static void trail(ServerWorld world, Vec3d start, Vec3d end, ParticleEffect particle) {
        int count = (int)Math.ceil(start.distanceTo(end)*1.5);
        for (int i=1;i<=count;i++) {
            Vec3d v = start.lerp(end,(double)i/count);
            world.spawnParticles(particle,v.x,v.y,v.z,1,0,0,0,0);
        }
    }
    private static BlockPos locateOre(ServerWorld world, BlockPos origin) {
        var probe = new BlockPos.Mutable();
        BlockPos closest = null;
        int best = 8*8;
        for (int dx=-8;dx<=8;dx++) for (int dz=-8;dz<=8;dz++) {
            int x=origin.getX()+dx, z=origin.getZ()+dz;
            if (dx*dx + dz*dz > best) continue;
            var chunk=world.getChunkManager().getWorldChunk(x>>4,z>>4);
            if (chunk==null) continue;
            for (int dy=-8;dy<=8;dy++) {
                int dist=dx*dx+dy*dy+dz*dz;
                if (dist>best) continue;
                var state=chunk.getBlockState(probe.set(x,origin.getY()+dy,z));
                if (state.isOf(Content.ECHO_ORE) || state.isOf(Content.PRISM_ORE) || state.isOf(Content.STAR_ORE)) {
                    closest=probe.toImmutable();
                    best=dist;
                }
            }
        }
        return closest;
    }
}
