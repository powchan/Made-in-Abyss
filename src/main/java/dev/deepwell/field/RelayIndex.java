package dev.deepwell.field;

import dev.deepwell.block.RelayEntity;
import java.util.ArrayList;
import java.util.WeakHashMap;
import net.minecraft.world.chunk.WorldChunk;

/** Values contain only immutable coordinates and settings, never a world or chunk.
 * Load state is checked by Survey on every query. A replacement chunk is a new key. */
final class RelayIndex {
    private static final FieldModel.Relay[] EMPTY = new FieldModel.Relay[0];
    private record Snapshot(long revision, FieldModel.Relay[] relays) {}
    private static final ThreadLocal<WeakHashMap<WorldChunk,Snapshot>> CHUNKS =
            ThreadLocal.withInitial(WeakHashMap::new);

    private RelayIndex() {}

    static FieldModel.Relay[] get(WorldChunk chunk) {
        var entities=chunk.getBlockEntities();
        if (entities.isEmpty()) return EMPTY;
        var pos=chunk.getPos();
        var index=CHUNKS.get();
        long revision=RelayEntity.revision(pos.x,pos.z);
        var previous=index.get(chunk);
        if (previous!=null && previous.revision==revision) return previous.relays;
        var active=new ArrayList<FieldModel.Relay>();
        for (var e:entities.values()) if (e instanceof RelayEntity marker) {
            var relay=marker.describe();
            if (relay!=null) active.add(relay);
        }
        var relays=active.toArray(EMPTY);
        index.put(chunk,new Snapshot(revision,relays));
        return relays;
    }

    static void clear() { CHUNKS.remove(); }
}
