package dev.deepwell.field;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.FieldBlock;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.*;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;

/**
 * The sensory disturbance of the seventh layer is distinct from rising.
 * It cannot charge, clear or spend a pass, and never changes input, camera,
 * position or health. The radius and the two ways to keep one's bearings
 * are adaptations for solo and group exploration.
 */
public final class Inversion {
    private int state,guideUntil,after;
    private boolean aware;
    boolean inside(){return state==2;}
    // 0 clear, 1 warning, 2 inside the arc. Require live tissue at the
    // original point in this world. No world lookup outside this altitude.
    public static int zone(ServerWorld w,BlockPos at){
        int h=Transect.spiralY(Whorl.CORE);
        int dy=at.getY()-h;
        if(dy< -7||dy>12||!Deepwell.inside(w))return 0;
        long seed=Surveyor.seed(w);
        var frame=Transect.frame(seed,new Landform(seed),Stratum.VORTEX);
        var node=frame.point(Transect.spiralX(Whorl.CORE),h,Transect.spiralZ(Whorl.CORE));
        int x=at.getX()-node.getX(),z=at.getZ()-node.getZ();
        if(Math.abs(x)>16||Math.abs(z)>16||x*x+z*z>256)return 0;
        var chunk=w.getChunkManager().getWorldChunk(node.getX()>>4,node.getZ()>>4);
        if(chunk==null||!chunk.getBlockState(node).isOf(Catalog.ORGAN))return 0;
        return x*x+z*z<=100?2:1;
    }
    void guide(ServerPlayerEntity listener){
        guideUntil=listener.age+124;
    }
    void tick(ServerWorld w,ServerPlayerEntity player,BlockPos at) {
        int here=zone(w,at);
        if(here==0){
            if(state==2)FieldBlock.say(player,"through");
            state=0;aware=false;return;
        }
        if(state==0) {
            FieldBlock.say(player,"inversion");
            player.playSound(SoundEvents.BLOCK_STONE_STEP,SoundCategory.AMBIENT,.8f,.51f);
        }
        if(here==1){
            if(state==2)FieldBlock.say(player,"through");
            state=1;aware=false;return;
        }
        boolean rope=player.isSneaking()&&player.isHolding(Catalog.ROPE.asItem())&&!w.isAir(at.down());
        boolean guided=player.age<guideUntil;
        boolean held=rope||guided;
        if(state!=here||aware!=held)FieldBlock.say(player,guided?"signal":rope?"grip":"opposite");
        aware=held;state=here;
        if(held)return;
        if(player.age>=after){
            after=player.age+40;
            var dir=player.getRotationVec(1).multiply(-4,0,-4);
            // Private sound: a second climber outside the arc must be
            // able to trust their own bearings and guide the first one.
            player.playSound(SoundEvents.BLOCK_STONE_STEP,SoundCategory.AMBIENT,.91f,.62f);
            w.spawnParticles(ParticleTypes.ASH,player.getX()+dir.x,player.getEyeY(),player.getZ()+dir.z,
                    14,.42,.18,.4,.03);
        }
        if(!player.hasStatusEffect(Catalog.NUMB))
            player.addStatusEffect(new StatusEffectInstance(Catalog.NUMB,24,0,false,false,true));
        if(!player.hasStatusEffect(StatusEffects.DARKNESS))
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS,40,0,false,false,false));
    }
}
