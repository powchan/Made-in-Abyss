package dev.deepwell.client;

import dev.deepwell.Deepwell;
import dev.deepwell.depth.Band;
import dev.deepwell.wild.*;
import dev.deepwell.world.Stratum;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.SinglePartEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import java.util.*;

/** 35 silhouettes. All limbs rotate about explicit joints in sixteenths of a block.
 * The 128 x 128 material atlas has eight panels, 64 x 32 each. */
public final class WildModel<T extends PathAwareEntity> extends SinglePartEntityModel<T> {
    private final Species s;
    private final String rig;
    private final ModelPart root,torso,head;
    private final List<ModelPart> legs=new ArrayList<>(),fins=new ArrayList<>(),tail=new ArrayList<>(),extras=new ArrayList<>();
    private final boolean arthropod;
    public static void register() {
        for(Stratum layer:Stratum.values())for(int i=0;i<9;i++){
            var s=Species.get(Band.of(layer),i);
            renderer(s.type,s);
        }
        for(int i=0;i<Species.SITE_COUNT;i++){
            var s=Species.site(i);
            renderer(s.type,s);
        }
    }
    private static <M extends PathAwareEntity> void renderer(EntityType<M> type,Species s) {
        var texture=Deepwell.id("textures/entity/"+s.data.id()+".png");
        float scale=s.data.scale();
        EntityRendererRegistry.register(type,ctx->new MobEntityRenderer<M,WildModel<M>>(ctx,new WildModel<>(s),s.data.width()*.43f) {
            @Override public Identifier getTexture(M e){return texture;}
            @Override protected void scale(M e,MatrixStack stack,float delta){stack.scale(scale,scale,scale);}
        });
    }
    public WildModel(Species species) {
        s=species;rig=s.data.rig();
        ModelData data=new ModelData();
        Sculptor a=new Sculptor(data.getRoot());
        arthropod=one("beetle","spider","mantis","crab","centipede","scorpion");
        if(s.trader)a.market();
        else if(one("orbpiercer"))a.quills();
        else if(one("carrion"))a.scavenger();
        else if(one("lurefin"))a.lurefin();
        else if(arthropod)a.insect();
        else if(one("bird","owl","bat","moth","bee","heron"))a.flight();
        else if(one("eel","whale","fish","ray","shark"))a.ocean();
        else if(one("jelly","bud"))a.tendrils();
        else if(one("golem","ape"))a.upright();
        else if(one("snake","slug","snail"))a.crawler();
        else a.walker();
        if(s.boss)a.crown();
        root=TexturedModelData.of(data,128,128).createModel();
        torso=root.getChild("frame");head=torso.getChild("face");
        for(int i=0;i<a.feet;i++)legs.add(root.getChild("foot"+i));
        for(int i=0;i<a.wings;i++)fins.add(torso.getChild("wing"+i));
        for(int i=0;i<a.ornaments;i++)extras.add(head.getChild("ornament"+i));
        ModelPart part=torso;
        for(int i=0;i<a.links;i++){part=part.getChild("link"+i);tail.add(part);}
    }
    private boolean one(String... names){for(String n:names)if(rig.equals(n))return true;return false;}
    private static ModelPartBuilder shape(){return ModelPartBuilder.create();}
    private static ModelPartBuilder cub(ModelPartBuilder b,int p,float cx,float cy,float cz,int x,int y,int z){
        return b.uv((p%2)*64,(p/2)*32).cuboid(cx-x*.5f,cy-y*.5f,cz-z*.5f,x,y,z);
    }
    private static ModelPartBuilder box(int p,int w,int h,int d){return cub(shape(),p,0,0,0,w,h,d);}
    private static ModelPartData node(ModelPartData data,String name,ModelPartBuilder m,float x,float y,float z,float pitch,float yaw,float roll){
        return data.addChild(name,m,ModelTransform.of(x,y,z,pitch,yaw,roll));
    }
    private final class Sculptor {
        ModelPartData base,body,face,tip;
        int feet,wings,ornaments,links;
        Sculptor(ModelPartData base){this.base=base;}
        void frame(ModelPartBuilder m,float y,float z) {tip=body=node(base,"frame",m,0,y,z,0,0,0);}
        void face(ModelPartBuilder m,float y,float z) {face=node(body,"face",m,0,y,z,0,0,0);}
        void foot(ModelPartBuilder m,float x,float y,float z,float pitch,float yaw,float roll) {
            node(base,"foot"+feet++,m,x,y,z,pitch,yaw,roll);
        }
        void wing(ModelPartBuilder m,float x,float y,float z,float pitch,float yaw,float roll) {
            node(body,"wing"+wings++,m,x,y,z,pitch,yaw,roll);
        }
        void ear(ModelPartBuilder m,float x,float y,float z,float pitch,float yaw,float roll){
            node(face,"ornament"+ornaments++,m,x,y,z,pitch,yaw,roll);
        }
        void link(ModelPartBuilder m,float y,float z,float pitch){
            tip=node(tip,"link"+links++,m,0,y,z,pitch,0,0);
        }
        void eyes(ModelPartBuilder m,float dx,float y,float z,int size){
            for(int side:new int[]{-1,1}){
                cub(m,5,dx*side,y,z,size,size+1,1);
                cub(m,6,dx*side,y+.36f,z-.08f,Math.max(1,size-1),size,1);
                cub(m,4,dx*side-.34f,y-size*.34f,z-.16f,1,1,1);
            }
        }
        /** A low, broad broth seller and a taller, three-fingered loom tender. */
        void market(){
            boolean cook=one("cook");
            var m=box(0,cook?13:9,cook?11:12,cook?10:7);
            int waist=cook?4:5;
            cub(m,7,0,waist,0,cook?14:10,3,cook?11:8);
            cub(m,1,0,1,cook?-5:-4,cook?10:7,9,1);
            cub(m,3,0,-3.5f,0,cook?14:12,2,cook?11:8);
            if(cook){
                // Wide carved bowl, hot orange broth and an offset wooden spoon.
                cub(m,2,0,3,-8,8,3,6);
                cub(m,3,0,1,-8,10,2,7);
                cub(m,4,0,.12f,-8,8,1,5);
                cub(m,2,3,-1,-7,1,5,1);
                cub(m,6,-1,-.5f,-7,2,1,1);
            }else{
                for(int side:new int[]{-1,1}){
                    for(int h:new int[]{-5,3})cub(m,2,side*3,h,5,5,2,5);
                    cub(m,side<0?3:4,side*3,-1,5,4,7,4);
                    cub(m,1,side*3,-7,5,2,3,2);
                    cub(m,3,side*3,4,-4.4f,1,6,1);
                }
            }
            float torsoY=cook?14:13;
            frame(m,torsoY,0);
            var f=box(0,cook?10:8,7,7);
            cub(f,1,0,1.7f,-3,7,3,3);
            cub(f,2,0,1.3f,-4.5f,3,1,1);
            cub(f,7,0,-3,0,cook?12:10,2,8);
            if(cook){
                cub(f,1,0,-4.4f,0,9,2,7);
                cub(f,3,1,-5.6f,0,6,1,5);
            }else{
                cub(f,4,0,-4,-2,1,3,2);
                cub(f,6,0,-1.7f,-3.8f,1,2,1);
            }
            eyes(f,cook?3.2f:2.35f,-.5f,-3.65f,2);
            face(f,-7,-1);
            for(int u:new int[]{-1,1}){
                var pin=cub(shape(),0,0,0,0,2,4,3);
                if(cook)cub(pin,3,u,2,0,2,3,2);
                else{
                    cub(pin,2,0,-3,0,1,4,1);
                    cub(pin,4,0,-5,0,2,2,2);
                    cub(pin,3,u,-1,0,1,4,1);
                }
                ear(pin,u*(cook?5:4),-1,0,0,0,u*(cook?-.7f:.67f));
                var arm=cub(shape(),7,0,1,0,3,6,4);
                cub(arm,0,0,4,-2,3,3,6);
                cub(arm,1,-u,4,-5,3,2,2);
                if(!cook)for(int t=-1;t<=1;t++)cub(arm,4,t,4,-6,1,1,3-Math.abs(t));
                wing(arm,u*(cook?7:5),-2,-1,.05f,0,u*.13f);
                var paw=cub(shape(),0,0,2,0,3,4,4);
                cub(paw,2,0,3,-1,4,2,6);
                foot(paw,u*3,20,0,0,-u*.13f,0);
            }
        }
        void scavenger(){
            var m=box(0,8,9,12);
            cub(m,7,0,-3,1,9,5,11);cub(m,1,0,2,-4,7,6,7);
            cub(m,3,0,4,-4,5,3,6);
            frame(m,14,0);
            var f=box(1,8,7,7);
            cub(f,2,0,0,-4,6,3,5);
            cub(f,4,0,-.5f,-7,4,2,6);
            cub(f,2,0,1,-9.5f,3,3,2);
            cub(f,3,0,3,-3,4,5,4);
            eyes(f,3.05f,-1.3f,-3.6f,2);
            face(f,-5,-4);
            for(int u:new int[]{-1,1}){
                ear(cub(shape(),7,0,-1,3,2,3,9),u*2.8f,-2,.5f,.5f,u*.21f,0);
                var wing=cub(shape(),7,u*4,0,1,9,3,9);
                cub(wing,0,u*11,0,2,7,2,9);
                for(int n=0;n<5;n++){
                    int reach=13-n*2;
                    cub(wing,n%2==0?0:2,u*(7+n*2),.25f,4+n,reach,1,2);
                    cub(wing,n%2==0?3:1,u*(7+n*2+reach/2),.25f,4+n,3,1,2);
                }
                wing(wing,u*3,-3,-2,-.05f,-u*.18f,-u*.16f);
                var leg=cub(shape(),2,0,2,0,2,5,2);
                for(int toe=-1;toe<=1;toe++)cub(leg,4,toe,4,-1,1,1,3);
                foot(leg,2*u,19,2,0,0,0);
            }
            link(cub(shape(),7,0,0,4,7,2,10),0,5,-.16f);
            link(cub(shape(),3,0,0,2,5,1,6),0,8,-.08f);
        }
        void quills(){
            var m=box(0,12,10,15);
            cub(m,1,0,4,0,11,4,13);cub(m,7,0,-3,0,14,7,13);
            frame(m,13,1);
            var f=box(0,9,8,7);
            cub(f,1,0,2,-4,7,4,5);
            cub(f,2,0,1,-6.7f,5,2,2);
            eyes(f,2.9f,-.9f,-3.7f,2);
            face(f,0,-8);
            for(int side:new int[]{-1,1}){
                ear(cub(shape(),4,0,2,0,1,5,1),side*2.7f,1,-5,-.16f,0,-side*.16f);
                for(int end:new int[]{-1,1}){
                    var leg=cub(shape(),0,0,2,0,4,6,5);
                    cub(leg,2,0,5,-1,4,3,6);
                    foot(leg,side*4,17.5f,1+end*5,0,0,0);
                }
            }
            for(int row=0;row<4;row++)for(int side:new int[]{-1,1}){
                var fan=shape();
                for(int n=0;n<3;n++){
                    int len=8+2*n-row;
                    cub(fan,3,0,-1,n*2,2,4,2);
                    cub(fan,4,0,-len*.5f,n*2,1,len,1);
                    cub(fan,6,0,-len,n*2,1,2,1);
                }
                wing(fan,side*(1+row*1.6f),-5+row*.8f,-5+row*2,-.46f,0,side*(.12f+row*.34f));
            }
            link(cub(shape(),2,0,0,3,4,4,7),0,6,-.42f);
            link(cub(shape(),4,0,0,3,2,2,7),0,5,-.42f);
        }
        void lurefin(){
            var m=box(0,8,8,13);
            cub(m,1,0,3.5f,0,7,2,11);cub(m,7,0,-5,0,2,4,7);
            frame(m,18,0);
            var f=box(0,10,7,6);
            cub(f,2,0,1,-3,9,4,4);
            cub(f,1,0,3,-4,9,1,4);
            for(int t=-3;t<=3;t+=2)cub(f,4,t,.4f,-5,1,2,1);
            eyes(f,3.55f,-1.4f,-3.1f,2);
            face(f,0,-5);
            var lure=cub(shape(),7,0,-2,0,1,5,1);
            cub(lure,7,0,-4,-2,1,1,5);cub(lure,6,0,-3.8f,-5,3,3,3);
            ear(lure,0,-2,0,0,0,0);
            for(int side:new int[]{-1,1}){
                var fin=cub(shape(),3,3*side,0,2,7,1,5);
                cub(fin,6,6*side,0,3,1,1,4);
                wing(fin,3*side,0,-2,-.4f,-side*.28f,.2f*side);
            }
            link(cub(shape(),0,0,0,3,5,6,7),0,5,0);
            link(cub(shape(),7,0,0,3,2,8,7),0,5,0);
        }
        void crown(){
            if(s.band.index()==6) {
                // A broken celestial ring circles the mantle, with five independent streamers.
                for(int n=0;n<14;n++){
                    float a=(float)(n*Math.PI/7);
                    if(n==3||n==10)continue;
                    var shard=box(n%3==0?6:3,4,1,2);
                    wing(shard,MathHelper.sin(a)*9,-5+1.4f*MathHelper.cos(a),MathHelper.cos(a)*9,0,a,0);
                }
                for(int n=-2;n<=2;n++)ear(cub(shape(),6,0,0,0,1,1,2),2*n,-2.8f,-2.41f,0,0,0);
                return;
            }
            if(s.band.index()==4){
                for(int n=-2;n<=2;n++){
                    ear(cub(shape(),4,0,2,0,1,3,1),n*2.2f,3.6f,-4.1f,.05f,0,n*.04f);
                    wing(cub(shape(),6,0,-2,0,2,5-Math.abs(n),2),0,-6,n*3,.55f,0,0);
                }
                return;
            }
            if(s.band.index()==3) {
                for(int n=0;n<8;n++){
                    float a=(float)(n*Math.PI/4);
                    var sepal=cub(shape(),3,0,-2,5,4,1,9);
                    cub(sepal,6,0,-3,10,2,2,2);
                    wing(sepal,MathHelper.sin(a)*3,-3,MathHelper.cos(a)*3,-.4f,a,0);
                }
                return;
            }
            if(s.band.index()==2) {
                for(int u:new int[]{-1,1}) {
                    var sail=cub(shape(),0,5*u,0,2,10,1,13);
                    cub(sail,3,11*u,0,4,6,1,7);cub(sail,6,15*u,0,7,5,1,3);
                    wing(sail,u*8,-.3f,2,-.26f,-u*.26f,-u*.31f);
                    var tooth=cub(shape(),3,0,0,-3,1,2,7);
                    ear(tooth,u*5,0,-1.8f,.05f,-.22f*u,0);
                }
                return;
            }
            if(s.band.index()==1){
                for(int u:new int[]{-1,1})for(int n=0;n<3;n++) {
                    var feather=cub(shape(),n==1?3:7,u*5,0,2,11,1,3);
                    cub(feather,6,u*10,0,2,2,2,2);
                    wing(feather,u*5,1,3,.16f+.27f*n,-u*(.48f+.36f*n),.34f*u);
                }
            }
            if(s.band.index()==5){
                for(int u:new int[]{-1,1}) {
                    var scale=cub(shape(),3,u*3,0,0,10,1,2);
                    cub(scale,4,6*u,3,0,1,6,1);
                    cub(scale,6,6*u,6,0,5,1,5);
                    wing(scale,u*7,-6,0,0,0,0);
                }
            }
            if(s.band.index()==0)for(int u:new int[]{-1,1}) {
                var bell=cub(shape(),3,0,2,0,1,4,1);cub(bell,3,0,4,0,3,2,3);cub(bell,6,0,5.5f,0,1,1,1);
                ear(bell,u*6,-4,-.5f,.14f,0,.16f*u);
            }
            for(int side:new int[]{-1,1}){
                var horn=cub(shape(),3,0,-2,0,3,6,3);
                cub(horn,4,0,-5,0,2,3,2);cub(horn,6,0,-7,0,1,2,1);
                ear(horn,side*4.1f,-3,1,.36f,0,side*.57f);
            }
            var brow=box(3,8,1,2);
            cub(brow,6,0,-.5f,-1,3,3,1);
            ear(brow,0,-3.5f,-3.4f,0,0,0);
        }
        void walker(){
            boolean compact=one("hare","mouse","frog"),high=one("stag","ox","ram"),low=one("gecko","badger","otter","turtle","seal","armadillo");
            int h=high?9:low?6:compact?7:8, w=one("ox","boar","turtle","seal")?12:compact?8:9;
            int d=one("otter","gecko","drake","seal")?15:compact?9:13;
            int shin=one("stag")?12:high?8:one("boar","drake")?6:compact?4:low?3:6;
            float y=24-shin-h*.5f;
            var m=box(0,w,h,d);
            cub(m,1,0,h/2f-.6f,0,w-2,2,d-2);
            if(one("turtle","armadillo")) {
                cub(m,7,0,-2,0,w+2,6,d+1);cub(m,3,0,-5,0,w-2,2,d-3);
                if(one("armadillo"))for(int n=-1;n<=1;n++)cub(m,2,0,-2.4f,n*4,w+3,6,1);
            }
            if(one("boar")){cub(m,7,0,-4,-2,w-1,3,8);cub(m,3,0,-6,-3,3,2,6);}
            if(one("hound")){cub(m,7,0,-2,-4,10,9,4);cub(m,3,0,-2,-5,11,9,1);}
            if(one("cat"))for(int n=-1;n<=1;n++)cub(m,2,0,-2,n*3,w+1,5,1);
            if(one("stag")) {cub(m,0,0,-5,-5,6,10,5);cub(m,1,0,-6,-7,4,7,2);}
            if(one("drake"))for(int n=-2;n<=2;n++)cub(m,4,0,-6,n*3,2,4,2);
            frame(m,y,1);
            int fw=one("frog","badger","seal")?10:one("ox","boar","ram")?9:7,fh=one("gecko","frog")?4:6;
            var f=box(0,fw,fh,6);
            boolean longNose=one("fox","hound","boar","stag","drake");
            cub(f,1,0,1,-3,fw-2,3,longNose?7:3);
            if(!one("frog","turtle","gecko","drake"))cub(f,2,0,.3f,longNose?-6.5f:-4.6f,3,1,1);
            if(one("frog","gecko"))for(int u:new int[]{-1,1})cub(f,3,u*3,-1.6f,0,3,3,4);
            eyes(f,fw*.33f,one("frog")?-2.05f:-.95f,-3.1f,2);
            if(one("boar","cat","drake"))for(int u:new int[]{-1,1})cub(f,4,u*2.45f,one("boar")?0:2.3f,-4.5f,1,4,1);
            if(one("badger"))cub(f,1,0,-1.35f,-.2f,2,4,6);
            face(f,one("stag")?-9:low?.13f:-2,-d*.46f-1.1f);
            for(int u:new int[]{-1,1}){
                if(one("stag","ram","ox")){
                    var antler=cub(shape(),4,0,-2,0,2,6,2);
                    if(one("stag")){
                        cub(antler,4,-u,-6,0,4,2,2);cub(antler,4,-2*u,-8,0,1,4,1);cub(antler,3,u,-6,-1,1,3,1);
                    }else if(one("ram")){
                        cub(antler,3,u,-4,-1,2,3,4);cub(antler,4,u,-2,-3,2,4,2);cub(antler,3,u,.5f,-2,2,1,3);
                    }
                    ear(antler,u*(fw/2f-.4f),-1,1,.18f,0,u*(one("ox")?1.1f:.54f));
                }else if(!one("frog","gecko","seal","turtle","armadillo")){
                    int len=one("hare")?8:one("fox","drake")?5:3;
                    var pinna=cub(shape(),one("mouse")?3:0,0,-len*.5f,0,one("mouse")?4:3,len,2);
                    cub(pinna,one("drake")?4:3,0,-len*.5f,-.78f,1,len-1,1);
                    ear(pinna,u*2.4f,-1.9f,1,.15f,0,u*(one("hound")?1.95f:.36f));
                }
                if(one("drake")){
                    var fin=cub(shape(),2,4*u,-1,1,9,1,9);cub(fin,7,6*u,-.65f,2,6,1,10);
                    cub(fin,4,5*u,-1.5f,-3,11,1,1);
                    wing(fin,3*u,-2.7f,0,.28f,-u*.4f,-u*.7f);
                }
            }
            for(int end:new int[]{-1,1})for(int u:new int[]{-1,1}) {
                int sw=low||high?3:compact&&end==1?4:2;
                var paw=cub(shape(),0,0,shin*.5f-.5f,0,sw,shin+1,sw);
                cub(paw,2,0,shin-1,-.6f,sw,2,sw+1);
                if(compact&&end>0)cub(paw,0,0,.3f,0,4,5,5);
                foot(paw,u*(w*.5f-(low?.35f:1.2f)),24-shin,1+end*d*.3f,0,0,low?-.4f*u:0);
            }
            if(!one("turtle","frog")){
                int segments=one("mouse","gecko","drake","cat")?4:one("fox","otter")?3:1;
                for(int n=0;n<segments;n++){
                    int size=one("fox")?5:one("mouse")?1:one("gecko","drake")?4-n:one("cat")?2:3;
                    var tail=cub(shape(),n==segments-1?1:0,0,0,1.7f,size,size,4);
                    link(tail,n==0?-1:0,n==0?d*.5f:3.5f,n==0?(one("hare","fox")?.6f:-.15f):.05f);
                }
            }
        }

