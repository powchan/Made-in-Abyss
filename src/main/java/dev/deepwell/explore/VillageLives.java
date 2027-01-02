package dev.deepwell.explore;

import dev.deepwell.Deepwell;
import dev.deepwell.block.AnchorBlock;
import dev.deepwell.block.ReturnLedger;
import dev.deepwell.field.Expeditions;
import dev.deepwell.ruins.SiteUse;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.*;
import java.util.*;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import static dev.deepwell.explore.ChoiceBoard.label;
import static dev.deepwell.explore.VillageBook.*;

/** The village covenant is not the reversible sixth-layer curse. */
public final class VillageLives {
    private VillageLives(){}
    private static final UUID TAX=UUID.fromString("5c075401-50c9-4c10-9111-a3e156780b82");
    private static final int[] PRICE={16,18,24,18,12};
    // Cache immutable geometry for the one principal village, never a dimension or entity.
    private static final Map<ServerWorld,Landmark> SITES=new WeakHashMap<>();
    private static final Map<ServerPlayerEntity,BlockPos> LAST=new WeakHashMap<>();
    private static final Map<ServerPlayerEntity,Integer> DESK=new WeakHashMap<>();
    public static Landmark village(ServerWorld w){
        return SITES.computeIfAbsent(w,world->{
            long seed=Surveyor.seed(world);
            return Landmark.forCell(seed,new Landform(seed),0,0,Stratum.CITY);
        });
    }
    public static boolean inside(ServerWorld w,BlockPos at){
        if(!Deepwell.inside(w))return false;
        var site=village(w);
        return HollowVillage.indoors(site,at.getX(),at.getY(),at.getZ(),
                at.getY()<site.y()&&dev.deepwell.world.UnderMarket.exists(w,site));
    }
    public static void say(ServerPlayerEntity p,String key,Object...args){
        p.sendMessage(label(key,args).copy().formatted(Formatting.GOLD),false);
    }
    static boolean present(ServerPlayerEntity p,BlockPos at){
        ServerWorld w=p.getServerWorld();
        return p.isAlive()&&!p.isRemoved()&&!p.isSpectator()&&!p.hasVehicle()
                &&inside(w,p.getBlockPos()) && at.getSquaredDistance(p.getBlockPos())<=36;
    }
    static boolean atEye(ServerPlayerEntity p,BlockPos at){
        if(!present(p,at))return false;
        var w=p.getServerWorld();
        return at.equals(village(w).point(8,-9,9)) && w.getBlockState(at).isOf(Catalog.DARK_EYE)
                &&SiteUse.intact(w,village(w).marker(),Stratum.CITY);
    }

