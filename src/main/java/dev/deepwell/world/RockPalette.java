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
    private static final Block[] ROCK = {STONE, TUFF, DRIPSTONE_BLOCK, ANDESITE, DEEPSLATE, TERRACOTTA, BLACKSTONE};
    private static final Block[] STRIPE = {ANDESITE, MOSSY_COBBLESTONE, GRANITE, CYAN_TERRACOTTA, TUFF, RED_SANDSTONE, OBSIDIAN};
    private static final Block[] DEEP = {TUFF, DEEPSLATE, BROWN_TERRACOTTA, DIORITE, POLISHED_BASALT, BROWN_TERRACOTTA, POLISHED_BLACKSTONE};
    private static final Block[] FLOOR = {GRASS_BLOCK, MOSS_BLOCK, DRIPSTONE_BLOCK, MOSS_BLOCK, PACKED_ICE, SMOOTH_SANDSTONE, BLACKSTONE};
    private static final Block[] PATCH = {MOSS_BLOCK, PODZOL, COARSE_DIRT, TUFF, SNOW_BLOCK, CUT_RED_SANDSTONE, AMETHYST_BLOCK};

    private static final int PAD=16;
    private final byte[] seam=new byte[HEIGHT+PAD*2];
    private static final BlockState FLOOR_GLOW=GLOW_LICHEN.getDefaultState()
            .with(net.minecraft.state.property.Properties.DOWN,true);

    RockPalette(long seed) {
        this.seed=seed;
        // Unequal beds meet across chunks, even where the shaft curves.
        // Build once per palette, never once per block or in a tick.
        for(int start=0;start<seam.length;){
            long sample=Noise.mix(seed+9231L+start*17681L);
            int length=12+(int)(sample&15);
            int accent=1+(int)(sample>>>9&3);
            int core=4+(int)(sample>>>15&3);
            int deep=length-2-(int)(sample>>>22&3);
            for(int v=0;v<length&&start+v<seam.length;v++)
                seam[start+v]=(byte)(v<accent?1:v>=core&&v<core+3?2:v>=deep?3:0);
            start+=length;
        }
    }

    static boolean cityRock(BlockState state){
        int i=CITY.ordinal();
        return state.isOf(ROCK[i])||state.isOf(DEEP[i])||state.isOf(STRIPE[i])||state.isOf(LOCAL[i])
                ||state.isOf(FLOOR[i])||state.isOf(PATCH[i])||state.isOf(ORES[i])
                ||state.isOf(Content.PRISM_ORE)||state.isOf(Content.ECHO_ORE)||state.isOf(GOLD_ORE)||state.isOf(OCHRE_FROGLIGHT);
    }

    void fill(Landform.Column c, BlockState[] column) {
        int cover = 0;
        int offset=PAD+(int)(c.detail * 3.7 + c.ridge * 7);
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
            int bedding=seam[i+offset];
            Block block;
            if (cover == 0) block = patch ? PATCH[band] : FLOOR[band];
            else if (cover < 4 && band < 2) block = DIRT;
            else if (bedding==1) block = STRIPE[band];
            else if (bedding==3 || c.ridge < -.54) block = DEEP[band];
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
            } else if (cover>0 && bedding==2) {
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
                // The field returns light from beneath the ledges. Use low,
                // static light on the ground instead of a fullbright sky,
                // packets, invisible solid blocks or dynamic light updates.
                else if(band>=2 && c.radius<126 && plant>224 &&
                        Math.abs(c.detail+.34*c.ridge+.08*(band-4))<.20)
                    column[i+1]=FLOOR_GLOW;
            }
            cover++;
        }
    }
}
