package dev.deepwell.world;

import dev.deepwell.Content;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import static net.minecraft.block.Blocks.*;
import static dev.deepwell.world.Stratum.*;

final class RockPalette {
    private final long seed;
    private static final Block[] LOCAL = local("crag");
    private static final Block[] ORES = local("ore");
    private static Block[] local(String key) {
        Block[] result=new Block[7];
        for(Stratum s:Stratum.values())result[s.ordinal()]=dev.deepwell.depth.Band.of(s).block(key);
        return result;
    }
    private static final Block[] ROCK = {STONE, TUFF, DRIPSTONE_BLOCK, CALCITE, DEEPSLATE, TERRACOTTA, BLACKSTONE};
    private static final Block[] STRIPE = {ANDESITE, MOSSY_COBBLESTONE, GRANITE, PINK_TERRACOTTA, TUFF, RED_SANDSTONE, OBSIDIAN};
    private static final Block[] DEEP = {TUFF, DEEPSLATE, BROWN_TERRACOTTA, DIORITE, POLISHED_BASALT, BROWN_TERRACOTTA, POLISHED_BLACKSTONE};
    private static final Block[] FLOOR = {GRASS_BLOCK, MOSS_BLOCK, DRIPSTONE_BLOCK, MOSS_BLOCK, PACKED_ICE, SMOOTH_SANDSTONE, BLACKSTONE};
    private static final Block[] PATCH = {MOSS_BLOCK, PODZOL, COARSE_DIRT, PINK_TERRACOTTA, SNOW_BLOCK, CUT_RED_SANDSTONE, AMETHYST_BLOCK};

    RockPalette(long seed) { this.seed = seed; }

    void fill(Landform.Column c, BlockState[] column) {
        int cover = 0;
        int offset = (int)(c.detail * 1.8 + c.ridge * 5);
        boolean patch = c.detail + c.ridge > .33;
        for (int y = TOP - 1; y >= MIN_Y; y--) {
            int i = y - MIN_Y;
            if (!c.rock(y)) {
                cover = 0;
                Block fluid = y <= Landform.SEA_Y && y > Landform.SEA_Y - 8 && c.basin()
                        ? (y == Landform.SEA_Y && c.detail > -.26 ? PACKED_ICE : WATER) : AIR;
                column[i] = fluid.getDefaultState();
                continue;
            }
            if (i == 0) {
                column[i] = BEDROCK.getDefaultState();
                continue;
            }
            int band = Stratum.at(y).ordinal();
            int bedding = Math.floorMod(y + offset, 18);
            Block block;
            if (cover == 0) block = patch ? PATCH[band] : FLOOR[band];
            else if (cover < 4 && band < 2) block = DIRT;
            else if (bedding <= 2 || bedding == 11) block = STRIPE[band];
            else if (bedding > 12 || c.ridge < -.54) block = DEEP[band];
            else block = ROCK[band];
            if (band==6 && cover==0 && y==c.floor && c.radius<51) {
                if (c.radius<3) block = c.radius<1.4 ? Content.STAR_ORE : PEARLESCENT_FROGLIGHT;
                else if (c.whorl > .92) block = CRYING_OBSIDIAN;
                else if (c.whorl > .57) block = AMETHYST_BLOCK;
                else if (c.whorl > .29) block = BLUE_TERRACOTTA;
                else block = c.whorl < -.72 ? OBSIDIAN : BLACKSTONE;
            }
            // Scarce exposed light sources help identify routes. Subsurface nodules
            // can also be found by tunnelling instead of following a designated path.
            long bits = Noise.hash(seed + 303, c.x, y, c.z);
            int chance = (int)(bits & 65535);
            if (chance < (cover == 0 ? 900 : 72)) {
                if (band == 6 && ((bits >>> 17) & 7) == 0) block = Content.STAR_ORE;
                else if (band >= 3 && ((bits >>> 17) & 3) == 1) block = Content.PRISM_ORE;
                else block = Content.ECHO_ORE;
            } else if (chance < 156 && cover > 3) {
                block = switch (band) {
                    case 0 -> COPPER_ORE;
                    case 1 -> COAL_ORE;
                    case 2 -> IRON_ORE;
                    case 3 -> AMETHYST_BLOCK;
                    case 4 -> DEEPSLATE_REDSTONE_ORE;
                    case 5 -> GOLD_ORE;
                    default -> DEEPSLATE_DIAMOND_ORE;
                };
            } else if (chance >= 1800 && chance < (cover==0?2220:1996)) {
                block=ORES[band];
            } else if (cover>0 && (bedding==5||bedding==6||bedding==7)) {
                block=LOCAL[band];
            } else if (chance > 65415 && cover == 0) {
                block = switch (band) {
                    case 0, 1 -> SHROOMLIGHT;
                    case 2, 5 -> OCHRE_FROGLIGHT;
                    case 3, 6 -> PEARLESCENT_FROGLIGHT;
                    default -> SEA_LANTERN;
                };
            }
            column[i] = block.getDefaultState();
            if (cover == 0 && i + 1 < HEIGHT && column[i+1].isAir() && (block == FLOOR[band] || block == PATCH[band])) {
                Block small = null;
                int plant = (int)((bits >>> 32) & 255);
                if ((band == 0 || band == 1 || (band == 3 && !patch)) && plant < 64) {
                    small = plant < 4 ? (band == 3 ? PINK_TULIP : AZURE_BLUET) : (plant < 21 ? FERN : SHORT_GRASS);
                } else if (band == 4 && plant < 44 && block == SNOW_BLOCK) small = SNOW;
                else if (band == 6 && plant < 7 && c.radius > 18) small = SMALL_AMETHYST_BUD;
                if (small != null) column[i + 1] = small.getDefaultState();
            }
            cover++;
        }
    }
}
