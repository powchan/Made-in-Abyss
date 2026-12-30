package dev.deepwell.field;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.FieldBlock;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.wild.Ecology;
import dev.deepwell.world.*;
import net.minecraft.block.Blocks;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.*;
import net.minecraft.world.Difficulty;
import static java.lang.Math.*;

/**
 * Exposure follows the traveller. No scans over all vents, flowers or webs in
 * the world. The storm samples the player's column and up to nine loaded vent blocks. The storm
 * clock is based on saved game time, so all members of a party see the same rain.
 */
public final class ExpeditionWeather {
    private int silk,trap,nextScent,nextSwarm,storm,resonance,grace;
    private boolean inCover,windy,wading,blood;
    final Inversion inversion=new Inversion();

    // A brief headwind along the exposed spans. A player can crouch or
    // turn across it. We never add velocity or pull someone off a ledge.
    void gust(ServerWorld w,ServerPlayerEntity p,BlockPos pos,long now){
        int phase=(int)Math.floorMod(now,360);
        if(phase>=125||pos.getY()<109||pos.getY()>142||p.hasVehicle()||p.isClimbing()
                ||p.isTouchingWater()||p.getAbilities().flying){
            windy=false;return;
        }
        long seed=Surveyor.seed(w);
        var land=new Landform(seed);
        var s=Landmark.forCell(seed,land,0,0,Stratum.FOREST);
        int u=s.u(pos.getX(),pos.getZ()),v=s.v(pos.getX(),pos.getZ());
        BlockPos flag;
        int dx,dz;
        if(abs(u)<=3&&v>=-43&&v<=-21&&pos.getY()>=s.y()+1&&pos.getY()<=s.y()+5){
            flag=s.point(2,3,-42);
            dx=s.dx();dz=s.dz();
        }else{
            var a=Transect.frame(seed,land,Stratum.FOREST);
            u=a.u(pos.getX(),pos.getZ());v=a.v(pos.getX(),pos.getZ());
            if(u<28||u>45||abs(v+54-(u-20)/5)>3||pos.getY()>119){
                windy=false;return;
            }
            flag=a.point(47,117,-51);dx=a.dz();dz=-a.dx();
        }
        var chunk=w.getChunkManager().getWorldChunk(flag.getX()>>4,flag.getZ()>>4);
        if(chunk==null||!chunk.getBlockState(flag).isOf(Catalog.STONE_LIGHT)){
            windy=false;return;
        }
        if(!windy){
            windy=true;
            FieldBlock.say(p,"gust");
            w.playSound(null,pos,SoundEvents.ENTITY_PHANTOM_FLAP,SoundCategory.WEATHER,.6f,.5f);
        }
        if(p.age%10==0)w.spawnParticles(ParticleTypes.CLOUD,
                p.getX()+dx*2.8+w.random.nextDouble()-.5,p.getY()+.68+w.random.nextDouble(),p.getZ()+dz*2.8,
                0,-dx,.04,-dz,phase<40?.13:.36);
        if(phase<40||p.isSneaking()||w.getDifficulty()==Difficulty.PEACEFUL)return;
        // Face the horizontal wind using the latest player input. The head's
        // interpolated rotation can lag a turn, and looking down at one's feet
        // should not by itself cancel a headwind.
        var look=Vec3d.fromPolar(0,p.getYaw());
        if(look.x*dx+look.z*dz>.42)
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,9,0,false,false,false));
    }
    public static int weather(long ticks) {
        long phase=Math.floorMod(ticks,3200L);
        return phase<180?1:phase<460?2:0;
    }
    public static int ironRain(ServerWorld w,BlockPos pos) {
        return intensity(w,pos,w.getTime());
    }
    public static int intensity(ServerWorld w,BlockPos pos,long now){
        if(!Deepwell.inside(w)||pos.getY()<-239||pos.getY()>-205)return 0;
        int level=weather(now);
        if(level==0)return 0;
        long seed=Surveyor.seed(w);
        Landmark a=Transect.frame(seed,new Landform(seed),Stratum.CITY);
        int u=a.u(pos.getX(),pos.getZ())-60,v=a.v(pos.getX(),pos.getZ())+5;
        if(abs(u)>25||abs(v)>25||u*u+v*v>25*25)return 0;
        // An old chunk on the same coordinates is not a spring. Read
        // only already loaded vents, never request a chunk from a tick.
        for(int x=65;x<=67;x++)for(int z=-9;z<=-7;z++){
            var vent=a.point(x,-226,z);
            var c=w.getChunkManager().getWorldChunk(vent.getX()>>4,vent.getZ()>>4);
            if(c!=null && c.getBlockState(vent).isOf(Catalog.STEAM))return level;
        }
        return 0;
    }
    public static boolean covered(ServerWorld w,BlockPos pos) {
        var c=w.getChunkManager().getWorldChunk(pos.getX()>>4,pos.getZ()>>4);
        if(c==null)return true;
        for(int y=2;y<=12;y++){
            BlockPos roof=pos.up(y);
            var state=c.getBlockState(roof);
            if(state.isSideSolidFullSquare(w,roof,Direction.UP)
                    ||state.isSideSolidFullSquare(w,roof,Direction.DOWN))return true;
        }
        return false;
    }
    void rain(ServerWorld w,ServerPlayerEntity p,BlockPos feet,long now){
        int state=intensity(w,feet,now);
        if(state==0){
            if(storm!=0)FieldBlock.say(p,"clear");
            storm=0;inCover=false;return;
        }
        if(storm==0){FieldBlock.say(p,"iron");grace=p.age+100;}
        storm=state;
        boolean safe=dev.deepwell.explore.RelicItem.sheltered(p)||covered(w,feet);
        if(!inCover&&safe)FieldBlock.say(p,"shelter");
        inCover=safe;
        boolean heavy=state==2;
        if(p.age%20==0)w.playSound(null,feet.up(safe?5:2),SoundEvents.BLOCK_LAVA_EXTINGUISH,
                SoundCategory.WEATHER,safe?.15f:heavy?.62f:.22f,safe?.57f:1.26f);
        if(safe)return;
        int sparks=heavy?6:1;
        for(int i=0;i<sparks;i++){
            double x=p.getX()+w.random.nextDouble()*10-5,z=p.getZ()+w.random.nextDouble()*10-5;
            w.spawnParticles(ParticleTypes.FLAME,x,p.getY()+6,z,0,.06,heavy?-.77:-.36,.01,.58);
            if(heavy)w.spawnParticles(ParticleTypes.LAVA,x,p.getY()+.2,z,1,.04,.02,.04,.01);
        }
        if(heavy&&p.age>=grace&&p.age%40==0&&w.getDifficulty()!=Difficulty.PEACEFUL&&
                !p.hasStatusEffect(StatusEffects.FIRE_RESISTANCE)&&!p.isTouchingWater())
            p.damage(p.getDamageSources().inFire(),dev.deepwell.depth.Gear.ironDamage(p));
    }
    private void echo(ServerWorld w,ServerPlayerEntity p){
        if(p.age<resonance)return;
        resonance=p.age+420;
        FieldBlock.say(p,"vent_echo");
        Vec3d ahead=p.getRotationVec(1).multiply(-3,0,-3);
        w.playSound(null,p.getX()+ahead.x,p.getY(),p.getZ()+ahead.z,
                SoundEvents.BLOCK_STONE_STEP,SoundCategory.AMBIENT,.8f,.48f);
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA,dev.deepwell.depth.Gear.echoTicks(p),0,false,false,false));
    }
    public void tick(ServerPlayerEntity p,Stratum layer) {
        if(p.age%5!=0)return;
        ServerWorld w=p.getServerWorld();
        BlockPos pos=p.getBlockPos();
        var feet=w.getBlockState(pos);
        var below=w.getBlockState(pos.down());
        boolean normal=w.getDifficulty()!=Difficulty.PEACEFUL;
        if(layer==Stratum.FOREST)gust(w,p,pos,w.getTime());
        else windy=false;
        if(layer==Stratum.CITY)rain(w,p,pos,w.getTime());
        else{storm=0;inCover=false;}

        if(feet.isOf(Catalog.SILK_LINE)&&layer==Stratum.RIM&&!p.isSneaking()){
            if(silk==0)FieldBlock.say(p,"silk");
            silk=15;
            if(dev.deepwell.depth.Gear.worn(p)!=Stratum.RIM)
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,12,0,false,false,false));
        }else silk=max(0,silk-5);

        if(below.isOf(Catalog.PITCHER)&&layer==Stratum.FAULT){
            if(trap==0)FieldBlock.say(p,"pitcher");
            trap+=5;
            if(normal){
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,14,dev.deepwell.depth.Gear.worn(p)==Stratum.FAULT?0:trap<30?1:2,false,false,false));
                if(trap>=60&&trap%40==20)p.damage(p.getDamageSources().magic(),2);
            }
        }else trap=0;

        boolean inPool=layer==Stratum.CITY&&feet.isOf(Catalog.MIMIC);
        if(inPool&&!wading)FieldBlock.say(p,"still");
        wading=inPool;

        if((layer==Stratum.GOBLETS||layer==Stratum.CITY)&&feet.isOf(Catalog.FALSE_BLOOM)&&p.age>=nextSwarm){
            nextSwarm=p.age+480;
            if(normal)Ecology.disturb(w,p,pos);
        }
        if(layer==Stratum.VORTEX){
            if(p.age%60==0){
                boolean noticed=dev.deepwell.wild.TideFlock.gather(w,p);
                if(noticed&&!blood)FieldBlock.say(p,"birds");
                blood=noticed;
            }
            inversion.tick(w,p,pos);
            if(!inversion.inside()&&below.isOf(Catalog.ORGAN))echo(w,p);
        }else blood=false;
        if(p.age>=nextScent && (layer==Stratum.FAULT||layer==Stratum.SEA)){
            nextScent=p.age+35;
            long seed=Surveyor.seed(w);
            var a=Transect.frame(seed,new Landform(seed),layer);
            int x=pos.getX(),z=pos.getZ();
            int u=a.u(x,z),v=a.v(x,z);
            if(layer==Stratum.SEA && abs(pos.getY()+169)<6 && hypot(u-68,v)<17){
                FieldBlock.say(p,"smell");nextScent=p.age+520;
            }else if(layer==Stratum.FAULT && abs(pos.getY()-Transect.passY(u))<7 &&
                    (abs(u-25)<=5||abs(u+15)<=5) && abs(v-Transect.passV(u))<=11){
                FieldBlock.say(p,"nectar");nextScent=p.age+500;
            }
        }
    }
}
