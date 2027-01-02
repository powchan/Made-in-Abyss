package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.*;
import dev.deepwell.world.Stratum;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import static dev.deepwell.explore.ChoiceBoard.label;
import static dev.deepwell.explore.VillageBook.*;
import static dev.deepwell.explore.VillageLives.say;

/** Ten actual days spent outside camp. The clock runs on eligible server
 * ticks, never on a wall clock, command-set day time or an unloaded world.
 * Returning home, putting on armour and logging out are safe pauses. */
public final class FieldPractice {
    private FieldPractice(){}
    static final int DAY=24000,FINISH=DAY*10+1;
    private static final EquipmentSlot[] ARMOUR={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
    static boolean inField(ServerPlayerEntity p){
        if(!Deepwell.inside(p.getWorld())||Stratum.at(p.getBlockY())!=Stratum.FOREST||p.isCreative()
                ||p.isSpectator()||!p.isAlive()||p.hasVehicle()||p.isSleeping())return false;
        // Equipment changes take effect before the armour attribute is recalculated.
        for(var slot:ARMOUR)if(!p.getEquippedStack(slot).isEmpty())return false;
        var site=WhitePost.site(p.getServerWorld(),false);
        double u=p.getX()-site.cx(),v=p.getZ()-site.cz();
        if(u*u+v*v<34*34)return false;
        var inv=p.getInventory();
        int slots=0;
        for(int i=0;i<inv.size();i++)if(!inv.getStack(i).isEmpty()&&++slots>9)return false;
        return true;
    }
    static void start(ServerPlayerEntity p){
        var l=of(p);
        if(l.training()!=0||p.isCreative())return;
        get(p.getServerWorld()).training(p.getUuid(),1);
        say(p,"practice.begin");
    }
    public static void lesson(ServerPlayerEntity p,int bit){
        Life l=of(p);
        if(l.training()<=0||(l.lessons()&bit)!=0||!inField(p))return;
        get(p.getServerWorld()).lesson(p.getUuid(),bit);
        say(p,"practice.done",label("practice."+bit));
    }
    private static boolean sheltered(ServerPlayerEntity p){
        var w=p.getServerWorld();BlockPos at=p.getBlockPos();
        boolean roof=false;
        for(int h=2;h<=5;h++){
            var cell=at.up(h);
            if(w.getBlockState(cell).isSideSolidFullSquare(w,cell,Direction.DOWN)){roof=true;break;}
        }
        if(!roof)return false;
        for(var cell:BlockPos.iterateOutwards(at,2,1,2)){
            if(w.isChunkLoaded(cell)&&HeatStone.heated(w.getBlockState(cell)))return true;
        }
        return false;
    }
    static void tick(ServerPlayerEntity p,Life l){
        if(l.training()<=0||!inField(p)){
            if(l.training()>0&&(p.age+p.getId())%600==0)p.sendMessage(label("practice.pause"),true);
            return;
        }
        if((l.lessons()&4)==0&&p.isSneaking()&&sheltered(p))lesson(p,4);
        int old=l.training();if(old>=FINISH)return;
        int next=Math.min(FINISH,old+20);
        get(p.getServerWorld()).training(p.getUuid(),next);
        if(next==21)say(p,"practice.start");
        if((next-1)/DAY>(old-1)/DAY)say(p,"practice.night",(next-1)/DAY);
        if((p.age+p.getId())%1200==0)p.sendMessage(label("practice.clock",(next-1)/DAY,((next-1)%DAY)/20),true);
    }
    static void onDeath(ServerPlayerEntity p){
        Life l=of(p);
        if(l.training()>1&&l.training()<FINISH){
            // The training is about survival. A failed outing does not revoke
            // practical lessons, gear, routes or an already-earned certificate.
            get(p.getServerWorld()).training(p.getUuid(),1);
            say(p,"practice.retry");
        }
    }
    static void claim(ServerPlayerEntity p){
        var w=p.getServerWorld();var id=p.getUuid();var l=of(p);
        if(p.isCreative()||p.isSpectator()||l.training()<=0||(l.lessons()&7)!=7)return;
        if((l.lessons()&8)==0){
            get(w).lesson(id,8);
            p.getInventory().offerOrDrop(new ItemStack(Catalog.ROPE,24));
            p.getInventory().offerOrDrop(new ItemStack(Catalog.DRESSING,3));
            say(p,"practice.kit");
        }
        if(l.training()==FINISH){
            get(w).training(id,-1);
            var whistle=new ItemStack(Catalog.WHISTLES.get(2));
            ItemTrail.touch(p,whistle);p.getInventory().offerOrDrop(whistle);
            say(p,"practice.graduate");
        }
    }
    static int whistle(ServerPlayerEntity p){
        int rank=0;
        var inv=p.getInventory();
        for(int i=0;i<inv.size();i++){
            var stack=inv.getStack(i);
            if(stack.getItem() instanceof WhistleItem w && (w.rank<4||WhistleItem.recognizes(stack,p)))
                rank=Math.max(rank,w.rank+1);
        }
        return rank;
    }
    static int advice(ServerPlayerEntity p){
        if(of(p).lost(VOICE))return 5;
        int places=Folio.get(p.getServerWorld()).visited(p.getUuid());
        if((places&(1<<Stratum.CITY.ordinal()|1<<Stratum.VORTEX.ordinal()))!=0)return 4;
        if((places&(1<<Stratum.SEA.ordinal()))!=0)return 3;
        if((places&~3)!=0)return 2;
        if((of(p).lessons()&16)!=0)return 1;
        return 0;
    }
    static void show(Resident npc,ServerPlayerEntity p){
        Life l=of(p);
        say(p,l.training()<0?"practice.back":l.training()==0?"practice.greet":"practice.hint");
        ChoiceBoard.open(p,"name.7",()->WhitePost.here(npc,p),b->{
            int ticks=l.training()<0?FINISH-1:Math.max(0,l.training()-1);
            b.hint(4,Items.CLOCK,label("practice.clock",ticks/DAY,(ticks%DAY)/20));
            b.hint(8,Items.CHEST,label("practice.rule"));
            for(int i=0;i<3;i++){
                int bit=1<<i;
                b.hint(11+2*i,i==0?Items.GLASS_BOTTLE:i==1?Items.BOWL:Items.CAMPFIRE,
                        label((l.lessons()&bit)==0?"practice.todo":"practice.done",label("practice."+bit)));
            }
            b.hint(22,Items.OAK_SIGN,label("practice.warn"));
            int rank=whistle(p);
            b.hint(0,rank==0?Items.STRING:Catalog.WHISTLES.get(rank-1),label("spar.rank."+rank));
            b.hint(1,Items.MAP,label("spar.advice."+advice(p)));
            b.button(19,Items.WOODEN_SWORD,label((l.lessons()&16)==0?"spar.try":"spar.again"),()->{
                b.close();
                Footwork.begin(npc,p);
            });
            b.hint(25,Items.SHIELD,label("spar.rule"));
            if(l.training()==0)b.button(31,Items.FEATHER,label("practice.apply"),()->{b.close();start(p);});
            else if(l.training()>0&&(l.lessons()&7)==7&&((l.lessons()&8)==0||l.training()==FINISH))
                b.button(31,l.training()==FINISH?Catalog.WHISTLES.get(2):Catalog.DRESSING,label("practice.collect"),()->{b.close();claim(p);});
            else b.hint(31,Items.SPYGLASS,label(l.training()<0?"practice.back":"practice.hint"));
        });
    }
}
