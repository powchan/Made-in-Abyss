package dev.deepwell.ruins;

import dev.deepwell.Deepwell;
import dev.deepwell.depth.Band;
import dev.deepwell.item.ExplorerItem;
import dev.deepwell.world.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

public final class Surveyor extends ExplorerItem {
    public Surveyor(){super(new Settings().maxCount(1).rarity(Rarity.UNCOMMON));}
    public static long seed(ServerWorld w){return AbyssGenerator.seed(w.getChunkManager().getNoiseConfig());}
    public static Hall plan(ServerWorld w,BlockPos p) {
        long s=seed(w);
        return Hall.at(s,new Landform(s),p.getX(),p.getZ(),Stratum.at(p.getY()));
    }
    /** Discard known empty coordinates in visited chunks. Never ticket a predicted location. */
    public static BlockPos nearest(ServerWorld w,BlockPos from,boolean camp) {
        long s=seed(w);Landform land=new Landform(s);
        Stratum layer=Stratum.at(from.getY());
        int x=land.cellX(from.getX()),z=land.cellZ(from.getZ());
        var target=Band.of(layer).block(camp?"workshop":"guide");
        double best=Double.MAX_VALUE;
        BlockPos found=null;
        for(int i=x-1;i<=x+1;i++)for(int j=z-1;j<=z+1;j++){
            Hall h=Hall.forCell(s,land,i,j,layer);
            BlockPos pos=camp?h.workbench():h.sign();
            if(!w.getWorldBorder().contains(pos))continue;
            double d=pos.getSquaredDistance(from);
            if(d>=best)continue;
            var chunk=w.getChunkManager().getWorldChunk(pos.getX()>>4,pos.getZ()>>4);
            if(chunk!=null&&!chunk.getBlockState(pos).isOf(target))continue;
            best=d;found=pos;
        }
        return found;
    }
    public static void trace(ServerPlayerEntity p,BlockPos found) {
        Vec3d start=p.getEyePos(),dir=found.toCenterPos().subtract(start).normalize();
        int n=Math.min(26,(int)Math.ceil(start.distanceTo(found.toCenterPos())*2));
        for(int i=1;i<=n;i++) {
            Vec3d a=start.add(dir.multiply(i*.5));
            p.getServerWorld().spawnParticles(p,ParticleTypes.END_ROD,true,a.x,a.y,a.z,1,0,0,0,0);
        }
    }
    @Override public TypedActionResult<ItemStack> use(World level,PlayerEntity user,Hand hand){
        var stack=user.getStackInHand(hand);
        if(!(user instanceof ServerPlayerEntity p))return TypedActionResult.success(stack,true);
        if(!Deepwell.inside(level)){
            p.sendMessage(Text.translatable("deepwell.outside"),true);
            return TypedActionResult.fail(stack);
        }
        boolean camp=p.isSneaking();
        var from=p.getBlockPos();var w=p.getServerWorld();
        p.getItemCooldownManager().set(this,25);
        if(hand==Hand.MAIN_HAND && SiteUse.navigate(p,camp))return TypedActionResult.consume(stack);
        var dest=nearest(w,from,camp);
        if(dest==null)Mechanism.tell(p,"gap");
        else {
            var title=Text.translatable("deepwell."+(camp?"post.":"hall.")+Stratum.at(from.getY()).id);
            if(!w.isChunkLoaded(dest))Mechanism.tell(p,"hint");
            Mechanism.tell(p,"chart",title,dest.toShortString(),(int)Math.ceil(Math.sqrt(dest.getSquaredDistance(from))));
            trace(p,dest);
        }
        return TypedActionResult.consume(stack);
    }
}
