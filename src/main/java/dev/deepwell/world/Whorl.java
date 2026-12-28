package dev.deepwell.world;

import dev.deepwell.explore.Catalog;
import static java.lang.Math.*;
import static net.minecraft.block.Blocks.*;

/**
 * One fork on the descent, not a new site grid. The exposed route crosses
 * the silent crescent. The longer, low tunnel folds back to the same path,
 * always downhill. Its curve is independent of the orientation of the well.
 */
public final class Whorl {
    private Whorl(){}
    public static final int CORE=77, FIRST=-30, LAST=5;
    public static int shelf(int u){
        // Both arms meet at broad, level landings. Distribute the descent
        // across the columns between them, including the last turn.
        if(u<=FIRST+3)return -319;
        if(u>=LAST-2)return -332;
        return -319-(u-FIRST-3)*13/(LAST-FIRST-5);
    }
    public static int curve(int u){
        double t=(double)(u-FIRST)/(LAST-FIRST);
        return -55+(int)round(16*sin(PI*t)-10*t);
    }
    // Along the join, the nearest central sample can already be one
    // step below the bypass. Keep the through path and both corners flat.
    static boolean crossing(int u,int v){
        if(u<FIRST||u>LAST)return false;
        int mid=curve(u),prev=curve(max(FIRST,u-1));
        return v>=min(mid,prev)-1&&v<=max(mid,prev)+1;
    }
    static void weave(SiteBuilder b,long seed) {
        if(!b.intersects(FIRST-4,-81,LAST+5,-35))return;
        int ox=Transect.spiralX(CORE),oz=Transect.spiralZ(CORE),y=Transect.spiralY(CORE);
        var rib=Catalog.RIB.getDefaultState();
        var root=Catalog.VEIN.getDefaultState();
        // Irregular upright vanes bend over a central patch. Their shadow
        // never closes the middle road. The openings let an observer see
        // where the exposed path goes before committing to either side.
        for(int i=0;i<11;i++) {
            int x=ox-10+i*2,h=y+6-i/2;
            int length=11+(int)(Noise.hash(seed+181,x,y,oz)&7);
            int v=oz-12+(i<4?3:i>7?2:0);
            b.line(x,h-12,v-1,x+2,h-3,v-3,1,root);
            b.line(x+2,h-3,v-3,x+2,h+6,v,1,rib);
            b.line(x+2,h+6,v,x,h+length-5,v+7,1,rib);
            b.line(x,h+length-5,v+7,x-1,h+length-4,v+11,0,root);
            if(i%3==0)b.set(x-1,h+length-5,v+11,Catalog.ORGAN);
        }
        // Use solid slabs of living tissue under the bypass, then cut
        // the throat column by column, so it can cross an existing cavity.
        for(int u=max(FIRST,b.left);u<=min(LAST,b.right);u++) {
            int mid=curve(u),h=shelf(u);
            boolean covered=u>=FIRST+6 && u<=LAST-5;
            int r=covered?2:1;
            // The offset can change by two columns between adjacent steps.
            int low=min(mid,curve(max(FIRST,u-1)))-r;
            int high=max(mid,curve(max(FIRST,u-1)))+r;
            int roof=h+4+(int)(Noise.hash(seed,u,42,mid)&1);
            if(covered){
                b.fill(u,h-4,low-1,u,roof+1,high+1,root);
                b.fill(u,roof,low,u,roof,high,rib);
                if((u&3)==1) {
                    b.set(u,h+2,low-1,Catalog.ORGAN);
                    b.set(u,h+1,high+1,Catalog.ORGAN);
                    b.set(u,h+3,high+1,rib);
                }
            }
            b.fill(u,h-3,low,u,h,high,root);
            b.fill(u,h+1,low,u,covered?roof-1:h+5,high,AIR);
            b.set(u,h,mid,rib);
            if(!covered) {
                b.set(u,h,low,rib);
                b.set(u,h,high,rib);
            }
        }
        // One pale spur marks each junction, facing the shelf.
        for(int u:new int[]{FIRST+3,LAST-3}){
            int z=curve(u)+3,h=shelf(u);
            b.line(u,h-3,z,u,h+2,z,0,rib);
            b.set(u,h+3,z,Catalog.ORGAN);
        }
    }
}
