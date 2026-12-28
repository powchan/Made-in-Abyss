package dev.deepwell.client;

import dev.deepwell.explore.DivingBellEntity;
import net.minecraft.block.Block;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** A ring of overlapping bronze facets, with a sight glass through the floor. */
final class DivingBellRenderer extends EntityRenderer<DivingBellEntity> {
    DivingBellRenderer(EntityRendererFactory.Context ctx){super(ctx);}
    @Override public Identifier getTexture(DivingBellEntity entity){
        return net.minecraft.client.texture.SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE;
    }
    @Override public void render(DivingBellEntity entity,float yaw,float delta,MatrixStack m,
                                 VertexConsumerProvider v,int light) {
        // At every level a series of overlapping facets makes an octagon.
        // Leave wide views onto the water and a clear break in each handrail.
        int lit=0xf000f0;
        var black=Blocks.POLISHED_BLACKSTONE;
        var bronze=Blocks.WAXED_CUT_COPPER;
        var patina=Blocks.OXIDIZED_COPPER;
        var porthole=Blocks.CYAN_STAINED_GLASS;
        piece(m,v,light,porthole,0,0,0,1.7f,.18f,1.7f);
        for(int i=0;i<8;i++){
            m.push();
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(45*i));
            piece(m,v,light,black,0,.01f,1.13f,1.06f,.18f,.66f);
            piece(m,v,light,bronze,0,.17f,1.23f,1.14f,.05f,.42f);
            piece(m,v,light,patina,0,.24f,1.42f,1.2f,.27f,.11f);
            piece(m,v,light,bronze,0,.51f,1.43f,1.2f,.09f,.14f);
            // The struts sit at the corners rather than blocking a rider's gaze.
            piece(m,v,light,black,-.55f,.28f,1.38f,.145f,1.99f,.16f);
            piece(m,v,light,bronze,-.55f,.64f,1.38f,.20f,.14f,.21f);
            piece(m,v,lit,Blocks.SEA_LANTERN,-.55f,1.94f,1.38f,.157f,.14f,.17f);
            piece(m,v,light,bronze,0,2.17f,1.39f,1.18f,.19f,.18f);
            piece(m,v,light,patina,0,2.36f,1.19f,1.1f,.18f,.39f);
            piece(m,v,light,black,0,2.54f,.92f,.88f,.18f,.38f);
            piece(m,v,light,bronze,0,2.72f,.58f,.61f,.1f,.42f);
            m.pop();
        }
        piece(m,v,lit,Blocks.SEA_LANTERN,0,2.72f,0,.91f,.12f,.91f);
        piece(m,v,light,black,0,2.84f,0,.75f,.16f,.75f);
    }
    private static void piece(MatrixStack m,VertexConsumerProvider v,int light,Block b,
                              float x,float y,float z,float dx,float dy,float dz){
        m.push();m.translate(x-dx*.5f,y,z-dz*.5f);m.scale(dx,dy,dz);
        MinecraftClient.getInstance().getBlockRenderManager().renderBlockAsEntity(
                b.getDefaultState(),m,v,light,OverlayTexture.DEFAULT_UV);
        m.pop();
    }
}
