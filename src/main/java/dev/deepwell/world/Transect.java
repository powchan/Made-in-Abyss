package dev.deepwell.world;

import net.minecraft.util.math.BlockPos;
import static java.lang.Math.*;

/** Local axes for real places in the single chasm. The centre and heading
 * match the original landmarks in old saves. Only the map converts Y to metres. */
public final class Transect {
    private Transect(){}
    private static final int[] DEPTH={0,1350,2600,7000,12000,13000,15500};
    public static int depth(int y) {
        Stratum layer=Stratum.at(y);
        int n=layer.ordinal();
        if(n==6)return 15500;
        int roof=n==0?253:layer.top();
        int steps=Math.max(0,roof-y);
        return DEPTH[n]+(int)((long)steps*(DEPTH[n+1]-DEPTH[n])/(roof-layer.bottom()+1));
    }
    public static Landmark frame(long seed,Landform land,Stratum layer) {
        var site=Landmark.forCell(seed,land,0,0,layer);
        return new Landmark(layer,land.centreX(0),0,land.centreZ(0),site.dx(),site.dz(),true);
    }
    public static BlockPos destination(Landmark frame){
        return switch(frame.layer()){
            case RIM -> frame.point(0,254,-81);
            case FOREST -> frame.point(0,111,-54);
            case FAULT -> frame.point(-60,passY(-60)+1,passV(-60));
            case GOBLETS -> frame.point(0,gardenY(0,-49)+1,-49);
            case SEA -> frame.point(1,-132,-45);
            case CITY -> frame.point(57,-224,-4);
            case VORTEX -> frame.point(spiralX(0),spiralY(0)+1,spiralZ(0));
        };
    }
    /** One-block steps and a handful of level shelves; the highest landing
     * is just on the forest boundary, the lowest one opens onto layer IV. */
    public static int hoistY(int u){return 230-max(0,u-7)*20/24;}
    public static int hoistV(int u){return -57+max(0,u-9)*12/22;}
    static int seamU(boolean moon){return moon?15:11;}
    static int seamV(long seed,boolean moon){
        int jitter=(int)Math.floorMod(seed^(seed>>>21),3L)-1;
        return moon?-66+jitter:-64-jitter;
    }
    public static BlockPos starterBed(Landmark rim,long seed,boolean moon) {
        return rim.point(seamU(moon),230,seamV(seed,moon));
    }
    static int fossilU(boolean moon){return moon?-45:-42;}
    public static BlockPos fossilBed(Landmark rim,boolean moon) {
        return rim.point(fossilU(moon),244,-49);
    }
    public static int passY(int u){return 94-(u+60)*99/120;}
    public static int passV(int u){
        return -74+(int)round(5.5*sin(u*.105)+2.0*sin(u*.18));
    }
    public static int gardenY(int u,int v){
        return -47+(int)floor(2.3*cos(u*.129)+1.3*sin(v*.26)+.8*sin(u*.26+v*.15));
    }
    public static final int LAST_STEP=182;
    private static double angle(int s){return .12+(PI-.24)*s/LAST_STEP;}
    private static double radius(int s){return 73-.118*s+3.2*sin(.082*s);}
    public static int spiralX(int s){return (int)round(-cos(angle(s))*radius(s));}
    public static int spiralZ(int s){return (int)round(-sin(angle(s))*radius(s));}
    public static int spiralY(int s){return -296-s*70/LAST_STEP;}

    // Keep dig beds out of these volumes, even when a corner reaches a different chunk.
    static boolean occupies(Landmark frame,Prospect p) {
        // A pair can straddle the boundary even with its centre outside.
        // Reserve both actual patch coordinates through all four rotations.
        return occupied(frame,p.x(),p.z(),p.y())||
                occupied(frame,p.bedX(false),p.bedZ(false),p.y())||
                occupied(frame,p.bedX(true),p.bedZ(true),p.y());
    }
    private static boolean occupied(Landmark frame,int x,int z,int y) {
        int u=frame.u(x,z),v=frame.v(x,z);
        return switch(frame.layer()){
            case RIM -> (abs(u)<96 && v<=Orth.LOOKOUT_END && v>=-151) ||
                    (u>=20&&u<=42&&v<=-33&&v>Orth.LOOKOUT_END&&y>=199&&y<=224);
            case FOREST -> (abs(u)<=94 && v< -9 && v>=-106) || y<107;
            case FAULT -> abs(u)<=78 && v<=-8 && v>=-99;
            case GOBLETS -> (abs(u)<=46 && v<=-15 && v>=-94) || y>-19;
            case SEA -> (abs(u)<48 && v<=-14 && v>=-95) || u>35&&u<95&&abs(v)<28;
            case CITY -> abs(u)>25 && abs(u)<99 && abs(v)<=39 || CrownWalk.reserved(u,v,y)
                    || ClockMeadow.reserved(u,v,y);
            case VORTEX -> abs(u)<96 && v<11 && v> -101;
        };
    }
}
