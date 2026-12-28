package dev.deepwell.field;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.Relic;
import dev.deepwell.explore.RelicItem;
import dev.deepwell.probe.Explorer;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.*;
import java.util.HashMap;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Items;
import net.minecraft.test.*;
import net.minecraft.util.math.BlockPos;
import static dev.deepwell.field.ExpeditionWeather.*;
import static dev.deepwell.world.Stratum.*;

/** Vary the weather clock only. All block, posture and health tests use a
 * real generated spring, live collisions and a survival connection. */
public final class ExposureTests implements FabricGameTest {
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="field-spring",tickLimit=480)
    public void ventAndRoof(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var f=Transect.frame(seed,new Landform(seed),CITY);
        var open=Transect.destination(f);
        var refuge=f.point(55,-224,7);
        var vent=f.point(66,-226,-8);
        Explorer.whenReady(t,w,()->{
            var saved=new HashMap<BlockPos,BlockState>();
            try(var e=new Explorer(t,"Storm")){
                e.visit(w,open);
                var p=e.player;
                for(int i=0;i<65;i++)p.tick();
                t.assertTrue(!covered(w,open)&&covered(w,refuge),"Generated shelter");
                t.assertTrue(intensity(w,open,0)==1&&intensity(w,open,179)==1&&intensity(w,open,180)==2&&
                        intensity(w,open,459)==2&&intensity(w,open,460)==0&&intensity(w,open,3380)==2,"Storm phases");
                t.assertTrue(intensity(w,f.point(86,-224,-5),200)==0&&intensity(w,open.down(24),200)==0,"Storm escaped spring");
                var q=open.up(4);
                saved.put(q,w.getBlockState(q));
                w.setBlockState(q,Blocks.IRON_BARS.getDefaultState());
                t.assertTrue(!covered(w,open),"Narrow bars blocked the rain");
                w.setBlockState(q,Blocks.STONE_SLAB.getDefaultState());
                t.assertTrue(covered(w,open),"Slab failed to intercept rain");
                w.setBlockState(q,saved.get(q));
                var climate=new ExpeditionWeather();
                p.setHealth(20);p.timeUntilRegen=0;
                p.age=120;climate.rain(w,p,open,200);
                p.age=200;climate.rain(w,p,open,280);
                t.assertTrue(p.getHealth()==20,"Arrival grace missing");
                e.hands(null,Catalog.relic(Relic.SCALE_UMBRELLA));p.setSneaking(true);
                p.age=240;climate.rain(w,p,open,320);
                t.assertTrue(RelicItem.sheltered(p)&&p.getHealth()==20,"Shelter in offhand failed");
                p.setSneaking(false);
                p.age=280;climate.rain(w,p,open,360);
                t.assertTrue(!RelicItem.sheltered(p)&&p.getHealth()==17,"Open rain should hurt once, got "+p.getHealth());
                e.visit(w,refuge);p.timeUntilRegen=0;
                p.age=320;climate.rain(w,p,refuge,400);
                t.assertTrue(p.getHealth()==17,"Arcade failed to intercept rain");
                for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++){
                    var v=vent.add(i,0,j);
                    t.assertTrue(w.getBlockState(v).isOf(Catalog.STEAM),"Vent missing at "+v);
                    saved.put(v,w.getBlockState(v));
                    w.setBlockState(v,Blocks.STONE.getDefaultState());
                }
                t.assertTrue(intensity(w,open,200)==0,"Coordinates alone should not start heavy rain");
            }finally{saved.forEach((pos,state)->w.setBlockState(pos,state));}
            t.complete();
        },open,refuge,vent,vent.north().west(),vent.south().east());
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="field-gale",tickLimit=480)
    public void crosswindAndShelter(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var frame=Landmark.forCell(seed,new Landform(seed),0,0,FOREST);
        var bridge=frame.point(0,1,-31);
        var marker=frame.point(2,3,-42);
        Explorer.whenReady(t,w,()->{
            var lamp=w.getBlockState(marker);
            try(var e=new Explorer(t,"CableWalker")){
                var air=new ExpeditionWeather();
                e.visit(w,bridge);
                var p=e.player;
                float yaw=(float)Math.toDegrees(Math.atan2(-frame.dx(),frame.dz()));
                p.setYaw(yaw);p.setPitch(0);
                p.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                air.gust(w,p,bridge,32);
                t.assertTrue(!p.hasStatusEffect(StatusEffects.SLOWNESS),"No wind warning");
                air.gust(w,p,bridge,65);
                t.assertTrue(p.hasStatusEffect(StatusEffects.SLOWNESS),"No drag on bridge");
                t.assertTrue(p.getVelocity().lengthSquared()<1e-8,"Gust might push a walker over the edge");
                p.removeStatusEffect(StatusEffects.SLOWNESS);
                p.setSneaking(true);air.gust(w,p,bridge,85);
                t.assertTrue(!p.hasStatusEffect(StatusEffects.SLOWNESS),"Unable to brace");
                p.setSneaking(false);p.setYaw(yaw+180);air.gust(w,p,bridge,85);
                t.assertTrue(!p.hasStatusEffect(StatusEffects.SLOWNESS),"Tailwind applied drag");
                p.setYaw(yaw);p.setPitch(90);air.gust(w,p,bridge,85);
                t.assertTrue(p.hasStatusEffect(StatusEffects.SLOWNESS),"Looking down nullified the wind");
                p.removeStatusEffect(StatusEffects.SLOWNESS);p.setPitch(0);
                air.gust(w,p,bridge,190);
                t.assertTrue(!p.hasStatusEffect(StatusEffects.SLOWNESS),"No lull in the gusts");
                w.setBlockState(marker,Blocks.AIR.getDefaultState());
                air.gust(w,p,bridge,465);
                t.assertTrue(!p.hasStatusEffect(StatusEffects.SLOWNESS),"No bridge in an old chunk");
            }finally{
                w.setBlockState(marker,lamp);
            }
            t.complete();
        },bridge,marker);
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="field-food",tickLimit=480)
    public void gatheringAndImmersion(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var f=Transect.frame(seed,new Landform(seed),CITY);
        var water=f.point(49,-225,-1);
        var vent=f.point(66,-226,-8);
        Explorer.whenReady(t,w,()->{
            try(var e=new Explorer(t,"Forager")){
                var p=e.player;
                t.assertTrue(w.getBlockState(vent.up()).isOf(Blocks.WATER),"No hot pool");
                e.visit(w,vent.up());e.hands(Catalog.SPRING_EGG,null);e.click(vent);
                t.assertTrue(e.count(Catalog.SPRING_EGG)==0&&e.count(Catalog.HOT_EGG)==1,"Hot egg cooking");
                t.assertTrue(w.getBlockState(water).isOf(Catalog.MIMIC),"Still water missing");
                var weather=new ExpeditionWeather();
                e.visit(w,water);e.hands(Items.GLASS_BOTTLE,null);e.click(water);
                t.assertTrue(e.count(Items.GLASS_BOTTLE)==0&&e.count(Catalog.SAMPLE)==1,"Bottling");
                for(int n=0;n<200;n++){p.age=n;weather.tick(p,CITY);}
                t.assertTrue(!p.hasStatusEffect(StatusEffects.POISON)&&!p.hasStatusEffect(StatusEffects.HUNGER),
                        "Standing in the pool should not count as drinking");
                // The container is stackable in existing saves. Cancelled use must
                // keep it intact and each swallow must return exactly one bottle.
                e.hands(Catalog.SAMPLE,null);
                var samples=p.getMainHandStack();samples.setCount(2);
                t.assertTrue(e.use()&&p.isUsingItem(),"Could not start drinking");
                p.stopUsingItem();
                t.assertTrue(samples.getCount()==2&&!p.hasStatusEffect(StatusEffects.POISON),"Aborted sample punished");
                var rest=samples.finishUsing(w,p);
                t.assertTrue(p.hasStatusEffect(StatusEffects.POISON)&&p.hasStatusEffect(StatusEffects.HUNGER)
                        &&p.hasStatusEffect(StatusEffects.SLOWNESS),"No illness from ingestion");
                t.assertTrue(rest.isOf(Catalog.SAMPLE)&&rest.getCount()==1&&e.count(Items.GLASS_BOTTLE)==1,"Lost a stacked bottle");
                var last=rest.finishUsing(w,p);
                t.assertTrue(last.isOf(Items.GLASS_BOTTLE)&&last.getCount()==1&&e.count(Items.GLASS_BOTTLE)==1,"Last bottle duplicated");
            }
            t.complete();
        },water,vent);
    }
}
