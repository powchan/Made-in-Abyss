package dev.deepwell.explore;

import dev.deepwell.wild.FieldJournal;
import dev.deepwell.world.Stratum;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;

/** One small, server-owned ledger shared across dimensions. No chunk tickets or per-tick mail checks. */
public final class Folio extends PersistentState {
    public static final int CAPACITY = 8;
    private static final Type<Folio> TYPE = new Type<>(Folio::new, Folio::read, null);
    private final HashMap<UUID, Record> records = new HashMap<>();

    public final VillageBook village=new VillageBook(this);

    // A letter is addressed to the player's surface mailbox like a chest in the world.
    // Personal knowledge, ascent payments and the travel clock belong to one explorer.
    void nextExplorer(UUID account){
        var fresh=new Record();
        fresh.mail.addAll(page(account).mail);
        records.put(account,fresh);
        markDirty();
    }
    void forgetResearch(UUID account){
        var entry=page(account);
        entry.studies.clear();
        entry.known=0;
        markDirty();
    }

    private static final class Record {
        private int visited, known;
        private int ascentPass;
        private boolean hollow, recovered;
        private DiveTime trip;
        private final java.util.BitSet sightings=new java.util.BitSet(),studies=new java.util.BitSet();
        private final List<Parcel> mail = new ArrayList<>();
    }

    public record Parcel(long arrival, ItemStack cargo) {}

    public static Folio get(ServerWorld world) {
        return world.getServer().getOverworld().getPersistentStateManager().getOrCreate(TYPE, "deepwell_folio");
    }

    private Record page(UUID id) { return records.computeIfAbsent(id, key -> new Record()); }
    public boolean recoverMemory(UUID id) {
        Record entry=page(id);
        if(entry.recovered)return false;
        entry.recovered=true;
        markDirty();
        return true;
    }
    public DiveTime journey(UUID id){return page(id).trip;}
    public void recordTime(UUID id,Stratum layer){
        var entry=page(id);
        if(entry.trip==null||entry.trip.finished())
            entry.trip=new DiveTime(Relic.counted(entry.known),entry.sightings.cardinality());
        entry.trip.step(layer);
        markDirty();
    }
    public boolean finishJourney(UUID id){
        var entry=page(id);
        if(entry.trip==null||entry.trip.finished())return false;
        entry.trip.close(Relic.counted(entry.known),entry.sightings.cardinality());
        markDirty();
        return true;
    }
    private static net.minecraft.text.Text elapsed(long ticks){
        long minutes=ticks*60/1000;
        return net.minecraft.text.Text.translatable("deepwell.trip.elapsed",minutes/1440,minutes/60%24,minutes%60);
    }
    public net.minecraft.text.Text report(UUID id){
        var entry=page(id);
        var trip=entry.trip;
        if(trip==null)return net.minecraft.text.Text.translatable("deepwell.trip.empty");
        return net.minecraft.text.Text.translatable(trip.finished()?"deepwell.trip.last":"deepwell.trip.here",
                trip.deepest().numeral,net.minecraft.text.Text.translatable(trip.deepest().key()),
                trip.finds(Relic.counted(entry.known)),trip.observations(entry.sightings.cardinality()))
                .formatted(net.minecraft.util.Formatting.GOLD)
                .append(net.minecraft.text.Text.translatable("deepwell.trip.time",elapsed(trip.surface()),
                        elapsed(trip.subjective())).formatted(net.minecraft.util.Formatting.AQUA));
    }

    public int known(UUID id) { return page(id).known; }
    public int visited(UUID id) { return page(id).visited; }
    public boolean observe(UUID id,int position,boolean studied){
        if(position<0||position>=FieldJournal.COUNT)return false;
        if(studied&&village.life(id).lost(VillageBook.MEMORY))studied=false;
        var entry=page(id);
        boolean fresh=!entry.sightings.get(position);
        if(fresh||studied&&!entry.studies.get(position)){
            entry.sightings.set(position);
            if(studied)entry.studies.set(position);
            markDirty();
        }
        return fresh;
    }
    public java.util.BitSet sightings(UUID id){return (java.util.BitSet)page(id).sightings.clone();}
    public java.util.BitSet studies(UUID id){return (java.util.BitSet)page(id).studies.clone();}

    public void visit(UUID id, Stratum layer) {
        Record entry = page(id);
        int old = entry.visited;
        entry.visited |= 1 << layer.ordinal();
        if (old != entry.visited) markDirty();
    }

