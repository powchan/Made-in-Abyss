package dev.deepwell.probe;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.block.AnchorBlock;
import dev.deepwell.block.AnchorEntity;
import dev.deepwell.block.ReturnLedger;
import dev.deepwell.explore.Folio;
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
        var pos=new BlockPos(164,-43,-151);
        surface.setBlockState(pos,Blocks.BEDROCK.getDefaultState());
        surface.setBlockState(pos.up(),Blocks.AIR.getDefaultState());
        surface.setBlockState(pos.up(2),Blocks.AIR.getDefaultState());
        var first=new Explorer(t,"NorthDiver");
        var second=new Explorer(t,"SouthDiver");
        var a=first.player.getUuid();
        var b=second.player.getUuid();
        first.visit(surface,pos.up());
        first.hands(Content.DRILL,null);
        first.click(pos);
        first.hands(null,null);
        first.click(pos);
        first.player.onTeleportationDone();
        var gate=((AnchorEntity)surface.getBlockEntity(pos)).partner();
        t.assertTrue(gate!=null && first.player.getServerWorld()==abyss,"Owner did not enter");
        second.visit(surface,pos.up());
        second.click(pos);
        second.player.onTeleportationDone();
        var ledger=ReturnLedger.get(abyss);
        t.assertTrue(second.player.getServerWorld()==abyss && gate.equals(ledger.arrival(a))
                && gate.equals(ledger.arrival(b)),"Shared arrival missing");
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
                surface.getChunk(pos);
                first.click(gate);
                first.player.onTeleportationDone();
                t.assertTrue(first.player.getServerWorld()==surface && pos.up().equals(first.player.getBlockPos()),"First return");
                t.assertTrue(ledger.arrival(a)==null && gate.equals(ledger.arrival(b)),"Exit cancelled other reservation");
                t.assertTrue(!AnchorBlock.seal(surface,pos,first.player).isAccepted(),"Offline return path removed");
                try (var rejoined=new Explorer(t,"SouthDiver",b)) {
                    t.assertTrue(rejoined.player.getServerWorld()==abyss && rejoined.player.getBlockY()==boundary.getY(),
                            "Reconnected to wrong dimension or layer");
                    rejoined.visit(abyss,gate.up());
                    rejoined.click(gate);
                    rejoined.player.onTeleportationDone();
                    t.assertTrue(rejoined.player.getServerWorld()==surface && pos.up().equals(rejoined.player.getBlockPos()),
                            "Reconnected explorer returned to wrong gate");
                    t.assertTrue(!ledger.inUse(gate),"Leaked reservations");
                    t.assertTrue(AnchorBlock.seal(surface,pos,first.player).isAccepted(),"Owner could not seal after both exits");
                    t.assertTrue(surface.getBlockState(pos).isOf(Blocks.BEDROCK) && abyss.isAir(gate),"Unpaired gate left behind");
                    t.complete();
                } finally { first.close(); }
            });
        });
    }
}
