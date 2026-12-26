package dev.deepwell;

import dev.deepwell.world.Landform;
import dev.deepwell.world.Stratum;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LandformTest {
    @Test void neverWrapBackIntoTheShaft() {
        for (long seed=-128;seed<=127;seed++) {
            Landform land=new Landform(seed);
            var centre=land.axis(0,0);
            assertTrue(land.column(centre.x(),centre.z()).radius<2);
            for(int d:new int[]{-29999000,-528,-352,-176,176,352,528,29999000}) {
                for(int i=0;i<3;i++) {
                    int x=centre.x()+(i==0?0:d), z=centre.z()+(i==1?0:d);
                    assertEquals(centre,land.axis(x,z));
                    var c=land.column(x,z);
                    assertTrue(c.radius>120);
                    assertTrue(c.rock(227) && c.rock(93) && c.rock(-188) && c.rock(-288));
                    assertFalse(land.containsLandmarks(x & ~15,z & ~15));
                }
            }
        }
    }

    @Test void everySeedHasUnsealedCrossingsAndBuildableLedges() {
        for (long seed : new long[]{0, -4, 51234, 23017000, Long.MIN_VALUE, Long.MAX_VALUE}) {
            Landform land = new Landform(seed);
            int[] air = new int[7], ledges = new int[7], cliffs = new int[7];
            int shafts = 0;
            for (int x = -88; x < 88; x += 3) {
                for (int z = -88; z < 88; z += 3) {
                    var c = land.column(x, z);
                    boolean through = true;
                    assertTrue(c.rock(Stratum.MIN_Y));
                    assertFalse(c.rock(Stratum.TOP - 1));
                    for (Stratum s : Stratum.values()) {
                        int i = s.ordinal();
                        if (!c.rock(s.top()) && !c.rock(s.top()-1) && !c.rock(s.top()+1)) air[i]++;
                        if (c.perch(s, false, 5) > Integer.MIN_VALUE) ledges[i]++;
                        if (c.rock(s.top()-12)) cliffs[i]++;
                        if (through) {
                            for (int y = s.top(); y >= Math.max(-354,s.bottom()); y--) {
                                if (c.rock(y) || c.wet(y)) { through = false; break; }
                            }
                        }
                    }
                    if (through) shafts++;
                }
            }
            System.out.printf("seed=%d, open from rim to -354=%d, open boundaries=%s, ledges=%s%n",
                    seed, shafts, java.util.Arrays.toString(air), java.util.Arrays.toString(ledges));
            assertTrue(shafts > 5);
            for (int i = 0; i < 7; i++) {
                assertTrue(air[i] > 70, "closed boundary " + i);
                assertTrue(ledges[i] > 60, "too few landings " + i);
                if (i > 0) assertTrue(cliffs[i] > 150, "no cliff " + i);
            }
        }
    }

    @Test void geometryIsReproducibleRegardlessOfGenerationOrder() {
        var a = new Landform(73);
        var b = new Landform(73);
        var other = new Landform(75);
        int different = 0;
        for (int x : new int[]{-29999000, -17, -16, -1, 0, 15, 16, 31, 29999000}) {
            for (int z = -128; z < 128; z += 9) {
                var c = a.column(x,z);
                b.column(x-1000,z+1000);
                var same = b.column(x,z);
                assertEquals(c.topSurface(), same.topSurface());
                if (c.topSurface() != other.column(x,z).topSurface()) different++;
                for (int y = Stratum.MIN_Y; y < Stratum.TOP; y++) {
                    assertEquals(c.rock(y), same.rock(y));
                    assertFalse(c.wet(y) && c.rock(y));
                }
            }
        }
        assertTrue(different > 120);
    }
}
