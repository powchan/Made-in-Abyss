package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.*;
import dev.deepwell.world.Landmark;
import dev.deepwell.world.Stratum;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;

import static dev.deepwell.explore.ChoiceBoard.label;
import static dev.deepwell.explore.VillageBook.*;
import static dev.deepwell.explore.VillageLives.*;

/** One village, one roll of names. Only the ledger holds actual possessions.
 * Households keep regular hours. An invitation can bring a resting villager
 * to the square even if the street is full on a long-running server. */
public final class Town {
    private Town(){}
    private static final int ON_STREET=12;
    private static final int[][] HOMES={{-14,1,-10},{-12,4,9},{-2,7,18}};
    private static final int[][] JOBS={{6,1,-3},{-12,1,-10},{-10,4,9},{13,1,-10},{11,4,9},{2,7,18}};
    public static UUID body(UUID id){
        return UUID.nameUUIDFromBytes(("deepwell:resident/"+id).getBytes(StandardCharsets.UTF_8));
    }
    public static Text name(Former prior){return label("former",prior.name(),prior.generation());}
    static BlockPos address(Landmark site,Former prior,boolean working){
        int[] pt=working?JOBS[prior.work()-1]:HOMES[prior.home()];
        return site.point(pt[0],pt[1],pt[2]);
    }
    /**
     * A ticking chunk can still be waiting for its saved entities. Looking up a
     * resident by UUID in that interval reports a false absence. A returning
     * villager can have walked across a chunk boundary since the last visit,
     * so check the whole walking area, without requesting any chunks.
     */
    static boolean peopleLoaded(ServerWorld w,Landmark site,int radius){
        for(int x=(site.cx()-radius)>>4;x<=(site.cx()+radius)>>4;x++)
            for(int z=(site.cz()-radius)>>4;z<=(site.cz()+radius)>>4;z++)
                if(!w.isChunkLoaded(ChunkPos.toLong(x,z)))return false;
        return true;
    }
    private static boolean available(ServerWorld w,BlockPos feet){
        return w.getChunkManager().getWorldChunk(feet.getX()>>4,feet.getZ()>>4)!=null&&w.shouldTick(feet);
    }
    private static BlockPos landing(ServerWorld w,Landmark site,Former prior,boolean call){
        var local=Species.site(Ecology.LOCAL);
        for(int i=0;i<3;i++){
            var at=i==2||call?site.point(0,1,-5):address(site,prior,i==1);
            if(available(w,at)){
                for(var q:BlockPos.iterateOutwards(at,3,0,1))
                    if(inside(w,q)&&available(w,q)&&local.fits(w,q))return q.toImmutable();
            }
            if(call)break;
        }
        return null;
    }
    public static boolean arrive(ServerWorld w,Former prior){return arrive(w,prior,false);}
    static boolean arrive(ServerWorld w,Former prior,boolean call){
        if(!Deepwell.inside(w)||prior==null)return false;
        var site=village(w);
        UUID key=body(prior.id());
        var current=w.getEntity(key);
        if(current!=null&&!call)return false;
        if(current==null&&!peopleLoaded(w,site,28))return false;
        BlockPos feet=landing(w,site,prior,call);
        if(feet==null)return false;
        if(current instanceof Resident npc&&prior.id().equals(npc.former())){
            place(npc,feet);return true;
        }
        var around=w.getEntitiesByClass(Resident.class,new Box(site.marker()).expand(40,28,40),
                e->e.isAlive()&&e.former()!=null);
        if(around.size()>=ON_STREET){
            if(!call)return false;
            Resident far=null;
            for(var e:around){
                if(w.isPlayerInRange(e.getX(),e.getY(),e.getZ(),6))continue;
                if(far==null||far.age<e.age)far=e;
            }
            if(far==null)return false;
            far.discard();
        }
        return Species.site(Ecology.LOCAL).spawn(w,feet,SpawnReason.EVENT,entity->{
            Resident npc=(Resident)entity;
            npc.setUuid(key);
            npc.person(prior.shape(),prior.id(),name(prior));
            npc.attire(prior.hat(),prior.token());npc.special(prior.hat().isEmpty());
        })!=null;
    }
    /** Broken fittings and mob spawning rules never erase a previous life. */
    public static void visit(ServerPlayerEntity p){
        var w=p.getServerWorld();
        if(!Deepwell.inside(w)||Stratum.at(p.getBlockY())!=Stratum.CITY||!inside(w,p.getBlockPos()))return;
        if(!peopleLoaded(w,village(w),28))return;
        Gallery.refresh(w,0);
        LowerStreet.visit(w,village(w));
        var records=get(w).roll();
        if(records.isEmpty())return;
        // Avoid searching the whole archive on every visit. Rotate a bounded
        // street roster when there are more people than room in the market.
        long day=w.getTime()/24000;
        int start=records.size()<=ON_STREET?0:(int)Math.floorMod(day*ON_STREET,records.size());
        for(int i=0;i<Math.min(records.size(),ON_STREET);i++){
            var prior=records.get((i+start)%records.size());
            if(w.getEntity(body(prior.id()))==null&&arrive(w,prior))break;
        }
    }
    private static void place(Resident npc,BlockPos feet){
        npc.getNavigation().stop();npc.stopRiding();
        npc.refreshPositionAndAngles(feet.getX()+.5,feet.getY(),feet.getZ()+.5,npc.getYaw(),0);
    }
    static void watch(ServerWorld w,Resident npc){
        if(npc.shape()>8){LowerStreet.watch(w,npc);return;}
        if(npc.shape()>6){WhitePost.guard(w,npc);return;}
        if(!Deepwell.inside(w)){npc.discard();return;}
        var site=village(w);
        if(npc.former()==null){
            if(!inside(w,npc.getBlockPos())){
                var spot=site.point(0,1,-5);
                if(available(w,spot)&&npc.kind().fits(w,spot))place(npc,spot);
                else npc.discard();
            }
            return;
        }
        var book=get(w);var prior=book.former(npc.former());
        if(prior==null||!npc.getUuid().equals(body(prior.id()))){npc.discard();return;}
        if(!inside(w,npc.getBlockPos())||npc.hasVehicle()){
            var landing=landing(w,site,prior,false);
            if(landing!=null)place(npc,landing);
            else npc.discard();
            return;
        }
        if(npc.age<80||npc.conversing()||!npc.getNavigation().isIdle()||w.isPlayerInRange(npc.getX(),npc.getY(),npc.getZ(),3))return;
        int size=book.roll().size();
        if(size>ON_STREET&&npc.age>2400&&Math.floorMod(prior.seat()-(w.getTime()/24000)*ON_STREET,size)>=ON_STREET){
            npc.discard();return;
        }
        long period=Math.floorMod(w.getTimeOfDay()+prior.seat()*127L,24000L);
        var dest=period<1800||period>11700&&period<13400?site.point(0,1,-6):address(site,prior,period<=11700);
        if(dest.getSquaredDistance(npc.getBlockPos())<=4||!available(w,dest))return;
        npc.getNavigation().startMovingTo(dest.getX()+.5,dest.getY(),dest.getZ()+.5,.74);
    }
    static boolean talk(Resident npc,PlayerEntity user){
        var stack=user.getMainHandStack();
        if(npc.shape()>8){
            if(user instanceof ServerPlayerEntity p)LowerStreet.talk(npc,p);
            return true;
        }
        if(npc.shape()>6){
            if(user instanceof ServerPlayerEntity p)WhitePost.talk(npc,p);
            return true;
        }
        if(npc.former()==null&&(stack.isOf(Items.PAPER)||stack.isOf(Catalog.PEARL)))return false;
        if(user instanceof ServerPlayerEntity p){
            if(npc.former()==null&&resident(p)&&p.isSneaking()&&stack.isEmpty())VillageWork.open(p,p.getBlockPos());
            else Market.show(npc,p);
        }
        return true;
    }
}
