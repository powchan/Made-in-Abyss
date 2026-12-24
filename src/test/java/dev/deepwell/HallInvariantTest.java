package dev.deepwell;

import dev.deepwell.ruins.Trial;
import dev.deepwell.world.*;
import java.util.*;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HallInvariantTest {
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
