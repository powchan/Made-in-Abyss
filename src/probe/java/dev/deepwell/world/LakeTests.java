package dev.deepwell.world;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.*;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.*;
import net.minecraft.util.math.*;
import net.minecraft.world.chunk.*;

/** The initial lake must hold its own water without fluid cancellation or
 * missing neighbour updates. Check across actual world-oriented chunk seams. */
public final class LakeTests implements FabricGameTest {
    private static BlockState read(Map<ChunkPos,Chunk> map,BlockPos p){
        return map.get(new ChunkPos(p)).getBlockState(p);
    }
    private static int lake(TestContext t,ServerWorld w,long seed){
        var land=new Landform(seed);
        var a=Transect.frame(seed,land,Stratum.SEA);
        Map<ChunkPos,Chunk> map=new HashMap<>();
        for(int u=-32;u<=32;u+=16)for(int v=-91;v<=-27;v+=16){
            var pos=new ChunkPos(a.point(u,-134,v));
            var chunk=new ProtoChunk(pos,UpgradeData.NO_UPGRADE_DATA,w,
                    w.getRegistryManager().get(RegistryKeys.BIOME),null);
            for(var section:chunk.getSectionArray())section.lock();
            try{
                SiteBuilder.generate(chunk,land,seed);
                NaturalSites.generate(chunk,land,seed);
                map.put(pos,chunk);
            }finally{for(var section:chunk.getSectionArray())section.unlock();}
        }
        int sources=0,cracks=0,leads=0;
        for(int u=-30;u<=30;u++)for(int v=-83;v<=-35;v++){
            for(int h=-140;h<=-133;h++){
                var p=a.point(u,h,v);
                if(!read(map,p).isOf(Blocks.WATER))continue;
                sources++;
                if(read(map,p.up()).isAir())leads++;
                for(Direction d:Direction.values())if(d!=Direction.UP){
                    var near=p.offset(d);
                    if(read(map,near).isAir())throw new AssertionError("Free spill "+seed+" "+p+" facing "+d);
                    if(!new ChunkPos(near).equals(new ChunkPos(p)))cracks++;
                }
            }
        }
        t.assertTrue(sources>6000&&leads>290&&cracks>160,"Dry or sealed lake "+seed+" "+sources+" "+leads+" "+cracks);
        for(int v=-70;v<=-42;v++){
            var floor=a.point(1,-133,v);
            t.assertTrue(read(map,floor).isOf(Blocks.PACKED_ICE)&&read(map,floor.up()).isAir()&&
                    read(map,floor.up(2)).isAir(),"No landing path "+seed+" "+floor);
        }
        for(var p:List.of(a.point(-8,-138,-61),a.point(9,-138,-56),a.point(0,-138,-65)))
            t.assertTrue(read(map,p).isOf(Blocks.WATER),"Lost fish pocket "+seed+" "+p);
        var core=a.point(0,-141,-59);
        t.assertTrue(read(map,core).isOf(Catalog.FLOE)&&read(map,core.down(3)).isAir(),"Lake no longer suspended");
        return sources;
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="suspended-water",tickLimit=1400)
    public void iceAcrossSeams(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var turns=new HashMap<String,Integer>();
        int volume=0,count=0;
        for(int i=0;count<16&&i<512;i++){
            long seed=750714L+39371L*i;
            var front=Transect.frame(seed,new Landform(seed),Stratum.SEA);
            String turn=front.dx()+"/"+front.dz();
            if(turns.getOrDefault(turn,0)==4)continue;
            turns.merge(turn,1,Integer::sum);
            count++;
            volume+=lake(t,w,seed);
        }
        t.assertTrue(count==16&&turns.size()==4,"Missing orientation "+turns);
        Deepwell.LOG.info("[LAKE] 16 seeds, four orientations, {} suspended water sources checked",volume);
        t.complete();
    }
}
