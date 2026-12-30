package dev.deepwell.wild;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.explore.BeakNest;
import dev.deepwell.explore.Catalog;
import dev.deepwell.probe.Explorer;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.*;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.*;
import net.minecraft.world.GameRules;
import static dev.deepwell.wild.Ecology.HAMMER;

public final class BeakTests implements FabricGameTest {
    private static Resident bird(ServerWorld w,BlockPos pos){
        var b=(Resident)Species.site(HAMMER).type.create(w);
        b.refreshPositionAndAngles(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);
        if(!w.spawnEntity(b))throw new AssertionError("Spawn failed");
        return b;
    }
    private static void offer(TestContext t,Resident b,Explorer a,Item i){
        a.hands(i,null);
        t.assertTrue(b.interactMob(a.player,Hand.MAIN_HAND).isAccepted(),"Beak refused interaction "+i);
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="beak-field",tickLimit=1200)
    public void roosts(TestContext t){
        ServerWorld w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);var land=new Landform(seed);
        var list=new ArrayList<BlockPos>();
        for(var layer:Stratum.values()){
            var nest=BeakRoost.marker(Transect.frame(seed,land,layer));
            if(nest!=null)list.add(nest);
        }
        t.assertTrue(list.size()==4,"Expected one known roost on the approach to each of I–IV");
        var spring=Landmark.forCell(seed,land,0,0,Stratum.RIM).point(-12,4,-8);
        list.add(spring);
        Explorer.whenReady(t,w,()->{
            var rule=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);
            var was=rule.get();
            try{
            for(var p:list){
                Deepwell.LOG.info("[BEAK] Looking at {} {} {}",p,w.getBlockState(p),w.getBlockState(p.up()));
                var state=w.getBlockState(p);
                t.assertTrue(state.isOf(Catalog.BEAK_NEST)&&state.get(BeakNest.LINED)&&!state.get(BeakNest.GLINT)
                        &&!w.isAir(p.down())&&w.isAir(p.up()),"Missing/overwritten nest "+p+" "+state);
                t.assertTrue(Species.site(HAMMER).fits(w,p.up()),"Perch obstructed "+p);
                if(p.equals(spring))continue;
                var layer=Stratum.at(p.getY());
                try(var a=new Explorer(t,"Birdwatch")){
                    a.visit(w,p.add(0,6,3));
                    var niche=new Niches(w,a.player,layer);
                    rule.set(false,w.getServer());
                    t.assertTrue(!niche.perch(),"Ignored spawning rule");
                    rule.set(true,w.getServer());
                    t.assertTrue(niche.perch(),"No natural birth at "+p);
                    var nearby=w.getEntitiesByType(Species.site(HAMMER).type,new Box(p).expand(3),Entity::isAlive);
                    t.assertTrue(nearby.size()==1,"Wrong number of births "+nearby.size());
                    for(var bird:nearby)bird.discard();
                }
            }
            }catch(Throwable err){Deepwell.LOG.error("[BEAK] {}",err.getMessage());throw err;}
            finally{rule.set(was,w.getServer());}
            Deepwell.LOG.info("[BEAK] Five lined nests and four working spawn sites");
            t.complete();
        },list.toArray(BlockPos[]::new));
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="beak-up",tickLimit=750)
    public void belowTheBough(TestContext t){
        var w=t.getWorld();
        var nest=new BlockPos(1432,128,1424);
        var low=nest.west(3).down(3);
        Explorer.whenHeld(t,w,release->{
            var a=new Explorer(t,"Twiggy");
            var b=bird(w,low);
            Runnable end=()->{b.discard();a.close();release.run();};
            try{
                a.visit(w,low.south(2));
                for(int i=0;i<=1;i++)w.setBlockState(nest.down().west(i),Blocks.OAK_LOG.getDefaultState());
                w.setBlockState(nest,BeakNest.wild());
                w.setBlockState(low.up(2),Blocks.OAK_PLANKS.getDefaultState());
                offer(t,b,a,Items.GOLD_NUGGET);
                t.assertTrue(!b.special()&&a.count(Items.GOLD_NUGGET)==1,"Ignored overhang");
                t.createTimedTaskRunner().expectMinDurationAndRun(20,()->{
                    w.setBlockState(low.up(2),Blocks.AIR.getDefaultState());
                    b.refreshPositionAndAngles(low.getX()+.5,low.getY(),low.getZ()+.5,0,0);
                    offer(t,b,a,Items.GOLD_NUGGET);
                    t.assertTrue(b.special()&&a.count(Items.GOLD_NUGGET)==0,"No open-sky route");
                }).expectMinDurationAndRun(18,()->{
                    t.assertTrue(b.getY()>low.getY()+.9&&b.getX()<nest.getX()-2,"Did not lift off before turning");
                }).expectMinDurationAndRun(46,()->{
                    try{
                        t.assertTrue(w.getBlockState(nest).get(BeakNest.GLINT)&&!b.special()
                                &&b.getMainHandStack().isEmpty(),"Failed to clear the branch");
                    }finally{end.run();}
                    t.complete();
                });
            }catch(Throwable err){end.run();throw err;}
        },nest,low);
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="beak-flight",tickLimit=750)
    public void followHome(TestContext t){
        var w=t.getWorld();
        var p=new BlockPos(1458,124,1450);
        Explorer.whenHeld(t,w,release->{
            var a=new Explorer(t,"Plume");var b=new Explorer(t,"Twig");
            var birds=new ArrayList<Resident>();
            Runnable end=()->{birds.forEach(Entity::discard);a.close();b.close();release.run();};
            try{
                for(var f:BlockPos.iterate(p.add(-13,-1,-5),p.add(3,-1,5)))
                    w.setBlockState(f,Blocks.STONE.getDefaultState());
                w.setBlockState(p,BeakNest.wild());
                a.visit(w,p.add(-9,0,2));b.visit(w,p.add(-9,0,-2));
                var first=bird(w,p.add(-9,1,1));birds.add(first);
                var second=bird(w,p.add(-9,1,-1));birds.add(second);
                a.hands(Items.GOLD_NUGGET,null);
                a.player.getMainHandStack().setCustomName(Text.literal("Keep"));
                first.interactMob(a.player,Hand.MAIN_HAND);
                t.assertTrue(!first.special()&&a.count(Items.GOLD_NUGGET)==1,"Named gold lost");
                var rules=w.getGameRules().get(GameRules.DO_MOB_GRIEFING);
                boolean before=rules.get();
                try{
                    rules.set(false,w.getServer());
                    offer(t,first,a,Items.GOLD_NUGGET);
                    t.assertTrue(!first.special()&&a.count(Items.GOLD_NUGGET)==1,"Griefing override");
                }finally{rules.set(before,w.getServer());}
                var barrier=p.add(-4,1,1);
                w.setBlockState(barrier,Blocks.STONE.getDefaultState());
                offer(t,second,b,Items.WHEAT_SEEDS);
                t.assertTrue(b.count(Catalog.QUILL)==1&&b.count(Items.WHEAT_SEEDS)==0,"No down for seeds");
                var edge=p.add(-4,1,-1);
                w.setBlockState(edge,Blocks.STONE.getDefaultState());
                offer(t,second,b,Items.GOLD_NUGGET);
                t.assertTrue(!second.special()&&b.count(Items.GOLD_NUGGET)==1,"Gold accepted through a wall");
                w.setBlockState(edge,Blocks.AIR.getDefaultState());
                w.setBlockState(barrier,Blocks.AIR.getDefaultState());
                // Avoid leaving the load radius during the first interaction cooldown.
                first.setVelocity(Vec3d.ZERO);second.setVelocity(Vec3d.ZERO);
                var pending=new Resident[]{first};
                var saved=new NbtCompound();
                t.createTimedTaskRunner().expectMinDurationAndRun(21,()->{
                    first.refreshPositionAndAngles(p.getX()-8.5,p.getY()+1,p.getZ()+1.5,0,0);
                    second.refreshPositionAndAngles(p.getX()-8.5,p.getY()+1,p.getZ()-.5,0,0);
                    offer(t,first,a,Items.GOLD_NUGGET);
                    offer(t,second,b,Items.GOLD_NUGGET);
                    t.assertTrue(a.count(Items.GOLD_NUGGET)==0&&b.count(Items.GOLD_NUGGET)==0&&first.special()&&second.special(),
                            "No two gifts "+first.special()+"/"+second.special());
                    offer(t,first,b,null);
                    t.assertTrue(first.special()&&b.count(Items.GOLD_NUGGET)==0,"A different explorer retrieved it in flight");
                }).expectMinDurationAndRun(24,()->{
                    t.assertTrue(first.getX()>p.getX()-8&&first.getX()<p.getX()-1,
                            "Bird must fly toward nest without teleporting "+first.getPos());
                    first.writeNbt(saved);first.discard();
                }).expectMinDurationAndRun(2,()->{
                    var reloaded=(Resident)Species.site(HAMMER).type.create(w);
                    birds.add(reloaded);
                    reloaded.readNbt(saved);
                    t.assertTrue(w.spawnEntity(reloaded)&&reloaded.special()&&reloaded.getMainHandStack().isOf(Items.GOLD_NUGGET),
                            "Lost the gift in flight");
                    pending[0]=reloaded;
                }).expectMinDurationAndRun(62,()->{
                    try{
                        var state=w.getBlockState(p);
                        var found=w.getEntitiesByClass(ItemEntity.class,new Box(p).expand(10),e->e.getStack().isOf(Items.GOLD_NUGGET));
                        t.assertTrue(state.get(BeakNest.GLINT)&&state.get(BeakNest.LINED)&&found.size()==1,
                                "Race failed "+state+" returns="+found.size()+" birds="+second.getPos()+"/"+pending[0].getPos());
                        t.assertTrue(!second.special()&&!pending[0].special()&&pending[0].getMainHandStack().isEmpty()
                                &&second.getMainHandStack().isEmpty(),"Phantom second gift");
                        a.visit(w,p.south(2));b.visit(w,p.north(2));
                        a.click(p);b.click(p);
                        t.assertTrue(a.count(Content.ECHO)==1&&a.count(Items.GOLD_NUGGET)==1&&b.count(Content.ECHO)==0
                                &&b.count(Items.GOLD_NUGGET)==0&&w.getBlockState(p).equals(Catalog.BEAK_NEST.getDefaultState()),
                                "Two withdrawals from one lining");
                        Deepwell.LOG.info("[BEAK] Named, disabled, walled, owner, reload, race, receipt and one return passed");
                    }finally{end.run();}
                    t.complete();
                });
            }catch(Throwable problem){end.run();throw problem;}
        },p,p.west(11));
    }
}
