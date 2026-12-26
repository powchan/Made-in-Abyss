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
    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=600)
    public void sharedGateSurvivesReconnect(TestContext t) {
        var surface=t.getWorld();
        var abyss=surface.getServer().getWorld(Deepwell.ABYSS);
        var north=new BlockPos(164,76,-151);
        var south=north.south(2).up();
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
        second.visit(surface,south);
        second.hands(compass,null);
        t.assertTrue(second.use() && second.player.getServerWorld()==abyss,"Second explorer did not enter");
        second.player.onTeleportationDone();
        t.assertTrue(gate.equals(ledger.arrival(a)) && gate.equals(ledger.arrival(b))
                && north.equals(ledger.origin(a)) && south.equals(ledger.origin(b)),"Shared landing or independent departures missing");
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
                        && south.equals(ledger.origin(b)),"Exit cancelled another explorer's offline reservation");
                try (var rejoined=new Explorer(t,"SouthDiver",b)) {
                    t.assertTrue(rejoined.player.getServerWorld()==abyss && rejoined.player.getBlockY()==boundary.getY(),
                            "Reconnected to wrong dimension or layer");
                    rejoined.visit(abyss,gate.up());
                    rejoined.click(gate);
                    rejoined.player.onTeleportationDone();
                    t.assertTrue(rejoined.player.getServerWorld()==surface && south.equals(rejoined.player.getBlockPos()),
                            "Reconnected explorer returned to wrong gate");
                    t.assertTrue(!ledger.inUse(gate) && ledger.origin(b)==null,"Leaked reservations");
                    t.assertTrue(first.count(compass)==1 && rejoined.count(compass)==1,"Missing compass after reconnect");
                    t.assertTrue(surface.getBlockState(north.down()).isOf(Blocks.STONE)
                            && surface.getBlockState(south.down()).isOf(Blocks.STONE)
                            && abyss.getBlockState(gate).isOf(Content.GATE),"Unexpected block change after both returns");
                    t.complete();
                } finally { first.close(); }
            });
        });
    }
}
