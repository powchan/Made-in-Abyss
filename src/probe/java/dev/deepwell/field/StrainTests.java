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
    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=400)
    public void escalatingEffectsAndMirror(TestContext ctx) {
        var w=ctx.getWorld().getServer().getWorld(Deepwell.ABYSS);
        try (var e=new Explorer(ctx,"StrainTest")) {
            var p=e.player;
            e.visit(w,new BlockPos(-8,-223,19));
            ctx.assertTrue(!Expeditions.config().strictLastDive,"Default must be forgiving");
            Expeditions.pulse(p,Stratum.RIM);
            ctx.assertTrue(p.hasStatusEffect(StatusEffects.NAUSEA) && p.getHealth()==20,"I");
            Expeditions.pulse(p,Stratum.FOREST);
            ctx.assertTrue(p.hasStatusEffect(StatusEffects.WEAKNESS),"II");
            Expeditions.pulse(p,Stratum.FAULT);
            ctx.assertTrue(p.hasStatusEffect(StatusEffects.DARKNESS),"III");
            Expeditions.pulse(p,Stratum.GOBLETS);
            ctx.assertTrue(p.hasStatusEffect(StatusEffects.MINING_FATIGUE),"IV");
            Expeditions.pulse(p,Stratum.SEA);
            ctx.assertTrue(p.hasStatusEffect(Catalog.NUMB)&&p.hasStatusEffect(StatusEffects.BLINDNESS),"V");
            Expeditions.pulse(p,Stratum.CITY);
            Expeditions.pulse(p,Stratum.CITY);
            ctx.assertTrue(p.getStatusEffect(Catalog.HOLLOW).getAmplifier()==1 && p.isAlive(),"VI stacks");
            Expeditions.pulse(p,Stratum.VORTEX);
            ctx.assertTrue(p.isAlive(),"VII unexpectedly fatal");
            e.hands(Catalog.relic(Relic.FATE_MIRROR),null);
            ctx.assertTrue(e.use() && !p.hasStatusEffect(Catalog.NUMB) && !p.hasStatusEffect(Catalog.HOLLOW)
                    && !p.hasStatusEffect(StatusEffects.WEAKNESS),"Mirror cleanse");
        }
        ctx.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=400)
    public void lastDiveBypassesLampOnlyWhenConfigured(TestContext ctx) {
        var cfg=Expeditions.config();
        var w=ctx.getWorld().getServer().getWorld(Deepwell.ABYSS);
        boolean old=cfg.strictLastDive;
        var lamp=Catalog.relic(Relic.SOUL_LAMP);
        try (var e=new Explorer(ctx,"Lamp"); var f=new Explorer(ctx,"LastDive")) {
            var p=e.player;
            e.visit(w,new BlockPos(8,-237,11));
            for(int tick=0;tick<61;tick++)p.tick(); // server's join protection
            e.hands(lamp,null);
            p.damage(p.getDamageSources().magic(),60);
            ctx.assertTrue(p.isAlive() && p.getHealth()==6 && e.count(lamp)==0,"Lamp did not save exactly once");
            p.setHealth(20);
            cfg.strictLastDive=true;
            e.hands(lamp,null);
            Expeditions.pulse(p,Stratum.CITY);
            ctx.assertTrue(p.isAlive() && p.hasStatusEffect(Catalog.HOLLOW),"First VI pulse should warn");
            Expeditions.pulse(p,Stratum.CITY);
            ctx.assertTrue(!p.isAlive(),"Repeated VI pulse was not fatal under strict mode");
            f.visit(w,new BlockPos(8,-323,11));
            f.hands(null,lamp);
            Expeditions.pulse(f.player,Stratum.VORTEX);
            ctx.assertTrue(!f.player.isAlive(),"VII must kill in strict mode even with lamp");
        } finally {
            cfg.strictLastDive=old;
        }
        ctx.complete();
    }
}
