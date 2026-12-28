package dev.deepwell.explore;

import dev.deepwell.Deepwell;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.Landform;
import java.util.Arrays;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.*;
import net.minecraft.test.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

/** Reproduce one 632-segment survival line in an isolated test world. Timings
 * include only lookup. World updates and network latency are not measured. */
public final class RopeColumnTests implements FabricGameTest {
    private static BlockPos original(World w,BlockPos pos){
        var end=pos.down();
        while(!w.isOutOfHeightLimit(end)&&w.getBlockState(end).isOf(Catalog.ROPE))end=end.down();
        return end;
    }
    private static long measure(World w,BlockPos start,boolean prior){
        long time=System.nanoTime();
        int sum=0;
        for(int i=0;i<232;i++){
            var at=start.down(i&15);
            sum+=(prior?original(w,at):RopeBlock.tail(w,at)).getY();
        }
        long elapsed=System.nanoTime()-time;
        if(sum!=232*(start.getY()-632))throw new AssertionError("Unexpected rope end "+sum);
        return elapsed;
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="rope-column",tickLimit=400)
    public void longestLine(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var axis=new Landform(Surveyor.seed(w)).axis(0,0);
        var start=new BlockPos(axis.x(),255,axis.z());
        var chunk=w.getChunk(start);
        var saved=new BlockState[640];
        for(int i=0;i<saved.length;i++)saved[i]=chunk.getBlockState(start.down(i));
        try{
            for(int i=0;i<632;i++)w.setBlockState(start.down(i),
                    Catalog.ROPE.getDefaultState().with(RopeBlock.GUIDED,i==20),Block.FORCE_STATE);
            w.setBlockState(start.down(632),Blocks.STONE.getDefaultState(),Block.FORCE_STATE);
            for(int i=0;i<632;i+=7){
                var at=start.down(i);
                t.assertTrue(original(w,at).equals(RopeBlock.tail(w,at)),"Different lookup at "+at);
            }
            long[] a=new long[9],b=new long[9];
            for(int i=-4;i<a.length;i++){
                boolean prior=(i&1)==0;
                long first=measure(w,start,prior);
                long last=measure(w,start,!prior);
                if(i>=0){a[i]=prior?first:last;b[i]=prior?last:first;}
            }
            Arrays.sort(a);Arrays.sort(b);
            Deepwell.LOG.info("[ROPE] Median ns per 232 long lookups. Before {} now {} (9 alternating pairs)",a[4],b[4]);
            for(int i=632;i<saved.length;i++)w.setBlockState(start.down(i),Catalog.ROPE.getDefaultState(),Block.FORCE_STATE);
            t.assertTrue(w.isOutOfHeightLimit(RopeBlock.tail(w,start)),"Last row read past height limit");
            for(int i:new int[]{631,503,201,119,22,3,1}){
                w.setBlockState(start.down(i),Blocks.AIR.getDefaultState(),Block.FORCE_STATE);
                t.assertTrue(RopeBlock.tail(w,start).equals(start.down(i)),"Skipped gap "+i);
            }
        }finally{
            for(int i=0;i<saved.length;i++)w.setBlockState(start.down(i),saved[i],Block.FORCE_STATE);
        }
        t.complete();
    }
}
