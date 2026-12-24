package dev.deepwell.forge;

import java.util.function.*;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;

public final class ForgeHooks {
    private static final IEventBus BUS=MinecraftForge.EVENT_BUS;
    private ForgeHooks() {}

    public interface Changed { void apply(ServerPlayerEntity p,ServerWorld from,ServerWorld to); }
    public interface Respawn { void apply(ServerPlayerEntity old,ServerPlayerEntity next,boolean alive); }

    public static void serverTick(Consumer<MinecraftServer> action) {
        BUS.addListener((TickEvent.ServerTickEvent e)->{
            if (e.phase==TickEvent.Phase.END) action.accept(e.getServer());
        });
    }
    public static void worldTick(Consumer<ServerWorld> action) {
        BUS.addListener((TickEvent.LevelTickEvent e)->{
            if (e.phase==TickEvent.Phase.END && e.level instanceof ServerWorld world) action.accept(world);
        });
    }
    public static void disconnect(Consumer<ServerPlayerEntity> action) {
        BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e)->{
            if (e.getEntity() instanceof ServerPlayerEntity p) action.accept(p);
        });
    }
    public static void stopped(Consumer<MinecraftServer> action) {
        BUS.addListener((ServerStoppedEvent e)->action.accept(e.getServer()));
    }
    public static void change(Changed callback) {
        BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e)->{
            if (e.getEntity() instanceof ServerPlayerEntity p) {
                var previous=p.getServerWorld().getServer().getWorld(e.getFrom());
                if (previous!=null) callback.apply(p,previous,p.getServerWorld());
            }
        });
    }
    public static void respawn(Respawn callback) {
        BUS.addListener((PlayerEvent.Clone e)->{
            if (e.getOriginal() instanceof ServerPlayerEntity old && e.getEntity() instanceof ServerPlayerEntity next)
                callback.apply(old,next,!e.isWasDeath());
        });
    }
    public static void preventDeath(BiPredicate<LivingEntity,DamageSource> allow) {
        BUS.addListener(EventPriority.LOW,(LivingDeathEvent e)->{
            if (e.getEntity().getWorld() instanceof ServerWorld && !allow.test(e.getEntity(),e.getSource()))
                e.setCanceled(true);
        });
    }
    public static void afterDeath(BiConsumer<LivingEntity,DamageSource> action) {
        BUS.addListener(EventPriority.LOWEST,(LivingDeathEvent e)->{
            if (!e.isCanceled() && e.getEntity().getWorld() instanceof ServerWorld)
                action.accept(e.getEntity(),e.getSource());
        });
    }
}
