package dev.deepwell.ruins;

import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;

/** Private progress keyed by explorer and the absolute position of the reward.
 * A completed puzzle stays unlocked across restarts. Reads of an untouched site do not grow the save. */
public final class TrialLedger extends PersistentState {
    private static final Type<TrialLedger> TYPE = new Type<>(TrialLedger::new,TrialLedger::read,null);
    private final Map<Key,Entry> data=new HashMap<>();
    private record Key(UUID player,long site) {}
    public record Entry(int bits,long deadline,boolean solved,boolean claimed) {
        public static final Entry EMPTY=new Entry(0,0,false,false);
        public Entry reward(){return new Entry(0,0,true,true);}
        public boolean expired(long tick){return !solved&&deadline!=0&&tick>=deadline;}
    }
    public static TrialLedger get(ServerWorld w){
        return w.getServer().getOverworld().getPersistentStateManager().getOrCreate(TYPE,"deepwell_halls");
    }
    public Entry read(UUID p,long site){return data.getOrDefault(new Key(p,site),Entry.EMPTY);}
    public void put(UUID p,long site,Entry e) {
        var k=new Key(p,site);
        if(e.equals(Entry.EMPTY))data.remove(k);
        else data.put(k,e);
        markDirty();
    }
    public static TrialLedger read(NbtCompound nbt) {
        var book=new TrialLedger();
        var rows=nbt.getList("Puzzles",NbtElement.COMPOUND_TYPE);
        for(int i=0;i<rows.size();i++){
            var tag=rows.getCompound(i);
            if(!tag.containsUuid("Player")||!tag.contains("Vault"))continue;
            boolean claimed=tag.getBoolean("Claimed");
            var key=new Key(tag.getUuid("Player"),tag.getLong("Vault"));
            book.data.put(key,new Entry(tag.getInt("Bits")&63,tag.getLong("End"),tag.getBoolean("Solved")||claimed,claimed));
        }
        return book;
    }
    @Override public NbtCompound writeNbt(NbtCompound nbt) {
        NbtList list=new NbtList();
        data.forEach((k,e)->{
            var row=new NbtCompound();
            row.putUuid("Player",k.player);row.putLong("Vault",k.site);
            row.putInt("Bits",e.bits);row.putLong("End",e.deadline);
            row.putBoolean("Solved",e.solved);row.putBoolean("Claimed",e.claimed);
            list.add(row);
        });
        nbt.put("Puzzles",list);
        return nbt;
    }
}
