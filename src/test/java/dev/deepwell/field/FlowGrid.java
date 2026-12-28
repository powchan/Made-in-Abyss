package dev.deepwell.field;

import java.util.List;
import static dev.deepwell.field.HistoricalField.*;

/**
 * A single scan plane including all four possible upstream source planes
 * translated horizontally. No data survives a scan. Every relay contributes
 * only to the small disk it covers, preserving the original accumulation order.
 */
final class FlowGrid {
    private static final Bearing[] DIRECTIONS = Bearing.values();
    private static final int STRIDE = 1 + DIRECTIONS.length;
    // A scan always uses a 25×25 working plane. Precompute the disk for
    // all four possible parities, retaining the clipped path at the edges.
    private static final int SCAN_SIDE = 2*(Survey.RANGE+REACH)/Survey.STEP+1;
    private static final int[][] DISK = disk();
    private static int[][] disk() {
        int[][] disk=new int[4][];
        for(int k=0;k<4;k++) {
            var offsets=new int[(2*RADIUS+1)*(2*RADIUS+1)];
            int n=0;
            for(int row=-RADIUS;row<=RADIUS;row++) for(int col=-RADIUS;col<=RADIUS;col++) {
                int dx=2*col-(k&1), dz=2*row-(k>>1);
                if(dx*dx+dz*dz<=RADIUS*RADIUS) offsets[n++]=(row*SCAN_SIDE+col)*STRIDE;
            }
            disk[k]=java.util.Arrays.copyOf(offsets,n);
        }
        return disk;
    }

    private final HistoricalField field;
    private final int x0, y, z0, radius, spacing, side;
    private final double[] sums;

    FlowGrid(HistoricalField field,int cx,int y,int cz,int radius,int spacing,List<Relay> relays) {
        this(field,cx,y,cz,radius,spacing);
        for (Relay r:relays) add(r);
    }

    FlowGrid(HistoricalField field,int cx,int y,int cz,int radius,int spacing) {
        if (spacing<=0 || radius<0 || REACH%spacing!=0 || radius%spacing!=0)
            throw new IllegalArgumentException("Incompatible grid spacing");
        this.field=field;
        this.radius=radius;
        this.y=y;
        this.spacing=spacing;
        int halo=radius+REACH;
        this.x0=cx-halo;
        this.z0=cz-halo;
        side=2*halo/spacing+1;
        sums=new double[side*side*STRIDE];
    }

    void add(Relay r) {
        int halo=radius+REACH;
        if (Math.abs(r.y()-y)>(r.tall()?TALL_HALF_HEIGHT:HALF_HEIGHT)) return;
        int rx=r.x()-x0, rz=r.z()-z0;
        if (rx < -RADIUS || rz < -RADIUS || rx > 2*halo+RADIUS || rz > 2*halo+RADIUS) return;
        int bucket=1+r.bearing().ordinal();
        double capacity=r.capacity();
        if (spacing==2 && side==SCAN_SIDE && rx>=RADIUS && rz>=RADIUS
                && rx<=2*halo-RADIUS && rz<=2*halo-RADIUS) {
            int base=((rz>>1)*SCAN_SIDE+(rx>>1))*STRIDE;
            for (int offset:DISK[(rx&1)|((rz&1)<<1)]) {
                int i=base+offset;
                sums[i]+=capacity;
                sums[i+bucket]+=capacity;
            }
            return;
        }
        int left=Math.max(0,(rx-RADIUS+spacing-1)/spacing), right=Math.min(side-1,(rx+RADIUS)/spacing);
        int top=Math.max(0,(rz-RADIUS+spacing-1)/spacing), bottom=Math.min(side-1,(rz+RADIUS)/spacing);
        for(int row=top;row<=bottom;row++) {
            int dz=row*spacing-rz;
            int widthSquared=RADIUS*RADIUS-dz*dz;
            for(int col=left;col<=right;col++) {
                int dx=col*spacing-rx;
                if(dx*dx>widthSquared)continue;
                int i=(row*side+col)*STRIDE;
                sums[i]+=capacity;
                sums[i+bucket]+=capacity;
            }
        }
    }

    boolean contains(int x,int py,int z) {
        int dx=x-x0-REACH, dz=z-z0-REACH;
        return py==y && dx>=0 && dx<=2*radius && dz>=0 && dz<=2*radius
                && dx%spacing==0 && dz%spacing==0;
    }

    Reading read(int x,int z) {
        int i=(((z-z0)/spacing)*side+(x-x0)/spacing)*STRIDE;
        double raw=field.natural(x,y,z), received=0;
        for(Bearing b:DIRECTIONS) {
            int source=i-(b.dz*side+b.dx)/spacing*STRIDE;
            double share=sums[source+1+b.ordinal()];
            if(share==0)continue;
            double total=sums[source];
            received+=Math.min(field.natural(x-b.dx,y,z-b.dz),total)*(share/total);
        }
        return new Reading(raw,Math.min(raw,sums[i]),received);
    }
}
