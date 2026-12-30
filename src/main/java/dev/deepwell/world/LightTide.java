package dev.deepwell.world;

import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.VibrationLamp;
import static java.lang.Math.*;
import static net.minecraft.block.Blocks.*;

/**
 * Chapter 70 calls this the "current of light" provisionally. The contours,
 * two ramps and water pocket are our own route round the same shaft.
 * No new noise cell, chunk ticket, teleport or requirement to camp here.
 */
public final class LightTide {
    private LightTide(){}
    public static final int SPLIT=113, JOIN=150, LEDGE=-347;
    public static int approach(int u){return -339-min(8,max(0,u-38)/3);}
    public static int returnPath(int u){return LEDGE-min(6,max(0,64-u)/3);}

    // The first and last flat shelves overlap only the outer edge of the
    // original road. The separate spiral still owns its exact centre line.
    static int aisle(int u,int v,int other){
        if(u>=21&&u<=64&&abs(v+57)<=1)return approach(u);
        if(u>=44&&u<=64&&abs(v+32)<=1)return returnPath(u);
        return other;
    }
    static void build(SiteBuilder b,long seed){
        if(!b.intersects(19,-93,91,-18))return;
        // The old cliff cuts the inlet. Hollow out a long seam behind it,
        // without opening a hole through the ceiling of the stratum.
        for(int u=max(20,b.left);u<=min(90,b.right);u++){
            for(int v=max(-90,b.front);v<=min(-22,b.back);v++){
                double x=(u-55)*.029,z=(v+56)*.032;
                double d=1-x*x-z*z;
                if(d<-.12)continue;
                double wave=Noise.n(seed+1475,u*.16,v*.12);
                d+=wave*.12;
                if(d<=0)continue;
                int h=(int)round(29*sqrt(d));
                b.fill(u,-343-(int)(h*.79),v,u,-341+h,v,AIR);
                if(h<14)continue;
                // Continuous luminous bands above and below the path.
                double curl=sin(u*.204+z*3.4)+.68*cos(v*.474-u*.082);
                double line=sin(v*.165+u*.087+curl*.45);
                if(line>.17){
                    int top=-342+h+(int)(curl*2.4);
                    int down=top-1-(int)(line*2);
                    b.fill(u,down,v,u,top+1,v,CALCITE);
                    b.set(u,down,v,line>.71?Catalog.GLEAM:Catalog.RIB);
                    if(line>.85&&(Noise.hash(seed,u,4,v)&31)==6){
                        int len=(int)(wave*2+5);
                        b.fill(u,down-len,v,u,down-1,v,Catalog.WISP);
                    }
                }
                if(line<-.42&&v< -36){
                    int lip=-344-(int)(h*.74+curl*2);
                    b.fill(u,lip-4,v,u,lip,v,Catalog.RIB);
                    b.set(u,lip,v,line<-.69?Catalog.GLEAM:CALCITE);
                    if((u*13+v*7)%18==2)b.set(u,lip+1,v,Catalog.WISP);
                }
            }
        }
        // The tilted combs are visibly connected to the rock. Each has
        // air gaps that let the bright layers show through from the side.
        for(int n=0;n<12;n++){
            int v=-80+n*4;
            int x=70+(int)round(6*sin(n*.42));
            int y=-346+(int)round(4*cos(n*.64));
            b.line(x+11,y+2,v,x+5,y+8,v,2,Catalog.VEIN.getDefaultState());
            b.line(x+5,y+8,v,x+1,y+16,v+2,1,Catalog.RIB.getDefaultState());
            b.line(x+1,y+16,v+2,x-4,y+17,v+3,1,Catalog.GLEAM.getDefaultState());
            if((n&1)==0)b.fill(x-4,y+8,v+3,x-4,y+16,v+3,Catalog.WISP);
        }
        banks(b,seed);
        crown(b);
        road(b,seed);
        spring(b);
    }

    // Three currents wrap around the bend. The leading rim is light,
    // then ivory, then a dark seam. The width and height change together
    // so there are no stacks of identical slices or hard chunk edges.
    private static void banks(SiteBuilder b,long seed){
        if(!b.intersects(21,-85,88,-22))return;
        for(int x=max(22,b.left);x<=min(88,b.right);x++)for(int z=max(-84,b.front);z<=min(-23,b.back);z++){
            double u=x-50,v=z+48;
            double dist=hypot(u,v*1.11);
            if(dist<18||dist>40||u<0&&v> -13||v>0&&u<19)continue;
            double t=atan2(v,u);
            double a=Noise.n(seed+692,x*.14,z*.14);
            for(int level=0;level<3;level++){
                double w=sin(3*t+.8*level)+.45*sin(t*8-level);
                double r=20+level*4+4*w+3*a;
                double edge=dist-r;
                if(edge<0||edge>8.4+2*w)continue;
                int y=-325-level*13+(int)round(4*w+1.8*a-1.2*t);
                if(level==0)y=max(y,-330);
                if(level>0&&x<80&&z>=-61&&z<=-26&&y>-355)continue;
                if(x<40&&z>=-65)continue;
                int thickness=1+min(4,(int)(edge*.6));
                if(edge>2)b.fill(x,y-thickness,z,x,y-1,z,CALCITE);
                b.set(x,y,z,edge<3.8||edge>6?Catalog.GLEAM:CALCITE);
                if(edge<1.6){
                    b.set(x,y-1,z,Catalog.GLEAM);
                    if((Noise.hash(seed,x,level,z)&3)!=0)b.fill(x,y-3,z,x,y-2,z,Catalog.WISP);
                }else if(edge>5.2)b.set(x,y-thickness,z,Catalog.RIB);
            }
        }
    }
    private static void crown(SiteBuilder b){
        if(!b.intersects(30,-71,69,-29))return;
        // A hanging mass of split roots seen between the two ramps.
        for(int i=0;i<10;i++){
            double t=i*PI/5;
            int x=(int)round(9*cos(t)),v=(int)round(9*sin(t));
            var white=Catalog.RIB.getDefaultState();
            b.line(49+x*2,-312,-50+v*2,49+x,-322,-50+v,1,Catalog.VEIN.getDefaultState());
            b.line(49+x,-322,-50+v,49+x/2,-325,-50+v/2,1,white);
            b.line(49+x/2,-325,-50+v/2,49,-330,-50,1,white);
            b.line(49,-330,-50,51+x/4,-335,-50+v/4,0,(i%2==0?Catalog.GLEAM:CALCITE).getDefaultState());
            b.line(51+x/4,-335,-50+v/4,51+x/2,-339-i,-50+v/2,0,Catalog.WISP.getDefaultState());
        }
    }

