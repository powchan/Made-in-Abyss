package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.VillageBook;
import dev.deepwell.explore.VillageLives;
import dev.deepwell.explore.ChoiceBoard;
import dev.deepwell.explore.StandEntity;
import dev.deepwell.world.UnderMarket;
import dev.deepwell.explore.Folio;
import dev.deepwell.explore.VillageMap;
import net.minecraft.item.Items;
import net.minecraft.potion.PotionUtil;
import net.minecraft.potion.Potions;
import dev.deepwell.explore.WhistleItem;
import dev.deepwell.field.Survey;
import dev.deepwell.probe.Explorer;
import dev.deepwell.ruins.SiteUse;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.Landform;
import dev.deepwell.world.Landmark;
import dev.deepwell.world.Stratum;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.*;
import net.minecraft.util.Hand;
import net.minecraft.util.math.*;
import net.minecraft.world.GameRules;

public final class VillageTests implements FabricGameTest {
    private static Landmark village(ServerWorld w){
        long seed=Surveyor.seed(w);
        return Landmark.forCell(seed,new Landform(seed),0,0,Stratum.CITY);
    }
    private static BlockPos[] streets(Landmark s){
        var l=new ArrayList<BlockPos>();
        for(int x=-32;x<=32;x+=16)
            for(int z=-32;z<=32;z+=16)l.add(s.marker().add(x,-1,z));
        return l.toArray(BlockPos[]::new);
    }
    private static void open(TestContext t,ServerWorld w,BlockPos pos){
        t.assertTrue(!w.isAir(pos.down()) && w.getFluidState(pos.down()).isEmpty()
                && w.isAir(pos)&&w.isAir(pos.up())&&w.isAir(pos.up(2)),"Blocked village path "+pos);
        t.assertTrue(new Survey(w,pos,0).read(pos).clear(),"Field leaked through the village "+pos);
    }
    private static List<BlockPos> stairs(Landmark s){
        var path=new ArrayList<BlockPos>();
        for(int z=11;z<=20;z++)path.add(s.point(8,-9,z));
        for(int z=21;z<=24;z++)path.add(s.point(8,z-29,z));
        path.add(s.point(8,-4,25));path.add(s.point(8,-4,26));path.add(s.point(7,-4,26));
        for(int x=6;x>=2;x--)path.add(s.point(x,3-x,26));
        path.add(s.point(1,2,26));path.add(s.point(0,2,26));path.add(s.point(0,2,25));
        for(int z=24;z>=20;z--)path.add(s.point(0,27-z,z));
        return path;
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="village-lower",tickLimit=1500)
    public void marketStreetAndCabinets(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);var s=village(w);
        Explorer.whenReady(t,w,()->{
            t.assertTrue(UnderMarket.exists(w,s),"Missing lower joint");
            for(int side:new int[]{-1,1}){
                for(int i=3;i<=20;i++)open(t,w,s.point(i*side,Math.min(1,5-i),-16));
                for(int z=-15;z<=-6;z++)open(t,w,s.point(20*side,-15,z));
            }
            for(int u=-20;u<=20;u++)open(t,w,s.point(u,-15,-6));
            for(int z=-6;z<=2;z++)open(t,w,s.point(-6,-15,z));
            for(int x=-6;x>=-12;x--)open(t,w,s.point(x,-15,2));
            for(int z=3;z<=9;z++)open(t,w,s.point(-12,-15,z));
            for(int role=1;role<=6;role++){
                var pos=UnderMarket.rack(s,role);
                t.assertTrue(w.getBlockEntity(pos) instanceof StandEntity box&&box.house()==role,"Wrong booth at "+pos);
                open(t,w,pos.add(s.dx()*(role<4?2:-2),0,s.dz()*(role<4?2:-2)));
            }
            // Exact beta.6 boundary probe. An old village must not create a
            // field-free mine underneath its foundations after upgrade.
            var joint=s.point(0,-18,3);var state=w.getBlockState(joint);
            var test=s.point(0,-14,0);
            try{
                w.setBlockState(joint,Blocks.STONE.getDefaultState());
                t.assertTrue(!VillageLives.inside(w,test)&&!new Survey(w,test,0).read(test).clear(),"Protected old mine");
            }finally{w.setBlockState(joint,state);}
            t.assertTrue(VillageLives.inside(w,test)&&new Survey(w,test,0).read(test).clear(),"No cover in new street");
            try(var a=new Explorer(t,"Curator");var b=new Explorer(t,"Appraiser")){
                var ledger=VillageBook.get(w);var at=UnderMarket.rack(s,5);
                var offer=new ItemStack(Catalog.FRUIT);offer.setCustomName(net.minecraft.text.Text.literal("Basket no. 5"));
                var before=ledger.shelf(5).size();
                t.assertTrue(ledger.exchange(a.player.getUuid(),5,null,offer),"Fixture could not trade");
                Gallery.refresh(w,5);
                var stand=(StandEntity)w.getBlockEntity(at);
                t.assertTrue(stand.display().isOf(Catalog.FRUIT)&&!stand.display().hasCustomName()
                        &&stand.createNbt().contains("Preview")&&!stand.createNbt().contains("Relic"),"Case saved a transferable item");
                a.visit(w,s.point(0,-15,-4));b.visit(w,s.point(-1,-15,-4));
                a.hands(null,null);a.click(at);
                t.assertTrue(a.player.currentScreenHandler instanceof ChoiceBoard&&a.count(Catalog.FRUIT)==0,"Withdrew a gift");
                var open=a.player.currentScreenHandler;
                b.hands(Items.DIAMOND_PICKAXE,null);
                t.assertTrue(b.player.interactionManager.tryBreakBlock(at),"Couldn't dismantle a display");
                t.assertTrue(!open.canUse(a.player)&&SiteUse.balance(b.player)>=2,"Broken case stayed open or incurred no debt");
                t.assertTrue(w.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,new Box(at).expand(2),
                    e->e.getStack().isOf(Catalog.FRUIT)).isEmpty()&&ledger.shelf(5).size()==before+1,"Gift dropped");
                w.setBlockState(at,Catalog.STAND.getDefaultState());
                a.player.closeHandledScreen();
                a.player.setSneaking(true);a.click(at);a.player.setSneaking(false);
                t.assertTrue(w.getBlockEntity(at) instanceof StandEntity fixed&&fixed.house()==5&&fixed.display().isOf(Catalog.FRUIT),
                    "Repair lost a gift");
            }
            t.complete();
        },streets(s));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="village-street",tickLimit=1200)
    public void eyeAndStairs(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var s=village(w);
        var eye=s.point(8,-9,9);
        var cot=s.point(-16,1,-11);
        var lap=s.point(17,4,9);
        Explorer.whenReady(t,w,()->{
            t.assertTrue(w.getBlockState(eye).isOf(Catalog.DARK_EYE) && w.getBlockState(cot).isOf(Catalog.COCOON)
                    && w.getBlockState(lap).isOf(Catalog.LAP) && w.getBlockState(s.point(16,2,-11)).isOf(Catalog.POT),
                    "Missing village fittings");
            var path=stairs(s);
            for(var pos:path)open(t,w,pos);
            for(var pos:List.of(s.point(0,1,-32),s.point(0,-19,0),s.point(19,23,13),s.point(29,1,0),s.point(8,-12,9)))
                t.assertTrue(!new Survey(w,pos,0).read(pos).clear(),"Village extends outside its skin "+pos);
            for(int x=0;x<=16;x++) {
                open(t,w,s.point(-x,1,-10));
                open(t,w,s.point(x,1,-10));
                open(t,w,s.point(x,4,9));
            }
            for(int z=20;z<=24;z++)for(int x=-1;x<=1;x++)open(t,w,s.point(x,27-z,z));
            for(int x=2;x<=6;x++)for(int z=25;z<=27;z++)open(t,w,s.point(x,3-x,z));
            for(int z=20;z<=24;z++)for(int x=7;x<=9;x++)open(t,w,s.point(x,z-29,z));
            try(var e=new Explorer(t,"Guest");var f=new Explorer(t,"GuestTwo")){
                var p=e.player;var id=p.getUuid();var book=Folio.get(w);
                e.visit(w,s.point(-16,1,-10));f.visit(w,s.point(-15,1,-10));
                e.hands(Catalog.PEARL,null);e.click(cot);
                t.assertTrue(e.count(Catalog.PEARL)==1,"Healthy visitor charged");
                p.setHealth(9);
                book.hollow(id,true);
                e.click(cot);
                t.assertTrue(e.count(Catalog.PEARL)==0&&p.getHealth()==15&&book.hollow(id)
                        &&p.getSpawnPointPosition()==null,"Healing, humanity or respawn changed");
                book.hollow(id,false);
                SiteUse.owe(p,s.marker(),6);
                p.setHealth(9);e.hands(Catalog.PEARL,null);e.click(cot);
                t.assertTrue(e.count(Catalog.PEARL)==1&&p.getHealth()==9&&SiteUse.balance(p)==3,"Debt bypassed");
                f.player.setHealth(11);f.hands(Catalog.PEARL,null);f.click(cot);
                t.assertTrue(f.player.getHealth()==17&&f.count(Catalog.PEARL)==0,"Other guest charged for a stranger");
                e.visit(w,s.point(8,-9,10));e.click(eye);
                t.assertTrue(SiteUse.balance(p)==2&&e.count(Catalog.PEARL)==0,"No part payment");
                e.hands(Catalog.SPINE,null);e.click(eye);
                t.assertTrue(SiteUse.balance(p)==0&&e.count(Catalog.SPINE)==0,"Did not clear debt");
                e.hands(Catalog.PEARL,null);e.click(eye);
                t.assertTrue(e.count(Catalog.PEARL)==1,"Double charge");
                e.visit(w,s.point(16,4,9));
                e.hands(null,Catalog.PEARL);
                var whistle=WhistleItem.attune(p);
                p.setStackInHand(Hand.MAIN_HAND,whistle);
                e.click(lap);
                t.assertTrue(WhistleItem.polished(whistle,p)&&e.count(Catalog.PEARL)==0,"Lap rejected owner");
                // Moving an inn bed outside its room does not create a field shelter.
                var fake=s.point(-5,1,-8);
                var before=w.getBlockState(fake);
                try{
                    w.setBlockState(fake,Catalog.COCOON.getDefaultState());
                    e.visit(w,s.point(-5,1,-9));e.hands(Catalog.PEARL,null);e.click(fake);
                    t.assertTrue(e.count(Catalog.PEARL)==1&&p.getHealth()==9,"Moved berth still works");
                }finally{w.setBlockState(fake,before);}
            }
            t.complete();
        },streets(s));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="village-ascent",tickLimit=1200)
    public void aLongClimbInsideAndOutside(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var s=village(w);
        Explorer.whenReady(t,w,()->{
            var inside=new Explorer(t,"UnderEye");
            var outside=new Explorer(t,"Outside");
            var path=stairs(s);
            inside.visit(w,path.get(0));outside.visit(w,s.point(0,-9,-37));
            climb(t,w,s,path,inside,outside,0);
        },streets(s));
    }
    private static void climb(TestContext t,ServerWorld w,Landmark s,List<BlockPos> route,Explorer a,Explorer b,int step){
        if(step<route.size()){
            BlockPos next=route.get(step);
            a.visit(w,next);b.visit(w,s.point(0,next.getY()-s.y(),-37));
            t.waitAndRun(1,()->climb(t,w,s,route,a,b,step+1));
            return;
        }
        try(a;b){
            var ledger=Folio.get(w);
            var id=a.player.getUuid();
            t.assertTrue(!ledger.hollow(id)&&ledger.pass(id)==0&&a.player.isAlive(),
                    "Sixteen blocks inside inflicted the curse");
            t.assertTrue(ledger.hollow(b.player.getUuid()),"Equal unsheltered rise remained free");
        }
        t.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="personal-trail",tickLimit=650)
    public void maskOneTrail(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var table=village(w).point(-3,1,1);
        Explorer.whenReady(t,w,()->{
            var trader=(Resident)Species.site(3).type.create(w);
            try(var a=new Explorer(t,"Masked");var b=new Explorer(t,"Companion")){
                a.visit(w,table);b.visit(w,table.add(1,0,0));
                trader.refreshPositionAndAngles(table.getX()+.5,table.getY(),table.getZ()+1.5,0,0);
                a.hands(Catalog.SILK,null);
                var payment=a.player.getMainHandStack();payment.setCount(3);
                trader.interact(a.player,Hand.MAIN_HAND);
                t.assertTrue(payment.getCount()==3 && a.count(Catalog.GEBURO)==0,"Underpayment");
                payment.setCount(4);
                trader.interact(a.player,Hand.MAIN_HAND);
                t.assertTrue(a.count(Catalog.SILK)==0&&a.count(Catalog.GEBURO)==1&&
                        a.player.getMainHandStack().isOf(Catalog.GEBURO),"Tuft trade");
                t.assertTrue(!a.use()&&a.count(Catalog.GEBURO)==1,"Missing shears consumed tuft");
                a.player.setStackInHand(Hand.OFF_HAND,new ItemStack(net.minecraft.item.Items.SHEARS));
                t.assertTrue(a.use()&&a.count(Catalog.GEBURO)==0&&a.player.getOffHandStack().getDamage()==1,
                        "Cut tuft and wear shears once");
                a.player.setStackInHand(Hand.MAIN_HAND,new ItemStack(Catalog.GEBURO));
                t.assertTrue(!a.use()&&a.count(Catalog.GEBURO)==1&&a.player.getOffHandStack().getDamage()==1,
                        "Refresh must not silently consume a second tuft");
                t.assertTrue(a.player.getStatusEffect(Catalog.MASKED).getDuration()==3600&&!b.player.hasStatusEffect(Catalog.MASKED),
                        "Wrong person or duration");
                var state=Folio.get(w);
                t.assertTrue(state.pass(a.player.getUuid())==0&&!state.hollow(a.player.getUuid()),"Changed ascent rules");
                for(int kind:new int[]{1,5,7}){
                    var h=(Hunter)Species.site(kind).type.create(w);
                    try{
                        h.refreshPositionAndAngles(a.player.getX()+13,a.player.getY(),a.player.getZ(),0,0);
                        h.setTarget(a.player);
                        t.assertTrue(kind==7?h.getTarget()==a.player:h.getTarget()==null,"Wrong pursuit for "+kind);
                        h.setTarget(b.player);
                        t.assertTrue(h.getTarget()==b.player,"Lost the unmasked companion");
                        h.setTarget(null);
                        h.refreshPositionAndAngles(a.player.getX()+6,a.player.getY(),a.player.getZ(),0,0);
                        h.setTarget(a.player);
                        t.assertTrue(h.getTarget()==a.player,"Close range must still be dangerous");
                        h.setTarget(null);
                        h.refreshPositionAndAngles(a.player.getX()+13,a.player.getY(),a.player.getZ(),0,0);
                        h.setAttacker(a.player);h.setTarget(a.player);
                        t.assertTrue(h.getTarget()==a.player,"Provoked hunters cannot be blinded");
                        t.assertTrue(Shallows.allows(h,a.player),"Mask must not block actual hits");
                    }finally{h.discard();}
                }
                Deepwell.LOG.info("[TUFT] Matched personal pursuit, close contact, retaliation and unaffected wildlife");
            }finally{trader.discard();}
            t.complete();
        },table);
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="village-plans",tickLimit=1200)
    public void surveyAndProvision(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var s=village(w);
        var scale=s.point(7,1,-2);
        Explorer.whenReady(t,w,()->{
            var a=new Explorer(t,"Mapmaker");
            var b=new Explorer(t,"Thirsty");
            var cook=(Resident)Species.site(Ecology.COOK).type.create(w);
            var local=(Resident)Species.site(Ecology.LOCAL).type.create(w);
            try{
                for(int i=-64;i<64;i++){
                    var cell=Landmark.forCell(i,new Landform(i),0,0,Stratum.CITY);
                    var chart=VillageMap.sketch(cell);
                    var saved=ItemStack.fromNbt(chart.writeNbt(new net.minecraft.nbt.NbtCompound()));
                    t.assertTrue(cell.equals(VillageMap.read(saved)),"Map turn lost in transit");
                }
                var expected=List.of(Catalog.TOLL,Catalog.COCOON,Catalog.POT,Catalog.SCALE,
                        Blocks.SPRUCE_PLANKS,w.getBlockState(s.marker()).getBlock(),Catalog.LAP,Blocks.LOOM,Catalog.DARK_EYE);
                int i=0;
                for(var stop:VillageMap.STOPS){
                    var pos=s.point(stop.u(),stop.h(),stop.v());
                    t.assertTrue(w.getBlockState(pos).isOf(expected.get(i++)),stop.key()+" has "+w.getBlockState(pos));
                }
                t.assertTrue(i==9&&VillageMap.read(new ItemStack(Catalog.PLAN))==null,"Blank plan");
                a.visit(w,s.point(4,1,-2));
                a.hands(Items.PAPER,null);
                t.assertTrue(!VillageMap.copy(a.player,s.point(6,1,-2),true)&&a.count(Items.PAPER)==1,"Copied away from scales");
                a.click(scale);
                t.assertTrue(a.count(Items.PAPER)==0&&a.count(Catalog.PLAN)==1,"Map price");
                b.visit(w,s.point(4,1,-3));
                local.refreshPositionAndAngles(a.player.getX(),a.player.getY(),a.player.getZ(),0,0);
                b.hands(Items.PAPER,null);
                local.interact(b.player,Hand.MAIN_HAND);
                t.assertTrue(b.count(Items.PAPER)==0&&b.count(Catalog.PLAN)==1,"Directions from a local");
                cook.refreshPositionAndAngles(a.player.getX(),a.player.getY(),a.player.getZ(),0,0);
                a.hands(Catalog.PEARL,Items.GLASS_BOTTLE);
                cook.interact(a.player,Hand.MAIN_HAND);
                t.assertTrue(a.count(Catalog.PEARL)==0&&a.count(Catalog.FRUIT)==2&&a.count(Catalog.HERB_SOUP)==0
                        &&a.count(Items.GLASS_BOTTLE)==0&&PotionUtil.getPotion(a.player.getOffHandStack())==Potions.WATER,
                        "Expected plain water in the empty bottle");
                b.hands(Catalog.PEARL,Items.GLASS_BOTTLE);
                cook.interact(b.player,Hand.MAIN_HAND);
                t.assertTrue(b.count(Catalog.PEARL)==1&&b.count(Items.GLASS_BOTTLE)==1&&b.count(Catalog.FRUIT)==0,
                        "Restock consumed something");
                var second=(Resident)Species.site(Ecology.COOK).type.create(w);
                b.hands(Catalog.PEARL,null);
                second.interact(b.player,Hand.MAIN_HAND);
                t.assertTrue(b.count(Catalog.PEARL)==0&&b.count(Catalog.HERB_SOUP)==1,"Soup option missing");
                second.discard();
                Deepwell.LOG.info("[PLAN] Checked 128 map saves, nine stops, two sellers and shared restock");
            }finally{local.discard();cook.discard();a.close();b.close();}
            t.complete();
        },streets(s));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="lower-loan",tickLimit=1300)
    public void whenMenderDamagesMyShears(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);var s=village(w);
        Explorer.whenReady(t,w,()->{
            var spawn=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);boolean original=spawn.get();
            try(var a=new Explorer(t,"Seam");var b=new Explorer(t,"Needle")){
                var p=a.player;var id=p.getUuid();var book=VillageBook.get(w);
                var zone=new Box(s.marker()).expand(40,27,40);
                spawn.set(true,w.getServer());LowerStreet.visit(w,s);
                var tailor=w.getEntitiesByClass(Resident.class,zone,e->e.shape()==11&&e.isAlive()).get(0);
                var ledger=book.accounts;int stock=ledger.purse();
                a.visit(w,tailor.getBlockPos());a.hands(Items.SHEARS,null);
                var shears=p.getMainHandStack();int max=shears.getMaxDamage();
                var tooOld=shears.copy();tooOld.setDamage(max-6);p.setStackInHand(Hand.MAIN_HAND,tooOld);
                t.assertTrue(!ledger.lend(p,tailor,tooOld.copy())&&tooOld.getDamage()==max-6&&ledger.purse()==stock,
                    "Used up last durability");
                p.setStackInHand(Hand.MAIN_HAND,shears);
                t.assertTrue(ledger.lend(p,tailor,shears.copy())&&shears.getDamage()==2&&ledger.credit(id)==0
                    &&a.count(Catalog.SILK)==1,"New shears mishandled");
                b.visit(w,tailor.getBlockPos());b.hands(Items.SHEARS,null);
                var loan=b.player.getMainHandStack();
                loan.setDamage(max-14);
                t.assertTrue(dev.deepwell.explore.ItemTrail.inscribe(b.player,loan),"No mark");
                loan.setDamage(max-30);dev.deepwell.explore.ItemTrail.touch(b.player,loan);
                b.player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);p.setStackInHand(Hand.MAIN_HAND,loan);
                dev.deepwell.explore.ItemTrail.touch(p,loan);
                t.assertTrue(dev.deepwell.explore.Reparation.snag(loan)==4,"Repair and gift missing from valuation");
                tailor.interact(p,Hand.MAIN_HAND);
                var board=p.currentScreenHandler;
                board.onButtonClick(p,20);
                t.assertTrue(loan.getDamage()==max-30&&ledger.credit(id)==0,"Preview harmed item");
                p.age+=41;board.onButtonClick(p,60);
                t.assertTrue(loan.getDamage()==max-24&&a.count(Catalog.SILK)==2&&ledger.purse()==stock-4&&ledger.credit(id)==4
                    &&tailor.special()&&ledger.bound(w),"No consequences for the mender");
                t.assertTrue(!ledger.lend(p,tailor,loan.copy())&&ledger.credit(b.player.getUuid())==0
                    &&dev.deepwell.explore.Reparation.snag(loan)==0,"Duplicate mender charge, or wrong claimant");
                var saved=Folio.read(Folio.get(w).writeNbt(new net.minecraft.nbt.NbtCompound())).village.accounts;
                t.assertTrue(saved.purse()==stock-4&&saved.bound(w)&&saved.credit(id)==4,"Lost stock after save");
                t.assertTrue(ledger.collect(p)==4&&ledger.collect(p)==0&&a.count(Catalog.PEARL)==4,"Double collect");
                var other=b.player.getUuid();
                ledger.add(other,null,2);ledger.settle(other,2);
                t.assertTrue(ledger.purse()==stock-4,"Apology minted pearls");
                ledger.add(other,null,1);ledger.settle(other,1,true);
                t.assertTrue(ledger.purse()==stock-3,"Real settlement failed to replenish reserve");
            }finally{spawn.set(original,w.getServer());}
            t.complete();
        },streets(s));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="lower-market-traffic",tickLimit=1300)
    public void cookingTogether(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);var s=village(w);
        Explorer.whenHeld(t,w,release->{
            var rule=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);
            boolean original=rule.get();
            var zone=new Box(s.marker()).expand(42,26,42);
            var observed=new HashMap<UUID,Vec3d>();
            try(var a=new Explorer(t,"Cook");var b=new Explorer(t,"Taster")){
                for(var local:w.getEntitiesByClass(Resident.class,zone,e->e.shape()>=9&&e.isAlive()))local.discard();
                rule.set(false,w.getServer());
                t.assertTrue(!LowerStreet.visit(w,s),"Lower market ignored spawning rule");
                rule.set(true,w.getServer());
                for(int i=0;i<11;i++)LowerStreet.visit(w,s);
                var cast=w.getEntitiesByClass(Resident.class,zone,e->e.shape()>=9&&e.isAlive());
                t.assertTrue(cast.size()==4&&cast.stream().map(Resident::shape).distinct().count()==4,
                    "Lower market population "+cast.size());
                for(var local:cast)observed.put(local.getUuid(),local.getPos());
                var cook=cast.stream().filter(e->e.shape()==10).findFirst().orElseThrow();
                var book=VillageBook.get(w);
                a.visit(w,cook.getBlockPos());b.visit(w,cook.getBlockPos());
                a.hands(Catalog.MUSHROOM,null);a.player.getMainHandStack().setCount(5);b.hands(null,null);
                b.player.getHungerManager().setFoodLevel(5);
                t.assertTrue(!book.cook(b.player,true),"Served from empty pot");
                cook.interact(a.player,Hand.MAIN_HAND);
                var choice=a.player.currentScreenHandler;
                t.assertTrue(choice instanceof ChoiceBoard&&choice.onButtonClick(a.player,16)&&book.kettle()==1,
                    "Could not put a cap in through the menu");
                for(int i=0;i<3;i++)t.assertTrue(book.cook(a.player,false),"Stew not accepted");
                t.assertTrue(!book.cook(a.player,false)&&book.kettle()==-4&&a.count(Catalog.MUSHROOM)==1,"Overfilled pot");
                cook.interact(b.player,Hand.MAIN_HAND);
                t.assertTrue(b.player.currentScreenHandler.onButtonClick(b.player,16)&&book.kettle()==-3&&
                    b.player.getHungerManager().getFoodLevel()==12,"Taster couldn't share");
                b.player.getHungerManager().setFoodLevel(20);
                t.assertTrue(!book.cook(b.player,true),"Wasted food");
                b.player.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.POISON,120));
                t.assertTrue(book.cook(b.player,true)&&!b.player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.POISON),
                    "Could not treat poison at full hunger");
                for(int i=0;i<2;i++){b.player.getHungerManager().setFoodLevel(3);book.cook(b.player,true);}
                t.assertTrue(book.kettle()==0&&!book.cook(b.player,true),"Extra helping");
            }finally{rule.set(original,w.getServer());}
            t.waitAndRun(215,()->{
                try{
                    int moved=0;
                    var cast=w.getEntitiesByClass(Resident.class,zone,e->e.shape()>=9&&e.isAlive());
                    t.assertTrue(cast.size()==4,"Population changed "+cast.size());
                    for(var local:cast){
                        var from=observed.get(local.getUuid());
                        t.assertTrue(from!=null&&w.isSpaceEmpty(local.getBoundingBox())&&local.age>190&&
                            VillageLives.inside(w,local.getBlockPos()),"Missing, stuck or motionless "+local.shape());
                        if(local.getPos().distanceTo(from)>1)moved++;
                        local.discard();
                    }
                    t.assertTrue(moved>=2,"Lower street stood still "+moved);
                    t.complete();
                }finally{release.run();}
            });
        },streets(s));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="village-traffic",tickLimit=1200)
    public void aMarketForTwo(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var s=village(w);
        Explorer.whenHeld(t,w,release->{
            var a=new Explorer(t,"Walker");
            var b=new Explorer(t,"WalkerTwo");
            a.visit(w,s.point(0,1,-5));b.visit(w,s.point(1,1,-4));
            var rule=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);
            boolean original=rule.get();
            var zone=new Box(s.marker()).expand(42,26,42);
            var type=Species.site(Ecology.LOCAL).type;
            for(var old:w.getEntitiesByType(type,zone,Entity::isAlive))old.discard();
            var observed=new HashMap<UUID,Vec3d>();
            try{
                rule.set(false,w.getServer());
                t.assertTrue(!VillageWalk.populate(w,zone,s),"Disabled spawning ignored");
                rule.set(true,w.getServer());
                for(int i=0;i<12;i++)VillageWalk.populate(w,zone,s);
                var all=w.getEntitiesByType(type,zone,e->e.isAlive()&&e instanceof Resident a1&&a1.former()==null&&a1.shape()<=6);
                t.assertTrue(all.size()==VillageWalk.LIMIT,"Market population "+all.size());
                for(var entity:all)observed.put(entity.getUuid(),entity.getPos());
                var local=(Resident)all.get(0);
                a.visit(w,local.getBlockPos());a.hands(null,null);
                t.assertTrue(local.interact(a.player,Hand.MAIN_HAND).isAccepted(),"Asking directions");
                a.hands(Catalog.PEARL,null);local.interact(a.player,Hand.MAIN_HAND);
                t.assertTrue(a.count(Catalog.PEARL)==0&&a.count(Catalog.ROAST_EGG)==1,"Egg sale");
                b.visit(w,local.getBlockPos());b.hands(Catalog.PEARL,null);local.interact(b.player,Hand.MAIN_HAND);
                t.assertTrue(b.count(Catalog.PEARL)==1,"Second guest bypassed shared restock");
                a.visit(w,s.point(0,1,-5));b.visit(w,s.point(1,1,-4));
            }catch(Throwable error){a.close();b.close();throw error;}
            finally{rule.set(original,w.getServer());}
            t.waitAndRun(110,()->{
                try(a;b){
                    var locals=w.getEntitiesByType(type,zone,e->e.isAlive()&&e instanceof Resident a1&&a1.former()==null&&a1.shape()<=6);
                    int walking=0,ticking=0;
                    var report=new StringBuilder();
                    t.assertTrue(locals.size()==VillageWalk.LIMIT,"Population changed during trade");
                    for(var local:locals){
                        var originalPos=observed.get(local.getUuid());
                        t.assertTrue(originalPos!=null&&w.isSpaceEmpty(local.getBoundingBox()),"Lost or stuck pedestrian");
                        double travel=local.getPos().distanceTo(originalPos);
                        report.append(" age=").append(local.age).append(" distance=").append(Math.round(travel*10)/10.0)
                                .append(" ticking=").append(w.shouldTick(local.getBlockPos()))
                                .append(" path=").append(!local.getNavigation().isIdle());
                        if(local.age>=100)ticking++;
                        if(travel>1.5)walking++;
                        local.discard();
                    }
                    System.out.println("VillageWalk "+report);
                    t.assertTrue(ticking==VillageWalk.LIMIT&&walking>=5,"Residents stayed still "+walking+" "+report);
                }finally{release.run();}
                t.complete();
            });
        },streets(s));
    }
}
