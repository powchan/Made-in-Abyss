package dev.deepwell.explore;

import dev.deepwell.world.Stratum;
import java.util.List;
import java.util.Locale;

/** The first fifteen bits are permanent save identifiers. Never recycle an
 * old discovery for a different object. Grades are used for the in-game
 * appraisal and safe ascent system. The depth assignments are game design. */
public enum Relic {
    STAR_COMPASS(0, 4, 5), EMBER_LENS(1, 4, 0),
    WIND_MANTLE(2, 3, 0), SILK_SPINDLE(3, 3, 0),
    CLIFF_HOOK(4, 2, 0), SOUNDING_PICK(5, 3, 0),
    THORN_SALVE(6, 2, 0), WARD_SHELL(7, 2, 0),
    TIDE_LUNG(8, 2, 0), FROST_EYE(9, 1, 0),
    FATE_MIRROR(10, 1, 0), LIFE_STONE(11, 2, 0),
    SUN_CANNON(12, 0, 0), SOUL_LAMP(13, 0, 0),
    ABYSS_CROWN(14, 0, 0),
    SUN_SPHERE(15,4,3), SCALE_UMBRELLA(16,4,0),
    FROST_WEAVE(17,3,2), GOLD_SHAKER(18,2,4),
    WEATHER_VANE(19,2,2), GHOST_SEEK(20,1,4),
    IRON_SHEARS(21,1,2), WATER_CUP(22,1,18),
    THOUSAND_WEDGE(23,1,35), BLAZE_REAP(24,1,7),
    STAR_THREAD(25,0,5), UNHEARD_BELL(26,0,80);

    public final String id;
    public final int bit, grade, seconds;
    public static final List<Relic> JOURNAL=List.of(
            STAR_COMPASS,SUN_SPHERE, SCALE_UMBRELLA,FROST_WEAVE, GOLD_SHAKER,WEATHER_VANE,
            GHOST_SEEK,IRON_SHEARS, WATER_CUP,LIFE_STONE, THOUSAND_WEDGE,BLAZE_REAP,
            STAR_THREAD,UNHEARD_BELL);
    public static final int COLLECTION=JOURNAL.stream().mapToInt(r->r.bit).reduce(0,(a,b)->a|b);

    Relic(int index, int grade, int seconds) {
        id = name().toLowerCase(Locale.ROOT);
        bit = 1 << index;
        this.grade = grade;
        this.seconds = seconds;
    }
    public boolean current(){return (COLLECTION&bit)!=0;}
    public boolean offering(){return grade<=1 && this!=ABYSS_CROWN;}
    public int worth() { return 5 - grade; }
    public int signal() { return worth() * 3; }
    public static int counted(int previouslyKnown){return Integer.bitCount(previouslyKnown&COLLECTION);}
    // Each pair belongs to the same object. Reopening the inventory, handing
    // it to a friend, or using another bench cannot roll new candidates.
    private static final Relic[][] LENSES={
        JOURNAL.toArray(Relic[]::new),
        {SUN_SPHERE,SCALE_UMBRELLA, WEATHER_VANE,SUN_SPHERE, WEATHER_VANE,FROST_WEAVE,
         IRON_SHEARS,WATER_CUP, IRON_SHEARS,LIFE_STONE, BLAZE_REAP,IRON_SHEARS, UNHEARD_BELL,THOUSAND_WEDGE},
        {SCALE_UMBRELLA,STAR_COMPASS, FROST_WEAVE,SCALE_UMBRELLA, GOLD_SHAKER,SCALE_UMBRELLA,
         WATER_CUP,GHOST_SEEK, GHOST_SEEK,LIFE_STONE, THOUSAND_WEDGE,WATER_CUP, BLAZE_REAP,STAR_THREAD},
        {FROST_WEAVE,SUN_SPHERE, STAR_COMPASS,GOLD_SHAKER, FROST_WEAVE,WEATHER_VANE,
         IRON_SHEARS,GHOST_SEEK, WATER_CUP,LIFE_STONE, BLAZE_REAP,THOUSAND_WEDGE, UNHEARD_BELL,STAR_THREAD}
    };
    public static Relic find(Stratum layer,boolean second,int profile){
        return LENSES[profile>=0&&profile<LENSES.length?profile:0][2*layer.ordinal()+(second?1:0)];
    }
    public static Relic find(Stratum layer, boolean second) {
        return find(layer,second,0);
    }
}