        void flight(){
            boolean bug=one("bee","moth"),owl=one("owl"),bat=one("bat"),wader=one("heron");
            int w=bug?5:owl?10:7,d=bug?9:owl?8:10,h=owl?12:bug?5:7;
            var m=box(0,w,h,d);
            cub(m,1,0,h*.2f,-d*.36f,w-1,h-2,4);
            if(wader)cub(m,1,0,-5,-4,3,10,3);
            if(one("bee"))for(int z:new int[]{-1,3})cub(m,2,0,0,z,6,6,2);
            if(owl)for(int v=-1;v<=1;v++)cub(m,7,0,v*2,-d*.5f,3+v,1,2);
            frame(m,wader?10:owl?13.5f:17,0);
            int fw=owl?10:6,fh=owl?8:5;
            var f=box(0,fw,fh,5);
            for(int u:new int[]{-1,1}){
                if(owl)cub(f,1,u*2.45f,0,-2,5,6,2);
                else if(bug)cub(f,7,u*2.15f,0,-1,3,4,3);
            }
            eyes(f,owl?2.5f:1.83f,-.22f,owl?-3.1f:-2.58f,owl?3:2);
            if(!bug&&!bat) {
                int len=wader?9:one("bird")?5:3;
                cub(f,3,0,1.5f,-2-len*.5f,wader?2:3,2,len);
                if(!wader)cub(f,4,0,2.3f,-len-1.55f,1,2,1);
            }
            face(f,wader?-10:owl?-6:bug?-.5f:-2.1f,wader?-5:owl?-1:-4);
            for(int u:new int[]{-1,1}) {
                if(owl||bat||bug){
                    int n=bat?6:4;
                    var ear=cub(shape(),bug?2:0,0,-n*.5f,0,bug?1:3,n,1);
                    if(bug)cub(ear,6,0,-n,0,2,2,2);
                    ear(ear,2*u,owl?-2.8f:-1.9f,.3f,-.08f,0,.47f*u);
                }
                int length=one("bee")?7:owl?10:12;
                var fan=cub(shape(),bug?1:0,u*length/2f,0,0,length,bug||bat?1:2,bug?5:7);
                if(one("moth")){
                    cub(fan,7,u*7,.15f,-3,9,1,7);cub(fan,0,u*6,0,4,7,1,5);cub(fan,3,u*8,-.13f,-3,4,1,4);
                    cub(fan,6,u*8,-.3f,-3,2,1,2);
                }else if(!bug){
                    cub(fan,2,u*(length-1),0,0,6,1,5);
                    for(int k=0;k<4;k++)cub(fan,bat?7:k%2==0?0:1,u*(3+k*2.7f),.3f,4,2,1,8-k);
                    cub(fan,3,u*(length-2),-.17f,-3,length-3,2,1);
                }
                wing(fan,u*(w*.4f),-1.2f,0,0,-u*.19f,0);
                if(!bug) {
                    int len=wader?11:3;
                    var paw=cub(shape(),3,0,len*.5f,0,1,len,1);cub(paw,4,0,len,-.8f,2,1,3);
                    foot(paw,u*2,24-len,1,0,0,0);
                }
            }
            if(!bug&&!owl){
                var plume=box(2,5,1,6);cub(plume,3,0,0,3,3,1,3);link(plume,0,6,.24f);
            }
        }
        void insect(){
            boolean cent=one("centipede"),mantis=one("mantis"),crab=one("crab"),beetle=one("beetle"),spider=one("spider");
            int w=crab?12:cent?7:mantis?5:9,h=mantis?10:cent?4:6,d=cent?7:crab?8:11;
            int y=mantis?13:cent?19:17;
            var m=box(2,w,h,d);
            cub(m,0,0,-h*.38f,1,w+1,4,d);
            if(beetle||spider){
                for(int u:new int[]{-1,1})cub(m,7,2.4f*u,-h*.57f,2,4,4,9);
                if(beetle)cub(m,3,0,-h*.61f,3,1,4,8);
            }
            frame(m,y,1);
            var f=box(0,mantis?7:6,4,5);
            eyes(f,mantis?3:1.8f,-.55f,-2.7f,2);
            if(spider)for(int u:new int[]{-1,1})cub(f,6,u*3,-1.6f,-2.4f,1,1,1);
            for(int u:new int[]{-1,1})cub(f,4,u*1.5f,1.2f,-3.6f,1,3,2);
            if(beetle){cub(f,2,0,-1,-4,2,2,5);cub(f,4,0,-3,-6,1,4,1);}
            face(f,mantis?-5:0,-d*.42f);
            for(int u:new int[]{-1,1}) {
                if(!spider&&!beetle)ear(cub(shape(),3,0,-2,0,1,4,1),u*2.3f,-1,-1,.4f,0,u*.59f);
                if(mantis||crab||one("scorpion")){
                    var arm=cub(shape(),0,0,0,-3,2,2,6);
                    if(mantis){cub(arm,3,0,-3,-6,2,8,2);cub(arm,4,0,-5,-8,1,5,2);}
                    else {cub(arm,7,0,0,-7,5,4,5);for(int j:new int[]{-1,1})cub(arm,4,0,j*1.25f,-10,3,1,4);}
                    wing(arm,u*(w*.5f),-1,-d*.32f,-.16f,-u*.25f,0);
                }
            }
            int pairs=spider||one("scorpion")?4:cent?6:3;
            for(int n=0;n<pairs;n++)for(int u:new int[]{-1,1}){
                int reach=cent?4:mantis?5:spider?7:5;
                var leg=cub(shape(),0,u*reach*.5f,0,0,reach,2,2);
                cub(leg,2,u*reach,(24-y)*.5f,0,2,24-y,2);
                cub(leg,3,u*reach,23-y,0,2,2,2);
                foot(leg,u*(w*.5f-.8f),y,cent?n*2.5f-2:n*3-(pairs-1)*1.5f,0,u*((pairs-1)*.5f-n)*.37f,0);
            }
            if(cent)for(int n=0;n<4;n++){
                var ring=cub(shape(),n%2==0?7:0,0,0,1.3f,7-n,4-n/2,3);
                cub(ring,3,0,-2.25f,1.5f,1,2,2);link(ring,0,3,0);
            }
            if(one("scorpion"))for(int n=0;n<5;n++){
                var stinger=cub(shape(),n==4?6:7,0,0,1.5f,n==4?1:3,n==4?2:3,3);
                link(stinger,0,n==0?4:3,n==0?.82f:.61f);
            }
        }
        void ocean(){
            boolean large=one("whale"),ray=one("ray"),eel=one("eel"),shark=one("shark");
            int w=large?14:ray?10:eel?5:7,h=large?12:ray||eel?5:8,d=large?16:eel?9:12;
            var m=box(0,w,h,d);
            cub(m,1,0,h*.5f-.65f,0,w-1,2,d);
            if(!ray&&!eel)cub(m,7,0,-h*.5f-1,1,1,5,5);
            frame(m,large?13:17,0);
            var f=box(0,w,Math.max(4,h-1),large?8:4);
            cub(f,1,0,h*.34f,-1,w,2,large?9:5);
            if(shark)cub(f,2,0,1,-2.72f,6,2,2);
            eyes(f,w*.39f,-.7f,large?-4.12f:-2.12f,2);
            face(f,0,-d*.5f-(large?3:1));
            for(int u:new int[]{-1,1}){
                int span=ray?12:large?9:5;
                var fin=cub(shape(),7,u*span*.5f,0,0,span,1,ray?10:large?7:4);
                if(ray){
                    cub(fin,3,u*4,0,0,7,2,11);cub(fin,0,u*10,0,0,9,1,6);
                    cub(fin,6,u*6,-.3f,-2,5,2,1);cub(fin,2,u*14,.1f,0,4,1,3);
                    ear(cub(shape(),4,0,0,-2,1,1,5),u*3.5f,0,-1.5f,0,-u*.31f,0);
                }
                wing(fin,u*(w*.5f-.4f),.5f,0,.18f,-u*.29f,u*.12f);
            }
            int nlink=eel?6:ray?5:3;
            for(int n=0;n<nlink;n++) {
                int a=ray?2:eel?Math.max(2,5-n/2):Math.max(2,(w-1)/(n+1));
                var tail=cub(shape(),n%2==0?0:7,0,0,2,a,a,4);
                if(n==nlink-1&&!eel&&!ray)cub(tail,7,0,0,3,large?14:1,large?1:9,4);
                if(n==nlink-1&&ray)cub(tail,6,0,0,4,1,1,4);
                link(tail,0,n==0?d*.5f:4,0);
            }
        }

