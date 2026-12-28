package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.Folio;
import dev.deepwell.field.ExpeditionWeather;
import dev.deepwell.field.Inversion;
import dev.deepwell.probe.Explorer;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.*;
import java.util.ArrayList;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.*;
import net.minecraft.util.math.BlockPos;
import static dev.deepwell.world.Transect.*;

public final class WhorlTests implements FabricGameTest {
    private static Landmark frame7(ServerWorld w){
        long seed=Surveyor.seed(w);
        return frame(seed,new Landform(seed),Stratum.VORTEX);
    }
    private static BlockPos feet(Landmark a,int n){
        return a.point(spiralX(n),spiralY(n)+1,spiralZ(n));
    }
    private static BlockPos[] nearby(BlockPos c){
        var l=new ArrayList<BlockPos>();
        for(int x=-32;x<=32;x+=16)for(int z=-32;z<=32;z+=16)l.add(c.add(x,0,z));
        return l.toArray(BlockPos[]::new);
    }
    private static void tread(TestContext t,ServerWorld w,BlockPos at){
        t.assertTrue(!w.isAir(at.down())&&w.getFluidState(at.down()).isEmpty()
                && w.isAir(at)&&w.isAir(at.up())&&w.isAir(at.up(2)),"Whorl path obstructed "+at);
    }
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="whorl-paths",tickLimit=1100)
    public void twoDescendingPaths(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var a=frame7(w);
        var center=feet(a,Whorl.CORE);
        Explorer.whenReady(t,w,()->{
            t.assertTrue(Inversion.zone(w,center)==2&&w.getBlockState(center.down()).isOf(Catalog.ORGAN),"No sensory zone");
            var prev=feet(a,60);
            int roofs=0;
            for(int u=Whorl.FIRST;u<=Whorl.LAST;u++){
                var next=a.point(u,Whorl.shelf(u)+1,Whorl.curve(u));
                t.assertTrue(prev.getY()-next.getY()<=1&&prev.getY()>=next.getY(),"Forced climb or drop at "+u);
                int oldZ=a.v(prev.getX(),prev.getZ());
                int z=Whorl.curve(u);
                // Each offset is walkable: test both columns at changes of direction.
                for(int v=Math.min(z,oldZ);v<=Math.max(z,oldZ);v++){
                    BlockPos there=a.point(u,next.getY(),v);
                    tread(t,w,there);
                    t.assertTrue(Inversion.zone(w,there)<2,"Detour entered the hazard "+there);
                }
                if(ExpeditionWeather.covered(w,next))roofs++;
                prev=next;
            }
            t.assertTrue(prev.equals(feet(a,96))&&roofs>=19,"No covered return "+roofs);
            for(int i=60;i<=96;i++)tread(t,w,feet(a,i));
            var marker=w.getBlockState(center.down());
            try{
                w.setBlockState(center.down(),Blocks.BONE_BLOCK.getDefaultState());
                t.assertTrue(Inversion.zone(w,center)==0,"Inversion active without the original tissue");
            }finally{w.setBlockState(center.down(),marker);}
            t.complete();
        },nearby(center));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="whorl-sight",tickLimit=900)
    public void hidingEndsBeforeWindup(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var a=frame7(w);
        var center=feet(a,Whorl.CORE);
        Explorer.whenReady(t,w,()->{
            var giant=(Hunter)Species.site(Ecology.GIANT).type.create(w);
            try(var e=new Explorer(t,"Ash")){
                e.visit(w,feet(a,81));
                giant.refreshPositionAndAngles(center.getX()+.5,center.getY()+1,center.getZ()+.5,0,0);
                t.assertTrue(w.spawnEntity(giant),"Spawn failed");
                giant.shroud(w);
                t.assertTrue(giant.isInvisible()&&!giant.charging(),"No veil or false attack");
                giant.setTarget(e.player);
                for(int i=0;i<44&&!giant.charging();i++)giant.mobTick();
                t.assertTrue(!giant.isInvisible()&&giant.charging(),"Invisible wind-up");
                t.assertTrue(giant.currentMove()==Hunter.Move.ABDUCTOR&&e.player.getHealth()==20,"Silent hit");
                giant.shroud(w);
                t.assertTrue(!giant.isInvisible(),"Attack hidden again");
            }finally{giant.discard();}
            t.complete();
        },nearby(center));
    }

    @GameTest(templateName=EMPTY_STRUCTURE,batchId="whorl-signal",tickLimit=1200)
    public void aReferenceOutsideTheArc(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var a=frame7(w);
        var center=feet(a,Whorl.CORE);
        Explorer.whenHeld(t,w,release->{
            var first=new Explorer(t,"Echo");
            var second=new Explorer(t,"Guide");
            var solo=new Explorer(t,"Grip");
            var natural=w.getGameRules().get(net.minecraft.world.GameRules.DO_MOB_SPAWNING);
            boolean original=natural.get();
            Runnable finish=()->{
                natural.set(original,w.getServer());
                first.close();second.close();solo.close();release.run();
            };
            try{
                natural.set(false,w.getServer());
                first.visit(w,center);second.visit(w,feet(a,64));solo.visit(w,feet(a,79));
                solo.hands(null,Catalog.ROPE.asItem());solo.player.setSneaking(true);
                var p=first.player;
                var q=second.player;
                t.assertTrue(Inversion.zone(w,q.getBlockPos())==1,"Guide not in warning band");
                // Embedded connections are not in the server's network list.
                // The world increments age, but ServerPlayNetworkHandler.tick
                // normally supplies playerTick(), which ages the effects.
                for(int tick=1;tick<=160;tick++)t.waitAndRun(tick,()->{
                    if(!p.isRemoved())p.playerTick();
                    if(!q.isRemoved())q.playerTick();
                    if(!solo.player.isRemoved())solo.player.playerTick();
                });
                t.waitAndRun(12,()->{
                    try{
                        t.assertTrue(p.hasStatusEffect(Catalog.NUMB)&&p.hasStatusEffect(StatusEffects.DARKNESS),
                                "Stationary visitor did not lose perception");
                        t.assertTrue(!q.hasStatusEffect(Catalog.NUMB)&&!solo.player.hasStatusEffect(Catalog.NUMB),
                                "Impaired outside arc or while gripping");
                        t.assertTrue(p.getHealth()==20&&!Folio.get(w).hollow(p.getUuid()),"Mistaken for an ascent");
                        second.hands(Catalog.WHISTLES.get(1),null);q.setSneaking(true);
                        t.assertTrue(second.use(),"No signal from the edge");
                    }catch(Throwable error){finish.run();throw error;}
                });
                t.waitAndRun(72,()->{
                    try{
                        t.assertTrue(!p.hasStatusEffect(Catalog.NUMB)&&!p.hasStatusEffect(StatusEffects.DARKNESS),
                                "Could not follow the outside signal "+p.age+" "+p.getStatusEffects());
                        t.assertTrue(Folio.get(w).pass(p.getUuid())==0&&p.isAlive(),"Signal changed the passage ledger");
                    }catch(Throwable error){finish.run();throw error;}
                });
                t.waitAndRun(161,()->{
                    try{
                        t.assertTrue(p.hasStatusEffect(Catalog.NUMB)&&p.isAlive(),"Guide became permanent protection "+p.age+" "+p.getStatusEffects());
                        t.assertTrue(!solo.player.hasStatusEffect(Catalog.NUMB),"Rope failed after signal expired");
                    }finally{finish.run();}
                    t.complete();
                });
            }catch(Throwable error){finish.run();throw error;}
        },nearby(center));
    }
}
