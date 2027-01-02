package dev.deepwell.client;

import dev.deepwell.Deepwell;
import dev.deepwell.depth.Band;
import dev.deepwell.wild.*;
import dev.deepwell.world.Stratum;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.*;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.SinglePartEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import java.util.*;

/** All limbs rotate about explicit joints in sixteenths of a block.
 * The 128 x 128 material atlas has eight panels, 64 x 32 each. */
public final class WildModel<T extends PathAwareEntity> extends SinglePartEntityModel<T> {
    private final Species s;
    private final String rig;
    private final ModelPart root,torso,head;
    private final MarketCast street;
    private final ModelPart[] stalks,threads;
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
            @Override protected void scale(M e,MatrixStack stack,float delta){
                float size=scale*dev.deepwell.wild.ShellLizard.sizeOf(e);
                stack.scale(size,size,size);
            }
        });
    }
    private static java.util.function.Function<Identifier,RenderLayer> material(Species species) {
        return switch(species.data.rig()){
            case "mist","rohana","kuongatari" -> true;
            default -> false;
        } ? RenderLayer::getEntityTranslucent : RenderLayer::getEntityCutoutNoCull;
    }
    public WildModel(Species species) {
        super(material(species));
        s=species;rig=s.data.rig();
        ModelData data=new ModelData();
        Sculptor a=new Sculptor(data.getRoot());
        arthropod=one("beetle","spider","mantis","crab","centipede","scorpion","gokouge","kassyogashira");
        if(one("local"))a.local();
        else if(s.trader)a.market();
        else if(one("orbpiercer"))a.quills();
        else if(one("carrion"))a.scavenger();
        else if(one("lurefin"))a.lurefin();
        else if(one("turbinid"))a.turbinid();
        else if(one("crimsonjaw"))a.crimsonjaw();
        else if(one("mist"))a.mist();
        else if(one("hammerbeak","onitsuchibashi"))a.hammer(rig.equals("onitsuchibashi"));
        else if(one("sakawatari","madokajack"))a.skybird(rig.equals("madokajack"));
        else if(one("springfish"))a.springfish();
        else if(one("gankimasu","hamashirama"))a.fish(rig.equals("hamashirama"));
        else if(one("gokouge","kassyogashira"))a.crawlerFan(rig.equals("kassyogashira"));
        else if(one("rohana","kuongatari"))a.skimmer(rig.equals("kuongatari"));
        else if(one("ottobasu"))a.riverGrazer();
        else if(one("inbyo"))a.canopy();
        else if(one("neritantan"))a.rootMouse();
        else if(one("amakagame"))a.rootFeeder();
        else if(one("tidebird"))a.currentBird();
        else if(one("edusan"))a.deepDrifter();
        else if(one("takeguma"))a.takeguma();
        else if(rig.equals("mizoujack"))a.smallDragon();
        else if(rig.equals("daiokaburi"))a.eggLizard();
        else if(one("yadone"))a.lodger();
        else if(one("abductor"))a.abyssal();
        else if(arthropod)a.insect();
        else if(one("bird","owl","bat","moth","bee","heron"))a.flight();
        else if(one("eel","whale","fish","ray","shark"))a.ocean();
        else if(one("jelly","bud"))a.tendrils();
        else if(one("golem","ape"))a.upright();
        else if(one("snake","slug","snail"))a.crawler();
        else a.walker();
        if(s.boss)a.crown();
        if(rig.equals("local"))MarketCast.sculpt(a.base,a.face,a.body);
        root=TexturedModelData.of(data,128,128).createModel();
        torso=root.getChild("frame");head=torso.getChild("face");
        street=rig.equals("local")?new MarketCast(root,head,torso):null;
        for(int i=0;i<a.feet;i++)legs.add(root.getChild("foot"+i));
        for(int i=0;i<a.wings;i++)fins.add(torso.getChild("wing"+i));
        for(int i=0;i<a.ornaments;i++)extras.add(head.getChild("ornament"+i));
        ModelPart part=torso;
        for(int i=0;i<a.links;i++){part=part.getChild("link"+i);tail.add(part);}
        if(rig.equals("mist")){
            stalks=new ModelPart[a.wings];threads=new ModelPart[a.wings];
            for(int i=0;i<a.wings;i++){
                stalks[i]=torso.getChild("strand"+i);
                threads[i]=stalks[i].getChild("thread");
            }
        }else stalks=threads=null;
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
        // A tall fused bill, two rows of vanes with a forked trailing edge,
        // and a pair of gripping feet. The two birds have different crests.
        void hammer(boolean dark){
            var body=box(0,9,8,12);
            cub(body,1,0,2.6f,-1,7,4,11);
            cub(body,7,0,-3,3,7,4,10);
            for(int i:new int[]{-1,1}) {
                cub(body,3,i*1.8f,-1,9,3,2,8);
                cub(body,2,i*2.3f,-.5f,12,2,2,5);
            }
            frame(body,15,1);
            var bill=box(0,9,7,7);
            cub(bill,1,0,2,-2,7,5,6);
            cub(bill,4,0,-2,-4,5,5,9);
            cub(bill,3,0,0,-8,6,4,3);
            cub(bill,2,0,1,-8.4f,6,1,3);
            cub(bill,4,0,2,-7,5,2,4);
            cub(bill,5,0,-1.5f,-9.6f,3,1,1);
            if(dark){
                cub(bill,3,0,-4.3f,-2,3,2,5);
                cub(bill,6,0,-4.6f,0,2,2,2);
                cub(bill,7,0,-3,3,7,4,6);
            }
            eyes(bill,3.1f,-.9f,-3.56f,2);
            face(bill,-4.8f,-5);
            if(!dark){
                var gold=box(4,3,3,2);
                cub(gold,3,0,.7f,.1f,3,2,2);
                cub(gold,1,-.45f,-.71f,-.21f,1,1,2);
                ear(gold,0,2.85f,-9.6f,.28f,.22f,.72f);
            }
            for(int s:new int[]{-1,1}){
                if(dark){
                    var horn=box(2,2,4,3);cub(horn,4,0,-2.1f,.76f,1,2,2);
                    ear(horn,s*2.9f,-4,1,-.85f,0,s*.4f);
                }else ear(box(1,2,2,6),s*2.5f,-2.8f,3,.48f,0,s*.15f);
                var wing=shape();
                cub(wing,0,3*s,0,0,7,3,8);
                cub(wing,7,8*s,.05f,1,6,2,7);
                for(int i=0;i<4;i++){
                    cub(wing,i<2?3:1,s*(3+i*3),.5f,4+i,3,1,10-i);
                    cub(wing,2,s*(3+i*3),.51f,9+i*.5f,2,1,2);
                }
                wing(wing,4*s,-1,-2,.03f,0,-s*.22f);
                var leg=box(2,2,5,2);
                cub(leg,4,0,2.5f,-1,2,2,4);
                cub(leg,4,s*1.2f,3,-.7f,1,1,3);
                foot(leg,s*2,20,.6f,0,0,0);
            }
        }

        /** Slim forked tail, a cream bib and layered, folding flight
         * feathers. The observation label deliberately leaves it unnamed. */
        void currentBird(){
            var chest=box(0,7,6,12);
            cub(chest,1,0,1.8f,-2,6,4,8);
            cub(chest,4,0,2.3f,-4,5,4,5);
            cub(chest,7,0,-2,3,5,3,8);
            frame(chest,16.5f,-1);
            var skull=box(0,6,5,6);
            cub(skull,3,0,.9f,-3.7f,3,2,3);
            cub(skull,6,0,1,-5,2,1,3);
            cub(skull,5,0,1.6f,-6,1,2,1);
            eyes(skull,2.25f,-.6f,-3,1);
            face(skull,-1.75f,-5.6f);
            for(int s:new int[]{-1,1}){
                var upper=cub(shape(),0,4*s,0,1,9,3,8);
                cub(upper,7,5*s,-1,1,7,2,6);
                cub(upper,1,6*s,-.5f,4,6,2,3);
                cub(upper,4,5*s,.74f,-2.2f,7,1,2);
                String label="wing"+wings++;
                var elbow=node(body,label,upper,2.5f*s,-1,-2,.04f,0,-.19f*s);
                var lower=cub(shape(),0,3.5f*s,0,0,7,2,6);
                for(int i=0;i<4;i++){
                    int n=11-2*i;
                    cub(lower,i%2==0?7:2,(n*.5f+2)*s,-.4f+.2f*i,-3+i*2,n,1,2);
                    cub(lower,i==3?3:4,(n+2)*s,-.4f+.2f*i,-3+i*2,2,1,2);
                }
                node(elbow,"hand",lower,s*8,0,1,.06f,-.32f*s,.2f*s);
            }
            var fork=box(0,4,2,5);
            for(int s:new int[]{-1,1}){
                cub(fork,2,2*s,0,4,2,1,7);
                cub(fork,7,3*s,-.25f,8,2,1,6);
                cub(fork,4,3*s,-.25f,11,2,1,1);
            }
            link(fork,0,7,.12f);
        }
        void skybird(boolean cliff){
            var breast=box(0,10,9,16);
            cub(breast,1,0,2,-3,9,7,14);
            cub(breast,2,0,-4,3,6,3,12);
            if(cliff)cub(breast,3,0,-5,4,3,6,8);
            frame(breast,14,0);
            var skull=box(cliff?2:1,8,7,9);
            cub(skull,cliff?3:4,0,-.6f,-6,5,3,7);
            cub(skull,2,0,1.1f,-7,4,1,5);
            cub(skull,4,0,1.8f,-5.6f,4,1,5);
            cub(skull,cliff?4:2,0,0,-9.3f,3,4,2);
            eyes(skull,3,-1,-4.54f,2);
            face(skull,-1,-9);
            for(int s:new int[]{-1,1}){
                var primary=shape();
                cub(primary,0,4*s,0,-.4f,9,3,11);
                cub(primary,1,10*s,0,-1,9,2,9);
                cub(primary,3,15*s,.15f,-2.7f,8,1,5);
                for(int i=0;i<7;i++) {
                    int span=cliff?10-i:14-i;
                    float z=cliff?3+i*.6f:4-i*.46f;
                    cub(primary,i<2?7:i<5?0:2,s*(3+i*3.1f),.4f,z,4,1,span);
                    cub(primary,i<4?3:4,s*(3+i*3.1f),.42f,z+span/2,3,1,3);
                }
                cub(primary,2,22*s,.1f,cliff?7:-1,7,1,4);
                cub(primary,7,25*s,0,cliff?9:1,5,1,2);
                wing(primary,s*3.5f,-1.8f,-1,.06f,cliff?-s*.38f:s*.16f,s*-.14f);
                var crest=shape();
                cub(crest,cliff?3:7,0,-.5f,2,2,2,9);
                cub(crest,4,0,-1,6,1,1,5);
                ear(crest,2.6f*s,-3,1,cliff?.47f:.22f,.32f*s,.02f);
                var claws=box(2,2,3,4);
                cub(claws,4,0,1.7f,-1,3,1,3);
                foot(claws,s*3,19,4,-.42f,0,.12f*s);
            }
            link(box(7,7,4,5),0,7,.08f);
            var fans=box(2,6,2,7);
            for(int j=-2;j<=2;j++)cub(fans,Math.abs(j)==2?3:1,j*2.7f,0,3-Math.abs(j)*1.2f,3,1,cliff?8:13);
            link(fans,0,5,-.22f);
        }

        // Slim trout with a lateral stripe, or the deeper, frilled sea fish.
        // A narrow silver belly, red cheek spots and paired tapering fins.
        void springfish(){
            var sides=box(0,5,6,10);
            cub(sides,1,0,2,0,4,3,9);
            cub(sides,7,0,-2,0,4,3,9);
            cub(sides,3,0,-4,1,1,3,4);
            frame(sides,18,0);
            var face=box(7,5,4,4);
            cub(face,1,0,1.8f,-1,4,2,5);
            cub(face,2,0,1.6f,-3.4f,3,1,1);
            for(int sign:new int[]{-1,1})cub(face,3,sign*2.38f,.43f,.45f,1,2,2);
            eyes(face,1.7f,-.5f,-2,1);
            face(face,0,-6);
            for(int sign:new int[]{-1,1}){
                var fin=box(6,4,1,6);
                cub(fin,7,sign*1.5f,0,2,2,1,5);
                wing(fin,sign*3,1,1,.1f,.28f*sign,sign*.47f);
            }
            link(box(0,3,4,5),0,5,0);
            var fork=box(7,1,4,3);
            for(int sign:new int[]{-1,1}){
                cub(fork,6,0,sign*1.8f,1,1,3,3);
                cub(fork,3,0,sign*3.4f,2.5f,1,2,2);
            }
            link(fork,0,3,0);
        }
        void fish(boolean mantle){
            var mid=box(0,mantle?9:6,mantle?9:7,12);
            cub(mid,1,0,mantle?3:2,0,mantle?8:5,4,10);
            cub(mid,7,0,mantle?-4:-3,1,mantle?6:4,3,7);
            cub(mid,3,0,-5,2,1,mantle?7:4,6);
            for(int j:new int[]{-1,1}){
                cub(mid,3,(mantle?4.5f:3f)*j,0,0,1,2,11);
                for(int p=-3;p<=4;p+=3)cub(mid,2,j*(mantle?4.6f:3.12f),-1.4f,p,1,2,1);
            }
            frame(mid,16,0);
            var face=box(0,mantle?9:6,mantle?8:6,6);
            cub(face,1,0,1.7f,-2.2f,mantle?9:5,3,4);
            cub(face,5,0,.65f,-3.6f,mantle?7:4,1,2);
            cub(face,4,0,1.6f,-3.4f,mantle?7:4,1,2);
            eyes(face,mantle?3.3f:2,-.95f,-3,mantle?2:1);
            face(face,.05f,-7);
            for(int s:new int[]{-1,1}){
                var fin=box(3,5,1,mantle?9:5);
                cub(fin,7,s*1.5f,0,2.7f,3,1,6);
                wing(fin,s*4,2,0,0,.44f*s,.46f*s);
                if(mantle) {
                    var barb=shape();
                    cub(barb,7,s*1.3f,1,-.5f,2,5,3);
                    cub(barb,3,s*1.7f,4,1,1,6,1);
                    cub(barb,6,s*1.7f,7,1,2,2,2);
                    ear(barb,s*3.5f,-1.2f,-1.3f,.4f,0,-.62f*s);
                }
            }
            link(box(0,mantle?6:4,mantle?7:5,7),0,6,0);
            link(box(7,3,4,5),0,5,0);
            var caudal=box(3,1,7,4);
            for(int s:new int[]{-1,1})cub(caudal,7,0,s*3,1.6f,1,4,4);
            link(caudal,0,3,0);
        }

        void takeguma(){
            var fur=box(0,13,10,16);
            cub(fur,7,0,-2,3,11,9,12);
            cub(fur,1,0,3,0,10,6,12);
            frame(fur,13,1);
            var snout=box(0,11,9,9);
            cub(snout,1,0,1,-3,10,6,5);
            cub(snout,4,0,2,-5.6f,6,4,4);
            cub(snout,5,0,1,-7.7f,3,2,1);
            eyes(snout,3.5f,-.3f,-5.6f,2);
            face(snout,-1,-8);
            for(int s:new int[]{-1,1}){
                var e=box(7,4,4,3);cub(e,1,0,0,-1.24f,2,2,1);
                ear(e,4.4f*s,-4.3f,0,0,0,s*.43f);
                for(int z:new int[]{-4,6}){
                    var m=box(0,4,7,5);cub(m,2,0,3,-.3f,4,3,6);cub(m,4,0,4,-3,3,1,1);
                    foot(m,s*4.2f,19.5f,z,0,0,0);
                }
            }
            int i=0;
            for(int[] p:new int[][]{{1,0,6},{-3,3,4},{3,5,3},{-2,-4,3}}) {
                var cap=box(4,2,p[2],2);
                int width=i++==0?8:5;
                cub(cap,3,0,-p[2]/2f,0,width,2,width);
                cub(cap,6,0,-p[2]/2f-1.25f,0,width-2,1,width-2);
                wing(cap,p[0],-5.5f-p[2]/2f,p[1],0,0,p[0]*.12f);
            }
            link(box(7,4,3,4),-1,9,.38f);
        }

        // A squat mobile animal with a ring of six folding lips. The
        // tarsi retract and the rim spreads once it clasps a patch of root.
        void rootFeeder(){
            var sac=box(0,12,6,11);
            cub(sac,7,0,2.8f,0,10,2,9);
            cub(sac,1,0,-2,0,11,4,10);
            cub(sac,2,0,-4.15f,0,8,1,8);
            cub(sac,5,0,-4.6f,0,6,1,6);
            frame(sac,19,0);
            var snout=box(0,7,4,3);
            eyes(snout,2,-.3f,-1.55f,2);
            cub(snout,4,0,1.55f,-1,4,1,2);
            face(snout,.6f,-5.3f);
            for(int k=0;k<6;k++){
                float a=k*1.047198f;
                var lip=box(3,5,1,3);
                cub(lip,3,0,-1,-1.8f,4,2,4);
                cub(lip,1,0,-1,-4.2f,2,1,2);
                cub(lip,6,0,-1.85f,-4,1,1,1);
                wing(lip,-MathHelper.sin(a)*4,-4,-MathHelper.cos(a)*4,0,a,0);
            }
            for(int n=-1;n<=1;n++)for(int s:new int[]{-1,1}){
                var toe=box(7,3,2,3);
                cub(toe,0,1.3f*s,.8f,0,2,3,2);
                cub(toe,4,1.45f*s,2.5f,-.8f,1,1,3);
                foot(toe,5.1f*s,20.7f,n*3.5f,0,-n*.41f*s,.08f*s);
            }
        }
        // A slow disc-shaped swimmer with opposite sculling blades and
        // a short, asymmetric rudder. It is deliberately easy to see from above.
        void deepDrifter(){
            var disc=box(0,9,14,14);
            cub(disc,1,0,4,1,8,10,12);
            cub(disc,7,0,-5,-.5f,7,8,12);
            cub(disc,0,0,0,6,6,13,6);
            for(int s:new int[]{-1,1}){
                cub(disc,3,s*4.54f,-1,-3,1,6,1);
                cub(disc,4,s*4.53f,-2,1,1,2,2);
                cub(disc,6,s*4.54f,1.2f,4,1,1,1);
            }
            frame(disc,12,0);
            var brow=box(0,8,9,6);
            cub(brow,1,0,2.5f,-2,6,5,4);
            cub(brow,3,0,1,-4,4,2,2);
            eyes(brow,2.7f,-1.5f,-3.15f,2);
            face(brow,0,-6);
            for(int s:new int[]{-1,1}){
                var blade=box(7,2,6,6);
                cub(blade,0,0,s*3.4f,1,2,4,4);
                cub(blade,3,0,s*5.4f,2,1,2,3);
                wing(blade,0,9*s,2,s*.34f,0,0);
                var fan=box(7,5,1,4);
                cub(fan,6,s*2,0,1,2,1,4);
                ear(fan,s*5,1,4,0,-s*.44f,s*.08f);
            }
            var rudder=box(7,3,13,3);
            for(int i=-2;i<=2;i++)cub(rudder,i==2?3:0,0,i*2.5f,1.65f,2,2,2);
            link(rudder,0,9,.14f);
        }
        void rootMouse(){
            var fuzz=box(0,15,7,12);
            cub(fuzz,1,0,2,-.25f,15,4,12);
            cub(fuzz,0,0,-3,0,12,3,9);
            cub(fuzz,7,0,-4,2,6,2,7);
            frame(fuzz,18.1f,1);
            var cheeks=box(0,13,6,6);
            cub(cheeks,1,0,1.3f,-1,13,4,5);
            cub(cheeks,4,0,1.4f,-3.2f,7,3,2);
            cub(cheeks,2,0,.87f,-4.3f,2,1,1);
            eyes(cheeks,3.85f,-.5f,-3.16f,2);
            face(cheeks,.64f,-5);
            for(int s:new int[]{-1,1}) {
                var lobe=box(7,3,4,2);cub(lobe,3,0,0,-1,2,2,1);
                ear(lobe,s*5,-2.45f,.65f,.34f,0,.69f*s);
                for(int z:new int[]{-4,4}){
                    var paw=box(3,3,2,4);cub(paw,4,0,.47f,-1.6f,3,1,2);
                    foot(paw,s*5,23,z,0,0,0);
                }
            }
            link(box(7,4,4,4),0,6,.1f);
        }

        void riverGrazer(){
            var mass=box(0,17,12,19);
            cub(mass,7,0,-4,0,15,7,15);
            cub(mass,1,0,4,1,15,6,16);
            for(int s:new int[]{-1,1})for(int i=0;i<3;i++)
                cub(mass,2,s*8,-1,1+i*3,2,6,1);
            frame(mass,12,2);
            var jaw=box(0,15,10,11);
            cub(jaw,1,0,2,-7,16,5,8);
            cub(jaw,5,0,.74f,-8.5f,15,2,6);
            cub(jaw,7,0,-1.2f,-7.6f,16,5,9);
            cub(jaw,4,0,-4.2f,-7,4,5,5);
            cub(jaw,4,0,-7.2f,-6.5f,2,2,3);
            for(int s:new int[]{-1,1}){
                cub(jaw,0,s*5,-5,0,5,5,6);
                cub(jaw,5,s*4,-2.2f,-12,2,1,1);
                cub(jaw,4,s*6.5f,.1f,-11.1f,2,4,2);
            }
            eyes(jaw,5,-5,-3.2f,2);face(jaw,-.3f,-9);
            for(int s:new int[]{-1,1}){
                ear(box(2,3,3,3),s*6,-6,2,.5f,0,s*.4f);
                for(int z:new int[]{-5,8}){
                    var leg=box(0,5,6,6);cub(leg,2,0,3,-1,6,3,6);
                    cub(leg,4,0,3.4f,-4,4,2,1);
                    foot(leg,s*5,19.5f,z,0,0,0);
                }
            }
            link(box(0,4,4,5),0,10,-.35f);
            link(box(7,4,2,3),0,3,-.35f);
        }
        void canopy(){
            var back=box(0,7,10,7);
            cub(back,1,0,.7f,-2.6f,5,7,3);cub(back,7,0,-2,0,10,5,6);
            frame(back,13,0);
            var mask=box(0,9,7,8);
            cub(mask,1,0,0,-3,8,5,4);cub(mask,2,0,1.5f,-5,4,3,3);
            cub(mask,3,0,1,-6.4f,3,1,1);cub(mask,7,0,-4,-.5f,4,3,5);
            eyes(mask,2.4f,-.96f,-5.1f,2);
            face(mask,-6,-2);
            for(int s:new int[]{-1,1}){
                var e=box(7,4,4,2);cub(e,3,0,0,-1,2,3,1);
                ear(e,s*4.6f,-.7f,0,0,0,.2f*s);
                var arm=shape();
                cub(arm,0,s,3,0,3,8,4);
                cub(arm,7,s,9,-1,4,6,4);
                cub(arm,2,s,12,-1.5f,3,3,3);
                for(int i=-1;i<=1;i++)cub(arm,4,s+i,14,-2,1,3,1);
                wing(arm,4.6f*s,-4,0,-.16f,0,-.14f*s);
                var leg=box(7,4,6,4);
                cub(leg,0,0,3,0,3,4,3);cub(leg,2,0,5,-1,3,2,5);
                foot(leg,s*2.4f,18,2,0,0,s*.15f);
            }
            for(int i=0;i<6;i++)link(box(i>3?1:0,2,2,4),i==0?3:0,i==0?4:3,.27f+i*.065f);
        }

        // An unhatched lizard. Four stepped curves, a broken rim and a
        // recessed throat leave a complete egg silhouette when it retracts.
        // Faces that overlap in projection have slightly different depths.
        void eggLizard(){
            var shell=box(7,16,10,16);
            cub(shell,7,0,.3f,.14f,18,7,13);
            cub(shell,1,0,.66f,.33f,13,9,18);
            cub(shell,1,0,4,0,15,5,14);
            cub(shell,0,0,5.6f,.2f,12,4,11);
            cub(shell,7,0,-4.56f,.15f,14,6,15);
            cub(shell,1,0,-6.57f,.54f,11,5,12);
            cub(shell,4,.06f,-8.76f,.86f,8,3,9);
            cub(shell,1,0,-10.12f,1.1f,5,2,6);
            cub(shell,2,0,1,-8.28f,11,8,3);
            cub(shell,7,0,4.7f,-8.06f,10,2,4);
            cub(shell,4,0,-3.98f,-8.52f,11,2,3);
            for(int s:new int[]{-1,1}){
                cub(shell,1,s*6.05f,-.66f,-7.02f,3,9,5);
                cub(shell,4,s*5,-2.85f,-9,2,3,2);
                cub(shell,7,s*7.2f,-5.21f,1.03f,2,2,6);
                cub(shell,3,s*8.97f,-1.12f,.78f,1,3,4);
                cub(shell,4,s*9.03f,-1.51f,.69f,1,2,2);
                cub(shell,1,s*7.92f,2.82f,3.1f,2,3,6);
            }
            cub(shell,1,-3.27f,-3.02f,-9.62f,2,2,1);
            cub(shell,7,1.25f,-4.76f,-9.2f,3,2,2);
            frame(shell,16.17f,1.1f);

            var skull=box(0,8,5,6);
            cub(skull,0,0,-.08f,-3.53f,7,3,5);
            cub(skull,1,0,-.26f,-5.73f,6,2,3);
            cub(skull,2,0,1,-4.6f,6,1,5);
            for(int s:new int[]{-1,1}){
                cub(skull,2,1.8f*s,-.9f,-7.04f,1,1,1);
                cub(skull,0,3.22f*s,-1.42f,-1.62f,3,4,4);
                cub(skull,1,3.37f*s,-3.28f,-2.24f,3,1,4);
                cub(skull,4,2.3f*s,1.19f,-5.66f,1,2,1);
                cub(skull,3,3.5f*s,-.43f,1.38f,2,3,2);
            }
            eyes(skull,3.48f,-1.46f,-3.56f,2);
            face(skull,1.05f,-10.18f);
            var jaw=cub(shape(),1,0,.07f,-2.53f,6,2,6);
            cub(jaw,3,0,-.82f,-3.04f,5,1,5);
            cub(jaw,4,0,.62f,-2.06f,5,1,5);
            ear(jaw,0,2.18f,-.62f,.035f,0,0);

            for(int s:new int[]{-1,1})for(int z:new int[]{-5,6}){
                var leg=box(0,4,4,4);
                cub(leg,0,1.6f*s,1.71f,.13f,3,4,3);
                cub(leg,2,1.78f*s,3.68f,-.77f,4,2,4);
                for(int i=-1;i<=1;i++)cub(leg,1,1.75f*s+1.36f*i,4.21f,-(i==0?3.06f:2.54f),1,1,2);
                foot(leg,7*s,19.66f,z,0,0,-s*.19f);
            }
            for(int i=0;i<4;i++){
                int w=5-i;
                var t=box(i==3?1:0,w,w,4);
                cub(t,i==0?3:1,0,-w*.48f,.12f,1,2,2);
                link(t,i==0?3.3f:0,i==0?8.4f:3.46f,i==0?-.24f:.14f);
            }
        }

        void smallDragon(){
            var belly=box(0,9,7,15);
            cub(belly,1,0,3,0,8,5,13);
            for(int i=-4;i<=7;i+=3)cub(belly,3,0,-4,i,2,5,2);
            cub(belly,7,0,-3,0,7,3,11);
            frame(belly,15,0);
            var brow=box(0,7,7,7);
            cub(brow,1,0,1.8f,-3.85f,7,3,7);cub(brow,5,0,1.4f,-6,6,1,4);
            cub(brow,7,0,0,-4,8,3,7);
            for(int s:new int[]{-1,1}){
                cub(brow,2,2.9f*s,-2.3f,-1,4,4,4);cub(brow,2,s*2,-.84f,-7.34f,1,1,1);
            }
            eyes(brow,3.1f,-2.5f,-3.13f,2);face(brow,.2f,-8);
            for(int s:new int[]{-1,1}){
                ear(box(3,2,5,3),s*3,-2,2,-.48f,0,s*.63f);
                for(int z:new int[]{-4,5}){
                    var leg=box(0,3,4,4);cub(leg,7,1.5f*s,2,0,3,5,3);
                    cub(leg,2,1.9f*s,4,-1,4,1,5);
                    foot(leg,4*s,19.4f,z,0,0,-s*.27f);
                }
            }
            for(int i=0;i<6;i++){
                int d=Math.max(2,6-i);
                var t=box(0,d,d,5);
                cub(t,3,0,-d*.48f,0,2,2,2);
                link(t,0,i==0?8:4.1f,i==0?-.38f:.06f);
            }
        }

        void lodger(){
            var trunk=box(0,9,7,10);cub(trunk,1,0,2,-1,8,5,8);
            frame(trunk,16,2);
            var face=box(0,8,6,7);cub(face,1,0,1,-2,7,4,5);
            cub(face,4,0,1,-4,4,3,3);cub(face,2,0,.2f,-5.8f,2,1,1);
            eyes(face,2.47f,-.2f,-4.3f,2);face(face,1,-6);
            // Two detachable hides use the same pivot and a synced flag.
            var tuft=box(7,12,9,12);
            cub(tuft,0,0,-4,1,9,4,9);cub(tuft,2,0,3,0,13,2,12);
            for(int i=0;i<4;i++)cub(tuft,3,0,-3-i*.52f,4-2*i,2,4,2);
            wing(tuft,0,-5,0,0,0,0);
            var pot=box(2,12,6,12);
            cub(pot,1,0,-3,0,8,3,8);cub(pot,3,0,2,0,14,2,14);
            cub(pot,4,0,0,0,13,1,13);
            wing(pot,0,-5,0,0,0,0);
            for(int s:new int[]{-1,1}){
                ear(box(7,2,4,2),s*3,-2,0,.48f,0,.46f*s);
                for(int z:new int[]{-1,5})foot(box(2,3,4,3),s*3,22,z,0,0,s*.2f);
            }
            link(box(7,2,2,5),1,5,.3f);
        }
        void skimmer(boolean petals){
            var abdomen=box(2,4,4,10);
            cub(abdomen,0,0,-1,0,5,3,7);
            for(int i=-3;i<=3;i+=3)cub(abdomen,3,0,.5f,i,4,4,1);
            frame(abdomen,15,0);
            var skull=box(0,6,4,5);
            cub(skull,3,0,1,-1.8f,4,2,3);eyes(skull,2,-.3f,-2.8f,2);face(skull,0,-6);
            for(int s:new int[]{-1,1}){
                ear(box(2,1,1,6),2*s,-2,-3,.46f,-.35f*s,0);
                for(int i=0;i<2;i++){
                    var membrane=shape();
                    cub(membrane,7,(i==0?6:4)*s,0,0,i==0?12:9,1,petals?6:3);
                    cub(membrane,petals?4:6,(i==0?6:4)*s,.21f,-1.3f,i==0?10:8,1,1);
                    if(petals)cub(membrane,1,9*s,.02f,1,4,1,4);
                    wing(membrane,s*1,-1,i==0?-1:3,0,(i==0?-.25f:-.69f)*s,-s*.1f);
                }
                for(int z=-3;z<=3;z+=3){
                    var t=shape();cub(t,2,s*3,0,0,7,1,1);cub(t,0,s*6,2,0,1,5,1);
                    if(!petals)cub(t,4,s*6,5,-1,1,1,4);
                    foot(t,s*1.8f,16,z,0,-z*s*.21f,-s*.14f);
                }
            }
            link(box(petals?3:4,3,3,4),0,5,.11f);
            link(box(petals?2:6,4,4,5),0,3,.31f);
        }


        // The den spider carries a fan of sticky feelers. Its larger cousin
        // has seven separate sting pivots and two articulated chelae.
        void crawlerFan(boolean stings){
            var body=box(0,stings?13:10,7,13);
            cub(body,1,0,2.5f,1,10,4,11);cub(body,7,0,-1,5,stings?12:14,stings?8:10,10);
            for(int i=0;i<4;i++)cub(body,2,0,-3.5f+i*.35f,-3+3*i,12,2,1);
            frame(body,15,1);
            var helmet=box(0,11,6,8);
            cub(helmet,3,0,-2,-1,12,3,7);cub(helmet,2,0,1,-3,8,4,4);
            cub(helmet,5,0,1,-5,5,2,1);
            eyes(helmet,3.55f,-.65f,-4.8f,2);
            for(int s:new int[]{-1,1}){
                cub(helmet,4,s*2,2,-5,2,4,2);
                cub(helmet,6,s*1.42f,-2.55f,-4.9f,1,1,1);
            }
            face(helmet,-.5f,-7);
            for(int i=0;i<4;i++)for(int s:new int[]{-1,1}){
                var leg=shape();
                cub(leg,0,s*3.5f,-1,0,8,3,3);
                cub(leg,7,s*7.5f,.74f,0,3,5,3);
                cub(leg,2,s*8.5f,5,0,2,7,2);
                cub(leg,4,s*8.4f,8,0,1,3,2);
                foot(leg,s*4,15,i*2.9f-4,0,s*(1.5f-i)*.46f,-s*.1f);
            }
            for(int s:new int[]{-1,1}){
                if(stings) {
                    var arm=shape();
                    cub(arm,7,s*2,0,-3,6,4,7);
                    cub(arm,0,s*3,-1,-7,6,6,6);
                    cub(arm,3,s*3+2,-1,-10,2,4,7);
                    cub(arm,3,s*3-2,-1,-10,2,4,7);
                    for(int i:new int[]{-1,1})cub(arm,4,s*3+1.5f*i,-1,-13.7f,1,3,3);
                    ear(arm,s*4,.78f,0,-.23f,-s*.16f,0);
                }else{
                    for(int i=0;i<4;i++){
                        var hair=shape();
                        cub(hair,7,0,0,-3,2,2,7);
                        cub(hair,4,0,0,-9,1,1,8);
                        cub(hair,6,0,0,-13,2,2,2);
                        ear(hair,s*4,-1.4f,0,.36f-i*.23f,-s*(.3f+i*.23f),0);
                    }
                }
            }
            if(stings){
                for(int i=-3;i<=3;i++){
                    var sting=shape();
                    cub(sting,2,0,-2,1,2,6,3);
                    cub(sting,7,0,-6,2,3,4,3);
                    cub(sting,0,0,-9,.7f,3,4,4);
                    cub(sting,3,0,-11,-2,3,3,6);
                    cub(sting,4,0,-10,-5,2,3,3);
                    cub(sting,6,0,-8,-6,1,3,2);
                    wing(sting,i*1.73f,-3.5f,7,-.35f+.07f*Math.abs(i),-.13f*i,.28f*i);
                }
            }else {
                var spinner=box(3,5,4,5);
                for(int i=-1;i<=1;i++)cub(spinner,4,i*1.3f,0,3,1,2,3);
                link(spinner,0,10,-.1f);
            }
        }

        /** The volume synopsis leaves this animal unidentified. An original
         * open cage of ribs and grasping paddles, deliberately without a face. */
        void abyssal(){
            var carapace=box(2,16,12,16);
            cub(carapace,0,0,-5,2,18,7,14);
            cub(carapace,7,0,-8,2,13,4,12);
            cub(carapace,1,0,3,0,15,6,18);
            for(int i=-3;i<=3;i++)cub(carapace,3,i*2.1f,-9+Math.abs(i),2,1,3,16);
            frame(carapace,8,2);
            var hollow=box(5,10,10,5);
            cub(hollow,2,0,0,-2,13,11,3);
            cub(hollow,0,0,-2,-3,10,7,3);
            cub(hollow,3,0,-2,-4.53f,5,5,1);
            cub(hollow,5,0,-2,-4.64f,3,3,1);
            face(hollow,0,-8);
            for(int i=0;i<5;i++)for(int sign:new int[]{-1,1}){
                var rib=shape();
                cub(rib,0,sign*5,-1,0,10,4,3);
                cub(rib,7,sign*10,1,0,4,9,3);
                cub(rib,1,sign*9,5,0,3,6,3);
                cub(rib,4,sign*7.5f,8,0,2,4,2);
                wing(rib,sign*6,-2,i*3.5f-7,-.08f,sign*(2-i)*.18f,-sign*(.32f-.12f*i));
            }
            for(int i=0;i<3;i++)for(int sign:new int[]{-1,1}){
                var palm=shape();
                cub(palm,7,0,0,-4,4,5,10);
                cub(palm,3,0,1,-10,3,3,8);
                cub(palm,1,0,2,-15,5,4,6);
                cub(palm,0,sign*1.5f,3,-18,2,4,5);
                cub(palm,4,sign*1.5f,6,-20,2,5,2);
                cub(palm,6,sign*1.5f,8,-19,1,3,3);
                ear(palm,sign*5,(i-1)*4,-.5f,(1-i)*.44f,-sign*(.26f+i*.11f),sign*(1-i)*.46f);
            }
            for(int i=0;i<6;i++){
                int w=12-i*2;
                var ring=box(2,w,w,6);
                cub(ring,3,0,-w/2,0,w,2,4);
                cub(ring,7,0,0,2,w+2,w+2,2);
                link(ring,0,i==0?8:5,.12f);
            }
        }


        /** A seed-shaped pouch on two long legs. Some villagers have a
         * pair of sail fins, others have a short crown and a woven visor. */
        void local(){
            var m=box(0,10,8,8);
            cub(m,1,0,1,-3.07f,8,6,3);
            cub(m,2,0,-2,-.19f,11,3,9);
            cub(m,3,0,-3.5f,-1.22f,12,2,9);
            cub(m,7,-3,0,-4.29f,3,4,3);
            cub(m,6,-3,-.5f,-5.6f,1,1,1);
            cub(m,3,2,0,5,6,6,4);
            cub(m,1,2,-2,5,7,2,5);
            frame(m,15,0);
            var mask=box(1,9,6,7);
            cub(mask,4,0,1,-3,8,3,3);
            cub(mask,2,0,1.5f,-4.7f,2,1,1);
            cub(mask,0,0,-2.5f,0,11,2,8);
            eyes(mask,2.55f,-.5f,-4.19f,2);
            face(mask,-6,-1);
            for(int a:new int[]{-1,1}){
                var fins=cub(shape(),0,0,-1,0,3,6,2);
                cub(fins,3,0,-3.4f,0,2,3,3);
                cub(fins,4,0,-5,0,1,2,2);
                ear(fins,a*4,-2,0,.24f,0,a*.85f);
                var hood=cub(shape(),7,0,-2,0,5,4,7);
                cub(hood,3,0,-.6f,-3,6,1,3);
                cub(hood,6,-a,-4,0,2,2,2);
                ear(hood,a*2.4f,-2,0,.05f,0,a*.05f);
                var arm=cub(shape(),0,0,2,0,2,6,2);
                cub(arm,4,0,5,-1,3,2,4);
                wing(arm,a*5,-2,-1,-.33f,0,-a*.15f);
                var leg=cub(shape(),2,0,2,0,2,5,2);
                cub(leg,1,0,5,-1,3,2,5);
                foot(leg,a*2.7f,18,0,0,-a*.09f,0);
            }
            // One pair of independent head and chest assemblies per role.
            // No new texture lookup is needed when several faces share a room.
            for(int i=1;i<=8;i++){
                var headdress=shape();var garment=shape();
                switch(i){
                    case 1->{ // A stack of smoked glass lenses and a narrow shutter.
                        cub(headdress,2,-2,0,-4,6,6,3);
                        cub(headdress,5,-2,0,-5.5f,5,5,1);
                        cub(headdress,6,-2,0,-6,3,3,1);
                        cub(headdress,4,-2.8f,-1,-6.4f,1,1,1);
                        for(int n=0;n<3;n++)cub(headdress,1+n,3+n,-3-n,0,2,4,2);
                        cub(garment,7,0,0,-3,9,2,3);
                        cub(garment,3,1,1,-5,5,4,1);
                        cub(garment,6,1,1,-5.7f,3,2,1);
                    }
                    case 2->{ // Overlapping illuminated leaves close around the neck.
                        for(int c:new int[]{-1,1}){
                            cub(headdress,7,c*4,-2,0,3,7,7);
                            cub(headdress,3,c*5,-4,0,2,5,6);
                            cub(headdress,1,c*6,-5,1,1,4,4);
                            for(int n=0;n<3;n++){
                                cub(garment,n==0?7:3,c*(6-n),-2+2*n,0,4,3,10-n);
                                cub(garment,1,c*(6-n),-3+2*n,0,5,1,11-n);
                            }
                        }
                    }
                    case 3->{ // Slender bobbins and a second articulated pair of hands.
                        for(int n=0;n<5;n++){
                            int length=3+Math.abs(n-2);
                            cub(headdress,n%2==0?7:2,n*2-4,-4-length*.5f,0,1,length,1);
                            cub(headdress,6,n*2-4,-4-length,0,2,2,2);
                        }
                        for(int c:new int[]{-1,1}){
                            cub(garment,0,c*5,1,2,2,3,5);
                            cub(garment,7,c*6,3,0,3,4,2);
                            cub(garment,1,c*6,5,-2,2,2,5);
                            for(int n=0;n<3;n++)cub(garment,3,c*(5+n),5,-5,1,1,3);
                        }
                    }
                    case 4->{ // A deep bowl-shaped jaw with tiny sensory teeth.
                        cub(headdress,3,0,3,-2,12,3,9);
                        cub(headdress,5,0,2,-5.11f,10,2,3);
                        for(int n=0;n<5;n++)cub(headdress,1,-4+2*n,1.5f,-6.28f,1,2,1);
                        cub(headdress,7,0,-3,1,9,4,7);
                        cub(garment,1,0,1,-3,11,7,6);
                        cub(garment,7,0,3,-5,9,2,4);
                        cub(garment,2,4,0,-6,1,8,1);
                        cub(garment,3,4,-4,-6,3,3,1);
                    }
                    case 5->{ // Paired ear trumpets with a long coiled map.
                        for(int c:new int[]{-1,1}){
                            cub(headdress,3,c*5,-1,0,3,3,3);
                            cub(headdress,1,c*7,-3,0,3,7,5);
                            cub(headdress,7,c*8,-5,-1,4,7,6);
                            cub(headdress,5,c*8,-5,-4,2,5,1);
                            cub(headdress,6,c*8,-4,-4.7f,1,2,1);
                        }
                        cub(garment,1,0,0,-4,13,3,3);
                        for(int c:new int[]{-1,1})cub(garment,7,c*4,0,-4,2,4,4);
                    }
                    case 6->{ // Staggered mirrors suspended from a bronze frame.
                        cub(headdress,7,0,-4,1,13,1,4);
                        for(int n=0;n<3;n++){
                            int h=n==1?6:3;
                            cub(headdress,2,4*n-4,-4-h*.5f,1,3,h,2);
                            cub(headdress,6,4*n-4,-4-h*.5f,-.3f,2,h-1,1);
                        }
                        for(int n=0;n<3;n++){
                            cub(garment,7,n*3-3,1+n%2,-4,3,6-n,2);
                            cub(garment,6,n*3-3,1+n%2,-5,2,4-n,1);
                        }
                    }
                    case 7->{ // Instructor's climbing frame and knotted belay belt.
                        cub(headdress,1,0,-3,-.06f,11,4,9);
                        cub(headdress,7,0,-2,-4,14,1,5);
                        cub(headdress,2,0,-4,-5,4,3,2);
                        cub(headdress,6,0,-4,-6,2,2,1);
                        cub(garment,2,0,1,-2,12,3,6);
                        cub(garment,1,0,1,-5.24f,4,3,1);
                        for(int c:new int[]{-1,1}){
                            cub(garment,3,c*5,-3,4,2,12,2);
                            cub(garment,1,c*5,-8,5,2,2,5);
                        }
                    }
                    case 8->{ // A pressure collar and three independent gauges.
                        cub(headdress,7,0,2,0,13,2,10);
                        for(int n=0;n<3;n++){
                            cub(headdress,2,3*n-3,-1,-4,3,4,2);
                            cub(headdress,6,3*n-3,-1,-5,2,2,1);
                        }
                        cub(garment,3,0,0,-3.12f,10,9,3);
                        cub(garment,1,0,-1,-5,2,4,2);
                        for(int c:new int[]{-1,1}){
                            cub(garment,1,c*5,-2,5,3,11,4);
                            cub(garment,7,c*5,0,5,4,2,5);
                        }
                    }
                }
                ear(headdress,0,0,0,0,0,0);wing(garment,0,0,0,0,0,0);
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
            cub(f,1,0,1.7f,-3.07f,7,3,3);
            cub(f,2,0,1.3f,-4.61f,3,1,1);
            cub(f,7,0,-3,0,cook?12:10,2,8);
            if(cook){
                cub(f,1,0,-4.4f,0,9,2,7);
                cub(f,3,1,-5.6f,0,6,1,5);
            }else{
                cub(f,4,0,-4,-2,1,3,2);
                cub(f,6,0,-1.7f,-3.8f,1,2,1);
            }
            eyes(f,cook?3.2f:2.35f,-.5f,-4.15f,2);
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
        /** A six-legged pelagic shellfish. A sloped collar leads into nested
         * abdominal shields, with flexible golden filaments just behind its jaws. */
        void turbinid(){
            var thorax=box(2,13,10,15);
            cub(thorax,1,0,3.4f,-1,11,5,14);
            for(int i=0;i<4;i++)cub(thorax,4,0,5.5f,-6+3*i,8,2,2);
            frame(thorax,11,-3);
            for(int i=0;i<3;i++){
                // The rear lip of each shield overlaps a dark hinge on the next.
                var shell=cub(shape(),7,0,0,1,15-i,5,6);
                cub(shell,0,0,-2.2f,1.5f,13-i,4,6);
                cub(shell,1,0,-3.8f,2.4f,8-i,2,5);
                cub(shell,3,0,-4.9f,3.5f,4,1,4);
                cub(shell,4,0,-4.9f,5,2,1,5);
                for(int u:new int[]{-1,1}){
                    cub(shell,0,u*(7-i*.5f),2,1.4f,3,6,6);
                    cub(shell,3,u*(8.1f-i*.5f),3,2.8f,2,5,5);
                    cub(shell,7,u*(8.2f-i*.5f),1.3f,4.4f,2,3,4);
                    cub(shell,6,u*(8.65f-i*.5f),1.3f,4.5f,2,2,2);
                }
                node(body,"shield"+i,shell,0,-3.9f+i*.6f,-6+4.85f*i,.22f,0,0);
            }
            var skull=box(7,10,8,8);
            cub(skull,0,0,-2.2f,-1.2f,11,6,8);
            cub(skull,1,0,-3.6f,-3.7f,7,4,7);
            cub(skull,3,0,-5.6f,-2,3,2,8);
            cub(skull,2,0,1,-5,8,5,3);
            cub(skull,5,0,2,-6.1f,6,3,2);
            cub(skull,4,0,-.5f,-6.6f,3,2,3);
            for(int u:new int[]{-1,1}){
                cub(skull,5,u*4.2f,-1.7f,-4.95f,3,3,2);
                cub(skull,6,u*4.35f,-1.9f,-5.85f,2,1,1);
                cub(skull,0,u*5,-3.3f,-4,3,2,4);
                cub(skull,4,u*2,1,-7,1,2,1);
            }
            face(skull,.1f,-9);
            for(int u:new int[]{-1,1}){
                // The mandibles pivot apart around the cheek, not the tooth.
                var fang=cub(shape(),7,u*.5f,0,-2.3f,3,4,6);
                cub(fang,4,u*.45f,.3f,-6,2,3,4);
                cub(fang,4,-u*.7f,0,-8,3,2,2);
                cub(fang,6,-u*1.75f,-1,-8.1f,1,2,1);
                ear(fang,u*3.6f,2.6f,-2.3f,.12f,u*.08f,0);
            }
            for(int u:new int[]{-1,1}){
                var feeler=cub(shape(),4,0,0,-3.8f,1,1,9);
                cub(feeler,3,u*.5f,-.55f,-9.5f,1,1,4);
                cub(feeler,6,u*.5f,-.55f,-11.5f,1,1,1);
                ear(feeler,u*4,-3,-3,-.35f,-u*.48f,0);
            }
            for(int i=0;i<3;i++)for(int u:new int[]{-1,1}){
                var limb=cub(shape(),2,u*2,1,0,5,3,3);
                cub(limb,0,u*4.4f,2.4f,0,3,5,4);
                cub(limb,7,u*4.6f,5,-1,2,4,3);
                cub(limb,4,u*4.2f,7,-3,2,2,5);
                cub(limb,4,u*3.35f,6.25f,-5.5f,1,2,2);
                if(i==0){
                    cub(limb,0,u*4.6f,5,-4,3,3,6);
                    cub(limb,4,u*5.3f,4,-8,2,2,4);
                    cub(limb,4,u*3.4f,5,-7.75f,1,1,3);
                }
                wing(limb,u*(6.6f-i*.45f),2.5f,-5+i*4.9f,-.17f+i*.23f,u*(.13f-i*.1f),-u*.35f);
            }
            for(int i=0;i<4;i++)for(int u:new int[]{-1,1}){
                // A fan of differently sized mane strands, streaming aft.
                int length=10+2*i;
                var lock=cub(shape(),i%2==0?4:3,0,0,length*.5f,2,2,length);
                cub(lock,i%2==0?3:4,u*.5f,-.65f,length+1,1,1,5);
                wing(lock,u*(2.6f+i*1.32f),-6.25f+i*.95f,-9-i*.28f,
                        .55f-i*.21f,u*(.16f+i*.12f),u*.33f);
            }
            for(int i=0;i<6;i++){
                int w=12-i*2,h=9-i;
                var scute=cub(shape(),2,0,0,2,w,h,5);
                cub(scute,1,0,1.4f,2.5f,w-1,h-1,6);
                cub(scute,0,0,-1.15f,3,w+1,h-1,6);
                cub(scute,3,0,-h*.5f-.5f,3,Math.max(2,w-3),2,5);
                for(int u:new int[]{-1,1}){
                    cub(scute,7,u*w*.5f,-1,4,2,3,5);
                    cub(scute,i%2==0?6:4,u*(w*.5f+.45f),-1,5.7f,2,2,2);
                }
                link(scute,0,i==0?6:4.7f,i==0?-.13f:.045f);
            }
            for(int u:new int[]{-1,1}){
                var blade=cub(shape(),7,0,0,3,4,2,7);
                cub(blade,3,0,0,7,2,2,4);
                cub(blade,4,0,-.5f,10,1,1,4);
                node(tip,"rudder"+u,blade,0,0,4,.2f,u*.58f,u*.36f);
            }
        }
        /** A gliding snake with an underslung lower jaw, two mobile upper jaws
         * and a pair of pleated skin sails behind the sensory pits. */
        void crimsonjaw(){
            var neck=box(0,8,7,10);
            cub(neck,1,0,2.5f,-1,6,3,9);
            cub(neck,7,0,-3.5f,0,4,2,9);
            frame(neck,15,-6.5f);
            var skull=box(0,10,8,7);
            cub(skull,7,0,-2.6f,0,8,4,7);
            cub(skull,5,0,.9f,-3.5f,8,5,2);
            cub(skull,2,0,1,-4.15f,6,4,2);
            for(int u:new int[]{-1,1}){
                // Three black sensory pits on each cheek. Only a tiny eye remains.
                cub(skull,5,u*4.8f,-2.2f,-2.4f,1,1,1);
                for(int j=0;j<3;j++){
                    cub(skull,1,u*4.95f,1.35f-j%2,-2+2.25f*j,2,2,2);
                    cub(skull,5,u*5.87f,1.35f-j%2,-2+2.25f*j,1,1,1);
                }
            }
            face(skull,-.25f,-6);
            for(int u:new int[]{-1,1}){
                var jaw=cub(shape(),0,0,0,-3.25f,4,3,7);
                cub(jaw,3,0,-.65f,-6.2f,3,2,5);
                cub(jaw,2,-u*.55f,1,-3.6f,3,2,7);
                for(int j=0;j<3;j++)cub(jaw,4,-u*.8f,2,-2.75f-j*2,1,j==2?3:2,1);
                ear(jaw,u*2.15f,-1.5f,-2.5f,-.08f,-u*.13f,0);
            }
            var lower=cub(shape(),1,0,0,-3.5f,7,2,8);
            cub(lower,7,0,-.7f,-3.8f,5,1,7);
            cub(lower,3,0,.75f,-4,4,1,6);
            for(int u:new int[]{-1,1}){
                for(int j=0;j<3;j++)cub(lower,4,u*2.7f,-1.5f,-1.7f-j*2.3f,1,2,1);
                for(int j=0;j<4;j++)cub(lower,1,u*3.2f,1.2f,-1-j*1.7f,1,2+j%2,1);
            }
            ear(lower,0,2.45f,-2.2f,.09f,0,0);
            for(int u:new int[]{-1,1}){
                var sail=cub(shape(),7,u*3.6f,0,1,8,1,9);
                cub(sail,3,u*2,-.3f,4,5,1,10);
                cub(sail,0,u*6.7f,-.6f,-1,2,1,10);
                cub(sail,1,u*4.6f,-.6f,1,1,1,10);
                cub(sail,1,u*1.6f,-.9f,4,1,1,8);
                wing(sail,u*2,-2.4f,0,-.09f,-u*.52f,-u*.37f);
            }
            for(int i=0;i<12;i++){
                int w=Math.max(2,8-(i+1)/2),h=Math.max(2,7-i/2);
                var coil=cub(shape(),i%3==2?7:0,0,0,2.4f,w,h,6);
                cub(coil,1,0,h*.5f-.25f,2.3f,w-1,2,5);
                cub(coil,3,0,-h*.5f,3.1f,Math.max(1,w-4),2,5);
                if(i<7)for(int u:new int[]{-1,1}){
                    cub(coil,7,u*w*.5f,-1,2.2f,1,2,4);
                    cub(coil,1,u*w*.5f,.75f,3,1,1,3);
                }
                if(i==11)cub(coil,3,0,0,7.5f,1,1,7);
                link(coil,0,i==0?4.3f:4.55f,0);
                if(i<5)for(int u:new int[]{-1,1}){
                    int span=6-i;
                    var web=cub(shape(),3,u*span*.5f,0,2,span,1,6);
                    cub(web,7,u*(span-.55f),-.4f,3.4f,1,1,7);
                    node(tip,"pleat"+u,web,u*(w*.5f-1),-h*.35f,0,0,-u*.31f,-u*.54f);
                }
            }
        }
        /** A colony suspended inside two floating veils. Fine tendrils are
         * jointed below the bell; the little solid feeding bodies move inside. */
        void mist(){
            var bell=box(0,16,7,15);
            cub(bell,1,0,-3.7f,.3f,12,4,12);
            cub(bell,7,.8f,-5.75f,0,7,2,8);
            cub(bell,1,0,-.35f,0,11,6,10);
            cub(bell,3,0,1.8f,0,7,4,7);
            frame(bell,6.7f,0);
            var swarm=box(2,4,4,4);
            cub(swarm,6,0,.2f,-2,3,2,1);
            face(swarm,-.3f,-2);
            for(int i=0;i<7;i++){
                float angle=i*.897598f;
                float distance=3+i%3;
                var mote=box(i%2==0?5:2,2,3,2);
                cub(mote,6,0,-.2f,-1.05f,1,1,1);
                cub(mote,4,0,1.75f,0,1,2,1);
                ear(mote,MathHelper.sin(angle)*distance,i%3*1.5f-1,MathHelper.cos(angle)*distance+1.7f,0,-angle,0);
            }
            for(int i=0;i<10;i++){
                float angle=i*.62831855f,dx=MathHelper.sin(angle),dz=MathHelper.cos(angle);
                // Each skirting lobe is a separate translucent part with an opaque seed inside.
                var petal=cub(shape(),i%2==0?0:1,0,.5f,2.2f,6,6,6);
                cub(petal,7,0,3.3f,3.4f,5,5,5);
                cub(petal,3,0,5.75f,3.7f,4,2,4);
                cub(petal,i%3==0?6:4,.25f,4.6f,4.1f,1,2,1);
                wing(petal,dx*6.7f,-1.75f,dz*6.7f,.28f,angle,0);
                int length=6+i%4;
                var swathe=cub(shape(),i%2==0?1:7,0,length*.5f,0,i%3==0?3:2,length,2);
                cub(swathe,3,0,1,0,1,2,1);
                var stem=node(body,"strand"+i,swathe,dx*7,2,dz*7,.37f,angle,0);
                var fringe=cub(shape(),i%3==0?3:0,0,3,0,1,7,1);
                cub(fringe,i%3==0?6:1,0,6.6f,0,2,2,2);
                node(stem,"thread",fringe,0,length-.2f,0,-.5f,0,.21f);
            }
            // An off-centre internal streamer makes the drifting mass asymmetric.
            for(int i=0;i<4;i++){
                var gut=cub(shape(),3,0,2,0,4-i%3,5,3);
                cub(gut,i==3?6:4,.5f,1.9f,0,1,3,1);
                link(gut,i==0?2:3.85f,i==0?1.5f:0,i%2==0?-.12f:.2f);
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
    private void glide(float age,float speed,boolean attack,boolean stun,float bite){
        float phase=age*(.11f+speed*.06f);
        torso.pitch+=(stun?.3f:attack?-.12f:MathHelper.cos(phase)*.06f);
        torso.roll+=MathHelper.sin(phase*.63f)*.09f;
        head.yaw*=.63f;
        head.pitch*=.7f;
        for(int i=0;i<fins.size();i++){
            ModelPart limb=fins.get(i);limb.resetTransform();
            int side=(i&1)==0?-1:1;
            if(i<6){
                // The foreclaws come forward first. The two rear pairs stroke in sequence.
                float stroke=MathHelper.sin(phase*1.75f-i/2f);
                limb.pitch+=(attack && i<2?-.78f:stun?.47f:.23f*stroke);
                limb.roll+=side*(attack && i<2?-.34f:.12f*stroke);
            }else{
                float ripple=MathHelper.sin(phase*1.4f-i/2f);
                limb.pitch+=ripple*.12f;
                limb.yaw+=side*(attack?-.19f:stun?.27f:.08f*ripple);
            }
        }
        for(int i=0;i<extras.size();i++){
            ModelPart part=extras.get(i);part.resetTransform();
            int side=(i&1)==0?-1:1;
            if(i<2)part.yaw+=side*(bite*.37f-(attack?.52f:.11f+.05f*MathHelper.sin(phase)));
            else part.pitch+=.13f*MathHelper.cos(phase+i)+(attack?.22f:0);
        }
        for(int i=0;i<tail.size();i++){
            ModelPart plate=tail.get(i);plate.resetTransform();
            plate.yaw+=MathHelper.sin(phase-i*.61f)*(attack?.06f:.17f);
            plate.pitch+=MathHelper.cos(phase*.83f-i*.65f)*.074f;
        }
    }
    private void slither(float age,float speed,boolean attack,boolean stun,float bite){
        float phase=age*(.14f+speed*.065f);
        head.yaw*=.57f;
        head.pitch*=.54f;
        torso.yaw+=MathHelper.sin(phase)*.09f;
        torso.roll+=MathHelper.cos(phase)*.12f;
        float gape=(attack?.93f:.15f+.11f*MathHelper.sin(phase))*(1-bite);
        for(int i=0;i<extras.size();i++){
            ModelPart jaw=extras.get(i);jaw.resetTransform();
            if(i==2)jaw.pitch+=gape*.61f;
            else{
                jaw.pitch-=gape*.14f;
                jaw.yaw+=(i==0?1:-1)*gape*.54f;
            }
        }
        for(int i=0;i<fins.size();i++){
            ModelPart sail=fins.get(i);sail.resetTransform();
            sail.roll+=(i==0?-1:1)*(stun?-.8f:attack?-.58f:.15f*MathHelper.sin(phase*1.3f));
        }
        // Joints store relative angles. Differencing the sine wave prevents drift
        // from accumulating down a twelve-link chain, even in a tight bank.
        float lastYaw=0,lastPitch=0;
        for(int i=0;i<tail.size();i++){
            ModelPart coil=tail.get(i);coil.resetTransform();
            float azimuth=MathHelper.sin(phase-.72f*i)*(attack?.27f:.98f);
            float lift=MathHelper.cos(phase*.72f-.69f*i)*.23f;
            coil.yaw+=azimuth-lastYaw;coil.pitch+=lift-lastPitch;
            lastYaw=azimuth;lastPitch=lift;
        }
    }
    private void drift(float age,boolean attack,boolean stun){
        float phase=age*.106f, pulse=MathHelper.sin(phase);
        torso.pivotY+=.88f*pulse;
        torso.roll+=.08f*MathHelper.cos(phase*.63f);
        torso.yaw+=age*.009f;
        head.pitch*=.1f;head.yaw*=.14f;
        for(int i=0;i<extras.size();i++){
            ModelPart mote=extras.get(i);mote.resetTransform();
            mote.pivotY+=MathHelper.cos(phase*1.2f+i)*1.2f;
            mote.roll+=MathHelper.sin(phase*.92f+i)*.49f;
        }
        for(int i=0;i<fins.size();i++){
            ModelPart flap=fins.get(i),stem=stalks[i],tip=threads[i];
            flap.resetTransform();stem.resetTransform();tip.resetTransform();
            float wave=MathHelper.sin(phase+i*.62831855f);
            flap.pitch+=attack?.48f:stun?-.68f:.21f*pulse+.087f*wave;
            flap.roll+=.11f*wave;
            stem.pitch+=attack?.73f:stun?-.6f:.22f*MathHelper.cos(phase+i);
            stem.roll+=.16f*wave;
            tip.pitch+=MathHelper.sin(phase-.67f+i)*.39f-(attack?.4f:0);
            tip.roll+=MathHelper.cos(phase*.8f+i)*.23f;
        }
        for(int i=0;i<tail.size();i++){
            ModelPart core=tail.get(i);core.resetTransform();
            core.roll+=MathHelper.sin(phase-i*.91f)*.23f;
        }
    }
    /** Animate the hollow of the shell, individual tail fans and wing beats
     * from their bind positions. Never accumulate rotations across frames. */
    private void fieldMotion(boolean special,int identity,float age,float stride,float step,boolean attack,boolean stun) {
        float breath=MathHelper.sin(age*.15f);
        if(rig.equals("local")){
            boolean lower=street.pose(identity,special,head.yaw,head.pitch,age,stride,step);
            torso.visible=!lower;
            for(var foot:legs)foot.visible=!lower;
            if(lower)return;
            identity&=15;
            for(int i=0;i<extras.size();i++){
                var ear=extras.get(i);
                ear.visible=i<4?identity==0&&(i%2==0)==special:i==identity+3&&identity>0;
                if(ear.visible){
                    if(identity==8&&special)ear.pitch-=.49f;
                    else if(identity==5)ear.roll+=.12f*MathHelper.sin(age*.13f);
                    else if(special||identity==3)ear.pitch+=.12f*breath;
                }
            }
            for(int i=0;i<fins.size();i++){
                var part=fins.get(i);
                if(i<2)part.pitch+=MathHelper.cos(stride*.83f)*step*(i==0?-.67f:.67f);
                else{
                    part.resetTransform();part.visible=i==identity+1&&identity>0;
                    if(part.visible&&identity==3)part.pitch+=.26f*MathHelper.sin(age*.21f);
                    if(part.visible&&identity==8&&special)part.pitch+=.31f;
                }
            }
            torso.roll+=MathHelper.sin(stride*.83f)*step*.09f;
        }else if(rig.equals("takeguma")){
            for(int i=0;i<fins.size();i++){
                var f=fins.get(i);f.resetTransform();
                f.visible=!special || i==2;
                f.pitch+=.12f*breath+MathHelper.cos(stride*.71f+i)*step*.17f;
            }
        }else if(rig.equals("yadone")){
            for(int i=0;i<2;i++){
                var shell=fins.get(i);shell.resetTransform();
                shell.visible=(i==1)==special;
                shell.roll+=MathHelper.cos(stride*.95f)*step*.11f;
            }
        }else if(rig.equals("daiokaburi")){
            for(var leg:legs)leg.visible=!special;
            for(var t:tail)t.visible=!special;
            head.visible=!special;
            var jaw=extras.get(0);
            jaw.roll=0;
            jaw.pitch+=attack?.62f+.06f*MathHelper.sin(age*.67f):.03f*MathHelper.sin(age*.16f);
            if(special)torso.pivotY=16.43f;
            else if(attack){
                head.pitch-=.31f;
                head.pivotY-=1.8f;
                torso.roll+=MathHelper.sin(age*.94f)*.08f;
                for(var part:tail)part.yaw+=MathHelper.sin(age*.82f)*.38f;
            }
        }else if(rig.equals("inbyo")){
            for(int i=0;i<2;i++){
                var arm=fins.get(i);arm.resetTransform();
                arm.pitch+=MathHelper.sin(age*.1f+i)*.17f+MathHelper.sin(stride*.76f+i*3.14f)*step*.84f;
                if(i==0)arm.pitch-=Math.max(0,MathHelper.cos(age*.053f)-.8f)*9.5f;
            }
        }else if(rig.equals("amakagame")){
            head.visible=!special;
            torso.pivotY+=special?.93f:.06f;
            for(var t:legs)t.visible=!special;
            for(int k=0;k<fins.size();k++){
                var l=fins.get(k);l.resetTransform();
                l.pitch=(special?.25f:-1.37f)+.12f*MathHelper.sin(age*.115f+k*.8f);
            }
        }else if(rig.equals("edusan")){
            torso.roll+=.16f*MathHelper.sin(age*.065f);
            torso.pivotY+=.73f*MathHelper.sin(age*.093f);
            head.yaw*=.32f;head.pitch*=.22f;
            for(int k=0;k<fins.size();k++){
                var f=fins.get(k);f.resetTransform();
                f.roll=(k==0?-1:1)*MathHelper.sin(age*.18f)*.46f;
                extras.get(k).roll+=MathHelper.cos(age*.13f)*.32f;
            }
        }else if(rig.equals("neritantan")){
            torso.pivotY-=Math.abs(MathHelper.sin(stride*1.5f))*step*.65f;
            head.pitch+=breath*.07f;
            if(special){
                torso.pivotY+=.85f;
                head.pitch+=.39f;
                head.yaw*=.35f;
                head.pivotY+=1.12f;
                torso.roll+=.047f*MathHelper.sin(age*.48f);
            }
        }else if(rig.equals("kassyogashira")){
            for(int i=0;i<7;i++){
                var spike=fins.get(i);spike.resetTransform();
                spike.pitch+=stun?-.57f:attack?1.1f+.1f*MathHelper.sin(age*.6f+i):.13f*MathHelper.sin(age*.14f+i);
                spike.roll+=MathHelper.sin(age*.13f+i*.7f)*(attack?.09f:.17f);
            }
            for(int i=0;i<extras.size();i++)extras.get(i).yaw+=(i==0?-1:1)*(attack?.5f:-.04f);
        }else if(rig.equals("abductor")){
            for(int i=0;i<fins.size();i++){
                var rib=fins.get(i);rib.resetTransform();
                rib.roll+=(i%2==0?-1:1)*(attack?-.7f:stun?.6f:MathHelper.sin(age*.08f+i/2)*.17f);
            }
            for(int i=0;i<extras.size();i++){
                var limb=extras.get(i);limb.resetTransform();
                limb.yaw+=(i%2==0?1:-1)*(attack?.56f:MathHelper.sin(age*.11f+i)*.23f);
                limb.pitch+=attack?-.48f:breath*.16f;
            }
        }else if(one("rohana","kuongatari")){
            for(int i=0;i<fins.size();i++){
                var vane=fins.get(i);vane.resetTransform();
                vane.roll+=(i<2?-1:1)*(.12f+MathHelper.sin(age*2.11f+i*.55f)*.58f);
            }
            for(int i=0;i<legs.size();i++)legs.get(i).pitch+=MathHelper.sin(age*.55f+i)*.23f;
        }else if(one("tidebird")){
            float beat=age*.43f;
            float glide=special?.06f:.17f+.5f*Math.max(0,MathHelper.cos(age*.082f));
            torso.roll=special?.34f:breath*.07f;
            head.pitch+=special?.45f:.04f;
            for(int i=0;i<fins.size();i++){
                int side=i==0?-1:1;
                var wing=fins.get(i);wing.resetTransform();
                var wrist=wing.getChild("hand");wrist.resetTransform();
                wing.roll+=side*MathHelper.sin(beat)*glide;
                wrist.roll+=side*(MathHelper.sin(beat-.77f)*glide*.55f+.09f);
                wrist.yaw+=side*glide*MathHelper.cos(beat)*.19f;
            }
        }else if(one("sakawatari","madokajack","hammerbeak","onitsuchibashi")){
            if(rig.equals("hammerbeak")){
                extras.get(0).visible=special;
                if(special)head.pitch+=.11f;
            }
            if(rig.equals("sakawatari")&&special){
                attack=true;torso.pitch+=.34f;head.pitch+=.15f;
            }
            float speed=rig.equals("sakawatari")?.126f:rig.equals("madokajack")?.24f:.46f;
            float amp=rig.equals("sakawatari")?.3f:.64f;
            for(int i=0;i<fins.size();i++) {
                var wing=fins.get(i);wing.resetTransform();
                float sign=i==0?-1:1;
                wing.roll+=sign*(stun?.84f:attack?-.66f:MathHelper.sin(age*speed)*amp);
                wing.yaw+=sign*(attack?-.38f:.085f*MathHelper.cos(age*speed));
            }
        }else if(rig.equals("ottobasu")){
            head.pitch+=attack?-.29f:MathHelper.sin(age*.16f)*.11f;
            for(int i=0;i<legs.size();i++)legs.get(i).pitch+=MathHelper.sin(age*.18f+i*1.2f)*.18f;
        }else if(one("springfish")){
            torso.yaw+=MathHelper.sin(age*.46f)*.12f;
            for(int i=0;i<fins.size();i++){
                var fin=fins.get(i);fin.resetTransform();
                fin.roll+=(i==0?-1:1)*.35f*MathHelper.sin(age*.54f);
            }
        }else if(one("hamashirama","gankimasu")){
            torso.yaw+=MathHelper.sin(age*.22f)*.11f;
            for(int i=0;i<extras.size();i++)extras.get(i).roll+=MathHelper.sin(age*.16f+i)*.16f;
        }
    }
    @Override public ModelPart getPart(){return root;}
    @Override public void setAngles(T mob,float stride,float amplitude,float age,float yaw,float pitch){
        final boolean attack=mob instanceof Hunter h&&h.charging()||mob instanceof dev.deepwell.wild.ShellLizard l&&l.isAttacking(), stun=mob instanceof Hunter h&&h.staggered();
        boolean flier=s.flier;
        float step=stun?0:Math.min(amplitude,1);
        head.resetTransform();torso.resetTransform();
        float breath=MathHelper.sin(age*.12f);
        torso.pivotY+=breath*(flier?.75f:.14f)+(stun?1.6f:attack?-.38f:MathHelper.cos(stride*1.4f)*step*.35f);
        if(stun)torso.roll=.18f;
        head.yaw=MathHelper.clamp(yaw,-60,60)*.014f;
        head.pitch=MathHelper.clamp(pitch,-50,50)*.012f+(stun?.54f:attack?-.18f:0);
        if(rig.equals("turbinid")){glide(age,step,attack,stun,handSwingProgress);return;}
        if(rig.equals("crimsonjaw")){slither(age,step,attack,stun,handSwingProgress);return;}
        if(rig.equals("mist")){drift(age,attack,stun);return;}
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
        if(s.siteIndex()>=8)
            fieldMotion(mob instanceof dev.deepwell.wild.Resident r&&r.special(),
                    mob instanceof dev.deepwell.wild.Resident villager?villager.appearance():0,age,stride,step,attack,stun);
    }
}
