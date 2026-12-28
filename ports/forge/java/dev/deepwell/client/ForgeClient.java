package dev.deepwell.client;

import dev.deepwell.forge.ForgePackets;
import java.util.*;
import java.util.function.*;
import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.DimensionEffects;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client events are not linked on a physical dedicated server. */
public final class ForgeClient {
    private static final Map<Identifier,BiConsumer<MinecraftClient,PacketByteBuf>> READERS=new HashMap<>();
    private static final List<Consumer<MinecraftClient>> DISCONNECT=new ArrayList<>();
    private static final List<Consumer<MinecraftClient>> TICKS=new ArrayList<>();
    private static final List<BiConsumer<DrawContext,Float>> HUD=new ArrayList<>();
    private static final Map<Identifier,DimensionEffects> EFFECTS=new HashMap<>();
    static EntityRenderersEvent.RegisterRenderers renderers;
    private ForgeClient() {}

    public static void install(IEventBus mod) {
        new DeepwellClient().onInitializeClient();
        mod.addListener(ForgeClient::render);
        mod.addListener(ForgeClient::shells);
        mod.addListener(ForgeClient::effects);
        mod.addListener(ForgeClient::setup);
        var game=MinecraftForge.EVENT_BUS;
        game.addListener(ForgeClient::logout);
        game.addListener(ForgeClient::tick);
        game.addListener(ForgeClient::draw);
        ForgePackets.listen((id,buf)->{
            var reader=READERS.get(id);
            if (reader!=null) reader.accept(MinecraftClient.getInstance(),buf);
        });
    }
    static void receive(Identifier id,BiConsumer<MinecraftClient,PacketByteBuf> fn) { READERS.put(id,fn); }
    static void onLogout(Consumer<MinecraftClient> callback) { DISCONNECT.add(callback); }
    static void onTick(Consumer<MinecraftClient> callback) { TICKS.add(callback); }
    static void hud(BiConsumer<DrawContext,Float> callback) { HUD.add(callback); }
    static void sky(Identifier id,DimensionEffects effects) { EFFECTS.put(id,effects); }

    private static void setup(FMLClientSetupEvent e) {
        e.enqueueWork(FieldArt::layers);
    }
    static void translucent(Block... blocks) {
        for (var block:blocks) RenderLayers.setRenderLayer(block, RenderLayer.getTranslucent());
    }
    static void cutout(Block... blocks) {
        for (var block:blocks) RenderLayers.setRenderLayer(block, RenderLayer.getCutout());
    }
    private static void effects(RegisterDimensionSpecialEffectsEvent e) {
        EFFECTS.forEach(e::register);
    }
    private static void shells(EntityRenderersEvent.AddLayers e) {
        for(var key:e.getSkins()){
            Object renderer=e.getPlayerSkin(key);
            if(renderer instanceof net.minecraft.client.render.entity.PlayerEntityRenderer p)p.addFeature(new HollowForm(p));
        }
    }
    private static void render(EntityRenderersEvent.RegisterRenderers e) {
        renderers=e;
        try { FieldArt.init(); } finally { renderers=null; }
    }
    private static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        for (var callback:DISCONNECT) callback.accept(MinecraftClient.getInstance());
    }
    private static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase==TickEvent.Phase.END)
            for (var callback:TICKS) callback.accept(MinecraftClient.getInstance());
    }
    private static void draw(RenderGuiEvent.Post event) {
        for (var callback:HUD) callback.accept(event.getGuiGraphics(),event.getPartialTick());
    }
}
