package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.field.ExpeditionWeather;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.*;
import java.util.EnumSet;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameRules;

/** A silhouette, not an identification of the animals in chapter 70.
 * Circling gives other travellers a visible bearing to an exposed casualty.
 * No free damage, no through-wall targeting, no requests for distant chunks. */
public final class TideFlock extends Goal {
    private final Resident bird;
    private ServerPlayerEntity focus;
    private int next,age;
    TideFlock(Resident animal){
        bird=animal;
        setControls(EnumSet.of(Control.MOVE,Control.LOOK));
    }

    private static boolean injured(ServerPlayerEntity p){
        return !p.isCreative()&&!p.isSpectator()&&p.isAlive()
                &&p.getHealth()<=.5f*p.getMaxHealth()&&!p.hasStatusEffect(StatusEffects.REGENERATION);
    }
    private static boolean inRange(int y){return y>=-359&&y<=-331;}
    public static boolean here(ServerWorld w,Landmark f,BlockPos pos){
        if(!inRange(pos.getY())||!Deepwell.inside(w))return false;
        int u=f.u(pos.getX(),pos.getZ()),v=f.v(pos.getX(),pos.getZ());
        if(u<26||u>80||v< -69||v> -26)return false;
        var marker=f.point(64,LightTide.LEDGE,-44);
        var chunk=w.getChunkManager().getWorldChunk(marker.getX()>>4,marker.getZ()>>4);
        return chunk!=null&&chunk.getBlockState(marker).isOf(Catalog.GLEAM);
    }
    // Resolve once per three seconds per wounded traveller. A bird can
    // also be seen on a quiet day (Niches) when nobody is hurt.
    public static boolean gather(ServerWorld w,ServerPlayerEntity p){
        if(!injured(p)||!inRange(p.getBlockY())||w.getDifficulty()==Difficulty.PEACEFUL||
                !w.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING))return false;
        long seed=Surveyor.seed(w);
        var f=Transect.frame(seed,new Landform(seed),Stratum.VORTEX);
        var pos=p.getBlockPos();
        if(!here(w,f,pos)||ExpeditionWeather.covered(w,pos))return false;
        var kind=Species.site(Ecology.FLOCK);
        var area=new Box(f.point(56,LightTide.LEDGE,-44)).expand(52,30,48);
        var group=w.getEntitiesByType(kind.type,area,Entity::isAlive);
        if(group.size()>=3||w.getEntitiesByClass(Resident.class,area,Entity::isAlive).size()>=11)return true;
        int x=f.u(pos.getX(),pos.getZ()),z=f.v(pos.getX(),pos.getZ());
        int start=w.random.nextInt(8);
        for(int i=0;i<8;i++){
            double turn=(i+start)*Math.PI/4;
            int u=x+(int)Math.round(9*Math.cos(turn)),v=z+(int)Math.round(9*Math.sin(turn));
            var point=f.point(u,pos.getY()+4+(i%3),v);
            if(u<24||u>78||v< -71||v> -27||!w.isChunkLoaded(point)||
                    w.isPlayerInRange(point.getX()+.5,point.getY(),point.getZ()+.5,6))continue;
            if(kind.spawn(w,point,SpawnReason.NATURAL)!=null)break;
        }
        return true;
    }

    private boolean canFly(ServerWorld w){
        return !bird.hasVehicle()&&!bird.hasPassengers()&&!bird.isLeashed()&&!bird.sated(w)
                &&bird.isAlive()&&Deepwell.inside(w)&&w.getDifficulty()!=Difficulty.PEACEFUL
                &&Stratum.at(bird.getBlockY())==Stratum.VORTEX;
    }
    private boolean exposed(ServerWorld w,ServerPlayerEntity p,Landmark f){
        if(!injured(p)||p.getWorld()!=w||!here(w,f,p.getBlockPos())||
                ExpeditionWeather.covered(w,p.getBlockPos()))return false;
        int x=bird.getBlockX()>>4,z=bird.getBlockZ()>>4,a=p.getBlockX()>>4,b=p.getBlockZ()>>4;
        for(int i=Math.min(x,a);i<=Math.max(x,a);i++)for(int j=Math.min(z,b);j<=Math.max(z,b);j++)
            if(w.getChunkManager().getWorldChunk(i,j)==null)return false;
        return bird.canSee(p);
    }
    private static Landmark frame(ServerWorld w){
        long seed=Surveyor.seed(w);
        return Transect.frame(seed,new Landform(seed),Stratum.VORTEX);
    }
    @Override public boolean canStart(){
        if(bird.age<next||!(bird.getWorld() instanceof ServerWorld w))return false;
        next=bird.age+20;
        if(!canFly(w))return false;
        double best=26*26;
        focus=null;
        var f=frame(w);
        for(var candidate:w.getPlayers()){
            double d=bird.squaredDistanceTo(candidate);
            if(d<best&&exposed(w,candidate,f)){focus=candidate;best=d;}
        }
        return focus!=null;
    }
    @Override public boolean shouldContinue(){
        return focus!=null&&bird.getWorld() instanceof ServerWorld w&&canFly(w)&&injured(focus)
                &&focus.getWorld()==w&&bird.squaredDistanceTo(focus)<30*30
                &&(age%10!=0||exposed(w,focus,frame(w)));
    }
    @Override public boolean shouldRunEveryTick(){return true;}
    @Override public void start(){
        age=0;bird.special(true);bird.getNavigation().stop();
        bird.playSound(SoundEvents.ENTITY_PARROT_FLY,.84f,.68f);
    }
    @Override public void tick(){
        if(focus==null||age++%3!=0)return;
        double theta=(bird.getWorld().getTime()%400)*(Math.PI/100)+bird.getId()*2.4;
        double radius=3.3+(bird.getId()&3)*.52;
        double x=focus.getX()+radius*Math.cos(theta),z=focus.getZ()+radius*Math.sin(theta);
        double y=focus.getY()+4.5+Math.sin(theta*1.5);
        var pos=new BlockPos((int)Math.floor(x),(int)Math.floor(y),(int)Math.floor(z));
        if(bird.getWorld().isChunkLoaded(pos)&&bird.getWorld().isAir(pos)){
            bird.getMoveControl().moveTo(x,y,z,1.06);
            bird.getLookControl().lookAt(focus,12,16);
        }
    }
    @Override public void stop(){
        bird.special(false);focus=null;next=bird.age+24;
    }
}
