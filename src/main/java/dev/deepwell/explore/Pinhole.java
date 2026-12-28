package dev.deepwell.explore;

import static java.lang.Math.*;

/**
 * A small record of the relief directly in front of an explorer. No
 * framebuffer reads, entity data, commands, player identity or file names.
 * One byte per sample: 6-bit map colour and a two-bit face/depth shade.
 */
public final class Pinhole {
    private Pinhole(){}
    public static final int W=112, H=63, SIZE=W*H, LIMIT=32;
    // Extra bits are local to the ray pass and never stored in an item.
    static final int ROPE=64, CABIN=128, CHAIN=192, CARPET=256, SLAB=320, TOP=384;
    @FunctionalInterface
    public interface Scene {
        /** Zero is transparent. Negative values mark the end of loaded terrain. */
        int at(int x,int y,int z);
    }

    public static byte[] expose(Scene scene,double x,double y,double z,float yaw,float pitch) {
        double a=toRadians(yaw),b=toRadians(pitch),sa=sin(a),ca=cos(a),sb=sin(b),cb=cos(b);
        byte[] pixels=new byte[SIZE];
        // Standard 70 degree vertical view. The right vector points
        // west at yaw zero (+Z), matching the in-game first person camera.
        final double scale=tan(toRadians(35))/H;
        for(int v=0;v<H;v++){
            double up=(H-2*v-1.0)*scale,along=cb+up*sb,dy=up*cb-sb;
            for(int u=0;u<W;u++){
                double right=(2*u+1.0-W)*scale;
                double dx=-along*sa-right*ca,dz=along*ca-right*sa;
                pixels[v*W+u]=ray(scene,x,y,z,dx,dy,dz,LIMIT/sqrt(1+right*right+up*up));
            }
        }
        return pixels;
    }

    private static double first(double pos,double dir,int cell) {
        if(abs(dir)<1e-10)return Double.POSITIVE_INFINITY;
        return ((dir>0?cell+1:cell)-pos)/dir;
    }
    /** Clip just the segment in this cell against a thin object. No
     * allocation or further world reads, including for the hoist cables. */
    private static boolean post(double x,double z,double dx,double dz,double t0,double t1,
                                double cx,double cz,double radius) {
        if(abs(dx)<1e-10){
            if(abs(x-cx)>radius)return false;
        }else{
            double a=(cx-radius-x)/dx,b=(cx+radius-x)/dx;
            t0=max(t0,min(a,b));t1=min(t1,max(a,b));
        }
        if(abs(dz)<1e-10){
            if(abs(z-cz)>radius)return false;
        }else{
            double a=(cz-radius-z)/dz,b=(cz+radius-z)/dz;
            t0=max(t0,min(a,b));t1=min(t1,max(a,b));
        }
        return t0<=t1;
    }
    private static boolean hit(int flags,double x,double y,double z,double dx,double dy,double dz,
                               double from,double to) {
        return switch(flags) {
            case ROPE,CHAIN -> post(x,z,dx,dz,from,to,.5,.5,flags==ROPE?3./16:.1);
            case CABIN -> {
                boolean seen=false;
                for(int a=-1;a<=1;a+=2)for(int b=-1;b<=1;b+=2)
                    seen|=post(x,z,dx,dz,from,to,.5+a*13./32,.5+b*13./32,3./32);
                yield seen;
            }
            case CARPET,SLAB -> y+dy*(dy>0?from:to)<=(flags==CARPET?1./16:.5);
            case TOP -> y+dy*(dy>0?to:from)>=.5;
            default -> true;
        };
    }
    private static byte ray(Scene scene,double ox,double oy,double oz,double dx,double dy,double dz,double end) {
        int x=(int)floor(ox),y=(int)floor(oy),z=(int)floor(oz);
        int sx=dx>0?1:-1,sy=dy>0?1:-1,sz=dz>0?1:-1;
        double tx=first(ox,dx,x),ty=first(oy,dy,y),tz=first(oz,dz,z);
        double ax=abs(1/dx),ay=abs(1/dy),az=abs(1/dz),distance=0;
        int face=2;
        for(int i=0;i<3*LIMIT && distance<=end;i++){
            int color=scene.at(x,y,z);
            if(color<0)return 0;
            if(color>0 && (color<64 || hit(color&~63,ox-x,oy-y,oz-z,dx,dy,dz,
                    distance,min(min(tx,ty),min(tz,end))))){
                int shade=max(0,face-(distance>21?2:distance>12?1:0));
                return (byte)((color&63)<<2|shade);
            }
            if(tx<=ty && tx<=tz){
                x+=sx;distance=tx;tx+=ax;face=1;
            }else if(ty<=tz){
                y+=sy;distance=ty;ty+=ay;face=sy<0?3:0;
            }else {
                z+=sz;distance=tz;tz+=az;face=2;
            }
        }
        return 0;
    }
}
