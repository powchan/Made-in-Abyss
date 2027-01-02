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
    private final Chunk chunk;
    private final Band band;
    private final ChunkSection[] sections;
    private static final BlockState AIR=Blocks.AIR.getDefaultState();

    SiteBuilder(Chunk c,Landmark s,int x,int z) {
        chunk=c;site=s;band=Band.of(s.layer());sections=c.getSectionArray();
        int a=s.u(x,z),b=s.u(x+15,z+15),d=s.v(x,z),e=s.v(x+15,z+15);
        left=min(a,b); right=max(a,b); front=min(d,e); back=max(d,e);
    }
    static void generate(Chunk chunk,Landform land,long seed) {
        int x=chunk.getPos().getStartX(),z=chunk.getPos().getStartZ();
        if(!land.containsLandmarks(x,z))return;
        for(Stratum layer:Stratum.values()) {
                Landmark s=Landmark.forCell(seed,land,0,0,layer);
                if(!s.present())continue;
                SiteBuilder b=new SiteBuilder(chunk,s,x,z);
                if(b.intersects(-34,-34,34,34))b.raise();
                if(b.intersects(-10,-44,10,-7))Landings.build(b,layer,seed);
                if(layer==Stratum.FOREST)SeekerTree.build(b,seed);
                if(layer==Stratum.CITY){
                    Landmark ruins=FossilCity.plan(s);
                    SiteBuilder city=new SiteBuilder(chunk,ruins,x,z);
                    if(city.intersects(-17,-18,17,21))FossilCity.build(city,ruins);
                }
            }
    }
    boolean intersects(int x,int z,int X,int Z) {return x<=right && X>=left && z<=back && Z>=front;}
    void appliance(int u,int h,int v,BlockState state){
        if(!intersects(u,v,u,v))return;
        var be=((net.minecraft.block.BlockEntityProvider)state.getBlock()).createBlockEntity(site.point(u,h,v),state);
        if(be==null)throw new IllegalArgumentException("Missing appliance entity for "+state);
        raw(u,h,v,state);
        chunk.setBlockEntity(be);
    }
    void gallery(int u,int h,int v,int role){
        if(!intersects(u,v,u,v))return;
        var state=dev.deepwell.explore.Catalog.STAND.getDefaultState();
        var stand=new dev.deepwell.explore.StandEntity(site.point(u,h,v),state);
        stand.assign(role);
        raw(u,h,v,state);
        chunk.setBlockEntity(stand);
    }
    void mill(int u,int h,int v){
        if(!intersects(u,v,u,v))return;
        var axle=dev.deepwell.explore.Catalog.MILL;
        var state=axle.getDefaultState().with(net.minecraft.state.property.Properties.HORIZONTAL_FACING,
                outward().rotateYClockwise());
        appliance(u,h,v,state);
    }
    void northShoot(int u,int h,int v) {
        // World north is -Z, no matter which way a landmark faces.
        int x=site.dx(),z=-site.dz();
        for(int a=1;a<=3;a++)set(u+x*a,h,v+z*a,dev.deepwell.explore.Catalog.LOG);
        set(u+x*3,h+1,v+z*3,dev.deepwell.explore.Catalog.MIST_BUD);
    }
    /** Materialise connections even across a chunk seam. No neighbour updates in worldgen. */
    net.minecraft.util.math.Direction outward() {
        if(site.dx()!=0)return site.dx()>0?net.minecraft.util.math.Direction.WEST:net.minecraft.util.math.Direction.EAST;
        return site.dz()>0?net.minecraft.util.math.Direction.NORTH:net.minecraft.util.math.Direction.SOUTH;
    }
    BlockState rail(boolean alongV) {
        var state=Blocks.SPRUCE_FENCE.getDefaultState();
        return (site.dx()!=0)==alongV ?
                state.with(net.minecraft.state.property.Properties.EAST,true).with(net.minecraft.state.property.Properties.WEST,true):
                state.with(net.minecraft.state.property.Properties.NORTH,true).with(net.minecraft.state.property.Properties.SOUTH,true);
    }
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
    void set(int x,int h,int z,net.minecraft.block.Block block) {set(x,h,z,block.getDefaultState());}
    void fill(int x,int y,int z,int X,int Y,int Z,net.minecraft.block.Block block) {
        fill(x,y,z,X,Y,Z,block.getDefaultState());
    }
    /** If the new roof cuts through the last few blocks of a natural shelf,
     * open a skylight. Never follow the cut into masonry, an excavation or
     * another chunk. For deep cuts follow the shelf to the natural gallery
     * below the first tower. Stopping at a fixed thickness can detach
     * the thicker, middle section of a shelf from both of its sides. */
    void trimSurface(int u,int h,int v){
        if(!intersects(u,v,u,v))return;
        int x=site.x(u,v)&15,z=site.z(u,v)&15,y=site.y()+h;
        if(y<Stratum.CITY.bottom()||y+4>Stratum.CITY.top())return;
        int limit=max(y+4,-252);
        for(int i=0;y+i<=limit;i++){
            var cap=sections[(y+i-Stratum.MIN_Y)>>4].getBlockState(x,(y+i)&15,z);
            if(cap.isAir()||cap.isOf(Blocks.GLOW_LICHEN)){
                if(!cap.isAir())raw(u,h+i,v,AIR);
                for(int k=0;k<i;k++)raw(u,h+k,v,AIR);
                return;
            }
            if(!RockPalette.cityRock(cap))return;
        }
    }
    /** Weathered shafts and grottoes meet the existing cliff in uneven
     * shoulders instead of cutting a box with a flat rectangular ceiling. */
    void grotto(int cx,int floor,int cz,int sizeX,int rise,int sizeZ,int depth,long salt) {
        int edgeX=sizeX+5, edgeZ=sizeZ+5;
        if(!intersects(cx-edgeX,cz-edgeZ,cx+edgeX,cz+edgeZ))return;
        for(int u=max(cx-edgeX,left);u<=min(cx+edgeX,right);u++)
            for(int v=max(cz-edgeZ,front);v<=min(cz+edgeZ,back);v++){
                double a=(double)(u-cx)/sizeX,b=(double)(v-cz)/sizeZ;
                double d=a*a+b*b;
                double ridge=Noise.n(salt,u*.13,v*.13);
                double taper=1-d+(.08+ridge*.15)*d;
                if(taper<=0)continue;
                int height=(int)floor(rise*min(1,sqrt(taper))+1.7*ridge);
                if(height<2)continue;
                fill(u,max(Stratum.MIN_Y+1,floor-(int)(depth*min(1,taper)+.5)),v,
                     u,min(Stratum.TOP-1,floor+height),v,AIR);
                if(site.layer()==Stratum.CITY && site.y()+floor<=-270)trimSurface(u,floor+height+1,v);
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
        if(site.layer()==Stratum.RIM){
            grotto(0,-1,0,29,33,29,8,site.cx()*137L+site.cz());
            fill(-4,-2,-31,4,5,-12,AIR);
            Outposts.burial(this);
            return;
        }
        if(side<31){
            grotto(0,-4,0,side+4,34,side+5,6,site.cx()*73L+site.cz()*17L);
            fill(-4,-3,-31,4,6,-13,AIR);
        }
        if(!intersects(-side,-31,side,side))return;
        for(int u=max(-side,left);u<=min(side,right);u++)for(int v=max(-31,front);v<=min(side,back);v++) {
            if(side<31 && v < -side && abs(u)>5)continue;
            double dist=hypot((double)u/side,(double)v/side);
            if(dist>.99&&abs(u)>5&&site.layer()!=Stratum.GOBLETS&&site.layer()!=Stratum.SEA)continue;
            int top=side==31?26:24-max(0,abs(u)-12)/2;
            if(dist>.72)top-=max(0,(int)((dist-.72)*28));
            if(v < -side)top=7;
            fill(u,-9,v,u,top,v,AIR);
        }
        switch(site.layer()) {
            case RIM -> throw new IllegalStateException("Rim already built");
            case FOREST -> Outposts.camp(this);
            case FAULT -> Outposts.wreck(this);
            case GOBLETS -> CliffRefuge.build(this);
            case SEA -> LastDive.build(this);
            case CITY -> HollowVillage.build(this);
            case VORTEX -> Outposts.eye(this);
        }
    }
}
