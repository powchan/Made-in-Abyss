package dev.deepwell.probe;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.block.AnchorEntity;
import dev.deepwell.block.ReturnLedger;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.Folio;
import dev.deepwell.explore.Relic;
import dev.deepwell.world.Stratum;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/** Two survival sessions use the same entrance, with an actual player save and reconnect. */
public final class SharedGateTests implements FabricGameTest {
    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=2400)
    public void sharedGateSurvivesReconnect(TestContext t) {
        var surface=t.getWorld();
        var abyss=surface.getServer().getWorld(Deepwell.ABYSS);
        // Opposite corners of distant legacy cells must still lead to one gate.
        var north=new BlockPos(2_000_164,96,-1_600_151);
        var south=new BlockPos(-1_351_441,97,2_115_020);
        for (var feet:new BlockPos[]{north,south}) {
            surface.setBlockState(feet.down(),Blocks.STONE.getDefaultState());
            surface.setBlockState(feet,Blocks.AIR.getDefaultState());
            surface.setBlockState(feet.up(),Blocks.AIR.getDefaultState());
        }
        var first=new Explorer(t,"NorthDiver");
        var second=new Explorer(t,"SouthDiver");
        var a=first.player.getUuid();
        var b=second.player.getUuid();
        var compass=Catalog.relic(Relic.STAR_COMPASS);
        var ledger=ReturnLedger.get(abyss);
        first.visit(surface,north);
        first.hands(compass,null);
        t.assertTrue(first.use() && first.player.getServerWorld()==abyss,"First explorer did not enter");
        first.player.onTeleportationDone();
        var gate=ledger.arrival(a);
        t.assertTrue(gate!=null && abyss.getBlockEntity(gate) instanceof AnchorEntity g
                && g.compass() && g.partner()==null,"Missing shared compass landing");
        var axis=dev.deepwell.world.AbyssGenerator.land(abyss.getChunkManager().getNoiseConfig()).axis(0,0);
        double radius=Math.hypot(gate.getX()-axis.x(),gate.getZ()-axis.z());
        t.assertTrue(gate.equals(ledger.landing(0L)) && radius>=50 && radius<=85
                && Stratum.at(gate.getY())==Stratum.RIM,"Gate missed the central rim");
        var cfg=abyss.getChunkManager().getNoiseConfig();
        var dock=dev.deepwell.world.Transect.frame(dev.deepwell.world.AbyssGenerator.seed(cfg),
                dev.deepwell.world.AbyssGenerator.land(cfg),Stratum.RIM);
        int quay=dock.v(gate.getX(),gate.getZ());
        t.assertTrue(gate.equals(dock.point(0,254,quay)) && quay>=-73 && quay<=-67,
                "The first expedition did not arrive at the hoist "+gate);
        for(int v=quay+1;v<=-57;v++){
            var walk=dock.point(0,254,v);
            t.assertTrue(abyss.isAir(walk) && abyss.isAir(walk.up()) && !abyss.isAir(walk.down()),
                    "Obstruction or missing plank on the way to the hoist "+walk);
        }
        for(int y=231;y<=255;y++){
            var rope=dock.point(0,y,-56);
            t.assertTrue(abyss.getBlockState(rope).isOf(Catalog.ROPE)
                    && abyss.getBlockState(rope).canPlaceAt(abyss,rope),"Broken hoist rope "+rope);
        }
        for(int u=4;u<=31;u++){
            int v=dev.deepwell.world.Transect.hoistV(u),y=dev.deepwell.world.Transect.hoistY(u);
            var p=dock.point(u,y,v);
            t.assertTrue(!abyss.isAir(p) && abyss.isAir(p.up()) && abyss.isAir(p.up(2)),
                    "First switchback is blocked "+p);
        }
        second.visit(surface,south);
        second.hands(compass,null);
        t.assertTrue(second.use() && second.player.getServerWorld()==abyss,"Second explorer did not enter");
        second.player.onTeleportationDone();
        t.assertTrue(gate.equals(ledger.arrival(a)) && gate.equals(ledger.arrival(b))
                && north.equals(ledger.origin(a)) && south.equals(ledger.origin(b)),"Shared landing or independent departures missing");
        for (var p:new BlockPos[]{north,south})
            t.assertTrue(abyss.getChunkManager().getWorldChunk(p.getX()>>4,p.getZ()>>4)==null,
                    "Overworld coordinates loaded a distant Abyss chunk");
        var book=Folio.get(abyss);
        t.waitAndRun(2,()->{
            var boundary=gate.withY(Stratum.FOREST.top()-1);
            for (int i=0;i<2;i++) {
                var p=boundary.east(i);
                abyss.setBlockState(p.down(),Blocks.STONE.getDefaultState());
                abyss.setBlockState(p,Blocks.AIR.getDefaultState());
                abyss.setBlockState(p.up(),Blocks.AIR.getDefaultState());
            }
            first.visit(abyss,boundary);
            second.visit(abyss,boundary.east());
            t.waitAndRun(2,()->{
                t.assertTrue((book.visited(a)&3)==3 && (book.visited(b)&3)==3,"Visits shared or missing");
                second.close();
                first.visit(abyss,gate.up());
                surface.getChunk(north);
                first.click(gate);
                first.player.onTeleportationDone();
                t.assertTrue(first.player.getServerWorld()==surface && north.equals(first.player.getBlockPos()),"First return");
                t.assertTrue(ledger.arrival(a)==null && ledger.origin(a)==null && gate.equals(ledger.arrival(b))
                        && south.equals(ledger.origin(b)) && ledger.inUse(gate),"Exit cancelled another explorer's offline reservation");
                try (var rejoined=new Explorer(t,"SouthDiver",b)) {
                    t.assertTrue(rejoined.player.getServerWorld()==abyss && rejoined.player.getBlockY()==boundary.getY(),
                            "Reconnected to wrong dimension or layer");
                    rejoined.visit(abyss,gate.up());
                    surface.getChunk(south);
                    rejoined.click(gate);
                    rejoined.player.onTeleportationDone();
                    t.assertTrue(rejoined.player.getServerWorld()==surface && south.equals(rejoined.player.getBlockPos()),
                            "Reconnected explorer returned to wrong gate");
                    t.assertTrue(ledger.arrival(b)==null && ledger.origin(b)==null,"Leaked reservations");
                    t.assertTrue(first.count(compass)==1 && rejoined.count(compass)==1,"Missing compass after reconnect");
                    t.assertTrue(surface.getBlockState(north.down()).isOf(Blocks.STONE)
                            && surface.getBlockState(south.down()).isOf(Blocks.STONE)
                            && abyss.getBlockState(gate).isOf(Content.GATE),"Unexpected block change after both returns");
                    // Simulate an old cell-zero landing in a neighbouring well.
                    // It must remain usable by its owner, but not by new arrivals.
                    var old=gate.add(352,0,0);
                    var owner=java.util.UUID.randomUUID();
                    var oldState=abyss.getBlockState(old);
                    abyss.setBlockState(old,Content.GATE.getDefaultState());
                    ((AnchorEntity)abyss.getBlockEntity(old)).makeCompassLanding();
                    ledger.rememberCompass(owner,old,south,0L);
                    try(var guest=new Explorer(t,"NewDiver")){
                        guest.visit(surface,north);
                        guest.hands(compass,null);
                        t.assertTrue(guest.use(),"Could not bypass a remote legacy gate");
                        guest.player.onTeleportationDone();
                        var fresh=ledger.arrival(guest.player.getUuid());
                        t.assertTrue(fresh!=null && Math.hypot(fresh.getX()-axis.x(),fresh.getZ()-axis.z())<=85
                                && old.equals(ledger.arrival(owner)) && south.equals(ledger.origin(owner))
                                && abyss.getBlockEntity(old) instanceof AnchorEntity,"Remote reservation or central gate lost");
                        ledger.forget(guest.player.getUuid());
                    } finally {
                        ledger.rememberCompass(owner,gate,south,0L);
                        ledger.forget(owner);
                        abyss.setBlockState(old,oldState);
                    }
                    // Standing on top of a sealed gate is not a usable return.
                    var roof=gate.up();
                    var open=abyss.getBlockState(roof);
                    abyss.setBlockState(roof,Blocks.STONE.getDefaultState());
                    ledger.rememberCompass(owner,gate,south,0L);
                    try(var visitor=new Explorer(t,"RimDiver")){
                        visitor.visit(surface,north);
                        visitor.hands(compass,null);
                        t.assertTrue(visitor.use(),"Covered landing locked new arrivals out");
                        visitor.player.onTeleportationDone();
                        var fresh=ledger.arrival(visitor.player.getUuid());
                        t.assertTrue(fresh!=null && !gate.equals(fresh) && fresh.up().equals(visitor.player.getBlockPos())
                                && gate.equals(ledger.arrival(owner)) && abyss.getBlockState(roof).isOf(Blocks.STONE),
                                "Reused obstructed gate or changed another explorer's route");
                        ledger.forget(visitor.player.getUuid());
                    } finally {
                        abyss.setBlockState(roof,open);
                        ledger.rememberCompass(owner,gate,south,0L);
                        ledger.forget(owner);
                    }
                    t.complete();
                } finally { first.close(); }
            });
        });
    }
}
