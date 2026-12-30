package dev.deepwell.explore;

import dev.deepwell.Deepwell;
import dev.deepwell.item.ExplorerItem;
import dev.deepwell.world.AbyssGenerator;
import java.util.List;
import dev.deepwell.field.ExpeditionWeather;
import dev.deepwell.field.Survey;
import dev.deepwell.wild.Hunter;
import net.minecraft.item.Item;
import net.minecraft.potion.PotionUtil;
import net.minecraft.potion.Potions;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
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
    @Override public void appendTooltip(ItemStack stack, World world, List<Text> lines, TooltipContext context) {
        lines.add(Text.translatable("deepwell.grade." + relic.grade).formatted(Formatting.GOLD));
        if(relic.current())super.appendTooltip(stack,world,lines,context);
        else lines.add(Text.translatable("deepwell.power.retired").formatted(Formatting.GRAY));
        if(relic==Relic.LIFE_STONE)WhistleItem.signature(stack,lines);
        if (relic.offering())
            lines.add(Text.translatable("deepwell.dive.tip").formatted(Formatting.GOLD));
        if (relic.seconds > 0) lines.add(Text.translatable("deepwell.power.cooldown",relic.seconds).formatted(Formatting.DARK_AQUA));
    }
    /** A closer look by water in the first layer. This is a local inspection,
     * not an ability, an offering or a change to the destination. */
    public static Runnable immerse=()->{};
    private boolean byWater(World world,PlayerEntity p,Hand hand){
        if(relic!=Relic.STAR_COMPASS||hand!=Hand.MAIN_HAND||p==null||!p.isSneaking()||
                !Deepwell.inside(world)||dev.deepwell.world.Stratum.at(p.getBlockY())!=dev.deepwell.world.Stratum.RIM)return false;
        var start=p.getEyePos();
        var end=start.add(p.getRotationVector().multiply(4.5));
        var hit=world.raycast(new RaycastContext(start,end,RaycastContext.ShapeType.OUTLINE,RaycastContext.FluidHandling.SOURCE_ONLY,p));
        if(hit.getType()!=HitResult.Type.BLOCK||!world.getBlockState(hit.getBlockPos()).isOf(net.minecraft.block.Blocks.WATER))
            return false;
        if(world.isClient)immerse.run();
        return true;
    }
    @Override public ActionResult useOnBlock(net.minecraft.item.ItemUsageContext context) {
        if(byWater(context.getWorld(),context.getPlayer(),context.getHand()))return ActionResult.success(context.getWorld().isClient);
        return relic == Relic.STAR_COMPASS
            ? dev.deepwell.block.AnchorBlock.compassOnBlock(context) : ActionResult.PASS;
    }

    @Override public TypedActionResult<ItemStack> use(World level, PlayerEntity user, Hand hand) {
        var stack = user.getStackInHand(hand);
        if(byWater(level,user,hand))return TypedActionResult.success(stack,level.isClient);
        if (!(user instanceof ServerPlayerEntity player)) return TypedActionResult.success(stack,true);
        if (player.isSneaking() && hand==Hand.MAIN_HAND && relic.offering()
                && dev.deepwell.field.Expeditions.offer(player,stack))
            return TypedActionResult.consume(stack);
        if (!relic.current())return TypedActionResult.pass(stack);
        if (relic == Relic.STAR_COMPASS && level.getRegistryKey().equals(World.OVERWORLD)) {
            if (!dev.deepwell.block.AnchorBlock.descend(player)) return TypedActionResult.fail(stack);
            return TypedActionResult.consume(stack);
        }
        if (!Deepwell.inside(level)) {
            player.sendMessage(Text.translatable("deepwell.outside"),true);
            return TypedActionResult.fail(stack);
        }
        if (player.getItemCooldownManager().isCoolingDown(this) || !activate(player,hand)) return TypedActionResult.fail(stack);
        int cooldown = relic.seconds * (WhistleItem.polished(player.getOffHandStack(), player) ? 13 : 20);
        if(cooldown>0)player.getItemCooldownManager().set(this,cooldown);
        level.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS,1,.8f+.18f*relic.grade);
        return TypedActionResult.consume(stack);
    }

    private boolean activate(ServerPlayerEntity p, Hand hand) {
        var world = p.getServerWorld();
        var pos = p.getBlockPos();
        switch (relic) {
            case STAR_COMPASS -> {
                var axis = AbyssGenerator.land(world.getChunkManager().getNoiseConfig()).axis(0,0);
                var center = new Vec3d(axis.x()+.5,p.getEyeY(),axis.z()+.5);
                Vec3d delta = center.subtract(p.getEyePos());
                trail(world,p.getEyePos(),p.getEyePos().add(delta.normalize().multiply(Math.min(12,delta.length()))),ParticleTypes.END_ROD);
                p.sendMessage(Text.translatable("deepwell.power.axis",axis.x(),axis.z(),(int)Math.round(delta.length())),true);
            }
            case SUN_SPHERE -> {
                // The real source of light is the orb on the display stand.
                // A dark-adapted view represents carrying one without placing
                // invisible light blocks in a player's build.
                effect(p,StatusEffects.NIGHT_VISION,440,0);
                world.spawnParticles(ParticleTypes.END_ROD,p.getX(),p.getEyeY(),p.getZ(),7,.36,.32,.36,.01);
            }
            case SCALE_UMBRELLA -> {return hint(p,"canopy");}
            case FROST_WEAVE -> {
                var field=new Survey(world,pos,4);
                double lowest=Double.MAX_VALUE;
                BlockPos slack=pos;
                for(int dx=-4;dx<=4;dx+=2)for(int dz=-4;dz<=4;dz+=2){
                    var q=pos.add(dx,0,dz);
                    var r=field.read(q);
                    if(!world.isChunkLoaded(q)||!world.getBlockState(q).getCollisionShape(world,q).isEmpty())continue;
                    if(r.strength()<lowest){lowest=r.strength();slack=q;}
                    if(!r.clear())world.spawnParticles(ParticleTypes.CLOUD,q.getX()+.5,q.getY()+.35,q.getZ()+.5,
                            1+(int)Math.min(4,r.strength()*1.5),.28,.06,.28,.002);
                }
                trail(world,p.getEyePos(),slack.toCenterPos(),ParticleTypes.END_ROD);
                p.sendMessage(Text.translatable(field.read(pos).clear()?"deepwell.power.slack":"deepwell.power.fabric",
                        slack.getX(),slack.getZ()),true);
            }
            case GOLD_SHAKER -> {
                if(hand!=Hand.MAIN_HAND||!p.getOffHandStack().isOf(Items.GRAVEL))return hint(p,"gravel");
                int n=world.random.nextInt(20);
                exchange(p,n==0?Items.GOLD_NUGGET:n<=4?Items.IRON_NUGGET:n<=10?Items.FLINT:Items.SAND,1);
                world.playSound(null,pos,SoundEvents.BLOCK_GRAVEL_BREAK,SoundCategory.PLAYERS,.7f,1.3f);
            }
            case WEATHER_VANE -> {
                long phase=Math.floorMod(world.getTime(),3200L);
                int state=ExpeditionWeather.weather(world.getTime());
                long wait=(state==2?460-phase:state==1?180-phase:3380-phase);
                p.sendMessage(Text.translatable(state==2?"deepwell.power.raining":"deepwell.power.forecast",
                        (wait+19)/20),false);
            }
            case GHOST_SEEK -> {
                if(p.hasStatusEffect(Catalog.NUMB))return hint(p,"numb");
                Survey.scan(p,pos);
            }
            case IRON_SHEARS -> {
                var other=p.getOffHandStack();
                if(hand!=Hand.MAIN_HAND||!other.isOf(Items.IRON_INGOT)&&!other.isOf(Items.IRON_BARS)
                        &&!other.isOf(Items.CHAIN))return hint(p,"steel");
                int n=other.isOf(Items.IRON_INGOT)?9:other.isOf(Items.CHAIN)?7:3;
                exchange(p,Items.IRON_NUGGET,n);
                world.playSound(null,pos,SoundEvents.ENTITY_SHEEP_SHEAR,SoundCategory.PLAYERS,.9f,.63f);
            }
            case WATER_CUP -> {
                var other=p.getOffHandStack();
                if(hand!=Hand.MAIN_HAND||!other.isOf(Items.GLASS_BOTTLE)&&!other.isOf(Items.BUCKET))return hint(p,"fill");
                var result=other.isOf(Items.BUCKET)?new ItemStack(Items.WATER_BUCKET):
                        PotionUtil.setPotion(new ItemStack(Items.POTION),Potions.WATER);
                if(!p.isCreative())other.decrement(1);
                p.getInventory().offerOrDrop(result);
                world.playSound(null,pos,SoundEvents.ITEM_BOTTLE_FILL,SoundCategory.PLAYERS,.84f,1);
            }
            case LIFE_STONE -> {return hint(p,"craft");}
            case THOUSAND_WEDGE -> {
                if(hand!=Hand.MAIN_HAND)return false;
                effect(p,StatusEffects.STRENGTH,320,1);
                effect(p,StatusEffects.HASTE,320,1);
                p.addExhaustion(5);
            }
            case BLAZE_REAP -> {
                if(hand!=Hand.MAIN_HAND||!p.getOffHandStack().isOf(Items.GUNPOWDER))return hint(p,"powder");
                Vec3d start=p.getEyePos(),end=trace(p,5.5).getPos();
                var hit=ProjectileUtil.raycast(p,start,end,p.getBoundingBox().stretch(end.subtract(start)).expand(1),
                        e->e instanceof HostileEntity && e.isAlive()&&!p.isTeammate(e),start.squaredDistanceTo(end));
                if(hit==null||!(hit.getEntity() instanceof HostileEntity mob))return hint(p,"target");
                if(!mob.damage(p.getDamageSources().playerAttack(p),22))return false;
                if(!p.isCreative())p.getOffHandStack().decrement(1);
                mob.takeKnockback(1.2,p.getX()-mob.getX(),p.getZ()-mob.getZ());
                world.spawnParticles(ParticleTypes.EXPLOSION,mob.getX(),mob.getEyeY(),mob.getZ(),2,.14,.2,.14,0);
                world.playSound(null,pos,SoundEvents.ENTITY_GENERIC_EXPLODE,SoundCategory.PLAYERS,.87f,1.4f);
                p.addExhaustion(2);
            }
            case STAR_THREAD -> {
                var hit=trace(p,24);
                if(hit.getType()!=HitResult.Type.BLOCK||hit.getPos().squaredDistanceTo(p.getEyePos())<4||
                        world.getBlockState(hit.getBlockPos()).getCollisionShape(world,hit.getBlockPos()).isEmpty())
                    return hint(p,"wall");
                Vec3d pull=hit.getPos().subtract(p.getEyePos()).normalize().multiply(1.32);
                trail(world,p.getEyePos(),hit.getPos(),ParticleTypes.END_ROD);
                p.fallDistance=0;
                p.setVelocity(pull.x,pull.y+.24,pull.z);
                p.velocityModified=true;
                world.playSound(null,pos,SoundEvents.ENTITY_FISHING_BOBBER_RETRIEVE,SoundCategory.PLAYERS,1,.65f);
            }
            case UNHEARD_BELL -> {
                int total=0;
                for(var animal:world.getEntitiesByClass(Hunter.class,p.getBoundingBox().expand(12),
                        h->h.isAlive()&&h.kind().current()&&!p.isTeammate(h)&&p.squaredDistanceTo(h)<=144)){
                    if(p.canSee(animal)&&animal.suspend())total++;
                }
                if(total==0)return hint(p,"target");
                world.playSound(null,pos,SoundEvents.BLOCK_BELL_RESONATE,SoundCategory.PLAYERS,1,.72f);
                p.sendMessage(Text.translatable("deepwell.power.pause",total),true);
            }
            default -> {return false;}
        }
        return true;
    }
    private static void exchange(ServerPlayerEntity p,Item result,int quantity){
        if(!p.isCreative())p.getOffHandStack().decrement(1);
        p.getInventory().offerOrDrop(new ItemStack(result,quantity));
    }
    /** Both hands can carry the open canopy. No shield against ground
     * strikes, the curse itself or poison already on the explorer. */
    public static boolean sheltered(PlayerEntity p) {
        return p.isHolding(Catalog.relic(Relic.SCALE_UMBRELLA)) && p.isSneaking() && !p.isSwimming();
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
}
