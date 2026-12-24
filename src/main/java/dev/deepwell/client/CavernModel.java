package dev.deepwell.client;

import dev.deepwell.fauna.CarapaceEntity;
import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.SinglePartEntityModel;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.MathHelper;

/**
 * Articulated fauna. Each 64x32 panel of the original skin is a material:
 * coat, belly, feet, pigment, bone, pupil, iris, shell. Cuboids are in sixteenths.
 */
final class CavernModel<T extends MobEntity> extends SinglePartEntityModel<T> {
    private final ModelPart root, body, head;
    private final ModelPart[] legs, fins=new ModelPart[2];
    private final int shape;

    CavernModel(int shape) {
        this.shape=shape;
        ModelData data=new ModelData();
        ModelPartData base=data.getRoot();
        if (shape==0) herbivore(base);
        else if (shape==1) predator(base);
        else crustacean(base,shape==3);
        root=TexturedModelData.of(data,128,128).createModel();
        body=root.getChild("body");
        head=body.getChild("head");
        legs = new ModelPart[shape>=2?6:4];
        for (int i=0;i<legs.length;i++) legs[i]=root.getChild("leg"+i);
        for (int i=0;i<2;i++) fins[i]=(shape==0 ? head : body).getChild("fin"+i);
    }

    private static ModelPartBuilder box(int color,float x,float y,float z,int w,int h,int d) {
        return add(ModelPartBuilder.create(),color,x,y,z,w,h,d);
    }
    private static ModelPartBuilder add(ModelPartBuilder b,int color,float x,float y,float z,int w,int h,int d) {
        return b.uv(64*(color%2),32*(color/2)).cuboid(x,y,z,w,h,d);
    }
    private static ModelPartData child(ModelPartData p,String id,ModelPartBuilder b,float x,float y,float z) {
        return p.addChild(id,b,ModelTransform.pivot(x,y,z));
    }

