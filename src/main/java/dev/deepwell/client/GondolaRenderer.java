package dev.deepwell.client;

import dev.deepwell.explore.GondolaEntity;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** A light timber cage, with copper straps and four suspension rods.
 * No copied textures. Each piece uses a block from the current resource pack. */
final class GondolaRenderer extends EntityRenderer<GondolaEntity> {
    GondolaRenderer(EntityRendererFactory.Context ctx){super(ctx);}
    @Override public Identifier getTexture(GondolaEntity entity){
        return net.minecraft.client.texture.SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE;
    }
    @Override public void render(GondolaEntity entity,float yaw,float delta,MatrixStack m,
                                 VertexConsumerProvider v,int light) {
        piece(m,v,light,Blocks.SPRUCE_PLANKS,0,0,0,1.8f,.2f,1.8f);
        piece(m,v,light,Blocks.CUT_COPPER,0,.19f,0,1.35f,.035f,1.35f);
        for(int s:new int[]{-1,1}){
            piece(m,v,light,Blocks.DARK_OAK_WOOD,0,.27f,.8f*s,1.8f,.16f,.15f);
            piece(m,v,light,Blocks.DARK_OAK_WOOD,.8f*s,.27f,0,.15f,.16f,1.8f);
            for(int t:new int[]{-1,1}){
                piece(m,v,light,Blocks.STRIPPED_SPRUCE_WOOD,.79f*s,.16f,.79f*t,.16f,1,.16f);
                piece(m,v,light,Blocks.OXIDIZED_COPPER,.79f*s,1,.79f*t,.21f,.18f,.21f);
                piece(m,v,light,Blocks.DEEPSLATE,.79f*s,1.18f,.79f*t,.058f,1.32f,.058f);
            }
            piece(m,v,light,Blocks.SPRUCE_WOOD,.79f*s,2.44f,0,.17f,.14f,1.76f);
        }
        piece(m,v,light,Blocks.STRIPPED_DARK_OAK_WOOD,0,2.56f,0,1.78f,.18f,.21f);
        piece(m,v,light,Blocks.CUT_COPPER,0,2.65f,0,.36f,.21f,.36f);
    }
    private static void piece(MatrixStack m,VertexConsumerProvider v,int light,Block b,
                              float x,float y,float z,float dx,float dy,float dz){
        m.push();m.translate(x-dx*.5f,y,z-dz*.5f);m.scale(dx,dy,dz);
        MinecraftClient.getInstance().getBlockRenderManager().renderBlockAsEntity(
                b.getDefaultState(),m,v,light,OverlayTexture.DEFAULT_UV);
        m.pop();
    }
}
