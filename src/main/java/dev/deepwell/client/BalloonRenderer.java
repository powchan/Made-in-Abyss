package dev.deepwell.client;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.BalloonEntity;
import net.minecraft.client.model.*;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** A sewn envelope, tensioned lines and a separately suspended dispatch.
 * There is no item stack or message data in this model. */
final class BalloonRenderer extends EntityRenderer<BalloonEntity> {
    private static final Identifier ATLAS=Deepwell.id("textures/entity/dispatch.png");
    private static final int CANVAS=0,RED=1,LEATHER=2,BRASS=3,PAPER=4,CORD=5,INK=6,WAX=7;
    private final ModelPart sail,load,ribbon,tail;

    private static void box(ModelPartBuilder b,int panel,float x,float y,float z,float w,float h,float d){
        b.uv((panel&1)*64,(panel>>1)*32).cuboid(x,y,z,w,h,d);
    }
    private static void tier(ModelPartBuilder b,int panel,float radius,float bottom,float height){
        box(b,panel,-radius,bottom,-radius,radius*2,height,radius*2);
    }
    private static ModelPartData part(ModelPartData at,String name,ModelPartBuilder b,float x,float y,float z,float yaw,float roll){
        return at.addChild(name,b,ModelTransform.of(x,y,z,0,yaw,roll));
    }

    BalloonRenderer(EntityRendererFactory.Context ctx){
        super(ctx);
        var model=new ModelData();
        var root=model.getRoot();
        var body=ModelPartBuilder.create();
        tier(body,BRASS,1.44f,-.77f,1.32f);
        tier(body,RED,2.2f,.55f,1.68f);
        tier(body,CANVAS,3.48f,2.22f,1.98f);
        tier(body,CANVAS,4.46f,4.2f,6.5f);
        tier(body,RED,4.49f,7.15f,1.21f);
        tier(body,CANVAS,3.7f,10.7f,1.65f);
        tier(body,RED,2.46f,12.35f,1.06f);
        tier(body,BRASS,1,13.41f,.89f);
        var balloon=part(root,"sail",body,0,0,0,0,0);
        var pleat=ModelPartBuilder.create();
        // Rotate the other four gores a half quarter-turn. Offset the
        // horizontal seams to avoid coplanar faces at the stepped shoulders.
        tier(pleat,CANVAS,3.47f,2.25f,1.99f);
        tier(pleat,CANVAS,4.43f,4.23f,6.42f);
        tier(pleat,RED,4.46f,7.18f,1.14f);
        tier(pleat,CANVAS,3.68f,10.65f,1.68f);
        tier(pleat,RED,2.46f,12.33f,1.06f);
        part(balloon,"pleat",pleat,0,0,0,.7853982f,0);

        var casework=ModelPartBuilder.create();
        box(casework,LEATHER,-2.71f,-6.98f,-1.96f,5.42f,2.98f,3.92f);
        box(casework,PAPER,-2.32f,-6.51f,-2.06f,4.64f,2.12f,4.12f);
        box(casework,RED,-.43f,-7.08f,-2.18f,.86f,3.22f,4.36f);
        box(casework,BRASS,-2.79f,-4.62f,-2.09f,5.58f,.55f,4.18f);
        for(int s:new int[]{-1,1}){
            box(casework,WAX,-.74f,-6.29f,s*2.28f-.2f,1.48f,1.45f,.4f);
            box(casework,BRASS,-.25f,-5.99f,s*2.5f-.09f,.5f,.77f,.18f);
        }
        var gondola=part(balloon,"load",casework,0,0,0,0,0);
        for(int i=0;i<4;i++){
            var seam=ModelPartBuilder.create();
            box(seam,RED,-.56f,4.16f,4.46f,1.12f,6.6f,.3f);
            box(seam,BRASS,-.81f,6.87f,4.73f,1.62f,1.73f,.28f);
            box(seam,INK,-.34f,7.29f,4.99f,.68f,.89f,.19f);
            box(seam,RED,-.57f,10.7f,3.67f,1.14f,1.76f,.32f);
            part(balloon,"seam"+i,seam,0,0,0,i*1.5707963f,0);
            var line=ModelPartBuilder.create();
            box(line,CORD,-.17f,-4.86f,-.17f,.34f,5.1f,.34f);
            part(gondola,"stay"+i,line,0,0,0,.62f*(i%2==0?-1:1),i<2?.59f:-.59f);
        }
        var flag=ModelPartBuilder.create();
        box(flag,RED,0,-.62f,-.15f,3.87f,1.24f,.3f);
        box(flag,BRASS,-.26f,-.79f,-.31f,.8f,1.58f,.62f);
        var streamer=part(gondola,"ribbon",flag,2.63f,-4.36f,0,0,0);
        var tip=ModelPartBuilder.create();
        box(tip,RED,0,-.55f,-.15f,3.26f,1.1f,.3f);
        box(tip,PAPER,1.81f,-.61f,-.19f,.76f,1.22f,.38f);
        part(streamer,"tail",tip,3.76f,0,0,0,0);
        sail=TexturedModelData.of(model,128,128).createModel().getChild("sail");
        load=sail.getChild("load");ribbon=load.getChild("ribbon");tail=ribbon.getChild("tail");
    }

    @Override public Identifier getTexture(BalloonEntity entity){return ATLAS;}
    @Override public void render(BalloonEntity entity,float yaw,float delta,MatrixStack m,
                                 VertexConsumerProvider v,int light) {
        float t=entity.age+delta;
        sail.yaw=t*.034f-.42f;
        sail.roll=.09f*(float)Math.sin(t*.091f);
        sail.pitch=.07f*(float)Math.cos(t*.096f);
        load.roll=.27f*(float)Math.sin(t*.19f)*Math.max(.33f,1-t*.014f)-sail.roll;
        load.pitch=.1f*(float)Math.cos(t*.15f)-sail.pitch;
        ribbon.roll=-.38f+.19f*(float)Math.sin(t*.45f);
        tail.roll=-.26f+.45f*(float)Math.sin(t*.45f-1.83f);
        m.push();
        float scale=Math.min(1,.53f+t*.059f);
        m.scale(scale,scale,scale);
        sail.render(m,v.getBuffer(RenderLayer.getEntityCutoutNoCull(ATLAS)),light,OverlayTexture.DEFAULT_UV);
        m.pop();
    }
}
