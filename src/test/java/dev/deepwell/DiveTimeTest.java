package dev.deepwell;

import dev.deepwell.explore.DiveTime;
import dev.deepwell.world.Stratum;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DiveTimeTest {
    @Test void oneClockPerExpedition(){
        DiveTime a=new DiveTime(2,6);
        for(int n=0;n<8000;n++)a.step(Stratum.RIM);
        assertEquals(a.surface(),a.subjective());
        DiveTime b=DiveTime.read(a.save());
        for(int n=0;n<16000;n++)b.step(Stratum.CITY);
        assertEquals(24000,b.surface());
        assertEquals(13760,b.subjective());
        assertEquals(Stratum.CITY,b.deepest());
        assertEquals(Stratum.RIM,a.deepest());
        b.close(4,8);b.close(12,25);
        b.step(Stratum.VORTEX);
        var c=DiveTime.read(b.save());
        assertTrue(c.finished());
        assertEquals(2,c.finds(14));
        assertEquals(2,c.observations(23));
        assertEquals(24000,c.surface());
        assertEquals(Stratum.CITY,c.deepest());
    }

    @Test void differencesIncreaseAtDepth(){
        long previous=1001;
        for(var layer:Stratum.values()){
            var trip=new DiveTime(4,5);
            for(int i=0;i<1000;i++)trip.step(layer);
            assertEquals(1000,trip.surface());
            assertTrue(trip.subjective()>0&&trip.subjective()<previous);
            previous=trip.subjective();
        }
    }

    @Test void absentOrInvalidRecordIsIgnored(){
        assertNull(DiveTime.read(new long[0]));
        var invalid=new long[10];
        invalid[3]=-5;assertNull(DiveTime.read(invalid));
        invalid[3]=Long.MAX_VALUE;assertNull(DiveTime.read(invalid));
        invalid[3]=0;invalid[9]=2;assertNull(DiveTime.read(invalid));
    }
}
