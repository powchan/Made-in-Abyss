package dev.deepwell.wild;

import dev.deepwell.explore.VillageBook;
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

/** An opt-in challenge in the rotunda. The pressure suit is the target.
 * It vents after each pulse and a direct attack can then damage its shell.
 * No bystander can be struck. No persistent hostile mob or terrain edits. */
final class PressureBout {
    private final ServerBossBar bar=new ServerBossBar(label("trial.bar"),BossBar.Color.BLUE,BossBar.Style.NOTCHED_10);
    private final UUID visitor,life;
    private int age,round,slash,move,delay=20;
    private float shell=60;
    private Vec3d point=Vec3d.ZERO;
    private PressureBout(ServerPlayerEntity p){
        visitor=p.getUuid();life=VillageBook.identity(p);bar.addPlayer(p);
    }
    boolean fighter(ServerPlayerEntity p){return visitor.equals(p.getUuid())&&life.equals(VillageBook.identity(p));}
    static boolean begin(Resident npc,ServerPlayerEntity p){
        if(npc.shape()!=8||!WhitePost.here(npc,p)||p.isCreative()||VillageBook.of(p).research()!=0)return false;
        if(npc.bout!=null){say(p,"trial.busy");return false;}
        npc.bout=new PressureBout(p);say(p,"trial.start");return true;
    }
    void end(Resident npc,ServerWorld w,boolean victory){
        if(npc.bout!=this)return;
        npc.bout=null;npc.special(false);
        var p=w.getServer().getPlayerManager().getPlayer(visitor);
        bar.clearPlayers();
        if(victory&&p!=null&&eligible(npc,p,w))WhitePost.win(p,2);
    }
    private boolean eligible(Resident npc,ServerPlayerEntity p,ServerWorld w){
        return p.isAlive()&&!p.isRemoved()&&!p.isSpectator()&&!p.isCreative()&&p.getWorld()==w&&fighter(p)
                &&npc.getWorld()==w&&npc.isAlive()&&npc.squaredDistanceTo(p)<=100
                &&WhitePost.near(WhitePost.site(w,true),p.getBlockPos(),9,5);
    }
    void hit(Resident npc,ServerPlayerEntity p,float amount){
        var w=p.getServerWorld();
        if(npc.bout!=this||!eligible(npc,p,w)||amount<=0||!Float.isFinite(amount))return;
        if(!npc.special()){
            if(age%5==0)p.sendMessage(label("trial.wait"),true);
            return;
        }
        if(age<slash||!npc.canSee(p))return;
        slash=age+8;shell=Math.max(0,shell-Math.min(9,amount));
        bar.setPercent(shell/60);
        npc.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_BREAK,.7f,.8f+shell/100);
        w.spawnParticles(ParticleTypes.CRIT,npc.getX(),npc.getEyeY(),npc.getZ(),8,.35,.24,.35,.14);
        if(shell<=0)end(npc,w,true);
    }
    private static double cross(Vec3d a,Vec3d b){return a.x*b.z-a.z*b.x;}
    private void mark(ServerWorld w,Resident npc){
        var c=npc.getPos();var dir=point.subtract(c).multiply(1,0,1).normalize();
        if(dir.lengthSquared()<.01)dir=new Vec3d(0,0,1);
        if(move==0){
            for(int i=-12;i<=12;i++){
                var at=c.add(dir.multiply(i*.61));
                w.spawnParticles(ParticleTypes.END_ROD,at.x,c.y+.16,at.z,1,.04,.01,.04,0);
            }
        }else{
            var centre=move==1?point:c;
            double radius=move==1?2.35:4.5;
            for(int i=0;i<24;i++){
                double theta=i*Math.PI/12;
                w.spawnParticles(move==1?ParticleTypes.FLAME:ParticleTypes.SOUL_FIRE_FLAME,
                        centre.x+radius*Math.cos(theta),c.y+.2,centre.z+radius*Math.sin(theta),1,.03,.02,.03,0);
            }
        }
    }
    private boolean exposed(Resident npc,ServerPlayerEntity p){
        var c=npc.getPos();
        if(!npc.canSee(p))return false;
        if(move==1)return p.getPos().subtract(point).horizontalLengthSquared()<2.35*2.35;
        if(move==2)return p.getPos().subtract(c).horizontalLengthSquared()>4.5*4.5;
        var dir=point.subtract(c).multiply(1,0,1).normalize();
        if(dir.lengthSquared()<.01)dir=new Vec3d(0,0,1);
        return Math.abs(cross(dir,p.getPos().subtract(c)))<1.14;
    }
    void tick(ServerWorld w,Resident npc){
        var p=w.getServer().getPlayerManager().getPlayer(visitor);
        if(p==null||!eligible(npc,p,w)||++age>2400||p.getHealth()<=4){
            if(p!=null&&p.getWorld()==w)say(p,"trial.stop");
            end(npc,w,false);return;
        }
        if(--delay>0){
            if(!npc.special()&&round>0&&delay%5==0)mark(w,npc);
            return;
        }
        if(npc.special()||round==0){
            npc.special(false);point=p.getPos();move=round++%3;
            delay=shell<=20?26:38;
            npc.playSound(SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE,.54f,.67f+.32f*move);
            bar.setName(label("trial.move."+move));bar.setColor(BossBar.Color.RED);
            p.sendMessage(label("trial.move."+move),true);mark(w,npc);
            return;
        }
        if(exposed(npc,p)){
            float damage=shell<=20?6:4;
            if(p.getHealth()<=damage+1&&!p.isBlocking()){
                say(p,"trial.stop");end(npc,w,false);return;
            }
            p.damage(npc.getDamageSources().mobAttack(npc),Math.min(damage,p.getHealth()-1));
        }
        w.spawnParticles(ParticleTypes.CLOUD,npc.getX(),npc.getEyeY(),npc.getZ(),25,.7,.4,.7,.06);
        npc.playSound(SoundEvents.BLOCK_AMETHYST_CLUSTER_HIT,.98f,.71f);
        npc.special(true);delay=shell<=20?41:54;
        bar.setName(label("trial.exposed"));bar.setColor(BossBar.Color.WHITE);
        p.sendMessage(label("trial.exposed"),true);
    }
}
