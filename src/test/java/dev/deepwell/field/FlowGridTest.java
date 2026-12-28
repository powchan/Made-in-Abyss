package dev.deepwell.field;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static dev.deepwell.field.HistoricalField.*;

class FlowGridTest {
    private final HistoricalField model=new HistoricalField(750714L,new double[]{1,0.5,1.25,1,1,2,1});
    private void compare(int x,int y,int z,List<Relay> layout) {
        var map=new FlowGrid(model,x,y,z,12,2,layout);
        for(int dx=-12;dx<=12;dx+=2) for(int dz=-12;dz<=12;dz+=2){
            assertTrue(map.contains(x+dx,y,z+dz));
            // Exact equality, including split ratios and direction order.
            assertEquals(model.sample(x+dx,y,z+dz,layout),map.read(x+dx,z+dz));
        }
        assertFalse(map.contains(x+1,y,z));
        assertFalse(map.contains(x,y+1,z));
        assertFalse(map.contains(x+14,y,z));
        assertFalse(map.contains(x-14,y,z));
        assertFalse(map.contains(x,y,z+13));
    }

    @Test void denseGridMatchesEveryDirectSampleAcrossBoundaries() {
        var random=new Random(543253);
        for(int y:new int[]{-384,-289,-288,-193,-192,-97,-96,-1,0,95,96,191,192,287}){
            int x=2*random.nextInt(2000000)-1000000+1, z=1-x;
            var layout=new ArrayList<Relay>();
            for(int i=0;i<1100;i++)layout.add(new Relay(x+random.nextInt(81)-40,y+random.nextInt(45)-22,
                    z+random.nextInt(81)-40,Bearing.values()[random.nextInt(4)],random.nextBoolean()));
            compare(x,y,z,layout);
        }
    }

    @Test void translatedCornersAndCompetingOutletsAreNotLost(){
        for(Bearing b:Bearing.values())for(int sign:new int[]{-1,1}){
            int x=-13,z=-48;
            int sx=x-b.dx*2,sz=z-b.dz*2;
            if(b.dx==0)sx+=12*sign;else sz+=12*sign;
            var layout=new ArrayList<Relay>();
            for(Bearing out:Bearing.values()){
                layout.add(new Relay(sx-b.dx/3,-345,sz-b.dz/3,out,true));
                layout.add(new Relay(sx,-320,sz,out,false));
                layout.add(new Relay(sx,-319,sz,out,false));
            }
            compare(x,-330,z,layout);
        }
    }

    @Test void sparseAndExtremeCoordinatesStayEquivalent(){
        for(int x:new int[]{-29999000,-32,-1,0,17,29999000}){
            compare(x,201,-x,List.of());
            for(Bearing dir:Bearing.values())
                compare(x,201,-x,List.of(new Relay(x+3,212,-x+1,dir,true),new Relay(x+2,188,-x,dir,false)));
        }
    }

    @Test void scanNeverRetainsSubsequentChanges(){
        var relays=new ArrayList<Relay>();
        relays.add(new Relay(0,-165,0,Bearing.WEST,true));
        var before=new FlowGrid(model,0,-165,0,12,2,relays);
        relays.clear();
        var after=new FlowGrid(model,0,-165,0,12,2,relays);
        assertTrue(before.read(-12,0).imported()>0);
        assertEquals(0,after.read(-12,0).imported());
        assertTrue(before.read(0,0).exported()>0);
        assertEquals(0,after.read(0,0).exported());
    }
}
