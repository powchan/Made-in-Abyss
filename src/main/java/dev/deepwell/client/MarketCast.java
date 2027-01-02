package dev.deepwell.client;

import net.minecraft.client.model.*;
import static net.minecraft.util.math.MathHelper.cos;
import static net.minecraft.util.math.MathHelper.sin;

/** The lower-street inhabitants share a palette, not a skeleton. Unlike
 * equipment, the hat and token motifs on a predecessor cannot be picked up. */
final class MarketCast {
    private final ModelPart[] bodies=new ModelPart[4], looks=new ModelPart[4];
    private final ModelPart[][] limbs=new ModelPart[4][];
    private final ModelPart[] hats=new ModelPart[6], tokens=new ModelPart[5];

    MarketCast(ModelPart root,ModelPart head,ModelPart torso){
        for(int i=0;i<4;i++){
            var part=bodies[i]=root.getChild("patron"+i);
            looks[i]=part.getChild("look");
            limbs[i]=new ModelPart[i==2?8:i==1?5:6];
            for(int k=0;k<limbs[i].length;k++)limbs[i][k]=part.getChild("part"+k);
        }
        for(int i=0;i<hats.length;i++)hats[i]=head.getChild("hat"+i);
        for(int i=0;i<tokens.length;i++)tokens[i]=torso.getChild("token"+i);
    }
    private static ModelPartBuilder piece(){return ModelPartBuilder.create();}
    private static ModelPartBuilder box(ModelPartBuilder b,int pigment,float x,float y,float z,int w,int h,int depth){
        return b.uv((pigment%2)*64,(pigment/2)*32).cuboid(x-w*.5f,y-h*.5f,z-depth*.5f,w,h,depth);
    }
    private static ModelPartData joint(ModelPartData parent,String name,ModelPartBuilder b,float x,float y,float z){
        return parent.addChild(name,b,ModelTransform.pivot(x,y,z));
    }
    private static void eye(ModelPartBuilder face,float x,float y,float z){
        box(face,5,x,y,z,3,4,1);box(face,6,x,y+.4f,z-.17f,2,3,1);box(face,4,x-.57f,y-1,z-.34f,1,1,1);
    }
    static void sculpt(ModelPartData root,ModelPartData head,ModelPartData torso){
        // Short rolling body, a wheel on each side, a long pointer and a
        // lantern on its neck. The wheels turn with distance, not elapsed time.
        var frame=piece();
        box(frame,7,0,0,0,12,7,11);box(frame,3,0,-2,0,14,2,12);
        box(frame,2,0,0,5,8,8,4);box(frame,1,0,0,7,6,6,2);
        box(frame,4,0,-5,0,5,4,6);
        var guide=joint(root,"patron0",frame,0,17,0);
        var face=piece();
        box(face,0,0,0,0,8,6,7);box(face,2,0,-3,0,12,2,9);
        box(face,3,0,-4,1,8,2,6);
        eye(face,0,0,-3.5f);
        box(face,7,2,-6,1,1,5,1);box(face,6,4,-8,1,4,2,1);
        joint(guide,"look",face,0,-9,-1);
        for(int i=0;i<2;i++){
            int k=i*2-1;
            var wheel=piece();
            for(int a=-2;a<=2;a++){
                int span=12-2*(a*a/2);
                box(wheel,2,0,2*a,0,3,2,span);
                box(wheel,1,k*1.3f,2*a,0,1,2,span-2);
            }
            box(wheel,7,k*2,0,0,1,10,2);box(wheel,7,k*2,0,0,1,2,10);box(wheel,6,k*2.4f,0,0,2,3,3);
            joint(guide,"part"+i,wheel,k*6.5f,1,0);
            var arm=piece();
            box(arm,0,0,0,-2,2,2,6);box(arm,1,0,.5f,-5,3,3,3);
            if(i==1){box(arm,7,0,-2,-6,1,8,1);box(arm,6,0,-6,-6,3,3,3);}
            else box(arm,3,0,0,-8,1,1,7);
            joint(guide,"part"+(i+2),arm,k*4,-3,-4);
            var ribbon=piece();
            box(ribbon,3,0,2,1,2,5,1);box(ribbon,1,0,5,1,3,2,2);
            joint(guide,"part"+(i+4),ribbon,k*3,-1,6);
        }

        // Round walking crock. Four stubby feet and a ladle on its own pivot.
        frame=piece();
        for(int i=-3;i<=3;i++){
            int width=16-i*i/2;
            box(frame,i==3?2:i==-3?3:7,0,1.5f*i,0,width,2,width-1);
        }
        box(frame,1,0,-5,0,17,2,16);box(frame,3,0,-6,0,14,1,13);
        for(int k=0;k<6;k++)box(frame,k%2==0?4:6,k*2-5,-6.7f,k%2==0?-2:2,2,1,2);
        box(frame,2,0,0,-7,12,4,2);box(frame,3,0,0,-8,4,2,2);
        var pot=joint(root,"patron1",frame,0,15,0);
        face=piece();
        box(face,1,0,0,0,10,6,7);
        box(face,3,0,-3,0,12,2,9);
        for(int side:new int[]{-1,1}){
            eye(face,side*3,0,-3.7f);box(face,7,side*5,-2,0,3,3,3);
        }
        box(face,2,0,1.5f,-4,3,1,2);
        joint(pot,"look",face,0,-7,4);
        for(int k=0;k<4;k++){
            var toe=piece();box(toe,2,0,2,0,4,5,4);box(toe,0,0,4,-1,5,2,5);
            joint(pot,"part"+k,toe,k%2==0?-4:4,4,k<2?-3:3);
        }
        var ladle=piece();box(ladle,2,0,-5,0,1,12,2);box(ladle,1,0,0,0,4,2,4);
        box(ladle,3,0,-10,0,2,2,3);joint(pot,"part4",ladle,4,-7,-2);

        // A long, spindle-shaped weaver. The six fingers work in opposite
        // pairs, passing a skein of thread between two raised combs.
        frame=piece();
        box(frame,2,0,0,0,5,14,5);
        box(frame,1,0,-5,0,9,3,5);box(frame,1,0,4,0,10,3,6);
        for(int n=0;n<4;n++)box(frame,n<2?7:3,0,n*2-3,1,7+n%2,1,6);
        box(frame,3,0,6,1,12,2,8);
        var weaver=joint(root,"patron2",frame,0,11,0);
        face=piece();box(face,0,0,0,0,7,5,6);box(face,2,0,-2,-1,10,2,7);
        eye(face,-2,0,-3);eye(face,2,0,-3);box(face,1,0,1,-3,1,5,2);
        for(int n=-2;n<=2;n++)box(face,1,2*n,-4,0,1,4-(n&1),1);
        joint(weaver,"look",face,0,-8,0);
        for(int n=0;n<6;n++){
            int side=(n&1)*2-1;
            var arm=piece();
            box(arm,2,side*3,0,0,7,2,2);
            box(arm,1,side*6,0,-3,2,2,8);
            for(int k=0;k<3;k++)box(arm,0,side*(5+k),0,-8,1,1,4);
            if(n==3)box(arm,3,side*6,0,-9,2,3,3);
            joint(weaver,"part"+n,arm,side*2,3*(n/2)-4,0);
        }
        for(int i=6;i<8;i++){
            var toe=piece();box(toe,0,0,3,0,2,6,2);box(toe,2,0,6,-1,3,2,5);
            joint(weaver,"part"+i,toe,i==6?-3:3,6,0);
        }

        // Low paper snail with a spiral of labelled drawers. The back
        // carries a reading lamp, the foot ripples even at a slow crawl.
        frame=piece();box(frame,1,0,1,0,10,6,15);
        box(frame,7,0,-4,1.95f,11,11,11);box(frame,2,0,-5,2,13,8,8);
        for(int k=-2;k<=2;k++){
            int n=2*k;
            box(frame,k%2==0?3:1,0,-5+n,2,14,1,10-Math.abs(n));
        }
        for(int k:new int[]{-1,1}){
            box(frame,0,k*7,-6,2,1,5,6);box(frame,2,k*7.3f,-6,1,1,3,4);
            box(frame,3,k*7.6f,-6,1,1,2,2);
        }
        box(frame,2,2,-12,3,1,7,1);box(frame,6,2,-15,3,4,4,4);box(frame,7,2,-17,3,5,1,5);
        var reader=joint(root,"patron3",frame,0,18,0);
        face=piece();box(face,0,0,0,0,9,6,6);
        for(int k:new int[]{-1,1}){
            box(face,1,k*3,-3,0,2,7,2);
            box(face,7,k*3,-6,0,5,6,3);eye(face,k*3,-6,-2);
        }
        box(face,2,0,1,-3,4,1,1);joint(reader,"look",face,0,-1,-8);
        for(int n=0;n<6;n++){
            var foot=piece();box(foot,0,0,1,0,12,3,4);
            box(foot,n%2==0?4:2,0,2,0,13,2,3);
            joint(reader,"part"+n,foot,0,3,n*3-7);
        }
        int[] dyes={2,0,3,6,5,7};
        for(int i=0;i<6;i++){
            var cap=piece();
            int dye=dyes[i];
            box(cap,dye,0,-5,0,11,3,10);
            box(cap,dye,0,-7,0,8,2,7);
            box(cap,dye,0,-4,-5,13,1,5);
            box(cap,5,0,-5,-5,10,1,1);box(cap,3,0,-5,-5.7f,3,2,1);
            if(i==2||i==5)for(int k=-1;k<=1;k++)box(cap,dye,k*3,-8,-3,1,3,1);
            joint(head,"hat"+i,cap,0,0,0);
        }
        for(int i=0;i<5;i++){
            var mark=piece();
            box(mark,2,0,0,0,1,4,1);
            if(i==0){
                box(mark,4,0,2,0,3,3,2);box(mark,1,0,4,0,2,2,2);
                box(mark,5,0,1.6f,-1,1,1,1);
            }else{
                box(mark,5,0,2,0,4,4,2);
                box(mark,i==1?1:i==2?3:i==3?6:7,0,2,-.8f,3,3,1);
                box(mark,4,0,2,-1.3f,1,i==1?3:1,1);
            }
            joint(torso,"token"+i,mark,3,-2,-6.6f);
        }
    }

