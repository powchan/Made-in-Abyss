package dev.deepwell.world;

import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.CavePlant;
import net.minecraft.block.Block;
import static java.lang.Math.*;
import static net.minecraft.block.Blocks.*;

/** A split in a single root, behind the upper gallery. The rope leads
 * to the lateral animal tunnels. Nothing teleports the traveller down. */
public final class RootShaft {
    private RootShaft(){}
    public static final int U=-47, V=-90;
    public static final int TOP=Transect.passY(U), BOTTOM=Transect.passY(-15);
    private static final Block ROOT=Catalog.ROOT;

    static void build(SiteBuilder b,long seed){
        if(!b.intersects(-52,-96,-17,-72))return;
        // The passage pinches to one block at the lip. The step out is
        // deliberate, with a solid cap behind the rope to stop a sprint.
        for(int z=max(V+1,b.front);z<=min(-73,b.back);z++){
            int i=-z-73;
            for(int x=max(U-4,b.left);x<=min(U+4,b.right);x++){
                double a=abs(x-U-.78*sin(.55*i));
                if(z<=V+2)a=abs(x-U);
                long hash=Noise.hash(seed^0xe152L,x,TOP,z);
                int roof=TOP+max(3,(int)round(5-a*.93+cos(i*.72)));
                boolean wall=a>=2.44+.38*cos(i*.63)||z<=V+2&&a>=1.5;
                if(a>4&&z>V+2)continue;
                b.fill(x,TOP-2,z,x,TOP,z,(hash&7)==0?ROOTED_DIRT:ROOT);
                if(wall){
                    b.fill(x,TOP+1,z,x,roof+1,z,(hash&3)==0?MUDDY_MANGROVE_ROOTS:ROOT);
                    if((hash&15)==3)b.set(x,TOP+2,z,SHROOMLIGHT);
                }else{
                    b.fill(x,TOP+1,z,x,roof,z,AIR);
                    b.fill(x,roof+1,z,x,roof+2,z,(hash&3)==0?ROOTED_DIRT:ROOT);
                    if(a>1.3&&(hash&2)!=0)b.set(x,TOP+1,z,MOSS_BLOCK);
                    if(roof>=TOP+4&&(hash&3)==1)b.set(x,roof,z,HANGING_ROOTS);
                }
            }
        }
        b.fill(U-2,TOP+1,-74,U-2,TOP+4,-74,ROOT);
        b.set(U-1,TOP+1,-74,MOSS_BLOCK);
        b.set(U-1,TOP+2,-74,SHROOMLIGHT);
        b.fill(U,TOP+4,-74,U,TOP+6,-74,ROOT);
        b.set(U,TOP+3,-74,Catalog.FRUIT_VINE.getDefaultState().with(CavePlant.RIPE,true));
        b.fill(U+2,TOP+1,-82,U+2,TOP+4,-82,ROOT);
        b.set(U+2,TOP+2,-82,SHROOMLIGHT);
        b.set(U+1,TOP+1,V+2,ROOT);
        b.set(U+1,TOP+2,V+2,SHROOMLIGHT);
        // An uneven ribbed casing. Deep lateral crevices let the traveller
        // see how far the rope goes, without a jump over the edge.
        for(int y=BOTTOM-2;y<=TOP+4;y++){
            double ang=(y-BOTTOM)*.38;
            for(int i=-3;i<=3;i++)for(int j=-3;j<=3;j++){
                int x=U+i,z=V+j;
                if(y>=TOP&&j>0)continue;
                double r=hypot(i+.4*sin(ang),j+.34*cos(ang));
                if(r>3.15)continue;
                long h=Noise.hash(seed+409,x,y,z);
                boolean slit=y>BOTTOM&&y<TOP-1&&r<1.45&&!(i==0&&j<0);
                if(i==0&&j==0)continue;
                Block fill=slit?AIR:(h&3)==0?MUDDY_MANGROVE_ROOTS:ROOT;
                if(!slit&&j<0&&i==0&&(y-BOTTOM)%7==4)fill=SHROOMLIGHT;
                b.set(x,y,z,fill);
            }
        }
        b.fill(U,BOTTOM-2,V,U,BOTTOM,V,ROOT);
        b.fill(U,BOTTOM+1,V,U,TOP+3,V,Catalog.ROPE);
        b.set(U,TOP+4,V,ROOT);
        // A second, level tunnel, with side nests. The false blossom
        // chamber remains on the far side of the main gallery.
        for(int x=max(U+1,b.left);x<=min(-17,b.right);x++){
            int k=x-U;
            double bulge=max(0,1.0-abs(x+34)/5.0);
            for(int z=max(V-6,b.front);z<=min(V+4,b.back);z++){
                double centre=V+.86*sin(.44*k)-bulge*1.35;
                double a=abs(z-centre);
                double width=2.08+.36*cos(k*.76)+bulge*1.7;
                if(a>width+1.25)continue;
                if(x>=-19&&abs(z-V)>1)continue;
                long h=Noise.hash(seed+486,x,BOTTOM,z);
                boolean core=z==V||abs(z-V)==1&&x>=-20;
                boolean wall=!core&&a>width;
                int roof=BOTTOM+max(2,(int)round(4.4-a+1.04*cos(k*.51)+bulge*1.15));
                b.fill(x,BOTTOM-2,z,x,BOTTOM-1,z,TUFF);
                b.set(x,BOTTOM,z,(h&3)==0?ROOTED_DIRT:(h&2)==0?MOSS_BLOCK:ROOT);
                if(wall){
                    b.fill(x,BOTTOM,z,x,roof+2,z,(h&3)==0?MUDDY_MANGROVE_ROOTS:ROOT);
                    if((h&15)==7)b.set(x,BOTTOM+2,z,SHROOMLIGHT);
                }else{
                    b.fill(x,BOTTOM+1,z,x,roof,z,AIR);
                    b.fill(x,roof+1,z,x,roof+2,z,ROOT);
                    if(!core&&a>1.5&&(h&3)==2)b.set(x,BOTTOM+1,z,MANGROVE_ROOTS);
                    if(!core&&roof>=BOTTOM+4&&(h&3)==1)b.set(x,roof,z,HANGING_ROOTS);
                }
            }
        }
        for(int i:new int[]{-44,-36,-28,-21}){
            b.set(i,BOTTOM+3,V,SHROOMLIGHT);
            b.fill(i,BOTTOM+4,V,i,BOTTOM+7,V,ROOT);
        }
        for(int i=-36;i<=-32;i++){
            b.set(i,BOTTOM,V-2,ROOT);
            b.fill(i,BOTTOM+1,V-2,i,BOTTOM+3,V-2,AIR);
            b.fill(i,BOTTOM+4,V-2,i,BOTTOM+7,V-2,ROOT);
            if((i&1)==0)b.set(i,BOTTOM+3,V-2,Catalog.FRUIT_VINE.getDefaultState().with(CavePlant.RIPE,true));
        }
    }
}