        void upright(){
            boolean stone=one("golem");
            var m=box(0,stone?13:12,11,7);
            cub(m,7,0,-3.6f,0,15,5,8);cub(m,1,0,2,-3.6f,8,5,2);
            cub(m,6,0,-2,-4.6f,3,3,1);cub(m,3,0,4.6f,0,14,2,8);
            frame(m,12,0);
            var f=box(stone?2:0,7,6,6);
            if(stone){cub(f,3,0,-3,0,8,2,7);cub(f,7,0,-.2f,-2.6f,9,2,2);}
            else {cub(f,1,0,1.8f,-2.8f,6,3,3);cub(f,2,0,1.2f,-4.4f,3,1,1);}
            eyes(f,2.15f,-.6f,stone?-3.8f:-3.2f,2);
            face(f,-7,-1);
            for(int u:new int[]{-1,1}){
                var arm=cub(shape(),0,0,5,0,4,13,5);
                cub(arm,7,0,0,0,5,5,6);cub(arm,stone?3:2,0,10,-.7f,6,5,7);
                cub(arm,stone?6:1,0,8,0,6,1,6);
                wing(arm,u*8.5f,-3,0,-.2f,0,u*-.08f);
                var leg=cub(shape(),2,0,3,0,5,7,5);
                cub(leg,7,0,6,-1,5,2,7);
                foot(leg,u*3,17,0,0,0,0);
                if(stone)ear(cub(shape(),3,0,-2,0,2,4,1),3.7f*u,-2,0,0,0,.35f*u);
            }
        }
        void tendrils(){
            boolean bud=one("bud");
            int n=bud?6:8;
            var dome=box(7,11,6,11);
            cub(dome,0,0,-3,0,9,4,9);cub(dome,3,0,-5,0,5,2,5);
            cub(dome,1,0,3,0,12,2,12);
            if(bud)cub(dome,2,0,8,0,5,9,5);
            frame(dome,11,0);
            var eye=box(0,7,4,5);eyes(eye,2.23f,-.2f,-2.4f,2);
            face(eye,.65f,-4);
            for(int j=0;j<n;j++){
                float a=(float)(j*Math.PI*2/n);
                float x=MathHelper.sin(a),z=MathHelper.cos(a);
                int len=bud?8:7+j%3;
                var limb=cub(shape(),j%2==0?7:0,0,len*.5f,0,bud?3:1,len,bud?3:1);
                cub(limb,6,0,len,0,bud?3:2,2,bud?3:2);
                foot(limb,x*4,15,z*4,bud?.4f:.1f,a,0);
                if(bud){
                    var petal=cub(shape(),j%2==0?0:3,0,-2,3,5,2,9);
                    cub(petal,1,0,-2.5f,7,3,2,3);
                    wing(petal,x*3,-.4f,z*3,.65f,a,0);
                }
            }
        }
        void crawler(){
            boolean snake=one("snake");
            var m=box(0,7,4,10);
            cub(m,1,0,1.5f,-.05f,8,1,11);
            if(snake)cub(m,0,0,-4,-3,5,10,5);
            if(one("snail")){
                cub(m,7,0,-4,2,9,9,9);cub(m,3,0,-4,2,10,6,6);cub(m,2,0,-4,2,11,3,3);
            }
            frame(m,22,0);
            var f=box(0,6,4,5);eyes(f,2,-.45f,-2.41f,1);
            cub(f,3,0,1.7f,-2.7f,2,1,3);
            face(f,snake?-9:-1,-4);
            for(int u:new int[]{-1,1}){
                if(snake){
                    var frill=box(7,3,6,2);
                    cub(frill,6,0,0,-1,2,2,1);
                    ear(frill,u*3.45f,1,1,0,0,u*.46f);
                }else{
                    var feel=cub(shape(),2,0,-1.8f,0,1,4,1);cub(feel,6,0,-4,0,2,2,2);
                    ear(feel,u*2,-1,0,.1f,0,.37f*u);
                }
            }
            if(snake)for(int i=0;i<4;i++)link(cub(shape(),i%2==0?7:0,0,0,1.6f,5-i,3,4),0,i==0?4:3.6f,0);
        }
    }
    @Override public ModelPart getPart(){return root;}
    @Override public void setAngles(T mob,float stride,float amplitude,float age,float yaw,float pitch){
        final boolean attack=mob instanceof Hunter h&&h.charging(), stun=mob instanceof Hunter h&&h.staggered();
        boolean flier=s.flier;
        float step=stun?0:Math.min(amplitude,1);
        head.resetTransform();torso.resetTransform();
        float breath=MathHelper.sin(age*.12f);
        torso.pivotY+=breath*(flier?.75f:.14f)+(stun?1.6f:attack?-.38f:MathHelper.cos(stride*1.4f)*step*.35f);
        if(stun)torso.roll=.18f;
        head.yaw=MathHelper.clamp(yaw,-60,60)*.014f;
        head.pitch=MathHelper.clamp(pitch,-50,50)*.012f+(stun?.54f:attack?-.18f:0);
        for(int i=0;i<legs.size();i++){
            var part=legs.get(i);part.resetTransform();
            if(rig.equals("jelly")||rig.equals("bud")){
                part.pitch+=MathHelper.sin(age*.2f+i*.6f)*.21f+(attack?.48f:0);
            }else{
                float phase=((i/2+i%2)&1)==1?-1:1;
                float swing=MathHelper.cos(stride*.83f)*step*phase;
                if(arthropod){
                    part.yaw+=swing*.46f;
                    part.roll+=Math.max(0,swing)*.33f*(i%2==0?1:-1);
                }else part.pitch+=flier?.43f:swing*.83f;
            }
        }
        float speed=s.flier?(rig.equals("bee")||rig.equals("moth")?1.21f:.51f):.23f;
        for(int i=0;i<fins.size();i++){
            var part=fins.get(i);part.resetTransform();
            float side=i%2==0?-1:1;
            if(s.trader)part.pitch+=breath*.055f+MathHelper.sin(age*.064f)*side*.06f;
            else if(rig.equals("orbpiercer"))part.roll+=side*(attack?.4f:stun?-.3f:breath*.05f);
            else if(rig.equals("bud"))part.pitch+=(attack?-.99f:breath*.18f);
            else if(rig.equals("golem")||rig.equals("ape"))part.pitch+=(attack?-2.23f:MathHelper.cos(stride*.83f)*step*side*.53f)-handSwingProgress*1.1f;
            else if(arthropod)part.pitch+=attack?-.93f:handSwingProgress*.68f+breath*.12f;
            else part.roll+=side*(stun?.78f:attack?-.65f:MathHelper.cos(age*speed)*(flier?.59f:.2f));
        }
        for(int i=0;i<extras.size();i++){
            var part=extras.get(i);part.resetTransform();part.roll+=(i%2==0?-1:1)*(breath*.054f+(attack?.2f:0));
        }
        for(int i=0;i<tail.size();i++){
            var part=tail.get(i);part.resetTransform();
            float sweep=MathHelper.sin(age*(s.swimmer?.33f:.2f)-i*.6f)*(.11f+step*.12f);
            if(rig.equals("whale")||rig.equals("ray"))part.pitch+=sweep;else part.yaw+=sweep;
        }
    }
}
