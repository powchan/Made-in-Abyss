package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.*;
import dev.deepwell.probe.Explorer;
import dev.deepwell.world.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.*;
import net.minecraft.util.Hand;
import net.minecraft.util.math.*;
import net.minecraft.world.GameRules;

import static dev.deepwell.explore.VillageBook.*;
import static dev.deepwell.explore.VillageLives.*;

public final class LifeTests implements FabricGameTest {
    private static BlockPos[] streets(Landmark s){
        var l=new ArrayList<BlockPos>();
        for(int x=-32;x<=32;x+=16)
            for(int z=-32;z<=32;z+=16)l.add(s.marker().add(x,-1,z));
        return l.toArray(BlockPos[]::new);
    }
    public static Hunter windUp(TestContext t,ServerPlayerEntity p,BlockPos at){
        var w=p.getServerWorld();
        var monster=(Hunter)Species.get(dev.deepwell.depth.Band.of(Stratum.RIM),4).type.create(w);
        monster.refreshPositionAndAngles(at.getX()+.5,at.getY(),at.getZ()+.5,-90,0);
        t.assertTrue(w.spawnEntity(monster),"No guard trial");
        monster.setTarget(p);
        for(int i=0;i<45&&!monster.charging();i++)monster.mobTick();
        t.assertTrue(monster.charging(),"No warning before attack");
        return monster;
    }

    private static void click(ServerPlayerEntity p,int slot,int button){
        p.currentScreenHandler.onSlotClick(slot,button,SlotActionType.PICKUP,p);
    }
    private static void confirm(ServerPlayerEntity p){
        p.age+=41;click(p,24,1);
    }
    private static void hold(ServerPlayerEntity p,ItemStack stack){p.setStackInHand(Hand.MAIN_HAND,stack);}
    private static Folio reload(ServerWorld w){return Folio.read(Folio.get(w).writeNbt(new NbtCompound()));}

