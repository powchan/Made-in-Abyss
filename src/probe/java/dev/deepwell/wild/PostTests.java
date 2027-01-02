package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.*;
import dev.deepwell.probe.Explorer;
import dev.deepwell.world.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.potion.PotionUtil;
import net.minecraft.potion.Potions;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.*;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameRules;

public final class PostTests implements FabricGameTest {
    private static void click(ServerPlayerEntity p,int slot,int button){
        p.currentScreenHandler.onSlotClick(slot,button,SlotActionType.PICKUP,p);
    }
    private static void choose(ServerPlayerEntity p,int slot){
        click(p,slot,0);p.age+=41;click(p,24,1);
    }
    private static VillageBook.Life again(ServerPlayerEntity p){
        return Folio.read(Folio.get(p.getServerWorld()).writeNbt(new NbtCompound())).village.life(p.getUuid());
    }
    private static BlockPos[] places(Landmark site){
        return new BlockPos[]{site.marker(),site.point(-5,1,-5),site.point(-5,1,5),site.point(5,1,-5),site.point(5,1,5),site.point(45,1,2)};
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="forest-spar",tickLimit=1500)
    public void nonLethalPractice(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);var site=WhitePost.site(w,false);
        Explorer.whenReady(t,w,()->{
            var spawn=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);boolean original=spawn.get();
            try(var a=new Explorer(t,"Dodge");var b=new Explorer(t,"Student")){
                var p=a.player;var q=b.player;var near=site.point(-2,1,-2);
                a.visit(w,near);b.visit(w,site.point(-3,1,-1));
                spawn.set(true,w.getServer());
                var npc=WhitePost.attend(w,false);
                t.assertTrue(npc!=null&&npc.shape()==7,"No mentor");
                a.hands(Catalog.WHISTLES.get(2),null);
                t.assertTrue(FieldPractice.whistle(p)==3,"Moon whistle");
                a.hands(Catalog.WHISTLES.get(4),null);
                t.assertTrue(FieldPractice.whistle(p)==0,"Wrong white whistle owner");
                a.hands(null,null);b.hands(null,null);
                var before=p.getHealth();var heart=npc.getHealth();
                npc.interact(p,Hand.MAIN_HAND);click(p,19,0);
                var drill=npc.lesson;
                t.assertTrue(drill!=null&&!Footwork.begin(npc,q),"Second pupil overrode lesson");
                for(int i=0;i<82;i++)drill.tick(w,npc);
                t.assertTrue(!npc.special()&&npc.lesson==drill&&p.getHealth()==before,"Failed dodge should retry without damage");
                for(int round=0;round<3;round++){
                    a.visit(w,near);
                    for(int i=0;i<40;i++)drill.tick(w,npc);
                    if(round==0)a.visit(w,site.point(1,1,-2));
                    if(round==2)a.visit(w,site.point(-3,1,0));
                    for(int i=0;i<55&&!npc.special();i++)drill.tick(w,npc);
                    t.assertTrue(npc.special(),"Missed opening "+round+" @ "+npc.getBlockPos());
                    a.visit(w,near);
                    npc.damage(w.getDamageSources().playerAttack(q),100);
                    t.assertTrue(npc.special(),"Another pupil struck for me");
                    npc.damage(w.getDamageSources().playerAttack(p),1);
                    t.assertTrue(!npc.special()&&npc.getHealth()==heart&&p.getHealth()==before,"Lesson did damage");
                }
                t.assertTrue(npc.lesson==null&&again(p).lessons()==16&&again(q).lessons()==0&&
                    FieldPractice.advice(p)==1,"Forgotten spar");
                Folio.get(w).visit(p.getUuid(),Stratum.SEA);
                t.assertTrue(FieldPractice.advice(p)==3,"Mentor ignores depth");
                t.assertTrue(Footwork.begin(npc,p),"Could not repeat");
                npc.interact(p,Hand.MAIN_HAND);
                t.assertTrue(npc.lesson==null&&again(p).training()==0,"Could not stop independently");
            }finally{spawn.set(original,w.getServer());}
            t.complete();
        },places(site));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="white-forest",tickLimit=1500)
    public void aCampBeyondTheCamp(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var site=WhitePost.site(w,false);var at=site.point(45,1,2);
        Explorer.whenReady(t,w,()->{
            var spawn=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);boolean original=spawn.get();
            try(var a=new Explorer(t,"Apprentice")){
                var p=a.player;
                a.visit(w,site.point(-2,1,-1));a.hands(null,null);
                spawn.set(true,w.getServer());
                var npc=WhitePost.attend(w,false);
                t.assertTrue(npc!=null&&npc.shape()==7&&npc==WhitePost.attend(w,false),"No instructor or duplicate");
                npc.interact(p,Hand.MAIN_HAND);
                t.assertTrue(p.currentScreenHandler instanceof ChoiceBoard,"Instructor cannot talk");
                var l=VillageBook.of(p);click(p,31,0);
                t.assertTrue(l.training()==1&&!FieldPractice.inField(p),"Starting in camp counted");
                for(var block:BlockPos.iterate(at.add(-2,-1,-2),at.add(2,4,2)))
                    w.setBlockState(block,block.getY()==at.getY()-1?Blocks.STONE.getDefaultState():Blocks.AIR.getDefaultState());
                a.visit(w,at);
                p.equipStack(EquipmentSlot.CHEST,new ItemStack(Items.IRON_CHESTPLATE));
                t.assertTrue(!FieldPractice.inField(p),"Armour ignored");
                p.getInventory().clear();
                for(int n=0;n<10;n++)p.getInventory().setStack(n,new ItemStack(Items.STRING));
                t.assertTrue(!FieldPractice.inField(p),"Heavy backpack");
                p.getInventory().clear();a.hands(Items.GLASS_BOTTLE,null);
                var cap=at.east();var stove=at.west();
                w.setBlockState(cap,Catalog.WATER_CAP.getDefaultState().with(CavePlant.RIPE,true));
                a.click(cap);
                t.assertTrue(PotionUtil.getPotion(p.getMainHandStack())==Potions.WATER&&l.lessons()==1&&!w.getBlockState(cap).get(CavePlant.RIPE),"Bad water harvest");
                w.setBlockState(stove,Catalog.POT.getDefaultState().with(PotBlock.MEAL,4));
                a.hands(Items.BOWL,null);a.click(stove);t.assertTrue(l.lessons()==3,"Serving lesson");
                p.setSneaking(true);FieldPractice.tick(p,l);
                t.assertTrue(l.lessons()==3,"Missing roof or unlit camp");
                w.setBlockState(at.up(3),Blocks.SPRUCE_PLANKS.getDefaultState());
                w.setBlockState(stove,Blocks.CAMPFIRE.getDefaultState());FieldPractice.tick(p,l);
                t.assertTrue(l.lessons()==7&&l.training()==41,"No shelter");
                p.setSneaking(false);FieldPractice.onDeath(p);
                t.assertTrue(l.training()==1&&l.lessons()==7,"Survival streak not reset");
                // Accelerate only the 12,000 one-second sampling calls. The
                // eligibility check runs every time against actual equipment.
                for(int i=0;i<11999;i++)FieldPractice.tick(p,l);
                t.assertTrue(l.training()==FieldPractice.FINISH-20,"Bad ten-day duration "+l.training());
                FieldPractice.tick(p,l);
                a.visit(w,site.point(-2,1,-1));a.hands(null,null);npc.interact(p,Hand.MAIN_HAND);click(p,31,0);
                t.assertTrue(l.training()==-1&&again(p).training()==-1&&a.count(Catalog.WHISTLES.get(2))==1
                        &&a.count(Catalog.ROPE.asItem())==24&&a.count(Catalog.DRESSING)==3,"No graduation");
                FieldPractice.claim(p);
                t.assertTrue(a.count(Catalog.WHISTLES.get(2))==1,"Second reward");
            }finally{spawn.set(original,w.getServer());}
            t.complete();
        },places(site));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="cold-room",tickLimit=1600)
    public void twoSheetsStayWithOneExplorer(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);var site=WhitePost.site(w,true);
        var left=site.point(-10,-3,0);var right=site.point(10,-3,0);
        var mark=site.point(-12,-2,0);
        Explorer.whenReady(t,w,()->{
            var spawn=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);boolean original=spawn.get();
            try(var a=new Explorer(t,"Listen");var b=new Explorer(t,"Visitor")){
                var p=a.player;var q=b.player;
                a.visit(w,left);a.hands(Items.PAPER,null);p.setSneaking(true);
                b.visit(w,right);b.hands(Items.PAPER,null);q.setSneaking(true);
                t.assertTrue(w.getBlockState(mark).isOf(Blocks.GLASS)&&w.getBlockState(site.point(12,-2,0)).isOf(Blocks.GLASS),"No glass");
                for(int i=0;i<4;i++){p.age+=20;Observation.tick(p,VillageBook.of(p));}
                p.setSneaking(false);p.age+=20;Observation.tick(p,VillageBook.of(p));p.setSneaking(true);
                for(int i=0;i<4;i++){p.age+=20;Observation.tick(p,VillageBook.of(p));}
                t.assertTrue(again(p).lessons()==0,"Recorded after an interruption");
                p.age+=20;Observation.tick(p,VillageBook.of(p));
                for(int i=0;i<5;i++){q.age+=20;Observation.tick(q,VillageBook.of(q));}
                t.assertTrue(again(p).lessons()==32&&again(q).lessons()==64&&!Observation.pair(again(p)),"Pooled notes");
                a.visit(w,right);p.setSneaking(true);
                for(int i=0;i<5;i++){p.age+=20;Observation.tick(p,VillageBook.of(p));}
                t.assertTrue(Observation.pair(again(p))&&a.count(Items.PAPER)==1,"No record or lost paper");
                p.setSneaking(false);
                spawn.set(true,w.getServer());
                var npc=WhitePost.attend(w,true);
                a.visit(w,site.point(-2,1,0));b.visit(w,site.point(-2,1,1));
                b.hands(null,null);q.setSneaking(true);
                npc.damage(w.getDamageSources().playerAttack(q),1);
                t.assertTrue(q.currentScreenHandler instanceof ChoiceBoard&&npc.bout==null,"Accidental fight");
                q.closeHandledScreen();
                npc.interact(p,Hand.MAIN_HAND);click(p,18,0);
                t.assertTrue(again(p).research()==0,"Unconfirmed notes");
                p.age+=41;click(p,24,1);
                t.assertTrue(again(p).research()==3&&again(q).research()==0&&a.count(Items.PAPER)==1
                    &&a.count(Catalog.RECORDER)==0&&!PressureBout.begin(npc,p),"Infiltration gave both rewards");
                a.hands(Catalog.SEALED,null);npc.interact(p,Hand.MAIN_HAND);click(p,22,0);
                t.assertTrue(a.count(Catalog.SEALED)==1,"Destroyed sample");
            }finally{spawn.set(original,w.getServer());}
            t.complete();
        },site.marker(),left,right,mark,site.point(12,-2,0));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="white-fortress",tickLimit=1500)
    public void twoWaysThroughTheLaboratory(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);var site=WhitePost.site(w,true);
        Explorer.whenReady(t,w,()->{
            var spawn=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);boolean original=spawn.get();
            try(var a=new Explorer(t,"Sparrow");var b=new Explorer(t,"Surge")){
                var p=a.player;var q=b.player;
                a.visit(w,site.point(-2,1,0));b.visit(w,site.point(-2,1,1));
                spawn.set(true,w.getServer());
                var npc=WhitePost.attend(w,true);
                t.assertTrue(npc!=null&&npc.shape()==8&&npc==WhitePost.attend(w,true),"No director or duplicate");
                p.setStackInHand(Hand.MAIN_HAND,FindItem.seal(Stratum.SEA,false));
                npc.interact(p,Hand.MAIN_HAND);choose(p,11);
                t.assertTrue(a.count(Catalog.SEALED)==1&&VillageBook.of(p).research()==0,"Unrecorded sample accepted");
                p.setStackInHand(Hand.MAIN_HAND,ItemTrail.dug(p,FindItem.seal(Stratum.SEA,true),site.point(20,-3,22),Stratum.SEA));
                npc.interact(p,Hand.MAIN_HAND);choose(p,11);
                t.assertTrue(a.count(Catalog.SEALED)==0&&a.count(Catalog.RECORDER)==1&&again(p).research()==1
                        &&!PressureBout.begin(npc,p),"Consultation not exclusive");
                b.hands(Items.IRON_SWORD,null);npc.interact(q,Hand.MAIN_HAND);choose(q,15);
                t.assertTrue(npc.bout!=null&&!npc.special()&&!PressureBout.begin(npc,p),"Challenge admission");
                npc.interact(q,Hand.MAIN_HAND);
                t.assertTrue(npc.bout==null&&VillageBook.of(q).research()==0,"Cannot withdraw");
                t.assertTrue(PressureBout.begin(npc,q),"No retry");
                b.visit(w,site.point(0,1,-14));npc.bout.tick(w,npc);
                t.assertTrue(npc.bout==null&&VillageBook.of(q).research()==0,"Leashing the director");
                b.visit(w,site.point(-2,1,1));
                t.assertTrue(PressureBout.begin(npc,q),"Restart after leaving");
                for(int k=0;k<30;k++){
                    npc.damage(q.getDamageSources().playerAttack(q),100);
                    npc.bout.tick(w,npc);
                }
                t.assertTrue(npc.bout!=null&&!npc.special(),"Shell breached while pressurised");
                float witness=p.getHealth();int windows=0;
                boolean last=false;
                for(int k=0;k<790&&npc.bout!=null;k++){
                    int phase=windows%3;
                    if(!npc.special()&&last)last=false;
                    if(npc.special()&&!last){
                        last=true;windows++;
                        for(int h=0;h<40;h++)npc.damage(p.getDamageSources().playerAttack(p),200);
                        t.assertTrue(npc.bout!=null,"Another player stole the challenge");
                    }
                    if(npc.special()){
                        npc.damage(q.getDamageSources().playerAttack(q),2.5f);
                    }else if(phase==0||phase==1){
                        q.setHealth(20);
                    }
                    if(npc.bout!=null)npc.bout.tick(w,npc);
                }
                t.assertTrue(npc.bout==null&&again(q).research()==2&&b.count(Catalog.RECORDER)==1&&windows>=3,
                        "No victory or skipped vents "+windows);
                t.assertTrue(p.getHealth()==witness&&VillageBook.of(p).research()==1&&a.count(Catalog.RECORDER)==1
                        &&npc.isAlive()&&!npc.special(),"Bystander or director harmed");
                t.assertTrue(!PressureBout.begin(npc,q)&&w.getBlockState(site.point(0,0,17)).isOf(Catalog.CRADLE),"Repeat or travel locked");
                System.out.println("Two independent researchers. Windows observed "+windows);
            }finally{spawn.set(original,w.getServer());}
            t.complete();
        },places(site));
    }
}
