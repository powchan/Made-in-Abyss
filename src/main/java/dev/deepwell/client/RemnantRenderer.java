package dev.deepwell.client;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.RemnantEntity;
import net.minecraft.client.model.*;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** Low, folded ridges. Animate a contraction from one end to the other. */
final class RemnantRenderer extends EntityRenderer<RemnantEntity> {
    private static final Identifier ATLAS=Deepwell.id("textures/entity/remnant.png");
    private final ModelPart[] folds=new ModelPart[5];

    RemnantRenderer(EntityRendererFactory.Context ctx){
        super(ctx);
        var model=new ModelData();
        var root=model.getRoot();
        for(int i=0;i<5;i++){
            float extent=2.4f-.42f*Math.abs(i-2);
            float high=2.95f-.54f*Math.abs(i-2);
            var flesh=ModelPartBuilder.create();
            flesh.uv(i*12,0).cuboid(-extent,0,-.91f,extent*2,high,1.82f);
            flesh.uv(i*12,8).cuboid(-extent+.4f,high,-.79f,extent*2-.8f,.55f,1.54f);
            for(int side:new int[]{-1,1})
                flesh.uv(0,12).cuboid(side*extent-.61f,-.49f,-.55f,1.22f,1.38f,1.1f);
            root.addChild("ridge"+i,flesh,ModelTransform.of(0,0,(i-2)*1.58f,0,0,0));
        }
        var baked=TexturedModelData.of(model,64,16).createModel();
        for(int i=0;i<5;i++)folds[i]=baked.getChild("ridge"+i);
    }

    @Override public Identifier getTexture(RemnantEntity entity){return ATLAS;}
    @Override public void render(RemnantEntity entity,float yaw,float delta,MatrixStack m,
                                 VertexConsumerProvider v,int light){
        float t=entity.age+delta;
        float beat=Math.max(0,Math.min(1,(110-t)*.2f));
        m.push();
        m.translate(0,.043,0);
        m.scale(1,1.03f-.57f*(1-beat),1);
        var out=v.getBuffer(RenderLayer.getEntityCutoutNoCull(ATLAS));
        for(int i=0;i<5;i++){
            float wave=t*.56f-i*1.25f;
            m.push();
            m.translate(0,Math.max(0,Math.sin(wave))*.067*beat,0);
            folds[i].roll=beat*.23f*(float)Math.cos(wave);
            folds[i].pitch=beat*.14f*(float)Math.sin(wave);
            folds[i].render(m,out,light,OverlayTexture.DEFAULT_UV);
            m.pop();
        }
        m.pop();
    }
}
