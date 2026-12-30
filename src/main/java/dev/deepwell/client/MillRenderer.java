package dev.deepwell.client;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.MillSpindle;
import net.minecraft.client.model.*;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.RotationAxis;

/** Four tapering sails on one shaft. One mesh per renderer, one shared
 * world clock for all observers. The server never moves terrain or entities. */
final class MillRenderer implements BlockEntityRenderer<MillSpindle> {
    private static final RenderLayer SAILS=RenderLayer.getEntityCutoutNoCull(
            Deepwell.id("textures/entity/mill_sails.png"));
    private final ModelPart blade;

    MillRenderer(){
        var data=new ModelData();
        var b=ModelPartBuilder.create()
            .uv(0,0).cuboid(-2,6,1,4,70,4)
            .uv(0,0).cuboid(-3,7,0,6,11,6)
            .uv(96,0).cuboid(-3.5f,12,-.5f,7,3,7)
            .uv(32,0).cuboid(2,22,2,10,14,1)
            .uv(32,14).cuboid(2,36,2,14,15,1)
            .uv(32,29).cuboid(2,51,2,17,13,1)
            .uv(72,28).cuboid(2,64,2,17,6,1)
            .uv(32,48).cuboid(2,70,2,17,4,1)
            .uv(0,79).cuboid(-3,21,1,16,2,3)
            .uv(0,83).cuboid(-3,35,1,20,2,3)
            .uv(0,87).cuboid(-3,50,1,23,2,3)
            .uv(0,91).cuboid(-3,73,1,23,2,3)
            .uv(0,22).cuboid(18,51,1,2,22,3)
            .uv(0,22).cuboid(15,36,1,2,14,3)
            .uv(0,22).cuboid(11,22,1,2,13,3)
            .uv(96,0).cuboid(-2.5f,64,.5f,5,5,5);
        data.getRoot().addChild("blade",b,ModelTransform.of(0,0,0,0,0,0));
        blade=TexturedModelData.of(data,128,128).createModel();
    }
    @Override public void render(MillSpindle spindle,float dt,MatrixStack m,VertexConsumerProvider vertices,int light,int overlay){
        var world=spindle.getWorld();
        if(world==null||!spindle.visibleSails())return;
        var state=spindle.getCachedState();
        var faces=vertices.getBuffer(SAILS);
        float angle=state.get(Properties.LOCKED)?45f:(world.getTime()%360+dt);
        m.push();
        m.translate(.5,.5,.5);
        float yaw=switch(state.get(Properties.HORIZONTAL_FACING)){
            case NORTH -> 180f;
            case WEST -> -90f;
            case EAST -> 90f;
            default -> 0f;
        };
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yaw));
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angle));
        for(int i=0;i<4;i++){
            blade.render(m,faces,light,overlay);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(90f));
        }
        m.pop();
    }
}
