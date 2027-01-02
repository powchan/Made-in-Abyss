package dev.deepwell.wild;

import dev.deepwell.explore.ChoiceBoard;
import dev.deepwell.world.Landmark;
import java.util.WeakHashMap;
import java.util.UUID;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import static dev.deepwell.explore.ChoiceBoard.label;
import static dev.deepwell.explore.VillageLives.say;
import static dev.deepwell.explore.VillageBook.*;

/** Listen from the two old dry inspection galleries in the fifth layer.
 * Nothing custom is written to the world. Both beta.6 and new forts work.
 * Only completed notes survive a reload. No consumption on observation. */
final class Observation {
    private Observation(){}
    private static final int A=32,B=64,PAIR=A|B;
    private record Listening(UUID id,int bit,int age,int duration){}
    private static final WeakHashMap<ServerPlayerEntity,Listening> listeners=new WeakHashMap<>();
    static boolean pair(Life l){return (l.lessons()&PAIR)==PAIR;}
    private static boolean glass(ServerWorld w,Landmark s,int sign,BlockPos p){
        var eye=s.point(sign*12,-2,0);
        return p.getSquaredDistance(s.point(sign*10,-3,0))<=5
            &&w.getChunkManager().getWorldChunk(eye.getX()>>4,eye.getZ()>>4)!=null
            &&w.getBlockState(eye).isOf(Blocks.GLASS);
    }
    static void tick(ServerPlayerEntity p,Life l){
        if(pair(l)||l.research()!=0||p.isCreative()||p.isSpectator()||!p.isAlive()||p.hasVehicle())return;
        if(!p.getMainHandStack().isOf(Items.PAPER)||!p.isSneaking()){
            listeners.remove(p);return;
        }
        var w=p.getServerWorld();var site=WhitePost.site(w,true);
        var here=p.getBlockPos();
        if(p.getBlockY()!=site.y()-3||!WhitePost.near(site,here,13,4)||!WhitePost.intact(w,site))return;
        int bit=glass(w,site,-1,here)?A:glass(w,site,1,here)?B:0;
        if(bit==0||(l.lessons()&bit)!=0)return;
        var old=listeners.get(p);
        int duration=old!=null&&l.id().equals(old.id())&&old.bit()==bit&&p.age-old.age()==20?old.duration()+1:1;
        if(duration<=4){
            listeners.put(p,new Listening(l.id(),bit,p.age,duration));
            p.sendMessage(label("glass.wait",5-duration),true);
            return;
        }
        listeners.remove(p);get(w).lesson(p.getUuid(),bit);
        say(p,bit==A?"glass.a":"glass.b");
        if(pair(l))say(p,"glass.pair");
    }
    static void board(ChoiceBoard b,Resident npc,ServerPlayerEntity p){
        var life=of(p);var site=WhitePost.site(p.getServerWorld(),true);
        b.hint(6,Items.PAPER,label("glass.trace"));
        for(int i=0;i<2;i++){
            boolean done=(life.lessons()&(i==0?A:B))!=0;
            if(done)b.hint(26+i,Items.WRITTEN_BOOK,label(i==0?"glass.a":"glass.b"));
            else b.hint(26+i,Items.GLASS,label("glass.window",site.point(i==0?-10:10,-3,0).toShortString()));
        }
        if(pair(life))b.choose(18,Items.MAP,label("glass.finish"),label("glass.cost"),()->{
            if(!WhitePost.here(npc,p)||p.isCreative()||npc.bout!=null||!life.id().equals(identity(p))
                ||!pair(of(p))||of(p).research()!=0)return;
            get(p.getServerWorld()).research(p.getUuid(),3);
            say(p,"trial.result.3");
        });
    }
}
