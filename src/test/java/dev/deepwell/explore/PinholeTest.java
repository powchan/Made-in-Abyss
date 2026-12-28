package dev.deepwell.explore;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PinholeTest {
    private static int cell(byte[] picture,int u,int v){return (picture[v*Pinhole.W+u]&255)>>>2;}
    private static int middle(byte[] picture){return cell(picture,Pinhole.W/2,Pinhole.H/2);}
    @Test void preservesHandednessAndPitch(){
        Pinhole.Scene target=(x,y,z)->z==5?(y>0?34:x>0?21:61):0;
        byte[] image=Pinhole.expose(target,.5,.5,.5,0,0);
        assertEquals(21,cell(image,6,37));
        assertEquals(61,cell(image,103,37));
        assertEquals(34,cell(image,33,9));
        for(int i=0;i<4;i++){
            int[] code={1,2,3,4};
            image=Pinhole.expose((x,y,z)->z==5?1:x==-5?2:z==-5?3:x==5?4:0,-.2,.5,-.7,i*90,0);
            assertEquals(code[i],middle(image));
        }
        Pinhole.Scene roof=(x,y,z)->y==4?51:y==-3?48:0;
        assertEquals(51,middle(Pinhole.expose(roof,-1,0,0,90,-90)));
        assertEquals(48,middle(Pinhole.expose(roof,-1,0,0,180,90)));
    }
    @Test void thinRopesAndCarpetsDoNotFillTheirCells() {
        var scene=Pinhole.expose((x,y,z)->z==5?9:x==0&&z==1?Pinhole.ROPE|3:0,.5,.5,.5,0,0);
        assertEquals(3,middle(scene));
        assertEquals(9,cell(scene,Pinhole.W/2-15,Pinhole.H/2));
        assertEquals(9,middle(Pinhole.expose((x,y,z)->z==5?9:z==1?Pinhole.CARPET|4:0,.5,.5,.5,0,0)));
        assertEquals(4,middle(Pinhole.expose((x,y,z)->z==5?9:z==1?Pinhole.SLAB|4:0,.5,.3,.5,0,0)));
        assertEquals(9,middle(Pinhole.expose((x,y,z)->z==5?9:z==1?Pinhole.TOP|4:0,.5,.3,.5,0,0)));
    }
    @Test void neverReadsThroughOcclusionOrOutsideLimit(){
        int[] seen=new int[2];
        Pinhole.Scene edge=(x,y,z)->{
            seen[0]++;
            if(z>4)seen[1]++;
            return z==4?-1:0;
        };
        assertArrayEquals(new byte[Pinhole.SIZE],Pinhole.expose(edge,0,0,0,0,0));
        assertEquals(0,seen[1]);
        assertTrue(seen[0]>=Pinhole.SIZE);
        Pinhole.Scene empty=(x,y,z)->{
            assertTrue(Math.abs(x)<=32&&Math.abs(y)<=32&&Math.abs(z)<=32);
            return 0;
        };
        for(int i=0;i<=7;i++)assertEquals(0,middle(Pinhole.expose(empty,0,.97,0,45*i,-45+i*15)));
        assertEquals(55,middle(Pinhole.expose((x,y,z)->z>=3?55:0,.5,.5,.5,0,0)));
        assertEquals(11,middle(Pinhole.expose((x,y,z)->z==1?11:z>1?55:0,.5,.5,.5,0,0)));
    }
}