    private static void tread(SiteBuilder b,long seed,int u,int h,int v,int n){
        long bits=Noise.hash(seed,u,54,v);
        if(abs(n)==3&&(bits&7)<3)return;
        b.fill(u,h-(abs(n)==3?1:4)+(int)(bits&1),v,u,h-1,v,abs(n)>1?(bits%5==0?CALCITE:Catalog.RIB):Catalog.VEIN);
        boolean glint=n==0&&(u*7+v*5)%4==0;
        b.set(u,h,v,glint?Catalog.GLEAM:abs(n)<=1?CALCITE:(bits&4)==0?Catalog.RIB:Catalog.VEIN);
        b.fill(u,h+1,v,u,n==0?h+13:h+7,v,AIR);
        if(abs(n)==3&&(bits&15)==10){
            b.fill(u,h+1,v,u,h+2,v,Catalog.RIB);
            b.set(u,h+3,v,Catalog.GLEAM);
        }
    }
    private static void road(SiteBuilder b,long seed){
        for(int u=21;u<=64;u++)for(int n=-3;n<=3;n++){
            tread(b,seed,u,approach(u),-57+n,n);
            if(u>=44)tread(b,seed,u,returnPath(u),-32+n,n);
        }
        for(int v=-57;v<=-32;v++)for(int n=-3;n<=3;n++)
            if(n!=-3||v< -35&&v> -54)tread(b,seed,64+n,LEDGE,v,n);
        // Wide, curved buttresses keep the path from looking suspended on
        // an even strip of tissue when viewed from the lower return.
        for(int x=28;x<=60;x+=8){
            int y=approach(x);
            int v=-57-(x%3);
            b.line(x,y-3,-57,x+4,y-10,v-4,1,Catalog.RIB.getDefaultState());
            b.line(x+4,y-10,v-4,x+7,y-14,v-9,1,Catalog.VEIN.getDefaultState());
            b.line(x+7,y-14,v-9,x+10,y-15,v-17,2,Catalog.GLEAM.getDefaultState());
        }
        // Paired luminous tips mark the turn at both ends.
        for(int[] pos:new int[][]{{26,-60,-339},{49,-29,-352}}){
            for(int dx=0;dx<2;dx++){
                int u=pos[0]+dx,v=pos[1],h=pos[2];
                b.fill(u,h-3,v,u,h+2+dx,v,Catalog.RIB);
                b.set(u,h+3+dx,v,Catalog.GLEAM);
            }
        }
    }

    private static void spring(SiteBuilder b){
        if(!b.intersects(62,-53,80,-36))return;
        int h=LEDGE;
        for(int x=-8;x<=8;x++)for(int v=-8;v<=8;v++){
            int n=x*x+v*v;
            if(n>66)continue;
            int u=x+71,z=v-44;
            b.fill(u,h-4,z,u,h-1,z,Catalog.VEIN);
            b.set(u,h,z,n>50?Catalog.RIB:CALCITE);
            b.fill(u,h+1,z,u,h+7,z,AIR);
            if(n>54&&x>=-4)b.set(u,h+1,z,n%11==0?Catalog.GLEAM:Catalog.RIB);
            if(n>=32||n<3)continue;
            b.set(u,h,z,n%9==2?Catalog.GLEAM:SMOOTH_BASALT);
        }
        // Two curved fins give shelter, while the centre remains level.
        for(int v=-49;v<=-39;v++){
            int rise=abs(v+44);
            int h1=h+6-rise/3;
            b.fill(67,h+4,v,75,h1,v,Catalog.RIB);
            b.fill(69,h1+1,v,74,h1+1,v,Catalog.VEIN);
            if((v&1)==0)b.set(70,h+4,v,Catalog.GLEAM);
        }
        for(int u:new int[]{68,74})for(int v:new int[]{-48,-40})
            b.fill(u,h,v,u,h+4,v,Catalog.RIB);
        b.fill(72,h-1,-46,74,h,-42,CALCITE);
        b.fill(73,h,-45,73,h,-43,WATER);
        b.set(73,h-1,-44,Catalog.GLEAM);
        b.set(69,h+1,-47,Catalog.STONE_LIGHT.getDefaultState().with(VibrationLamp.ON,true));
        b.set(69,h+1,-41,CRAFTING_TABLE);
        b.fill(70,h+1,-47,72,h+1,-47,GRAY_CARPET);
        b.fill(70,h+1,-41,72,h+1,-41,WHITE_CARPET);
        b.set(64,h,-44,Catalog.GLEAM);
        b.set(71,h,-44,Catalog.GLEAM);
    }
}
