package dev.deepwell.world;

import static dev.deepwell.world.Noise.hash;

/** The whistle and the generator use the same plan. No caches, IO or neighbouring chunks. */
public record Prospect(int x, int y, int z, Stratum layer, int turn) {
    public static Prospect plan(long seed, Landform land, int cx, int cz, Stratum layer) {
        var site=previous(seed,land,cx,cz,layer);
        if(site==null)return null;
        if (Hall.at(seed,land,site.x,site.z,layer).intersectsSite(site.x,site.y,site.z))return null;
        Landmark landmark=Landmark.at(seed,land,site.x,site.z,layer);
        if(landmark.overlaps(site.x,site.y,site.z))return null;
        if(layer==Stratum.CITY && FossilCity.overlaps(landmark,site.x,site.y,site.z))return null;
        return site;
    }
    /** The whistle checks pre-expansion chunks against the original coordinates too. */
    public static Prospect previous(long seed, Landform land, int cx, int cz, Stratum layer) {
        long cell = hash(seed ^ 0x315872c66aL, cx >> 1, layer.ordinal(), cz >> 1);
        if ((cx & 1) != (cell & 1) || (cz & 1) != ((cell >>> 1) & 1)) return null;
        for (int i = 0; i < 3; i++) {
            int x = cx * 16 + 5 + (int)((cell >>> (4 + 12 * i)) % 6);
            int z = cz * 16 + 5 + (int)((cell >>> (10 + 12 * i)) % 6);
            var column = land.column(x,z);
            if (column.radius < 22 || (layer != Stratum.RIM && column.radius > 85)) continue;
            int floor = layer == Stratum.SEA && column.basin() ? Landform.SEA_Y : column.perch(layer, false, 8);
            if (floor < layer.bottom() + 3 || floor > layer.top() - 8) continue;
            return new Prospect(x, floor, z, layer, (int) ((cell >>> 52) & 3));
        }
        return null;
    }

    public int px(int dx,int dz) { return x + switch(turn) { case 1 -> -dz; case 2 -> -dx; case 3 -> dz; default -> dx; }; }
    public int pz(int dx,int dz) { return z + switch(turn) { case 1 -> dx; case 2 -> -dz; case 3 -> -dx; default -> dz; }; }
    public int bedX(boolean moon) { return px(moon ? 2 : -2,1); }
    public int bedZ(boolean moon) { return pz(moon ? 2 : -2,1); }
}
