package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.block.ReturnLedger;
import dev.deepwell.world.Stratum;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** Apply the same rule when picking a target, crossing a layer and resolving
 * an attack. Old saves can contain hunters that no longer spawn here. */
public final class Shallows {
    private Shallows() {}
    static final int RIM_CEILING=Stratum.RIM.bottom()+14;
    static final int BIRD_RANGE=12;
    static boolean lowerRim(BlockPos pos) {
        return pos.getY()>=Stratum.RIM.bottom() && pos.getY()<RIM_CEILING;
    }
    private static boolean near(BlockPos gate,BlockPos pos){
        return gate!=null && gate.getSquaredDistance(pos)<48*48;
    }
    static boolean clearOfLanding(ServerWorld w,BlockPos pos) {
        return lowerRim(pos) && !near(ReturnLedger.get(w).landing(0L),pos);
    }
    static boolean rimJaw(Hunter hunter){
        return hunter.kind().skill.equals("crimsonjaw") && Deepwell.inside(hunter.getWorld())
                && Stratum.at(hunter.getBlockY())==Stratum.RIM;
    }
    public static boolean protectedExplorer(Entity target) {
        return target instanceof PlayerEntity && target.getBlockY()>=Stratum.FOREST.bottom()
                && Deepwell.inside(target.getWorld());
    }
    static boolean allows(Hunter hunter,Entity target){
        if(!(target instanceof PlayerEntity) || !Deepwell.inside(hunter.getWorld()))return true;
        int y=target.getBlockY(), from=hunter.getBlockY();
        if(y<Stratum.FOREST.bottom() && from<Stratum.FOREST.bottom())
            return !hunter.kind().skill.equals("orbpiercer")||hunter.withinBasin(target);
        if(Stratum.at(y)!=Stratum.at(from))return false;
        if(y<Stratum.RIM.bottom()){
            if(hunter.kind().skill.equals("ottobasu"))return target.isTouchingWater()
                    &&hunter.isTouchingWater()&&hunter.squaredDistanceTo(target)<=100;
            return hunter.kind().skill.equals("carrion") && hunter.squaredDistanceTo(target)<=BIRD_RANGE*BIRD_RANGE;
        }
        if(hunter.kind().skill.equals("gokouge"))return hunter.inSnare(target);
        // A displaced splitjaw in the first layer only defends itself. A
        // bystander in its marked lane must not inherit another player's fight.
        if(!hunter.kind().skill.equals("crimsonjaw") || hunter.getAttacker()!=target
                || hunter.squaredDistanceTo(target)>8*8 || !lowerRim(hunter.getBlockPos())
                || !(hunter.getWorld() instanceof ServerWorld w))return false;
        BlockPos pos=target.getBlockPos();
        return clearOfLanding(w,pos) && !near(ReturnLedger.get(w).arrival(target.getUuid()),pos);
    }
}
