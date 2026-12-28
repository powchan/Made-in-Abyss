package dev.deepwell.explore;

import dev.deepwell.Deepwell;
import dev.deepwell.fauna.Fauna;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.Landform;
import dev.deepwell.world.Stratum;
import dev.deepwell.world.Transect;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * One-way bell. Only the caller needs a named whistle. No radius-based
 * passenger pickup, surface return, or change to anyone's ascent ledger.
 * The hatch stays solid to everyone except the bell and its own riders.
 */
public final class DivingBellEntity extends Entity {
    public static final int WAIT=120, RUN=176;
    private static final int SEATS=4;
    private BlockPos origin;
    private UUID caller;
    private int step;
    public int descent(){return step;}

    public DivingBellEntity(EntityType<? extends DivingBellEntity> type,World world){super(type,world);}
    @Override protected void initDataTracker() {}
    @Override protected void readCustomDataFromNbt(NbtCompound tag) {}
    @Override protected void writeCustomDataToNbt(NbtCompound tag) {}

    @Override protected void updatePassengerPosition(Entity passenger, Entity.PositionUpdater updater){
        int seat=getPassengerList().indexOf(passenger);
        if(seat<0)return;
        double dx=seat==1?-.85:seat==2?.85:0;
        double dz=seat==3?.95:seat==0?-.18:-.28;
        updater.accept(passenger,getX()+dx,getY()+.21,getZ()+dz);
    }

