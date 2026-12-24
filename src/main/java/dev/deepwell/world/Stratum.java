package dev.deepwell.world;

/** One coordinate system for the terrain, biome source, field, HUD and tests. */
public enum Stratum {
    RIM("rim", "I", 0x8EE2A0),
    FOREST("forest", "II", 0x56D9B0),
    FAULT("fault", "III", 0xF0A56F),
    GOBLETS("goblets", "IV", 0xED98C5),
    SEA("sea", "V", 0x80D4FF),
    CITY("city", "VI", 0xF8CB69),
    VORTEX("vortex", "VII", 0xC6A2FF);

    public static final int MIN_Y = -384;
    public static final int SPAN = 96;
    public static final int HEIGHT = 7 * SPAN;
    public static final int TOP = MIN_Y + HEIGHT;
    private static final Stratum[] ALL = values();

    public final String id;
    public final String numeral;
    public final int color;

    Stratum(String id, String numeral, int color) {
        this.id = id;
        this.numeral = numeral;
        this.color = color;
    }

    public int top() { return TOP - ordinal() * SPAN - 1; }
    public int bottom() { return top() - SPAN + 1; }
    public String key() { return "biome.deepwell." + id; }

    public static Stratum at(int y) {
        if (y >= TOP) return RIM;
        if (y < MIN_Y) return VORTEX;
        return ALL[(TOP - 1 - y) / SPAN];
    }
}
