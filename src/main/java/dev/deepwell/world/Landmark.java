package dev.deepwell.world;

import net.minecraft.util.math.BlockPos;

/**
 * One primary site per layer. Its axis is perpendicular to the hall
 * and the satellite workshop. Their respective outer edges are 22 and 14 blocks
 * from the old axis. Even a 63-wide village ends inside its own 176-wide cell.
 */
public record Landmark(Stratum layer, int cx, int y, int cz, int dx, int dz, boolean present) {
    private static final int[] Y = {224,131,51,-53,-153,-241,-333};
    public static Landmark forCell(long seed, Landform land, int i, int j, Stratum layer) {
        var old=historical(seed,land,i,j,layer);
        if(i==0 && j==0)return old;
        return new Landmark(layer,old.cx,old.y,old.cz,old.dx,old.dz,false);
    }
    /** Read the original transform when interacting with blocks already present in a save. */
    public static Landmark historical(long seed,Landform land,int i,int j,Stratum layer) {
        int sx=i>>1, sz=j>>1;
        long pick=Noise.hash(seed ^ 0xd8d8b4a7542L,sx,layer.ordinal(),sz);
        int which=(sx==0 && sz==0)?0:(int)(pick&3);
        boolean active=(i&1)==(which&1) && (j&1)==(which>>1);
        Hall hall=Hall.forCell(seed,land,i,j,layer);
        int side=hall.key()<0?-1:1;
        int vx=hall.x(side,0)-hall.x(0,0), vz=hall.z(side,0)-hall.z(0,0);
        int shift=layer==Stratum.SEA?0:(int)((pick>>>9)%9)-4;
        return new Landmark(layer,land.centreX(i)+55*vx,Y[layer.ordinal()]+shift,land.centreZ(j)+55*vz,vx,vz,active);
    }

    public static Landmark at(long seed,Landform land,int x,int z,Stratum layer) {
        return historical(seed,land,land.cellX(x),land.cellZ(z),layer);
    }

    public int x(int u,int v) { return cx+u*dz+v*dx; }
    public int z(int u,int v) { return cz-u*dx+v*dz; }
    public int u(int x,int z) { return (x-cx)*dz-(z-cz)*dx; }
    public int v(int x,int z) { return (x-cx)*dx+(z-cz)*dz; }
    public BlockPos point(int u,int h,int v) { return new BlockPos(x(u,v),y+h,z(u,v)); }
    public BlockPos marker() { return point(0,1,3); }
    public BlockPos threshold() { return point(0,1,-31); }
    public boolean overlaps(int x,int height,int z) {
        if(!present || height<y-24 || height>y+30)return false;
        int a=Math.abs(u(x,z)),b=v(x,z);
        return (a<=37 && Math.abs(b)<=37) || (a<=10 && b>=-50 && b<=-30);
    }
}
