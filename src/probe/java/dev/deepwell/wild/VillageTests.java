package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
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
            for(var pos:List.of(s.point(0,1,-32),s.point(0,-14,0),s.point(19,23,13),s.point(29,1,0),s.point(8,-12,9)))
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
                var all=w.getEntitiesByType(type,zone,Entity::isAlive);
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
                    var locals=w.getEntitiesByType(type,zone,Entity::isAlive);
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
