package dev.deepwell.field;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.Relic;
import dev.deepwell.probe.Explorer;
import dev.deepwell.world.Stratum;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public final class StrainTests implements FabricGameTest {
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="private-vision",tickLimit=650)
    public void privateMirage(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var spot=new BlockPos(5,44,9);
        Explorer.whenReady(t,w,()->{
            try(var a=new Explorer(t,"Ascending");var b=new Explorer(t,"Beside")){
                a.visit(w,spot);b.visit(w,spot.east());
                var box=new net.minecraft.util.math.Box(spot).expand(12);
                int before=w.getOtherEntities(null,box).size();
                Expeditions.pulse(a.player,Stratum.FAULT);
                t.assertTrue(a.player.hasStatusEffect(Catalog.VISION)
                        &&a.player.getStatusEffect(Catalog.VISION).getDuration()==68
                        &&!b.player.hasStatusEffect(Catalog.VISION),"A phantom reached a second player");
                t.assertTrue(w.getOtherEntities(null,box).size()==before,"The mirage created an entity");
            }
            t.complete();
        },spot);
    }
    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=400)
    public void escalatingEffectsAndMirror(TestContext ctx) {
        var w=ctx.getWorld().getServer().getWorld(Deepwell.ABYSS);
        try (var e=new Explorer(ctx,"StrainTest")) {
            var p=e.player;
            e.visit(w,new BlockPos(-8,-223,19));
            Expeditions.pulse(p,Stratum.RIM);
            ctx.assertTrue(p.hasStatusEffect(StatusEffects.NAUSEA) && p.getHealth()==20,"I");
            Expeditions.pulse(p,Stratum.FOREST);
            ctx.assertTrue(p.hasStatusEffect(StatusEffects.WEAKNESS)&&p.hasStatusEffect(StatusEffects.MINING_FATIGUE),"II");
            Expeditions.pulse(p,Stratum.FAULT);
            ctx.assertTrue(p.hasStatusEffect(StatusEffects.DARKNESS)&&p.hasStatusEffect(Catalog.VISION),"III");
            Expeditions.pulse(p,Stratum.GOBLETS);
            ctx.assertTrue(p.hasStatusEffect(StatusEffects.MINING_FATIGUE),"IV");
            Expeditions.pulse(p,Stratum.SEA);
            ctx.assertTrue(p.hasStatusEffect(Catalog.NUMB)&&p.hasStatusEffect(StatusEffects.BLINDNESS),"V");
            Expeditions.pulse(p,Stratum.CITY);
            var book=dev.deepwell.explore.Folio.get(w);
            ctx.assertTrue(book.hollow(p.getUuid()) && p.isAlive(),"VI must leave a persistent mark");
            e.hands(Catalog.relic(Relic.FATE_MIRROR),null);
            ctx.assertTrue(!e.use() && p.hasStatusEffect(Catalog.NUMB) && p.hasStatusEffect(Catalog.HOLLOW),
                    "Retired mirror affected the player");
            p.clearStatusEffects();
            Expeditions.pulse(p,Stratum.CITY);
            ctx.assertTrue(book.hollow(p.getUuid()) && p.hasStatusEffect(Catalog.HOLLOW),"Lost permanent state");
            var home=w.getServer().getOverworld();
            e.visit(home,home.getSpawnPos().up());
            p.setSneaking(true);
            e.hands(Catalog.relic(Relic.LIFE_STONE),null);
            ctx.assertTrue(!e.use()&&book.hollow(p.getUuid()),"A grade II stone paid a grade I cost");
            e.hands(Catalog.relic(Relic.WATER_CUP),null);
            ctx.assertTrue(e.use() && p.getMainHandStack().isEmpty() && !book.hollow(p.getUuid())
                    && !p.hasStatusEffect(Catalog.HOLLOW),"Recovery requires an offering in the overworld");
        }
        ctx.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=400)
    public void twoSeparateCrossings(TestContext ctx) {
        var w=ctx.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var book=dev.deepwell.explore.Folio.get(w);
        try(var e=new Explorer(ctx,"TwoPasses")) {
            var p=e.player;
            e.visit(w,new BlockPos(4,-310,15));
            p.setSneaking(true);
            e.hands(Catalog.relic(Relic.EMBER_LENS),null);
            e.use();
            ctx.assertTrue(book.pass(p.getUuid())==0 && !p.getMainHandStack().isEmpty(),"Low tier relic paid");
            e.hands(Catalog.relic(Relic.FROST_EYE),null);
            ctx.assertTrue(e.use() && p.getMainHandStack().isEmpty() && book.pass(p.getUuid())==7,"VII payment");
            e.hands(Catalog.relic(Relic.STAR_THREAD),null);
            ctx.assertTrue(e.use() && !p.getMainHandStack().isEmpty(),"Duplicate consumption");
            for(int i=0;i<12;i++)Expeditions.pulse(p,Stratum.VORTEX);
            ctx.assertTrue(p.isAlive(),"Pass must last through the whole crossing");
            Expeditions.leave(p,Stratum.VORTEX,Stratum.CITY);
            ctx.assertTrue(book.pass(p.getUuid())==0 && p.isAlive(),"VII protection leaked to VI");
            e.visit(w,new BlockPos(4,-217,15));
            ctx.assertTrue(e.use() && p.getMainHandStack().isEmpty() && book.pass(p.getUuid())==6,"VI payment");
            Expeditions.pulse(p,Stratum.CITY);
            Expeditions.leave(p,Stratum.CITY,Stratum.SEA);
            ctx.assertTrue(book.pass(p.getUuid())==0 && !book.hollow(p.getUuid()),"VI protection leaked or failed");
            Expeditions.leave(p,Stratum.CITY,Stratum.SEA);
            ctx.assertTrue(book.hollow(p.getUuid()),"Short rests cannot skip a boundary");
        }
        ctx.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=400)
    public void lastDiveBypassesLamp(TestContext ctx) {
        var w=ctx.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var lamp=Catalog.relic(Relic.SOUL_LAMP);
        try (var e=new Explorer(ctx,"Lamp"); var f=new Explorer(ctx,"LastDive")) {
            var p=e.player;
            e.visit(w,new BlockPos(8,-237,11));
            for(int tick=0;tick<61;tick++)p.tick();
            e.hands(lamp,null);
            p.damage(p.getDamageSources().magic(),60);
            ctx.assertTrue(!p.isAlive(),"A retired lamp prevented ordinary death");
            f.visit(w,new BlockPos(8,-323,11));
            f.hands(null,lamp);
            Expeditions.pulse(f.player,Stratum.VORTEX);
            ctx.assertTrue(!f.player.isAlive(),"VII must kill even with an unspent lamp");
        }
        ctx.complete();
    }
}
