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
            for(var p:server.getPlayerManager().getPlayerList()){
                if(p.isAlive()&&!p.isRemoved()&&!p.isSpectator())dev.deepwell.explore.VillageLives.tick(p);
            }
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
            // A dimension change replaces the client's player even though the
            // server keeps the old effects. Don't leave the face absent until
            // the next renewal, especially when coming home through the gate.
            syncForm(player);
            if (Deepwell.inside(from) && !Deepwell.inside(to)) {
                ReturnLedger.get(from).forget(player.getUuid());
                var book=Folio.get(from);
                book.pass(player.getUuid(),0);
                if(book.finishJourney(player.getUuid()) && player.isAlive() && !player.isSpectator()
                        && player.getInventory().count(net.minecraft.item.Items.CLOCK)>0)
                    player.sendMessage(book.report(player.getUuid()),false);
            }
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer,newPlayer,alive) -> {
            reset(oldPlayer);
            Folio.get(newPlayer.getServerWorld()).pass(newPlayer.getUuid(),0);
            if(Deepwell.inside(oldPlayer.getWorld())&&(!alive||!Deepwell.inside(newPlayer.getWorld())))
                Folio.get(oldPlayer.getServerWorld()).finishJourney(newPlayer.getUuid());
            if (Deepwell.inside(oldPlayer.getWorld()) && !Deepwell.inside(newPlayer.getWorld()))
                ReturnLedger.get(oldPlayer.getServerWorld()).forget(newPlayer.getUuid());
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            ACTIVE.clear();
        });
    }

    public static void reset(ServerPlayerEntity player) { ACTIVE.remove(player); }
    /** The normal whistle signal also gives a disoriented listener a short
     * bearing, if the sender is outside the sensory reversal. */
    public static void bearing(ServerPlayerEntity sender,ServerPlayerEntity listener){
        if(sender==listener||sender.isSpectator()||listener.isSpectator()
                ||sender.getWorld()!=listener.getWorld()||sender.squaredDistanceTo(listener)>24*24
                ||Stratum.at(sender.getBlockY())!=Stratum.VORTEX
                ||Stratum.at(listener.getBlockY())!=Stratum.VORTEX)return;
        var w=sender.getServerWorld();
        if(Inversion.zone(w,sender.getBlockPos())==2||Inversion.zone(w,listener.getBlockPos())!=2)return;
        ACTIVE.computeIfAbsent(listener,k->new Tracker()).weather.inversion.guide(listener);
    }
    public static Tuning config() { return tuning; }

    private static void message(ServerPlayerEntity p,String key) {
        p.sendMessage(Text.translatable("deepwell.dive."+key).formatted(Formatting.GOLD),false);
    }
    private static void syncForm(ServerPlayerEntity p) {
        // A command teleport and the village's return trip both replace the
        // local player. The pledge drives both the body and the missing eye.
        // Tracking players receive a different packet in VillageLives.tick.
        var current=p.getStatusEffect(Catalog.PLEDGE);
        if(current!=null)p.networkHandler.sendPacket(
                new net.minecraft.network.packet.s2c.play.EntityStatusEffectS2CPacket(p.getId(),current));
        if(!Folio.get(p.getServerWorld()).hollow(p.getUuid()))return;
        current=p.getStatusEffect(Catalog.HOLLOW);
        if(current==null)sustain(p);
        else p.networkHandler.sendPacket(
                new net.minecraft.network.packet.s2c.play.EntityStatusEffectS2CPacket(p.getId(),current));
    }

    private static void sustain(ServerPlayerEntity p) {
        var current=p.getStatusEffect(Catalog.HOLLOW);
        boolean renew=current==null || current.getDuration()<40 || current.getAmplifier()!=2;
        if(renew){
            effect(p,Catalog.HOLLOW,120,2);
            current=p.getStatusEffect(Catalog.HOLLOW);
        }
        // Vanilla only sends a player's own effects to that player. Let
        // tracking clients see this one. Late arrivals get the next refresh.
        if(current!=null&&(renew||p.getServerWorld().getServer().getTicks()%40==0))
            p.getServerWorld().getChunkManager().sendToOtherNearbyPlayers(p,
                    new net.minecraft.network.packet.s2c.play.EntityStatusEffectS2CPacket(p.getId(),current));
    }

    /** Only an explicit main-hand action spends a rare relic. Repeats cannot stack. */
    public static boolean offer(ServerPlayerEntity p,ItemStack stack) {
        if (p.isSpectator() || stack.isEmpty() || stack!=p.getMainHandStack()
                || !(stack.getItem() instanceof dev.deepwell.explore.RelicItem item)
                || !item.relic.offering()) return false;
        var world=p.getServerWorld();
        if(dev.deepwell.explore.VillageLives.resident(p))return false;
        var book=Folio.get(world);
        var id=p.getUuid();
        if(world.getRegistryKey().equals(net.minecraft.world.World.OVERWORLD) && book.hollow(id)) {
            if (!p.isCreative()) stack.decrement(1);
            book.hollow(id,false);
            p.removeStatusEffect(Catalog.HOLLOW);
            p.getServerWorld().getChunkManager().sendToOtherNearbyPlayers(p,
                    new net.minecraft.network.packet.s2c.play.RemoveEntityStatusEffectS2CPacket(p.getId(),Catalog.HOLLOW));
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
        final dev.deepwell.wild.FieldJournal.Focus focus=new dev.deepwell.wild.FieldJournal.Focus();
        final ExpeditionWeather weather=new ExpeditionWeather();
        final Ascent ascent = new Ascent(tuning.freeRise,tuning.strainPerPulse,tuning.restTicks);
        Stratum band;
        Folio book;
        boolean measuring;
        int lastRead;
    }

    private static void tick(ServerPlayerEntity player) {
        Tracker t = ACTIVE.computeIfAbsent(player, p -> new Tracker());
        var world = player.getServerWorld();
        BlockPos pos = player.getBlockPos();
        Stratum band = Stratum.at(pos.getY());
        boolean bound=dev.deepwell.explore.VillageLives.resident(player);
        boolean changed = band != t.band;
        if (player.isSpectator()) {
            // A spectator must not consume the next real visit or its first-entry warning.
            t.band = null;
        } else if (changed) {
            if (!player.isCreative()&&!bound) {
                leave(player,t.band,band);
                if(!player.isAlive())return;
            }
            if(t.band!=null && t.band.ordinal()>=5 && t.band.ordinal()>band.ordinal())
                t.ascent.reset(player.getY());
            t.band = band;
            Folio.get(world).visit(player.getUuid(),band);
            if (!bound && band.ordinal()>=Stratum.CITY.ordinal() && !player.isCreative()) {
                if(Folio.get(world).pass(player.getUuid())==band.ordinal()+1)
                    message(player,band==Stratum.CITY?"paid6":"paid7");
                else player.sendMessage(Text.translatable("deepwell.strict.warning").formatted(Formatting.RED),false);
            }
            player.sendMessage(Text.literal(band.numeral + "  ·  ").append(Text.translatable(band.key()))
                    .styled(style -> style.withColor(band.color)), true);
            world.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.AMBIENT, .34f, 1.4f - .11f * band.ordinal());
        }
        t.focus.tick(player);
        boolean measuring = Survey.instrument(player) && !player.isSpectator() && !player.hasStatusEffect(Catalog.NUMB);
        boolean due = measuring && (changed || !t.measuring || player.age - t.lastRead >= 4);
        if (due) t.lastRead = player.age;
        boolean send = due && ServerPlayNetworking.canSend(player,Deepwell.TELEMETRY);
        t.measuring = measuring;
        boolean immune = bound || player.isCreative() || player.isSpectator();
        if(!immune){
            if(t.book==null)t.book=Folio.get(world);
            t.book.recordTime(player.getUuid(),band);
            t.weather.tick(player,band);
            if(!player.isAlive())return;
            if(player.age%4==0)dev.deepwell.depth.Gear.tick(player);
        }
        if (immune) t.ascent.reset(player.getY());
        boolean rising = !immune && t.ascent.needsField(player.getY());
        FieldModel.Reading reading = null;
        if (send || rising) reading = new Survey(world,pos,0).read(pos);
        double strain = reading == null ? 0 : reading.strength();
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
                effect(player, StatusEffects.MINING_FATIGUE, 90, 0);
            }
            case FAULT -> {
                effect(player, StatusEffects.NAUSEA, 130, 0);
                effect(player, StatusEffects.SLOWNESS, 70, 0);
                effect(player, StatusEffects.DARKNESS, 100, 0);
                effect(player,Catalog.VISION,68,0);
                // Only the climber hears the false cry. There is no mob, target or projectile.
                player.playSound(SoundEvents.ENTITY_PHANTOM_AMBIENT,SoundCategory.AMBIENT,.55f,.58f);
                player.playSound(SoundEvents.BLOCK_STONE_STEP,SoundCategory.AMBIENT,.85f,.76f);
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
