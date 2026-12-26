package dev.deepwell.field;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.Tuning;
import dev.deepwell.block.ReturnLedger;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.Folio;
import dev.deepwell.world.Stratum;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

/** All strain, readings and damage are authoritative on the server. */
public final class Expeditions {
    private static final Map<ServerPlayerEntity, Tracker> ACTIVE = new HashMap<>();
    private static Tuning tuning;
    private Expeditions() {}

    public static void init(Tuning cfg) {
        tuning = cfg;
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ACTIVE.keySet().removeIf(p -> p.isRemoved() || !p.isAlive() || !Deepwell.inside(p.getWorld()));
            if(server.getTicks()%10==0) {
                for(var player:server.getPlayerManager().getPlayerList()) {
                    if (!player.isAlive() || player.isSpectator()) continue;
                    if (Folio.get(player.getServerWorld()).hollow(player.getUuid()))
                        sustain(player);
                }
            }
            var world = server.getWorld(Deepwell.ABYSS);
            if (world == null) return;
            for (ServerPlayerEntity player : world.getPlayers()) {
                if (player.isAlive() && !player.isRemoved()) tick(player);
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server) -> reset(handler.player));
        // Logging out underground keeps an exit reserved. Leaving by another
        // route or respawning in the overworld releases it.
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player,from,to) -> {
            reset(player);
            if (Deepwell.inside(from) && !Deepwell.inside(to)) {
                ReturnLedger.get(from).forget(player.getUuid());
                Folio.get(from).pass(player.getUuid(),0);
            }
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer,newPlayer,alive) -> {
            reset(oldPlayer);
            Folio.get(newPlayer.getServerWorld()).pass(newPlayer.getUuid(),0);
            if (Deepwell.inside(oldPlayer.getWorld()) && !Deepwell.inside(newPlayer.getWorld()))
                ReturnLedger.get(oldPlayer.getServerWorld()).forget(newPlayer.getUuid());
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            ACTIVE.clear();
        });
    }

    public static void reset(ServerPlayerEntity player) { ACTIVE.remove(player); }
    public static Tuning config() { return tuning; }

    private static void message(ServerPlayerEntity p,String key) {
        p.sendMessage(Text.translatable("deepwell.dive."+key).formatted(Formatting.GOLD),false);
    }
    private static void sustain(ServerPlayerEntity p) {
        var current=p.getStatusEffect(Catalog.HOLLOW);
        if(current==null || current.getDuration()<40 || current.getAmplifier()!=2)
            effect(p,Catalog.HOLLOW,120,2);
    }

    /** Only an explicit main-hand action spends a rare relic. Repeats cannot stack. */
    public static boolean offer(ServerPlayerEntity p,ItemStack stack) {
        if (p.isSpectator() || stack.isEmpty() || stack!=p.getMainHandStack()
                || !(stack.getItem() instanceof dev.deepwell.explore.RelicItem item)
                || item.relic.grade>1 || item.relic==dev.deepwell.explore.Relic.ABYSS_CROWN) return false;
        var world=p.getServerWorld();
        var book=Folio.get(world);
        var id=p.getUuid();
        if(world.getRegistryKey().equals(net.minecraft.world.World.OVERWORLD) && book.hollow(id)) {
            if (!p.isCreative()) stack.decrement(1);
            book.hollow(id,false);
            p.removeStatusEffect(Catalog.HOLLOW);
            message(p,"restored");
            return true;
        }
        int layer=Stratum.at(p.getBlockY()).ordinal()+1;
        if(!Deepwell.inside(world)||layer<6)return false;
        if(book.pass(id)==layer) {
            message(p,"already");
            return true;
        }
        if(!p.isCreative())stack.decrement(1);
        book.pass(id,layer);
        message(p,layer==7?"paid7":"paid6");
        return true;
    }

    /** The final step out counts even if the ascent was broken into many short climbs. */
    static void leave(ServerPlayerEntity player,Stratum previous,Stratum band) {
        var book=Folio.get(player.getServerWorld());
        var id=player.getUuid();
        if (previous!=null && previous.ordinal()>band.ordinal()) {
            for(int i=previous.ordinal();i>=5 && i>band.ordinal();i--) {
                pulse(player,i==6?Stratum.VORTEX:Stratum.CITY);
                if (!player.isAlive())return;
                if(book.pass(id)==i+1)message(player,"spent");
            }
        }
        if (book.pass(id)!=band.ordinal()+1)book.pass(id,0);
    }

    private static final class Tracker {
        final Ascent ascent = new Ascent(tuning.freeRise,tuning.strainPerPulse,tuning.restTicks);
        Stratum band;
        boolean measuring;
        int lastRead;
    }

    private static void tick(ServerPlayerEntity player) {
        Tracker t = ACTIVE.computeIfAbsent(player, p -> new Tracker());
        var world = player.getServerWorld();
        BlockPos pos = player.getBlockPos();
        Stratum band = Stratum.at(pos.getY());
        boolean changed = band != t.band;
        if (player.isSpectator()) {
            // A spectator must not consume the next real visit or its first-entry warning.
            t.band = null;
        } else if (changed) {
            if (!player.isCreative()) {
                leave(player,t.band,band);
                if(!player.isAlive())return;
            }
            if(t.band!=null && t.band.ordinal()>=5 && t.band.ordinal()>band.ordinal())
                t.ascent.reset(player.getY());
            t.band = band;
            Folio.get(world).visit(player.getUuid(),band);
            if (band.ordinal()>=Stratum.CITY.ordinal() && !player.isCreative()) {
                if(Folio.get(world).pass(player.getUuid())==band.ordinal()+1)
                    message(player,band==Stratum.CITY?"paid6":"paid7");
                else player.sendMessage(Text.translatable("deepwell.strict.warning").formatted(Formatting.RED),false);
            }
            player.sendMessage(Text.literal(band.numeral + "  ·  ").append(Text.translatable(band.key()))
                    .styled(style -> style.withColor(band.color)), true);
            world.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.AMBIENT, .34f, 1.4f - .11f * band.ordinal());
        }
        boolean measuring = player.isHolding(Content.METER) && !player.isSpectator();
        boolean due = measuring && (changed || !t.measuring || player.age - t.lastRead >= 4);
        if (due) t.lastRead = player.age;
        boolean send = due && ServerPlayNetworking.canSend(player,Deepwell.TELEMETRY);
        t.measuring = measuring;
        boolean immune = player.isCreative() || player.isSpectator();
        if(!immune&&player.age%4==0) dev.deepwell.depth.Gear.tick(player);
        if (immune) t.ascent.reset(player.getY());
        boolean rising = !immune && t.ascent.needsField(player.getY());
        FieldModel.Reading reading = null;
        if (send || rising) reading = new Survey(world,pos,0).read(pos);
        double strain = reading == null ? 0 : reading.strength();
        if (strain > 0 && player.hasStatusEffect(Catalog.BLESSING)) strain *= .25;
        if (!immune && t.ascent.step(player.getY(), strain)) {
            pulse(player, band);
        }
        if (send) {
            var buf = PacketByteBufs.create();
            buf.writeFloat((float)reading.natural());
            buf.writeFloat((float)reading.exported());
            buf.writeFloat((float)reading.imported());
            buf.writeFloat((float)t.ascent.fraction());
            buf.writeFloat((float)t.ascent.climbed());
            BlockPos gate = ReturnLedger.get(world).arrival(player.getUuid());
            buf.writeBoolean(gate != null);
            if (gate != null) buf.writeBlockPos(gate);
            ServerPlayNetworking.send(player,Deepwell.TELEMETRY,buf);
        }
    }

    static void pulse(ServerPlayerEntity player, Stratum band) {
        // No scheduled damage ticks. Residual disorientation wears off naturally.
        if (band==Stratum.CITY || band==Stratum.VORTEX) {
            var book=Folio.get(player.getServerWorld());
            if(book.pass(player.getUuid())==band.ordinal()+1) return;
            if(band==Stratum.VORTEX) {
                player.sendMessage(Text.translatable("deepwell.strict.end").formatted(Formatting.DARK_RED),false);
                player.kill();
                return;
            }
            if(!book.hollow(player.getUuid())) {
                book.hollow(player.getUuid(),true);
                message(player,"changed");
                effect(player,StatusEffects.DARKNESS,105,0);
                effect(player,StatusEffects.WEAKNESS,150,2);
            }
            sustain(player);
            return;
        }
        switch (band) {
            case RIM -> effect(player, StatusEffects.NAUSEA, 100, 0);
            case FOREST -> {
                effect(player, StatusEffects.NAUSEA, 125, 0);
                effect(player, StatusEffects.WEAKNESS, 90, 0);
            }
            case FAULT -> {
                effect(player, StatusEffects.NAUSEA, 130, 0);
                effect(player, StatusEffects.SLOWNESS, 70, 0);
                effect(player, StatusEffects.DARKNESS, 100, 0);
                player.playSound(SoundEvents.ENTITY_PHANTOM_AMBIENT,SoundCategory.AMBIENT,.55f,.58f);
            }
            case GOBLETS -> {
                effect(player, StatusEffects.WEAKNESS, 110, 1);
                effect(player, StatusEffects.MINING_FATIGUE, 90, 0);
                player.getServerWorld().spawnParticles(ParticleTypes.DAMAGE_INDICATOR,player.getX(),player.getEyeY(),
                        player.getZ(),9,.25,.38,.25,.09);
            }
            case SEA -> {
                effect(player, StatusEffects.DARKNESS, 110, 0);
                effect(player, StatusEffects.SLOWNESS, 100, 0);
                effect(player, Catalog.NUMB, 140, 0);
                effect(player, StatusEffects.BLINDNESS, 80, 0);
            }
            case CITY, VORTEX -> throw new IllegalStateException("Handled above");
        }
        float damage = (float)tuning.pulseDamage[band.ordinal()];
        if (damage > 0) player.damage(player.getDamageSources().magic(), damage);
        player.sendMessage(Text.translatable("deepwell.curse." + band.id).formatted(Formatting.RED), true);
        player.getServerWorld().playSound(null, player.getBlockPos(), SoundEvents.BLOCK_SCULK_SENSOR_CLICKING,
                SoundCategory.PLAYERS, .58f, .9f - band.ordinal() * .07f);
    }

    private static void effect(ServerPlayerEntity player, StatusEffect effect, int duration, int amp) {
        player.addStatusEffect(new StatusEffectInstance(effect,duration,amp,false,false,true));
    }
}
