package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.probe.Explorer;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.*;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.*;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameRules;

public final class SwoopTests implements FabricGameTest {
    private static Resident spawn(TestContext t,ServerWorld w,BlockPos p,int species){
        var e=(Resident)Species.site(species).spawn(w,p,SpawnReason.NATURAL);
        t.assertTrue(e!=null,"Could not place species "+species+" at "+p);
        if(species==Ecology.YADONE)e.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED).setBaseValue(0);
        return e;
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="lodgers",tickLimit=840)
    public void campHunt(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var f=Transect.frame(seed,new Landform(seed),Stratum.CITY);
        var ledge=f.point(-64,-276,-11);
        var wing=f.point(-74,-272,-11);
        Explorer.whenHeld(t,w,release->{
            var rule=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);
            boolean before=rule.get();
            rule.set(false,w.getServer());
            var diff=w.getDifficulty();
            w.getServer().setDifficulty(Difficulty.NORMAL,true);
            var visitor=new Explorer(t,"Lodger");
            visitor.visit(w,f.point(-66,-276,-14));
            var bird=spawn(t,w,wing,Ecology.SAKA);
            var wild=spawn(t,w,ledge,Ecology.YADONE);
            var roof=new HashMap<BlockPos,BlockState>();
            Runnable clean=()->{
                roof.forEach(w::setBlockState);
                visitor.close();
                bird.discard();if(wild.isAlive())wild.discard();
                w.getServer().setDifficulty(diff,true);
                rule.set(before,w.getServer());
                release.run();
            };
            try{
                t.assertTrue(new Swoop(bird).canStart(),"No view over camp");
                visitor.hands(Items.BOWL,null);
                t.assertTrue(!new Swoop(bird).canStart(),"Ignored nearby bowl");
                visitor.hands(null,null);
                wild.setCustomName(Text.literal("Linen"));
                t.assertTrue(!new Swoop(bird).canStart(),"Threatened named lodger");
                wild.setCustomName(null);
                w.getServer().setDifficulty(Difficulty.PEACEFUL,true);
                t.assertTrue(!new Swoop(bird).canStart(),"Peaceful hunt");
                w.getServer().setDifficulty(Difficulty.NORMAL,true);
                var pass=new Swoop(bird);
                t.assertTrue(pass.canStart(),"Not acquired after checks");pass.start();
                for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
                    var p=ledge.add(x,1,z);
                    roof.put(p,w.getBlockState(p));w.setBlockState(p,Blocks.STONE.getDefaultState());
                }
                pass.tick();
                t.assertTrue(!pass.shouldContinue()&&!bird.special()&&wild.isAlive(),"Did not break off at shelter");
                roof.forEach(w::setBlockState);roof.clear();
                visitor.hands(Catalog.TROUT,null);
                visitor.visit(w,f.point(-72,-276,-14));
                t.assertTrue(!new Swoop(bird).canStart(),"Ignored offered fish");
                visitor.hands(null,null);
                var tame=spawn(t,w,f.point(-70,-276,-11),Ecology.YADONE);
                visitor.visit(w,f.point(-70,-276,-13));
                visitor.hands(Items.BOWL,null);
                t.assertTrue(tame.interact(visitor.player,Hand.MAIN_HAND).isAccepted()&&tame.isPersistent(),"Bowl not accepted");
                visitor.hands(null,null);
                visitor.visit(w,f.point(-66,-276,-14));
                watch(t,w,bird,wild,tame,0,0,()->{tame.discard();clean.run();});
            }catch(Throwable error){clean.run();throw error;}
        },ledge,wing,wing.add(3,0,3),ledge.add(-3,0,-3),f.point(-63,-276,0));
    }

    // Do not step the goal by hand. Observe the ordinary autonomous entity
    // on actual camp geometry with its navigation and physics turned on.
    private static void watch(TestContext t,ServerWorld w,Resident bird,Resident quarry,Resident pet,int age,int display,Runnable clean){
        t.createTimedTaskRunner().expectMinDurationAndRun(1,()->{
            try{
                t.assertTrue(pet.isAlive()&&pet.isPersistent(),"Lost the bowl-fed lodger");
                t.assertTrue(age<133,"Swoop stalled "+bird.getPos()+" vs "+quarry.getPos()+" display "+display+" ticks "+bird.age);
                if(quarry.isAlive()){
                    watch(t,w,bird,quarry,pet,age+1,display+(bird.special()?1:0),clean);
                    return;
                }
                t.assertTrue(display>=21&&bird.getTarget()==null&&!bird.special(),"Silent or lingering hunt");
                var tag=new NbtCompound();bird.writeCustomDataToNbt(tag);
                long delay=tag.getLong("SwoopAfter")-w.getTime();
                t.assertTrue(delay>1500&&delay<=1600,"Missing digestion "+delay);
                var resumed=(Resident)Species.site(Ecology.SAKA).type.create(w);
                resumed.readCustomDataFromNbt(tag);
                var saved=new NbtCompound();resumed.writeCustomDataToNbt(saved);
                t.assertTrue(!resumed.special()&&saved.getLong("SwoopAfter")==tag.getLong("SwoopAfter"),"Lost cooldown or resumed dive");
                Deepwell.LOG.info("[LODGER] Camp hunt in {} ticks. Display {}. Roof, named, peaceful, fish, bowl and save gates passed",age+1,display);
                clean.run();t.complete();
            }catch(Throwable error){clean.run();throw error;}
        });
    }
}
