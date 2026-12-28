package dev.deepwell.world;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.PrayerRemains;
import dev.deepwell.probe.Explorer;
import dev.deepwell.ruins.Surveyor;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.state.property.Properties;
import net.minecraft.test.*;
import net.minecraft.util.math.*;
import net.minecraft.world.chunk.*;

public final class BurialTests implements FabricGameTest {
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="burial-brush",tickLimit=800)
    public void sharedExcavation(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var site=Landmark.forCell(seed,new Landform(seed),0,0,Stratum.RIM);
        try(var a=new Explorer(t,"Spade");var b=new Explorer(t,"Scribe")){
            a.hands(Items.BRUSH,null);
            b.hands(null,null);
            for(int h:new int[]{0,-7,-14}){
                var pos=site.point(-6,h+2,19);
                var before=w.getBlockState(pos);
                t.assertTrue(before.isOf(Catalog.REMAINS)&&!before.get(PrayerRemains.EXPOSED),"No burial "+pos);
                a.visit(w,site.point(-4,h+1,19));
                b.visit(w,site.point(-4,h+1,20));
                var tool=a.player.getMainHandStack();
                int wear=tool.getDamage();
                try{
                    b.click(pos);
                    t.assertTrue(w.getBlockState(pos).equals(before),"Empty hand uncovered niche "+pos);
                    a.player.getItemCooldownManager().remove(Items.BRUSH);
                    a.click(pos);
                    var opened=w.getBlockState(pos);
                    t.assertTrue(opened.get(PrayerRemains.EXPOSED)&&tool.getDamage()==wear+1,"No brush mark "+pos);
                    b.click(pos);
                    a.player.getItemCooldownManager().remove(Items.BRUSH);
                    a.click(pos);
                    t.assertTrue(w.getBlockState(pos).equals(opened)&&tool.getDamage()==wear+1,"Repeat use "+pos);
                    t.assertTrue(Block.getDroppedStacks(opened,w,pos,null,b.player,tool).isEmpty(),"Burials are not loot");
                }finally{w.setBlockState(pos,before);}
            }
        }
        t.complete();
    }

    private static double topAt(net.minecraft.util.shape.VoxelShape solid,Direction direction,double offset){
        double x=.5+offset*direction.getOffsetX(),z=.5+offset*direction.getOffsetZ(),top=0;
        for(Box box:solid.getBoundingBoxes()){
            if(x>box.minX&&x<box.maxX&&z>box.minZ&&z<box.maxZ)top=Math.max(top,box.maxY);
        }
        return top;
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="burial-steps",tickLimit=800)
    public void returnByTheSameStairs(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var combinations=new HashSet<String>();
        int[] totals=new int[2];
        for(int i=0;i<1000&&combinations.size()<36;i++){
            var land=new Landform(i);
            var tower=Landmark.forCell(i,land,0,0,Stratum.RIM);
            if(!combinations.add(tower.dx()+":"+tower.dz()+":"+tower.y()))continue;
            var path=new LinkedHashMap<BlockPos,Direction>();
            for(int z=5;z<=15;z++)path.put(tower.point(0,0,z),null);
            var out=Direction.fromVector(-tower.dx(),0,-tower.dz());
            t.assertTrue(out!=null,"No direction");
            for(int n=1;n<=7;n++){
                for(int u=-1;u<=0;u++)path.put(tower.point(u,1-n,15+n),out);
                for(int u=2;u<=3;u++)path.put(tower.point(u,-6-n,23-n),out.getOpposite());
            }
            for(int u=-1;u<=3;u++)path.put(tower.point(u,-7,23),null);
            for(int u=0;u<=3;u++)path.put(tower.point(u,-14,15),null);
            for(int v=16;v<=24;v++)path.put(tower.point(0,-14,v),null);
            var niches=new LinkedHashMap<BlockPos,Direction>();
            for(int s:new int[]{-1,1})for(int z=19;z<=23;z+=2)for(int h:new int[]{2,-5,-12})
                niches.put(tower.point(s*6,h,z),s<0?out.rotateYClockwise():out.rotateYCounterclockwise());
            var steps=new HashMap<BlockPos,double[]>();
            var chunks=new HashSet<ChunkPos>();
            path.keySet().forEach(p->chunks.add(new ChunkPos(p)));
            niches.keySet().forEach(p->chunks.add(new ChunkPos(p)));
            for(ChunkPos cp:chunks){
                var chunk=new ProtoChunk(cp,UpgradeData.NO_UPGRADE_DATA,w,w.getRegistryManager().get(RegistryKeys.BIOME),null);
                for(var sec:chunk.getSectionArray())sec.lock();
                try{
                    for(var p:path.keySet())if(cp.equals(new ChunkPos(p)))for(int j=1;j<=3;j++){
                        int h=p.getY()+j;
                        chunk.getSection(chunk.getSectionIndex(h)).setBlockState(p.getX()&15,h&15,p.getZ()&15,
                                Blocks.STONE.getDefaultState(),false);
                    }
                    SiteBuilder.generate(chunk,land,i);
                    NaturalSites.generate(chunk,land,i);
                    path.forEach((p,dir)->{
                        if(!cp.equals(new ChunkPos(p)))return;
                        var b=chunk.getBlockState(p);
                        t.assertTrue(!b.getCollisionShape(chunk,p).isEmpty()&&b.getFluidState().isEmpty(),"Floor "+p);
                        if(dir!=null){
                            t.assertTrue(b.get(Properties.HORIZONTAL_FACING)==dir,"Reversed stair "+p);
                            var shape=b.getCollisionShape(chunk,p);
                            steps.put(p,new double[]{p.getY()+topAt(shape,dir,.24),p.getY()+topAt(shape,dir,-.24)});
                        }else{
                            int v=tower.v(p.getX(),p.getZ());
                            double surface=b.isOf(Blocks.DIRT_PATH)&&v>=5&&v<=10?15/16d:1;
                            t.assertTrue(topAt(b.getCollisionShape(chunk,p),out,.24)==surface,"Incomplete landing "+p+" "+b);
                        }
                        for(int k=1;k<=3;k++){
                            var pos=p.up(k);
                            var s=chunk.getBlockState(pos);
                            t.assertTrue(s.getCollisionShape(chunk,pos).isEmpty()&&s.getFluidState().isEmpty(),"Stair blocked "+pos+" "+s);
                        }
                        totals[0]++;
                    });
                    niches.forEach((p,dir)->{
                        if(!cp.equals(new ChunkPos(p)))return;
                        var state=chunk.getBlockState(p);
                        t.assertTrue(state.isOf(Catalog.REMAINS)&&state.get(Properties.HORIZONTAL_FACING)==dir,"Niche "+p);
                        totals[1]++;
                    });
                }finally{for(var sec:chunk.getSectionArray())sec.unlock();}
            }
            for(int flight=0;flight<2;flight++)for(int lane=-1;lane<=0;lane++){
                int u=3*flight+lane;
                double level=tower.y()-flight*7+1;
                for(int n=1;n<=7;n++){
                    var pos=tower.point(u,1-flight*7-n,flight==0?15+n:23-n);
                    var pair=steps.get(pos);
                    t.assertTrue(pair!=null,"Missing stair at "+pos);
                    for(double h:pair){
                        t.assertTrue(level>=h&&level-h<=.5,"Climb requires jumping at "+pos+" "+level+" to "+h);
                        level=h;
                    }
                }
                t.assertTrue(level==tower.y()-flight*7-5.5,"Last step misses landing");
            }
        }
        t.assertTrue(combinations.size()==36&&totals[1]==36*18,"Incomplete coverage "+combinations.size());
        Deepwell.LOG.info("[BURIAL] 36 orientation-height cases. {} dry columns, {} figures",totals[0],totals[1]);
        t.complete();
    }
}
