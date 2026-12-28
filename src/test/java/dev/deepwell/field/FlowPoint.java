package dev.deepwell.field;

import static dev.deepwell.field.HistoricalField.*;

/**
 * A single reading has five disjoint source disks because REACH > 2*RADIUS.
 * Accumulate both the capacity at a source and its share pointing at the
 * receiver in one pass. Imports are never fed back into another source.
 */
final class FlowPoint {
    private static final Bearing[] DIRECTIONS = Bearing.values();
    private final int x, y, z;
    private double local;
    private final double[] capacity = new double[8];

    FlowPoint(int x, int y, int z) {
        this.x=x; this.y=y; this.z=z;
    }

    void accept(Relay r) {
        int dx=r.x()-x, dz=r.z()-z;
        if (Math.abs(dx)>SEARCH || Math.abs(dz)>SEARCH ||
                Math.abs(r.y()-y)>(r.tall()?TALL_HALF_HEIGHT:HALF_HEIGHT)) return;
        Bearing b;
        if (dx >= REACH-RADIUS) b=Bearing.WEST;
        else if (dx <= RADIUS-REACH) b=Bearing.EAST;
        else if (dz >= REACH-RADIUS) b=Bearing.NORTH;
        else if (dz <= RADIUS-REACH) b=Bearing.SOUTH;
        else {
            if (dx*dx+dz*dz <= RADIUS*RADIUS) local+=r.capacity();
            return;
        }
        dx+=b.dx;
        dz+=b.dz;
        if (dx*dx+dz*dz > RADIUS*RADIUS) return;
        int i=b.ordinal()*2;
        capacity[i]+=r.capacity();
        if (r.bearing()==b) capacity[i+1]+=r.capacity();
    }

    Reading read(HistoricalField field) {
        double base=field.natural(x,y,z), imported=0;
        for (Bearing b:DIRECTIONS) {
            int i=b.ordinal()*2;
            double share=capacity[i+1];
            if (share==0) continue;
            double total=capacity[i];
            imported+=Math.min(field.natural(x-b.dx,y,z-b.dz),total)*(share/total);
        }
        return new Reading(base, Math.min(base,local), imported);
    }
}
