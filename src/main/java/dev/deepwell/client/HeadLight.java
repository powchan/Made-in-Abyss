package dev.deepwell.client;

import dev.deepwell.Deepwell;
import dev.deepwell.depth.Band;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.GlowBlock;
import dev.deepwell.explore.WhistleItem;
import java.lang.ref.WeakReference;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.*;

/**
 * Client-local light projection. The two players need no protocol for
 * motion: both clients see footsteps and the same equipped hat. No server
 * block, block entity, ticket, light packet or light-level change for AI.
 */
final class HeadLight {
    private static final int FLAGS=Block.NOTIFY_LISTENERS|Block.FORCE_STATE;
    private static final int LIMIT=8;
    private static final BlockState RAY=Catalog.GLOW.getDefaultState().with(GlowBlock.PROJECTED,true);
    private static final boolean DISABLED=Boolean.getBoolean("deepwell.disableHelmetLight");
    private static WeakReference<ClientWorld> current=new WeakReference<>(null);
    private static final Map<UUID,Footfalls> lamps=new HashMap<>();
    private static final Set<BlockPos> previous=new HashSet<>(),wanted=new HashSet<>();
    private static final List<PlayerEntity> nearby=new ArrayList<>();
    private static int frame;
    private HeadLight(){}

    private static final class Footfalls {
        private Vec3d last;
        private long litUntil;
        private int seen;
        private BlockPos at;
        void follow(ClientWorld world,PlayerEntity player){
            seen=frame;
            var here=player.getPos();
            long now=world.getTime();
            if(last==null||last.squaredDistanceTo(here)>=.36){
                litUntil=now+600;
                last=here;
            }
            var hat=player.getEquippedStack(EquipmentSlot.HEAD);
            if((now<litUntil&&litUntil-now<=620)||WhistleItem.ringing(hat,now)){
                var projected=aim(world,player,at);
                if(projected!=null)wanted.add(projected);
                at=projected;
            }else at=null;
        }
    }
    private static boolean resident(ClientWorld w,BlockPos p){
        return w.isInBuildLimit(p)&&w.isChunkLoaded(p);
    }
    private static BlockPos aim(ClientWorld w,PlayerEntity player,BlockPos old){
        Vec3d start=player.getEyePos(),step=player.getRotationVec(1).multiply(.25);
        BlockPos far=null,still=null;
        var cursor=new BlockPos.Mutable();
        // Only literal air. A flower, rope, source, fall or closed door
        // ends the ray. Do not write into a neighbour still in the mail.
        for(int i=0;i<=13;i++){
            cursor.set(MathHelper.floor(start.x+step.x*i),MathHelper.floor(start.y+step.y*i),MathHelper.floor(start.z+step.z*i));
            if(cursor.equals(far))continue;
            if(!resident(w,cursor))break;
            var state=w.getBlockState(cursor);
            if(!state.isOf(Blocks.AIR)&&state!=RAY)break;
            far=cursor.toImmutable();
            if(far.equals(old))still=far;
        }
        // Avoid a chunk rebuild just for head bob at a block boundary.
        return still!=null&&still.getSquaredDistance(far)<=1?still:far;
    }
    static void tick(MinecraftClient mc){
        if(DISABLED)return;
        var w=mc.world;
        if(w!=current.get()){
            // Never carry a coordinate into another world or keep a closed
            // world alive. The disconnected world can simply be discarded.
            current=new WeakReference<>(w);
            previous.clear();wanted.clear();lamps.clear();nearby.clear();frame=0;
        }
        if(w==null||mc.player==null||!Deepwell.inside(w)||mc.isPaused())return;
        if(++frame%5!=1)return;
        wanted.clear();nearby.clear();
        var viewer=mc.player;
        for(var p:w.getPlayers()){
            if(!p.isAlive()||p.isSpectator()||p.squaredDistanceTo(viewer)>24*24)continue;
            if(p.getEquippedStack(EquipmentSlot.HEAD).isOf(Band.LAMP_HAT))nearby.add(p);
        }
        if(nearby.size()>LIMIT)nearby.sort(Comparator.comparingDouble(p->p.squaredDistanceTo(viewer)));
        for(int n=0;n<Math.min(nearby.size(),LIMIT);n++){
            var p=nearby.get(n);
            lamps.computeIfAbsent(p.getUuid(),id->new Footfalls()).follow(w,p);
        }
        nearby.clear();
        lamps.values().removeIf(lamp->lamp.seen!=frame);
        // Treat all wearers as a union, including two beams in the same
        // cell. A block sent by the server since the last tick always wins.
        for(var p:previous){
            if(!wanted.contains(p)&&resident(w,p)&&w.getBlockState(p)==RAY)
                w.setBlockState(p,Blocks.AIR.getDefaultState(),FLAGS);
        }
        previous.clear();
        for(var p:wanted){
            if(!resident(w,p))continue;
            var was=w.getBlockState(p);
            if(was==RAY||was.isOf(Blocks.AIR)&&w.setBlockState(p,RAY,FLAGS))previous.add(p);
        }
    }
}
