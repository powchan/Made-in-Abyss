package dev.deepwell.explore;

import dev.deepwell.world.Stratum;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;

/** Retained for loading old worlds, but excluded from the survival and creative catalogs. */
public final class LegacyRituals {
    private LegacyRituals() {}
    private static final Set<String> ITEMS = retiredItems();

    private static Set<String> retiredItems() {
        var names = new HashSet<>(Set.of("calling_bell","primal_heart","abyss_crown","relay","deep_relay"));
        for (var layer : Stratum.values()) {
            for (String suffix : new String[]{"altar","trophy","token","wild_heart","arm"})
                names.add(layer.id+"_"+suffix);
        }
        return Set.copyOf(names);
    }

    public static boolean hidden(String path) { return ITEMS.contains(path); }

    public static boolean hidden(Item item) {
        var id=Registries.ITEM.getId(item);
        return id!=null && id.getNamespace().equals("deepwell") && hidden(id.getPath());
    }
}