    public boolean identify(UUID id, Relic relic) {
        if(village.life(id).lost(VillageBook.MEMORY))return false;
        Record entry = page(id);
        int old = entry.known;
        entry.known |= relic.bit;
        if (old == entry.known) return false;
        markDirty();
        return true;
    }

    /** A pass is paid for in one specific stratum. Zero means no protection. */
    public int pass(UUID id) { return page(id).ascentPass; }
    public void pass(UUID id,int layer) {
        var entry=page(id);
        if (entry.ascentPass==layer) return;
        entry.ascentPass=layer;
        markDirty();
    }
    public boolean hollow(UUID id) { return page(id).hollow; }
    public void hollow(UUID id,boolean value) {
        var entry=page(id);
        if (entry.hollow==value) return;
        entry.hollow=value;
        markDirty();
    }

    public int pending(UUID id) { return page(id).mail.size(); }

    public boolean post(UUID id, ItemStack cargo, long arrival) {
        var box = page(id).mail;
        if (box.size() >= CAPACITY || cargo.isEmpty()) return false;
        box.add(new Parcel(arrival, cargo.copy()));
        box.sort(java.util.Comparator.comparingLong(Parcel::arrival));
        markDirty();
        return true;
    }

    public long waitTime(UUID id, long now) {
        var box = page(id).mail;
        return box.isEmpty() ? -1 : Math.max(0L, box.get(0).arrival() - now);
    }

    public ItemStack collect(UUID id, long now) {
        if (waitTime(id, now) != 0) return ItemStack.EMPTY;
        markDirty();
        return page(id).mail.remove(0).cargo();
    }

    public static Folio read(NbtCompound root) {
        Folio book = new Folio();
        NbtList pages = root.getList("Pages", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < pages.size(); i++) {
            var tag = pages.getCompound(i);
            if (!tag.containsUuid("Explorer")) continue;
            UUID id = tag.getUuid("Explorer");
            var entry = book.page(id);
            entry.known = tag.getInt("Known");
            entry.trip=DiveTime.read(tag.getLongArray("Journey"));
            entry.visited = tag.getInt("Visited");
            int pass=tag.getInt("AscentPass");
            entry.ascentPass=(pass==6||pass==7)?pass:0;
            entry.hollow=tag.getBoolean("Hollow");
            entry.recovered=tag.getBoolean("Recovered");
            entry.studies.or(java.util.BitSet.valueOf(tag.getLongArray("Studies")).get(0,FieldJournal.COUNT));
            entry.sightings.or(java.util.BitSet.valueOf(tag.getLongArray("Sightings")).get(0,FieldJournal.COUNT));
            entry.sightings.or(entry.studies);
            NbtList mail = tag.getList("Mail", NbtElement.COMPOUND_TYPE);
            for (int j = 0; j < Math.min(CAPACITY, mail.size()); j++) {
                var parcel = mail.getCompound(j);
                book.post(id, ItemStack.fromNbt(parcel.getCompound("Cargo")), parcel.getLong("Arrival"));
            }
        }
        book.village.load(root, cargo -> ItemStack.fromNbt(cargo));
        book.setDirty(false);
        return book;
    }

    @Override public NbtCompound writeNbt(NbtCompound root) {
        NbtList pages = new NbtList();
        records.forEach((id, entry) -> {
            if (entry.known == 0 && entry.visited == 0 && entry.mail.isEmpty() && entry.sightings.isEmpty()
                    && !entry.hollow && !entry.recovered && entry.ascentPass==0 && entry.trip==null) return;
            var tag = new NbtCompound();
            tag.putUuid("Explorer", id);
            tag.putInt("Known", entry.known);
            if(entry.trip!=null)tag.putLongArray("Journey",entry.trip.save());
            tag.putInt("Visited", entry.visited);
            if(entry.hollow) tag.putBoolean("Hollow",true);
            if(entry.recovered) tag.putBoolean("Recovered",true);
            if(entry.ascentPass!=0) tag.putInt("AscentPass",entry.ascentPass);
            tag.putLongArray("Sightings",entry.sightings.toLongArray());
            tag.putLongArray("Studies",entry.studies.toLongArray());
            var mail = new NbtList();
            for (Parcel parcel : entry.mail) {
                var saved = new NbtCompound();
                saved.putLong("Arrival", parcel.arrival());
                saved.put("Cargo", parcel.cargo().writeNbt(new NbtCompound()));
                mail.add(saved);
            }
            tag.put("Mail", mail);
            pages.add(tag);
        });
        village.save(root, item -> item.writeNbt(new NbtCompound()));
        root.put("Pages", pages);
        return root;
    }
}
