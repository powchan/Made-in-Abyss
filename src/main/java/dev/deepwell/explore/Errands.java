package dev.deepwell.explore;

import dev.deepwell.ruins.SiteUse;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import static dev.deepwell.explore.ChoiceBoard.label;
import static dev.deepwell.explore.VillageLives.*;

/** One parcel per resident. It holds either the promised reward or the
 * delivery, never both. Fulfilment exchanges one real item for another on the
 * server thread. Each screen references the exact slip it advertised. */
public final class Errands {
    private final Folio owner;
    private final Map<UUID,Slip> mail=new LinkedHashMap<>();
    private static final int PAGE=9;
    public record Slip(UUID account,UUID explorer,String name,int want,boolean delivered,ItemStack parcel){}
    Errands(Folio book){owner=book;}
    public Slip find(UUID account){return mail.get(account);}
    public int waiting(){int count=0;for(var job:mail.values())if(!job.delivered())count++;return count;}

    private static Item icon(int n){
        return switch(n){
            case 1->Catalog.RECORDER;case 2->Items.WRITTEN_BOOK;case 3->Catalog.WHISTLES.get(0);
            case 4->Items.IRON_PICKAXE;case 5->Catalog.FRUIT;case 6->Catalog.SEALED;
            case 7->Items.BONE;case 8->Catalog.SILK;case 9->Catalog.MUSHROOM;
            case 10->Items.PAPER;case 11->Items.AMETHYST_SHARD;case 12->Items.IRON_INGOT;
            default->Items.AIR;
        };
    }
    private static Text need(int n){return n<=6?label("wish."+n):icon(n).getName();}
    private static boolean matches(int n,ItemStack stack){
        return !stack.isEmpty()&&(n<=6?ItemTrail.desires(n,stack):stack.isOf(icon(n)));
    }
    private boolean allowed(ServerPlayerEntity p){
        var w=p.getServerWorld();
        return !p.isCreative()&&!p.isSpectator()&&p.isAlive()&&!p.isRemoved()
                &&inside(w,p.getBlockPos())&&Folio.get(w)==owner;
    }
    private static boolean exact(ServerPlayerEntity p,ItemStack copy){
        return !copy.isEmpty()&&ItemStack.areEqual(copy,p.getMainHandStack())&&BalloonItem.small(p.getServerWorld(),copy);
    }
    private static void give(ServerPlayerEntity p,ItemStack one){
        ItemTrail.touch(p,one);
        p.getInventory().offerOrDrop(one);p.getInventory().markDirty();
    }
    boolean post(ServerPlayerEntity p,int n,ItemStack expected){
        if(n<1||n>12||!allowed(p)||!resident(p)||!SiteUse.settled(p)
                ||find(p.getUuid())!=null||!exact(p,expected))return false;
        var reward=p.getMainHandStack().split(1);
        var slip=new Slip(p.getUuid(),VillageBook.identity(p),p.getName().getString(),n,false,reward);
        mail.put(p.getUuid(),slip);owner.markDirty();p.getInventory().markDirty();
        say(p,"request.posted",need(n));return true;
    }
    boolean collect(ServerPlayerEntity p,Slip expected){
        if(expected==null||!allowed(p)||!resident(p)||find(p.getUuid())!=expected||
                !expected.explorer().equals(VillageBook.identity(p))||!room(p,expected.parcel(),0))return false;
        mail.remove(p.getUuid());owner.markDirty();
        give(p,expected.parcel().copy());say(p,expected.delivered()?"request.received":"request.withdrawn");return true;
    }
    boolean deliver(ServerPlayerEntity p,Slip expected,ItemStack original){
        if(expected==null||expected.delivered()||!allowed(p)||expected.account().equals(p.getUuid())
                ||find(expected.account())!=expected||!SiteUse.settled(p)||!exact(p,original)
                ||!matches(expected.want(),original)||!room(p,expected.parcel(),1))return false;
        var cargo=p.getMainHandStack().split(1);
        mail.put(expected.account(),new Slip(expected.account(),expected.explorer(),expected.name(),expected.want(),true,cargo));
        owner.markDirty();
        give(p,expected.parcel().copy());
        say(p,"request.sent",expected.name());
        var author=p.getServer().getPlayerManager().getPlayer(expected.account());
        if(author!=null)say(author,"request.ready",p.getName());
        return true;
    }

