package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.field.ExpeditionWeather;
import dev.deepwell.probe.Explorer;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.*;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.*;
import net.minecraft.potion.*;
import net.minecraft.test.*;
import net.minecraft.util.Hand;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

public final class RescueTests implements FabricGameTest {
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="tide-rescue",tickLimit=1200)
    public void tendAnotherTraveller(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var f=Transect.frame(seed,new Landform(seed),Stratum.VORTEX);
        var open=f.point(64,-346,-44);
        var camp=f.point(71,-346,-44);
        var places=new ArrayList<BlockPos>();
        for(int u=48;u<=80;u+=8)for(int z=-60;z<=-28;z+=8)places.add(f.point(u,-346,z));
        Explorer.whenHeld(t,w,release->{
            var a=new Explorer(t,"Wounded");
            var b=new Explorer(t,"Carrier");
            var diff=w.getDifficulty();
            var spawn=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);
            var regen=w.getGameRules().get(GameRules.NATURAL_REGENERATION);
            boolean was=spawn.get(),before=regen.get();
            var type=Species.site(Ecology.FLOCK).type;
            var area=new Box(open).expand(54,30,51);
            Runnable reset=()->{
                for(var bird:w.getEntitiesByType(type,area,Entity::isAlive))bird.discard();
                a.close();b.close();
                w.getServer().setDifficulty(diff,true);
                spawn.set(was,w.getServer());regen.set(before,w.getServer());
                release.run();
            };
            try{
                regen.set(false,w.getServer());spawn.set(false,w.getServer());
                w.getServer().setDifficulty(Difficulty.NORMAL,true);
                t.assertTrue(TideFlock.here(w,f,open)&&!ExpeditionWeather.covered(w,open)
                        &&ExpeditionWeather.covered(w,camp),"Open shelf and roof differ");
                a.visit(w,camp);a.player.setHealth(8);
                t.assertTrue(!TideFlock.gather(w,a.player),"Mob rule");
                spawn.set(true,w.getServer());
                t.assertTrue(!TideFlock.gather(w,a.player),"Hidden player followed");
                a.visit(w,open);b.visit(w,f.point(64,-346,-46));
                t.assertTrue(!TideFlock.gather(w,b.player),"Unhurt player followed");
                for(int i=0;i<7;i++)t.assertTrue(TideFlock.gather(w,a.player),"No response to injury");
                var birds=w.getEntitiesByType(type,area,Entity::isAlive);
                t.assertTrue(!birds.isEmpty()&&birds.size()<=3,"Too many silhouettes "+birds.size());
                spawn.set(false,w.getServer());
                // Use the Entity overload called by the vanilla packet handler.
                // interact(PlayerEntity,Hand) is the inverse, the target's hook.
                Entity patient=a.player;
                b.hands(Catalog.DRESSING,Catalog.SAMPLE);
                b.player.interact(patient,Hand.MAIN_HAND);
                t.assertTrue(a.player.getHealth()==8&&b.count(Catalog.DRESSING)==1&&b.count(Catalog.SAMPLE)==1,"Used mimic water");
                b.hands(Catalog.DRESSING,Items.POTION);
                b.player.setStackInHand(Hand.OFF_HAND,PotionUtil.setPotion(new ItemStack(Items.POTION),Potions.POISON));
                b.player.interact(patient,Hand.MAIN_HAND);
                t.assertTrue(a.player.getHealth()==8&&b.count(Catalog.DRESSING)==1,"Used potion");
                t.createTimedTaskRunner().expectMinDurationAndRun(41,()->{
                    try{
                        long drawn=birds.stream().filter(e->e instanceof Resident r&&r.special()).count();
                        t.assertTrue(drawn>0,"No flock circling");
                        b.player.setStackInHand(Hand.OFF_HAND,PotionUtil.setPotion(new ItemStack(Items.POTION),Potions.WATER));
                        var accepted=b.player.interact(patient,Hand.MAIN_HAND);
                        Deepwell.LOG.info("[RESCUE] status={} hp={} regen={} hand={} other={} count={} bottles={} pos={} user={} see={}",
                                accepted,a.player.getHealth(),a.player.hasStatusEffect(StatusEffects.REGENERATION),b.player.getMainHandStack(),
                                b.player.getOffHandStack(),b.count(Catalog.DRESSING),b.count(Items.GLASS_BOTTLE),
                                a.player.getPos(),b.player.getPos(),b.player.canSee(a.player));
                        t.assertTrue(a.player.getHealth()==12&&a.player.hasStatusEffect(StatusEffects.REGENERATION)
                                &&b.count(Catalog.DRESSING)==0&&b.count(Items.GLASS_BOTTLE)==1
                                &&!b.player.hasStatusEffect(StatusEffects.REGENERATION),"Cross-player treatment or bottle return");
                        b.hands(Catalog.DRESSING,Items.WATER_BUCKET);
                        b.player.interact(patient,Hand.MAIN_HAND);
                        t.assertTrue(a.player.getHealth()==12&&b.count(Items.WATER_BUCKET)==1&&b.count(Catalog.DRESSING)==1,"Stacked care");
                        b.player.setHealth(13);
                        t.assertTrue(b.use()&&b.player.getHealth()==17&&b.count(Items.BUCKET)==1
                                &&b.count(Catalog.DRESSING)==0,"Self treatment with bucket");
                        Deepwell.LOG.info("[RESCUE] {} of {} visible birds circling. Bottle and bucket returned, poison and pseudowater refused",drawn,birds.size());
                    }catch(Throwable e){reset.run();throw e;}
                }).expectMinDurationAndRun(18,()->{
                    try{
                        for(var e:birds)t.assertTrue(!(e instanceof Resident r)||!r.special(),"Circle persisted after recovery");
                    }finally{reset.run();}
                    t.complete();
                });
            }catch(Throwable e){reset.run();throw e;}
        },places.toArray(BlockPos[]::new));
    }
}
