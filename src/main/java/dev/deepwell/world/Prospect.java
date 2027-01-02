package dev.deepwell.world;

import static dev.deepwell.world.Noise.hash;

/** The whistle and the generator use the same plan. No caches, IO or neighbouring chunks. */
public record Prospect(int x, int y, int z, Stratum layer, int turn) {
    public static Prospect plan(long seed, Landform land, int cx, int cz, Stratum layer) {
        var site=previous(seed,land,cx,cz,layer);
        if(site==null)return null;
        if(Transect.occupies(Transect.frame(seed,land,layer),site))return null;
        Landmark landmark=Landmark.forCell(seed,land,0,0,layer);
        // The playable radius only covers the occupied floors. A trunk,
        // canopy or high cavern can cut a ledge well above that radius.
        // Reserve the full footprint plus room for both brushable patches.
        int u=Math.abs(landmark.u(site.x,site.z)),v=landmark.v(site.x,site.z);
        if(u<=40 && Math.abs(v)<=41 || u<=11 && v>=-50 && v< -30)return null;
        if(layer==Stratum.FOREST && SeekerTree.overlapsPerch(landmark,site))return null;
        if(layer==Stratum.CITY && FossilCity.overlaps(landmark,site.x,site.y,site.z))return null;
        return site;
    }
    /** Old and new chunks share the same three candidate pairs. Their heights
     * depend on the terrain version and are not part of this lookup. */
    public static Prospect columns(long seed,int cx,int cz,Stratum layer,int i) {
        long cell = hash(seed ^ 0x315872c66aL, cx >> 1, layer.ordinal(), cz >> 1);
        if ((cx & 1) != (cell & 1) || (cz & 1) != ((cell >>> 1) & 1))return null;
        int x = cx * 16 + 5 + (int)((cell >>> (4 + 12 * i)) % 6);
        int z = cz * 16 + 5 + (int)((cell >>> (10 + 12 * i)) % 6);
        return new Prospect(x,0,z,layer,(int)((cell>>>52)&3));
    }
    public static Prospect previous(long seed, Landform land, int cx, int cz, Stratum layer) {
        if(Math.abs(cx)>17 || Math.abs(cz)>17)return null;
        for(int i=0;i<3;i++){
            var base=columns(seed,cx,cz,layer,i);
            if(base==null)return null;
            int x=base.x,z=base.z;
            var column = land.column(x,z);
            if (column.radius < 22 || column.radius > (layer==Stratum.RIM?155:216)) continue;
            int floor = layer == Stratum.SEA && column.basin() ? Landform.SEA_Y : column.perch(layer, false, 8);
            if (floor < layer.bottom() + 3 || floor > layer.top() - 8) continue;
            return new Prospect(x, floor, z, layer, base.turn);
        }
        return null;
    }

    public int px(int dx,int dz) { return x + switch(turn) { case 1 -> -dz; case 2 -> -dx; case 3 -> dz; default -> dx; }; }
    public int pz(int dx,int dz) { return z + switch(turn) { case 1 -> dx; case 2 -> -dz; case 3 -> -dx; default -> dz; }; }
    /** Weathered profiles. Only choose these when generating a new bed. The
     * block state, never a later change of seed or terrain, decides the find. */
    public int deposit(long seed) {
        int roll=(int)hash(seed ^ 0x5e25bfe1L,x,y,z)&7;
        return roll<2 ? 0 : roll/2;
    }
    public int bedX(boolean moon) { return px(moon ? 2 : -2,1); }
    public int bedZ(boolean moon) { return pz(moon ? 2 : -2,1); }
}