    public void desk(ServerPlayerEntity p,BlockPos pos){
        if(!VillageWork.desk(p,pos))return;
        var own=find(p.getUuid());
        ItemTrail.touch(p,p.getMainHandStack());var held=p.getMainHandStack().copy();
        ChoiceBoard.open(p,"request",()->VillageWork.desk(p,pos),b->{
            if(own!=null){
                b.hint(1,icon(own.want()),label("request.want",need(own.want())));
                b.put(4,own.parcel());
                b.button(11,Items.CHEST,label(own.delivered()?"request.collect":"request.cancel"),()->{
                    b.close();if(!collect(p,own))say(p,"request.changed");
                });
            }else if(held.isEmpty()||!BalloonItem.small(p.getServerWorld(),held)){
                b.hint(1,Items.GOLD_NUGGET,label("request.hold"));
            }else{
                b.put(4,held);
                for(int i=1;i<=12;i++){
                    int n=i;
                    b.choose(8+i,icon(i),label("request.want",need(i)),
                            label("request.deposit",held.getName()),()->{
                        if(!post(p,n,held))say(p,"request.changed");
                    });
                }
            }
            b.button(31,Items.WRITABLE_BOOK,label("request.read",waiting()),()->{
                b.close();browse(p,()->VillageWork.desk(p,pos),0);
            });
        });
    }
    public void browse(ServerPlayerEntity p,BooleanSupplier closeEnough,int page){
        var list=new ArrayList<Slip>();
        for(var row:mail.values())if(!row.delivered()&&!row.account().equals(p.getUuid()))list.add(row);
        int number=Math.min(page,Math.max(0,list.size()-1)/PAGE);
        ChoiceBoard.open(p,"requests",closeEnough,b->{
            if(list.isEmpty())b.hint(4,Items.PAPER,label("request.none"));
            else b.hint(4,Items.PAPER,label("request.list"));
            for(int n=number*PAGE;n<Math.min(list.size(),(number+1)*PAGE);n++){
                var row=list.get(n);
                b.button(9+n%PAGE,icon(row.want()),label("request.by",row.name(),need(row.want())),()->{
                    b.close();view(p,closeEnough,row);
                });
            }
            if(number>0)b.button(27,Items.ARROW,label("left"),()->{b.close();browse(p,closeEnough,number-1);});
            if((number+1)*PAGE<list.size())b.button(35,Items.ARROW,label("right"),()->{b.close();browse(p,closeEnough,number+1);});
        });
    }
    private void view(ServerPlayerEntity p,BooleanSupplier near,Slip row){
        if(row!=find(row.account())){say(p,"request.changed");return;}
        ItemTrail.touch(p,p.getMainHandStack());var held=p.getMainHandStack().copy();
        ChoiceBoard.open(p,"delivery",near,b->{
            b.hint(1,icon(row.want()),label("request.by",row.name(),need(row.want())));
            b.hint(3,Items.CHEST,label("request.reward"));
            b.put(4,row.parcel());
            if(!held.isEmpty())b.put(10,held);
            if(matches(row.want(),held)&&BalloonItem.small(p.getServerWorld(),held)){
                b.choose(11,icon(row.want()),label("request.send",held.getName(),row.name()),label("request.gain",row.parcel().getName()),()->{
                    if(!deliver(p,row,held))say(p,"request.changed");
                });
            }else b.hint(11,Items.PAPER,label("request.bring",need(row.want())));
            b.button(31,Items.BOOK,label("back"),()->{b.close();browse(p,near,0);});
        });
    }
    void save(NbtCompound root,Function<ItemStack,NbtElement> encode){
        if(mail.isEmpty())return;
        var list=new NbtList();
        for(var job:mail.values()){
            var row=new NbtCompound();row.putUuid("Account",job.account());row.putUuid("Explorer",job.explorer());
            row.putString("Name",job.name());row.putInt("Request",job.want());
            row.putBoolean("Delivered",job.delivered());row.put("Parcel",encode.apply(job.parcel()));list.add(row);
        }
        root.put("Errands",list);
    }
    void load(NbtCompound root,Function<NbtCompound,ItemStack> decode){
        var rows=root.getList("Errands",NbtElement.COMPOUND_TYPE);
        for(int i=0;i<rows.size();i++){
            var row=rows.getCompound(i);
            if(!row.containsUuid("Account")||!row.containsUuid("Explorer"))continue;
            int n=row.getInt("Request");
            if(n<1||n>12||!row.contains("Parcel"))continue;
            var parcel=decode.apply(row.getCompound("Parcel"));
            if(parcel.isEmpty())continue;
            var id=row.getUuid("Account");
            var job=new Slip(id,row.getUuid("Explorer"),row.getString("Name"),n,row.getBoolean("Delivered"),parcel);
            mail.putIfAbsent(id,job);
        }
    }
}
