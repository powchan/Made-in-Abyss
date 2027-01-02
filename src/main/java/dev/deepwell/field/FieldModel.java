package dev.deepwell.field;

import dev.deepwell.world.Landform;
import dev.deepwell.world.Noise;
import dev.deepwell.world.Stratum;
import java.util.List;

/**
 * The field follows the actual warped radius of the shaft. It thins toward
 * the outer caves, then levels off. Traveling to a remote coordinate never
 * creates a second centre or an exemption from the last two crossings.
 */
public final class FieldModel {
    // The two zero channels retain the wire format of old meter packets.
    public record Reading(double natural, double exported, double imported) {
        public double strength() { return natural - exported + imported; }
        public boolean clear() { return strength() < 1.0e-6; }
    }

    private final Landform land;
    private final long seed;
    private final double[] multipliers;
    public record Shelter(int x,int y,int z,int radius,int rise,int fall,
                          dev.deepwell.world.Landmark village) {
        public Shelter(int x,int y,int z,int radius,int rise,int fall){
            this(x,y,z,radius,rise,fall,null);
        }
        boolean contains(int px,int py,int pz) {
            if(py-y>rise || y-py>fall)return false;
            if(village!=null)return dev.deepwell.world.HollowVillage.indoors(village,px,py,pz,fall>=15);
            int a=px-x,b=pz-z;
            return Math.abs(a)<=radius && Math.abs(b)<=radius && a*a+b*b<=radius*radius;
        }
    }
    private final List<Shelter> shelters;

    public FieldModel(long seed, double[] multipliers) {
        this(seed,multipliers,List.of());
    }
    public FieldModel(long seed,double[] multipliers,List<Shelter> shelters) {
        land=new Landform(seed);
        this.shelters=List.copyOf(shelters);
        this.seed = Noise.mix(seed + 0x3f8b4dL);
        this.multipliers = multipliers.clone();
    }

    public double natural(int x, int y, int z) {
        // The membrane blocks the field.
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
        // Thin pressure fronts in the last layer form pockets of severe turbulence.
        if (band == Stratum.VORTEX) strength += 2.5 * Math.max(0, strength - 3.32);
        return strength * land.exposure(x,y,z) * multipliers[band.ordinal()];
    }


    /** Predictability of a moving quarry. A creature still sees a target in
     * a thin patch but cannot lead it by the usual distance. */
    public static double anticipation(double strength) {
        return Math.max(0,Math.min(1,(strength-.5)/1.12));
    }
}