    private static void tell(ServerPlayerEntity p,String key,Object... args){
        p.sendMessage(Text.translatable("deepwell.bell."+key,args),true);
    }
    public static boolean hatch(Entity e){
        return e instanceof DivingBellEntity || e!=null && e.getVehicle() instanceof DivingBellEntity;
    }
    public static boolean intact(ServerWorld w,BlockPos at) {
        if(at.getY()!=-153 || !w.isChunkLoaded(at) || !w.getBlockState(at).isOf(Catalog.CRADLE))return false;
        for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){
            var cell=at.add(dx,0,dz);
            if(!w.isChunkLoaded(cell) || !w.getWorldBorder().contains(cell))return false;
            if((dx!=0||dz!=0)&&!w.getBlockState(cell).isOf(Catalog.HATCH))return false;
            for(int h=1;h<=3;h++)if(!w.isAir(cell.up(h)))return false;
            for(int d=1;d<44;d++)if(!w.isAir(cell.down(d)))return false;
            if(!w.getBlockState(cell.down(44)).isOf(net.minecraft.block.Blocks.WATER)
                    || !w.getBlockState(cell.down(45)).isOf(net.minecraft.block.Blocks.GLASS))return false;
        }
        return true;
    }

    private static DivingBellEntity atDock(ServerWorld w,BlockPos at) {
        // ServerWorld may still be indexing an entity created earlier in
        // this same tick. Check riders too so simultaneous clicks can join.
        for(var other:w.getPlayers())if(other.getVehicle() instanceof DivingBellEntity bell
                &&bell.isAlive()&&at.equals(bell.origin))return bell;
        var active=w.getEntitiesByClass(DivingBellEntity.class,new Box(at).expand(3,46,3),Entity::isAlive);
        return active.isEmpty()?null:active.get(0);
    }
    public static void board(ServerWorld w,ServerPlayerEntity p,BlockPos pos,Hand hand){
        if(hand!=Hand.MAIN_HAND || p.isSpectator() || !p.isAlive() || !Deepwell.inside(w))return;
        long seed=Surveyor.seed(w);
        var at=Transect.frame(seed,new Landform(seed),Stratum.SEA).point(0,-153,72);
        if(pos.getY()!=at.getY()||Math.abs(pos.getX()-at.getX())>1||Math.abs(pos.getZ()-at.getZ())>1){
            FieldBlock.say(p,"blocked");return;
        }
        if(p.hasVehicle()||p.isSneaking()||p.getAbilities().flying||Math.abs(p.getY()-at.getY()-1)>.09){
            tell(p,"board");return;
        }
        var held=p.getMainHandStack();
        var bell=atDock(w,at);
        boolean companion=held.isEmpty();
        if(!companion && !WhistleItem.recognizes(held,p)){FieldBlock.say(p,"owner");return;}
        double dx=Math.abs(p.getX()-.5-at.getX()),dz=Math.abs(p.getZ()-.5-at.getZ());
        if(companion && bell==null){tell(p,"join");return;}
        if(bell!=null){
            if(!companion||bell.age>=WAIT || bell.getPassengerList().size()>=SEATS){
                tell(p,"busy");return;
            }
            if(dx>1.50 || dz>1.50){tell(p,"board");return;}
            if(!bell.add(p)){tell(p,"busy");return;}
            w.playSound(null,at,SoundEvents.BLOCK_CHAIN_PLACE,SoundCategory.BLOCKS,.55f,.46f);
            return;
        }
        if(dx>.38||dz>.38){FieldBlock.say(p,"stand");return;}
        if(!intact(w,at)){FieldBlock.say(p,"blocked");return;}
        bell=new DivingBellEntity(Fauna.DIVING_BELL,w);
        bell.origin=at;
        bell.caller=p.getUuid();
        bell.setPosition(at.getX()+.5,at.getY()+1,at.getZ()+.5);
        if(!w.spawnEntity(bell)||!bell.add(p)){
            bell.discard();tell(p,"busy");return;
        }
        w.playSound(null,at,dev.deepwell.ExpeditionSounds.RESONANCE,SoundCategory.BLOCKS,1.35f,.85f);
        w.spawnParticles(ParticleTypes.END_ROD,p.getX(),p.getY(),p.getZ(),32,.6,.4,.6,.025);
        for(var other:w.getPlayers())if(other!=p && other.squaredDistanceTo(p)<100 && !other.isSpectator())
            tell(other,"invitation");
    }
    private boolean add(ServerPlayerEntity p) {
        if(!p.startRiding(this,true))return false;
        updatePassengerPosition(p);
        p.fallDistance=0;
        tell(p,"wait",(WAIT-age+19)/20,getPassengerList().size(),SEATS);
        return true;
    }

    private void abort(){
        for(var rider:getPassengerList())if(rider instanceof ServerPlayerEntity p){
            tell(p,"abort");
            if(step>0)protect(p);
        }
        discard();
    }
    private static void protect(ServerPlayerEntity p){
        p.fallDistance=0;
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING,200,0,false,false,true));
    }
    @Override public void tick(){
        super.tick();
        if(!(getWorld() instanceof ServerWorld w))return;
        if(origin==null||!hasPassengers()){discard();return;}
        if(age<=WAIT){
            if(getPassengerList().stream().noneMatch(p->p.isAlive()&&p.getUuid().equals(caller))){
                abort();return;
            }
            if(age%20==0 && age<WAIT) {
                w.playSound(null,origin,SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(),SoundCategory.BLOCKS,.47f,.5f+age*.007f);
                for(var rider:getPassengerList())if(rider instanceof ServerPlayerEntity p)
                    tell(p,"wait",(WAIT-age)/20,getPassengerList().size(),SEATS);
            }
            if(age==WAIT){
                if(!intact(w,origin)){abort();return;}
                for(var rider:getPassengerList())if(rider instanceof ServerPlayerEntity p){
                    protect(p);
                    p.addStatusEffect(new StatusEffectInstance(Catalog.DIVING,RUN,0,false,false,true));
                    FieldBlock.say(p,"last");
                }
            }
            return;
        }
        if(step==RUN){
            w.playSound(null,getBlockPos(),SoundEvents.BLOCK_BELL_USE,SoundCategory.BLOCKS,.6f,.6f);
            for(var rider:getPassengerList())if(rider instanceof ServerPlayerEntity p){
                p.fallDistance=0;tell(p,"arrived");
            }
            discard();return;
        }
        // Recheck the next cell ahead of the roof and the lower pool
        // rather than holding tickets, moving blocks, or carving through a build.
        int ahead=1+step/4;
        if(step%4==0)for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){
            var cell=origin.add(dx,-ahead,dz);
            if(!w.isChunkLoaded(cell)||(ahead==44?!w.getBlockState(cell).isOf(net.minecraft.block.Blocks.WATER)
                    ||!w.getBlockState(cell.down()).isOf(net.minecraft.block.Blocks.GLASS):!w.isAir(cell))){
                abort();return;
            }
        }
        for(var rider:getPassengerList())rider.fallDistance=0;
        var fall=new Vec3d(0,-.25,0);
        if(!w.isSpaceEmpty(this,getBoundingBox().stretch(fall))){abort();return;}
        move(MovementType.SELF,fall);
        step++;
        if(Math.abs(getY()-(origin.getY()+1-step*.25))>.001){abort();return;}
        if(step%32==0)w.playSound(null,getBlockPos(),SoundEvents.BLOCK_CONDUIT_AMBIENT_SHORT,
                SoundCategory.BLOCKS,.53f,.55f);
    }
}
