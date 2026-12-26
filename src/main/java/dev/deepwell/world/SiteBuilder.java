package dev.deepwell.world;

import dev.deepwell.depth.Band;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;
import static java.lang.Math.*;

/** Geometry is in local (across, height, depth) coordinates. Each pass may
 * write only its own already-locked chunk. No world lookups, updates or tickets. */
final class SiteBuilder {
    final int left,right,front,back;
    private final Landmark site;
    private final Band band;
    private final ChunkSection[] sections;
    private static final BlockState AIR=Blocks.AIR.getDefaultState();

    private SiteBuilder(Chunk c,Landmark s,int x,int z) {
        site=s;band=Band.of(s.layer());sections=c.getSectionArray();
        int a=s.u(x,z),b=s.u(x+15,z+15),d=s.v(x,z),e=s.v(x+15,z+15);
        left=min(a,b); right=max(a,b); front=min(d,e); back=max(d,e);
    }
    static void generate(Chunk chunk,Landform land,long seed) {
        int x=chunk.getPos().getStartX(),z=chunk.getPos().getStartZ();
        int x1=land.cellX(x+15),z1=land.cellZ(z+15);
        for(int i=land.cellX(x);i<=x1;i++)for(int j=land.cellZ(z);j<=z1;j++)
            for(Stratum layer:Stratum.values()) {
                Landmark s=Landmark.forCell(seed,land,i,j,layer);
                if(!s.present())continue;
                SiteBuilder b=new SiteBuilder(chunk,s,x,z);
                if(b.intersects(-31,-31,31,31))b.raise();
                if(b.intersects(-4,-43,4,-31))b.approach();
                if(layer==Stratum.CITY){
                    Landmark ruins=FossilCity.plan(s);
                    SiteBuilder city=new SiteBuilder(chunk,ruins,x,z);
                    if(city.intersects(-17,-18,17,21))FossilCity.build(city,ruins);
                }
            }
    }
    boolean intersects(int x,int z,int X,int Z) {return x<=right && X>=left && z<=back && Z>=front;}
    BlockState mat(String name) {return band.state(name);}
    BlockState trim() {return mat("landmark");}
    private void raw(int u,int h,int v,BlockState state) {
        int y=site.y()+h;
        var section=sections[(y-Stratum.MIN_Y)>>4];
        int x=site.x(u,v)&15,z=site.z(u,v)&15;
        if(state.isAir() && section.getBlockState(x,y&15,z).isAir())return;
        section.setBlockState(x,y&15,z,state,false);
    }
    void set(int u,int h,int v,BlockState state) {
        if(u>=left && u<=right && v>=front && v<=back)raw(u,h,v,state);
    }
    void fill(int x,int y,int z,int X,int Y,int Z,BlockState state) {
        if(!intersects(x,z,X,Z))return;
        int high=min(X,right),far=min(Z,back);
        for(int i=max(x,left);i<=high;i++) for(int k=max(z,front);k<=far;k++)
            for(int j=y;j<=Y;j++)raw(i,j,k,state);
    }
    void disc(int x,int y,int z,int radius,BlockState state) {
        int high=min(x+radius,right),far=min(z+radius,back);
        for(int i=max(x-radius,left);i<=high;i++)for(int k=max(z-radius,front);k<=far;k++)
            if((i-x)*(i-x)+(k-z)*(k-z)<=radius*radius+radius/2)raw(i,y,k,state);
    }
    void line(int x,int y,int z,int X,int Y,int Z,int radius,BlockState state) {
        if(!intersects(min(x,X)-radius,min(z,Z)-radius,max(x,X)+radius,max(z,Z)+radius))return;
        int n=max(1,max(abs(x-X),max(abs(y-Y),abs(z-Z))));
        for(int i=0;i<=n;i++) {
            double t=(double)i/n;
            int u=x+(int)round((X-x)*t),v=z+(int)round((Z-z)*t),h=y+(int)round((Y-y)*t);
            if(radius==0)set(u,h,v,state);
            else fill(u-radius,h-radius,v-radius,u+radius,h+radius,v+radius,state);
        }
    }
    private void raise() {
        // Leave rock around the smaller sites. The village and the ring fortress
        // have their own outer shell. The floor of the great lake stays intact.
        int side=switch(site.layer()) {
            case RIM,FAULT -> 22;
            case FOREST,VORTEX -> 25;
            default -> 31;
        };
        if(!intersects(-side,-31,side,side))return;
        for(int u=max(-side,left);u<=min(side,right);u++)for(int v=max(-31,front);v<=min(side,back);v++) {
            if(side<31 && v < -side && abs(u)>5)continue;
            int top=side==31?26:24-max(0,abs(u)-12)/2;
            if(v < -side)top=7;
            fill(u,-9,v,u,top,v,AIR);
        }
        switch(site.layer()) {
            case RIM -> Outposts.burial(this);
            case FOREST -> Outposts.camp(this);
            case FAULT -> Outposts.wreck(this);
            case GOBLETS -> CliffRefuge.build(this);
            case SEA -> LastDive.build(this);
            case CITY -> HollowVillage.build(this);
            case VORTEX -> Outposts.eye(this);
        }
    }
    private void approach() {
        fill(-3,1,-43,3,5,-32,AIR);
        fill(-2,-1,-43,2,-1,-31,mat("bricks"));
        fill(-2,0,-43,2,0,-31,mat("tiles"));
        for(int s:new int[]{-2,2}) {
            fill(s,1,-43,s,1,-32,mat("planks"));
            for(int k=-42;k<=-33;k+=5) {
                fill(s,1,k,s,2,k,mat("pillar"));
                set(s,3,k,mat("lamp"));
            }
        }
    }
}
