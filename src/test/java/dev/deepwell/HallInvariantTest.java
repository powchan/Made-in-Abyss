package dev.deepwell;

import dev.deepwell.ruins.Trial;
import dev.deepwell.world.*;
import java.util.*;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HallInvariantTest {
    @Test void oneLandmarkPerTwoByTwoWellsWithStableLocalCoordinates(){
        var axes=new HashSet<String>();
        for(long seed:new long[]{0,242,-300,Long.MIN_VALUE,Long.MAX_VALUE}) {
            var land=new Landform(seed);
            for(var layer:Stratum.values()) {
                assertTrue(Landmark.forCell(seed,land,0,0,layer).present(),"Missing first site "+layer);
                for(int a=-3;a<=3;a++)for(int b=-3;b<=3;b++) {
                    int found=0;
                    for(int i=a*2;i<a*2+2;i++)for(int j=b*2;j<b*2+2;j++) {
                        var site=Landmark.forCell(seed,land,i,j,layer);
                        if(!site.present())continue;
                        found++;
                        axes.add(site.dx()+","+site.dz());
                        assertEquals(1,Math.abs(site.dx())+Math.abs(site.dz()));
                        assertEquals(layer,Stratum.at(site.y()-14));
                        assertEquals(layer,Stratum.at(site.y()+26));
                        var hall=Hall.forCell(seed,land,i,j,layer);
                        // Both the full footprint and the narrow approach stay in this cell.
                        for(int z:new int[]{-43,-31,0,31}) {
                            int w=z<-31?4:31;
                            for(int x:new int[]{-w,0,w}) {
                                int u=site.x(x,z),v=site.z(x,z);
                                assertEquals(site,Landmark.at(seed,land,u,v,layer));
                                assertEquals(x,site.u(u,v));assertEquals(z,site.v(u,v));
                                assertTrue(site.overlaps(u,site.y(),v));
                                // Compare actual geometry. The hall's broader reservation
                                // also includes an unused buffer around its stone walls.
                                int side=Math.abs(hall.u(u,v)),depth=hall.v(u,v);
                                assertFalse(side<=22 && depth>=-8 && depth<=50);
                                assertFalse(side<=8 && depth>=-87 && depth<=-71);
                            }
                        }
                    }
                    assertEquals(1,found,"Missing or duplicate landmark at "+a+","+b+" in "+layer);
                }
            }
        }
        assertEquals(4,axes.size());
    }

    @Test void floorPlansNeverCrossCellBoundaries(){
        var all=new HashSet<Integer>();
        for(long seed:new long[]{0,242,-300,Long.MIN_VALUE,Long.MAX_VALUE}){
            Landform l=new Landform(seed);
            for(int i=-6;i<=6;i++)for(int j=-6;j<=6;j++)for(var s:Stratum.values()){
                Hall h=Hall.forCell(seed,l,i,j,s);
                all.add(h.turn());
                for(int x:new int[]{-22,-8,0,8,22})for(int z:new int[]{-87,-71,-8,0,50}){
                    assertEquals(h,Hall.at(seed,l,h.x(x,z),h.z(x,z),s));
                    assertEquals(x,h.u(h.x(x,z),h.z(x,z)));
                    assertEquals(z,h.v(h.x(x,z),h.z(x,z)));
                }
                for(int dh:new int[]{-12,18,h.campHeight()+9,h.campHeight()-8})assertEquals(s,Stratum.at(h.y()+dh));
                assertEquals(3,IntStream.range(0,3).map(h::pitch).distinct().count());
                assertTrue(h.real()>=0&&h.real()<3);
                assertTrue(IntStream.range(0,8).map(Trial::weight).anyMatch(v->v==h.balance()));
            }
        }
        assertEquals(Set.of(0,1,2,3),all);
    }
    @Test void linkedWheelsAreReversibleAndEveryBoardIsSolvable(){
        for(int bits=0;bits<64;bits++)for(int goal=0;goal<64;goal++){
            int state=bits;
            for(int i=0;i<3;i++){
                assertEquals(state,Trial.spin(Trial.spin(state,i,false),i,true));
                int steps=0;
                while(((state>>(2*i))&3)!=((goal>>(2*i))&3)){
                    assertTrue(++steps<=3);state=Trial.spin(state,i,false);
                }
            }
            assertEquals(goal,state);
        }
    }
}
