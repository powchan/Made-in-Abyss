package dev.deepwell.world;

import com.mojang.serialization.Codec;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Stream;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.*;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ChunkRegion;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeAccess;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.Blender;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.chunk.VerticalBlockSample;
import net.minecraft.world.gen.noise.NoiseConfig;

/** Feasibility experiment only. Compare two bare terrain profiles with the
 * same seed, noise, block palette and sample footprint. Do not stretch
 * buildings, place inhabitants, write to a user's world or ship this class. */
public final class DepthTrial implements ModInitializer,FabricGameTest {
    static final int[] EDGES={288,192,80,-208,-528,-592,-752,-864};
    static final int HEIGHT=1152,LOW=-864;
    private static final int[] SAMPLE=samples();
    private static Identifier id(String s){return new Identifier("deepwell_probe",s);}
    private static RegistryKey<World> key(String s){return RegistryKey.of(RegistryKeys.WORLD,id(s));}
    @Override public void onInitialize(){
        Registry.register(Registries.BIOME_SOURCE,id("section"),Zones.CODEC);
        Registry.register(Registries.CHUNK_GENERATOR,id("section"),Terrain.CODEC);
    }
    static int band(int y){
        int i=0;while(i<6&&y<EDGES[i+1])i++;return i;
    }
    private static int[] samples(){
        int[] data=new int[HEIGHT];
        for(int i=0;i<HEIGHT;i++){
            int y=LOW+i,b=band(y),local=y-EDGES[b+1];
            int span=EDGES[b]-EDGES[b+1];
            data[i]=Stratum.values()[b].bottom()-Stratum.MIN_Y+local*(Stratum.SPAN-1)/(span-1);
        }
        return data;
    }
    static final class Zones extends BiomeSource {
        static final Codec<Zones> CODEC=Biome.REGISTRY_CODEC.listOf().fieldOf("strata").xmap(Zones::new,b->b.strata).codec();
        final List<RegistryEntry<Biome>> strata;
        Zones(List<RegistryEntry<Biome>> strata){this.strata=List.copyOf(strata);}
        @Override protected Codec<? extends BiomeSource> getCodec(){return CODEC;}
        @Override protected Stream<RegistryEntry<Biome>> biomeStream(){return strata.stream();}
        @Override public RegistryEntry<Biome> getBiome(int x,int y,int z,MultiNoiseUtil.MultiNoiseSampler sampler){
            return strata.get(band(y*4));
        }
    }
    static final class Terrain extends ChunkGenerator {
        static final Codec<Terrain> CODEC=BiomeSource.CODEC.fieldOf("biome_source").xmap(Terrain::new,Terrain::getBiomeSource).codec();
        final boolean tall;
        Terrain(BiomeSource source){super(source);tall=source instanceof Zones;}
        @Override protected Codec<Terrain> getCodec(){return CODEC;}
        @Override public int getWorldHeight(){return tall?HEIGHT:Stratum.HEIGHT;}
        @Override public int getMinimumY(){return tall?LOW:Stratum.MIN_Y;}
        @Override public int getSeaLevel(){return tall?EDGES[5]+(Landform.SEA_Y-Stratum.SEA.bottom())*64/96:Landform.SEA_Y;}
        private BlockState[] column(int x,int z,NoiseConfig noise){
            long seed=AbyssGenerator.seed(noise);
            var ref=new BlockState[Stratum.HEIGHT];
            new RockPalette(seed).fill(new Landform(seed).column(x,z),ref);
            if(!tall)return ref;
            var result=new BlockState[HEIGHT];
            for(int i=0;i<HEIGHT;i++)result[i]=ref[SAMPLE[i]];
            return result;
        }
        @Override public CompletableFuture<Chunk> populateNoise(Executor pool,Blender blender,NoiseConfig noise,
                StructureAccessor structures,Chunk chunk){
            return CompletableFuture.supplyAsync(()->{
                var parts=chunk.getSectionArray();
                for(var part:parts)part.lock();
                try{
                    var seed=AbyssGenerator.seed(noise);var land=new Landform(seed);var rock=new RockPalette(seed);
                    var ref=new BlockState[Stratum.HEIGHT];
                    int cap=getWorldHeight();
                    for(int z=0;z<16;z++)for(int x=0;x<16;x++){
                        rock.fill(land.column(chunk.getPos().getStartX()+x,chunk.getPos().getStartZ()+z),ref);
                        for(int i=0;i<cap;i++){
                            var state=ref[tall?SAMPLE[i]:i];
                            if(!state.isAir())parts[i>>4].setBlockState(x,i&15,z,state,false);
                        }
                    }
                    Heightmap.populateHeightmaps(chunk,EnumSet.of(Heightmap.Type.OCEAN_FLOOR_WG,Heightmap.Type.WORLD_SURFACE_WG));
                    return chunk;
                }finally{for(var part:parts)part.unlock();}
            },pool);
        }
        @Override public int getHeight(int x,int z,Heightmap.Type type,HeightLimitView view,NoiseConfig noise){
            var ref=column(x,z,noise);
            for(int i=ref.length-1;i>=0;i--)if(type.getBlockPredicate().test(ref[i]))return i+1+getMinimumY();
            return getMinimumY();
        }
        @Override public VerticalBlockSample getColumnSample(int x,int z,HeightLimitView view,NoiseConfig noise){
            return new VerticalBlockSample(getMinimumY(),column(x,z,noise));
        }
        @Override public void buildSurface(ChunkRegion r,StructureAccessor s,NoiseConfig c,Chunk ch){}
        @Override public void carve(ChunkRegion r,long seed,NoiseConfig n,BiomeAccess b,StructureAccessor a,Chunk c,GenerationStep.Carver step){}
        @Override public void populateEntities(ChunkRegion r){}
        @Override public void getDebugHudText(List<String> text,NoiseConfig n,BlockPos p){}
    }
    private static long timed(ServerWorld w,int cx,int cz){
        long start=System.nanoTime();
        var chunk=w.getChunk(cx,cz);
        long elapsed=System.nanoTime()-start;
        if(chunk.getSectionArray().length*16!=w.getHeight())throw new IllegalStateException("Section count wrong");
        return elapsed;
    }
    private static void result(ServerWorld w,long[] ns){
        Arrays.sort(ns);long total=0;for(long t:ns)total+=t;
        System.out.printf(Locale.ROOT,"[DEPTH-TRIAL] bottom=%d height=%d sections=%d samples=%d totalMs=%.3f medianMs=%.3f p95Ms=%.3f%n",
                w.getBottomY(),w.getHeight(),w.countVerticalSections(),ns.length,total/1e6,ns[ns.length/2]/1e6,ns[(ns.length*95-1)/100]/1e6);
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="height-trial",tickLimit=1500)
    public void oneColumnTest(TestContext t){
        var srv=t.getWorld().getServer();var a=srv.getWorld(key("control"));var b=srv.getWorld(key("tall"));
        t.assertTrue(a!=null&&b!=null&&a!=b,"Missing experimental worlds");
        t.assertTrue(a.getBottomY()==Stratum.MIN_Y&&a.getHeight()==672&&b.getHeight()==HEIGHT&&b.getBottomY()==LOW&&b.getTopY()==288,"Wrong height");
        t.assertTrue(AbyssGenerator.seed(a.getChunkManager().getNoiseConfig())==AbyssGenerator.seed(b.getChunkManager().getNoiseConfig()),"Different noise salts");
        // Warm each world separately. Reverse order every sample to reduce
        // runtime/JIT bias. Timing includes server waiting for a FULL chunk.
        timed(a,0,0);timed(b,0,0);
        long[] ref=new long[36],trial=new long[36];
        for(int i=0;i<ref.length;i++){
            int x=i%6-2,z=i/6+1;
            t.assertTrue(!a.isChunkLoaded(x,z)&&!b.isChunkLoaded(x,z),"Warm comparison position "+x+"/"+z);
            if(i%2==0){ref[i]=timed(a,x,z);trial[i]=timed(b,x,z);}
            else{trial[i]=timed(b,x,z);ref[i]=timed(a,x,z);}
        }
        result(a,ref);result(b,trial);
        var chunk=b.getChunk(0,0);
        for(int n=0;n<7;n++){
            var expected="deepwell:"+Stratum.values()[n].id;
            for(int y=EDGES[n+1];y<EDGES[n];y+=4){
                var key=chunk.getBiomeForNoiseGen(1,y>>2,1).getKey().orElseThrow();
                t.assertTrue(key.getValue().toString().equals(expected),"Misplaced biome at "+y+" "+key);
            }
        }
        var base=new BlockPos(1,LOW,1);
        t.assertTrue(b.getBlockState(base).isOf(Blocks.BEDROCK)&&b.isOutOfHeightLimit(base.down())
                &&b.isOutOfHeightLimit(base.up(HEIGHT)),"Height checks");
        for(int n=1;n<HEIGHT;n++){
            var p=base.up(n);
            b.setBlockState(p,Blocks.COPPER_BLOCK.getDefaultState(),2);
        }
        int seams=0;
        for(int n=1;n<HEIGHT;n++){
            var p=base.up(n);
            t.assertTrue(b.getBlockState(p).isOf(Blocks.COPPER_BLOCK),"Discontinuous build "+p);
            if(band(p.getY())!=band(p.getY()-1))seams++;
        }
        t.assertTrue(seams==6,"Repeated or absent seam");
        System.out.println("[DEPTH-TRIAL] seven biomes / six seams / bedrock + 1151 connected blocks / 288 quart samples");
        t.complete();
    }
}
