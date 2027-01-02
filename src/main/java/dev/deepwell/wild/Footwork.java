package dev.deepwell.wild;

import dev.deepwell.explore.*;
import java.util.UUID;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

import static dev.deepwell.explore.ChoiceBoard.label;
import static dev.deepwell.explore.VillageLives.say;

/** A lesson in reading a warning. No damage source, equipment damage,
 * slowness or knockback. This can be practised in the old station too. */
final class Footwork {
    private final UUID account,explorer;
    private final ServerBossBar bar;
    private int age,turn,left=28;
    private Vec3d line;
    private Footwork(ServerPlayerEntity p){
        account=p.getUuid();explorer=VillageBook.identity(p);
        bar=new ServerBossBar(label("spar.ready"),BossBar.Color.WHITE,BossBar.Style.NOTCHED_6);
        bar.addPlayer(p);
    }
    boolean fighter(ServerPlayerEntity p){
        return p.getUuid().equals(account)&&VillageBook.identity(p).equals(explorer);
    }
    private boolean valid(Resident npc,ServerPlayerEntity p){
        return fighter(p)&&npc.isAlive()&&!npc.isRemoved()&&p.getWorld()==npc.getWorld()&&p.isAlive()
            &&!p.isCreative()&&!p.isSpectator()&&!p.isRemoved()&&!p.hasVehicle()
            &&npc.squaredDistanceTo(p)<=100&&Math.abs(npc.getY()-p.getY())<2.4;
    }
    static boolean begin(Resident npc,ServerPlayerEntity p){
        if(npc.shape()!=7||p.isCreative()||p.hasVehicle()||!WhitePost.here(npc,p))return false;
        if(npc.lesson!=null){say(p,"spar.other");return false;}
        npc.lesson=new Footwork(p);
        say(p,"spar.start");return true;
    }
    void end(Resident npc){
        if(npc.lesson!=this)return;
        bar.clearPlayers();npc.lesson=null;npc.special(false);
    }
    void touch(Resident npc,ServerPlayerEntity p){
        if(!valid(npc,p)||!npc.canSee(p)||npc.squaredDistanceTo(p)>14)return;
        if(!npc.special()){
            if(age%4==0)p.sendMessage(label("spar.notYet"),true);
            return;
        }
        var w=p.getServerWorld();
        npc.special(false);
        w.spawnParticles(ParticleTypes.HAPPY_VILLAGER,npc.getX(),npc.getEyeY()+.1,npc.getZ(),9,.27,.18,.27,0);
        npc.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,.6f,1.1f);
        if(++turn==3){
            VillageBook.get(w).lesson(account,16);say(p,"spar.done");
            end(npc);
        }else{
            bar.setName(label("spar.good",turn));bar.setColor(BossBar.Color.WHITE);
            line=null;left=24;
        }
    }
    private void mark(Resident npc,ServerWorld w){
        var at=npc.getPos().add(0,.17,0);
        for(int i=0;i<24;i++){
            double angle=i*Math.PI/12;
            double r=turn==0?3.3:1.95;
            var point=turn==2?at.add(line.multiply((i-8)*.42)):at.add(r*Math.cos(angle),0,r*Math.sin(angle));
            w.spawnParticles(turn==1?ParticleTypes.SOUL_FIRE_FLAME:ParticleTypes.END_ROD,point.x,point.y,point.z,1,.015,.01,.015,0);
        }
    }
    private boolean answer(Resident npc,ServerPlayerEntity p){
        var offset=p.getPos().subtract(npc.getPos());
        return npc.canSee(p)&&switch(turn){
            case 0->offset.horizontalLengthSquared()>3.3*3.3;
            case 1->offset.horizontalLengthSquared()<1.95*1.95;
            default->Math.abs(line.x*offset.z-line.z*offset.x)>1.3;
        };
    }
    void tick(ServerWorld w,Resident npc){
        var p=w.getServer().getPlayerManager().getPlayer(account);
        if(p==null||!valid(npc,p)||++age>1800){
            if(p!=null&&p.getWorld()==w)say(p,"spar.stop");
            end(npc);return;
        }
        if(age%4==0)npc.getLookControl().lookAt(p,50,45);
        if(--left>0){
            if(line!=null&&!npc.special()&&left%7==0)mark(npc,w);
            return;
        }
        if(line==null){
            line=p.getPos().subtract(npc.getPos()).multiply(1,0,1).normalize();
            if(line.lengthSquared()<.01)line=new Vec3d(1,0,0);
            left=54;
            bar.setColor(BossBar.Color.YELLOW);bar.setPercent(turn/3f);
            bar.setName(label("spar.move."+turn));p.sendMessage(label("spar.move."+turn),true);
            mark(npc,w);npc.playSound(SoundEvents.BLOCK_WOOD_HIT,.7f,1);
            return;
        }
        if(!npc.special()&&answer(npc,p)){
            npc.special(true);left=50;
            bar.setColor(BossBar.Color.GREEN);bar.setName(label("spar.now"));
            npc.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,.8f,1.4f);
        }else{
            var note=label(npc.special()?"spar.slow":"spar.retry."+turn);
            p.sendMessage(note,true);bar.setName(note);bar.setColor(BossBar.Color.RED);
            npc.special(false);line=null;left=36;
        }
    }
}
