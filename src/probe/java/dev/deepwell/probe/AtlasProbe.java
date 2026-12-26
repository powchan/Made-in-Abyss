package dev.deepwell.probe;

import dev.deepwell.Deepwell;
import dev.deepwell.depth.*;
import dev.deepwell.wild.*;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.*;
import dev.deepwell.client.JournalScreen;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import java.nio.file.Files;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.*;
import net.minecraft.entity.effect.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import org.lwjgl.glfw.GLFW;

/** An isolated screenshot set plus a real production atlas scan. Never bundled into the player mod. */
public final class AtlasProbe extends ClientProbe {
    private BlockPos landmark;
    private int tour;
    private int journal;
    private final List<ArmorStandEntity> display=new ArrayList<>();
    private static final boolean ONLY_HALLS=Boolean.getBoolean("deepwell.sites");
    private static final int FLOOR=274;
    private static final int BAND_SETS=Stratum.values().length*3;
    // Keep the earlier mixed groups; give the three large newcomers their own frames.
    private static final int[] SITE_START={0,3,5,6,7,Species.SITE_COUNT};
    private static final int SITE_SETS=SITE_START.length-1;
    private static int exhibitSize(int set) {
        if(set>=BAND_SETS)return SITE_START[set-BAND_SETS+1]-SITE_START[set-BAND_SETS];
        return set%3==0?4:2;
    }
    private static Species exhibitKind(int set,int n) {
        if(set>=BAND_SETS)return Species.site(SITE_START[set-BAND_SETS]+n);
        return Species.get(Band.at(set/3),(set%3==0?0:set%3==1?4:6)+n);
    }
    private final List<MobEntity> staged=new ArrayList<>();
    private int index,scanned,modelCount;
    private void exhibit(ServerPlayerEntity p,int set) {
        var w=p.getServerWorld();
        for(var e:staged)e.discard();
        staged.clear();
        var band=exhibitKind(set,0).band;
        boolean elder=exhibitSize(set)==1;
        if(set%3==0||set>=BAND_SETS) {
            for(int x=-12;x<=12;x++)for(int z=-7;z<=10;z++) {
                var pos=new BlockPos(x,FLOOR-1,z);
                boolean trim=z==-5||Math.abs(x)==8||z==2;
                BlockState ground=trim?band.state("mosaic"):z>2?band.state("planks"):band.state("tiles");
                w.setBlockState(pos,ground,Block.NOTIFY_LISTENERS);
                if(z==-5||Math.abs(x)==8&&z<2) {
                    boolean post=(x%4==0&&z==-5)||(Math.abs(x)==8&&z%5==0);
                    w.setBlockState(pos.up(),post?band.state("pillar"):band.state("bricks"),Block.NOTIFY_LISTENERS);
                    w.setBlockState(pos.up(2),post?band.state("lamp"):band.state("leaves").with(LeavesBlock.PERSISTENT,true),Block.NOTIFY_LISTENERS);
                    if(post)w.setBlockState(pos.up(3),band.state("glyph"),Block.NOTIFY_LISTENERS);
                }
                if(z==-4&&Math.abs(x)>=6)w.setBlockState(pos.up(),band.state(switch(Math.floorMod(x,3)){case 0->"berry";case 1->"cap";default->"herb";}).with(Garden.RIPE,true),Block.NOTIFY_LISTENERS);
            }
        }
        for(int n=0;n<exhibitSize(set);n++){
            var kind=exhibitKind(set,n);
            MobEntity e=kind.type.create(w);
            require(e!=null,"Missing entity "+kind.data.id());
            e.setAiDisabled(true);e.setNoGravity(true);e.setInvulnerable(true);
            double offset=n-(exhibitSize(set)-1)*.5;
            float yaw=elder?31:offset<0?-30:offset>0?30:0;
            double x=.5+offset*2.98;
            e.refreshPositionAndAngles(x,FLOOR+(kind.flier||kind.swimmer?.62:0),.5,yaw,0);
            e.setHeadYaw(yaw);e.setBodyYaw(yaw);e.setPersistent();
            require(w.spawnEntity(e),"Failed spawn "+kind.data.id());staged.add(e);
        }
        Vec3d eye=new Vec3d(.5,FLOOR+(elder?2.32:2.8),.5+(elder?5.5:5.46));
        double centre=elder?1.45:.8;
        float pitch=(float)Math.toDegrees(Math.atan2(eye.y-FLOOR-centre,eye.z-.5));
        p.teleport(w,eye.x,eye.y-p.getStandingEyeHeight(),eye.z,180,pitch);
        p.setVelocity(Vec3d.ZERO);
        p.getAbilities().flying=true;p.sendAbilitiesUpdate();
    }
    private void scene(ServerPlayerEntity p,int n) {
        for(var e:staged)e.discard();
        staged.clear();
        var w=p.getServerWorld();
        var b=Band.at(n/3);
        var l=Surveyor.plan(w,new BlockPos(0,b.layer.top(),0));
        int shot=n%3;
        BlockPos eye,look;
        landmark=shot==2?l.workbench():l.sign();
        if(shot==0) {
            eye=l.point(1,switch(b.layer){case RIM,SEA->7;case FOREST,FAULT,VORTEX->11;default->8;},3);
            look=l.point(-2,switch(b.layer){case FOREST,VORTEX->4;case FAULT->3;case SEA->-2;case RIM->0;default->2;},19);
        }else if(shot==1) {
            int h=l.stopH(0);
            // Stand inside the lane, beyond the rear wall of the first market stall.
            eye=switch (b.layer) {
                case CITY -> l.point(l.stopU(0)+3,h+3,l.stopV(0)-3);
                case SEA -> l.point(l.stopU(0),h+3,l.stopV(0)-3);
                default -> l.point(l.stopU(0),h+4,l.stopV(0)-5);
            };
            look=l.node(0);
        }else{
            eye=l.point(2,l.campHeight()+3,-73);
            look=l.workbench();
        }
        w.getChunk(eye);w.getChunk(look);w.getChunk(landmark);
        require(w.getBlockState(landmark).isOf(b.block(shot==2?"workshop":"guide")),"Missing landmark "+landmark);
        while(!w.getBlockState(eye).getCollisionShape(w,eye).isEmpty()&&eye.getY()<l.y()+20)eye=eye.up();
        Vec3d at=eye.toCenterPos(),offset=look.toCenterPos().subtract(at);
        if (shot==1) {
            var ray=new RaycastContext(at,look.toCenterPos(),RaycastContext.ShapeType.OUTLINE,
                    RaycastContext.FluidHandling.NONE,p);
            var hit=w.raycast(ray);
            require(hit.getType()==net.minecraft.util.hit.HitResult.Type.BLOCK && hit.getBlockPos().equals(look),
                    "Obstructed rune photo in "+b.layer+" at "+hit.getBlockPos());
            Deepwell.LOG.info("[PLAYTEST] first rune visible in {}",b.layer);
        }
        float yaw=(float)Math.toDegrees(Math.atan2(-offset.x,offset.z));
        float pitch=(float)Math.toDegrees(Math.atan2(-offset.y,offset.horizontalLength()));
        p.teleport(w,at.x,at.y-p.getStandingEyeHeight(),at.z,yaw,pitch);
        p.setVelocity(Vec3d.ZERO);
        p.getAbilities().flying=true;p.sendAbilitiesUpdate();
    }
    private void equipment(ServerPlayerEntity p){
        var w=p.getServerWorld();
        for(int i=0;i<7;i++) {
            var b=Band.at(i); int x=(i-3)*2;
            for(int u=x-1;u<=x;u++)for(int z=-3;z<5;z++) {
                w.setBlockState(new BlockPos(u,FLOOR-1,z),b.state("tiles"),Block.NOTIFY_LISTENERS);
                if(z==-3)for(int h=0;h<4;h++)
                    w.setBlockState(new BlockPos(u,FLOOR+h,z),b.state(h==0?"bricks":h==3?"glyph":"planks"),Block.NOTIFY_LISTENERS);
            }
            var stand=new ArmorStandEntity(w,x,FLOOR,.5);
            stand.setInvulnerable(true);stand.setNoGravity(true);
            for(var type:ArmorItem.Type.values())
                stand.equipStack(type.getEquipmentSlot(),b.stack(type.name().toLowerCase(Locale.ROOT),1));
            require(w.spawnEntity(stand),"Cannot show armor "+i);display.add(stand);
        }
        p.teleport(w,0,FLOOR+2.1-p.getStandingEyeHeight(),6.6,180,10);
        p.setVelocity(Vec3d.ZERO);p.getAbilities().flying=true;p.sendAbilitiesUpdate();
        p.setStackInHand(Hand.MAIN_HAND,new ItemStack(FieldJournal.BOOK));p.playerScreenHandler.sendContentUpdates();
    }
    private void models(MinecraftClient mc) {
        var manager=mc.getBakedModelManager();var missing=manager.getMissingModel();
        require(mc.getItemRenderer().getModels().getModel(Band.CHART)!=missing,"Missing chart");modelCount++;
        require(mc.getItemRenderer().getModels().getModel(FieldJournal.BOOK)!=missing,"Missing field guide");modelCount++;
        for(int i=0;i<7;i++){
            var b=Band.at(i);
            for(int uv=1;uv<=2;uv++){
                require(mc.getResourceManager().getResource(Deepwell.id("textures/models/armor/"+b.layer.id+"_layer_"+uv+".png")).isPresent(),"Missing worn armor");
            }
            for(var pair:b.blocks().entrySet())for(var state:pair.getValue().getStateManager().getStates()){
                require(mc.getBlockRenderManager().getModel(state)!=missing,"Unbaked "+state);
                modelCount++;
            }
            for(var pair:b.items().entrySet()) {
                var item=pair.getValue();
                require(mc.getItemRenderer().getModels().getModel(item)!=missing,"Bad item "+b.id(pair.getKey()));
                modelCount++;
            }
        }
    }
    @Override protected void step(MinecraftClient mc) throws Exception {
        if(phase<5){super.step(mc);return;}
        if(phase==10){
            if(!(mc.currentScreen instanceof JournalScreen book))return;
            require(book.index()==journal,"Journal opened entry "+book.index()+" instead of "+journal);
            if(journal==0||journal%9==8||journal>=66)photo(mc,"journal-"+journal);
            if(journal==72) {
                require(book.keyPressed(GLFW.GLFW_KEY_UP,0,0) && book.index()==74,"Last chapter wrapped to a blank row");
                require(book.keyPressed(GLFW.GLFW_KEY_DOWN,0,0) && book.index()==72,"Cannot return to first row");
                require(book.keyPressed(GLFW.GLFW_KEY_RIGHT,0,0) && book.index()==0,"Last chapter did not wrap");
                require(book.keyPressed(GLFW.GLFW_KEY_LEFT,0,0) && book.index()==72,"Last chapter unreachable from first");
            }
            if(++journal<FieldJournal.COUNT){
                if(journal==72)require(book.keyPressed(GLFW.GLFW_KEY_RIGHT,0,0),"Cannot open new chapter");
                else if(journal>72)require(book.keyPressed(GLFW.GLFW_KEY_DOWN,0,0),"Cannot open new journal entry");
                else book.select(journal/9,journal%9);
                frame=0;wait=3;return;
            }
            book.close();
            Files.writeString(results.resolve("PASS.txt"),"Star Compass and first-layer landing, "+modelCount+" baked block states/items, "+scanned+" staged animals, seven natural halls, rune platforms and workshops, seven worn armor sets, "+FieldJournal.COUNT+" journal entries through the real item.");
            stop=true;mc.scheduleStop();return;
        }
        if(mc.player==null||mc.world==null||mc.currentScreen!=null||mc.getOverlay()!=null||!Deepwell.inside(mc.world))return;
        if(phase==5){
            models(mc);
            mc.options.hudHidden=true;
            server(mc,p->{
                p.changeGameMode(GameMode.CREATIVE);
                p.getServer().setDifficulty(Difficulty.NORMAL,true);
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION,12000,0,false,false,false));
                p.setStackInHand(Hand.OFF_HAND,ItemStack.EMPTY);p.playerScreenHandler.sendContentUpdates();
                if(ONLY_HALLS)scene(p,0);else exhibit(p,0);
            });
            if(ONLY_HALLS)phase=6;
            next(56);return;
        }
        if(phase==6) {
            Set<Species> shown=new HashSet<>();
            for(var e:mc.world.getEntities())if(e instanceof Resident||e instanceof Hunter) {
                if(Math.abs(e.getY()-FLOOR)>2)continue;
                require(mc.getEntityRenderDispatcher().getRenderer(e)!=null,"Renderer missing");
                for(int n=0;n<exhibitSize(index);n++)
                    if(e.getType()==exhibitKind(index,n).type)shown.add(exhibitKind(index,n));
            }
            if(shown.size()!=exhibitSize(index))return;
            scanned+=shown.size();
            photo(mc,index>=BAND_SETS?"site-fauna-"+(index-BAND_SETS+1):String.format("fauna-%d-%d",index/3+1,index%3+1));
            index++;
            if(index<BAND_SETS+SITE_SETS){server(mc,p->exhibit(p,index));wait=index%3==0?26:18;frame=0;return;}
            require(scanned==Stratum.values().length*8+Species.SITE_COUNT,"Missing staged species");
            server(mc,p->scene(p,0));
            next(52);return;
        }
        if(phase==7) {
            var b=Band.at(tour/3);
            if(!mc.world.getBlockState(landmark).isOf(b.block(tour%3==2?"workshop":"guide")))return;
            photo(mc,(tour%3==2?"post-":tour%3==1?"node-":"hall-")+(tour/3+1));
            if(++tour<21){server(mc,p->scene(p,tour));wait=tour%3==1?27:45;frame=0;return;}
            server(mc,this::equipment);next(47);return;
        }
        if(phase==8){
            if(!mc.player.getMainHandStack().isOf(FieldJournal.BOOK))return;
            int n=0;
            for(var e:mc.world.getEntities())if(e instanceof ArmorStandEntity s&&s.getBlockY()==FLOOR&&!s.getEquippedStack(EquipmentSlot.HEAD).isEmpty())n++;
            if(n!=7)return;
            photo(mc,"seven-sets");mc.options.hudHidden=false;
            next(12);return;
        }
        if(phase==9) {
            mc.interactionManager.interactItem(mc.player,Hand.MAIN_HAND);
            next(22);
        }
    }
}
