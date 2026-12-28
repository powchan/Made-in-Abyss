package dev.deepwell;

import dev.deepwell.field.Ascent;
import dev.deepwell.field.HistoricalField;
import dev.deepwell.field.HistoricalField.Bearing;
import dev.deepwell.field.HistoricalField.Relay;
import dev.deepwell.world.Stratum;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MechanicsTest {
    private final Tuning cfg = new Tuning();
    private final HistoricalField field = new HistoricalField(74633, cfg.stratumStrength);

    private Ascent climb() { return new Ascent(cfg.freeRise, cfg.strainPerPulse, cfg.restTicks); }

    @Test void sevenBandsCoverExactlyOneHeightInterval() {
        int[] count = new int[7];
        for (int y = Stratum.MIN_Y; y < Stratum.TOP; y++) {
            Stratum s = Stratum.at(y);
            assertTrue(y >= s.bottom() && y <= s.top());
            count[s.ordinal()]++;
        }
        assertArrayEquals(new int[]{96,96,96,96,96,96,96}, count);
        assertSame(Stratum.RIM, Stratum.at(500));
        assertSame(Stratum.VORTEX, Stratum.at(-500));
    }

    @Test void repeatedJumpsDescendingAndStandingNeverTrigger() {
        Ascent track = climb();
        for (int i = 0; i < 100; i++) {
            for (double y : new double[]{0,.42,.75,1.0,1.17,1.25,1.15,1,.7,.4,0}) {
                assertFalse(track.step(y, 5));
            }
        }
        for (int i = 0; i < 300; i++) assertFalse(track.step(-i * .25, 20));
        for (int i = 0; i < 100; i++) assertFalse(track.step(-75, 20));
        assertEquals(0, track.fraction());
    }

    @Test void slowLadderTriggersWhileRisingAndRestAndDropsReset() {
        Ascent track = climb();
        int hits = 0;
        for (int i = 0; i <= 300; i++) if (track.step(-30 + i * .05, 2)) hits++;
        assertEquals(3, hits);
        assertTrue(track.fraction() > 0);
        for (int j = 0; j < cfg.restTicks; j++) assertFalse(track.step(-15, 25));
        assertEquals(0, track.fraction());
        assertEquals(0, track.climbed());
        for (int i=1;i<=8;i++) assertFalse(track.step(-15 + i*.5, 1));
        assertTrue(track.fraction() > 0);
        assertFalse(track.step(-13, 2));
        assertEquals(0, track.fraction());
        assertFalse(track.step(50, 2));
        assertEquals(0, track.climbed());
    }

    @Test void oneTickDisplacementsCannotTriggerTheCurse() {
        for (double distance : new double[]{3.01, 4, 5.25, 8, 30, 500}) {
            Ascent track = climb();
            track.reset(-350);
            assertFalse(track.step(-350+distance,10));
            assertEquals(0,track.fraction());
            assertEquals(0,track.climbed());
        }
        Ascent noGrace = new Ascent(0,1,20);
        noGrace.reset(-330);
        assertFalse(noGrace.step(-329,8));
        assertFalse(noGrace.step(-328,8));
        assertTrue(noGrace.step(-327,8));
    }

    @Test void crossingSixBoundariesDoesNotForgiveOrMultiplyStrain() {
        Ascent track = climb();
        int hits = 0;
        for (int y = -380; y <= 260; y++) {
            if (track.step(y, 1)) hits++;
        }
        assertEquals((int)((640 - cfg.freeRise) / cfg.strainPerPulse), hits);
        track.reset(-380);
        for (int y = -380; y <= 260; y++) assertFalse(track.step(y, 0));
        assertEquals(0, track.fraction());
    }

    @Test void clearShaftAndCorrespondingDangerColumn() {
        Relay relay = new Relay(-16, 225, 15, Bearing.EAST, false);
        List<Relay> one = List.of(relay);
        for (int dy = -10; dy <= 10; dy++) {
            var src = field.sample(-14, 225 + dy, 15, one);
            var dst = field.sample(-2, 225 + dy, 15, one);
            assertTrue(src.clear());
            assertEquals(src.natural(), dst.imported(), 1e-9);
            assertTrue(dst.strength() > dst.natural());
        }
        assertEquals(0, field.sample(-16, 236, 15, one).exported());
        assertEquals(0, field.sample(-11, 225, 15, one).exported());
        assertEquals(0, field.sample(-16, 225, 15, List.of()).exported());
    }

    @Test void overlappingRelaysSplitAnExactBudgetEvenInLoops() {
        List<Relay> loop = List.of(new Relay(0,220,0,Bearing.NORTH,false),
                new Relay(1,220,0,Bearing.EAST,false), new Relay(0,220,-12,Bearing.SOUTH,true));
        double source = field.natural(0,220,0);
        var center = field.sample(0,220,0,loop);
        assertEquals(source, center.exported(), 1e-8);
        assertEquals(field.natural(0,220,-12), center.imported(), 1e-8);
        assertEquals(source/2, field.sample(12,220,0,loop).imported(), 1e-8);
        assertEquals(source/2, field.sample(0,220,-12,loop).strength(), 1e-8);
        assertFalse(center.clear());
    }

    @Test void denseMixedArraysAreConservativeOrderIndependentAndNonnegative() {
        Random rng = new Random(72041);
        var relays = new ArrayList<Relay>();
        for (int i = 0; i < 65; i++) {
            relays.add(new Relay(rng.nextInt(27) - 13, -302 + rng.nextInt(25), rng.nextInt(27) - 13,
                    Bearing.values()[i % 4], rng.nextBoolean()));
        }
        var shuffled = new ArrayList<>(relays);
        Collections.shuffle(shuffled, rng);
        double nativeTotal = 0, changedTotal = 0;
        for (int x = -30; x <= 30; x++) {
            for (int z = -30; z <= 30; z++) {
                var sample = field.sample(x, -290, z, relays);
                assertTrue(sample.strength() >= 0);
                assertEquals(sample.strength(), field.sample(x,-290,z,shuffled).strength(), 1e-8);
                nativeTotal += sample.natural();
                changedTotal += sample.strength();
            }
        }
        assertEquals(nativeTotal, changedTotal, 1e-7);
    }

    @Test void variationSeedAndDeepStrengthAreMeaningful() {
        var other = new HistoricalField(123, cfg.stratumStrength);
        double previous = 0;
        for (Stratum band : Stratum.values()) {
            double sum = 0, low = 999, high = 0;
            int count = 0;
            for (int x = -181; x < 181; x += 7) {
                for (int y = band.bottom(); y <= band.top(); y += 5) {
                    double s = field.natural(x, y, x / 2);
                    sum += s;
                    count++;
                    low = Math.min(s, low);
                    high = Math.max(s, high);
                    assertTrue(s > 0 && s < 2 * HistoricalField.TALL_CAPACITY);
                }
            }
            assertTrue(high - low > .35);
            assertTrue(sum/count > previous);
            previous = sum/count;
            assertNotEquals(field.natural(31,band.top(),0), other.natural(31,band.top(),0));
        }
        Relay shortRelay = new Relay(25,-310,3,Bearing.WEST,false);
        assertFalse(field.sample(25,-310,3,List.of(shortRelay)).clear());
        assertTrue(field.sample(25,-310,3,List.of(new Relay(25,-310,3,Bearing.WEST,true))).clear());
    }

    @Test void finalLayerContainsLocalPressureFrontsThatNeedReroutingOrExtraCapacity() {
        for (int y = -370; y < -292; y++) {
            for (int x = -120; x < 120; x++) {
                double s = field.natural(x,y,37);
                if (s < 4.1) continue;
                var a = new Relay(x,y,37,Bearing.EAST,true);
                var b = new Relay(x,y,38,Bearing.NORTH,true);
                assertFalse(field.sample(x,y,37,List.of(a)).clear());
                assertTrue(field.sample(x,y,37,List.of(a,b)).clear());
                assertEquals(s / 2, field.sample(x+12,y,37,List.of(a,b)).imported(),1e-7);
                return;
            }
        }
        fail("No deep pressure front found");
    }

    @Test void corruptSettingsAreRejectedAsAUnit() {
        assertTrue(cfg.valid());
        cfg.restTicks = 1;
        assertFalse(cfg.valid());
        cfg.restTicks = 20;
        cfg.stratumStrength[3] = Double.NaN;
        assertFalse(cfg.valid());
        cfg.stratumStrength[3] = 1;
        cfg.pulseDamage = null;
        assertFalse(cfg.valid());
    }
}
