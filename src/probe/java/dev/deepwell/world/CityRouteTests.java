package dev.deepwell.world;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.CavePlant;
import dev.deepwell.ruins.Surveyor;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.*;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.*;
import net.minecraft.util.math.*;
import net.minecraft.world.chunk.*;

public final class CityRouteTests implements FabricGameTest {
    private static List<BlockPos> trail(long seed){
        var land=new Landform(seed);
        var front=Transect.frame(seed,land,Stratum.SEA);
        var city=Transect.frame(seed,land,Stratum.CITY);
        var village=Landmark.forCell(seed,land,0,0,Stratum.CITY);
        var result=new ArrayList<BlockPos>();
        for(int i=69;i>49;i--)result.add(front.point(0,-196,i));
        for(var p:CrownWalk.upper(front,city))result.add(city.point(p.u(),p.y()+1,p.v()));
        for(var p:CrownWalk.lower(village.y()))result.add(city.point(p.u(),p.y()+1,p.v()));
        for(int i=-38;i<=-30;i++)result.add(village.point(0,1,i));
        return result;
    }
    private static void trace(TestContext t,long seed,net.minecraft.world.BlockView w,BlockPos p){
        var floor=w.getBlockState(p.down());
        t.assertTrue(!floor.getCollisionShape(w,p.down()).isEmpty() && floor.getFluidState().isEmpty(),
                "No dry footing "+seed+" "+p+" "+floor);
        for(int i=0;i<=2;i++){
            var h=p.up(i);var state=w.getBlockState(h);
            t.assertTrue(state.getCollisionShape(w,h).isEmpty() && state.getFluidState().isEmpty(),
                    "Obstruction "+seed+" "+h+" "+state);
        }
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="capital-shore",tickLimit=800)
    public void arrivalToVillage(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var path=trail(seed);
        for(var p:path)trace(t,seed,w,p);
        Deepwell.LOG.info("[SHORE] loaded route from altar pool to village: {} columns",path.size());
        t.complete();
    }

