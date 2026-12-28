package dev.deepwell.field;

import static dev.deepwell.field.HistoricalField.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

final class FlowPointTest {
    private static final HistoricalField FIELD=new HistoricalField(217L,new double[]{1,2,.5,1.5,0,1,1});

    private void compare(int x,int y,int z,List<Relay> input) {
        var point=new FlowPoint(x,y,z);
        for (var r:input) point.accept(r);
        assertEquals(FIELD.sample(x,y,z,input),point.read(FIELD));
    }

    @Test void everyDiskEdgeAndEveryOutlet() {
        assertTrue(REACH>2*RADIUS);
        for(int dx=-SEARCH-1;dx<=SEARCH+1;dx++) for(int dz=-SEARCH-1;dz<=SEARCH+1;dz++) {
            for(Bearing b:Bearing.values()) {
                compare(11,103,-13,List.of(new Relay(11+dx,113,-13+dz,b,false),
                        new Relay(11+dx,88,-13+dz,Bearing.WEST,true),
                        new Relay(11+dx,119,-13+dz,b,true)));
            }
        }
    }

    @Test void exactOrderForMixedDenseArrays() {
        var random=new Random(2188);
        for (int y:new int[]{-384,-289,-288,-193,-192,-97,-96,-1,0,95,96,191,192,287}) {
            int x=y%2==0?-29999900:29999900;
            var relays=new ArrayList<Relay>();
            for (int i=0;i<4096;i++) relays.add(new Relay(x+random.nextInt(49)-24,y+random.nextInt(35)-17,
                    -x+random.nextInt(49)-24,Bearing.values()[i%4],random.nextBoolean()));
            for(int n=-10;n<=10;n++) compare(x+n,y,-x-n,relays);
        }
    }
}
