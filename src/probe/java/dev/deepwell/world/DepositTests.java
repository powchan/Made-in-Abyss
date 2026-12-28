package dev.deepwell.world;

import dev.deepwell.Deepwell;
import dev.deepwell.probe.Explorer;
import net.minecraft.block.Blocks;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.DigBlock;
import java.util.ArrayList;
import java.util.Arrays;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.test.*;
import net.minecraft.util.math.*;
import net.minecraft.world.chunk.*;

/** Probe the post-terrain passes in their actual order, including transitions
 * where chemistry, landings and distinct layer orientations can overlap. */
public final class DepositTests implements FabricGameTest {
    private static BlockPos position(Prospect site,boolean moon){
        return new BlockPos(site.bedX(moon),site.y(),site.bedZ(moon));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="fossil-wood",tickLimit=700)
    public void fossilCrown(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var seed=dev.deepwell.ruins.Surveyor.seed(w);
        var rim=Transect.frame(seed,new Landform(seed),Stratum.RIM);
        var sun=Transect.fossilBed(rim,false);
        var moon=Transect.fossilBed(rim,true);
        var origin=rim.point(-42,245,-51);
        Explorer.whenReady(t,w,()->{
            var a=w.getBlockState(sun);
            var b=w.getBlockState(moon);
            try{
                t.assertTrue(a.isOf(Catalog.bed(Stratum.RIM))&&!a.get(DigBlock.MOON)&&
                        b.isOf(Catalog.bed(Stratum.RIM))&&b.get(DigBlock.MOON),"No crown pair");
                t.assertTrue(sun.equals(dev.deepwell.explore.WhistleItem.nearest(w,origin,12)),"No sun echo inside fossil");
                w.setBlockState(sun,Blocks.AIR.getDefaultState());
                t.assertTrue(moon.equals(dev.deepwell.explore.WhistleItem.nearest(w,origin,12)),"No moon echo inside fossil");
                w.setBlockState(moon,Blocks.AIR.getDefaultState());
                var next=dev.deepwell.explore.WhistleItem.nearest(w,origin,12);
                t.assertTrue(!sun.equals(next)&&!moon.equals(next),"Depleted pair still answers");
            }finally{w.setBlockState(sun,a);w.setBlockState(moon,b);}
            int checked=0;
            for(int i=0;i<16;i++){
                int dx=new int[]{1,0,-1,0}[i%4],dz=new int[]{0,1,0,-1}[i%4];
                var f=new Landmark(Stratum.RIM,i*11%16,0,i*7%16,dx,dz,true);
                var route=new java.util.HashMap<ChunkPos,ProtoChunk>();
                java.util.function.Function<BlockPos,net.minecraft.block.BlockState> block=p->
                    route.computeIfAbsent(new ChunkPos(p),key->{
                        var c=new ProtoChunk(key,UpgradeData.NO_UPGRADE_DATA,w,w.getRegistryManager().get(RegistryKeys.BIOME),null);
                        for(var section:c.getSectionArray())section.lock();
                        try{
                            var builder=new SiteBuilder(c,f,key.getStartX(),key.getStartZ());
                            builder.fill(-57,227,-57,3,270,-40,Blocks.STONE);
                            Orth.build(builder,seed);
                        }finally{for(var section:c.getSectionArray())section.unlock();}
                        return c;
                    }).getBlockState(p);
                for(int d=2;d<=43;d++){
                    int n=MathHelper.clamp(d-11,0,28);
                    for(int v=-55;v<=-54;v++){
                        var p=f.point(-d,231+n/2,v);
                        var below=block.apply(p.down());
                        var bottom=block.apply(p);
                        t.assertTrue(!below.isAir()&&
                                (n%2==1?bottom.isOf(Blocks.ANDESITE_SLAB):bottom.isAir())
                                &&block.apply(p.up()).isAir()&&block.apply(p.up(2)).isAir(),
                                "Bad stair "+d+" at "+p+" "+below+" / "+bottom);
                        checked++;
                    }
                }
                for(int v=-53;v<=-48;v++){
                    var p=f.point(-43,245,v);
                    t.assertTrue(block.apply(p.down()).isOf(Catalog.FOSSIL)&&block.apply(p).isAir()
                            &&block.apply(p.up()).isAir(),"Blocked crown "+p);
                    checked++;
                }
                var end=block.apply(f.point(-9,230,-54));
                t.assertTrue(end.isOf(Catalog.FOSSIL)&&end.get(net.minecraft.state.property.Properties.AXIS)
                        ==(dx==0?Direction.Axis.X:Direction.Axis.Z),"Crossed grain at "+f);
                for(boolean second:new boolean[]{false,true}){
                    var bed=Transect.fossilBed(f,second);
                    t.assertTrue(block.apply(bed).isOf(Catalog.bed(Stratum.RIM))&&block.apply(bed).get(DigBlock.MOON)==second
                            &&block.apply(bed.up()).isAir()&&block.apply(bed.up(2)).isAir(),"Inaccessible bed "+bed);
                }
            }
            Deepwell.LOG.info("[FOSSIL] 16 rotations and seams. {} walkable columns. Both echoes cleared after excavation",checked);
            t.complete();
        },sun,moon,origin);
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="red-whistle",tickLimit=500)
    public void firstExcavation(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var seed=dev.deepwell.ruins.Surveyor.seed(w);
        var rim=Transect.frame(seed,new Landform(seed),Stratum.RIM);
        var path=new ArrayList<BlockPos>();
        for(int u=0;u<=7;u++)path.add(rim.point(u,231,-57));
        for(int v=-58;v>=-65;v--)path.add(rim.point(7,231,v));
        for(int u=8;u<=17;u++)path.add(rim.point(u,231,-65));
        for(var p:path){
            t.assertTrue(w.getBlockState(p.down()).isSideSolidFullSquare(w,p.down(),Direction.UP),"Ledge gap "+p);
            t.assertTrue(w.isAir(p)&&w.isAir(p.up()),"Ledge blocked "+p);
        }
        var ore=rim.point(18,231,-65);
        t.assertTrue(w.getBlockState(ore).isOf(dev.deepwell.Content.ECHO_ORE),"No usable ore");
        var sun=Transect.starterBed(rim,seed,false);
        var moon=Transect.starterBed(rim,seed,true);
        var origin=rim.point(0,231,-57);
        for(var p:new BlockPos[]{sun,moon}){
            t.assertTrue(w.getBlockState(p).isOf(Catalog.bed(Stratum.RIM))&&w.isAir(p.up())&&w.isAir(p.up(2)),
                    "Bed missing at "+p);
        }
        var first=w.getBlockState(sun);
        var other=w.getBlockState(moon);
        try{
            var air=net.minecraft.block.Blocks.AIR.getDefaultState();
            t.assertTrue(sun.equals(dev.deepwell.explore.WhistleItem.nearest(w,origin,48)),"First echo");
            w.setBlockState(sun,air);
            t.assertTrue(moon.equals(dev.deepwell.explore.WhistleItem.nearest(w,origin,48)),"Missed moon");
            w.setBlockState(moon,air);
            var next=dev.deepwell.explore.WhistleItem.nearest(w,origin,48);
            t.assertTrue(!sun.equals(next)&&!moon.equals(next),"Phantom echo after digging");
        }finally{w.setBlockState(sun,first);w.setBlockState(moon,other);}
        t.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="can-excavate",tickLimit=1700)
    public void exposedAfterLandmarks(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        int[] count=new int[7], lost=new int[7];
        int n=0, audible=0;
        var plans=new ArrayList<Prospect>();
        String scope=System.getenv("DEEPWELL_PROSPECTS");
        int side="audit".equals(scope)?512:"full".equals(scope)?128:32;
        // 87 lost its day patch to the path from the springs. On 107,
        // red clay on the upper path covered both patches. Test these in
        // the quick suite as well as in the full generation audit.
        // The negative seeds put a patch precisely under the final
        // row cleared by the lookout above the first hoist.
        long[] regressions={-376L,-259L,-144L,87L,107L};
        int samples=2*side+(side==32?regressions.length:0);
        for(int i=0;i<samples;i++){
            long seed=i<2*side ? i-side : regressions[i-2*side];
            var land=new Landform(seed);
            var lip=Transect.frame(seed,land,Stratum.RIM);
            var ledge=lip.point(31,211,-45);
            double distance=Double.POSITIVE_INFINITY;
            // Further columns are outside all the construction passes.
            for(int x=-10;x<=10;x++)for(int z=-10;z<=10;z++){
                plans.clear();
                for(var s:Stratum.values()){
                    var p=Prospect.plan(seed,land,x,z,s);
                    if(p!=null)plans.add(p);
                }
                if(plans.isEmpty())continue;
                n++;
                var chunk=new ProtoChunk(new ChunkPos(x,z),UpgradeData.NO_UPGRADE_DATA,w,
                        w.getRegistryManager().get(RegistryKeys.BIOME),null);
                for(var section:chunk.getSectionArray())section.lock();
                try{
                    DigSites.generate(chunk,land,seed);
                    SiteBuilder.generate(chunk,land,seed);
                    NaturalSites.generate(chunk,land,seed);
                    for(var site:plans)for(int slot=0;slot<2;slot++){
                        boolean moon=slot==1;
                        var p=position(site,moon);
                        var sf=chunk.getBlockState(p);
                        var layer=site.layer();
                        int band=layer.ordinal();
                        count[band]++;
                        if(!sf.isOf(Catalog.bed(layer))||sf.get(DigBlock.MOON)!=moon||
                                !chunk.getBlockState(p.up()).isAir()||!chunk.getBlockState(p.up(2)).isAir()) {
                            if(++lost[band]<=3)Deepwell.LOG.info("[PROSPECT] {} {} u={} v={} floor={} cover={}/{}",
                                    seed,p,Transect.frame(seed,land,layer).u(p.getX(),p.getZ()),
                                    Transect.frame(seed,land,layer).v(p.getX(),p.getZ()),
                                    sf,chunk.getBlockState(p.up()),chunk.getBlockState(p.up(2)));
                        }else if(layer==Stratum.RIM)distance=Math.min(distance,ledge.getSquaredDistance(p));
                    }
                }finally{for(var section:chunk.getSectionArray())section.unlock();}
            }
            if(distance<=48*48)audible++;
        }
        Deepwell.LOG.info("[PROSPECT] {} chunks, deposits {} lost {} ordinary sites in range of first ledge {}/{}",
                n,Arrays.toString(count),Arrays.toString(lost),audible,samples);
        for(int k=0;k<7;k++){
            t.assertTrue(count[k]>320,"Too few candidates "+k);
            t.assertTrue(lost[k]==0,"Covered deposits layer "+(k+1)+" count "+lost[k]);
        }
        t.complete();
    }
}
