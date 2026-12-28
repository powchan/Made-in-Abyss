package dev.deepwell.world;

import dev.deepwell.Deepwell;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.ProtoChunk;
import net.minecraft.world.chunk.UpgradeData;
import net.minecraft.world.gen.chunk.ChunkGeneratorSettings;
import net.minecraft.world.gen.noise.NoiseConfig;

/** Unlike the pure terrain survey, use Minecraft world seeds and run the
 * production generator, including terrain, vegetation, sites and heightmaps.
 * These protochunks are never registered with the world's chunk manager. */
public final class ShaftTests implements FabricGameTest {
    private static final int BASE=-360, REACH=12, ALBUM=750714;

    private static NoiseConfig config(ServerWorld w,long seed) {
        return NoiseConfig.create(ChunkGeneratorSettings.createMissingSettings(),
                w.getRegistryManager().get(RegistryKeys.NOISE_PARAMETERS).getReadOnlyWrapper(),seed);
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="open-shaft",tickLimit=900)
    public void actualRopeLines(TestContext t) {
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        t.assertTrue(AbyssGenerator.seed(config(w,w.getSeed()))==AbyssGenerator.seed(w.getChunkManager().getNoiseConfig()),
                "Noise settings do not reproduce the running world's terrain seed");
        new Run(t,w).step();
    }

    private static final class Run {
        final TestContext t;
        final ServerWorld w;
        final int span="audit".equals(System.getenv("DEEPWELL_PROSPECTS"))?128:4;
        final Map<Integer,Integer> barriers=new TreeMap<>(), offsets=new TreeMap<>();
        int cursor,chunks;
        Run(TestContext t,ServerWorld w){this.t=t;this.w=w;}

        void step(){
            boolean reference=cursor==0;
            long seed=reference?ALBUM:cursor-1-span;
            var noise=config(w,seed);
            var axis=AbyssGenerator.land(noise).axis(0,0);
            var scene=new HashMap<ChunkPos,ProtoChunk>();
            int first=bottom(scene,noise,axis.x(),axis.z());
            int radius=findSquare(scene,noise,axis);
            if(reference){
                t.assertTrue(axis.x()==-24&&axis.z()==-9&&first==-378,
                        "Photographed shaft does not match generated shaft: "+axis+", Y="+first);
                Deepwell.LOG.info("[SHAFT] reference seed={} axis={} first={} radius={}",seed,axis,first,radius);
            }else{
                if(first>=BASE)barriers.merge(first,1,Integer::sum);
                offsets.merge(radius,1,Integer::sum);
                chunks+=scene.size();
            }
            if(radius<0)Deepwell.LOG.info("[SHAFT] no clear 2x2 seed={} axis={} first={}",seed,axis,first);
            if(++cursor<=2*span){
                t.waitAndRun(1,this::step);
                return;
            }
            int count=barriers.values().stream().mapToInt(Integer::intValue).sum();
            Deepwell.LOG.info("[SHAFT] worlds={} chunks={} blocked={} first={} square={}",
                    2*span,chunks,count,barriers,offsets);
            t.assertTrue(!offsets.containsKey(-1),"No neighbouring rope route in "+offsets.get(-1)+" worlds");
            t.complete();
        }

        int findSquare(Map<ChunkPos,ProtoChunk> scene,NoiseConfig noise,Landform.Axis centre) {
            boolean[][] clear=new boolean[REACH*2+1][REACH*2+1];
            for(int radius=0;radius<=REACH;radius++){
                for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++){
                    if(Math.max(Math.abs(x),Math.abs(z))==radius){
                        clear[x+REACH][z+REACH]=bottom(scene,noise,centre.x()+x,centre.z()+z)<BASE;
                    }
                }
                for(int x=REACH-radius;x<REACH+radius;x++)for(int z=REACH-radius;z<REACH+radius;z++){
                    if(clear[x][z]&&clear[x+1][z]&&clear[x][z+1]&&clear[x+1][z+1])return radius;
                }
            }
            return -1;
        }

        int bottom(Map<ChunkPos,ProtoChunk> scene,NoiseConfig noise,int x,int z){
            ChunkPos id=new ChunkPos(x>>4,z>>4);
            var chunk=scene.computeIfAbsent(id,key->{
                var fresh=new ProtoChunk(key,UpgradeData.NO_UPGRADE_DATA,w,
                        w.getRegistryManager().get(RegistryKeys.BIOME),null);
                var generator=(AbyssGenerator)w.getChunkManager().getChunkGenerator();
                generator.populateNoise(Runnable::run,null,noise,null,fresh).join();
                return fresh;
            });
            var pos=new BlockPos.Mutable(x,287,z);
            for(int y=287;y>=-384;y--)if(!chunk.getBlockState(pos.setY(y)).isAir())return y;
            throw new IllegalStateException("Missing floor at "+pos);
        }
    }
}
