package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.depth.Band;
import dev.deepwell.probe.Explorer;
import dev.deepwell.world.Stratum;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.GameRules;

public final class RoostTests implements FabricGameTest {
    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=400)
    public void sevenRoostsAndCooldowns(TestContext t) {
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var p=new BlockPos(-56,239,72);
        Explorer.whenReady(t,w,()->{
            var rule=w.getGameRules().get(GameRules.DO_MOB_SPAWNING);
            boolean original=rule.get();
            try (var e=new Explorer(t,"Keeper")) {
                for(var s:Stratum.values()){
                    var pos=p.withY(s.top()-40);
                    var b=Band.of(s);
                    platform(w,pos);
                    w.setBlockState(pos,b.state("nest"),Block.NOTIFY_LISTENERS);
                    e.visit(w,pos.north(4));
                    e.player.getInventory().clear();
                    e.hands(b.item("fruit"),null);
                    e.player.getMainHandStack().setCount(2);
                    rule.set(false,w.getServer());
                    e.click(pos);
                    t.assertTrue(e.count(b.item("fruit"))==2 && !e.player.getItemCooldownManager().isCoolingDown(b.item("nest")),
                                 "Disabled spawns consumed fruit "+s);
                    rule.set(true,w.getServer());
                    e.click(pos);
                    var zone=new Box(pos).expand(4);
                    var guests=w.getEntitiesByClass(Resident.class,zone,r->r.isAlive() && Species.of(r.getType()).band==b);
                    t.assertTrue(guests.size()==1 && e.count(b.item("fruit"))==1,"Lure failed "+s);
                    e.click(pos);
                    t.assertTrue(e.count(b.item("fruit"))==1 && e.player.getItemCooldownManager().isCoolingDown(b.item("nest"))
                            && w.getEntitiesByClass(Resident.class,zone,r->r.isAlive()).size()==1,"Repeated lure "+s);
                    guests.get(0).discard();
                }
            } finally {
                rule.set(original,w.getServer());
            }
            t.complete();
        },p);
    }

    private void platform(ServerWorld w, BlockPos pos) {
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)for(int y=-1;y<4;y++) {
            w.setBlockState(pos.add(x,y,z),(y==-1?Blocks.STONE:Blocks.AIR).getDefaultState(),Block.NOTIFY_LISTENERS);
        }
    }
}
