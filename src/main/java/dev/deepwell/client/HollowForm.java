package dev.deepwell.client;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.model.*;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/**
 * Three original shell anatomies for hollow explorers. No player skin is
 * read or replaced. Follow the existing skeleton, including armour poses,
 * crouching and swimming. Separate parts keep grips and boots readable.
 */
final class HollowForm extends FeatureRenderer<AbstractClientPlayerEntity,PlayerEntityModel<AbstractClientPlayerEntity>> {
    private static final Identifier ATLAS=Deepwell.id("textures/entity/hollow.png");
    private final Shell[] forms={new Shell(0),new Shell(1),new Shell(2)};
    HollowForm(PlayerEntityRenderer base){super(base);}

    static void install(){
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type,renderer,helper,ctx)->{
            if(renderer instanceof PlayerEntityRenderer p)helper.register(new HollowForm(p));
        });
    }

    @Override public void render(MatrixStack matrices,VertexConsumerProvider vertices,int light,
            AbstractClientPlayerEntity player,float swing,float distance,float delta,float age,float yaw,float pitch){
        if(player.isInvisible()||player.isSpectator()||!player.hasStatusEffect(Catalog.HOLLOW))return;
        int pattern=Math.floorMod(player.getUuid().hashCode(),forms.length);
        var body=getContextModel();
        var skin=forms[pattern];
        var ink=vertices.getBuffer(RenderLayer.getEntityCutoutNoCull(ATLAS));
        skin.fan.roll=.09f*(float)Math.sin(age*.085f);
        skin.frill.pitch=.10f*(float)Math.sin(age*.094f);
        skin.side.yaw=.14f*(float)Math.sin(age*.11f);
        show(matrices,ink,light,body.head,skin.head);
        show(matrices,ink,light,body.body,skin.back);
        show(matrices,ink,light,body.leftArm,skin.arm);
        show(matrices,ink,light,body.rightLeg,skin.shin);
    }
    private static void show(MatrixStack m,VertexConsumer ink,int light,ModelPart joint,ModelPart shell){
        if(!joint.visible)return;
        m.push();
        joint.rotate(m);
        shell.render(m,ink,light,OverlayTexture.DEFAULT_UV);
        m.pop();
    }

    private static final class Shell {
        final ModelPart head,back,arm,shin,fan,frill,side;
        private static ModelPartBuilder box(ModelPartBuilder part,int dye,float x,float y,float z,float w,float h,float d){
            return part.uv((dye&1)*64,(dye>>1)*32).cuboid(x,y,z,w,h,d);
        }
        private static ModelPartData join(ModelPartData parent,String name,ModelPartBuilder geometry,float x,float y,float z,float pitch,float yaw,float roll){
            return parent.addChild(name,geometry,ModelTransform.of(x,y,z,pitch,yaw,roll));
        }
        Shell(int form){
            var model=new ModelData();
            var root=model.getRoot();
            int shell=form==0?1:form==1?4:2;
            int edge=form==0?3:form==1?1:4;
            int iris=form==1?7:6;
            // Broken layers of nacre over the brow. Keep a darker lower
            // jaw behind the feelers and an unbroken silhouette at the ears.
            var skull=ModelPartBuilder.create();
            box(skull,0,-4.78f,-8.66f,-4.78f,9.56f,9.15f,9.56f);
            box(skull,shell,-5,-8.95f,-4.95f,10,3.9f,10);
            box(skull,shell,-4,-9.63f,-4,8,1,8);
            box(skull,edge,-2.6f,-9.96f,-2,5.2f,1,5);
            box(skull,shell,-5.13f,-7.6f,-4.2f,1.4f,6,7.4f);
            box(skull,shell,3.73f,-7.8f,-4.2f,1.4f,5.2f,7.4f);
            box(skull,2,-3.3f,-2.4f,-5,6.6f,2.7f,1);
            if(form==0) {
                // A single large lens on the left, two smaller recessed pits.
                box(skull,2,-4.7f,-6.8f,-5.35f,5.3f,5.2f,1);
                box(skull,5,-4.25f,-6.3f,-5.65f,4.4f,4.1f,1);
                box(skull,iris,-3.7f,-5.85f,-5.8f,3,3,1);
                box(skull,5,-2.6f,-5.88f,-5.95f,1.05f,2.35f,1);
                for(int i=0;i<2;i++)box(skull,7,1.7f+i,-5.4f+i*1.8f,-5.1f,1.25f,1.1f,.65f);
            }else if(form==1){
                for(int s:new int[]{-1,1}){
                    box(skull,5,s*2.4f-1.88f,-5.93f,-5.29f,3.76f,3.7f,1);
                    box(skull,iris,s*2.4f-1.22f,-5.3f,-5.6f,2.44f,2.32f,1);
                    box(skull,5,s*2.4f-.41f,-5.31f,-5.82f,.82f,1.94f,.5f);
                }
                box(skull,edge,-.57f,-9.13f,-5.43f,1.14f,6.1f,1);
            }else{
                box(skull,5,-4.2f,-5.75f,-5.19f,8.4f,3.21f,1);
                for(int i=0;i<4;i++)box(skull,iris,1.94f*i-3.55f,-4.83f-(i&1)*.49f,-5.6f,1.27f,1.67f,.65f);
                box(skull,edge,-1,-9.9f,-5.3f,2,3.7f,1);
            }
            var brow=join(root,"head",skull,0,0,0,0,0,0);
            var feelers=ModelPartBuilder.create();
            for(int k=-2;k<=2;k++){
                box(feelers,(k&1)==0?shell:edge,k*1.28f-.48f,0,-.58f,.96f,
                        (form==2?3.8f:2.5f)-Math.abs(k)*.59f,1.1f);
            }
            join(brow,"frill",feelers,0,-1.64f,-5.28f,0,0,0);

            var branches=ModelPartBuilder.create();
            if(form==0){
                // A curled ridge breaking into three nacre flutes.
                box(branches,shell,-1,-3,-2,4,4,4);
                box(branches,edge,.12f,-4,-1.44f,3,1.7f,2.88f);
                box(branches,iris,1,-2.1f,-2.14f,1.05f,1.1f,.5f);
                for(int i=0;i<3;i++)box(branches,edge,2.2f+i*.83f,-3+i*1.2f,-.9f,1.7f,1,.98f);
            }else if(form==1){
                for(int i=0;i<5;i++){
                    box(branches,shell,-2.8f+1.65f*i,-3.8f+i*.59f,0,1.9f,4.8f,.86f);
                    box(branches,edge,-2.8f+1.65f*i,-4.2f+i*.59f,-.3f,1.57f,1.17f,1.23f);
                }
            }else{
                for(int i=0;i<4;i++){
                    float y=-2-i%3*1.13f;
                    box(branches,edge,-1+1.33f*i,y,-.4f,1,2-y,1);
                    box(branches,shell,-1.21f+1.33f*i,y-1,-.62f,1.42f,1.25f,1.48f);
                }
            }
            join(brow,"fan",branches,3.09f,-8,1,.23f,.21f,0);
            var lobes=ModelPartBuilder.create();
            for(int i=0;i<4;i++){
                int tip=i==2?iris:shell;
                box(lobes,tip,-1.2f-i*.74f,-1.6f+i*.9f,-1+i*.77f,2,1.55f,2.28f);
                box(lobes,edge,-1.78f-i*.74f,-1.6f+i*.9f,-.97f+i*.77f,.96f,1,1.68f);
            }
            join(brow,"side",lobes,-4.55f,-5.9f,.23f,0,0,.37f);
            var spine=ModelPartBuilder.create();
            for(int i=0;i<4;i++){
                box(spine,i==3?edge:shell,-3.48f+i*.41f,i*2.87f,2.13f,7-i*.85f,3.6f,2.9f-i*.3f);
                box(spine,0,-1,i*2.87f+.56f,4.52f-i*.3f,2,2,1.04f);
                box(spine,i==3?iris:edge,-.6f,i*2.87f+.86f,5.2f-i*.3f,1.2f,.92f,.69f);
            }
            join(root,"back",spine,0,0,0,0,0,0);
            var claw=ModelPartBuilder.create();
            box(claw,edge,-2.28f,-2.9f,-3.05f,6.34f,4.4f,6.1f);
            box(claw,shell,-1.7f,-3.52f,-2.52f,6.67f,2.9f,5.04f);
            box(claw,0,-1.92f,.7f,-2.63f,5.52f,7,5.36f);
            for(int i=0;i<3;i++)box(claw,i==1?edge:shell,.7f,1.48f+i*1.9f,-2.8f,3.26f,1.52f,5.64f);
            box(claw,shell,2.42f,6,-2.5f,1.51f,4.63f,2);
            box(claw,shell,2.1f,6.48f,1,1.44f,3.73f,1.48f);
            join(root,"arm",claw,0,0,0,0,0,0);
            var scutes=ModelPartBuilder.create();
            for(int i=0;i<4;i++)box(scutes,i==1?edge:shell,-3.27f+i*.16f,1+i*1.81f,-2.7f,2.16f,1.65f,5.35f);
            join(root,"shin",scutes,0,0,0,0,0,0);
            var mesh=TexturedModelData.of(model,128,128).createModel();
            head=mesh.getChild("head");
            back=mesh.getChild("back");
            arm=mesh.getChild("arm");
            shin=mesh.getChild("shin");
            fan=head.getChild("fan");
            side=head.getChild("side");
            frill=head.getChild("frill");
        }
    }
}
