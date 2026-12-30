package dev.deepwell.world;

import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.CavePlant;
import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import static java.lang.Math.*;
import static net.minecraft.block.Blocks.*;

/**
 * The map in chapter 61 has two separate clock towers between the village
 * and the meadow. Their architecture and the bends of this walk are our
 * interpretation. Nothing here ticks. Coordinates are in the VI frame.
 */
public final class ClockMeadow {
    private ClockMeadow(){}

    /** Downhill from the left fork outside the throat. Heights are floors. */
    public static int ridge(int u,int villageY){
        int i=-u;
        if(i<=5)return villageY;
        if(i<=26)return villageY-(villageY+253)*(i-5)/21;
        if(i<=43)return -253-10*(i-26)/17;
        return -263-3*(min(50,i)-43)/7;
    }
    public static int turn(int v){return -266-(min(30,v)-16)*6/14;}
    public static int camp(int v){return -272-(31-clampV(v))*5/17;}
    private static int clampV(int v){return min(31,max(14,v));}

    // All three cases give directions only, in the local VI frame.
    public static BlockPos fork(Landmark f,int villageY){return f.point(-5,villageY+1,14);}
    public static BlockPos first(Landmark f){return f.point(-26,-252,14);}
    public static BlockPos second(Landmark f){return f.point(-43,-262,18);}

    static boolean reserved(int u,int v,int y){
        return u>=-89&&u<=-3&&v>=0&&v<=60&&y<=-218;
    }

    // A random ruin can extend up to nine blocks outside its generating
    // column. Decide once per building from its world-space centre so the
    // same footprint is honoured on both sides of a chunk boundary.
    static boolean cutsRuins(int u,int y,int v,int reach) {
        if(y> -203 || y< -306)return false;
        if(u+reach>=-55&&u-reach<=-3&&v+reach>=0&&v-reach<=35)return true;
        int x=max(0,abs(u+63)-reach);
        int z=max(0,abs(v-37)-reach);
        if(.7569*x*x+z*z<=21.5*21.5)return true;
        // The old camp grotto joins the downhill walk on the same side.
        z=max(0,abs(v)-reach);
        return y<=-242&&x*x+z*z<=29*29;
    }

    static void build(SiteBuilder b,int villageY,long seed) {
        if(!b.intersects(-89,0,-3,60))return;
        if(b.intersects(-86,18,-39,59))field(b,seed);
        ridge(b,villageY,seed);
        tower(b,-26,-253,8,1,seed);
        tower(b,-43,-263,25,-1,seed+371);
        lane(b,villageY);
        // Actual exposed camp luggage, not a protected structure or a
        // quest marker. Like the baggage at the spring, it can be removed.
        caseAt(b,-5,villageY,14);
        caseAt(b,-26,-253,14);
        caseAt(b,-43,-263,18);
    }
    private static void caseAt(SiteBuilder b,int x,int y,int z){
        b.set(x,y,z,CHISELED_RED_SANDSTONE);
        b.set(x,y+1,z,Catalog.CASE);
        b.set(x,y+2,z,AIR);
    }

    private static void ridge(SiteBuilder b,int villageY,long seed) {
        if(!b.intersects(-55,0,-3,35))return;
        for(int x=max(-55,b.left);x<=min(-3,b.right);x++)
            for(int z=max(0,b.front);z<=min(35,b.back);z++){
                int d=abs(z-16);
                if(x> -17 && d>2 || x>=-36 && z>18)continue;
                int h=ridge(x,villageY);
                double wave=Noise.n(seed+88,x*.19,z*.17);
                double a=hypot((x+26)*.82,z-8);
                double c=hypot((x+43)*.87,z-25);
                double r=min(a,c);
                // A broken opening on each side of the col, not a
                // through-shaft. Leave the much higher arrival path alone.
                if(d<3 || d<=5+wave*2 || r<10+wave*1.7) {
                    int roof=x> -13?h+6:min(-222,h+(int)floor(25+wave*3));
                    int lo=r<7?(a<c?-253:-263):h;
                    b.fill(x,lo+1,z,x,max(roof,lo+5),z,AIR);
                }
                if(x<=-50&&z>20||d>3+wave*1.8&&r>6.4+wave&&d>2)continue;
                int floor=d<=2?h:r<6.2?(a<c?-253:-263):h-(int)floor(1.6+wave*2.1);
                b.fill(x,floor-5,z,x,floor-1,z,RED_SANDSTONE);
                long p=Noise.hash(seed+323,x,6,z);
                b.set(x,floor,z,(p&7)==0?CALCITE:(p&3)==1?SMOOTH_SANDSTONE:CUT_RED_SANDSTONE);
                if(d>=4&&r>6&&(p&15)==0)b.set(x,floor+1,z,ORANGE_TERRACOTTA);
            }
    }

