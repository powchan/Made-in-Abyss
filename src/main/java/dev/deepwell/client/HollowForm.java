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
 * Six original shell anatomies for hollow explorers. No player skin is
 * read or replaced. Follow the existing skeleton, including armour poses,
 * crouching and swimming. Separate parts keep grips and boots readable.
 */
final class HollowForm extends FeatureRenderer<AbstractClientPlayerEntity,PlayerEntityModel<AbstractClientPlayerEntity>> {
    private static final Identifier ATLAS=Deepwell.id("textures/entity/hollow.png");
    private final Shell[] forms={new Shell(0),new Shell(1),new Shell(2),new Shell(3),new Shell(4),new Shell(5)};
    HollowForm(PlayerEntityRenderer base){super(base);}

    static void install(){
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type,renderer,helper,ctx)->{
            if(renderer instanceof PlayerEntityRenderer p)helper.register(new HollowForm(p));
        });
    }

    @Override public void render(MatrixStack matrices,VertexConsumerProvider vertices,int light,
            AbstractClientPlayerEntity player,float swing,float distance,float delta,float age,float yaw,float pitch){
        var oath=player.getStatusEffect(Catalog.PLEDGE);
        int shape=oath==null?0:oath.getAmplifier()/2;
        if(player.isInvisible()||player.isSpectator()||shape==0&&!player.hasStatusEffect(Catalog.HOLLOW))return;
        int pattern=shape>0?(shape-1)%forms.length:Math.floorMod(player.getUuid().hashCode(),3);
        var body=getContextModel();
        var skin=forms[pattern];
        var ink=vertices.getBuffer(RenderLayer.getEntityCutoutNoCull(ATLAS));
        skin.fan.roll=.09f*(float)Math.sin(age*.085f);
        skin.frill.pitch=.10f*(float)Math.sin(age*.094f);
        skin.side.yaw=.14f*(float)Math.sin(age*.11f);
        skin.fingers.pitch=-.18f+.26f*(float)Math.sin(age*.21f);
        skin.fingers.yaw=.074f*(float)Math.sin(age*.165f);
        if(pattern==4)skin.side.roll=.23f+.17f*(float)Math.sin(age*.14f);
        if(shape>0){
            var shroud=skin.shroud;
            shroud.breathing.pitch=.035f*(float)Math.sin(age*.12f);
            shroud.pendant.pitch=.16f+.12f*(float)Math.sin(age*.09f)+.45f*Math.abs(body.rightLeg.pitch);
            show(matrices,ink,light,body.body,shroud.trunk);
            show(matrices,ink,light,body.leftArm,shroud.left);
            show(matrices,ink,light,body.rightArm,shroud.right);
            show(matrices,ink,light,body.leftLeg,shroud.footL);
            show(matrices,ink,light,body.rightLeg,shroud.footR);
        }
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

    // A permanent body grows past the human silhouette. Bind the shroud
    // to the real joints so the legs still separate on ladders and stairs.
    // A reversible curse keeps the earlier partial growths.
    private static final class Shroud {
        private final ModelPart trunk,left,right,footL,footR,breathing,pendant;
        Shroud(int n,int shell,int edge){
            var model=new ModelData();var root=model.getRoot();
            var trunkShell=ModelPartBuilder.create();
            Shell.box(trunkShell,0,-4.32f,-.16f,-2.36f,8.64f,12.52f,4.72f);
            Shell.box(trunkShell,edge,-4.8f,0,-2.77f,9.6f,1.72f,5.54f);
            Shell.box(trunkShell,shell,-4.72f,1.37f,-2.69f,9.44f,2.08f,5.38f);
            for(int k=0;k<3;k++){
                float half=4.56f+.22f*k;
                Shell.box(trunkShell,k==2?edge:shell,-half,8.04f+k*1.48f,-2.7f-.31f*k,2*half,1.62f,5.4f+.62f*k);
            }
            var core=Shell.join(root,"carapace",trunkShell,0,0,0,0,0,0);
            var chest=ModelPartBuilder.create();var tail=ModelPartBuilder.create();
            if(n==0){
                // Each facet has its own dark socket and small reflected light.
                for(int k=0;k<5;k++){
                    float x=(k<3?k*2.6f-2.6f:(k-3)*3-1.5f);
                    float y=k<3?-1.5f:1;
                    Shell.box(chest,2,x-1.43f,y-1.4f,-.6f,2.86f,2.8f,1.45f);
                    Shell.box(chest,5,x-1.03f,y-1.07f,-1,2.06f,2.14f,.7f);
                    Shell.box(chest,6,x-.65f,y-.75f,-1.24f,1.3f,1.61f,.53f);
                    Shell.box(chest,0,x-.23f,y-.77f,-1.45f,.65f,1.35f,.4f);
                }
                for(int d:new int[]{-1,1}){
                    Shell.box(tail,2,d*3-.23f,-1,0,.46f,4,1);
                    Shell.box(tail,1,d*3-1,3,-.31f,2,3,1.6f);
                    Shell.box(tail,6,d*3-.5f,4,-.62f,1,1,1);
                }
            }else if(n==1){
                // Three curved rows fold in from the shoulders.
                for(int k=0;k<3;k++){
                    float span=5.4f-k*.46f;
                    Shell.box(chest,4,-span,k*2-3.7f,-2+.24f*k,span*2,2.75f,3.75f);
                    Shell.box(chest,1,-span,k*2-3.7f,-2.26f+.24f*k,span*2,.45f,3.6f);
                    Shell.box(chest,0,-.86f,k*2-3.83f,-2.67f+.24f*k,1.72f,1.88f,1.12f);
                }
                Shell.box(tail,4,-4,0,0,8,3,2);Shell.box(tail,2,-2.8f,3,0,5.6f,2,2);
            }else if(n==2){
                // Fine loom work, thread wound diagonally on a pair of hooks.
                for(int d:new int[]{-1,1}){
                    Shell.box(chest,2,3*d-1,-4,-1.12f,2,7,2.2f);
                    Shell.box(chest,4,3*d-1.36f,-.7f,-1.64f,2.72f,1.32f,2.92f);
                    Shell.box(tail,1,2*d-.37f,0,0,.74f,6,1);
                    Shell.box(tail,6,2*d-.69f,5.86f,-.32f,1.38f,1.65f,1.61f);
                }
                for(int i=0;i<5;i++)Shell.box(chest,(i&1)==0?1:4,-2.41f,i*.86f-2.24f,-1,4.82f,.64f,1.5f);
            }else if(n==3){
                // The distended stomach, separate from the jaw.
                for(int k=-2;k<=2;k++){
                    float half=5.85f-.46f*k*k,depth=3.72f-.63f*k*k;
                    Shell.box(chest,k==2?2:3,-half,k*1.83f-.68f,-depth,half*2,1.94f,depth+4);
                }
                for(int d:new int[]{-1,1})Shell.box(tail,1,d*3-1.15f,-.6f,-.4f,2.3f,3.8f,1.8f);
            }else if(n==4){
                // Exposed ribs over a dark, resonating cavity.
                Shell.box(chest,5,-3.54f,-2.86f,-1.15f,7.08f,5.72f,2);
                for(int d:new int[]{-1,1}){
                    for(int k=-2;k<=2;k++){
                        Shell.box(chest,1,d*2.6f-1.1f,k*1.36f-.5f,-1.9f,2.2f,1,1.2f);
                        Shell.box(chest,7,d*1.32f-.42f,k*1.24f-.32f,-1.85f,.84f,.64f,1.12f);
                    }
                    Shell.box(tail,2,d*3-.5f,0,0,1,6.5f,1);
                    Shell.box(tail,7,d*3-1,5,-.6f,2,2,2);
                }
                Shell.box(chest,6,-.5f,-2,-1.7f,1,4,1.45f);
            }else{
                // Small suspended mirrors, each with a single bright edge.
                for(int i=-1;i<=1;i++){
                    Shell.box(chest,3,2.8f*i-1.3f,-3.7f+Math.abs(i),-1.26f,2.6f,5.2f,2.11f);
                    Shell.box(chest,4,2.8f*i-.94f,-3.33f+Math.abs(i),-1.61f,1.88f,4.5f,.66f);
                    Shell.box(chest,6,2.8f*i-.94f,-3.33f+Math.abs(i),-1.97f,.54f,3.3f,.68f);
                    Shell.box(tail,2,2.5f*i-.28f,-.6f,0,.56f,2,1);
                    Shell.box(tail,7,2.5f*i-1.09f,1.4f,0,2.18f,3.6f-Math.abs(i),1);
                }
            }
            Shell.join(core,"breath",chest,0,5.55f,-2.66f,0,0,0);
            Shell.join(core,"pendant",tail,0,11.96f,2.78f,.15f,0,0);
            for(int which:new int[]{-1,1}){
                var arm=ModelPartBuilder.create();
                float mid=which*.75f;
                Shell.box(arm,0,mid-2.62f,-2.33f,-2.38f,5.24f,12.75f,4.76f);
                Shell.box(arm,shell,mid-2.88f,-2.77f,-2.64f,5.76f,4.76f,5.28f);
                Shell.box(arm,edge,mid-2.91f,1.18f,-2.68f,5.82f,1.12f,5.36f);
                Shell.box(arm,2,mid-2.69f,5.8f,-2.49f,5.38f,3.75f,4.98f);
                float span=n==1?6.3f:n==3?5.79f:5.18f;
                for(int k=0;k<3;k++){
                    float side=mid+(span-.86f)*which*.5f;
                    Shell.box(arm,k%2==0?shell:edge,side-.81f,2.18f+k*1.64f,-span*.5f,1.62f,1.26f,span);
                    Shell.box(arm,n==2?1:shell,mid-1.96f+k*1.39f,8.79f,-2.6f,1.1f,2.34f,2.24f);
                }
                Shell.join(root,which>0?"left":"right",arm,0,0,0,0,0,0);
                var foot=ModelPartBuilder.create();
                Shell.box(foot,0,-2.36f,-.22f,-2.36f,4.72f,12.15f,4.72f);
                Shell.box(foot,edge,-2.48f,2.07f,-2.63f,4.96f,1.28f,5.11f);
                Shell.box(foot,shell,-2.45f,3.27f,-2.51f,4.9f,3.75f,4.96f);
                Shell.box(foot,edge,-2.47f,7.79f,-2.82f,4.94f,1.2f,5.3f);
                Shell.box(foot,2,-2.63f,8.77f,-3.44f,5.26f,3.16f,6.13f);
                int toes=n==2?3:2;
                for(int k=0;k<toes;k++){
                    float pitch=4.66f/toes;
                    Shell.box(foot,shell,-2.33f+k*pitch,10.2f,-4.23f-(k&1)*.45f,pitch-.16f,1.8f,2);
                }
                Shell.join(root,which>0?"footL":"footR",foot,0,0,0,0,0,0);
            }
            var skin=TexturedModelData.of(model,128,128).createModel();
            trunk=skin.getChild("carapace");breathing=trunk.getChild("breath");pendant=trunk.getChild("pendant");
            left=skin.getChild("left");right=skin.getChild("right");
            footL=skin.getChild("footL");footR=skin.getChild("footR");
        }
    }

    private static final class Shell {
        final Shroud shroud;
        final ModelPart head,back,arm,shin,fan,frill,side,fingers;
        private static ModelPartBuilder box(ModelPartBuilder part,int dye,float x,float y,float z,float w,float h,float d){
            return part.uv((dye&1)*64,(dye>>1)*32).cuboid(x,y,z,w,h,d);
        }
        private static ModelPartData join(ModelPartData parent,String name,ModelPartBuilder geometry,float x,float y,float z,float pitch,float yaw,float roll){
            return parent.addChild(name,geometry,ModelTransform.of(x,y,z,pitch,yaw,roll));
        }
        Shell(int form){
            var model=new ModelData();
            var root=model.getRoot();
            int shell=new int[]{1,4,2,3,1,7}[form];
            int edge=new int[]{3,1,4,1,7,3}[form];
            int iris=form==1?7:6;
            shroud=new Shroud(form,shell,edge);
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
            }else if(form==2){
                box(skull,5,-4.2f,-5.75f,-5.19f,8.4f,3.21f,1);
                for(int i=0;i<4;i++)box(skull,iris,1.94f*i-3.55f,-4.83f-(i&1)*.49f,-5.6f,1.27f,1.67f,.65f);
                box(skull,edge,-1,-9.9f,-5.3f,2,3.7f,1);
            }else if(form==3){
                // Eyes perch just above the lid of the cauldron jaw.
                for(int d:new int[]{-1,1}){
                    box(skull,edge,d*3.69f-1.21f,-7.37f,-5.42f,2.42f,3.36f,1);
                    box(skull,5,d*3.69f-.94f,-6.92f,-5.63f,1.88f,2.29f,1);
                    box(skull,7,d*3.69f-.56f,-6.24f,-5.92f,1.12f,1.24f,.8f);
                }
                box(skull,shell,-1.08f,-5.6f,-5.48f,2.16f,2.4f,1);
            }else if(form==4){
                // Closed lids and hanging beads. The ears do the work.
                for(int d:new int[]{-1,1}){
                    box(skull,edge,d*2.61f-1.56f,-5.64f,-5.19f,3.12f,2.18f,1);
                    box(skull,5,d*2.61f-1.42f,-4.78f,-5.45f,2.84f,.71f,1);
                    box(skull,7,d*3.16f-.4f,-3.55f,-5.27f,.8f,1.12f,.9f);
                }
                box(skull,shell,-.61f,-8.95f,-5.23f,1.22f,5.1f,1);
            }else{
                // A recessed silver record with a single reflection.
                box(skull,edge,-3.28f,-7.73f,-5.48f,6.56f,5.59f,1);
                box(skull,5,-2.75f,-7.29f,-5.74f,5.5f,4.7f,1);
                box(skull,6,-1.93f,-6.61f,-5.98f,3.86f,3.34f,1);
                box(skull,1,-1.61f,-6.31f,-6.17f,1.24f,1.24f,1);
                box(skull,5,.25f,-5.43f,-6.12f,1.17f,1.9f,1);
            }
            if(form==3){
                // A capacious lower jaw opens into a second row of teeth.
                box(skull,3,-6.2f,-3.4f,-7,12.4f,4.8f,9.2f);
                box(skull,5,-5.5f,-3.6f,-7.3f,11,2.9f,1);
                for(int n=0;n<7;n++)box(skull,1,-5.1f+n*1.48f,-1.8f-n%2*.62f,-7.6f,1.26f,1.7f,1);
                box(skull,edge,-4.5f,.66f,-6.2f,9,1.7f,6.5f);
            }else if(form==4){
                // Wide, fluted ears with hollow resonating chambers.
                for(int d:new int[]{-1,1}){
                    box(skull,3,d*6-1.4f,-7,-2,2.8f,4.6f,4);
                    box(skull,1,d*7-1.4f,-11,-2.3f,2.8f,7.2f,5);
                    box(skull,7,d*8-1.9f,-14,-3,3.8f,7.6f,5.8f);
                    box(skull,5,d*8-1.16f,-13,-3.3f,2.32f,5.6f,1);
                    box(skull,6,d*8-.51f,-11.8f,-3.7f,1.02f,3.2f,1);
                }
            }else if(form==5){
                // A small crown of mirrors hanging by the temples.
                box(skull,3,-7,-11,0,14,1.5f,1.8f);
                for(int i=0;i<3;i++){
                    int h=i==1?5:3;
                    box(skull,2,-5.5f+i*4,-10-h,-1,3,h,1.5f);
                    box(skull,6,-5+i*4,-9.5f-h,-1.3f,2,h-1,1);
                }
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
            if(form==1){
                for(int n=0;n<4;n++){
                    box(spine,edge,-6+n*.6f,2.4f*n,3,12-1.2f*n,2.8f,3.6f);
                    box(spine,shell,-5.6f+n*.6f,.2f+2.4f*n,4.5f,11.2f-1.2f*n,2.1f,2.6f);
                }
            }else if(form==5){
                for(int n=0;n<3;n++){
                    box(spine,2,n*3.2f-4.6f,2,4,2.9f,7-n%2,2.4f);
                    box(spine,6,n*3.2f-4.1f,3,5.9f,1.9f,5-n%2,1);
                }
            }
            var plates=join(root,"back",spine,0,0,0,0,0,0);
            var extra=ModelPartBuilder.create();
            if(form==2)for(int d:new int[]{-1,1}){
                box(extra,3,d*6.27f-3.76f,-.8f,0,7.52f,2.66f,3.87f);
                box(extra,2,d*9.91f-1.25f,-.35f,-1,2.5f,5.74f,3);
                box(extra,4,d*9.91f-1.48f,1.02f,-1.22f,2.96f,1.26f,3.44f);
                box(extra,0,d*9.91f-1.5f,4.67f,-5,3,2,7);
                for(int n=0;n<3;n++)box(extra,n==1?1:4,d*9.91f-1.32f+n*.98f,5,-7.6f+(n%2==0?.69f:0),.75f,1.2f,3.43f);
            }
            join(plates,"fingers",extra,0,5,1.5f,0,0,0);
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
            fingers=back.getChild("fingers");
            arm=mesh.getChild("arm");
            shin=mesh.getChild("shin");
            fan=head.getChild("fan");
            side=head.getChild("side");
            frill=head.getChild("frill");
        }
    }
}
