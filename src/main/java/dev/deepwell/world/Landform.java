package dev.deepwell.world;

import static dev.deepwell.world.Noise.*;
import static dev.deepwell.world.Stratum.*;

/**
 * An endless karst massif with winding sinkholes. All neighbouring chunks
 * evaluate the same world-space functions, including the sloping footpath.
 */
public final class Landform {
    public static final int PITCH = 176;
    public static final int SEA_Y = -163;
    private static final int TURN = 114;
    private static final int PAD = 32;
    private static final double[] PROFILE = profile();

    // Cross-section of the open shaft: pairs of height and radius. No layer caps.
    private static double[] profile() {
        int[] controls = {
            -425, 5, -378, 9, -360, 55, -345, 67, -339, 33, -324, 65, -302, 44,
            -296, 69, -286, 40, -274, 61, -268, 24, -247, 64, -231, 50, -225, 32,
            -215, 59, -198, 72, -180, 41, -170, 31, -153, 75, -120, 65, -111, 36,
            -100, 59, -88, 34, -72, 65, -52, 69, -45, 42, -32, 66, -20, 54,
            -14, 29, 3, 53, 18, 38, 27, 24, 33, 43, 60, 41, 68, 26, 79, 50,
            92, 40, 98, 29, 106, 57, 130, 67, 146, 41, 156, 57, 177, 66, 185, 26,
            200, 62, 211, 53, 217, 29, 229, 58, 240, 46, 247, 37, 260, 70, 330, 89
        };
        double[] result = new double[HEIGHT + PAD * 2];
        for (int i = 0, k = 0; i < result.length; i++) {
            int y = i + MIN_Y - PAD;
            while (controls[k + 2] < y) k += 2;
            double t = (y - controls[k]) / (double)(controls[k + 2] - controls[k]);
            result[i] = lerp(controls[k + 1], controls[k + 3], t * t * (3 - 2 * t));
        }
        return result;
    }

    private final long seed;
    private final int shiftX, shiftZ;

    public Landform(long seed) {
        this.seed = seed;
        this.shiftX = (int)(unit(mix(seed + 5)) * 40) - 20;
        this.shiftZ = (int)(unit(mix(seed - 5)) * 40) - 20;
    }

    public Column column(int x, int z) { return new Column(x, z); }
    // Unwarped lattice for larger structures. The warp stays in the terrain itself.
    public int cellX(int x) { return Math.floorDiv(x+shiftX+PITCH/2,PITCH); }
    public int cellZ(int z) { return Math.floorDiv(z+shiftZ+PITCH/2,PITCH); }
    public int centreX(int cell) { return cell*PITCH-shiftX; }
    public int centreZ(int cell) { return cell*PITCH-shiftZ; }

    public record Axis(int x, int z) {
        public float yawFrom(int px,int pz) {
            return (float)Math.toDegrees(Math.atan2((double)px-x,(double)z-pz));
        }
    }

    /** Follow the smooth coordinate warp to the local shaft, without loading any chunks. */
    public Axis axis(int x, int z) {
        double px = x, pz = z;
        for (int step=0; step<8; step++) {
            double dx = wrap(px + shiftX + 16 * n(seed + 8, px / 79.0, pz / 79.0));
            double dz = wrap(pz + shiftZ + 16 * n(seed - 6, px / 79.0, pz / 79.0));
            px -= dx;
            pz -= dz;
        }
        return new Axis((int)Math.round(px),(int)Math.round(pz));
    }

    private static double wrap(double pos) {
        return pos - PITCH * Math.floor(pos / PITCH + 0.5);
    }

    public final class Column {
        public final int x, z, surface, floor;
        public final double radius, detail, ridge, whorl;
        private final double wall, trail, gallery, pool;
        private final int skew, walk, seam, bridge, tooth;
        private final boolean causeway;

