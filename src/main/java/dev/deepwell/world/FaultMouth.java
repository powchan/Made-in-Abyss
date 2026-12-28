package dev.deepwell.world;

import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.CavePlant;
import net.minecraft.block.Block;
import static java.lang.Math.*;
import static net.minecraft.block.Blocks.*;

/** Side passages from the root trail to the cliff. Leave a two-wide
 * scramble down the spine of each outcrop, with blind pockets to hide in.
 * Vertical fluting above, a fruiting root in the middle and a pale lower lip. */
final class FaultMouth {
    private FaultMouth(){}
    static void cut(SiteBuilder b,long seed,int axis){
        int start=Transect.passV(axis), height=Transect.passY(axis);
        if(!b.intersects(axis-12,start+2,axis+12,-17))return;
        boolean upper=axis<0,root=axis==7;
        Block skin=upper?BASALT:root?Catalog.ROOT:CALCITE;
        for(int v=max(b.front,start+2);v<=min(b.back,-18);v++){
            int run=v-start;
            double bow=1.52*sin(v*.252+axis)+.67*cos(v*.415);
            double open=min(1,max(0,(v+46)*.059));
            double fluctuation=Noise.n(seed+357,axis*.18,v*.15);
            double width=upper?3.83+1.05*cos(v*.35)+fluctuation:
                    root?4.52+open*2.75+1.24*sin(v*.3)+fluctuation:3.3+open*4+fluctuation;
            for(int u=max(axis-12,b.left);u<=min(b.right,axis+12);u++){
                int side=u-axis,local=Transect.passV(u);
                // Don't carve across the root passage at a nearby bend.
                if(v<local+2)continue;
                long bits=Noise.hash(seed+303,u,axis,v);
                double d=abs(side-bow);
                double noise=Noise.n(seed+38,u*.34,v*.24);
                int lip=-26+(root?3:upper?0:2)+(int)round(1.4*cos(side*.87+axis)+1.53*noise-.105*side*side);
                boolean path=abs(side)<=1;
                if(v>lip||!path&&d>width+1.94+.53*noise)continue;
                int y=run<=9?height+(int)round((Transect.passY(u)-height)*max(0,(9-run)/7.0)):height;
                int ledge=path?0:clamp((int)round((d-width*.5)*.64+.9*noise),-2,2);
                int floor=y+ledge;
                int span=3+(int)floor(2.4*cos(d*.22)+1.62*noise+1.1*sin(v*.24+axis)+open*2.4);
                int top=y+max(path?5:3,span)+(upper?2:0);
                int depth=clamp((lip-v)/3+1+(int)(bits&1),1,7);
                Block surface=upper?(noise>0?DRIPSTONE_BLOCK:(bits&3)==0?BASALT:ANDESITE):
                        root?(noise<-.2?ROOTED_DIRT:(bits&3)==0?MOSS_BLOCK:COARSE_DIRT):
                        (noise>.15?CALCITE:(bits&7)==1?SMOOTH_BASALT:TUFF);
                if(side==0&&v==-35)surface=DRIPSTONE_BLOCK;
                b.fill(u,floor-depth,v,u,floor-1,v,upper?TUFF:root?ROOTED_DIRT:DRIPSTONE_BLOCK);
                b.set(u,floor,v,surface);
                double border=d-width+.44*noise;
                if(!path&&border>0 && v< -35){
                    boolean spur=upper || border>.7 ||(bits&3)==0;
                    int roof=spur?top+2:floor+1+(int)((bits>>>2)&3);
                    b.fill(u,floor,v,u,roof,v,(bits&7)==0?ANDESITE:skin);
                    if(root && !spur)b.set(u,roof+1,v,MANGROVE_ROOTS);
                    if((bits&63)==0&&v< -40)b.set(u,roof-1,v,SHROOMLIGHT);
                    continue;
                }
                b.fill(u,floor+1,v,u,top,v,AIR);
                if(v < -42+round(3.9*noise+2*cos(u*.72))){
                    int rim=upper?2:root?1:0;
                    b.fill(u,top+1,v,u,top+2+rim,v,(bits&3)==0?DRIPSTONE_BLOCK:skin);
                    if(!path&&border> -1.3&&root&&(bits&3)==2)b.set(u,top,v,HANGING_ROOTS);
                }
                if(!path&&v>=-35&&border>-.6){
                    int spire=(int)((bits>>>8)%4)+1;
                    b.fill(u,floor+1,v,u,floor+spire,v,(bits&3)==0?DRIPSTONE_BLOCK:skin);
                    if(!root&&!upper&&(bits&7)==6)b.set(u,floor+spire,v,PEARLESCENT_FROGLIGHT);
                }
                if(!path&&v>=-40&&v<=-32&&border<-.4&&(bits&31)==1)
                    b.set(u,floor+1,v,root?MOSS_CARPET:DRIPSTONE_BLOCK);
                if(!path&&v==lip&&(side&1)==0)b.set(u,y+ledge-1,v,upper?BASALT:root?Catalog.ROOT:CALCITE);
            }
        }
        if(root) {
            // The edible cluster sits on the open side of a low refuge.
            // A bird may dive through the gap, but not through these roots.
            int h=height;
            b.line(axis-5,h-4,-43,axis-4,h+4,-40,1,Catalog.ROOT.getDefaultState());
            b.line(axis-4,h+4,-40,axis+2,h+5,-36,1,Catalog.ROOT.getDefaultState());
            b.line(axis+2,h+5,-36,axis+5,h+4,-33,1,Catalog.ROOT.getDefaultState());
            b.line(axis+5,h+4,-33,axis+5,h-2,-37,1,Catalog.ROOT.getDefaultState());
            for(int x=-2;x<=2;x++){
                int u=axis+x,z=-37+(x>0?1:0);
                b.fill(u,h+1,-39,u,h+3,-34,AIR);
                b.set(u,h+5,z,Catalog.ROOT);
                b.set(u,h+4,z,Catalog.ROOT);
                b.set(u,h+3,z,Catalog.FRUIT_VINE.getDefaultState().with(CavePlant.RIPE,true));
                if(abs(x)<=1)b.fill(u,h-2,-36,u,h,-32,DRIPSTONE_BLOCK);
            }
        }
    }
    private static int clamp(int x,int lo,int hi){return max(lo,min(hi,x));}
}
