package dev.deepwell.explore;

import dev.deepwell.Deepwell;
import java.util.*;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import static dev.deepwell.explore.ChoiceBoard.label;
import static dev.deepwell.explore.VillageLives.*;

/** The injured guest receives only what was actually paid. No reward for
 * dealing damage, healing it, disconnecting, dying or resetting the actor. */
public final class Reparation {
    private final Folio owner;
    private final Map<UUID,LinkedHashMap<UUID,Integer>> claims=new HashMap<>();
    private final Map<UUID,Integer> paid=new HashMap<>();
    private static final UUID VILLAGE=new UUID(0,0);
    private static final int LIMIT=4096;
    private static final Map<ServerPlayerEntity,Integer> STRUCK=new WeakHashMap<>();
    private static final Map<ServerPlayerEntity,Integer> LABOUR=new WeakHashMap<>();
    Reparation(Folio owner){this.owner=owner;}
    public static Reparation get(ServerWorld w){return VillageBook.get(w).accounts;}
    // The mender's own reserve. Only actual settlements paid to the
    // village replenish it. Neither an apology nor sweeping creates pearls.
    private int purse=6;
    private long boundUntil;
    public int purse(){return purse;}
    public boolean bound(ServerWorld world){return world.getTime()<boundUntil;}
    public static int snag(ItemStack shears){
        return shears.isOf(Items.SHEARS)&&shears.isDamageable()&&shears.getDamage()*4>=shears.getMaxDamage()*3
            ?ItemTrail.restitution(shears):0;
    }
    public boolean lend(ServerPlayerEntity p,dev.deepwell.wild.Resident weaver,ItemStack expected){
        var w=p.getServerWorld();var shears=p.getMainHandStack();
        if(weaver.shape()!=11||weaver.getWorld()!=w||!weaver.isAlive()||weaver.isRemoved()||p.squaredDistanceTo(weaver)>36||
            get(w)!=this||!inside(w,p.getBlockPos())||!inside(w,weaver.getBlockPos())||!p.isAlive()||p.isCreative()
            ||p.isSpectator()||!ItemStack.areEqual(shears,expected)||!shears.isOf(Items.SHEARS)||
            !shears.isDamageable()||shears.getCount()!=1||bound(w)||!dev.deepwell.ruins.SiteUse.settled(p))return false;
        int loss=snag(shears);
        int wear=loss>0?6:2;
        if(shears.getMaxDamage()-shears.getDamage()<=wear){say(p,"loan.last");return false;}
        if(purse<loss){say(p,"loan.empty");return false;}
        var silk=new ItemStack(Catalog.SILK);
        if(!room(p,silk,0))return false;
        ItemTrail.inscribe(p,shears);
        shears.setDamage(shears.getDamage()+wear);
        ItemTrail.touch(p,shears);
        p.getInventory().offerOrDrop(silk);p.getInventory().markDirty();
        if(loss==0)say(p,"loan.thanks");
        else{
            // Mark this pair of shears before paying. Lending them again
            // cannot cause another payout, even via a different account.
            ItemTrail.snagged(shears);
            purse-=loss;
            boundUntil=w.getTime()+24000;
            weaver.bindFingers();
            var account=weaver.getUuid();
            add(account,p.getUuid(),loss);settle(account,loss);
            trace(w,weaver.getBlockPos(),p);
            say(p,"loan.paid",loss);
        }
        return true;
    }
    public int owed(UUID id){
        var row=claims.get(id);if(row==null)return 0;
        int total=0;for(int amount:row.values())total+=amount;
        return total;
    }
    public int credit(UUID id){return paid.getOrDefault(id,0);}
    public int add(UUID offender,UUID injured,int amount){
        int current=owed(offender);
        if(amount<=0||current>=LIMIT||offender.equals(injured))return current;
        int accepted=Math.min(LIMIT-current,amount);
        claims.computeIfAbsent(offender,k->new LinkedHashMap<>()).merge(injured==null?VILLAGE:injured,accepted,Integer::sum);
        owner.markDirty();
        return current+accepted;
    }
    public boolean personal(UUID id){
        var row=claims.get(id);
        return row!=null&&(row.size()>1||!row.containsKey(VILLAGE));
    }
    public void settle(UUID id,int amount){settle(id,amount,false);}
    public void settle(UUID id,int amount,boolean paidIn){
        var row=claims.get(id);
        if(row==null||amount<=0)return;
        var it=row.entrySet().iterator();
        while(amount>0&&it.hasNext()){
            var bill=it.next();
            int count=Math.min(amount,bill.getValue());
            if(paidIn&&bill.getKey().equals(VILLAGE))purse=Math.min(6,purse+count);
            if(!bill.getKey().equals(VILLAGE))
                paid.merge(bill.getKey(),count,(a,b)->(int)Math.min(Integer.MAX_VALUE,(long)a+b));
            if(count==bill.getValue())it.remove();
            else bill.setValue(bill.getValue()-count);
            amount-=count;
        }
        if(row.isEmpty())claims.remove(id);
        owner.markDirty();
    }
    public int collect(ServerPlayerEntity p){
        var id=p.getUuid();
        if(!inside(p.getServerWorld(),p.getBlockPos())||p.isCreative()||p.isSpectator())return 0;
        int total=credit(id),portion=Math.min(total,64);
        if(portion==0||!room(p,new ItemStack(Catalog.PEARL,portion),0))return 0;
        if(total==portion)paid.remove(id);else paid.put(id,total-portion);
        owner.markDirty();
        p.getInventory().offerOrDrop(new ItemStack(Catalog.PEARL,portion));
        say(p,"collect",portion);return portion;
    }
    public void labour(ServerPlayerEntity p){
        if(!resident(p)||!inside(p.getServerWorld(),p.getBlockPos())||p.isCreative()||p.isSpectator()
                ||owed(p.getUuid())<=0)return;
        // A dismantled marketplace cannot lock a resident into their role.
        // Work may pay the village. It can never mint credit for another account.
        var row=claims.get(p.getUuid());
        int due=row.getOrDefault(VILLAGE,0);
        if(due==0){if(p.age%80==0)say(p,"visitorDue");return;}
        int done=LABOUR.getOrDefault(p,0)+1;
        if(done<400){
            LABOUR.put(p,done);
            if(done%100==0)p.sendMessage(label("sweep",(400-done)/20),true);
            return;
        }
        LABOUR.remove(p);
        if(due==1)row.remove(VILLAGE);else row.put(VILLAGE,due-1);
        if(row.isEmpty())claims.remove(p.getUuid());
        owner.markDirty();say(p,"swept",owed(p.getUuid()));
    }
    public static void pause(ServerPlayerEntity p){LABOUR.remove(p);}
    public static void observe(ServerPlayerEntity victim){
        if(victim.getAttacker()==null||victim.age-victim.getLastAttackedTime()>1)return;
        var hit=victim.getRecentDamageSource();
        if(hit!=null&&hit.getAttacker()==victim.getAttacker())injury(victim,hit,false);
    }
    public static void injury(ServerPlayerEntity victim,DamageSource src,boolean died){
        var w=victim.getServerWorld();
        if(!(src.getAttacker() instanceof ServerPlayerEntity p)||p==victim||p.getWorld()!=w||p.isCreative()||p.isSpectator()
                ||victim.isCreative()||victim.isSpectator()||!inside(w,victim.getBlockPos())
                ||src.isOf(net.minecraft.entity.damage.DamageTypes.THORNS))return;
        int stamp=victim.getLastAttackedTime();
        if(Objects.equals(STRUCK.put(victim,stamp),stamp))return;
        var ledger=get(w);
        int before=dev.deepwell.ruins.SiteUse.balance(p);
        int charge=died?10:resident(victim)?5:3;
        int now=ledger.add(p.getUuid(),victim.getUuid(),charge);
        if(now==before)return;
        say(p,"harm",victim.getName(),now-before,now);
        say(victim,"dueYou",p.getName(),now-before);
        trace(w,victim.getBlockPos(),p);
    }
    public static void trace(ServerWorld w,BlockPos from,ServerPlayerEntity p){
        var start=net.minecraft.util.math.Vec3d.ofCenter(from);
        var delta=p.getPos().add(0,.6,0).subtract(start);
        if(delta.lengthSquared()>64*64)return;
        for(int i=0;i<11;i++){
            var v=start.add(delta.multiply(i*.1)).add(0,.5*Math.sin(.314*i),0);
            w.spawnParticles(ParticleTypes.SQUID_INK,v.x,v.y,v.z,2,.08,.12,.08,.005);
        }
    }
    public static void desk(ServerPlayerEntity p,BlockPos pos){
        var w=p.getServerWorld();var ledger=get(w);var id=p.getUuid();
        int due=dev.deepwell.ruins.SiteUse.balance(p);
        if(due==0)return;
        ChoiceBoard.open(p,"settle",()->atEye(p,pos),b->{
            b.hint(4,Catalog.PEARL,label("owing",due));
            b.hint(10,Catalog.CURED,label("payHint"));
            if(due<=2&&!ledger.personal(id)&&!VillageBook.of(p).apologised()){
                b.button(13,Items.PAPER,label("sorry"),()->{
                    b.close();
                    if(!atEye(p,pos)||VillageBook.of(p).apologised()||ledger.personal(id)||ledger.owed(id)!=due)return;
                    VillageBook.get(w).apology(id);
                    ledger.settle(id,due);say(p,"accepted");
                });
            }
            b.hint(16,Items.BONE,label("sweeping"));
            if(ledger.credit(id)>0)b.button(22,Catalog.PEARL,label("claim",ledger.credit(id)),()->{b.close();ledger.collect(p);});
        });
    }
    void save(NbtCompound root){
        if(purse!=6)root.putInt("WeaverStock",purse);
        if(boundUntil>0)root.putLong("WeaverRest",boundUntil);
        var entries=new NbtList();
        claims.forEach((from,row)->row.forEach((to,amount)->{
            var tag=new NbtCompound();tag.putUuid("Owes",from);tag.putUuid("To",to);tag.putInt("Due",amount);
            entries.add(tag);
        }));
        paid.forEach((to,amount)->{
            var tag=new NbtCompound();tag.putUuid("To",to);tag.putInt("Paid",amount);entries.add(tag);
        });
        if(!entries.isEmpty())root.put("Reparations",entries);
    }
    void load(NbtCompound root){
        if(root.contains("WeaverStock"))purse=Math.max(0,Math.min(6,root.getInt("WeaverStock")));
        boundUntil=root.getLong("WeaverRest");
        NbtList entries=root.getList("Reparations",NbtElement.COMPOUND_TYPE);
        for(int i=0;i<entries.size();i++){
            var t=entries.getCompound(i);
            if(!t.containsUuid("To"))continue;
            if(t.containsUuid("Owes"))add(t.getUuid("Owes"),t.getUuid("To"),t.getInt("Due"));
            else if(t.getInt("Paid")>0)paid.put(t.getUuid("To"),t.getInt("Paid"));
        }
    }
}