        private Column(int x, int z) {
            this.x = x;
            this.z = z;
            double wx = wrap(x + shiftX + 16 * n(seed + 8, x / 79.0, z / 79.0));
            double wz = wrap(z + shiftZ + 16 * n(seed - 6, x / 79.0, z / 79.0));
            radius = Math.sqrt(wx * wx + wz * wz);
            double angle = Math.atan2(wz, wx);
            double continental = n(seed + 3, x / 37.0, z / 37.0);
            ridge = n(seed + 11, x / 15.0, z / 15.0);
            detail = n(seed + 9, x / 5.0, z / 5.0);
            wall = radius + 11 * continental + 5 * ridge + 2.2 * detail;
            surface = (int)Math.floor(247 + 9 * continental + 4 * ridge + 2 * detail);
            whorl = Math.cos(3 * angle + .27 * radius + .42 * ridge);
            double central = Math.min(1, radius / 9);
            floor = (int)Math.floor(-378 + Math.min(17, .29 * radius)
                    + central * (3.5 * (1 + whorl) + 2 * ridge + detail));
            skew = (int)Math.round(7 * n(seed + 18, x / 28.0, z / 28.0) + 3.1 * ridge + 1.5 * detail);
            walk = (int)Math.floor(210 + angle * TURN / (2 * Math.PI) + 2.5 * continental);
            trail = radius - (34 + 4.8 * Math.cos(3 * angle) + 2.6 * ridge);
            gallery = n(seed + 13, x / 24.0, z / 24.0);
            seam = (int)Math.floor(15 * gallery + 7 * ridge);
            // A shelf of ice seals the lake, except for occasional open water.
            pool = radius + 6 * ridge + 1.5 * detail;
            causeway = Math.abs(wx + 4 * ridge + 6 * continental) < 2.5 && Math.abs(wz) < 59;
            bridge = 56 + (int)(ridge * 3 + continental * 3);
            tooth = (int)Math.round(9 * n(seed + 41, x / 4.5, z / 4.5));
        }

        public boolean basin() { return pool > 28 && pool < 65; }
        public boolean wet(int y) {
            return basin() && y <= SEA_Y && y > SEA_Y - 8 && !rock(y);
        }

        /** The main mass, including isolated ribs, galleries and a descending ledge. */
        public boolean rock(int y) {
            if (y > surface) return false;
            if (y <= floor) return true;
            if (y < -342 && radius < 36) return false;
            if (y >= SEA_Y - 9 && y <= SEA_Y) {
                if (pool >= 24 && pool <= 69) {
                    if (!basin()) return true;
                    return y <= SEA_Y - 5 + (int)(ridge * 2 + detail);
                }
            }
            if (causeway && y <= bridge && y >= bridge - 3) return true;
            if (radius < 12) return false;

            // A continuous spiral in the shallows. Faults shear sections away below.
            if (trail > -1 && trail < 46 && (y >= 93 || gallery < 0.34)) {
                int diff = Math.floorMod(walk - y, TURN);
                if (diff <= 2 + (int)(trail * 0.54)) return true;
                if (diff >= TURN - 5 && trail < 6.5) return false;
            }
            // Branching tunnels link neighbouring wells through the outer mass.
            if (radius > 58 && Math.abs(gallery) < 0.32) {
                int local = Math.floorMod(y + seam + 8, 51);
                if (local < 4 + 14 * (0.32 - Math.abs(gallery))) return false;
            }
            int i = y + skew - MIN_Y + PAD;
            double boundary = PROFILE[i];
            if (y >= 0 && y < 94) boundary += tooth;
            if (y < -288) boundary -= Math.abs(tooth) * 1.4;
            return wall >= boundary;
        }

        public int topSurface() {
            for (int y = surface; y > floor; y--) if (rock(y)) return y;
            return floor;
        }

        /** Finds a ledge with a minimum headroom. Also works upside down. */
        public int perch(Stratum band, boolean hanging, int clearance) {
            int dir = hanging ? 1 : -1;
            int start = hanging ? band.bottom() : band.top();
            int space = 0;
            for (int i = 0, y = start; i < SPAN; i++, y += dir) {
                if (!rock(y) && !wet(y)) {
                    space++;
                } else {
                    if (space >= clearance && rock(y)) return y;
                    space = 0;
                }
            }
            return Integer.MIN_VALUE;
        }
    }
}