    // Reuse one visitor, name, mailbox and ender chest. The game must use the
    // *life*, not the account, to address each white whistle and each former.
    private static void laterGenerations(TestContext t,ServerWorld w,Landmark site,Explorer a,ItemStack first){
        var p=a.player;
        var account=p.getUuid();
        var ids=new ArrayList<UUID>(List.of(account));
        var tokens=new ArrayList<ItemStack>(List.of(first));
        var eye=site.point(8,-9,9);
        var bed=site.point(-16,1,-11);
        p.closeHandledScreen();
        for(int shape=1;shape<=6;shape++){
            a.visit(w,site.point(8,-9,11));
            var life=of(p);
            var name=life.id();
            t.assertTrue(life.generation()==shape+1&&!ids.contains(name)&&life.losses()==0&&!life.resident(),
                    "Old identity or covenant leaked into life "+(shape+1));
            for(var token:tokens)t.assertTrue(!WhistleItem.recognizes(token,p),"Reused an old white whistle");
            var whistle=WhistleItem.attune(p);
            t.assertTrue(WhistleItem.recognizes(whistle,p),"New white whistle does not answer");
            int cost=1<<((shape-1)%5);
            t.assertTrue(sell(p,eye,cost),"A previous sale blocked the next life");
            p.getInventory().clear();
            t.assertTrue(stay(p,eye,shape),"Cannot choose body "+shape);
            a.visit(w,site.point(-16,1,-10));
            hold(p,whistle);
            t.assertTrue(!VillageWork.passOn(p,bed,ids.get(shape-1))&&resident(p),"Retired a different life");
            t.assertTrue(VillageWork.passOn(p,bed,name)&&p.getWorld()==w.getServer().getOverworld(),
                    "Handoff failed for body "+shape);
            ids.add(name);tokens.add(whistle);
            var disk=reload(w);
            var book=disk.village;
            var seats=new HashSet<Integer>();
            for(int n=0;n<ids.size();n++){
                var former=book.former(ids.get(n));
                t.assertTrue(former!=null&&former.account().equals(account)&&former.generation()==n+1
                        &&seats.add(former.seat())&&ItemStack.areEqual(tokens.get(n),former.token()),
                        "An earlier home or keepsake was overwritten, generation "+(n+1));
                if(n==0)t.assertTrue(book.shelf(-former.seat()-1).get(0).isOf(Catalog.FRUIT),"Visit gift moved");
                else t.assertTrue(former.shape()==n&&former.losses()==(1<<((n-1)%5))
                        &&book.shelf(-former.seat()-1).isEmpty(),"Mixed up prices, bodies or gifts");
            }
            t.assertTrue(book.life(account).generation()==shape+2&&!book.life(account).resident()
                    &&!ids.contains(book.life(account).id())&&disk.pending(account)==1
                    &&p.getEnderChestInventory().getStack(0).isOf(Items.EMERALD)
                    &&p.getInventory().isEmpty()&&p.getMaxHealth()==20,
                    "Account or body not restored after handoff");
        }
        // A name alone cannot identify the recipient: all seven came from
        // the same account. Number two wanted a surface recording.
        a.visit(t.getWorld(),t.getAbsolutePos(BlockPos.ORIGIN).up(5));
        a.hands(Catalog.RECORDER,null);
        p.setSneaking(true);p.setPitch(90);
        t.assertTrue(a.use()&&MemoryItem.surface(p.getMainHandStack()),"Cannot take a surface picture");
        var frame=MemoryItem.read(p.getMainHandStack());
        p.setSneaking(false);
        var recipient=(Resident)w.getEntity(Town.body(ids.get(1)));
        t.assertTrue(recipient!=null&&ids.get(1).equals(recipient.former()),"Missing second-generation villager");
        a.visit(w,recipient.getBlockPos());
        recipient.interact(p,Hand.MAIN_HAND);click(p,11,0);confirm(p);
        t.assertTrue(a.count(Catalog.RECORDER)==0&&a.count(Catalog.PEARL)==0,"Picture not left as a gift");
        var archive=reload(w).village;
        for(int n=0;n<ids.size();n++){
            var other=archive.former(ids.get(n));
            var shelf=archive.shelf(-other.seat()-1);
            if(n==0)t.assertTrue(shelf.size()==1&&shelf.get(0).isOf(Catalog.FRUIT),"First gift changed");
            else if(n==1){
                t.assertTrue(shelf.size()==1,"Wrong picture count");
                var saved=MemoryItem.read(shelf.get(0));
                t.assertTrue(saved!=null&&saved.surface()&&saved.at().equals(frame.at())
                        &&Arrays.equals(saved.pixels(),frame.pixels()),"Picture changed after reload");
            }else t.assertTrue(shelf.isEmpty(),"Picture sent to a different generation");
        }
        System.out.println("Succession: generation 8, seven distinct addresses and white whistles, fruit to 1, picture to 2");
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="life-mark",tickLimit=1200)
    public void benchConsentAndReview(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);var site=village(w);
        var desk=site.point(-14,-14,11);
        Explorer.whenReady(t,w,()->{
            try(var a=new Explorer(t,"Mender")){
                var p=a.player;a.visit(w,site.point(-14,-15,9));
                a.hands(Items.IRON_PICKAXE,null);
                t.assertTrue(w.getBlockState(desk).isOf(Catalog.BENCH),"No bench in court");
                a.click(desk);
                t.assertTrue(p.currentScreenHandler instanceof ChoiceBoard&&ItemTrail.seal(p.getMainHandStack())==null,"Tool automatically changed");
                click(p,11,0);click(p,24,1);
                t.assertTrue(ItemTrail.seal(p.getMainHandStack())==null,"No reading period");
                a.hands(Items.IRON_AXE,null);confirm(p);
                t.assertTrue(ItemTrail.seal(p.getMainHandStack())==null,"Wrong stack inscribed");
                a.click(desk);click(p,11,0);confirm(p);
                var mark=ItemTrail.seal(p.getMainHandStack());
                t.assertTrue(mark!=null,"Normal bench use cannot add a mark");
                a.click(desk);
                t.assertTrue(p.currentScreenHandler==p.playerScreenHandler&&mark.equals(ItemTrail.seal(p.getMainHandStack())),
                    "Review changed the mark or asked for another one");
            }
            t.complete();
        },streets(site));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="life-full",tickLimit=1200)
    public void fullPackNoForfeitsAndPersistentClaim(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);var site=village(w);
        var eye=site.point(8,-9,9);var bed=site.point(-16,1,-11);
        Explorer.whenReady(t,w,()->{
            try(var a=new Explorer(t,"Porter");var b=new Explorer(t,"Creditor")){
                var p=a.player;var id=p.getUuid();var debt=Reparation.get(w);
                a.visit(w,site.point(8,-9,11));b.visit(w,site.point(8,-9,12));
                var pack=p.getInventory();
                for(int i=0;i<36;i++)pack.setStack(i,new ItemStack(Items.COBBLESTONE,64));
                t.assertTrue(!sell(p,eye,HEART)&&p.getMaxHealth()==20&&!of(p).lost(HEART),"Charged for dropped payment");
                pack.setStack(13,ItemStack.EMPTY);
                t.assertTrue(sell(p,eye,HAND)&&a.count(Catalog.PEARL)==24,"Empty slot not used");
                var marked=new ItemStack(Items.DIAMOND_PICKAXE);marked.setDamage(91);
                p.setStackInHand(Hand.OFF_HAND,marked.copy());tick(p);
                t.assertTrue(p.getOffHandStack().isEmpty()&&of(p).hasReturn()&&reload(w).village.life(id).hasReturn(),
                        "Lost blocked hand on reload");
                pack.setStack(21,ItemStack.EMPTY);tick(p);tick(p);
                t.assertTrue(ItemStack.areEqual(pack.getStack(21),marked)&&!of(p).hasReturn()&&a.count(Items.DIAMOND_PICKAXE)==1,
                        "Lost or duplicated a displaced tool");
                pack.clear();
                t.assertTrue(stay(p,eye,1),"Could not pledge");
                a.visit(w,site.point(-16,1,-10));
                debt.add(id,b.player.getUuid(),3);
                a.click(bed);click(p,34,0);
                debt.add(id,b.player.getUuid(),2);confirm(p);
                t.assertTrue(of(p).resident()&&get(w).former(id)==null,"Different amount went unconfirmed");
                a.click(bed);click(p,34,0);confirm(p);
                t.assertTrue(!of(p).resident()&&of(p).generation()==2&&debt.owed(id)==5&&
                        reload(w).village.accounts.owed(id)==5&&debt.credit(b.player.getUuid())==0,"Personal claim did not follow the account");
                debt.settle(id,5);
                t.assertTrue(debt.credit(b.player.getUuid())==5&&debt.owed(id)==0,"Lost creditor after handoff");
            }
            t.complete();
        },streets(site));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="life-bargains",tickLimit=1500)
    public void permanentTradeGuards(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);var site=village(w);
        var eye=site.point(8,-9,9);
        Explorer.whenReady(t,w,()->{
            try(var a=new Explorer(t,"Seller");var b=new Explorer(t,"Witness")){
                var p=a.player;var id=p.getUuid();var ledger=Folio.get(w);
                a.visit(w,site.point(8,-9,11));b.visit(w,site.point(8,-9,12));
                a.hands(null,null);a.click(eye);
                t.assertTrue(p.currentScreenHandler instanceof ChoiceBoard,"No covenant board");
                var stale=p.currentScreenHandler;
                stale.onSlotClick(11,0,SlotActionType.QUICK_MOVE,p);
                stale.onSlotClick(11,0,SlotActionType.SWAP,p);
                click(p,11,0);click(p,24,1);
                t.assertTrue(!of(p).lost(HEART)&&a.count(Items.APPLE)==0,"Fast click or inventory replication");
                p.age+=42;click(p,24,0);
                stale.onSlotClick(24,1,SlotActionType.PICKUP,b.player);
                t.assertTrue(!of(p).lost(HEART)&&!of(b.player).lost(HEART),"Wrong button or wrong account");
                click(p,24,1);stale.onSlotClick(24,1,SlotActionType.PICKUP,p);
                t.assertTrue(of(p).lost(HEART)&&p.getMaxHealth()==16&&p.getHealth()<=16&&a.count(Catalog.PEARL)==16,"Lost hearts, wrong count or replay");
                t.assertTrue(!sell(p,eye,HEART)&&!sell(p,eye,3)&&!sell(p,eye,32),"Repeated/invalid offer");
                a.hands(null,Items.SHIELD);
                t.assertTrue(!sell(p,eye,HAND),"Off hand taken while occupied");
                a.hands(null,null);
                t.assertTrue(sell(p,eye,HAND)&&sell(p,eye,VOICE)&&sell(p,eye,EYE),"Three other prices");
                p.setStackInHand(Hand.OFF_HAND,new ItemStack(Items.SHIELD));tick(p);
                t.assertTrue(p.getOffHandStack().isEmpty()&&a.count(Items.SHIELD)==1&&mute(p)&&p.hasStatusEffect(Catalog.PLEDGE),"Price not enforced");
                ledger.identify(id,Relic.WATER_CUP);ledger.observe(id,5,true);
                t.assertTrue(sell(p,eye,MEMORY)&&ledger.known(id)==0&&!ledger.identify(id,Relic.WATER_CUP),"Lost memory restored");
                var again=reload(w);
                t.assertTrue(again.village.life(id).losses()==31&&again.village.life(b.player.getUuid()).losses()==0,"Prices mixed on save");
                a.hands(null,null);a.click(eye);click(p,30,0);a.visit(w,site.point(0,1,-6));
                confirm(p);
                t.assertTrue(!resident(p),"Remote signature");
                p.closeHandledScreen();
            }
            t.complete();
        },streets(site));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="life-balancing",tickLimit=1500)
    public void reparationBelongsToInjuredPlayer(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);var site=village(w);
        var eye=site.point(8,-9,9);var place=site.point(8,-9,11);
        Explorer.whenReady(t,w,()->{
            try(var a=new Explorer(t,"Debtor");var b=new Explorer(t,"Recipient")){
                var p=a.player;var q=b.player;
                var accounts=Reparation.get(w);var id=p.getUuid();var other=q.getUuid();
                a.visit(w,place);b.visit(w,site.point(8,-9,12));
                var legacy=dev.deepwell.ruins.TrialLedger.get(w);
                legacy.put(id,new BlockPos(0,-1500,0).asLong(),new dev.deepwell.ruins.TrialLedger.Entry(1,0,false,false));
                t.assertTrue(dev.deepwell.ruins.SiteUse.balance(p)==2&&dev.deepwell.ruins.SiteUse.balance(p)==2,"Duplicate conversion of legacy dues");
                a.hands(null,null);a.click(eye);click(p,13,0);
                t.assertTrue(accounts.owed(id)==0&&reload(w).village.life(id).apologised(),"Apology failed");
                dev.deepwell.ruins.SiteUse.owe(p,place,1);
                a.click(eye);click(p,13,0);
                t.assertTrue(accounts.owed(id)==2,"Apology repeated");
                p.closeHandledScreen();
                var strike=p.getDamageSources().playerAttack(p);
                q.age+=3;q.setAttacker(p);
                Reparation.injury(q,strike,false);Reparation.injury(q,strike,false);
                t.assertTrue(accounts.owed(id)==5&&accounts.personal(id)&&accounts.credit(other)==0,"Duplicate hit or premature compensation");
                a.hands(Catalog.PEARL,null);p.getMainHandStack().setCount(3);a.click(eye);
                var saved=reload(w).village.accounts;
                t.assertTrue(saved.credit(other)==1&&saved.owed(id)==2&&saved.owed(other)==0,"Partial compensation lost on save");
                a.hands(Catalog.SPINE,null);a.click(eye);
                t.assertTrue(accounts.credit(other)==3&&accounts.owed(id)==0&&accounts.credit(id)==0,"Debt transferred to wrong player");
                b.hands(null,null);b.click(eye);click(q,8,0);
                t.assertTrue(b.count(Catalog.PEARL)==3&&accounts.collect(q)==0&&reload(w).village.accounts.credit(other)==0,"Double settlement");
                for(int n=0;n<10;n++)dev.deepwell.ruins.SiteUse.owe(p,place,13);
                t.assertTrue(reload(w).village.accounts.owed(id)==70,"Balance truncated to six bits");
                q.age+=20;b.visit(w,site.point(0,1,-33));Reparation.injury(q,strike,false);
                t.assertTrue(accounts.owed(id)==70,"Village rule leaked outside");
            }
            t.complete();
        },streets(site));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="life-people",tickLimit=1500)
    public void distinctCollectorsAndHistories(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);var site=village(w);
        var zone=new Box(site.marker()).expand(42,26,42);
        Explorer.whenReady(t,w,()->{
            var rule=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);boolean original=rule.get();
            try(var a=new Explorer(t,"Writer");var b=new Explorer(t,"Buyer")){
                rule.set(true,w.getServer());
                var p=a.player;var q=b.player;var ledger=get(w);
                a.visit(w,site.point(0,1,-6));b.visit(w,site.point(-1,1,-6));
                for(int i=0;i<4;i++)VillageWalk.populate(w,zone,site);
                var all=w.getEntitiesByClass(Resident.class,zone,e->e.former()==null&&e.shape()>0&&e.shape()<=6);
                t.assertTrue(all.size()==6&&all.stream().map(Resident::shape).distinct().count()==6,"Incomplete street");
                var item=new ItemStack(Items.IRON_PICKAXE);item.setDamage(80);
                t.assertTrue(ItemTrail.inscribe(p,item)&&!ItemTrail.inscribe(p,item),"Tool inscription");
                item.setDamage(20);ItemTrail.touch(p,item);ItemTrail.touch(q,item);
                int bid=ItemTrail.offer(4,item);
                for(int k=0;k<10;k++){ItemTrail.touch(p,item);ItemTrail.touch(q,item);}
                t.assertTrue(bid==13&&bid==ItemTrail.offer(4,item),"Infinite gifting or forgotten repair "+bid);
                var reader=all.stream().filter(e->e.shape()==4).findFirst().orElseThrow();
                b.visit(w,reader.getBlockPos());hold(q,item);
                reader.interact(q,Hand.MAIN_HAND);click(q,11,0);
                hold(q,new ItemStack(Items.CLOCK));confirm(q);
                t.assertTrue(q.getMainHandStack().isOf(Items.CLOCK)&&!ledger.exchanged(q.getUuid(),4),"Switched gift");
                hold(q,item);var same=item.copy();
                reader.interact(q,Hand.MAIN_HAND);click(q,11,0);confirm(q);
                t.assertTrue(b.count(Catalog.PEARL)==bid&&b.count(Items.IRON_PICKAXE)==0&&ledger.exchanged(q.getUuid(),4),"No sale "+b.count(Catalog.PEARL));
                t.assertTrue(!ledger.exchange(p.getUuid(),4,ItemTrail.seal(same),same),"Duplicate sale");
                var loaded=reload(w).village;
                t.assertTrue(loaded.accepted(ItemTrail.seal(same))&&loaded.shelf(4).stream().anyMatch(v->ItemStack.areEqual(v,same)),"Lost shelf");
                var relic=ItemTrail.dug(p,FindItem.seal(Stratum.CITY,false),site.point(4,1,-5),Stratum.CITY);
                a.hands(null,null);hold(p,relic);
                t.assertTrue(StationBlock.appraise(p),"Appraise");
                var made=p.getMainHandStack();
                t.assertTrue(ItemTrail.desires(6,made)&&ItemTrail.seal(made)!=null,"Lost dig site on appraisal");
                var wh=new ItemStack(Catalog.WHISTLES.get(1));
                ItemTrail.touch(p,wh);t.assertTrue(!ItemTrail.desires(3,wh),"Sixth mistaken for seventh");
                a.visit(w,new BlockPos(1,Stratum.VORTEX.top()-3,1));ItemTrail.touch(p,wh);
                t.assertTrue(!ItemTrail.desires(3,wh),"Carried silently but counted as a call");
                hold(p,wh);p.setSneaking(true);
                t.assertTrue(a.use()&&ItemTrail.desires(3,wh),"No record of playing in layer VII");
                p.setSneaking(false);
                a.visit(t.getWorld(),t.getAbsolutePos(BlockPos.ORIGIN).up(5));
                a.hands(Catalog.RECORDER,null);
                var view=p.getMainHandStack();
                p.setSneaking(true);p.setPitch(90);
                t.assertTrue(a.use()&&MemoryItem.surface(view)&&ItemTrail.desires(1,view),"No surface picture");
                t.assertTrue(BalloonItem.small(w,view),"Recorder too big for shelf");
                a.visit(w,site.point(0,1,-6));ItemTrail.touch(p,view);ItemTrail.touch(q,view);
                t.assertTrue(BalloonItem.small(w,view),"Valid picture and journey rejected together");
                var big=view.copy();big.getOrCreateNbt().putByteArray("Extra",new byte[8193]);
                var junk=new ItemStack(Catalog.RECORDER);junk.getOrCreateNbt().putByteArray("Extra",new byte[8193]);
                t.assertTrue(!BalloonItem.small(w,big)&&!BalloonItem.small(w,junk)
                        &&!BalloonItem.small(w,new ItemStack(Items.SHULKER_BOX)),"Size or nesting bypass");
                // Both have a live price sheet before the private keepsake goes.
                var cartographer=all.stream().filter(e->e.shape()==5).findFirst().orElseThrow();
                a.visit(w,cartographer.getBlockPos());b.visit(w,cartographer.getBlockPos());
                p.setSneaking(false);q.setSneaking(false);
                hold(p,new ItemStack(Catalog.FRUIT,2));hold(q,new ItemStack(Catalog.FRUIT,2));
                int originalFruit=ledger.shelf(5).size();int coins=b.count(Catalog.PEARL);
                cartographer.interact(p,Hand.MAIN_HAND);cartographer.interact(q,Hand.MAIN_HAND);
                click(p,18,0);click(q,18,0);confirm(p);confirm(q);
                var vane=Catalog.relic(Relic.WEATHER_VANE);
                t.assertTrue(a.count(vane)==1&&b.count(vane)==0&&a.count(Catalog.FRUIT)==1&&b.count(Catalog.FRUIT)==2,
                    "Concurrent buyers lost goods or received two unique vanes");
                t.assertTrue(b.count(Catalog.PEARL)==coins&&a.count(Catalog.PEARL)==0&&ledger.exchanged(p.getUuid(),5)
                    &&!ledger.exchanged(q.getUuid(),5)&&ledger.shelf(5).size()==originalFruit+1,"Wrong trade path");
                var backup=reload(w).village;
                t.assertTrue(p.getName().getString().equals(backup.taker(5))&&
                    !backup.barter(q.getUuid(),5,q.getMainHandStack(),"Buyer"),"Reload restocked the weathervane");
                cartographer.interact(q,Hand.MAIN_HAND);click(q,11,0);confirm(q);
                t.assertTrue(b.count(Catalog.PEARL)==coins+5&&b.count(Catalog.FRUIT)==1&&
                    ledger.shelf(5).size()==originalFruit+2,"Cash fallback unavailable to second buyer");
            }finally{rule.set(original,w.getServer());}
            t.complete();
        },streets(site));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="life-succession",tickLimit=1500)
    public void permanentAddressAndSuccessor(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);var site=village(w);
        var eye=site.point(8,-9,9);var bed=site.point(-16,1,-11);
        var surface=w.getServer().getOverworld();
        Explorer.whenReady(t,w,()->{
            try(var a=new Explorer(t,"Sedge");var b=new Explorer(t,"Friend")){
                var p=a.player;var id=p.getUuid();var ledger=Folio.get(w);var book=get(w);
                a.visit(w,site.point(8,-9,11));b.visit(w,site.point(0,1,-6));
                var white=WhistleItem.attune(p);var hat=new ItemStack(Items.LEATHER_HELMET);
                ledger.identify(id,Relic.SUN_SPHERE);ledger.observe(id,17,true);
                ledger.hollow(id,true);ledger.pass(id,6);
                ledger.post(id,new ItemStack(Items.PAPER),w.getTime()+4000);
                t.assertTrue(sell(p,eye,HEART),"Partial payment before committing");
                p.getInventory().clear();a.hands(null,null);a.click(eye);click(p,30,0);confirm(p);
                t.assertTrue(resident(p)&&of(p).shape()==3&&!ledger.hollow(id)&&ledger.pass(id)==0,"Vow did not replace passive curse");
                t.assertTrue(!stay(p,eye,6)&&!sell(p,eye,EYE)&&!resident(b.player),"Irreversible or per-player invariant");
                a.visit(w,site.point(0,1,-32));tick(p);
                t.assertTrue(inside(w,p.getBlockPos()),"Escaped membrane");
                a.visit(surface,surface.getSpawnPos());tick(p);
                t.assertTrue(p.getWorld()==w&&inside(w,p.getBlockPos()),"Escaped dimension");
                a.visit(w,site.point(-16,1,-10));a.hands(Catalog.SILK,null);
                t.assertTrue(VillageWork.craft(p)&&a.count(Catalog.ROPE.asItem())==24&&!VillageWork.craft(p),"No job or no cooldown");
                book.choose(id,2,5,5);
                var snapshot=reload(w).village.life(id);
                t.assertTrue(snapshot.resident()&&snapshot.work()==5&&snapshot.home()==2&&snapshot.wish()==5&&snapshot.next()>w.getTime(),"Lost residence");
                hold(p,white);p.equipStack(EquipmentSlot.HEAD,hat);
                p.getInventory().setStack(13,new ItemStack(Items.DIAMOND));
                t.assertTrue(!VillageWork.passOn(p,bed,id)&&a.count(Items.DIAMOND)==1&&resident(p),"Deleted a backpack");
                p.getInventory().clear();hold(p,white);p.equipStack(EquipmentSlot.HEAD,hat);
                p.getEnderChestInventory().setStack(0,new ItemStack(Items.EMERALD));
                p.addExperience(120);a.click(bed);
                t.assertTrue(p.currentScreenHandler instanceof ChoiceBoard,"Missing home menu");
                click(p,34,0);
                var last=p.currentScreenHandler;confirm(p);
                var prior=book.former(id);var next=of(p);
                t.assertTrue(prior!=null&&p.getWorld()==surface&&!next.resident()&&next.generation()==2&&!next.id().equals(id),"No successor");
                t.assertTrue(p.getInventory().isEmpty()&&p.totalExperience==0&&p.experienceLevel==0&&p.getMaxHealth()==20&&p.getHealth()==20,"Body not reset");
                t.assertTrue(p.getEnderChestInventory().getStack(0).isOf(Items.EMERALD)&&ledger.pending(id)==1,"Destroyed account property");
                t.assertTrue(ledger.known(id)==0&&ledger.sightings(id).isEmpty()&&prior.identified()==1&&prior.seen()==1,"Journal leaked");
                t.assertTrue(!WhistleItem.recognizes(white,p)&&WhistleItem.recognizes(WhistleItem.attune(p),p),"Wrong whistle identity");
                t.assertTrue(ItemStack.areEqual(prior.hat(),hat)&&ItemStack.areEqual(prior.token(),white),"Lost keepsakes");
                last.onSlotClick(24,1,SlotActionType.PICKUP,p);
                t.assertTrue(!VillageWork.passOn(p,bed,id)&&of(p)==next,"Replay retired the next life");
                var npc=(Resident)w.getEntity(Town.body(id));
                t.assertTrue(npc!=null&&id.equals(npc.former())&&npc.shape()==3&&npc.getName().getString().contains(prior.name()),"Former absent");
                t.assertTrue(!Town.arrive(w,prior)&&npc.getMainHandStack().isEmpty(),"Stored possessions duplicated in actor");
                var saved=new NbtCompound();npc.writeCustomDataToNbt(saved);
                var actor=(Resident)npc.kind().type.create(w);actor.readCustomDataFromNbt(saved);
                t.assertTrue(actor.shape()==3&&id.equals(actor.former()),"Lost NPC identity");
                npc.discard();a.visit(w,site.point(0,1,-5));Town.visit(p);
                var rebuilt=(Resident)w.getEntity(Town.body(id));
                t.assertTrue(rebuilt!=null&&rebuilt!=npc&&rebuilt.former().equals(id),"Missing former on next visit");
                a.visit(w,rebuilt.getBlockPos());a.hands(Catalog.FRUIT,null);
                rebuilt.interact(p,Hand.MAIN_HAND);click(p,11,0);confirm(p);
                t.assertTrue(a.count(Catalog.FRUIT)==0&&a.count(Catalog.PEARL)==0,"Former paid for own gift");
                var after=reload(w).village;
                t.assertTrue(after.life(id).id().equals(next.id())&&after.former(id).shape()==3
                        &&ItemStack.areEqual(after.former(id).token(),white)&&after.shelf(-prior.seat()-1).get(0).isOf(Catalog.FRUIT),"Reload lost family");
                t.assertTrue(after.retire(id,id,"bad",white,hat)==null,"Identity reused");
                System.out.println("Succession: fresh life, intact house, one projection, one personal token, independent friend");
                laterGenerations(t,w,site,a,white);
            }
            t.complete();
        },streets(site));
    }
}
