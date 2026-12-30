package dev.deepwell.world;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.GondolaEntity;
import dev.deepwell.explore.RopeBlock;
import java.util.HashMap;
import java.util.function.Function;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.*;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.*;
import net.minecraft.world.chunk.*;

/** Spread the road across seams in all four headings. Starting with solid
 * rock as well as air catches pieces that only work on one terrain seed. */
public final class RimWalkTests implements FabricGameTest {
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="orth-routes",tickLimit=1200)
    public void walkTheWholeLoop(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        int checked=0;
        int layouts=0;
        for(int turn=0;turn<4;turn++)for(int i=0;i<16;i++)for(int rock=0;rock<=1;rock++){
            int dx=new int[]{1,0,-1,0}[turn],dz=new int[]{0,1,0,-1}[turn];
            var f=new Landmark(Stratum.RIM,i-8,0,(i*7+3)%16-8,dx,dz,true);
            int seed=i*19+turn,stone=rock;
            var chunks=new HashMap<ChunkPos,ProtoChunk>();
            Function<BlockPos,BlockState> lookup=p->chunks.computeIfAbsent(new ChunkPos(p),key->{
                var chunk=new ProtoChunk(key,UpgradeData.NO_UPGRADE_DATA,w,w.getRegistryManager().get(RegistryKeys.BIOME),null);
                for(var section:chunk.getSectionArray())section.lock();
                try{
                    var b=new SiteBuilder(chunk,f,key.getStartX(),key.getStartZ());
                    if(stone==1)b.fill(-52,209,-83,76,274,-37,Blocks.STONE);
                    Orth.build(b,seed);
                }finally{for(var section:chunk.getSectionArray())section.unlock();}
                return chunk;
            }).getBlockState(p);
            var route=new Route(t,f,lookup);
            for(int x=4;x<=31;x++){
                route.step(x,Transect.hoistY(x),Transect.hoistV(x));
            }
            for(int x=0;x<=60;x++){
                int v=RimWalk.bridgeV(x),y=RimWalk.bridgeY(x);
                route.step(x,y,v);
                if(x>30&&RimWalk.bridgeV(x-1)!=v)route.step(x,y,v-1);
            }
            for(int z=-50;z<=-42;z++)route.step(61,250,z);
            for(int u=60;u>=54;u--)route.step(u,Math.min(250,245+u-54),-42);
            for(int z=-43;z>=-53;z--)route.step(54,236+Math.max(0,z+51),z);
            for(int u=54;u>=43;u--)route.step(u,232+Math.min(4,u-43),-54);
            for(int z=-55;z>=-60;z--)route.step(43,226+z+60,z);
            for(int x=43;x>=26;x--)route.step(x,226,-61);
            for(int x=26;x>=16;x--)route.step(x,230-Math.max(0,Math.min(x,23)-19),-62);
            for(int z=-70;z<=-67;z++)route.step(26,253,z);
            for(int z=-61;z<=-63;z++)route.step(26,226,z);
            for(int z=-61;z<=-56;z++)route.step(37,226,z);
            for(int z=-54;z<=-48;z++)route.step(47,236,z);
            for(boolean high:new boolean[]{false,true})
                t.assertTrue(lookup.apply(GondolaEntity.berth(f,high)).isOf(Catalog.HOIST),"Unmarked platform");
            for(int y=227;y<=256;y++)for(int x=25;x<=27;x++)for(int v=-64;v<=-62;v++){
                var p=f.point(x,y,v);
                var a=lookup.apply(p);
                boolean cable=x==26&&v<=-63&&y>=229;
                t.assertTrue(cable?a.isOf(Catalog.ROPE)&&a.get(RopeBlock.GUIDED):a.isAir(),"Lift clearance "+p+" "+a);
            }
            var scope=lookup.apply(f.point(58,252,-49));
            var front=scope.get(Properties.HORIZONTAL_FACING);
            t.assertTrue(scope.isOf(Catalog.SCOPE)&&front.getOffsetX()==-dz&&front.getOffsetZ()==dx,"Telescope faces hillside");
            t.assertTrue(lookup.apply(f.point(40,227,-57)).isOf(Catalog.HEATER)
                    &&lookup.apply(f.point(40,228,-57)).isOf(Catalog.POT),"Rest house hearth");
            var fire=lookup.apply(f.point(35,227,-53));
            t.assertTrue(fire.isOf(Blocks.CAMPFIRE)&&!fire.get(Properties.LIT)
                    &&lookup.apply(f.point(35,228,-53)).get(dev.deepwell.explore.BeakSkull.RACK),"No ready hearth under the skull");
            for(int y=226;y<=248;y++)t.assertTrue(lookup.apply(f.point(35,y,-65)).isOf(Blocks.WATER),"Dry waterfall "+y);
            for(int y=237;y<=253;y++)t.assertTrue(lookup.apply(f.point(46,y,-48)).isOf(Blocks.LADDER)
                    &&lookup.apply(f.point(45,y,-48)).isOf(Blocks.STRIPPED_SPRUCE_WOOD),"Missing mill ladder at "+y);
            for(int u=47;u<=50;u++)route.step(u,253,-47);
            t.assertTrue(lookup.apply(f.point(51,255,-47)).isAir(),"Cannot reach back face");
            var hub=f.point(52,255,-47);
            var spindle=lookup.apply(hub);
            t.assertTrue(spindle.isOf(Catalog.MILL)&&spindle.get(Properties.HORIZONTAL_FACING)==front.getOpposite(),
                    "No windmill shaft facing the hill");
            for(int h=-5;h<=5;h++)for(int offset=-5;offset<=5;offset++){
                if(h==0&&offset==0||h*h+offset*offset>36)continue;
                var p=f.point(52,255+h,-47+offset);
                t.assertTrue(lookup.apply(p).isAir(),"Sail blocked "+p+" "+lookup.apply(p));
            }
            for(int v=-54;v<=-44;v++)route.step(-6,StoneSteps.arkStair(v),v);
            for(int u=-6;u<=23;u++)route.step(u,StoneSteps.bankStair(u),-44);
            for(int v=-43;v<=-39;v++)route.step(0,224+Math.max(0,v+42),v);
            for(int u=-9;u>=-36;u--)route.step(u,253,Orth.lip(u)-2);
            for(int v=-73;v<=-64;v++)route.step(-36,StoneSteps.path(v),v);
            for(int u=-36;u>=-41;u--)route.step(u,StoneSteps.turn(u),-64);
            for(int v=-64;v<=-51;v++)route.step(-41,244,v);
            for(int u=16;u<=23;u++)for(int v=-42;v<=-40;v++)for(int y=212;y<=214;y++)
                if(v==-41||y>=213&&u>=17&&u<=22)
                t.assertTrue(lookup.apply(f.point(u,y,v)).isOf(Blocks.WATER),"Dried trout pool");
            t.assertTrue(lookup.apply(StoneSteps.tidePool(f)).isOf(Blocks.SEA_LANTERN)
                    &&lookup.apply(StoneSteps.west(f)).isOf(Blocks.WATER),"Pools incomplete");
            t.assertTrue(Math.abs(Transect.depth(StoneSteps.ark(f).getY())-600)<15
                    &&Math.abs(Transect.depth(215)-820)<15,"Depth drift");
            checked+=route.checked;
            layouts++;
        }
        Deepwell.LOG.info("[QUAY] {} layouts, {} reachable columns, complete waterfall, sightline and both berths",layouts,checked);
        t.complete();
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="root-shaft-routes",tickLimit=1200)
    public void walkInsideTheRoot(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        int checked=0;
        int layouts=0;
        for(int turn=0;turn<4;turn++)for(int i=0;i<16;i++)for(int rock=0;rock<=1;rock++){
            int dx=new int[]{1,0,-1,0}[turn],dz=new int[]{0,1,0,-1}[turn];
            var f=new Landmark(Stratum.FAULT,i-8,0,(i*7+3)%16-8,dx,dz,true);
            int seed=i*19+turn,stone=rock;
            var chunks=new HashMap<ChunkPos,ProtoChunk>();
            Function<BlockPos,BlockState> lookup=p->chunks.computeIfAbsent(new ChunkPos(p),key->{
                var chunk=new ProtoChunk(key,UpgradeData.NO_UPGRADE_DATA,w,w.getRegistryManager().get(RegistryKeys.BIOME),null);
                for(var section:chunk.getSectionArray())section.lock();
                try{
                    var b=new SiteBuilder(chunk,f,key.getStartX(),key.getStartZ());
                    if(stone==1)b.fill(-66,48,-96,-10,96,-60,Blocks.STONE);
                    NaturalSites.passage(b,seed);
                    RootShaft.build(b,seed);
                    BeakRoost.build(b,Stratum.FAULT);
                }finally{for(var section:chunk.getSectionArray())section.unlock();}
                return chunk;
            }).getBlockState(p);
            var route=new Route(t,f,lookup);
            int u=RootShaft.U,v=RootShaft.V,top=RootShaft.TOP,base=RootShaft.BOTTOM;
            for(int x=-60;x<=-15;x++)route.step(x,Transect.passY(x),Transect.passV(x));
            for(int z=Transect.passV(u)-1;z>v;z--)route.step(u,top,z);
            for(int y=base+1;y<=top+3;y++) {
                var pos=f.point(u,y,v);
                var rope=lookup.apply(pos);
                t.assertTrue(rope.isOf(Catalog.ROPE)&&!rope.get(RopeBlock.GUIDED),"Unclimbable "+pos);
            }
            t.assertTrue(lookup.apply(f.point(u,top+4,v)).isOf(Catalog.ROOT)
                    &&lookup.apply(f.point(u,base,v)).isOf(Catalog.ROOT),"Cut cable or missing floor");
            for(int dy=1;dy<=2;dy++)t.assertTrue(!lookup.apply(f.point(u,top+dy,v-1)).isAir(),"Missing backstop");
            for(int x=u+1;x<=-15;x++)route.step(x,base,v);
            for(int z=v+1;z<Transect.passV(-15);z++)route.step(-15,base,z);
            t.assertTrue(lookup.apply(f.point(-15,base+4,v)).isOf(Catalog.FRUIT_VINE),"Nest destroyed");
            checked+=route.checked;
            layouts++;
        }
        Deepwell.LOG.info("[ROOT] {} orientations and offsets, {} steps, {} blocks between landings",layouts,checked,RootShaft.TOP-RootShaft.BOTTOM);
        t.complete();
    }

    private static class Route{
        final TestContext t;
        final Landmark frame;
        final Function<BlockPos,BlockState> lookup;
        int checked;
        Route(TestContext t,Landmark frame,Function<BlockPos,BlockState> lookup){
            this.t=t;this.frame=frame;this.lookup=lookup;
        }
        void step(int x,int y,int z){
            var p=frame.point(x,y,z);
            var base=lookup.apply(p);
            var feet=lookup.apply(p.up());
            var head=lookup.apply(p.up(2));
            if(base.isAir()||!base.getFluidState().isEmpty()||!feet.isAir()||!head.isAir())
                throw new AssertionError("Broken walk "+x+","+y+","+z+" "+frame+" "+base+"/"+feet+"/"+head);
            checked++;
        }
    }
}
