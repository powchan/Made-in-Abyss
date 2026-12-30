package dev.deepwell.client;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.fauna.Fauna;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

final class FieldArt {
    private FieldArt() {}
    static void init() {
        WildModel.register();
        for(var s:dev.deepwell.world.Stratum.values()) {
            for(var b:dev.deepwell.depth.Band.of(s).cutouts()) BlockRenderLayerMap.INSTANCE.putBlock(b,RenderLayer.getCutout());
        }
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(),Catalog.FLOWER,Catalog.SAINONA,Catalog.BUSH,Catalog.BULB,Catalog.GLOW,Catalog.ROPE,
                Catalog.SILK_LINE,Catalog.MIST_BUD,Catalog.FALSE_BLOOM,Catalog.FRUIT_VINE,Catalog.WATER_CAP,Catalog.NEST,Catalog.THERMAL);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getTranslucent(),Catalog.WISP,Catalog.UPSTREAM,Catalog.MIMIC,Catalog.FLOE,Catalog.HATCH);
        creature(Fauna.LEAFEAR, "leafear",0,.36f,1f);
        creature(Fauna.SPINEBACK,"spineback",1,.72f,1.08f);
        creature(Fauna.LANTERN_CLAW,"lantern_claw",2,.89f,1.15f);
        creature(Fauna.EMPEROR,"abyss_emperor",3,1.47f,1.82f);
        EntityRendererRegistry.register(Fauna.SPINE, ctx -> new FlyingItemEntityRenderer<>(ctx,1.15f,false));
        EntityRendererRegistry.register(Fauna.REMNANT, RemnantRenderer::new);
        EntityRendererRegistry.register(Fauna.BALLOON, BalloonRenderer::new);
        EntityRendererRegistry.register(Fauna.GONDOLA, GondolaRenderer::new);
        EntityRendererRegistry.register(Fauna.DIVING_BELL, DivingBellRenderer::new);
        BlockEntityRendererFactories.register(Catalog.MILL_TYPE,ctx -> new MillRenderer());
        BlockEntityRendererFactories.register(Catalog.STAND_TYPE, ctx -> (stand,dt,m,vertices,light,overlay) -> {
            if (stand.display().isEmpty() || stand.getWorld()==null) return;
            double t=(stand.getWorld().getTime() % 7200)+dt;
            m.push();
            m.translate(.5,1.02+.04*Math.sin(t*.067),.5);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float)t*1.5f));
            m.scale(1.03f,1.03f,1.03f);
            MinecraftClient.getInstance().getItemRenderer().renderItem(stand.display(), ModelTransformationMode.GROUND,
                    light,overlay,m,vertices,stand.getWorld(),0);
            m.pop();
        });
    }
    private static <T extends MobEntity> void creature(EntityType<T> type, String texture, int shape,float shadow,float k) {
        Identifier skin = Deepwell.id("textures/entity/"+texture+".png");
        EntityRendererRegistry.register(type, ctx -> new MobEntityRenderer<T,CavernModel<T>>(ctx,new CavernModel<>(shape),shadow) {
            @Override public Identifier getTexture(T entity) { return skin; }
            @Override protected void scale(T entity, MatrixStack matrices,float tickDelta) { matrices.scale(k,k,k); }
        });
    }
}
