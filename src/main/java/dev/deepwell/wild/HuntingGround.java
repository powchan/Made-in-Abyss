package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.Landform;
import dev.deepwell.world.Landmark;
import dev.deepwell.world.Stratum;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.RaycastContext;

/** A small territory per flying predator. Village geometry is cached on the
 * hunter, never in a server-wide map. Looking up a ward cannot request chunks. */
final class HuntingGround {
    private final long seed;
    private final Landform land;
    private final int x,z;
    private final Landmark[] villages=new Landmark[9];
    private int count;

    HuntingGround(ServerWorld w,BlockPos home) {
        seed=Deepwell.inside(w)?Surveyor.seed(w):0;
        land=new Landform(seed);
        x=land.cellX(home.getX());z=land.cellZ(home.getZ());
        if(!Deepwell.inside(w))return;
        for(int i=x-1;i<=x+1;i++)for(int j=z-1;j<=z+1;j++) {
            var v=Landmark.forCell(seed,land,i,j,Stratum.CITY);
            if(v.present())villages[count++]=v;
        }
    }
    static boolean sheltered(ServerWorld w,BlockPos p) {
        return nearCity(p.getY())&&Deepwell.inside(w)&&new HuntingGround(w,p).inside(p);
    }
    private static boolean nearCity(int y){return y>=-269&&y<=-207;}
    boolean local(BlockPos pos) {
        return x==land.cellX(pos.getX())&&z==land.cellZ(pos.getZ());
    }
    boolean inside(BlockPos p) {
        if(!nearCity(p.getY()))return false;
        for(int i=0;i<count;i++)
            if(villages[i].overlaps(p.getX(),p.getY(),p.getZ()))return true;
        return false;
    }
    // Check every chunk in the short attack corridor before raycasting. This
    // also prevents a held windup from firing across an unloading boundary.
    static boolean loaded(ServerWorld w,Vec3d from,Vec3d to,double pad) {
        int minX=MathHelper.floor(Math.min(from.x,to.x)-pad)>>4;
        int maxX=MathHelper.floor(Math.max(from.x,to.x)+pad)>>4;
        int minZ=MathHelper.floor(Math.min(from.z,to.z)-pad)>>4;
        int maxZ=MathHelper.floor(Math.max(from.z,to.z)+pad)>>4;
        for(int i=minX;i<=maxX;i++)for(int j=minZ;j<=maxZ;j++)
            if(w.getChunkManager().getWorldChunk(i,j)==null)return false;
        return true;
    }
    boolean clear(ServerWorld w,LivingEntity actor,Vec3d from,Vec3d to) {
        double distance=from.distanceTo(to);
        if(distance>48||!loaded(w,from,to,0))return false;
        if(count>0&&Math.min(from.y,to.y)<-205&&Math.max(from.y,to.y)>-270){
            int steps=(int)Math.ceil(distance);
            var p=new BlockPos.Mutable();
            for(int i=0;i<=steps;i++){
                double f=i/(double)Math.max(1,steps);
                if(inside(p.set(MathHelper.floor(from.x+(to.x-from.x)*f),MathHelper.floor(from.y+(to.y-from.y)*f),
                        MathHelper.floor(from.z+(to.z-from.z)*f))))return false;
            }
        }
        return w.raycast(new RaycastContext(from,to,RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE,actor)).getType()==HitResult.Type.MISS;
    }
}
