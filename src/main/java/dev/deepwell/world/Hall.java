package dev.deepwell.world;

import net.minecraft.util.math.BlockPos;

/** One hall and one workshop per layer. Nonzero cells only identify historic structures.
 * No coordinate in either footprint depends on generation order or live blocks.
 * Local z=0 faces the well. The front apron starts at radius 20, the apse ends at 78. */
public record Hall(Stratum layer,int centreX,int y,int centreZ,int turn,long key) {
    private static final int[] Y={237,142,48,-59,-159,-240,-328};
    private static final int[] DX={1,0,-1,0}, DZ={0,1,0,-1};
    private static final int[][][] STOPS={
        {{-14,0,13},{14,0,13},{0,-4,23}},
        {{-14,5,12},{14,-4,13},{0,8,24}},
        {{-14,2,12},{14,4,17},{0,7,26}},
        {{-14,2,12},{14,2,12},{0,4,24}},
        {{-14,-6,12},{14,-6,12},{0,-7,23}},
        {{-14,0,12},{14,0,12},{0,3,24}},
        {{-14,3,12},{14,6,12},{0,9,24}}
    };
    public static Hall forCell(long seed,Landform land,int gx,int gz,Stratum s){
        long k=Noise.hash(seed+0x6b5831a42L,gx,s.ordinal(),gz);
        int shift=s==Stratum.SEA?0:(int)((k>>>8)%7)-3;
        return new Hall(s,land.centreX(gx),Y[s.ordinal()]+shift,land.centreZ(gz),(int)(k&3),k);
    }
    public static Hall at(long seed,Landform land,int x,int z,Stratum s) {
        return forCell(seed,land,land.cellX(x),land.cellZ(z),s);
    }
    public int x(int u,int v) {return centreX+DX[turn]*u-DZ[turn]*(v+28);}
    public int z(int u,int v) {return centreZ+DZ[turn]*u+DX[turn]*(v+28);}
    public int u(int x,int z) {return (x-centreX)*DX[turn]+(z-centreZ)*DZ[turn];}
    public int v(int x,int z) {return (z-centreZ)*DX[turn]-(x-centreX)*DZ[turn]-28;}
    public BlockPos point(int u,int h,int v) {return new BlockPos(x(u,v),y+h,z(u,v));}
    public BlockPos sign() {return point(0,1,2);}
    public BlockPos vault() {return point(0,1,34);}
    public BlockPos altar() {return point(0,1,41);}
    public int stopU(int i){return STOPS[layer.ordinal()][i][0];}
    public int stopH(int i){return STOPS[layer.ordinal()][i][1];}
    public int stopV(int i){return STOPS[layer.ordinal()][i][2];}
    public BlockPos node(int i){return point(stopU(i),stopH(i)+1,stopV(i));}
    public int campHeight(){return layer==Stratum.RIM?-16:layer==Stratum.SEA?-4:17;}
    public BlockPos workbench(){return point(0,campHeight()+1,-79);}
    public boolean intersectsSite(int x,int height,int z) {
        int u=u(x,z),v=v(x,z),dy=height-y;
        return (Math.abs(u)<=28&&v>=-13&&v<=56&&dy>=-23&&dy<=24)
            || (Math.abs(u)<=14&&Math.abs(v+79)<=14&&Math.abs(dy-campHeight())<16);
    }
    public int pitch(int step){
        int start=(int)((key>>>12)%3);
        return Math.floorMod(start+(key<0?-step:step),3);
    }
    public int real(){return (int)((key>>>18)%3);}
    public int balance(){return new int[]{5,7,8}[(int)((key>>>20)%3)];}
    public int target(int i){return 1+(int)((key>>>(25+3*i))%3);}
}