    boolean pose(int style,boolean bound,float yaw,float pitch,float age,float stride,float step){
        int id=(style&15)-9;
        for(int i=0;i<bodies.length;i++)bodies[i].visible=i==id;
        for(int i=0;i<hats.length;i++)hats[i].visible=((style>>>4)&7)==i+1;
        for(int i=0;i<tokens.length;i++)tokens[i].visible=((style>>>7)&7)==i+1;
        if(id<0||id>=bodies.length)return false;
        var main=bodies[id];main.resetTransform();
        var face=looks[id];face.resetTransform();face.yaw=yaw*.7f;face.pitch+=pitch*.53f;
        float wave=sin(age*.12f);
        main.roll=(.02f+step*.035f)*wave;
        main.pivotY+=wave*.11f;
        for(int i=0;i<limbs[id].length;i++){
            var part=limbs[id][i];part.resetTransform();
            int side=(i%2)*2-1;
            float walk=cos(stride*.7f)*step*side;
            if(id==0){
                if(i<2)part.pitch=stride*.63f;
                else if(i<4){part.pitch=-.1f+sin(age*.08f+i)*.16f;part.yaw=side*.21f+wave*.17f;}
                else part.pitch=step*.53f+.17f*wave;
            }else if(id==1){
                if(i<4)part.pitch=walk*(i<2?.7f:-.7f);
                else{part.roll=.35f+.18f*wave;part.pitch=.17f*cos(age*.12f);}
            }else if(id==2){
                part.visible=i!=3||!bound;
                if(i<6){
                    part.roll=side*((i/2-1)*.28f+sin(age*.19f+i*1.3f)*.17f);
                    part.yaw=-side*(.22f+.18f*cos(age*.16f+i));
                }else part.pitch=walk*.66f;
            }else{
                part.pivotY+=sin(age*.13f+stride*.61f+i)*(.19f+step*.52f);
                part.pivotZ+=cos(age*.13f+stride*.61f+i)*(.11f+step*.44f);
            }
        }
        return true;
    }
}
