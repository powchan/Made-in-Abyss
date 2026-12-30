package dev.deepwell.probe;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.GondolaEntity;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.Landform;
import dev.deepwell.world.Landmark;
import dev.deepwell.world.Stratum;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.*;
import net.minecraft.util.math.Box;
import static dev.deepwell.explore.GondolaEntity.berth;

/** Both trips run through server entity movement. No teleport after boarding. */
public final class GondolaTests implements FabricGameTest {
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="gondola",tickLimit=3100)
    public void bothWaysAndAClosingHatch(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var seed=Surveyor.seed(w);
        var s=Landmark.forCell(seed,new Landform(seed),0,0,Stratum.FOREST);
        Explorer.whenReady(t,w,()->checkCabin(t,w,s),berth(s,false),berth(s,true),s.point(2,21,-12));
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="orth-cable",tickLimit=3200)
    public void secondCableFromTheQuay(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var seed=Surveyor.seed(w);
        var s=dev.deepwell.world.Transect.frame(seed,new Landform(seed),Stratum.RIM);
        var low=berth(s,false);var high=berth(s,true);
        Explorer.whenReady(t,w,()->checkCabin(t,w,s),low,high,low.add(-1,0,-1),low.add(1,0,1),
                high.add(-2,0,-2),high.add(2,0,2));
    }
    private static void checkCabin(TestContext t,ServerWorld w,Landmark s){
        var first=berth(s,false);
        var last=berth(s,true);
        t.waitAndRun(1,()->{
            for(var p:new net.minecraft.util.math.BlockPos[]{first,last})w.setChunkForced(p.getX()>>4,p.getZ()>>4,true);
        });
        var a=new Explorer(t,"LiftRider");var b=new Explorer(t,"LiftMate");
        a.visit(w,first.up());b.visit(w,last.up());
        a.hands(null,null);b.hands(null,null);
        t.assertTrue(GondolaEntity.clear(w,s),"Shaft missing or obstructed "+first+" "+last);
        var hatch=first.up(12);
        var edge=first.add(s.dz(),last.getY()-first.getY(),-s.dx());
        var empty=w.getBlockState(edge);
        w.setBlockState(edge,Blocks.SPRUCE_PLANKS.getDefaultState());
        a.click(first);
        t.assertTrue(!a.player.hasVehicle(),"Boarded while the basket clipped the lip");
        w.setBlockState(edge,empty);
        var rope=w.getBlockState(hatch);
        w.setBlockState(hatch,Blocks.STONE.getDefaultState());
        a.click(first);
        t.assertTrue(!a.player.hasVehicle(),"Boarded with a blocked shaft");
        w.setBlockState(hatch,rope);
        t.assertTrue(GondolaEntity.clear(w,s),"Unable to reopen hatch");
        a.click(first);
        t.assertTrue(a.player.getVehicle() instanceof GondolaEntity,"No first ride from "+a.player.getPos());
        b.click(last);
        t.assertTrue(a.player.getVehicle() instanceof GondolaEntity && !b.player.hasVehicle(),"Concurrent rides");
        b.visit(w,last.up().add(2*s.dz(),0,-2*s.dx()));
        watch(t,w,s,a,b,0,0,0,first.getY()+1);
    }
    private static void watch(TestContext t,ServerWorld w,Landmark s,Explorer a,Explorer b,
                              int run,int tick,int moved,double previous) {
        t.waitAndRun(1,()->{
            var p=a.player;
            double current=p.getY();
            var to=berth(s,run==0);
            if(tick>320)throw new IllegalStateException("Timed out in the cableway "+p.getPos());
            if(p.getVehicle() instanceof GondolaEntity car){
                int next=moved;
                if(Math.abs(current-previous)>.01){
                    next++;
                    t.assertTrue(Math.abs(current-previous)<.6,"Passenger jumped a block");
                }
                if(run==2 && tick==43) p.stopRiding();
                if(run==3 && tick==43) w.setBlockState(berth(s,false).up(12),Blocks.STONE.getDefaultState());
                if(run==4 && tick==43){
                    a.close();
                    t.waitAndRun(10,()->{
                        t.assertTrue(!car.isAlive(),"Vehicle survived a disconnect");
                        b.visit(w,berth(s,false).up());
                        b.click(berth(s,false));
                        t.assertTrue(b.player.hasVehicle(),"Second rider locked out after disconnect");
                        b.player.stopRiding();b.close();
                        for(boolean top:new boolean[]{false,true}){
                            var pos=berth(s,top);
                            w.setChunkForced(pos.getX()>>4,pos.getZ()>>4,false);
                        }
                        Deepwell.LOG.info("[CABIN] Occupied, corner, moving obstruction, dismount and reconnect controls passed");
                        t.complete();
                    });
                    return;
                }
                watch(t,w,s,a,b,run,tick+1,next,current);
                return;
            }
            var zone=new Box(berth(s,false)).expand(7,32,7);
            if(run==2||run==3){
                t.waitAndRun(5,()->{
                    t.assertTrue(w.getEntitiesByClass(GondolaEntity.class,zone,e->e.isAlive()).isEmpty(),
                            "Empty vehicle remains");
                    t.assertTrue(a.player.isAlive()&&a.player.getHealth()==20,"Injured on the rope");
                    var start=berth(s,false);
                    t.assertTrue(w.getBlockState(p.getBlockPos()).isOf(Catalog.ROPE),"No safety cable after stop");
                    if(run==3){
                        var obstacle=berth(s,false).up(12);
                        t.assertTrue(tick>43&&p.getY()+1.8<=obstacle.getY(),"Clipped the new hatch "+p.getPos());
                        w.setBlockState(obstacle,w.getBlockState(obstacle.up()));
                    }
                    a.visit(w,start.up());a.click(start);
                    t.assertTrue(p.hasVehicle(),"Blocked after interrupted trip "+run);
                    watch(t,w,s,a,b,run+1,0,0,start.getY()+1);
                });
                return;
            }
            Deepwell.LOG.info("[CABIN] run={} ticks={} moved={} arrived={} expected={} health={}",
                    run,tick,moved,p.getPos(),to,p.getHealth());
            t.assertTrue(p.isAlive() && moved>=GondolaEntity.steps(s)-38 && p.getBlockPos().equals(to.up())
                    && p.getHealth()==20 && !p.isCreative(),"Missed landing on ride "+run+" "+p.getPos());
            t.waitAndRun(4,()->{
                // The probe does not send gravity packets. Simulate the small
                // final step down at the same berth, not a second trip.
                p.setPosition(to.getX()+.5,to.getY()+1,to.getZ()+.5);
                a.click(to);
                t.assertTrue(p.hasVehicle(),"Could not board for next trip");
                watch(t,w,s,a,b,run+1,0,0,to.getY()+1);
            });
        });
    }
}
