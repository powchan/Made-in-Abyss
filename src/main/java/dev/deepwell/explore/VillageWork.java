package dev.deepwell.explore;

import dev.deepwell.block.AnchorBlock;
import dev.deepwell.block.ReturnLedger;
import dev.deepwell.depth.Band;
import dev.deepwell.field.Expeditions;
import dev.deepwell.ruins.SiteUse;
import dev.deepwell.wild.Hunter;
import dev.deepwell.world.*;
import java.util.UUID;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import static dev.deepwell.explore.ChoiceBoard.label;
import static dev.deepwell.explore.VillageBook.*;
import static dev.deepwell.explore.VillageLives.*;

/** Work done inside the membrane. All material transactions are server-side. */
public final class VillageWork {
    private VillageWork(){}
    public static Item icon(int shape){
        return switch(shape){
            case 1->Items.SPYGLASS;case 2->Items.SHIELD;case 3->Items.SHEARS;
            case 4->Items.BOWL;case 5->Items.AMETHYST_SHARD;default->Items.WRITABLE_BOOK;
        };
    }
    public static void pulse(ServerPlayerEntity p,Life l){
        var w=p.getServerWorld();
        switch(l.shape()){
            case 1->p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION,300,0,false,false));
            case 2->{
                if(p.isSneaking()&&p.getPitch()<80)brace(p,true);
                if(p.age%40==0)for(var friend:w.getEntitiesByClass(ServerPlayerEntity.class,p.getBoundingBox().expand(7),
                        q->q.isAlive()&&!q.isSpectator()&&inside(w,q.getBlockPos())))
                    friend.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE,65,0,false,false));
            }
            case 3->p.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE,60,1,false,false));
            case 4->{if(p.age%120==0)p.getHungerManager().add(1,.2f);}
            case 5->{
                if(p.age%100==0){
                    var hunters=w.getEntitiesByClass(Hunter.class,new Box(p.getBlockPos()).expand(45,24,45),h->h.isAlive());
                    Hunter near=null;
                    for(var h:hunters)if(near==null||h.squaredDistanceTo(p)<near.squaredDistanceTo(p))near=h;
                    if(near!=null)p.sendMessage(label("listen",near.getDisplayName(),near.getBlockPos().toShortString()),true);
                }
            }
            case 6->{if(p.age%100==0&&p.getMainHandStack().isOf(Catalog.RECORDER))p.heal(2);}
        }
    }
    private static boolean brace(ServerPlayerEntity p,boolean reflex){
        var w=p.getServerWorld();
        int count=0;
        for(var h:w.getEntitiesByClass(Hunter.class,p.getBoundingBox().expand(8),
                mob->mob.isAlive()&&mob.charging()&&p.squaredDistanceTo(mob)<=64&&inside(w,mob.getBlockPos())
                &&(!reflex||p.getRotationVec(1).dotProduct(mob.getPos().subtract(p.getPos()))>0)&&p.canSee(mob)))
            if(h.interrupt(false))count++;
        if(count>0)say(p,"braced");else if(!reflex)say(p,"braceWait");
        return count>0;
    }
    /** The permanent body keeps its own skill, even if the resident chooses
     * a different trade tomorrow. Skills do not grant a second copy of any
     * exhibit or a different human explorer's identification history. */
    static boolean skill(ServerPlayerEntity p){
        var w=p.getServerWorld();var life=of(p);var held=p.getMainHandStack();
        if(!life.resident()||!inside(w,p.getBlockPos())||p.isCreative()||p.isSpectator()||!p.isAlive())return false;
        switch(life.shape()){
            case 1 -> {
                if(held.isOf(Catalog.SEALED)){
                    say(p,"trial.reading",Catalog.relic(FindItem.result(held,false)).getName(),
                            Catalog.relic(FindItem.result(held,true)).getName());
                    return true;
                }
                ItemTrail.touch(p,held);
                int matches=0;
                for(int n=1;n<=GUESTS;n++){
                    int value=ItemTrail.offer(n,held);
                    if(value>0){
                        say(p,"judgement",label("name."+n),value);matches++;
                    }
                }
                if(matches==0)say(p,"skill.1");
                return matches>0;
            }
            case 2 -> {
                return brace(p,false);
            }
            case 3 -> {
                var thread=supply(p,Catalog.SILK);
                if(thread.isEmpty()||!held.isDamageable()||held.getDamage()<=0||held.getCount()!=1){
                    say(p,"skill.3");return false;
                }
                ItemTrail.inscribe(p,held);ItemTrail.touch(p,held);
                int amount=Math.min(held.getDamage(),Math.min(96,Math.max(1,held.getMaxDamage()/6)));
                thread.decrement(1);held.setDamage(held.getDamage()-amount);
                ItemTrail.repair(p,held);
                say(p,"patched",held.getName(),amount);
            }
            case 4 -> {
                var broth=new ItemStack(Catalog.STEW);
                var bowl=supply(p,Items.BOWL);
                if(!(held.isOf(Items.PUFFERFISH)||held.isOf(Items.POISONOUS_POTATO)||held.isOf(Items.SPIDER_EYE))
                        ||bowl.isEmpty()){say(p,"skill.4");return false;}
                if(bowl.getCount()>1&&!room(p,broth,1))return false;
                held.decrement(1);bowl.decrement(1);p.getInventory().offerOrDrop(broth);
                say(p,"detox");
            }
            case 5 -> {
                var village=village(w);
                var door=village.point(0,1,-31);
                var sample=new dev.deepwell.field.Survey(w,door,12);
                say(p,"listenGate",door.toShortString(),
                        dev.deepwell.field.Survey.number(sample.read(door).strength()),
                        dev.deepwell.field.Survey.number(sample.read(door.up(12)).strength()));
                var guests=w.getEntitiesByClass(Hunter.class,new Box(door).expand(32,20,32),h->h.isAlive());
                guests.sort(java.util.Comparator.comparingDouble(h->h.getBlockPos().getSquaredDistance(door)));
                for(int i=0;i<Math.min(3,guests.size());i++){
                    var h=guests.get(i);say(p,"listen",h.getDisplayName(),h.getBlockPos().toShortString());
                }
                if(guests.isEmpty())say(p,"hush");
                return true;
            }
            case 6 -> {
                if(!MemoryItem.remember(p,held,supply(p,Catalog.RECORDER))){say(p,"skill.6");return false;}
                say(p,"remembered");
            }
            default -> {return false;}
        }
        p.getInventory().markDirty();
        return true;
    }
    private static ItemStack supply(ServerPlayerEntity p,Item item){
        for(int i=0;i<36;i++){
            var here=p.getInventory().getStack(i);
            if(here!=p.getMainHandStack()&&here.isOf(item)&&(item!=Catalog.RECORDER||MemoryItem.read(here)==null))return here;
        }
        return ItemStack.EMPTY;
    }
    static boolean desk(ServerPlayerEntity p,BlockPos at){
        if(!present(p,at)||!resident(p))return false;
        var w=p.getServerWorld();
        // The pledge must not become a soft lock if a visitor breaks a fitting.
        return (at.equals(village(w).point(-16,1,-11))&&w.getBlockState(at).isOf(Catalog.COCOON))
                ||atEye(p,at)||at.equals(p.getBlockPos())&&p.getMainHandStack().isEmpty();
    }
    public static void open(ServerPlayerEntity p,BlockPos at){
        if(!desk(p,at))return;
        var l=of(p);var w=p.getServerWorld();var book=get(w);
        ChoiceBoard.open(p,"town",()->desk(p,at),b->{
            b.hint(0,icon(l.shape()),label("body."+l.shape()));
            var accounts=Reparation.get(w);
            if(accounts.credit(p.getUuid())>0)b.button(6,Catalog.PEARL,label("claim",accounts.credit(p.getUuid())),()->{
                b.close();accounts.collect(p);
            });
            int outstanding=SiteUse.balance(p);
            if(outstanding>0)b.hint(25,Items.STICK,label("carryDebt",outstanding));
            var tool=p.getMainHandStack().copy();
            b.button(1,Items.BOOK,label("skill."+l.shape()),()->{
                b.close();
                if(!ItemStack.areEqual(tool,p.getMainHandStack())){say(p,"moved");return;}
                skill(p);
            });
            b.button(4,icon(l.work()),label("work."+l.work()),()->{b.close();craft(p);});
            b.hint(7,Items.CHEST,label("pack"));
            b.hint(8,Items.CLOCK,label("personal",l.generation(),Math.max(0,(w.getTime()-l.day())/24000)));
            b.button(10,Items.RED_BED,label("home."+l.home()),()->{
                b.close();book.choose(p.getUuid(),(l.home()+1)%3,l.work(),l.wish());say(p,"home."+l.home());
            });
            b.button(13,Items.CRAFTING_TABLE,label("job",label("job."+l.work())),()->{
                b.close();book.choose(p.getUuid(),l.home(),l.work()%6+1,l.wish());say(p,"job",label("job."+l.work()));
            });
            b.button(16,Items.HEART_OF_THE_SEA,label("wish",label("wish."+l.wish())),()->{
                b.close();book.choose(p.getUuid(),l.home(),l.work(),l.wish()%6+1);say(p,"wish",label("wish."+l.wish()));
            });
            b.button(17,Items.MAP,label("request.note"),()->{
                b.close();book.errands.desk(p,at);
            });
            if(!p.getMainHandStack().isEmpty())b.put(19,p.getMainHandStack());
            if(!p.getEquippedStack(EquipmentSlot.HEAD).isEmpty())b.put(20,p.getEquippedStack(EquipmentSlot.HEAD));
            b.hint(22,Items.MAP,label("last"));
            var token=p.getMainHandStack().copy();var hat=p.getEquippedStack(EquipmentSlot.HEAD).copy();
            int home=l.home(),work=l.work(),wish=l.wish();
            b.choose(34,Items.WRITABLE_BOOK,label("retire"),
                    outstanding==0?label("never"):label("inheritDebt",outstanding),()->{
                if(!ItemStack.areEqual(p.getMainHandStack(),token)||!ItemStack.areEqual(p.getEquippedStack(EquipmentSlot.HEAD),hat)
                        ||l.home()!=home||l.work()!=work||l.wish()!=wish||SiteUse.balance(p)!=outstanding){say(p,"moved");return;}
                passOn(p,at,l.id());
            });
        });
    }
    /** A single choice per workstation cycle. Recipes are different from those of visitors. */
    public static boolean craft(ServerPlayerEntity p){
        var l=of(p);var w=p.getServerWorld();
        if(!l.resident()||!inside(w,p.getBlockPos())||!SiteUse.settled(p)||p.isCreative())return false;
        if(w.getTime()<l.next()){say(p,"wait",(l.next()-w.getTime()+19)/20);return false;}
        if(!produce(p,l.work()))return false;
        get(w).rest(p.getUuid(),w.getTime()+600);
        return true;
    }
    public static boolean produce(ServerPlayerEntity p,int work){
        var w=p.getServerWorld();
        var item=p.getMainHandStack();
        if(work==1){
            if(!item.isOf(Catalog.SEALED)){say(p,"work.1");return false;}
            if(!StationBlock.appraise(p))return false;
        }else{
            Item required=switch(work){
                case 2->Items.BONE;case 3->Catalog.SILK;case 4->Catalog.MUSHROOM;
                case 5->Items.PAPER;default->Items.AMETHYST_SHARD;
            };
            var output=switch(work){
                case 2->new ItemStack(Catalog.DEW);
                case 3->new ItemStack(Catalog.ROPE,24);
                case 4->new ItemStack(Catalog.HERB_SOUP);
                case 5->VillageMap.sketch(village(w),dev.deepwell.world.UnderMarket.exists(w,village(w)));
                default->new ItemStack(Catalog.RECORDER);
            };
            int count=work==6?4:1;
            if(!item.isOf(required)||item.getCount()<count){say(p,"work."+work);return false;}
            if(!room(p,output,count))return false;
        item.decrement(count);
            var product=output.getItem();
            p.getInventory().offerOrDrop(output);
            say(p,"made",product.getName());
        }
        return true;
    }

    /** No implicit deletion, dropping or copying of a backpack. Only the two
     * visible keepsakes, one item apiece, may be left with the former explorer. */
    private static boolean packed(ServerPlayerEntity p){
        var token=p.getMainHandStack();var hat=p.getEquippedStack(EquipmentSlot.HEAD);
        if(token.getCount()>1||hat.getCount()>1||!p.currentScreenHandler.getCursorStack().isEmpty())return false;
        for(int i=0;i<p.getInventory().size();i++){
            ItemStack stack=p.getInventory().getStack(i);
            if(!stack.isEmpty()&&stack!=token&&stack!=hat)return false;
        }
        for(int i=1;i<=4;i++)if(!p.playerScreenHandler.getSlot(i).getStack().isEmpty())return false;
        return true;
    }
    public static boolean passOn(ServerPlayerEntity p,BlockPos at,UUID expected){
        // Claims belong to the account, including after a handoff. A destroyed village must not block it.
        if(!desk(p,at)||p.isCreative()||!of(p).id().equals(expected))return false;
        if(get(p.getServerWorld()).errands.find(p.getUuid())!=null){say(p,"request.first");return false;}
        if(of(p).hasReturn()||!packed(p)){say(p,"pack");return false;}
        var w=p.getServerWorld();
        var surface=w.getServer().getOverworld();
        var exit=AnchorBlock.successorStart(surface);
        if(exit==null){say(p,"blocked");return false;}
        var hat=p.getEquippedStack(EquipmentSlot.HEAD);
        var book=get(w);var token=p.getMainHandStack();
        if(!BalloonItem.small(w,token)||!BalloonItem.small(w,hat)){say(p,"large");return false;}
        // A cancelled dimension change (e.g. by a server plugin) must leave
        // both the body and its possessions in place.
        VillageLives.move(p,surface,exit);
        if(p.getWorld()!=surface)return false;
        var prior=book.retire(p.getUuid(),expected,p.getName().getString(),token,hat);
        if(prior==null)return false;
        p.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
        p.equipStack(EquipmentSlot.HEAD,ItemStack.EMPTY);
        dev.deepwell.wild.Town.arrive(w,prior);
        ReturnLedger.get(w).forget(p.getUuid());
        Expeditions.reset(p);VillageLives.clear(p);VillageLives.health(p,false);
        p.clearStatusEffects();
        p.setHealth(p.getMaxHealth());p.getHungerManager().setFoodLevel(20);
        p.setExperienceLevel(0);p.setExperiencePoints(0);p.totalExperience=0;
        p.setFireTicks(0);p.fallDistance=0;
        p.getInventory().markDirty();
        p.playerScreenHandler.syncState();
        say(p,"new",prior.name(),of(p).generation());
        return true;
    }
}