    /** A ring of low vegetation, dry ledges at its edge, and two natural
     * clusters of mimics. The old stone curb is kept completely clear. */
    private static void field(SiteBuilder b,long seed){
        for(int x=max(-86,b.left);x<=min(-39,b.right);x++)
            for(int z=max(18,b.front);z<=min(59,b.back);z++){
                double wave=Noise.n(seed+2031,x*.163,z*.157);
                double d=hypot((x+63)*.87,z-37)+wave*2.1;
                if(d>19.4)continue;
                double rough=sin(x*.32+z*.19)*.9+.6*cos(z*.35)+wave;
                int y=-272+(int)floor(rough+max(0,d-14)*.64);
                if(x>=-69&&x<=-50&&z>=28&&z<=40)y=-272;
                int rim=(int)floor(d*.28);
                b.fill(x,y-8+rim,z,x,y-2,z,RED_SANDSTONE);
                b.set(x,y-1,z,ROOTED_DIRT);
                b.set(x,y,z,d>18.1?TERRACOTTA:MOSS_BLOCK);
                int roof=y+max(6,28-(int)floor(.059*d*d+2*wave));
                b.fill(x,y+1,z,x,roof,z,AIR);
                b.trimSurface(x,roof+1,z);
                long h=Noise.hash(seed+110,x,6,z);
                if(d>17.8){
                    if((h&31)==1)b.fill(x,y+1,z,x,y+2+(int)(h>>>7&3),z,CUT_SANDSTONE);
                    continue;
                }
                if((h&63)==1){b.set(x,y,z,PEARLESCENT_FROGLIGHT);continue;}
                if(z<34&&x>=-67&&x<=-51)continue;
                boolean trap=hypot(x+57,z-39)<4 || hypot(x+73,z-35)<3.7;
                if(trap&&(h&3)==2)b.set(x,y+1,z,Catalog.FALSE_BLOOM);
                else if((h&7)==0)b.set(x,y+1,z,FERN);
                else if((h&7)>1)b.set(x,y+1,z,Catalog.FLOWER.getDefaultState().with(CavePlant.RIPE,(h&31)!=7));
            }
        colonnade(b,seed);
        // A fruiting plant within reach from the path, a mimic among the
        // blossoms farther in. Both have room for the animation and swarm.
        for(int v:new int[]{33,37}){
            b.set(-58,-272,v,MOSS_BLOCK);
            b.set(-58,-271,v,v==33?Catalog.FLOWER.getDefaultState().with(CavePlant.RIPE,true)
                    :Catalog.FALSE_BLOOM.getDefaultState());
        }
    }

    /** Keep the old street visible behind the flowers. Build the remains
     * from the new hillside upwards so the cut never leaves a hanging roof. */
    private static void colonnade(SiteBuilder b,long seed){
        if(!b.intersects(-78,43,-51,49))return;
        for(int i=0;i<5;i++) {
            int x=-76+i*6,z=45+abs(i-2);
            long n=Noise.hash(seed,x,61,z);
            int top=(i==1||i==2)?-261:-269+(int)(n&3);
            b.fill(x,-276,z,x,top,z,CUT_SANDSTONE);
            b.fill(x-1,-276,z,x+1,-271,z,CUT_RED_SANDSTONE);
            b.fill(x,-276,z-1,x,-270,z-1,SMOOTH_SANDSTONE);
            b.set(x,top-1,z,ORANGE_TERRACOTTA);
            b.set(x,top,z,CHISELED_SANDSTONE);
            if(i==1||i==2){
                b.set(x,-265,z,WAXED_WEATHERED_CUT_COPPER);
                b.set(x,-262,z,OCHRE_FROGLIGHT);
            }
        }
        b.fill(-70,-261,45,-70,-261,46,CHISELED_SANDSTONE);
        b.fill(-69,-261,45,-65,-261,45,CUT_RED_SANDSTONE);
        b.fill(-69,-262,45,-69,-262,46,SMOOTH_SANDSTONE);
        b.set(-65,-262,45,SMOOTH_SANDSTONE);
        b.fill(-69,-260,45,-66,-260,45,WAXED_WEATHERED_CUT_COPPER);
    }

    private static void lane(SiteBuilder b,int villageY){
        // Cross the first face, turn around the second, then follow the
        // edge of the flowers to the tent guy lines. No jump on descent.
        for(int x=max(-51,b.left);x<=min(-3,b.right);x++){
            int y=ridge(x,villageY);
            for(int i=-1;i<=1;i++)step(b,x,y,16+i,i,x);
        }
        for(int z=max(16,b.front);z<=min(31,b.back);z++)
            for(int i=-1;i<=1;i++)step(b,-51+i,turn(z),z,i,z);
        for(int x=max(-66,b.left);x<=min(-51,b.right);x++)
            for(int i=-1;i<=1;i++)step(b,x,-272,31+i,i,x);
        for(int z=max(12,b.front);z<=min(31,b.back);z++)
            for(int i=-1;i<=1;i++)step(b,-66+i,camp(z),z,i,z);
    }
    private static void step(SiteBuilder b,int x,int y,int z,int edge,int n){
        if(!b.intersects(x,z,x,z))return;
        b.fill(x,y-3,z,x,y-1,z,RED_SANDSTONE);
        b.set(x,y,z,edge==0?(n%7==0?SHROOMLIGHT:WAXED_EXPOSED_CUT_COPPER)
                :n%4==0?CUT_SANDSTONE:SMOOTH_SANDSTONE);
        b.fill(x,y+1,z,x,y+5,z,AIR);
    }