    /** Stone all the way to the well is the worst case. Simulate it on
     * isolated protochunks, including the real landmark and natural-site passes. */
    private static void granite(TestContext t,ServerWorld w,long seed,List<BlockPos> path,Map<BlockPos,Block> landmarks){
        Map<ChunkPos,List<BlockPos>> local=new HashMap<>();
        BlockPos before=path.get(0);
        for(var p:path){
            int rise=p.getY()-before.getY();
            t.assertTrue(rise>=-1 && rise<=0 && Math.abs(p.getX()-before.getX())<=1 &&
                    Math.abs(p.getZ()-before.getZ())<=1,"Forced climb or jump "+seed+" "+p);
            local.computeIfAbsent(new ChunkPos(p),k->new ArrayList<>()).add(p);
            before=p;
        }
        var land=new Landform(seed);
        for(var p:landmarks.keySet())local.computeIfAbsent(new ChunkPos(p),k->new ArrayList<>());
        local.forEach((pos,points)->{
            var chunk=new ProtoChunk(pos,UpgradeData.NO_UPGRADE_DATA,w,
                    w.getRegistryManager().get(RegistryKeys.BIOME),null);
            for(ChunkSection section:chunk.getSectionArray())section.lock();
            try{
                for(var p:points)for(int i=0;i<=2;i++){
                    var a=p.up(i);
                    chunk.getSection(chunk.getSectionIndex(a.getY())).setBlockState(a.getX()&15,a.getY()&15,
                            a.getZ()&15,Blocks.STONE.getDefaultState(),false);
                }
                SiteBuilder.generate(chunk,land,seed);
                NaturalSites.generate(chunk,land,seed);
                for(var p:points)trace(t,seed,chunk,p);
                landmarks.forEach((p,expected)->{
                    if(!new ChunkPos(p).equals(pos))return;
                    var actual=chunk.getBlockState(p);
                    t.assertTrue(actual.isOf(expected),"Lost "+expected+" seed "+seed+" at "+p+" found "+actual);
                    if(expected==Catalog.FLOWER)t.assertTrue(actual.get(CavePlant.RIPE),"Unripe by the road");
                });
            } finally {for(ChunkSection section:chunk.getSectionArray())section.unlock();}
        });
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="city-rock",tickLimit=300)
    public void shelterCeilings(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var f=Transect.frame(42L,new Landform(42L),Stratum.CITY);
        var pos=new ChunkPos(f.point(-76,-258,47));
        var chunk=new ProtoChunk(pos,UpgradeData.NO_UPGRADE_DATA,w,
                w.getRegistryManager().get(RegistryKeys.BIOME),null);
        var b=new SiteBuilder(chunk,f,pos.getStartX(),pos.getStartZ());
        for(ChunkSection section:chunk.getSectionArray())section.lock();
        try{
            int v=b.front,h=-258;
            for(int i=0;i<=7;i++){
                int u=b.left+i;
                b.fill(u,h,v,u,h+i-1,v,Blocks.TERRACOTTA);
                if(i>0)b.set(u,h+i-1,v,Blocks.SMOOTH_SANDSTONE);
                if(i==5)b.set(u,h+i-1,v,Blocks.OCHRE_FROGLIGHT);
                b.set(u,h+i,v,Blocks.GLOW_LICHEN);
                b.trimSurface(u,h,v);
                for(int k=0;k<=i;k++)t.assertTrue(chunk.getBlockState(f.point(u,h+k,v)).isAir()==(i<7),
                        "Ceiling trim depth "+i+" height "+k);
            }
            int u=b.right;
            b.set(u,h,v,Blocks.RED_SANDSTONE);
            b.set(u,h+1,v,Catalog.CASE);
            b.trimSurface(u,h,v);
            t.assertTrue(chunk.getBlockState(f.point(u,h,v)).isOf(Blocks.RED_SANDSTONE)
                    &&chunk.getBlockState(f.point(u,h+1,v)).isOf(Catalog.CASE),"Trim cut a structure");
            t.assertTrue(ClockMeadow.cutsRuins(-76,-260,50,9)
                    && !ClockMeadow.cutsRuins(45,-260,50,9)
                    && !ClockMeadow.cutsRuins(-76,-195,50,9),"Unexpected meadow reservation");
        }finally{for(ChunkSection section:chunk.getSectionArray())section.unlock();}
        t.complete();
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="city-meadow",tickLimit=1600)
    public void fromVillageToCamp(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var covered=new HashSet<String>();
        int checked=0;
        for(long seed=0;seed<4096&&(checked<64||covered.size()<36);seed++){
            var land=new Landform(seed);
            var f=Transect.frame(seed,land,Stratum.CITY);
            int y=Landmark.forCell(seed,land,0,0,Stratum.CITY).y();
            if(!covered.add(f.dx()+":"+f.dz()+":"+y)&&checked>=64)continue;
            var path=new ArrayList<BlockPos>();
            for(int v=25;v>16;v--)path.add(f.point(0,y+1,v));
            for(int u=0;u>=-51;u--)path.add(f.point(u,ClockMeadow.ridge(u,y)+1,16));
            for(int v=17;v<=31;v++)path.add(f.point(-51,ClockMeadow.turn(v)+1,v));
            for(int u=-52;u>=-66;u--)path.add(f.point(u,-271,31));
            for(int v=30;v>=2;v--)path.add(f.point(-66,ClockMeadow.camp(v)+1,v));
            var landmarks=new HashMap<BlockPos,Block>(Map.of(
                ClockMeadow.fork(f,y),Catalog.CASE, ClockMeadow.first(f),Catalog.CASE,
                ClockMeadow.second(f),Catalog.CASE, f.point(-63,-276,0),Catalog.CASE,
                f.point(-22,-240,8),Blocks.OCHRE_FROGLIGHT, f.point(-26,-240,12),Blocks.OCHRE_FROGLIGHT,
                f.point(-39,-246,25),Blocks.OCHRE_FROGLIGHT, f.point(-43,-246,21),Blocks.OCHRE_FROGLIGHT,
                f.point(-58,-271,33),Catalog.FLOWER, f.point(-58,-271,37),Catalog.FALSE_BLOOM));
            for(int i=0;i<5;i++)for(int h=-276;h<=-271;h++)
                landmarks.put(f.point(-76+i*6,h,45+Math.abs(i-2)),Blocks.CUT_RED_SANDSTONE);
            for(int u=-69;u<=-65;u++)landmarks.put(f.point(u,-261,45),Blocks.CUT_RED_SANDSTONE);
            granite(t,w,seed,path,landmarks);
            checked++;
        }
        t.assertTrue(covered.size()==36,"Missing meadow turns/heights "+covered.size());
        Deepwell.LOG.info("[MEADOW] {} seeds, {} turns/heights. 120 downhill columns, 10 landmarks and all five supports intact",checked,covered.size());
        t.complete();
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="capital-grid",tickLimit=1300)
    public void everyOrientationAndVillageFloor(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var covered=new HashSet<String>();
        for(long seed=0;seed<4096&&covered.size()<36;seed++){
            var land=new Landform(seed);
            var sea=Transect.frame(seed,land,Stratum.SEA);
            var city=Transect.frame(seed,land,Stratum.CITY);
            var village=Landmark.forCell(seed,land,0,0,Stratum.CITY);
            var a=CrownWalk.upper(sea,city).get(0);
            if(covered.add(a.u()+":"+a.v()+":"+village.y()))granite(t,w,seed,trail(seed),Map.of());
        }
        t.assertTrue(covered.size()==36,"Missing orientations or floor heights "+covered.size());
        Deepwell.LOG.info("[SHORE] All {} turns and village heights traversable in solid rock",covered.size());
        t.complete();
    }
}
