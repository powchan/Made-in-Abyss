package dev.deepwell.wild;

import dev.deepwell.explore.FieldBlock;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameRules;

/** Stable offsets in the observation journal. LUREFIN is an old save ID. */
public final class Ecology {
    private Ecology(){}
    public static final int CARRION=0,ORB=1,LUREFIN=2,WEAVER=3,COOK=4,DRAGON=5,JAW=6,MIST=7;
    public static final int HAMMER=8,TROUT=9,SNARE=10,ROHANA=11,OTTO=12,MONKEY=13,JACK=14,MOUSE=15;
    public static final int BEAR=16,ONI=17,SWARM=18,STINGER=19,HAMA=20,MIZOU=21,GIANT=22;
    public static final int YADONE=23,DAIO=24,SAKA=25,AMA=26,EDU=27,LOCAL=28,FLOCK=29,BATHER=30;

    static boolean byThreads(ServerWorld w,BlockPos origin){
        for(var p:BlockPos.iterateOutwards(origin,3,1,3)){
            var c=w.getChunkManager().getWorldChunk(p.getX()>>4,p.getZ()>>4);
            if(c!=null&&c.getBlockState(p).isOf(dev.deepwell.explore.Catalog.SILK_LINE))return true;
        }
        return false;
    }
    public static void disturb(ServerWorld w,ServerPlayerEntity p,BlockPos flower){
        if(w.getDifficulty()==Difficulty.PEACEFUL||!w.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING)
                ||!w.getBlockState(flower).isOf(dev.deepwell.explore.Catalog.FALSE_BLOOM))return;
        var s=Species.site(SWARM);
        int room=5-w.getEntitiesByType(s.type,new Box(flower).expand(26),Entity::isAlive).size();
        if(room<=0)return;
        int count=0;
        for(var d:Direction.Type.HORIZONTAL){
            var q=flower.offset(d,3).up(2);
            if(s.spawn(w,q,SpawnReason.TRIGGERED) instanceof Hunter h){
                h.setTarget(p);
                if(++count>=Math.min(3,room))break;
            }
        }
        if(count>0){
            FieldBlock.say(p,"swarm");
            w.playSound(null,flower,SoundEvents.ENTITY_BEE_HURT,SoundCategory.HOSTILE,.75f,1.62f);
        }
    }
    /** The settlement only opens for one lured animal. No creature is
     * created by sounding the horn and it never disables the ward globally. */
    public static void lure(ServerWorld w,ServerPlayerEntity p,BlockPos horn) {
        long seed=Surveyor.seed(w);
        Landmark city=Landmark.forCell(seed,new Landform(seed),0,0,Stratum.CITY);
        if(!horn.equals(city.point(-3,1,-28))||w.getDifficulty()==Difficulty.PEACEFUL||
                !w.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING)){
            FieldBlock.say(p,"silent");return;
        }
        var region=new Box(horn).expand(54,24,54);
        Hunter nearest=null;
        double best=48*48;
        for(var e:w.getEntitiesByType(Species.site(MIST).type,region,Entity::isAlive)){
            if(!(e instanceof Hunter h)||h.flight==null)continue;
            if(h.flight.raiding()){FieldBlock.say(p,"busy");return;}
            double d=horn.getSquaredDistance(e.getBlockPos());
            if(d<best && city.v(e.getBlockX(),e.getBlockZ()) < -30){
                nearest=h;best=d;
            }
        }
        if(nearest==null){FieldBlock.say(p,"silent");return;}
        nearest.flight.invite(city.point(0,2,-19));
        w.playSound(null,horn,SoundEvents.GOAT_HORN_SOUNDS.get(2).value(),SoundCategory.BLOCKS,1.7f,.73f);
        for(var other:w.getPlayers())if(horn.getSquaredDistance(other.getBlockPos())<55*55) FieldBlock.say(other,"hunt");
    }
}