    private static void tower(SiteBuilder b,int x,int y,int z,int side,long seed){
        if(!b.intersects(x-6,z-6,x+6,z+6))return;
        boolean last=side<0;
        int dial=last?17:13;
        Block stone=last?CUT_RED_SANDSTONE:CUT_SANDSTONE;
        Block metal=last?WAXED_OXIDIZED_CUT_COPPER:WAXED_WEATHERED_CUT_COPPER;
        // The first drum is short and intact. The next is hollow, lopsided
        // and broken off just above its face. Light leaks out of the ribs.
        for(int i=max(-6,b.left-x);i<=min(6,b.right-x);i++)
            for(int j=max(-6,b.front-z);j<=min(6,b.back-z);j++){
                int d=max(abs(i),abs(j)),rim=abs(i)+abs(j);
                if(d>5||rim>8)continue;
                long p=Noise.hash(seed,x+i,13,z+j);
                b.fill(x+i,y-5,z+j,x+i,y,z+j,d>=4?stone:POLISHED_ANDESITE);
                b.fill(x+i,y+1,z+j,x+i,y+29,z+j,AIR);
                // Rounded buttresses fade into the older remains.
                if(d==5&&rim>6){
                    int h=2+(int)(p&3);
                    b.fill(x+i,y+1,z+j,x+i,y+h,z+j,stone);
                    b.set(x+i,y+h+1,z+j,metal);
                }
                if(d>=4&&rim<=7){
                    for(int k:new int[]{dial-5,dial+5}){
                        if(!last||k<dial||i+j<3)b.set(x+i,y+k,z+j,k>dial?metal:CHISELED_RED_SANDSTONE);
                    }
                }
                if(d>4)continue;
                if(d==4&&rim==8) {
                    if(last&&i<0&&j>0)continue;
                    b.fill(x+i,y+1,z+j,x+i,y+dial+4,z+j,stone);
                    b.set(x+i,y+dial+5,z+j,OCHRE_FROGLIGHT);
                    continue;
                }
                if(d==4)for(int h=1;h<dial+5;h++){
                    if(h<5&&abs(i)<=1&&j==side*4)continue;
                    if(h>=4&&h<dial-5&&rim==6&&h%4!=0)continue;
                    Block material=rim==7?CALCITE:h%5==0?metal:h==dial-1?CHISELED_SANDSTONE:stone;
                    b.set(x+i,y+h,z+j,material);
                }
                if(d<4)b.set(x+i,y+dial-5,z+j,i==0&&j==0?SHROOMLIGHT:stone);
                if(!last){
                    int peak=10-d;
                    b.fill(x+i,y+dial+5,z+j,x+i,y+dial+peak,z+j,metal);
                    if(d==0){
                        b.set(x,y+dial+peak+1,z,OCHRE_FROGLIGHT);
                        b.set(x,y+dial+peak+2,z,LIGHTNING_ROD);
                    }
                }else if(i+j<=1){
                    int spike=d==3?(int)(p&3):0;
                    b.fill(x+i,y+dial+5,z+j,x+i,y+dial+5+spike,z+j,stone);
                    if(spike>0)b.set(x+i,y+dial+5+spike,z+j,metal);
                }
            }
        b.set(x,y+1,z,SHROOMLIGHT);
        b.line(x,y+2,z,x,y+dial-6,z,0,CHAIN.getDefaultState());
        for(int i=-4;i<=4;i++)for(int h=-4;h<=4;h++){
            // Two recessed mineral clock faces at right angles. Clock hands
            // are static masonry, not a claim about in-world time.
            int dist=i*i+h*h;
            if(dist>20)continue;
            boolean hour=last?i<0&&i==-h:i>0&&h==0;
            boolean minute=last?i==0&&h<0:i==0&&h>0;
            Block piece=dist>=16?metal:dist==0?OCHRE_FROGLIGHT:hour||minute?POLISHED_BLACKSTONE:
                    dist>=9&&(i==0||h==0||abs(i)==abs(h))?CHISELED_RED_SANDSTONE:
                    (dist==5||dist==8)?PEARLESCENT_FROGLIGHT:CALCITE;
            b.set(x+4,y+dial+h,z+i,piece);
            b.set(x+i,y+dial+h,z+side*4,piece);
        }
    }
}