    private static void herbivore(ModelPartData base) {
        var coat = box(0,-4,-4,-5,8,6,10);
        add(coat,1,-3,-.5f,-4.6f,6,3,9);
        var body = child(base,"body",coat,0,18,1);
        var mask=box(1,-4,-3,-4,8,6,6);
        add(mask,0,-4.05f,-3.8f,-3.95f,8,2,6);
        add(mask,2,-1,0,-5,2,1,2);
        for (int s : new int[]{-1,1}) {
            add(mask,5,2.5f*s-1,-1.6f,-4.12f,2,3,1);
            add(mask,4,2.5f*s-.5f,-1.5f,-4.22f,1,1,1);
            add(mask,3,3*s-1,1.2f,-4.11f,2,1,1);
        }
        var head=child(body,"head",mask,0,-2,-4);
        for (int i=0;i<2;i++) {
            int s=i*2-1;
            var ears=box(0,-1.5f,-6,-1,3,6,2);
            add(ears,3,-1,-5,-1.12f,2,4,1);
            add(ears,7,-1,-7,-.7f,2,2,1);
            head.addChild("fin"+i,ears,ModelTransform.of(2.6f*s,-2,0,.2f,0,.56f*s));
            for (int j=0;j<2;j++) {
                var paw=box(j==0?1:0,-1.5f,0,-1.5f,3,4,3);
                add(paw,2,-1.5f,3,-2.5f,3,1,4);
                child(base,"leg"+(i+2*j),paw,2.5f*s,20,j==0?-2:4);
            }
        }
        body.addChild("tail",box(4,-2,-4,0,4,5,4),ModelTransform.of(0,-1,4,-.42f,0,0));
    }
    private static void predator(ModelPartData base) {
        var hide=box(0,-6,-6,-7,12,10,14);
        add(hide,1,-5,1,-6,10,4,12);
        add(hide,7,-5,-7,-5,10,3,11);
        var body=child(base,"body",hide,0,13,0);
        var jaw=box(2,-4,-3,-5,8,6,7);
        add(jaw,1,-3,0,-7,6,3,4);
        add(jaw,3,-2,-1,-7.3f,4,1,1);
        for (int i=0;i<2;i++) {
            int s=i*2-1;
            add(jaw,6,2.5f*s-1,-2.4f,-5.1f,2,2,1);
            add(jaw,5,2.55f*s-.5f,-2.5f,-5.25f,1,2,1);
            add(jaw,4,2.5f*s-.5f,1,-7.12f,1,4,1);
            var quills=ModelPartBuilder.create();
            for (int j=0;j<4;j++) {
                int length=6+(j%2)*2;
                add(quills,4,-1,-length,j*3-5,2,length,2);
                add(quills,3,-.5f,-length-2,j*3-4.6f,1,3,1);
            }
            body.addChild("fin"+i,quills,ModelTransform.of(s*4,-4,0,-.48f,0,s*.56f));
            for (int j=0;j<2;j++) {
                var leg=box(0,-2,-1,-2,4,6,4);
                add(leg,2,-1.5f,4,-2.5f,3,4,4);
                add(leg,4,-1.5f,7,-3.5f,3,1,2);
                child(base,"leg"+(i+j*2),leg,4.7f*s,16,j==0?-5:5);
            }
        }
        child(body,"head",jaw,0,-.4f,-7);
        for (int j=0;j<4;j++) body.addChild("spike"+j,box(4,-1,-7,-1,2,8,2),ModelTransform.of(0,-5,-4+j*3,-.54f,0,0));
    }
    private static void crustacean(ModelPartData base,boolean emperor) {
        var shell=box(2,-8,-4,-7,16,8,14);
        add(shell,0,-7,-6,-6,14,4,12);
        add(shell,7,-6,-7,-5,12,3,10);
        add(shell,3,-4,-7.4f,-4,8,1,8);
        var body=child(base,"body",shell,0,15,0);
        var eyes=box(1,-4,-1,-2,8,4,3);
        add(eyes,5,-2,.4f,-2.1f,4,1,1);
        for(int i=0;i<2;i++) {
            int s=i*2-1;
            add(eyes,2,3*s-1,-3,-1,2,4,2);
            add(eyes,6,3*s-1.5f,-5,-2,3,3,3);
            add(eyes,5,3*s-.5f,-4.6f,-2.12f,1,2,1);
            var claw=box(2,-1.5f,-1,-5,3,3,6);
            add(claw,0,-3,-3,-10,6,6,6);
            add(claw,3,-3,-3.2f,-9,6,1,4);
            add(claw,4,-2,-2,-13,4,2,4);
            add(claw,4,-2,1,-12,4,2,3);
            body.addChild("fin"+i,claw,ModelTransform.of(6*s,0,-3,.1f,-.27f*s,0));
            for (int j=0;j<3;j++) {
                var leg=box(0,s==1?0:-7,-1,-1.5f,7,3,3);
                add(leg,2,s==1?5:-7,1,-1,2,6,2);
                add(leg,3,s==1?5:-7,5,-1.1f,2,2,2);
                base.addChild("leg"+(i+2*j),leg,ModelTransform.of(6*s,17,j*4-4,0,(1-j)*s*.6f,0));
            }
            if (emperor) for (int j=0;j<3;j++) {
                var horn=box(3,-1.5f,-5,-1.5f,3,7,3);
                add(horn,4,-1,-7,-1,2,3,2);
                body.addChild("horn"+i+j,horn,ModelTransform.of(s*5,-5,-4+j*4,-.13f-j*.17f,0,.35f*s));
            }
        }
        child(body,"head",eyes,0,0,-7);
        var lamp=box(2,-.5f,-4,-.5f,1,4,1);
        add(lamp,6,-2,-7,-2,4,4,4);
        add(lamp,4,-1,-7.2f,-2.1f,2,2,1);
        body.addChild("lamp",lamp,ModelTransform.of(0,-7,0,.37f,0,0));
    }

    @Override public ModelPart getPart() { return root; }
    @Override public void setAngles(T mob,float stride,float pace,float age,float yaw,float pitch) {
        boolean ready=mob instanceof CarapaceEntity c && c.charging();
        boolean dazed=mob instanceof CarapaceEntity c && c.exposed();
        head.yaw=MathHelper.clamp(yaw,-55,55)*.0174533f;
        head.pitch=MathHelper.clamp(pitch,-45,45)*.012f+(dazed?.56f:0);
        body.pivotY=(shape==0?18:shape==1?13:15)+MathHelper.sin(age*.13f)*.14f
                + (dazed ? 2 : ready ? -1 : 0) + MathHelper.cos(stride*1.4f)*pace*.44f;
        for(int i=0;i<legs.length;i++) {
            var leg=legs[i];
            leg.resetTransform();
            float factor=((i/2+i%2)&1)==1?-1:1;
            float gait=MathHelper.cos(stride*.78f)*pace*factor;
            if (shape>=2) {
                leg.yaw+=gait*.4f;
                leg.roll+=(i%2==0 ? 1:-1)*Math.max(0,gait)*.31f;
            } else leg.pitch=gait*.82f;
        }
        for(int i=0;i<2;i++) {
            var fin=fins[i];
            fin.resetTransform();
            float side=i==0?-1:1;
            if(shape==0) fin.roll+=side*MathHelper.sin(age*.11f+i)*.16f;
            else if(shape==1) fin.roll+=side*(ready?-.39f:dazed?.8f:.1f*MathHelper.cos(age*.13f));
            else {
                fin.pitch+=(ready?.92f:dazed?-.49f:.12f*MathHelper.cos(age*.14f+i))+.48f*handSwingProgress;
                fin.yaw+=side*.1f*MathHelper.sin(age*.09f);
            }
        }
    }
}
