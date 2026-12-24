package dev.deepwell.field;

import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AscentSamplingTest {
    @Test void skippingUnchargedMotionMatchesAlwaysSampling() {
        var random=new Random(2287135);
        for (double grace:new double[]{0, 0.3, 2.5, 8}) {
            var eager=new Ascent(grace,3.4,36);
            var lazy=new Ascent(grace,3.4,36);
            double height=-158;
            int calls=0, pulses=0;
            for (int i=0;i<40000;i++) {
                height+=switch (random.nextInt(20)) {
                    case 0 -> 9;
                    case 1 -> -12;
                    case 2 -> -2;
                    case 3 -> 1e-6;
                    case 4 -> 3;
                    case 5,6,7 -> 0;
                    default -> random.nextDouble()-.29;
                };
                boolean sample=lazy.needsField(height);
                if (sample) calls++;
                double strength=random.nextDouble()*5;
                boolean pulse=eager.step(height,strength);
                if (pulse) pulses++;
                assertEquals(pulse,lazy.step(height,sample?strength:0));
                assertEquals(eager.climbed(),lazy.climbed());
                assertEquals(eager.fraction(),lazy.fraction());
            }
            assertTrue(calls<20000 && calls>0 && pulses>0);
        }
    }
}
