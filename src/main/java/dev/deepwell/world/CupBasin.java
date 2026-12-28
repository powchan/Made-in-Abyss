package dev.deepwell.world;

import net.minecraft.util.math.BlockPos;
import static dev.deepwell.world.Noise.*;

/**
 * Matching the plant's origin and its broad outer lip lets an animal
 * find the water again without searching sections for nearby blocks.
 * Positions are just candidates. The living basin is checked in the
 * loaded world before any animal appears.
 */
public record CupBasin(BlockPos pore,BlockPos lip) {
    public static final int SPACING=19;
    static int stem(int variant){return 10+variant%8;}
    static int radius(int variant){return 6+((variant>>3)&3);}
    static int lobe(int variant){return (variant>>5)&3;}
    // Local coordinates in the petal which carries the broad lip.
    static int sideX(int n){return switch(lobe(n)){case 0->1;case 1->-1;default->0;};}
    static int sideZ(int n){return switch(lobe(n)){case 2->1;case 3->-1;default->0;};}
    static boolean landing(int n,int a,int b){
        int r=radius(n)-1;
        return Math.abs(a-sideX(n)*r)<=1 && Math.abs(b-sideZ(n)*r)<=1;
    }

    public static CupBasin wild(long seed,Landform land,int gx,int gz) {
        long h=hash(seed+125,gx,Stratum.GOBLETS.ordinal(),gz);
        int x=gx*SPACING+(int)(unit(h)*SPACING);
        int z=gz*SPACING+(int)(unit(mix(h+9))*SPACING);
        int n=(int)(mix(h)&0x7fff);
        int y=land.column(x,z).perch(Stratum.GOBLETS,false,22);
        if(y==Integer.MIN_VALUE)return null;
        var pore=new BlockPos(x,y+stem(n)+1,z);
        int r=radius(n)-1;
        return new CupBasin(pore,pore.add(sideX(n)*r,3,sideZ(n)*r));
    }

    public static CupBasin garden(Landmark a,int side){
        int z=side>0?-70:-77;
        return new CupBasin(a.point(side*27,-48,z),a.point(side*20,-44,z));
    }
}
