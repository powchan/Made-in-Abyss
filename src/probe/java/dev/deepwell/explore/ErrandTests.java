package dev.deepwell.explore;

import dev.deepwell.Deepwell;
import dev.deepwell.probe.Explorer;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.*;
import net.minecraft.util.Hand;
import static dev.deepwell.explore.VillageLives.*;
import static dev.deepwell.explore.VillageBook.*;

public final class ErrandTests implements FabricGameTest {
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="wishes",tickLimit=1350)
    public void sixBodiesKeepTheirSkills(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var town=village(w);var eye=town.point(8,-9,9);var cot=town.point(-16,1,-11);
        var gate=town.point(0,1,-31);
        Explorer.whenReady(t,w,()->{
            for(int n=1;n<=6;n++)try(var a=new Explorer(t,"Wish"+n)){
                var p=a.player;var book=get(w);
                if(n==6){
                    a.visit(t.getWorld(),t.getAbsolutePos(net.minecraft.util.math.BlockPos.ORIGIN).up(4));
                    a.hands(Catalog.RECORDER,null);
                    p.setSneaking(true);p.setPitch(90);
                    t.assertTrue(a.use()&&MemoryItem.surface(p.getMainHandStack()),"No surface view");
                    p.setSneaking(false);
                }
                a.visit(w,town.point(8,-9,11));
                t.assertTrue(stay(p,eye,n),"Cannot stay "+n);
                a.visit(w,town.point(-16,1,-10));
                var life=of(p);book.choose(p.getUuid(),1,n%6+1,life.wish());
                t.assertTrue(life.work()!=life.shape()&&life.shape()==n,"Lost independent trade "+n);
                switch(n){
                    case 1 -> {
                        var sealed=FindItem.seal(dev.deepwell.world.Stratum.CITY,false,3);
                        p.setStackInHand(Hand.MAIN_HAND,sealed);var same=sealed.copy();
                        t.assertTrue(VillageWork.skill(p)&&ItemStack.areEqual(sealed,same),"Changed object inspecting it");
                        a.hands(Catalog.FRUIT,null);
                        t.assertTrue(VillageWork.skill(p)&&a.count(Catalog.FRUIT)==1,"Took fruit quoting a price");
                    }
                    case 2 -> {
                        t.assertTrue(!VillageWork.skill(p),"Interrupt without a target");
                        a.visit(w,town.point(0,1,-6));
                        var target=dev.deepwell.wild.LifeTests.windUp(t,p,town.point(2,1,-6));
                        try{
                            t.assertTrue(VillageWork.skill(p)&&!target.charging()&&target.staggered(),"Failed to guard");
                            t.assertTrue(!VillageWork.skill(p),"Second hit without another warning");
                        }finally{target.discard();}
                    }
                    case 3 -> {
                        a.hands(Items.IRON_AXE,null);var axe=p.getMainHandStack();axe.setDamage(95);
                        t.assertTrue(!VillageWork.skill(p)&&axe.getDamage()==95,"Free repair");
                        p.getInventory().setStack(12,new ItemStack(Catalog.SILK));
                        a.click(cot);press(p,1);
                        t.assertTrue(axe.getDamage()==95-axe.getMaxDamage()/6&&a.count(Catalog.SILK)==0
                            &&ItemTrail.seal(axe)!=null,"Patch did not cost one thread or preserve history");
                    }
                    case 4 -> {
                        a.hands(Items.POISONOUS_POTATO,null);
                        t.assertTrue(!VillageWork.skill(p)&&a.count(Items.POISONOUS_POTATO)==1,"No bowl");
                        p.getInventory().setStack(12,new ItemStack(Items.BOWL));
                        t.assertTrue(VillageWork.skill(p)&&a.count(Catalog.STEW)==1&&a.count(Items.BOWL)==0
                            &&a.count(Items.POISONOUS_POTATO)==0,"Failed to detox");
                    }
                    case 5 -> {
                        a.hands(null,null);
                        t.assertTrue(VillageWork.skill(p),"Could not hear gate");
                    }
                    case 6 -> {
                        var image=p.getMainHandStack();
                        var blank=new ItemStack(Catalog.RECORDER);
                        t.assertTrue(MemoryItem.surface(image)&&!VillageWork.skill(p),"Need another recorder");
                        p.getInventory().setStack(16,blank);
                        t.assertTrue(VillageWork.skill(p)&&MemoryItem.surface(blank)&&
                            Arrays.equals(MemoryItem.read(image).pixels(),MemoryItem.read(blank).pixels())&&
                            ItemTrail.seal(image).equals(ItemTrail.seal(blank))&&!VillageWork.skill(p),"Duplicated rights or erased view");
                        t.assertTrue(book.exchange(p.getUuid(),1,ItemTrail.seal(image),image)&&
                            !book.exchange(UUID.randomUUID(),1,ItemTrail.seal(blank),blank),"Sold an identical view twice");
                    }
                }
            }
            t.complete();
        },town.marker(),eye,cot,gate);
    }
    private static void press(ServerPlayerEntity p,int slot){
        p.currentScreenHandler.onButtonClick(p,slot);
    }
    private static void yes(ServerPlayerEntity p){
        p.age+=44;press(p,24+36);
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="jobs",tickLimit=1000)
    public void twoCouriersOneRealPayment(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var town=village(w);var eye=town.point(8,-9,9);var cot=town.point(-16,1,-11);
        Explorer.whenReady(t,w,()->{
            try(var a=new Explorer(t,"Maker");var b=new Explorer(t,"Moss");var c=new Explorer(t,"Ray")){
                var p=a.player;var id=p.getUuid();var book=get(w);var list=book.errands;
                a.visit(w,town.point(8,-9,11));
                t.assertTrue(stay(p,eye,3),"Not a resident");
                a.visit(w,town.point(-16,1,-10));
                b.visit(w,town.point(-15,1,-10));c.visit(w,town.point(-14,1,-10));
                a.hands(Items.IRON_AXE,null);p.getMainHandStack().setDamage(95);
                t.assertTrue(ItemTrail.inscribe(p,p.getMainHandStack()),"Unmarked reward");
                b.hands(Catalog.SILK,null);c.hands(Catalog.SILK,null);
                var proof=ItemTrail.seal(p.getMainHandStack());
                a.click(cot);press(p,17);press(p,16);
                t.assertTrue(list.find(id)==null&&a.count(Items.IRON_AXE)==1,"Deposit on preview");
                yes(p);
                var posted=list.find(id);
                t.assertTrue(posted!=null&&posted.want()==8&&!posted.delivered()&&a.count(Items.IRON_AXE)==0,"Missing deposit");
                var saved=Folio.read(Folio.get(w).writeNbt(new NbtCompound())).village.errands.find(id);
                t.assertTrue(saved!=null&&saved.parcel().getDamage()==95&&proof.equals(ItemTrail.seal(saved.parcel())),"Lost escrow data");
                t.assertTrue(!VillageWork.passOn(p,cot,identity(p)),"Left a trade on a retired life");
                t.assertTrue(!list.deliver(p,posted,b.player.getMainHandStack().copy()),"Self-payment");
                // Both see the same ready-to-comply offer. Only the first
                // server transaction may consume silk or transfer the axe.
                for(var visitor:List.of(b,c)){
                    var q=visitor.player;
                    list.browse(q,()->inside(w,q.getBlockPos()),0);press(q,9);press(q,11);
                    t.assertTrue(q.currentScreenHandler instanceof ChoiceBoard,"Lost delivery screen");
                }
                yes(b.player);yes(c.player);
                t.assertTrue(b.count(Items.IRON_AXE)==1&&b.count(Catalog.SILK)==0&&
                        c.count(Items.IRON_AXE)==0&&c.count(Catalog.SILK)==1,"Two payments or lost cargo");
                t.assertTrue(ItemTrail.desires(4,b.player.getMainHandStack())&&proof.equals(ItemTrail.seal(b.player.getMainHandStack())),
                        "Ownership history changed");
                var filled=list.find(id);
                t.assertTrue(filled.delivered()&&list.waiting()==0&&!list.collect(p,posted),"Stale cancellation");
                var saved2=Folio.read(Folio.get(w).writeNbt(new NbtCompound())).village.errands.find(id);
                t.assertTrue(saved2.delivered()&&saved2.parcel().isOf(Catalog.SILK),"Lost delivery");
                for(int n=0;n<36;n++)p.getInventory().setStack(n,new ItemStack(Items.STONE,64));
                t.assertTrue(!list.collect(p,filled)&&list.find(id)==filled,"Dropped a full-pack delivery");
                p.getInventory().clear();
                t.assertTrue(list.collect(p,filled)&&!list.collect(p,filled)&&a.count(Catalog.SILK)==1,"Collected twice");
                t.assertTrue(list.post(p,5,p.getMainHandStack().copy()),"Cannot post after collection");
                var cancelled=list.find(id);
                t.assertTrue(list.collect(p,cancelled)&&!list.collect(p,cancelled)&&a.count(Catalog.SILK)==1&&list.find(id)==null,
                        "Withdrawing an open job duplicated the reward");
            }
            t.complete();
        },town.marker(),eye,cot);
    }
}