    public static void bargain(ServerPlayerEntity p,BlockPos pos){
        if(!atEye(p,pos)||!SiteUse.settled(p))return;
        if(of(p).resident()){VillageWork.open(p,pos);return;}
        ChoiceBoard.open(p,"eye",()->atEye(p,pos),b->{
            var life=of(p);
            b.hint(4,Items.PAPER,label("warning"));
            var accounts=Reparation.get(p.getServerWorld());
            if(accounts.credit(p.getUuid())>0)b.button(8,Catalog.PEARL,label("claim",accounts.credit(p.getUuid())),()->{
                b.close();accounts.collect(p);
            });
            for(int i=0;i<5;i++){
                int bit=1<<i, reward=PRICE[i];
                var icon=switch(i){
                    case 0->Items.APPLE;case 1->Items.ENDER_EYE;case 2->Items.SHIELD;
                    case 3->Items.GOAT_HORN;default->Items.WRITABLE_BOOK;};
                if(life.lost(bit))b.hint(11+i,Items.GRAY_DYE,label("paid",label("loss."+bit)));
                else b.choose(11+i,icon,label("offer",label("loss."+bit),reward),label("result."+bit),()->sell(p,pos,bit));
            }
            b.hint(22,Items.RED_DYE,label("staying"));
            for(int i=1;i<=6;i++){
                int shape=i;
                b.choose(27+i,VillageWork.icon(i),label("remain",label("body."+i)),label("stay"),()->stay(p,pos,shape));
            }
        });
    }
    /** A permanent exchange must never throw its reward onto the pavement.
     * Check real main-inventory slots, including the input if it will vanish. */
    public static boolean room(ServerPlayerEntity p,ItemStack reward,int consumeMain){
        if(reward.isEmpty())return true;
        var held=p.getMainHandStack();
        int remaining=reward.getCount();
        var unit=reward.copy();unit.setCount(1);
        for(int n=0;n<36;n++){
            var here=p.getInventory().getStack(n);
            int spent=here==held&&!p.isCreative()?consumeMain:0;
            if(here.isEmpty()||here.getCount()<=spent)remaining-=reward.getMaxCount();
            else if(here.isOf(reward.getItem())){
                var check=here.copy();check.setCount(1);
                if(ItemStack.areEqual(unit,check))remaining-=here.getMaxCount()-here.getCount()+spent;
            }
            if(remaining<=0)return true;
        }
        say(p,"space",reward.getName());return false;
    }
    public static boolean sell(ServerPlayerEntity p,BlockPos at,int bit){
        if(!atEye(p,at)||p.isCreative()||of(p).resident()||of(p).lost(bit)||Integer.bitCount(bit)!=1||
                bit<1||bit>MEMORY||!SiteUse.settled(p))return false;
        if(bit==HEART&&p.getMaxHealth()<=4||bit==HAND&&!p.getOffHandStack().isEmpty()){
            say(p,"condition");return false;
        }
        var reward=new ItemStack(Catalog.PEARL,PRICE[Integer.numberOfTrailingZeros(bit)]);
        if(!room(p,reward,0))return false;
        get(p.getServerWorld()).lose(p.getUuid(),bit);
        p.getInventory().offerOrDrop(reward);
        tick(p);
        say(p,"sold",label("loss."+bit));return true;
    }
    public static boolean stay(ServerPlayerEntity p,BlockPos pos,int shape){
        if(!atEye(p,pos)||p.isCreative()||shape<1||shape>6||of(p).resident()||!SiteUse.settled(p))return false;
        var w=p.getServerWorld();
        var site=village(w);
        BlockPos hearth=site.point(0,1,-5);
        if(!AnchorBlock.safe(w,hearth))hearth=refuge(w,site,null);
        if(hearth==null){say(p,"blocked");return false;}
        get(w).bind(p.getUuid(),shape,hearth,w.getTime());
        ReturnLedger.get(w).forget(p.getUuid());
        p.removeStatusEffect(Catalog.HOLLOW);
        Expeditions.reset(p);
        LAST.put(p,p.getBlockPos().toImmutable());
        tick(p);
        w.spawnParticles(ParticleTypes.SOUL,p.getX(),p.getY()+1,p.getZ(),36,.55,.7,.55,.025);
        say(p,"stayed",label("body."+shape));
        return true;
    }
    static BlockPos refuge(ServerWorld w,Landmark site,BlockPos first){
        if(first!=null&&inside(w,first)&&AnchorBlock.safe(w,first))return first;
        for(int z:new int[]{-6,-4,-9,0,2,-12,9,18})for(int x:new int[]{0,-2,2,-4,4}){
            var pos=site.point(x,z>=18?7:z>=9?4:1,z);
            if(AnchorBlock.safe(w,pos))return pos;
        }
        return null;
    }
    /** Clamp escape attempts after riding, portals, death, a relog or external teleports. */
    public static void tick(ServerPlayerEntity p){
        var l=of(p);
        if(Deepwell.inside(p.getWorld())){
            Reparation.observe(p);
            if((p.age+p.getId())%20==0)dev.deepwell.wild.WhitePost.tick(p,l);
        }
        if(p.currentScreenHandler==p.playerScreenHandler&&(p.age+p.getId())%20==0)ItemTrail.touch(p,p.getMainHandStack());
        if((p.age+p.getId())%80==0)dev.deepwell.wild.Town.visit(p);
        if(l.lost(HEART))health(p,true);
        if(l.lost(HAND)&&(l.hasReturn()||!p.getOffHandStack().isEmpty()))get(p.getServerWorld()).replaceHand(p,l);
        if(l.resident()||l.lost(EYE)){
            int code=l.shape()*2+(l.lost(EYE)?1:0);
            var current=p.getStatusEffect(Catalog.PLEDGE);
            boolean renew=current==null||current.getDuration()<50||current.getAmplifier()!=code;
            if(renew){
                if(current!=null)p.removeStatusEffect(Catalog.PLEDGE);
                p.addStatusEffect(new StatusEffectInstance(Catalog.PLEDGE,210,code,false,false,false));
                current=p.getStatusEffect(Catalog.PLEDGE);
            }
            if(current!=null&&(renew||p.age%60==0)){
                p.getServerWorld().getChunkManager().sendToOtherNearbyPlayers(p,
                        new net.minecraft.network.packet.s2c.play.EntityStatusEffectS2CPacket(p.getId(),current));
            }
        }
        if(!l.resident())return;
        var w=p.getServerWorld();
        var here=p.getBlockPos();
        if(inside(w,here)){
            if(p.isOnGround()&&AnchorBlock.safe(w,here)&&!here.equals(LAST.get(p)))LAST.put(p,here.toImmutable());
            if(p.age%20==0)VillageWork.pulse(p,l);
            if(p.isSneaking()&&p.getPitch()>=87&&p.isOnGround()&&p.getMainHandStack().isOf(Items.STICK)
                    &&p.currentScreenHandler==p.playerScreenHandler)Reparation.get(w).labour(p);
            else Reparation.pause(p);
            // The player must still be able to retire after the last fitting
            // or resident has been removed, including on a peaceful server.
            if(p.isSneaking()&&p.getPitch()>=87&&p.isOnGround()&&p.getMainHandStack().isEmpty()
                    &&p.currentScreenHandler==p.playerScreenHandler){
                int ticks=DESK.getOrDefault(p,0)+1;
                DESK.put(p,ticks);
                if(ticks==20)p.sendMessage(label("kneel"),true);
                if(ticks==60)VillageWork.open(p,here.toImmutable());
            }else DESK.remove(p);
            return;
        }
        var abyss=w.getServer().getWorld(Deepwell.ABYSS);
        if(abyss==null)return;
        var site=village(abyss);
        var feet=refuge(abyss,site,LAST.getOrDefault(p,l.hearth()));
        if(feet==null){
            // Never overwrite a player's blocks. The stored hearth is inside the boundary,
            // even if the whole village has been dismantled.
            feet=l.hearth()!=null&&inside(abyss,l.hearth())?l.hearth():site.point(0,1,-5);
        }
        if(p.hasVehicle())p.stopRiding();
        p.closeHandledScreen();
        move(p,abyss,feet);
        p.sendMessage(label("bound"),true);
    }
    static void move(ServerPlayerEntity p,ServerWorld to,BlockPos at){
        Expeditions.reset(p);
        p.setVelocity(Vec3d.ZERO);
        p.fallDistance=0;
        p.teleport(to,at.getX()+.5,at.getY(),at.getZ()+.5,p.getYaw(),0);
    }
    static void health(ServerPlayerEntity p,boolean lost){
        var stat=p.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if(stat==null)return;
        if(!lost){stat.removeModifier(TAX);return;}
        if(stat.getModifier(TAX)==null){
            stat.addTemporaryModifier(new EntityAttributeModifier(TAX,"deepwell_sold_hearts",-4.0,EntityAttributeModifier.Operation.ADDITION));
            if(p.getHealth()>p.getMaxHealth())p.setHealth(p.getMaxHealth());
        }
    }
    public static boolean resident(ServerPlayerEntity p){return of(p).resident();}
    public static boolean mute(ServerPlayerEntity p){
        if(!of(p).lost(VOICE))return false;
        p.sendMessage(label("result.8"),true);return true;
    }
    public static void clear(ServerPlayerEntity p){LAST.remove(p);DESK.remove(p);Reparation.pause(p);}
}
