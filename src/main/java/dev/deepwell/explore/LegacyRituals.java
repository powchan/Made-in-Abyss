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
        var names = new HashSet<>(Set.of("calling_bell","primal_heart","abyss_crown","relay","deep_relay","star_chime"));
        for(var relic:Relic.values())if(!relic.current())names.add(relic.id);
        for (var layer : Stratum.values()) {
            for (String suffix : new String[]{"altar","trophy","token","wild_heart","arm"})
                names.add(layer.id+"_"+suffix);
        }
        for(var layer:Stratum.values()){
            for(String suffix:new String[]{"wild_coat","wild_nectar","wild_vane","wild_plate","wild_fang","wild_shell","wild_gland","wild_pearl","prize","guide","rune","vault","trap"})
                names.add(layer.id+"_"+suffix);
            if(layer==Stratum.FAULT||layer.ordinal()>=Stratum.SEA.ordinal())
                for(String suffix:new String[]{"leaf","mushroom","fruit","berry","herb","cap","tea","ration","meal","skewer"})
                    names.add(layer.id+"_"+suffix);
        }
        names.add("vortex_nest");
        return Set.copyOf(names);
    }

    private static final Set<String> CURRENT_ANIMALS=Set.of(
            "rim_hammerbeak","rim_gankimasu","rim_gokouge","forest_rohana",
            "forest_ottobasu","forest_inbyo","fault_madokajack","fault_neritantan",
            "goblets_takeguma","goblets_onitsuchibashi","goblets_kuongatari","sea_kassyogashira",
            "sea_hamashirama","city_mizoujack","vortex_abductor","city_yadone",
            "city_daiokaburi","rim_sakawatari","fault_amakagame","sea_edusan","city_local","forest_carrion","goblets_orbpiercer",
            "city_weaver","city_cook","city_turbinid","rim_crimsonjaw",
            "city_mist","vortex_tidebird","goblets_springfish");
    public static boolean hidden(String path) {
        if(path.endsWith("_spawn_egg"))return !CURRENT_ANIMALS.contains(path.substring(0,path.length()-10));
        return ITEMS.contains(path);
    }

    public static boolean hidden(Item item) {
        var id=Registries.ITEM.getId(item);
        return id!=null && id.getNamespace().equals("deepwell") && hidden(id.getPath());
    }
}
