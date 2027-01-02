package dev.deepwell.probe;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.*;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.*;
import net.minecraft.item.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.*;
import net.minecraft.util.Hand;
import net.minecraft.util.math.*;

import static java.lang.Math.*;

/** Inspect the blocks after all generation passes and the actual survival interactions. */
public final class TrailTests implements FabricGameTest {
    private static ServerWorld abyss(TestContext t){return t.getWorld().getServer().getWorld(Deepwell.ABYSS);}
    private static Landmark frame(ServerWorld w,Stratum layer){
        long seed=Surveyor.seed(w);
        return Transect.frame(seed,new Landform(seed),layer);
    }
    private static void standing(TestContext t,ServerWorld w,BlockPos feet,String label) {
        var floor=feet.down();
        t.assertTrue(!w.getBlockState(floor).getCollisionShape(w,floor).isEmpty(),
                label+" missing footing "+floor+" "+w.getBlockState(floor));
        for(int h=0;h<2;h++){
            var p=feet.up(h);
            t.assertTrue(w.getBlockState(p).getCollisionShape(w,p).isEmpty()&&w.getFluidState(p).isEmpty(),
                    label+" obstructed "+p+" "+w.getBlockState(p));
        }
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="sound-relay",tickLimit=1300)
    public void aWhistleCanOperateABuiltCircuit(TestContext t){
        var w=abyss(t);var lamp=new BlockPos(151,255,138);
        var reader=lamp.east();var bulb=reader.east();
        Explorer.whenHeld(t,w,release->{
            try(var e=new Explorer(t,"Luthier")){
                for(var at:BlockPos.iterate(lamp.add(-2,-1,-2),bulb.add(1,2,2)))
                    w.setBlockState(at.toImmutable(),at.getY()<lamp.getY()?Blocks.STONE.getDefaultState():Blocks.AIR.getDefaultState());
                e.visit(w,lamp.north(2));
                w.setBlockState(lamp,Catalog.STONE_LIGHT.getDefaultState());
                w.setBlockState(reader,Blocks.COMPARATOR.getDefaultState().with(
                    net.minecraft.state.property.Properties.HORIZONTAL_FACING,Direction.WEST));
                w.setBlockState(bulb,Blocks.REDSTONE_LAMP.getDefaultState());
                t.assertTrue(!w.getBlockState(bulb).get(net.minecraft.state.property.Properties.LIT),"Dark stone energized circuit");
                e.hands(null,Catalog.WHISTLES.get(1));
                var find=FindItem.seal(Stratum.RIM,true);
                e.player.setStackInHand(Hand.MAIN_HAND,find);
                t.assertTrue(e.use()&&FindItem.tests(find)==4&&w.getBlockState(lamp).get(VibrationLamp.ON),"No resonance");
            }
            t.waitAndRun(8,()->{
                try(var e=new Explorer(t,"Quiet")){
                    t.assertTrue(w.getBlockState(bulb).get(net.minecraft.state.property.Properties.LIT)&&
                        w.getEmittedRedstonePower(reader,Direction.WEST)==15,"No live comparator signal");
                    e.visit(w,lamp.north(2));e.hands(null,null);e.click(lamp);
                    t.assertTrue(!w.getBlockState(lamp).get(VibrationLamp.ON),"Hand did not reset stone");
                }
                t.waitAndRun(12,()->{
                    try{
                        t.assertTrue(!w.getBlockState(bulb).get(net.minecraft.state.property.Properties.LIT)&&
                            w.getEmittedRedstonePower(reader,Direction.WEST)==0,"Signal stuck on");
                        t.complete();
                    }finally{release.run();}
                });
            });
        },lamp,bulb);
    }

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=1500)
    public void orthHeatAndVibrations(TestContext t) {
        var w=abyss(t);var frame=frame(w,Stratum.RIM);
        var stove=frame.point(15,254,-85);
        var pot=stove.up();
        var lamp=frame.point(21,256,-89);
        t.assertTrue(w.getBlockState(stove).isOf(Catalog.HEATER) && w.getBlockState(pot).isOf(Catalog.POT)
                && w.getBlockState(lamp).isOf(Catalog.STONE_LIGHT),"Missing fixtures in Orth");
        try(var e=new Explorer(t,"Scullion")){
            e.visit(w,frame.point(16,254,-85));
            e.hands(Catalog.SALT,Items.BEEF);
            e.click(pot);
            t.assertTrue(e.count(Catalog.SALT)==1 && e.count(Items.BEEF)==1,"Cold stove ate ingredients");
            e.hands(null,null);e.click(stove);
            t.assertTrue(w.getBlockState(stove).get(HeatStone.ON),"Could not heat the stove");
            e.hands(Catalog.SALT,Items.BEEF);e.click(pot);
            t.assertTrue(e.count(Catalog.SALT)==0 && e.count(Items.BEEF)==0,"No consumption");
            e.hands(null,null);e.click(stove);
            w.getBlockState(pot).scheduledTick(w,pot,w.random);
            t.assertTrue(w.getBlockState(pot).get(PotBlock.MEAL)==2,"Cold stew finished");
            e.click(stove);
            w.getBlockState(pot).scheduledTick(w,pot,w.random);
            e.hands(Items.BOWL,null);e.click(pot);
            t.assertTrue(e.count(Catalog.SALT_STEW)==1 && e.count(Items.BOWL)==0,"No hot meal");
            e.visit(w,frame.point(20,254,-88));e.hands(null,null);e.click(lamp);
            t.assertTrue(!w.getBlockState(lamp).get(VibrationLamp.ON),"Cannot darken the lamp");
            var second=frame.point(14,255,-88);
            var old=w.getBlockState(second);
            w.setBlockState(second,Catalog.STONE_LIGHT.getDefaultState());
            e.hands(Catalog.WHISTLES.get(0),null);
            t.assertTrue(e.use() && w.getBlockState(lamp).get(VibrationLamp.ON) &&
                    !w.getBlockState(second).get(VibrationLamp.ON),"Whistle range");
            var above=second.up(6);var roof=w.getBlockState(above);
            var anvil=net.minecraft.entity.FallingBlockEntity.spawnFromBlock(w,above,Blocks.ANVIL.getDefaultState());
            var active=Catalog.STONE_LIGHT.getDefaultState().with(VibrationLamp.ON,true);
            w.setBlockState(second,active);
            Catalog.STONE_LIGHT.onLandedUpon(w,active,second,anvil,2);
            t.assertTrue(w.getBlockState(second).isOf(Catalog.STONE_LIGHT),"Small impact shattered lamp");
            Catalog.STONE_LIGHT.onLandedUpon(w,active,second,anvil,6);
            t.assertTrue(w.isAir(second),"Lit lamp survived pressure");
            anvil.discard();w.setBlockState(above,roof);w.setBlockState(second,old);
        }
        t.complete();
    }
    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=650)
    public void bothDirectionsOfTheChart(TestContext t) {
        var w=abyss(t);
        for(var layer:Stratum.values()){
            var a=frame(w,layer);
            var p=Transect.destination(a);
            t.assertTrue(Stratum.at(p.getY())==layer,"Wrong layer "+p);
            standing(t,w,p,layer+" trail");
            var site=Landmark.forCell(Surveyor.seed(w),new Landform(Surveyor.seed(w)),0,0,layer);
            standing(t,w,site.threshold(),layer+" approach");
            for(int v=-43;v<=-31;v++)for(int u=-1;u<=1;u++){
                var feet=site.point(u,1,v);
                standing(t,w,feet,layer+" landing "+u+" "+v);
                if(layer==Stratum.CITY)for(int h=2;h<=4;h++){
                    var p0=feet.up(h);
                    t.assertTrue(w.getBlockState(p0).getCollisionShape(w,p0).isEmpty(),"Narrow hunt route "+p0);
                }
            }
            t.assertTrue(Surveyor.nearest(w,p,false).equals(site.threshold()),"Approach "+layer);
            t.assertTrue(Surveyor.nearest(w,p,true).equals(p),"Trail "+layer);
        }
        var forest=frame(w,Stratum.FOREST);
        for(int h=111;h<=171;h++) {
            var p=forest.point(0,h,-70);
            t.assertTrue(w.getBlockState(p).isOf(Catalog.UPSTREAM),"Gap in the updraft "+p);
        }
        var windWreck=forest.point(47,116,-51);
        t.assertTrue(w.getBlockState(windWreck).isOf(dev.deepwell.depth.Band.of(Stratum.FOREST).block("cache")),
                "Cabin buried under tree "+windWreck);
        for(int i=20;i<=45;i++){
            int v=-54+(i-20)/5,y=110+(i-20)/5;
            standing(t,w,forest.point(i,y+1,v),"fallen rigging");
        }
        for(int x=46;x<64;x++)standing(t,w,forest.point(x,116,-49),"airship");
        for(int[] n:new int[][]{{-56,158,-34},{-58,166,-55},{-45,156,-59}}){
            var nest=forest.point(n[0],n[1],n[2]);
            t.assertTrue(w.getBlockState(nest).isOf(net.minecraft.block.Blocks.HAY_BLOCK),"Nest not generated "+nest);
            standing(t,w,nest.up(),"bowl");
        }
        var ort=frame(w,Stratum.RIM);
        var plaque=ort.point(-2,254,-78);
        t.assertTrue(w.getBlockState(plaque).isOf(Catalog.RIM_SEAL),"Missing survey plaque");
        for(int z=-88;z<=-57;z++){
            var centre=ort.point(0,254,z);
            // The multiplayer probe can have installed a real gate. Test the
            // full path on both the centre and the parallel bypass lane.
            boolean mounted=w.getBlockState(centre).isOf(dev.deepwell.Content.GATE);
            if(mounted)t.assertTrue(z>=-76&&z<=-67,"Compass gate outside its berth");
            standing(t,w,mounted?centre.up():centre,"lookout");
            standing(t,w,ort.point(-1,254,z),"bypass");
        }
        t.complete();
    }
    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=650)
    public void consecutiveRootGalleryAndRibs(TestContext t){
        var w=abyss(t);
        var a=frame(w,Stratum.FAULT);
        for(int x=-60;x<=60;x++) {
            int y=Transect.passY(x),z=Transect.passV(x);
            for(int i=-1;i<=1;i++)standing(t,w,a.point(x,y+1,z+i),"root "+x);
            if(x>-60)t.assertTrue(abs(Transect.passY(x-1)-y)<=1&&abs(Transect.passV(x-1)-z)<=1,"Step skipped "+x);
        }
        for(int x:new int[]{-32,7,41})
            for(int z=Transect.passV(x)+2;z<=-31;z++)standing(t,w,a.point(x,Transect.passY(x)+1,z),"window "+x);
        for(int x:new int[]{-60,60})
            for(int z=Transect.passV(x);z<=-24;z++)standing(t,w,a.point(x,Transect.passY(x)+1,z),"sill "+x);
        var top=frame(w,Stratum.VORTEX);
        int last=-296;
        for(int i=0;i<=Transect.LAST_STEP;i++){
            int x=Transect.spiralX(i),z=Transect.spiralZ(i),h=Transect.spiralY(i);
            int y=h+1;
            while (y>h-2&&w.isAir(top.point(x,y,z)))y--;
            t.assertTrue(abs(y-h)<=1&&abs(y-last)<=1,"Severed rib "+i+" "+y+" / "+last);
            standing(t,w,top.point(x,y+1,z),"rib "+i);
            last=y;
        }
        t.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=600)
    public void physicalWhiteWhistleAltar(TestContext t) {
        var w=abyss(t);
        var a=frame(w,Stratum.SEA);
        var floor=a.point(0,-153,72);
        var block=w.getBlockState(floor);
        t.assertTrue(block.isOf(Catalog.CRADLE),"Missing white whistle altar "+floor);
        try(var first=new Explorer(t,"FirstDiver");var other=new Explorer(t,"OtherDiver")){
            first.visit(w,floor.up());other.visit(w,floor.up().east());
            var owner=first.player;
            var partner=other.player;
            var whistle=WhistleItem.attune(owner);
            partner.setStackInHand(Hand.MAIN_HAND,whistle.copy());
            other.click(floor);
            t.assertTrue(!partner.hasVehicle(),"Borrowed whistle");
            owner.setStackInHand(Hand.MAIN_HAND,whistle);
            w.setBlockState(floor.down(19),Blocks.STONE.getDefaultState());
            first.click(floor);
            t.assertTrue(!owner.hasVehicle(),"Admitted into blocked shaft");
            w.setBlockState(floor.down(19),Blocks.AIR.getDefaultState());
            first.click(floor);
            t.assertTrue(owner.getVehicle() instanceof DivingBellEntity,"White whistle did not start the dive");
            t.assertTrue(block.getCollisionShape(w,floor,ShapeContext.of(owner)).isEmpty()
                    &&!block.getCollisionShape(w,floor,ShapeContext.of(partner)).isEmpty(),"Shared admission");
            for(int d=1;d<44;d++)t.assertTrue(w.isAir(floor.down(d)),"Shaft blocked at "+d);
            t.assertTrue(w.getBlockState(floor.down(44)).isOf(Blocks.WATER),"No landing pool");
            for(int z=49;z<=69;z++)standing(t,w,a.point(0,-196,z),"lower gallery");
            t.assertTrue(Stratum.at(floor.down(44).getY())==Stratum.CITY,"Landing outside VI");
            t.assertTrue(WhistleItem.recognizes(whistle,owner),"Lost whistle binding");
        }
        t.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=600)
    public void fieldKitchenAndSamples(TestContext t) {
        var w=abyss(t);
        try(var e=new Explorer(t,"FossilChef")){
            var a=frame(w,Stratum.FAULT);
            int y=Transect.passY(-15),z=Transect.passV(-15)-12;
            var fruit=a.point(-15,y+4,z);
            e.visit(w,a.point(-15,y+1,z+1));
            e.hands(null,null);e.click(fruit);
            t.assertTrue(e.count(Catalog.FRUIT)==2&&!w.getBlockState(fruit).get(CavePlant.RIPE),"Fruit not harvested");
            var city=frame(w,Stratum.CITY);
            var jar=city.point(49,-225,-1);
            e.visit(w,jar.up());e.hands(Items.GLASS_BOTTLE,null);e.click(jar);
            t.assertTrue(e.count(Catalog.SAMPLE)==1,"Empty sample");
            var light=city.point(56,-224,10);
            e.visit(w,city.point(56,-224,9));
            e.hands(null,null);e.click(light);
            t.assertTrue(w.getBlockState(light).get(VibrationLamp.ON)&&w.getBlockState(light).getLuminance()==15,"Unlit lamp");
            e.hands(Catalog.SAMPLE,null);e.click(light);
            t.assertTrue(e.count(Catalog.CYST)==1&&e.count(Items.GLASS_BOTTLE)==1,"Bad lamp test");
            var egg=city.point(72,-224,-9);
            e.visit(w,city.point(72,-224,-8));
            e.hands(null,null);e.click(egg);
            t.assertTrue(e.count(Catalog.SPRING_EGG)==1&&!w.getBlockState(egg).get(CavePlant.RIPE),"Egg nesting");
            var spring=city.point(66,-226,-8);
            e.visit(w,spring.up(2));e.hands(Catalog.SPRING_EGG,null);e.click(spring);
            t.assertTrue(e.count(Catalog.HOT_EGG)==1,"Hot spring failed to cook");
        }
        t.complete();
    }
}
