package dev.deepwell.explore;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.probe.Explorer;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.*;
import net.minecraft.item.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.test.*;
import net.minecraft.util.math.BlockPos;

public final class FiresideTests implements FabricGameTest {
    static void expect(ServerWorld w,BlockState state,Item... items){
        var need=new ArrayList<>(Arrays.asList(items));
        for(var stack:Block.getDroppedStacks(state,w,new BlockPos(7,100,7),null)){
            for(int i=0;i<stack.getCount();i++)if(!need.remove(stack.getItem()))
                throw new AssertionError("Extra loot "+stack+" from "+state);
        }
        if(!need.isEmpty())throw new AssertionError("Lost "+need+" from "+state);
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="dry-roost")
    public void noDoubleDrops(TestContext t){
        var w=t.getWorld();
        var nest=Catalog.BEAK_NEST.asItem();
        var skull=Catalog.BEAK_SKULL.asItem();
        var nugget=Items.GOLD_NUGGET;
        expect(w,Catalog.BEAK_NEST.getDefaultState(),nest);
        expect(w,BeakNest.wild(),nest,Content.ECHO);
        expect(w,Catalog.BEAK_NEST.getDefaultState().with(BeakNest.GLINT,true),nest,nugget);
        expect(w,BeakNest.wild().with(BeakNest.GLINT,true),nest,nugget,Content.ECHO);
        var kettle=Catalog.POT.getDefaultState();
        for(int n=7;n<=10;n++){
            var inputs=new ArrayList<>(List.of(Catalog.POT.asItem(),Catalog.TROUT,Catalog.SPICE));
            if(n>=9)inputs.add(Catalog.MISO);
            if(n==10)inputs.add(Catalog.SAINONA.asItem());
            expect(w,kettle.with(PotBlock.MEAL,n),inputs.toArray(Item[]::new));
        }
        var s=Catalog.BEAK_SKULL.getDefaultState();
        expect(w,s,skull);
        expect(w,s.with(BeakSkull.MEAL,1),skull,Catalog.TROUT,Items.WHEAT);
        expect(w,s.with(BeakSkull.MEAL,2),skull,Catalog.POULTRY);
        expect(w,s.with(BeakSkull.MEAL,3),skull,Catalog.HAMA,Catalog.SALT);
        expect(w,s.with(BeakSkull.MEAL,4),skull,Catalog.FRIED_TROUT);
        expect(w,s.with(BeakSkull.MEAL,5),skull,Catalog.ROAST_BIRD);
        expect(w,s.with(BeakSkull.MEAL,6),skull,Catalog.SASHIMI,Catalog.SASHIMI);
        t.complete();
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="old-altar",tickLimit=920)
    public void crystalCanBeTakenOnlyOnce(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var seed=dev.deepwell.ruins.Surveyor.seed(w);
        var f=dev.deepwell.world.Landmark.forCell(seed,new dev.deepwell.world.Landform(seed),0,0,dev.deepwell.world.Stratum.SEA);
        var p=f.point(9,-3,-3);
        var base=f.point(9,-4,-3);
        var wet=f.point(12,-3,-3);
        var floor=dev.deepwell.depth.Band.of(dev.deepwell.world.Stratum.SEA).block("tiles");
        Explorer.whenReady(t,w,()->{
            var original=w.getBlockState(p);
            var stone=w.getBlockState(base);
            var side=w.getBlockState(wet);
            var block=(OldPaving)Catalog.PAVING;
            t.assertTrue(original.isOf(block)&&stone.isOf(floor),"Lost the old crystal patch");
            try(var a=new Explorer(t,"Cleaner");var b=new Explorer(t,"Helper")){
                a.visit(w,f.point(10,-3,-3));b.visit(w,f.point(10,-3,-2));
                a.hands(null,null);b.hands(null,null);
                var full=block.getDefaultState().with(OldPaving.MEND,3);
                var empty=block.getDefaultState();
                expect(w,full,block.asItem(),Catalog.PRISM.asItem());
                expect(w,empty,block.asItem());
                expect(w,Catalog.PRISM.getDefaultState(),Catalog.PRISM.asItem());
                w.setBlockState(p,full);
                a.click(p);b.click(p);
                t.assertTrue(a.count(Catalog.PRISM.asItem())==1&&b.count(Catalog.PRISM.asItem())==0,"Double collection");
                t.assertTrue(w.getBlockState(p).equals(empty),"Missing split after collection");
                w.setBlockState(base,Blocks.POLISHED_DEEPSLATE.getDefaultState());
                block.randomTick(empty,w,p,w.random);
                t.assertTrue(w.getBlockState(p).equals(empty),"Grew on ordinary rock");
                w.setBlockState(base,stone);
                for(int n=0;n<=3;n++){
                    var state=w.getBlockState(p);
                    t.assertTrue(state.get(OldPaving.MEND)==n&&block.getComparatorOutput(state,w,p)==n*5,"Paving stage "+n);
                    block.randomTick(state,w,p,w.random);
                }
                t.assertTrue(w.getBlockState(p).equals(full)&&w.getBlockState(wet).equals(side),"Changed the gallery");
                w.setBlockState(p,Blocks.OAK_PLANKS.getDefaultState());
                block.randomTick(empty,w,p,w.random);
                t.assertTrue(w.getBlockState(p).isOf(Blocks.OAK_PLANKS),"Rebuilt over a player's block");
                Deepwell.LOG.info("[ALTAR] stages 0/5/10/15, one cluster for two users, no changes in the gallery or to a player replacement");
            }finally{
                w.setBlockState(base,stone);w.setBlockState(p,original);
            }
            t.complete();
        },p,base,wet,f.point(10,-3,-3),f.point(10,-3,-2));
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="mill-sails",tickLimit=600)
    public void brakeAcrossSeam(TestContext t){
        var w=t.getWorld();
        var axis=new BlockPos(1727,126,1848);
        Explorer.whenReady(t,w,()->{
            var a=new Explorer(t,"Miller");
            try{
                w.setBlockState(axis.south(2).down(),Blocks.STONE.getDefaultState());
                a.visit(w,axis.south(2));
                a.hands(null,null);
                var state=Catalog.MILL.getDefaultState();
                w.setBlockState(axis,state);
                var spindle=(MillSpindle)w.getBlockEntity(axis);
                t.assertTrue(spindle!=null&&spindle.visibleSails(),"Missing wheel across seam");
                a.click(axis);
                t.assertTrue(w.getBlockState(axis).get(Properties.LOCKED),"Brake");
                var rim=axis.east(5).up(1);
                w.setBlockState(rim,Blocks.STONE.getDefaultState());
                a.click(axis);
                t.assertTrue(w.getBlockState(axis).get(Properties.LOCKED)&&!MillAxle.room(w,axis,state),"Obstruction");
                w.setBlockState(rim,Blocks.AIR.getDefaultState());
                w.setBlockState(axis.east(5).up(5),Blocks.STONE.getDefaultState());
                a.click(axis);
                t.assertTrue(!w.getBlockState(axis).get(Properties.LOCKED)&&MillAxle.room(w,axis,state),"Off-disc corner");
                expect(w,state.with(Properties.LOCKED,true),Catalog.MILL.asItem());
                Deepwell.LOG.info("[MILL] Axle, brake, partial obstruction, clear corner and drop");
            }finally{a.close();}
            t.complete();
        },axis,axis.east(5));
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="river-soup",tickLimit=960)
    public void riverSupper(TestContext t){
        var w=t.getWorld();
        var heat=new BlockPos(1763,120,1847);
        var pot=heat.up();var flower=heat.east();var herb=heat.west();
        Explorer.whenHeld(t,w,release->{
            var a=new Explorer(t,"Fisher");
            Runnable done=()->{a.close();release.run();};
            try{
                for(var p:BlockPos.iterate(heat.add(-2,-1,-2),heat.add(2,-1,3)))
                    w.setBlockState(p,Blocks.STONE.getDefaultState());
                a.visit(w,heat.south(2));
                w.setBlockState(heat,Catalog.HEATER.getDefaultState().with(HeatStone.ON,true));
                w.setBlockState(pot,Catalog.POT.getDefaultState());
                w.setBlockState(flower,Catalog.FLOWER.getDefaultState().with(CavePlant.RIPE,true));
                w.setBlockState(herb,Catalog.SAINONA.getDefaultState().with(CavePlant.RIPE,true));
                a.hands(null,null);a.click(herb);
                a.player.getInventory().selectedSlot=6;
                a.click(flower);
                t.assertTrue(!w.getBlockState(herb).get(CavePlant.RIPE)&&!w.getBlockState(flower).get(CavePlant.RIPE)
                        &&a.count(Catalog.SAINONA.asItem())==1&&a.count(Catalog.SPICE)==1
                        &&a.count(Catalog.FLOWER.asItem())==1,"Missing harvest");
                a.player.getInventory().clear();
                a.hands(Catalog.TROUT,Items.WHEAT);a.click(pot);
                t.assertTrue(a.count(Catalog.TROUT)==1&&a.count(Items.WHEAT)==1,"Wrong pairing");
                a.hands(Catalog.TROUT,Catalog.SPICE);a.click(pot);
                t.assertTrue(a.count(Catalog.TROUT)==0&&a.count(Catalog.SPICE)==0,"Wrong quantity");
                a.click(heat);
                t.createTimedTaskRunner().expectMinDurationAndRun(166,()->{
                    t.assertTrue(w.getBlockState(pot).get(PotBlock.MEAL)==7,"Cold stock boiled");
                    a.click(heat);
                }).expectMinDurationAndRun(169,()->{
                    try{
                        t.assertTrue(w.getBlockState(pot).get(PotBlock.MEAL)==8,"Did not simmer");
                        a.click(heat);a.hands(Catalog.MISO,null);a.click(pot);
                        t.assertTrue(a.count(Catalog.MISO)==1,"Cold miso");
                        a.hands(null,null);a.click(heat);a.hands(Catalog.MISO,null);a.click(pot);
                        t.assertTrue(a.count(Catalog.MISO)==0&&w.getBlockState(pot).get(PotBlock.MEAL)==9,"No miso");
                        a.hands(Catalog.SAINONA.asItem(),null);a.click(pot);
                        t.assertTrue(a.count(Catalog.SAINONA.asItem())==1,"Cooked herb");
                        a.hands(null,null);a.click(heat);a.hands(Catalog.SAINONA.asItem(),null);a.click(pot);
                        t.assertTrue(w.getBlockState(pot).get(PotBlock.MEAL)==10&&a.count(Catalog.SAINONA.asItem())==0,"Finish");
                        a.hands(Items.BOWL,null);a.click(pot);
                        a.player.getInventory().selectedSlot=8;a.hands(Items.BOWL,null);a.click(pot);
                        t.assertTrue(a.count(Catalog.RIKO_SOUP)==1&&a.count(Catalog.LIVER)==1&&a.count(Items.BOWL)==1,"Lost or duplicate");
                        Deepwell.LOG.info("[SOUP] Picked fruit and herb, cooled, resumed, dissolved miso, finished off heat. One bowl and one liver");
                    }finally{done.run();}
                    t.complete();
                });
            }catch(Throwable e){done.run();throw e;}
        },pot);
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="frying",tickLimit=900)
    public void coldAndHot(TestContext t){
        var w=t.getWorld();
        var fire=new BlockPos(1696,113,1828);
        var pan=fire.up();var other=pan.east(2);var cold=pan.west(2);
        Explorer.whenHeld(t,w,release->{
            var a=new Explorer(t,"Chef");
            Runnable done=()->{a.close();release.run();};
            try{
                var unlit=Blocks.CAMPFIRE.getDefaultState().with(Properties.LIT,false);
                for(var p:BlockPos.iterate(fire.add(-5,-1,-3),fire.add(5,-1,4)))
                    w.setBlockState(p,Blocks.STONE.getDefaultState());
                a.visit(w,fire.south(2));
                w.setBlockState(fire,unlit.with(Properties.WATERLOGGED,true));
                w.setBlockState(other.down(),Catalog.HEATER.getDefaultState().with(HeatStone.ON,true));
                w.setBlockState(cold.down(),Catalog.HEATER.getDefaultState());
                for(var p:List.of(pan,other,cold))w.setBlockState(p,Catalog.BEAK_SKULL.getDefaultState());
                a.hands(Catalog.QUILL,null);a.click(pan);
                t.assertTrue(!CampfireBlock.isLitCampfire(w.getBlockState(fire))&&a.count(Catalog.QUILL)==1,"Waterlogged fire");
                w.setBlockState(fire,unlit);
                a.hands(Catalog.TROUT,Items.WHEAT);a.click(pan);
                t.assertTrue(a.count(Catalog.TROUT)==1&&a.count(Items.WHEAT)==1,"Consumed while cold");
                a.hands(Catalog.QUILL,null);a.click(pan);
                t.assertTrue(CampfireBlock.isLitCampfire(w.getBlockState(fire))&&a.count(Catalog.QUILL)==0,"No ignition");
                a.hands(Catalog.HAMA,Catalog.SALT);a.click(pan);
                t.assertTrue(a.count(Catalog.HAMA)==1&&a.count(Catalog.SALT)==1,"Warm sashimi");
                a.click(cold);
                t.assertTrue(a.count(Catalog.HAMA)==0&&a.count(Catalog.SALT)==0,"Raw fish");
                a.hands(Catalog.POULTRY,null);a.click(other);
                a.hands(Catalog.TROUT,null);a.click(pan);
                t.assertTrue(a.count(Catalog.TROUT)==1,"No batter");
                a.hands(Catalog.TROUT,Items.WHEAT);a.click(pan);
                t.assertTrue(a.count(Catalog.TROUT)==0&&a.count(Items.WHEAT)==0,"Trout still there");
                w.setBlockState(fire,unlit);
                t.createTimedTaskRunner().expectMinDurationAndRun(42,()->{
                    t.assertTrue(w.getBlockState(cold).get(BeakSkull.MEAL)==3
                            &&w.getBlockState(other).get(BeakSkull.MEAL)==2,"Raw meals finished early");
                }).expectMinDurationAndRun(130,()->{
                    t.assertTrue(w.getBlockState(cold).get(BeakSkull.MEAL)==6
                            &&w.getBlockState(other).get(BeakSkull.MEAL)==5
                            &&w.getBlockState(pan).get(BeakSkull.MEAL)==1,"Heat interaction");
                    a.hands(Catalog.QUILL,null);a.click(pan);
                }).expectMinDurationAndRun(174,()->{
                    try{
                        t.assertTrue(w.getBlockState(pan).get(BeakSkull.MEAL)==4,"Did not resume");
                        int slot=0;
                        for(var p:List.of(pan,other,cold)){
                            a.player.getInventory().selectedSlot=slot++;
                            a.click(p);
                            t.assertTrue(w.getBlockState(p).get(BeakSkull.MEAL)==0,"Pan not empty "+p);
                        }
                        a.player.getInventory().selectedSlot=7;
                        a.click(pan);a.click(cold);
                        t.assertTrue(a.count(Catalog.FRIED_TROUT)==1&&a.count(Catalog.ROAST_BIRD)==1
                                &&a.count(Catalog.SASHIMI)==2,"Missing or repeated serving");
                        Deepwell.LOG.info("[FIRE] Dry tinder, water, failed heat, restart and three exact portions");
                    }finally{done.run();}
                    t.complete();
                });
            }catch(Throwable e){done.run();throw e;}
        },fire,other,cold);
    }
}
