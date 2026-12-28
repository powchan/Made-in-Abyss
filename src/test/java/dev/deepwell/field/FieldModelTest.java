package dev.deepwell.field;

import dev.deepwell.world.Landform;
import dev.deepwell.world.Stratum;
import dev.deepwell.world.Transect;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class FieldModelTest {
    private final double[] multipliers={1,1,1,1,1,1,1};

    @Test void oneCentreAndAWeakerOuterWall(){
        for(long seed:new long[]{0,81,-9941,Long.MAX_VALUE}){
            var shape=new Landform(seed);
            var axis=shape.axis(0,0);
            var field=new FieldModel(seed,multipliers);
            for(var b:Stratum.values()) {
                double mid=0,edge=0;
                for(int y=b.bottom();y<=b.top();y++){
                    int x=axis.x(),z=axis.z();
                    mid+=field.natural(x,y,z);
                    edge+=field.natural(x+100,y,z);
                    assertEquals(1.08,shape.exposure(x,y,z),.00001);
                    assertEquals(.51,shape.exposure(x+Landform.PITCH*7,y,z-Landform.PITCH*4),.00001);
                }
                assertTrue(mid>edge*1.48,"Weak wall lost "+b+" "+seed);
                assertTrue(edge>0);
            }
        }
    }
    @Test void aShelterHidesMovementWithoutMovingPressure(){
        var calm=new FieldModel.Shelter(3,-53,9,9,12,3);
        var w=new FieldModel(13L,multipliers,List.of(calm));
        var bare=new FieldModel(13L,multipliers);
        assertEquals(0,w.natural(3,-51,10));
        assertEquals(0,FieldModel.anticipation(w.natural(3,-51,10)));
        assertEquals(0,FieldModel.anticipation(.39));
        assertEquals(1,FieldModel.anticipation(2.1));
        assertTrue(FieldModel.anticipation(.92)>0&&FieldModel.anticipation(.92)<.5);
        for(int x:new int[]{13,-7})
            assertEquals(bare.natural(x,-52,9),w.natural(x,-52,9));
    }
    @Test void depthBreaksFollowTheMapOnly(){
        int[] map={0,1350,2600,7000,12000,13000,15500};
        for(var b:Stratum.values()){
            assertEquals(map[b.ordinal()],Transect.depth(b.top()));
            for(int y=b.top();y>=b.bottom();y--){
                assertTrue(Transect.depth(y)>=Transect.depth(y+1));
                if(b==Stratum.VORTEX)assertEquals(15500,Transect.depth(y));
                else assertTrue(Transect.depth(y)<map[b.ordinal()+1]);
            }
        }
    }
}
