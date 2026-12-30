package dev.deepwell.world;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import java.util.HashMap;
import java.util.function.Function;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.*;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.*;
import net.minecraft.world.chunk.*;

public final class TideTests implements FabricGameTest {
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="light-tide",tickLimit=1200)
    public void neverClimbAtTheFork(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        int steps=0,count=0;
        for(int turn=0;turn<4;turn++)for(int i=0;i<16;i++){
            int dx=new int[]{1,0,-1,0}[turn],dz=new int[]{0,1,0,-1}[turn];
            var f=new Landmark(Stratum.VORTEX,i-7,0,(i*7+3)%16-8,dx,dz,true);
            int seed=3259+i*109+turn;
            var chunks=new HashMap<ChunkPos,ProtoChunk>();
            Function<BlockPos,BlockState> lookup=p->chunks.computeIfAbsent(new ChunkPos(p),key->{
                var chunk=new ProtoChunk(key,UpgradeData.NO_UPGRADE_DATA,w,w.getRegistryManager().get(RegistryKeys.BIOME),null);
                for(var section:chunk.getSectionArray())section.lock();
                try{
                    var b=new SiteBuilder(chunk,f,key.getStartX(),key.getStartZ());
                    if((seed&1)==1)b.fill(0,-375,-99,91,-290,-16,Blocks.STONE);
                    NaturalSites.spiral(b,seed);
                }finally{for(var section:chunk.getSectionArray())section.unlock();}
                return chunk;
            }).getBlockState(p);
            var walk=new Walk(lookup,f);
            for(int u=21;u<=64;u++)walk.step(u,LightTide.approach(u),-57);
            for(int z=-56;z<=-32;z++){
                walk.step(64,LightTide.LEDGE,z);
                if(z==-44){
                    for(int u=65;u<=72;u++)walk.step(u,LightTide.LEDGE,z);
                    for(int u=71;u>=64;u--)walk.step(u,LightTide.LEDGE,z);
                }
            }
            for(int u=63;u>=44;u--)walk.step(u,LightTide.returnPath(u),-32);
            for(int z=-45;z<=-43;z++){
                t.assertTrue(lookup.apply(f.point(73,LightTide.LEDGE,z)).isOf(Blocks.WATER),"No drinking water");
                t.assertTrue(lookup.apply(f.point(74,LightTide.LEDGE,z)).isSolid(),"Leak from rear");
            }
            t.assertTrue(lookup.apply(f.point(71,LightTide.LEDGE,-44)).isOf(Catalog.GLEAM),"Dark shelter");
            // A branch must not change the exact central samples of the spiral.
            int x0=0,z0=0;
            for(int k=99;k<=165;k++){
                int x=Transect.spiralX(k),z=Transect.spiralZ(k),y=Transect.spiralY(k);
                if(x==x0&&z==z0)continue;
                x0=x;z0=z;
                var p=f.point(x,y,z);
                t.assertTrue(lookup.apply(p).isSolid()&&lookup.apply(p.up()).isAir()&&lookup.apply(p.up(2)).isAir(),
                        "Broken main route "+k+" at "+p);
            }
            steps+=walk.steps;count++;
        }
        Deepwell.LOG.info("[TIDE] {} fork layouts, {} steps without ascent. Water and original spiral intact",count,steps);
        t.complete();
    }
    private static final class Walk{
        final Function<BlockPos,BlockState> at;
        final Landmark f;
        int steps;
        BlockPos last;
        Walk(Function<BlockPos,BlockState> at,Landmark f){this.at=at;this.f=f;}
        void step(int x,int y,int z){
            var p=f.point(x,y,z);
            if(last!=null && (Math.abs(p.getX()-last.getX())+Math.abs(p.getZ()-last.getZ())!=1||
                    y>last.getY()||y<last.getY()-1))throw new AssertionError("Bad step "+last+" -> "+p);
            if(!at.apply(p).isSolid()||!at.apply(p.up()).isAir()||!at.apply(p.up(2)).isAir())
                throw new AssertionError("Tide walk "+x+","+y+","+z+" "+at.apply(p)+"/"+at.apply(p.up())+"/"+at.apply(p.up(2)));
            last=p;steps++;
        }
    }
}
