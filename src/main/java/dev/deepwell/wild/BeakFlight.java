package dev.deepwell.wild;

import dev.deepwell.explore.BeakNest;
import dev.deepwell.explore.Catalog;
import java.util.UUID;
import net.minecraft.block.BlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.GameRules;

/** The donor chooses to give a plain nugget. No item-entity scavenging or
 * inventory searches. Vanilla equipment owns the single nugget until it
 * changes hands, including on death, unload and reload. */
final class BeakFlight {
    private final Resident bird;
    private BlockPos home;
    private UUID donor;
    private int left;
    private boolean lifting;
    private int next;
    private int clashAfter;
    BeakFlight(Resident bird){this.bird=bird;}
    private static boolean plain(ItemStack stack){
        if(!stack.isOf(Items.GOLD_NUGGET))return false;
        var one=stack.copy();one.setCount(1);
        return ItemStack.areEqual(one,new ItemStack(Items.GOLD_NUGGET));
    }
    private boolean holds(){
        var held=bird.getMainHandStack();
        return held.getCount()==1&&held.isOf(Items.GOLD_NUGGET);
    }
    private void stop(){
        home=null;donor=null;left=0;lifting=false;
        bird.special(false);
        bird.setVelocity(Vec3d.ZERO);
    }
    private void empty(){
        bird.equipStack(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
        stop();
    }
    private void release(ServerWorld w){
        if(holds()){
            var item=new ItemEntity(w,bird.getX(),bird.getY()+.2,bird.getZ(),bird.getMainHandStack().copy());
            item.setToDefaultPickupDelay();
            if(!w.spawnEntity(item)){left=20;return;}
            empty();
        }else stop();
    }
    private static boolean vacant(BlockState s){
        return s.isOf(Catalog.BEAK_NEST)&&!s.get(BeakNest.GLINT);
    }
    private static Vec3d above(BlockPos p){return Vec3d.ofCenter(p).add(0,.36,0);}
    /** Check both the centre and the wings on the outbound leg. No
     * navigation path is calculated through an inactive neighbour. */
    private boolean clear(ServerWorld w,Vec3d start,Vec3d end){
        if(!HuntingGround.loaded(w,start,end,.51))return false;
        int steps=Math.max(1,(int)Math.ceil(start.distanceTo(end)*2));
        Vec3d step=end.subtract(start).multiply(1.0/steps);
        var box=bird.getBoundingBox().offset(start.subtract(bird.getPos())).stretch(step);
        for(int i=0;i<steps;i++,box=box.offset(step)){
            if(!w.getWorldBorder().contains(box)||!w.isSpaceEmpty(bird,box))return false;
        }
        return true;
    }
    private boolean reachable(ServerWorld w,BlockPos p){
        Vec3d start=bird.getPos(),end=above(p);
        if(clear(w,start,end))return true;
        // A bird following its donor can be below the branch holding the
        // nest. It may rise in open space, then turn towards the nest.
        if(start.y>=end.y)return false;
        var turn=new Vec3d(start.x,end.y,start.z);
        return clear(w,start,turn)&&clear(w,turn,end);
    }
    /** Only on an explicit offer, at most nine already resident chunks. */
    private BlockPos find(ServerWorld w,PlayerEntity p){
        BlockPos result=null;
        int x=bird.getBlockX(),y=bird.getBlockY(),z=bird.getBlockZ();
        int bound=12,nearest=bound*bound+1;
        var pos=new BlockPos.Mutable();
        for(int cx=(x-bound)>>4;cx<=((x+bound)>>4);cx++)for(int cz=(z-bound)>>4;cz<=((z+bound)>>4);cz++){
            var chunk=w.getChunkManager().getWorldChunk(cx,cz);
            if(chunk==null)continue;
            int high=Math.min(cx*16+15,x+bound),far=Math.min(cz*16+15,z+bound);
            for(int u=Math.max(cx*16,x-bound);u<=high;u++)for(int v=Math.max(cz*16,z-bound);v<=far;v++){
                int d=(x-u)*(x-u)+(z-v)*(z-v);
                if(d>=nearest)continue;
                for(int h=-6;h<=6;h++){
                    int dist=d+h*h;
                    if(dist>=nearest)continue;
                    pos.set(u,y+h,v);
                    if(vacant(chunk.getBlockState(pos))&&w.canPlayerModifyAt(p,pos)&&reachable(w,pos)){
                        result=pos.toImmutable();nearest=dist;
                    }
                }
            }
        }
        return result;
    }
    void offer(ServerWorld w,PlayerEntity p,ItemStack held){
        if(home!=null&&holds()){
            if(held.isEmpty()&&p.getUuid().equals(donor)){
                var gold=bird.getMainHandStack().copy();
                empty();p.getInventory().offerOrDrop(gold);
                p.sendMessage(Text.translatable("deepwell.beak.back"),true);
            }else p.sendMessage(Text.translatable("deepwell.beak.busy"),true);
            return;
        }
        if(held.isEmpty()){
            p.sendMessage(Text.translatable("deepwell.beak.ask"),true);return;
        }
        if(!plain(held)){
            p.sendMessage(Text.translatable("deepwell.beak.plain"),true);return;
        }
        if(bird.age<next)return;
        next=bird.age+15;
        if(!bird.getMainHandStack().isEmpty()||!p.canModifyBlocks()||bird.isAiDisabled()
                ||bird.hasVehicle()||bird.isLeashed()||!w.getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING)){
            p.sendMessage(Text.translatable("deepwell.beak.rest"),true);return;
        }
        var nest=find(w,p);
        if(nest==null){p.sendMessage(Text.translatable("deepwell.beak.missing"),true);return;}
        var one=held.copy();one.setCount(1);
        if(!p.isCreative())held.decrement(1);
        bird.equipStack(EquipmentSlot.MAINHAND,one);
        bird.setEquipmentDropChance(EquipmentSlot.MAINHAND,2f);
        bird.getNavigation().stop();
        bird.setVelocity(Vec3d.ZERO);
        bird.special(true);
        lifting=!clear(w,bird.getPos(),above(nest));
        home=nest;donor=p.getUuid();left=160;
        bird.playSound(SoundEvents.ENTITY_PARROT_AMBIENT,.68f,1.32f);
        p.sendMessage(Text.translatable("deepwell.beak.fly"),true);
        FieldJournal.study(p,bird);
    }
    boolean fly(ServerWorld w){
        if(home==null)return false;
        if(!holds()){stop();return false;}
        if(--left<=0||bird.hasVehicle()||bird.isLeashed()||!w.getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING)){
            release(w);return false;
        }
        bird.getNavigation().stop();
        bird.setVelocity(Vec3d.ZERO);
        Vec3d to=above(home).subtract(bird.getPos());
        // Loading the two chunks in a different order is fine. Keep the
        // nugget in the beak for up to eight seconds before dropping it.
        if(to.lengthSquared()>16*16){release(w);return false;}
        if(!HuntingGround.loaded(w,bird.getPos(),above(home),.51))return true;
        var state=w.getBlockState(home);
        if(!vacant(state)){release(w);return false;}
        var giver=w.getPlayerByUuid(donor);
        if(giver==null||!giver.isAlive())return true;
        if(!giver.canModifyBlocks()||!w.canPlayerModifyAt(giver,home)){release(w);return false;}
        if(lifting&&to.y<=.001)lifting=false;
        if(!lifting&&to.lengthSquared()<=.11){
            // No passing a gift through a new wall placed at the landing.
            if(!clear(w,bird.getPos(),above(home)))return true;
            var p=home;
            if(!w.setBlockState(p,state.with(BeakNest.GLINT,true))){release(w);return false;}
            empty();
            bird.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,.76f,1.36f);
            w.spawnParticles(ParticleTypes.END_ROD,p.getX()+.5,p.getY()+.63,p.getZ()+.5,6,.15,.15,.15,.012);
            return true;
        }
        if(lifting)to=new Vec3d(0,to.y,0);
        double speed=Math.min(.18,to.length());
        Vec3d step=to.normalize().multiply(speed);
        bird.getLookControl().lookAt(home.getX()+.5,home.getY()+.86,home.getZ()+.5);
        // A short pause gives the player a chance to look up before it goes.
        if(left>151)return true;
        var sweep=bird.getBoundingBox().stretch(step);
        if(w.getWorldBorder().contains(sweep)&&w.isSpaceEmpty(bird,sweep)){
            bird.move(MovementType.SELF,step);
            if((bird.age&3)==0)w.spawnParticles(ParticleTypes.WAX_ON,
                    bird.getX(),bird.getEyeY(),bird.getZ(),1,.07,.07,.07,.01);
        }
        return true;
    }
    private boolean male(){return (bird.getUuid().getLeastSignificantBits()&1L)==0;}
    private boolean free(){return male()&&home==null&&bird.isAlive()&&bird.age>=clashAfter&&
            !bird.isAiDisabled()&&!bird.hasVehicle()&&!bird.isLeashed()&&!bird.isTouchingWater();}
    /** Rare bill-to-bill strikes. A sound and sparks only, never fire blocks
     * or damage to nearby delvers. Each pair is considered from one side. */
    void observe(ServerWorld w,int time){
        if(time%40!=0||!free())return;
        for(var peer:w.getEntitiesByClass(Resident.class,bird.getBoundingBox().expand(1.8),
                e->e.getId()>bird.getId()&&e.beak!=null&&e.beak.free())){
            if(bird.squaredDistanceTo(peer)>3.24||!bird.canSee(peer))continue;
            clashAfter=bird.age+240;peer.beak.clashAfter=peer.age+240;
            bird.getLookControl().lookAt(peer);peer.getLookControl().lookAt(bird);
            Vec3d mid=bird.getEyePos().add(peer.getEyePos()).multiply(.5);
            w.spawnParticles(ParticleTypes.ELECTRIC_SPARK,mid.x,mid.y,mid.z,12,.08,.06,.08,.16);
            bird.playSound(SoundEvents.ITEM_FLINTANDSTEEL_USE,.72f,1.25f);
            return;
        }
    }
    void write(NbtCompound tag){
        if(home==null||!holds())return;
        tag.putLong("BeakNest",home.asLong());
        tag.putUuid("BeakDonor",donor);
        tag.putInt("BeakFlight",left);
        tag.putBoolean("BeakRising",lifting);
    }
    void read(NbtCompound tag){
        bird.special(false);
        if(!holds()||!tag.containsUuid("BeakDonor")||!tag.contains("BeakNest",NbtElement.LONG_TYPE)
                ||!plain(bird.getMainHandStack()))return;
        home=BlockPos.fromLong(tag.getLong("BeakNest"));
        donor=tag.getUuid("BeakDonor");
        left=MathHelper.clamp(tag.getInt("BeakFlight"),1,160);
        lifting=tag.getBoolean("BeakRising");
        bird.special(true);
    }
}
