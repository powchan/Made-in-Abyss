package dev.deepwell.field;

import dev.deepwell.world.Noise;
import dev.deepwell.world.Stratum;
import java.util.List;

/**
 * A relay diverts a sample to the same relative position in a parallel cylinder.
 * Only native field can move. Imports cannot be re-exported, even in a loop.
 */
public final class FieldModel {
    public static final int RADIUS = 4;
    public static final int REACH = 12;
    public static final int HALF_HEIGHT = 10;
    public static final int TALL_HALF_HEIGHT = 15;
    public static final double CAPACITY = 1.55;
    public static final double TALL_CAPACITY = 4.0;
    public static final int SEARCH = REACH + RADIUS;

    public enum Bearing {
        NORTH(0, -1), EAST(1, 0), SOUTH(0, 1), WEST(-1, 0);
        public final int dx, dz;
        Bearing(int x, int z) { dx = x * REACH; dz = z * REACH; }
    }

    public record Relay(int x, int y, int z, Bearing bearing, boolean tall) {
        public double capacity() { return tall ? TALL_CAPACITY : CAPACITY; }
        public boolean covers(int px, int py, int pz) {
            int dx = Math.abs(px - x), dz = Math.abs(pz - z);
            return dx <= RADIUS && dz <= RADIUS && dx * dx + dz * dz <= RADIUS * RADIUS
                    && Math.abs(py - y) <= (tall ? TALL_HALF_HEIGHT : HALF_HEIGHT);
        }
    }

    public record Reading(double natural, double exported, double imported) {
        public double strength() { return natural - exported + imported; }
        public boolean clear() { return strength() < 1.0e-6; }
    }

    private final long seed;
    private final double[] multipliers;
    public record Shelter(int x,int y,int z,int radius,int rise,int fall) {
        boolean contains(int px,int py,int pz) {
            if(py-y>rise || y-py>fall)return false;
            int a=px-x,b=pz-z;
            return Math.abs(a)<=radius && Math.abs(b)<=radius && a*a+b*b<=radius*radius;
        }
    }
    private final List<Shelter> shelters;

    public FieldModel(long seed, double[] multipliers) {
        this(seed,multipliers,List.of());
    }
    public FieldModel(long seed,double[] multipliers,List<Shelter> shelters) {
        this.shelters=List.copyOf(shelters);
        this.seed = Noise.mix(seed + 0x3f8b4dL);
        this.multipliers = multipliers.clone();
    }

    public double natural(int x, int y, int z) {
        // The membrane blocks native pressure. Deliberate imports still arrive.
        for(int i=0;i<shelters.size();i++)if(shelters.get(i).contains(x,y,z))return 0;
        Stratum band = Stratum.at(y);
        double a = Noise.n(seed, (x + y * 0.27) / 19.0, (z - y * 0.18) / 19.0);
        double b = Noise.n(seed + 19, (x - y * 0.31) / 8.0, (z + y * 0.22) / 8.0);
        double strength = switch (band) {
            case RIM -> 0.81 + 0.34 * a + 0.05 * b;
            case FOREST -> 1.08 + 0.46 * a + 0.15 * b;
            case FAULT -> 1.39 + 0.36 * a + 0.34 * Math.sin(y * 0.34 + b * 2.1);
            case GOBLETS -> 1.61 + 0.46 * a + 0.35 * Math.cos(x * 0.29 + z * 0.23 + y * 0.14 + b);
            case SEA -> 1.87 + 0.36 * a + 0.47 * Math.sin(y * 0.53 + b * 1.4);
            case CITY -> 2.31 + 0.57 * a + 0.56 * Math.cos((x - z + y) * 0.31 + b * 1.6);
            case VORTEX -> 2.79 + 0.54 * a + 0.62 * Math.sin(y * 0.61 + a * 4.0 + b * 2.2);
        };
        // Thin pressure fronts in the last layer exceed the capacity of even a
        // deep relay. Locally detour, or share the load across adjacent anchors.
        if (band == Stratum.VORTEX) strength += 2.5 * Math.max(0, strength - 3.32);
        return strength * multipliers[band.ordinal()];
    }

    public Reading sample(int x, int y, int z, List<Relay> relays) {
        double base = natural(x, y, z);
        if (relays.isEmpty()) return new Reading(base, 0, 0);
        double local = 0;
        int sources = 0;
        for (Relay r : relays) {
            if (r.covers(x, y, z)) local += r.capacity();
            Bearing b = r.bearing;
            if (r.covers(x - b.dx, y, z - b.dz)) sources |= 1 << b.ordinal();
        }
        double imported = 0;
        if (sources != 0) {
            // At most four source points, even for dense player-built arrays.
            for (Bearing b : Bearing.values()) {
                if ((sources & (1 << b.ordinal())) == 0) continue;
                int sx = x - b.dx, sz = z - b.dz;
                double total = 0, here = 0;
                for (Relay r : relays) {
                    if (r.covers(sx, y, sz)) {
                        total += r.capacity();
                        if (r.bearing == b) here += r.capacity();
                    }
                }
                imported += Math.min(natural(sx, y, sz), total) * (here / total);
            }
        }
        return new Reading(base, Math.min(base, local), imported);
    }
}
