package dev.deepwell.wild;

import dev.deepwell.explore.*;
import dev.deepwell.ruins.SiteUse;
import java.util.List;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import static dev.deepwell.explore.ChoiceBoard.label;
import static dev.deepwell.explore.VillageBook.*;
import static dev.deepwell.explore.VillageLives.*;

/** A proposal is tied to a real person, a particular held object and a
 * particular visitor. All three are checked again at the time of exchange. */
public final class Market {
    private Market(){}
    private static final int PAGE=16;
    static boolean here(Resident npc,ServerPlayerEntity p){
        var w=p.getServerWorld();
        return npc.isAlive()&&!npc.isRemoved()&&npc.getWorld()==w&&npc.squaredDistanceTo(p)<=36
                &&inside(w,npc.getBlockPos())&&inside(w,p.getBlockPos())&&!p.isSpectator()&&p.isAlive();
    }
    private static Item emblem(int wish){
        return switch(wish){
            case 1->Catalog.RECORDER;case 2->Items.WRITTEN_BOOK;case 3->Catalog.WHISTLES.get(0);
            case 4->Items.IRON_PICKAXE;case 5->Catalog.FRUIT;default->Catalog.SEALED;
        };
    }
    static void show(Resident npc,ServerPlayerEntity p){
        if(!here(npc,p))return;
        var w=p.getServerWorld();var book=get(w);
        var old=book.former(npc.former());
        if(npc.former()!=null&&old==null)return;
        npc.waitFor(p);
        int role=npc.shape();
        int shelf=old==null?role:-old.seat()-1;
        int wish=old==null?role:old.wish();
        int work=old==null?role:old.work();
        var collection=book.shelf(shelf);
        boolean done=old==null?book.exchanged(p.getUuid(),role):!collection.isEmpty();
        ItemTrail.touch(p,p.getMainHandStack());
        var offer=p.getMainHandStack().copy();
        int price=ItemTrail.offer(wish,offer);
        if(old==null){
            say(p,done?"after."+role:"greet."+role,npc.getName());
        }else{
            say(p,old.account().equals(p.getUuid())?"kin":"stranger",Town.name(old),old.identified(),old.seen());
            say(p,"history",label("body."+old.shape()),label("job."+work),label("homeName."+old.home()));
        }
        FieldJournal.study(p,npc);
        ChoiceBoard.open(p,old==null?"name."+role:"reunion",()->here(npc,p),b->{
            b.hint(0,emblem(wish),label("desire",label("wish."+wish)));
            b.hint(1,Items.PAPER,label("find."+wish));
            if(old!=null){
                b.hint(4,Items.NAME_TAG,Town.name(old));
                if(!old.hat().isEmpty())b.put(6,old.hat());
                if(!old.token().isEmpty())b.put(7,old.token());
                b.hint(8,Items.CHEST,label("belong"));
            }else b.hint(4,VillageWork.icon(role),label("greet."+role,npc.getName()));
            if(!offer.isEmpty())b.put(10,offer);
            if(done)b.hint(11,Items.FLOWER_POT,label("kept"));
            else if(price==0)b.hint(11,Items.STRING,label("missing"));
            else if(!BalloonItem.small(w,offer))b.hint(11,Items.CHEST,label("large"));
            else b.choose(11,emblem(wish),old==null?label("offerFor",offer.getName(),price):label("leaveFor",Town.name(old)),
                    label(offer.isOf(Catalog.RECORDER)?"showView":offer.isOf(Items.WRITTEN_BOOK)?"showBook":"oneWay",npc.getName()),()->accept(npc,p,old,wish,offer,false));
            if(old==null){
                var relic=Catalog.relic(ItemTrail.privateRelic(role));
                var buyer=book.taker(role);
                if(buyer!=null)b.hint(18,Items.ITEM_FRAME,label("private.gone",relic.getName(),buyer));
                else if(done||price==0||!BalloonItem.small(w,offer)){
                    b.hint(18,relic,label(done?"private.late":"private.here",relic.getName()));
                }else b.choose(18,relic,label("private.swap",offer.getName(),relic.getName()),
                    label(offer.isOf(Catalog.RECORDER)?"private.view":offer.isOf(Items.WRITTEN_BOOK)?"private.book":"private.cost",npc.getName()),
                    ()->accept(npc,p,null,wish,offer,true));
                b.hint(19,Items.PAPER,label("private.story."+role));
            }
            b.button(13,Items.BOOKSHELF,label("display",collection.size()),()->{
                b.close();shelves(npc,p,shelf,0);
            });
            b.button(16,Items.WRITABLE_BOOK,label("roll",book.roll().size()),()->{
                b.close();roll(npc,p,0);
            });
            if(old!=null||done){
                b.hint(21,VillageWork.icon(work),label("service",label("job."+work)));
                b.button(22,Items.CRAFTING_TABLE,label("work."+work),()->{
                    b.close();
                    if(!here(npc,p)||!SiteUse.settled(p)||p.isCreative())return;
                    if(npc.sated(w)){say(p,"rest");return;}
                    if(!ItemStack.areEqual(offer,p.getMainHandStack())){say(p,"moved");return;}
                    if(VillageWork.produce(p,work))npc.breakUntil(w.getTime()+1200);
                });
            }else b.hint(22,VillageWork.icon(work),label("unlock",label("work."+work)));
            b.button(25,Items.MAP,label("request.read",book.errands.waiting()),()->{
                b.close();book.errands.browse(p,()->here(npc,p),0);
            });
            b.hint(31,Items.OAK_SIGN,label("short"));
        });
    }
    private static void accept(Resident npc,ServerPlayerEntity p,Former old,int wish,ItemStack expected,boolean barter){
        if(!here(npc,p)||p.isCreative()||!SiteUse.settled(p))return;
        var held=p.getMainHandStack();var book=get(p.getServerWorld());
        if(!ItemStack.areEqual(expected,held)||!BalloonItem.small(p.getServerWorld(),held)){say(p,"moved");return;}
        int price=ItemTrail.offer(wish,held);
        if(price<=0||wish!=(old==null?npc.shape():old.wish())||barter&&old!=null)return;
        var reward=barter?ItemTrail.keepsake(wish,p):new ItemStack(Catalog.PEARL,price);
        if(old==null){
            if(npc.former()!=null||!room(p,reward,1))return;
            // A second player may have closed the same deal since this
            // sheet opened. Resolve both alternatives in the same ledger.
            boolean sold=barter?book.barter(p.getUuid(),wish,held,p.getName().getString()):
                book.exchange(p.getUuid(),wish,ItemTrail.seal(held),held);
            if(!sold){say(p,"taken");return;}
        }else if(!old.id().equals(npc.former())||!book.remember(old.id(),held)){say(p,"taken");return;}
        held.decrement(1);
        if(old==null){
            Gallery.refresh(p.getServerWorld(),wish);
            p.getInventory().offerOrDrop(reward);
            say(p,"after."+wish,npc.getName());
        }else say(p,"keeps",Town.name(old));
        p.getInventory().markDirty();
        npc.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,.72f,.78f+.12f*wish);
    }
    /** Page size bounds the amount of item data sent even on very old saves. */
    private static void shelves(Resident npc,ServerPlayerEntity p,int key,int page){
        var items=get(p.getServerWorld()).shelf(key);
        ChoiceBoard.open(p,"shelves",()->here(npc,p),b->{
            b.hint(4,Items.GLASS_PANE,label("look",npc.getName()));
            for(int n=page*PAGE;n<Math.min(items.size(),page*PAGE+PAGE);n++)b.put(9+n%PAGE,items.get(n));
            if(page>0)b.button(27,Items.ARROW,label("left"),()->{b.close();shelves(npc,p,key,page-1);});
            if(items.size()>(page+1)*PAGE)b.button(35,Items.ARROW,label("right"),()->{b.close();shelves(npc,p,key,page+1);});
            b.button(31,Items.BOOK,label("back"),()->{b.close();if(npc.shape()>8)LowerStreet.talk(npc,p);else show(npc,p);});
        });
    }
    static void roll(Resident npc,ServerPlayerEntity p,int page){
        var w=p.getServerWorld();var records=get(w).roll();
        ChoiceBoard.open(p,"old",()->here(npc,p),b->{
            b.hint(4,Items.BELL,label("call"));
            for(int n=page*PAGE;n<Math.min(records.size(),page*PAGE+PAGE);n++){
                var prior=records.get(n);
                b.button(9+n%PAGE,VillageWork.icon(prior.work()),label("address",Town.name(prior),label("homeName."+prior.home())),()->{
                    b.close();
                    if(!here(npc,p)||!SiteUse.settled(p))return;
                    if(w.getEntity(Town.body(prior.id())) instanceof Resident met&&w.isPlayerInRange(met.getX(),met.getY(),met.getZ(),6)){
                        say(p,"near",Town.name(prior),met.getBlockPos().toShortString());
                        return;
                    }
                    if(Town.arrive(w,prior,true))say(p,"called",Town.name(prior),village(w).point(0,1,-5).toShortString());
                    else say(p,"full");
                });
            }
            if(page>0)b.button(27,Items.ARROW,label("left"),()->{b.close();roll(npc,p,page-1);});
            if(records.size()>(page+1)*PAGE)b.button(35,Items.ARROW,label("right"),()->{b.close();roll(npc,p,page+1);});
            b.button(31,Items.BOOK,label("back"),()->{b.close();if(npc.shape()>8)LowerStreet.talk(npc,p);else show(npc,p);});
        });
    }
}
