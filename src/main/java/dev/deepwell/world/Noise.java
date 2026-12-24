package dev.deepwell.world;

/** Allocation-free lattice noise. Shared by generation threads without mutable random state. */
public final class Noise {
    private Noise() {}

    public static long mix(long bits) {
        bits = (bits ^ (bits >>> 30)) * 0xbf58476d1ce4e5b9L;
        bits = (bits ^ (bits >>> 27)) * 0x94d049bb133111ebL;
        return bits ^ (bits >>> 31);
    }

    public static long hash(long seed, int x, int y, int z) {
        return mix(seed + x * 0x9e3779b97f4a7c15L + z * 0xd1b54a32d192ed03L + y * 0x632be59bd9b4e019L);
    }

    public static double unit(long bits) { return (bits >>> 11) * 0x1.0p-53; }
    private static double smooth(double t) { return t * t * (3 - 2 * t); }
    public static double lerp(double a, double b, double t) { return a + t * (b - a); }

    /** Smooth 2D noise in [-1,1], including at negative coordinates. */
    public static double n(long seed, double x, double z) {
        int i = (int) Math.floor(x);
        int k = (int) Math.floor(z);
        double u = smooth(x - i);
        double v = smooth(z - k);
        double a = lerp(unit(hash(seed, i, 0, k)), unit(hash(seed, i + 1, 0, k)), u);
        double b = lerp(unit(hash(seed, i, 0, k + 1)), unit(hash(seed, i + 1, 0, k + 1)), u);
        return lerp(a, b, v) * 2 - 1;
    }
}
