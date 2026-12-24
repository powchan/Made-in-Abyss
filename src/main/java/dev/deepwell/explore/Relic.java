package dev.deepwell.explore;

import dev.deepwell.world.Stratum;
import java.util.Locale;

/** Pairs have stable, explicit discovery bits. The crown is obtained outside the pairs. */
public enum Relic {
    STAR_COMPASS(0, 4, 5), EMBER_LENS(1, 4, 3),
    WIND_MANTLE(2, 3, 17), SILK_SPINDLE(3, 3, 6),
    CLIFF_HOOK(4, 2, 9), SOUNDING_PICK(5, 3, 12),
    THORN_SALVE(6, 2, 40), WARD_SHELL(7, 2, 30),
    TIDE_LUNG(8, 2, 42), FROST_EYE(9, 1, 14),
    FATE_MIRROR(10, 1, 68), LIFE_STONE(11, 1, 50),
    SUN_CANNON(12, 0, 32), SOUL_LAMP(13, 0, 0),
    ABYSS_CROWN(14, 0, 120);

    public final String id;
    public final int bit, grade, seconds;

    Relic(int index, int grade, int seconds) {
        id = name().toLowerCase(Locale.ROOT);
        bit = 1 << index;
        this.grade = grade;
        this.seconds = seconds;
    }

    public int worth() { return 5 - grade; }
    public int signal() { return worth() * 3; }

    public static Relic find(Stratum layer, boolean second) {
        return values()[2 * layer.ordinal() + (second ? 1 : 0)];
    }
}
