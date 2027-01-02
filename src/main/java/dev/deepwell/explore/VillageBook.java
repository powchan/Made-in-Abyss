package dev.deepwell.explore;

import java.util.*;
import java.util.function.Function;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/**
 * Part of the overworld folio. An account has one current identity. A former
 * explorer has no player slot, only a village address and a one-way archive.
 * Residents in loaded chunks are projections of these records, never a second
 * container with the same items in it.
 */
public final class VillageBook {
    public static final int HEART=1, EYE=2, HAND=4, VOICE=8, MEMORY=16;
    public static final int GUESTS=6;
    private final Folio owner;
    private final Map<UUID,Life> present=new HashMap<>();
    private final Map<UUID,Former> former=new LinkedHashMap<>();
    private final Map<Integer,List<ItemStack>> shelves=new HashMap<>();
    private final Set<UUID> accepted=new HashSet<>();
    // The six private keepsakes belong to the world, independent of which
    // loaded resident happens to be tending the counter today.
    private final Map<Integer,String> takers=new HashMap<>();
    private int nextSeat;
    private final List<Former> names=new ArrayList<>();
    private final List<Former> indexed=Collections.unmodifiableList(names);
    public List<Former> roll(){return indexed;}

    // Positive values are uncooked contributions, negative values are portions.
    private int kettle;
    public int kettle(){return kettle;}
    public boolean cook(ServerPlayerEntity p,boolean eat){
        var w=p.getServerWorld();
        if(p.isCreative()||p.isSpectator()||!p.isAlive()||get(w)!=this||!VillageLives.inside(w,p.getBlockPos()))return false;
        if(eat){
            if(kettle>=0||p.getHungerManager().getFoodLevel()==20&&!p.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.POISON))return false;
            kettle++;p.getHungerManager().add(7,.55f);
            p.removeStatusEffect(net.minecraft.entity.effect.StatusEffects.POISON);
        }else{
            var hand=p.getMainHandStack();
            if(kettle<0||!hand.isOf(Catalog.MUSHROOM))return false;
            hand.decrement(1);kettle++;
            if(kettle==4)kettle=-4;
        }
        owner.markDirty();return true;
    }
    public final Reparation accounts;
    public final Errands errands;
    VillageBook(Folio owner){this.owner=owner;accounts=new Reparation(owner);errands=new Errands(owner);}

    public static final class Life {
        private UUID id;
        private int generation=1, losses, shape, home, work, wish, gifts, training, research;
        private int lessons;
        private long day, next;
        // At most the one physical off-hand slot. Full packs are never a
        // reason to throw the first displaced item into the world.
        private ItemStack waiting=ItemStack.EMPTY;
        public boolean hasReturn(){return !waiting.isEmpty();}
        private boolean apologised;
        public boolean apologised(){return apologised;}
        private BlockPos hearth;
        Life(UUID id){this.id=id;}
        public UUID id(){return id;}
        public int generation(){return generation;}
        public int losses(){return losses;}
        public boolean lost(int bit){return (losses&bit)!=0;}
        public boolean resident(){return shape!=0;}
        public int shape(){return shape;}
        public int home(){return home;}
        public int work(){return work;}
        public int wish(){return wish;}
        public int gifts(){return gifts;}
        public int training(){return training;}
        public int lessons(){return lessons;}
        public int research(){return research;}
        public long day(){return day;}
        public long next(){return next;}
        public BlockPos hearth(){return hearth;}
        private boolean empty(){
            return generation==1 && !apologised && losses==0 && !resident() && gifts==0 && training==0 && lessons==0 && research==0 && next==0;
        }
    }

    public record Former(UUID account,UUID id,int generation,String name,int seat,
                         int shape,int home,int work,int wish,int losses,long since,
                         int identified,int seen,ItemStack token,ItemStack hat) {}

    public static VillageBook get(ServerWorld world){return Folio.get(world).village;}
    /** Generation one deliberately has the original UUID. Old stones still answer. */
    public static UUID identity(PlayerEntity p){
        return p instanceof ServerPlayerEntity s?get(s.getServerWorld()).life(s.getUuid()).id:p.getUuid();
    }
    public static Life of(ServerPlayerEntity p){return get(p.getServerWorld()).life(p.getUuid());}
    public Life life(UUID account){return present.computeIfAbsent(account,Life::new);}
    public Former former(UUID id){return former.get(id);}
    public Collection<Former> archive(){return Collections.unmodifiableCollection(former.values());}
    void replaceHand(ServerPlayerEntity p, Life l){
        var inventory=p.getInventory();
        if(l.hasReturn()){
            int slot=inventory.getEmptySlot();
            if(slot>=0){
                inventory.setStack(slot,l.waiting);l.waiting=ItemStack.EMPTY;
                inventory.markDirty();owner.markDirty();
                VillageLives.say(p,"handReturned");
            }else if(p.age%100==0)p.sendMessage(ChoiceBoard.label("handFull",l.waiting.getName()),true);
        }
        var stack=p.getOffHandStack();
        if(stack.isEmpty())return;
        p.setStackInHand(net.minecraft.util.Hand.OFF_HAND,ItemStack.EMPTY);
        int slot=inventory.getEmptySlot();
        if(slot>=0){
            inventory.setStack(slot,stack);inventory.markDirty();
            p.sendMessage(ChoiceBoard.label("result.4"),true);
        }else if(!l.hasReturn()){
            l.waiting=stack;owner.markDirty();
            VillageLives.say(p,"handFull",stack.getName());
        }else{
            // A second forced shift from a container, while all 36 slots and
            // the return slot are occupied, cannot grow an unbounded backpack.
            VillageLives.say(p,"handOverflow",stack.getName());
            inventory.offerOrDrop(stack);
        }
    }
    public void lose(UUID account,int bit){
        Life l=life(account);
        if(bit<1||bit>MEMORY||Integer.bitCount(bit)!=1||l.lost(bit)||l.resident())
            throw new IllegalArgumentException("Invalid or repeated bargain");
        l.losses|=bit;
        if(bit==MEMORY)owner.forgetResearch(account);
        owner.markDirty();
    }
    public void bind(UUID account,int shape,BlockPos hearth,long day){
        Life l=life(account);
        if(l.resident()||shape<1||shape>6)throw new IllegalArgumentException("Already bound or unknown shape");
        l.shape=shape;
        l.hearth=Objects.requireNonNull(hearth).toImmutable();
        l.day=day;
        l.work=shape;
        l.home=(shape-1)%3;
        l.wish=(shape-1)%GUESTS+1;
        l.next=0;
        owner.pass(account,0);
        owner.hollow(account,false);
        owner.markDirty();
    }
    public void choose(UUID account,int home,int work,int wish){
        Life l=life(account);
        if(!l.resident()||home<0||home>=3||work<1||work>6||wish<1||wish>GUESTS)
            throw new IllegalArgumentException("Invalid village address");
        l.home=home;l.work=work;l.wish=wish;
        owner.markDirty();
    }
    public void apology(UUID account){life(account).apologised=true;owner.markDirty();}
    public void rest(UUID account,long ready){life(account).next=ready;owner.markDirty();}
    public void lesson(UUID account,int state){life(account).lessons|=state;owner.markDirty();}
    public void training(UUID account,int state){life(account).training=state;owner.markDirty();}
    public void research(UUID account,int state){life(account).research=state;owner.markDirty();}
    public boolean exchanged(UUID account,int role){
        return (life(account).gifts&(1<<(role-1)))!=0;
    }
    public String taker(int role){return takers.get(role);}
    public boolean barter(UUID account,int role,ItemStack object,String name){
        if(name==null||name.isBlank()||takers.containsKey(role)||!ItemTrail.desires(role,object))return false;
        if(!exchange(account,role,ItemTrail.seal(object),object))return false;
        takers.put(role,name);
        owner.markDirty();
        return true;
    }
    public boolean accepted(UUID token){return token!=null&&accepted.contains(token);}
    /** An object belongs to the buyer. No buyback or return-by-relog path. */
    public boolean exchange(UUID account,int role,UUID token,ItemStack object){
        if(role<1||role>GUESTS||exchanged(account,role)||accepted(token)||object.isEmpty())return false;
        if(token!=null)accepted.add(token);
        var list=shelves.computeIfAbsent(role,k->new ArrayList<>());
        ItemStack item=object.copy();
        item.setCount(1);
        list.add(item);
        life(account).gifts|=1<<(role-1);
        owner.markDirty();
        return true;
    }
    public List<ItemStack> shelf(int role){return Collections.unmodifiableList(shelves.getOrDefault(role,List.of()));}
    public boolean remember(UUID prior,ItemStack gift) {
        if(!former.containsKey(prior)||gift.isEmpty())return false;
        int key=-former.get(prior).seat-1;
        if(shelves.containsKey(key))return false;
        var one=gift.copy();one.setCount(1);
        shelves.put(key,new ArrayList<>(List.of(one)));
        owner.markDirty();
        return true;
    }
    /** Commit on the server thread only after checking the return site and all held stacks. */
    public Former retire(UUID account,UUID expected,String name,ItemStack keepsake,ItemStack hat){
        Life old=life(account);
        if(errands.find(account)!=null||old.hasReturn()||!old.resident()||!old.id.equals(expected)||former.containsKey(expected))return null;
        Former prior=new Former(account,old.id,old.generation,name,nextSeat++,old.shape,old.home,old.work,
                old.wish,old.losses,old.day,Relic.counted(owner.known(account)),owner.sightings(account).cardinality(),
                keepsake.copy(),hat.copy());
        former.put(old.id,prior);names.add(prior);
        Life fresh=new Life(UUID.randomUUID());
        fresh.generation=old.generation+1;
        present.put(account,fresh);
        owner.nextExplorer(account);
        owner.markDirty();
        return prior;
    }

    private static int limit(int n,int a,int b){return Math.max(a,Math.min(n,b));}
    private static void traits(NbtCompound tag,int shape,int home,int work,int wish,int losses,long day){
        tag.putInt("Body",shape);tag.putInt("Home",home);tag.putInt("Work",work);tag.putInt("Wish",wish);
        tag.putInt("Price",losses);tag.putLong("Day",day);
    }
    private static NbtCompound header(UUID account,UUID id,int generation){
        var tag=new NbtCompound();
        tag.putUuid("Account",account);tag.putUuid("Id",id);tag.putInt("Generation",generation);
        return tag;
    }
    void save(NbtCompound root,Function<ItemStack,NbtElement> encode){
        accounts.save(root);errands.save(root,encode);
        if(!takers.isEmpty()){
            var sold=new NbtCompound();
            takers.forEach((k,v)->sold.putString("House"+k,v));
            root.put("KeepsakeBuyers",sold);
        }
        if(kettle!=0)root.putInt("MarketPot",kettle);
        var living=new NbtList();var hall=new NbtList();var gifts=new NbtList();var seals=new NbtList();
        present.forEach((account,l)->{
            if(l.empty())return;
            var t=header(account,l.id,l.generation);
            traits(t,l.shape,l.home,l.work,l.wish,l.losses,l.day);
            if(l.hearth!=null)t.putLong("Hearth",l.hearth.asLong());
            t.putInt("Deals",l.gifts);t.putInt("Training",l.training);t.putInt("Lessons",l.lessons);t.putInt("Research",l.research);
            if(l.hasReturn())t.put("HandReturn",encode.apply(l.waiting));
            if(l.apologised)t.putBoolean("Apology",true);
            t.putLong("Next",l.next);living.add(t);
        });
        for(var old:former.values()){
            var t=header(old.account,old.id,old.generation);
            traits(t,old.shape,old.home,old.work,old.wish,old.losses,old.since);
            t.putString("Name",old.name);t.putInt("Seat",old.seat);
            t.putInt("Finds",old.identified);t.putInt("Seen",old.seen);
            if(!old.token.isEmpty())t.put("Token",encode.apply(old.token));
            if(!old.hat.isEmpty())t.put("Hat",encode.apply(old.hat));
            hall.add(t);
        }
        shelves.forEach((key,list)->{
            for(ItemStack item:list){
                if(item.isEmpty())continue;
                var t=new NbtCompound();t.putInt("Shelf",key);t.put("Object",encode.apply(item));gifts.add(t);
            }
        });
        for(UUID id:accepted){var t=new NbtCompound();t.putUuid("Seal",id);seals.add(t);}
        if(!living.isEmpty())root.put("Lives",living);
        if(!hall.isEmpty())root.put("Ancestors",hall);
        if(!gifts.isEmpty())root.put("Treasures",gifts);
        if(!seals.isEmpty())root.put("Exchanged",seals);
    }
    void load(NbtCompound root,Function<NbtCompound,ItemStack> decode){
        accounts.load(root);errands.load(root,decode);
        var sold=root.getCompound("KeepsakeBuyers");
        for(int i=1;i<=GUESTS;i++){
            String name=sold.getString("House"+i);
            if(!name.isBlank())takers.put(i,name);
        }
        kettle=limit(root.getInt("MarketPot"),-4,3);
        for(boolean active:new boolean[]{true,false}){
            NbtList rows=root.getList(active?"Lives":"Ancestors",NbtElement.COMPOUND_TYPE);
            for(int i=0;i<rows.size();i++){
                var t=rows.getCompound(i);
                if(!t.containsUuid("Account")||!t.containsUuid("Id"))continue;
                UUID account=t.getUuid("Account"),id=t.getUuid("Id");
                Life l=new Life(id);
                l.generation=Math.max(1,t.getInt("Generation"));
                l.losses=t.getInt("Price")&31;l.shape=limit(t.getInt("Body"),0,6);
                l.day=t.getLong("Day");l.home=limit(t.getInt("Home"),0,2);
                l.work=limit(t.getInt("Work"),1,6);l.wish=limit(t.getInt("Wish"),1,GUESTS);
                if(active){
                    if(l.lost(HAND)&&t.contains("HandReturn"))l.waiting=decode.apply(t.getCompound("HandReturn"));
                if(t.contains("Hearth"))l.hearth=BlockPos.fromLong(t.getLong("Hearth"));
                    l.gifts=t.getInt("Deals")&63;l.training=t.getInt("Training");l.lessons=t.getInt("Lessons");l.research=t.getInt("Research");
                if(l.research<0||l.research>3)l.research=0;
                    l.apologised=t.getBoolean("Apology");l.next=t.getLong("Next");
                    present.put(account,l);
                }else if(l.resident()){
                    int seat=Math.max(0,t.getInt("Seat"));nextSeat=Math.max(nextSeat,seat+1);
                    former.put(id,new Former(account,id,l.generation,t.getString("Name"),seat,l.shape,l.home,
                            l.work,l.wish,l.losses,l.day,t.getInt("Finds"),t.getInt("Seen"),
                            t.contains("Token")?decode.apply(t.getCompound("Token")):ItemStack.EMPTY,
                            t.contains("Hat")?decode.apply(t.getCompound("Hat")):ItemStack.EMPTY));
                }
            }
        }
        names.addAll(former.values());
        NbtList gifts=root.getList("Treasures",NbtElement.COMPOUND_TYPE);
        for(int i=0;i<gifts.size();i++){
            var t=gifts.getCompound(i);
            if(!t.contains("Object"))continue;
            var object=decode.apply(t.getCompound("Object"));
            if(!object.isEmpty())shelves.computeIfAbsent(t.getInt("Shelf"),k->new ArrayList<>()).add(object);
        }
        NbtList seals=root.getList("Exchanged",NbtElement.COMPOUND_TYPE);
        for(int i=0;i<seals.size();i++){
            var t=seals.getCompound(i);if(t.containsUuid("Seal"))accepted.add(t.getUuid("Seal"));
        }
    }
}
