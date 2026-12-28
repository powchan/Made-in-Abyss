package dev.deepwell.probe;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.*;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.*;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.*;
import net.minecraft.util.Hand;
import net.minecraft.util.math.*;

public final class BellTests implements FabricGameTest {
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="bell",tickLimit=1800)
    public void crossedTogether(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var f=Transect.frame(seed,new Landform(seed),Stratum.SEA);
        var dock=f.point(0,-153,72);
        Explorer.whenHeld(t,w,release->{
            var a=new Explorer(t,"Caller");var b=new Explorer(t,"Passenger");var c=new Explorer(t,"Bystander");
            Runnable close=()->{a.close();b.close();c.close();release.run();};
            try{
                a.visit(w,dock.up());b.visit(w,dock.up().east());c.visit(w,dock.up().west());
                a.player.setStackInHand(Hand.MAIN_HAND,WhistleItem.attune(a.player));
                b.hands(null,null);c.hands(null,null);
                b.click(dock.east());
                t.assertTrue(!b.player.hasVehicle(),"Launched without a whistle");
                var side=dock.down(12).east().north();
                w.setBlockState(side,Blocks.STONE.getDefaultState());
                a.click(dock);
                t.assertTrue(!a.player.hasVehicle(),"Cabin would clip a corner");
                w.setBlockState(side,Blocks.AIR.getDefaultState());
                a.click(dock);
                t.assertTrue(a.player.getVehicle() instanceof DivingBellEntity&&!b.player.hasVehicle(),
                        "Missing caller or unwanted passenger");
                b.click(dock.east());
                t.assertTrue(b.player.getVehicle()==a.player.getVehicle() && !c.player.hasVehicle(),"Cannot share the bell");
                a.player.stopRiding();
                t.createTimedTaskRunner().expectMinDurationAndRun(16,()->{
                    try{
                        t.assertTrue(!b.player.hasVehicle()&&b.player.getY()>=dock.getY()+1,"Caller left but companion fell");
                        a.visit(w,dock.up());b.visit(w,dock.up().east());c.visit(w,dock.up().west());
                        a.click(dock);b.click(dock.east());
                        var bell=(DivingBellEntity)a.player.getVehicle();
                        t.assertTrue(bell!=null&&b.player.getVehicle()==bell,"Dock stayed locked after cancellation");
                        watch(t,w,dock,a,b,c,bell,0,0,bell.getY(),close);
                    }catch(Throwable failure){close.run();throw failure;}
                });
            }catch(Throwable failure){close.run();throw failure;}
        },dock,dock.north(2).east(2),dock.south(2).west(2),dock.south(2).east(2),dock.north(2).west(2));
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="bell-obstructed",tickLimit=1100)
    public void blockedDuringTransit(TestContext t) {
        ServerWorld w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var f=Transect.frame(seed,new Landform(seed),Stratum.SEA);
        var dock=f.point(0,-153,72);
        var build=dock.down(23);
        Explorer.whenHeld(t,w,release->{
            var crew=new Explorer[]{new Explorer(t,"North"),new Explorer(t,"East"),new Explorer(t,"West"),
                                    new Explorer(t,"South"),new Explorer(t,"Wait")};
            Runnable close=()->{
                w.setBlockState(build,Blocks.AIR.getDefaultState());
                for(var e:crew)e.close();
                release.run();
            };
            try {
                t.assertTrue(DivingBellEntity.intact(w,dock),"Dock altered before departure");
                var cells=new BlockPos[]{dock,dock.east(),dock.west(),dock.south(),dock.north()};
                for(int i=0;i<crew.length;i++) {
                    var e=crew[i];
                    e.visit(w,cells[i].up());
                    e.hands(null,null);
                    if(i==0)e.player.setStackInHand(Hand.MAIN_HAND,WhistleItem.attune(e.player));
                    e.click(cells[i]);
                }
                var bell=(DivingBellEntity)crew[0].player.getVehicle();
                t.assertTrue(bell!=null&&bell.getPassengerList().size()==4 && !crew[4].player.hasVehicle(),"Fifth rider boarded");
                var runner=t.createTimedTaskRunner();
                runner.expectMinDurationAndRun(DivingBellEntity.WAIT+48,()->{
                    try{
                        t.assertTrue(bell.isAlive()&&bell.descent()>40,"Cabin stalled before obstruction");
                        for(int i=0;i<4;i++) {
                            var p=crew[i].player;
                            t.assertTrue(p.getVehicle()==bell,"Ejected too soon");
                            for(int j=0;j<i;j++)t.assertTrue(p.squaredDistanceTo(crew[j].player)>.36,"Overlapping seats");
                        }
                        w.setBlockState(build,Blocks.STONE.getDefaultState());
                    }catch(Throwable e){close.run();throw e;}
                }).expectMinDurationAndRun(63,()->{
                    try {
                        t.assertTrue(!bell.isAlive()&&bell.descent()<=88&&bell.descent()>80,"Sailed through an obstruction");
                        t.assertTrue(w.getBlockState(build).isOf(Blocks.STONE),"Passenger cabin destroyed a build");
                        for(int i=0;i<4;i++) {
                            var p=crew[i].player;
                            t.assertTrue(!p.hasVehicle() && p.isAlive() && p.getHealth()==20 && p.getY()>=build.getY()+1,
                                    "Passenger clipped through obstruction "+p.getPos()+" hp="+p.getHealth());
                            t.assertTrue(p.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.SLOW_FALLING),
                                    "Passenger unprotected after a blocked dive");
                        }
                        var bystander=crew[4].player;
                        t.assertTrue(!bystander.hasVehicle() && bystander.getBlockY()==dock.getY()+1 &&
                                !bystander.hasStatusEffect(Catalog.DIVING),"Bystander joined");
                        Deepwell.LOG.info("[BELL] build preserved; seats=4 stopped at step={} onlooker={}",bell.descent(),bystander.getBlockPos());
                    }finally{close.run();}
                    t.complete();
                });
            } catch(Throwable e){close.run();throw e;}
        },dock,dock.north(2).east(2),dock.south(2).west(2),dock.south(2).east(2),dock.north(2).west(2));
    }


    /** Leave a full diving bell in motion. Check a real PlayerManager
     * disconnect and reconnect of the same UUID, without moving the new
     * connection back to the dock or pulling it onto anyone else's ride. */
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="bell-disconnect",tickLimit=1500)
    public void reconnectDuringDive(TestContext t) {
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var dock=Transect.frame(seed,new Landform(seed),Stratum.SEA).point(0,-153,72);
        Explorer.whenHeld(t,w,release->{
            var uuid=java.util.UUID.randomUUID();
            var party=new Explorer[]{new Explorer(t,"Pilot",uuid),new Explorer(t,"LeftSeat"),
                    new Explorer(t,"RightSeat"),new Explorer(t,"RearSeat"),new Explorer(t,"Witness")};
            Runnable close=()->{
                for(var e:party)if(e!=null)e.close();
                release.run();
            };
            try{
                var stops=new BlockPos[]{dock,dock.east(),dock.west(),dock.south(),dock.north()};
                for(int i=0;i<party.length;i++){
                    var member=party[i];
                    member.visit(w,stops[i].up());
                    member.hands(null,null);
                    if(i==0)member.player.setStackInHand(Hand.MAIN_HAND,WhistleItem.attune(member.player));
                    member.click(stops[i]);
                }
                var bell=(DivingBellEntity)party[0].player.getVehicle();
                t.assertTrue(bell!=null && bell.getPassengerList().size()==4 && !party[4].player.hasVehicle(),
                        "First launch did not start with four riders and one witness");
                var runner=t.createTimedTaskRunner();
                runner.expectMinDurationAndRun(DivingBellEntity.WAIT+52,()->{
                    try{
                        t.assertTrue(bell.descent()>46 && bell.descent()<60,"Wrong disconnect depth");
                        party[0].close();
                        party[0]=null;
                    }catch(Throwable e){close.run();throw e;}
                }).expectMinDurationAndRun(12,()->{
                    try{
                        t.assertTrue(bell.isAlive() && bell.getPassengerList().size()==3,"Pilot exit stranded the crew");
                        party[4].click(stops[4]);
                        t.assertTrue(!party[4].player.hasVehicle(),"Witness boarded after launch");
                        party[0]=new Explorer(t,"Pilot",uuid);
                        var pilot=party[0].player;
                        t.assertTrue(pilot.getServerWorld()==w && !pilot.hasVehicle() &&
                                WhistleItem.recognizes(pilot.getMainHandStack(),pilot),"Wrong profile or stale vehicle on rejoin");
                        t.assertTrue(pilot.getBlockY()<-158 && pilot.getBlockY()>-174,
                                "Rejoined at a different depth "+pilot.getPos());
                    }catch(Throwable e){close.run();throw e;}
                }).expectMinDurationAndRun(25,()->{
                    try {
                        t.assertTrue(w.getEntitiesByClass(DivingBellEntity.class,new Box(dock).expand(3,52,3),
                                net.minecraft.entity.Entity::isAlive).size()==1,"Duplicate bell after reconnect");
                        for(int i=1;i<=3;i++){
                            var rider=party[i].player;
                            t.assertTrue(rider.getVehicle()==bell,"A companion was dismounted");
                            for(int j=1;j<i;j++)t.assertTrue(rider.squaredDistanceTo(party[j].player)>.36,
                                    "Seats overlapped after the pilot disconnected");
                        }
                    }catch(Throwable e){close.run();throw e;}
                }).expectMinDurationAndRun(102,()->{
                    try {
                        t.assertTrue(!bell.isAlive() && bell.descent()==DivingBellEntity.RUN,"Flight stopped early");
                        for(int i=1;i<=3;i++){
                            var rider=party[i].player;
                            t.assertTrue(rider.isAlive() && !rider.hasVehicle() && rider.getHealth()==20
                                    && rider.getY()<-194,"Companion did not reach VI unhurt "+rider.getPos());
                        }
                        t.assertTrue(party[0].player.isAlive() && !party[0].player.hasVehicle(),"Reconnected pilot died or remounted");
                        var next=party[4];
                        t.assertTrue(next.player.getBlockY()==dock.getY()+1 && !next.player.hasVehicle(),"Witness moved");
                        next.visit(w,dock.up());
                        next.player.setStackInHand(Hand.MAIN_HAND,WhistleItem.attune(next.player));
                        next.click(dock);
                        t.assertTrue(next.player.getVehicle() instanceof DivingBellEntity,"Dock stayed locked after landing");
                        next.player.stopRiding();
                        Deepwell.LOG.info("[BELL] same UUID rejoined, three companions landed, witness launched again");
                    }finally{close.run();}
                    t.complete();
                });
            }catch(Throwable e){close.run();throw e;}
        },dock,dock.north(2).east(2),dock.south(2).west(2),dock.south(2).east(2),dock.north(2).west(2));
    }

    private static void watch(TestContext t,ServerWorld w,BlockPos dock,Explorer a,Explorer b,Explorer c,
                              DivingBellEntity bell,int tick,int moves,double prev,Runnable close){
        t.createTimedTaskRunner().expectMinDurationAndRun(1,()->{
            try{
                t.assertTrue(tick<370,"Dive timed out");
                var pa=a.player;var pb=b.player;
                t.assertTrue(c.player.getBlockY()==dock.getY()+1 && !c.player.hasVehicle(),"Dropped bystander");
                if(bell.isAlive()){
                    double y=bell.getY();
                    if(tick==148)c.click(dock.west());
                    t.assertTrue(pa.getVehicle()==bell && pb.getVehicle()==bell && !c.player.hasVehicle(),"Bad passenger set");
                    t.assertTrue(Math.abs(pa.getY()-pb.getY())<.3 && pa.squaredDistanceTo(pb)>.36,"Passengers overlap or split");
                    t.assertTrue(y<=prev+.0001 && prev-y<=.251,"Discontinuous bell motion "+prev+" to "+y);
                    watch(t,w,dock,a,b,c,bell,tick+1,moves+(prev-y>.01?1:0),y,close);return;
                }
                t.assertTrue(moves==DivingBellEntity.RUN && bell.descent()==moves,"Incomplete dive "+moves+" steps at "+bell.getPos());
                t.assertTrue(!pa.hasVehicle()&&!pb.hasVehicle()&&pa.isAlive()&&pb.isAlive(),"Trapped in the bell");
                t.assertTrue(pa.getBlockY()<=-195 && pb.getBlockY()<=-195 && pa.getHealth()==20 && pb.getHealth()==20,
                        "Not both below the sea "+pa.getPos()+" / "+pb.getPos());
                t.assertTrue(!Folio.get(w).hollow(pa.getUuid())&&!Folio.get(w).hollow(pb.getUuid())
                        && Folio.get(w).pass(pb.getUuid())==0,"Descent altered the passage ledger");
                t.assertTrue(DivingBellEntity.intact(w,dock),"Dive altered the shaft");
                Deepwell.LOG.info("[BELL] moves={} occupants=2 finalY={} {} witness={} HP={} {}",moves,pa.getY(),pb.getY(),
                        c.player.getY(),pa.getHealth(),pb.getHealth());
                close.run();t.complete();
            }catch(Throwable failure){close.run();throw failure;}
        });
    }
}
