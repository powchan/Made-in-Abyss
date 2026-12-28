package dev.deepwell.field;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.block.RelayBlock;
import dev.deepwell.explore.Folio;
import dev.deepwell.probe.Explorer;
import dev.deepwell.world.Stratum;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Random;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.GameMode;

public final class SurveyChecks implements FabricGameTest {
    private static final Direction[] COMPASS = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=500)
    public void spectatorBecomesExplorer(TestContext t) {
        var world = t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var e = new Explorer(t,"ModeSwitch");
        e.player.changeGameMode(GameMode.SPECTATOR);
        e.visit(world,new BlockPos(7,155,9));
        var book = Folio.get(world);
        var id = e.player.getUuid();
        t.waitAndRun(2,()->{
            t.assertTrue(book.visited(id)==0,"Spectator unlocked a layer");
            e.player.changeGameMode(GameMode.SURVIVAL);
            t.waitAndRun(2,()->{
                try {
                    t.assertTrue((book.visited(id)&(1<<Stratum.FOREST.ordinal()))!=0,
                            "Survival player missing layer after leaving spectator mode");
                    t.complete();
                } finally {
                    e.close();
                }
            });
        });
    }

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=500)
    public void snapshotAndSameTickChanges(TestContext t) {
        var world = t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var p = new BlockPos(-17,271,-18);
        var q = p.east(12);
        world.getChunk(q);
        world.setBlockState(p,Blocks.AIR.getDefaultState());
        world.setBlockState(p.up(),Blocks.AIR.getDefaultState());
        var before = new Survey(world,q,0);
        var source = new Survey(world,p,0).read(p);
        var distal = before.read(q);
        t.assertTrue(distal.imported()==0 && distal.exported()==0 && source.imported()==0 && source.exported()==0,
                "Unexpected initial field transfer");
        world.setBlockState(p,Content.DEEP_RELAY.getDefaultState().with(RelayBlock.FACING,Direction.EAST));
        var east = new Survey(world,q,0);
        t.assertTrue(east.read(q).equals(distal) && new Survey(world,p,0).read(p).equals(source),
                "Old placement changed the field");
        var state=world.getBlockState(p);
        world.setBlockState(p.up(),Blocks.REDSTONE_BLOCK.getDefaultState());
        t.assertTrue(world.getBlockState(p)==state && new Survey(world,q,0).read(q).equals(distal),
                "Redstone changed retired block");
        world.removeBlock(p.up(),false);
        t.assertTrue(world.getBlockState(p)==state && new Survey(world,q,0).read(q).equals(distal),
                "Retired relay reactivated");
        world.setBlockState(p,world.getBlockState(p).with(RelayBlock.FACING,Direction.NORTH));
        t.assertTrue(new Survey(world,q,0).read(q).equals(distal) && east.read(q).equals(distal),"Rotation or snapshot error");
        world.setBlockState(p,Content.RELAY.getDefaultState().with(RelayBlock.FACING,Direction.EAST));
        t.assertTrue(new Survey(world,q,0).read(q).equals(distal) && new Survey(world,p,0).read(p).equals(source),
                "In-place replacement altered pressure");
        world.removeBlock(p,false);
        t.assertTrue(new Survey(world,q,0).read(q).equals(distal) && before.read(q).equals(distal),"Ghost relay");
        t.complete();
    }

    private static volatile double digest;

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=500)
    public void surveyLoad(TestContext t) {
        if (!"true".equals(System.getenv("DEEPWELL_BENCH"))) { t.complete(); return; }
        var w = t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var center = new BlockPos(80,275,80);
        var sites = new ArrayList<BlockPos>();
        for (int y=270;y<=273;y++) for (int x=64;x<96;x++) for(int z=64;z<96;z++)
            sites.add(new BlockPos(x,y,z));
        Collections.shuffle(sites,new Random(246810L));
        for (int x=3;x<=6;x++) for (int z=3;z<=6;z++) w.getChunk(x,z);
        var model = new FieldModel(dev.deepwell.ruins.Surveyor.seed(w),Expeditions.config().stratumStrength);
        int placed=0;
        for(int n:new int[]{0,64,512,4096}) {
            while (placed<n) {
                int k=placed++, dir=(k/2)%4;
                var p=sites.get(k);
                var b=(k&1)==0?Content.DEEP_RELAY:Content.RELAY;
                w.setBlockState(p,b.getDefaultState().with(RelayBlock.FACING,COMPASS[dir]),Block.NOTIFY_LISTENERS);
                t.assertTrue(w.getBlockState(p).isOf(b) && w.getBlockEntity(p) instanceof dev.deepwell.block.RelayEntity,
                        "Missing historical block at "+p);
            }
            var survey = new Survey(w,center,12);
            for (int x=-12;x<=12;x+=2) for (int z=-12;z<=12;z+=2) {
                var p=center.add(x,0,z);
                double a=model.natural(p.getX(),p.getY(),p.getZ());
                var b=survey.read(p);
                t.assertTrue(Math.abs(a-b.strength())<1e-9 && b.imported()==0 && b.exported()==0,
                             "Grid mismatch at "+p+" N="+n);
            }
            for(int op=0;op<3;op++) measure(w,center,n,op);
        }
        for(var p:sites) w.removeBlock(p,false);
        t.complete();
    }

    private static void measure(ServerWorld w,BlockPos c,int count,int op) {
        int rounds=op==2?240:720;
        var ns=new long[rounds];
        var mem=new long[rounds];
        var bean=(com.sun.management.ThreadMXBean)java.lang.management.ManagementFactory.getThreadMXBean();
        long id=Thread.currentThread().getId();
        double sink=0;
        for (int j=-rounds/2;j<rounds;j++) {
            var p=op==0?c:c.add(Math.floorMod(j,17)-8,Math.floorMod(j,7)-3,Math.floorMod(j,13)-6);
            long allocated=bean.getThreadAllocatedBytes(id);
            long start=System.nanoTime();
            var view=new Survey(w,p,op==2?12:0);
            if (op==2) {
                for(int x=-12;x<=12;x+=2)for(int z=-12;z<=12;z+=2)
                    sink+=view.read(p.add(x,0,z)).strength();
                sink+=view.read(p.up(6)).strength()+view.read(p.up(12)).strength();
            } else sink+=view.read(p).strength();
            long elapsed=System.nanoTime()-start, size=bean.getThreadAllocatedBytes(id)-allocated;
            if(j>=0){ns[j]=elapsed;mem[j]=size;}
        }
        digest=sink;
        Arrays.sort(ns);
        Arrays.sort(mem);
        Deepwell.LOG.info("BENCH anchors={} op={} rounds={} ns50={} ns95={} bytes50={} digest={}",
                count,op,rounds,ns[rounds/2],ns[rounds*95/100],mem[rounds/2],sink);
    }
}
