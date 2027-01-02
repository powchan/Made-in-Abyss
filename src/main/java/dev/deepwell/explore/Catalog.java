package dev.deepwell.explore;

import dev.deepwell.fauna.Fauna;
import dev.deepwell.item.ExplorerItem;
import dev.deepwell.world.Stratum;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Rarity;

import static dev.deepwell.Deepwell.id;

public final class Catalog {
    private Catalog() {}
    private static final List<Item> ITEMS = new ArrayList<>();
    private static final EnumMap<Relic,RelicItem> RELICS = new EnumMap<>(Relic.class);
    public static final List<WhistleItem> WHISTLES = new ArrayList<>();
    public static final List<DigBlock> BEDS = new ArrayList<>();
    public static final Item SHARD = material("pottery_shard");
    public static final Item FLUFF = material("soft_fluff");
    public static final Item SILK = material("cliff_silk");
    public static final Item DEW = material("cup_dew");
    public static final Item SALT = material("sea_salt");
    public static final Item PEARL = material("value_pearl");
    public static final Item SPINE = material("venom_spine");
    public static final Item SHELL = material("lantern_shell");
    public static final Item HEART = item("primal_heart", new ExplorerItem(new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item SEALED = item("sealed_relic", new FindItem());
    public static final Item GEBURO = item("geburo_tuft", new GeburoItem());
    public static final Item LENS = item("adjustment_lens", new ExplorerItem(new Item.Settings().maxCount(1)));
    public static final Item PLAN = item("village_map", new VillageMap());
    public static final Item RECORDER = item("recollection", new MemoryItem());
    public static final Item BOAT = item("mail_balloon", new BalloonItem());
    public static final Item BERRY = item("lantern_berry", new Item(new Item.Settings().food(
            new FoodComponent.Builder().hunger(3).saturationModifier(.4f).build())));
    public static final Item HERB_SOUP = stew("herb_soup", StatusEffects.REGENERATION, 8);
    public static final Item SALT_STEW = stew("salt_stew", StatusEffects.HASTE, 90);
    public static final Item CRAB_POT = stew("shell_chowder", StatusEffects.RESISTANCE, 60);

    public static final Item QUILL = item("hammerbeak_quill", new ExplorerItem(new Item.Settings()));
    public static final Item POULTRY = food("hammerbeak_meat", 2);
    public static final Item ROAST_BIRD = food("roast_hammerbeak", 6);
    public static final Item SPICE = item("eternal_fruit", new ExplorerItem(new Item.Settings()));
    public static final Item MISO = item("miso_stick", new ExplorerItem(new Item.Settings()));
    public static final Item LIVER = item("gankimasu_liver", new ExplorerItem(new Item.Settings()));
    public static final Item SMOKED_LIVER = food("smoked_gankimasu_liver", 2);
    public static final Item STORED_LIVER = food("miso_gankimasu_liver", 6);
    public static final Item RIKO_SOUP = stew("riko_soup", StatusEffects.REGENERATION, 14);
    public static final Item BAIT = item("kelp_bait",new dev.deepwell.wild.Bait());
    public static final Item FRIED_TROUT = food("fried_gankimasu", 9);
    public static final Item SASHIMI = food("hamashirama_sashimi", 3);
    public static final Item FRUIT = food("baracocha", 4);
    public static final Item TROUT = food("gankimasu", 2);
    public static final Item ROAST_TROUT = food("roast_gankimasu", 6);
    public static final Item CUT = food("neritantan_meat", 3);
    public static final Item SKEWER = food("neritantan_roast", 8);
    public static final Item MUSHROOM = food("water_mushroom", 2);
    public static final Item EGG = item("dark_egg", new ExplorerItem(new Item.Settings()));
    public static final Item HAMA = food("hamashirama", 1);
    public static final Item CURED = food("salt_hamashirama", 5);
    public static final Item SPRING_EGG = item("mizoujack_egg", new ExplorerItem(new Item.Settings()));
    public static final Item HOT_EGG = food("spring_egg", 3);
    public static final Item ROAST_EGG = food("baked_spring_egg", 7);
    public static final Item SAMPLE = item("still_sample", new StillBottle(new Item.Settings()));
    public static final Item DRESSING = item("field_dressing", new Dressing(new Item.Settings().maxCount(16)));
    public static final Item CYST = item("water_cyst", new ExplorerItem(new Item.Settings()));
    public static final Item PLUME = item("rohana_tail", new ExplorerItem(new Item.Settings()));
    public static final Item STEAK = food("ottobasu_meat", 3);
    public static final Item STEAK_DONE = food("ottobasu_roast", 8);
    public static final Item STEW = stew("abyss_stew", StatusEffects.REGENERATION, 9);
    public static final Item FISH_SOUP = stew("hamashirama_soup", StatusEffects.WATER_BREATHING, 55);
    public static final Item HOT_POT = stew("ottobasu_pot", StatusEffects.RESISTANCE, 45);

    public static final Block RIM_SEAL = block("survey_seal", new FieldBlock(AbstractBlock.Settings.copy(Blocks.DEEPSLATE_TILES).strength(2.5f)));
    public static final Block SILK_LINE = block("dew_thread", new FieldBlock(AbstractBlock.Settings.copy(Blocks.COBWEB).noCollision().nonOpaque().strength(.3f)));
    public static final Block MIST_BUD = block("amagiri_bud", new FieldBlock(AbstractBlock.Settings.copy(Blocks.FERN).noCollision().nonOpaque().luminance(s -> 5)));
    public static final Block UPSTREAM = block("skyfall", new FieldBlock(AbstractBlock.Settings.copy(Blocks.GLASS).nonOpaque().noCollision().strength(.3f).luminance(s -> 4)));
    public static final Block ROOT = block("baracocha_root", new FieldBlock(AbstractBlock.Settings.copy(Blocks.OAK_PLANKS)));
    public static final Block FRUIT_VINE = plant("baracocha_vine", 6);
    public static final Block PITCHER = block("sweet_pitcher", new FieldBlock(AbstractBlock.Settings.copy(Blocks.MUSHROOM_STEM).strength(.55f)));
    public static final Block CUP_SKIN = block("dairakazura", new FieldBlock(AbstractBlock.Settings.copy(Blocks.MUSHROOM_STEM).strength(.7f)));
    public static final Block STEAM = block("cup_pore", new FieldBlock(AbstractBlock.Settings.copy(Blocks.MUSHROOM_STEM).luminance(s -> 9)));
    public static final Block FALSE_BLOOM = block("false_bloom", new FieldBlock(AbstractBlock.Settings.copy(Blocks.POPPY).nonOpaque().noCollision().luminance(s -> 5)));
    public static final Block FLOE = block("hanging_ice", new FieldBlock(AbstractBlock.Settings.copy(Blocks.GLASS).nonOpaque().strength(.8f)));
    public static final Block PAVING = block("old_paving",new OldPaving(AbstractBlock.Settings.create().nonOpaque().noCollision()
            .strength(1.1f).sounds(BlockSoundGroup.DEEPSLATE).ticksRandomly().luminance(s->s.get(OldPaving.MEND)*4)));
    public static final Block PRISM = block("ritual_crystal",new CutPrism(AbstractBlock.Settings.create().nonOpaque().noCollision()
            .strength(.6f).sounds(BlockSoundGroup.AMETHYST_CLUSTER).luminance(s->12)));
    public static final Block SCOUR = block("scoured_sand", new FieldBlock(AbstractBlock.Settings.copy(Blocks.SANDSTONE)));
    public static final Block CRADLE = block("last_dive", new FieldBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).dynamicBounds().nonOpaque().suffocates((s,v,p)->false).blockVision((s,v,p)->false).strength(4).luminance(s -> 8)));
    public static final Block HATCH = block("bell_hatch", new FieldBlock(AbstractBlock.Settings.copy(Blocks.GLASS).dynamicBounds().nonOpaque().suffocates((s,v,p)->false).blockVision((s,v,p)->false).strength(4).luminance(s->5)));
    public static final Block MIMIC = block("water_imitation", new FieldBlock(AbstractBlock.Settings.copy(Blocks.GLASS).nonOpaque().noCollision().strength(.15f)));
    public static final Block TERRACE = block("hot_sinter", new FieldBlock(AbstractBlock.Settings.copy(Blocks.TERRACOTTA)));
    public static final Block IRON_RAIN = block("iron_slag", new FieldBlock(AbstractBlock.Settings.copy(Blocks.RAW_IRON_BLOCK)));
    public static final Block TOLL = block("village_lure", new FieldBlock(AbstractBlock.Settings.copy(Blocks.COPPER_BLOCK).luminance(s -> 7)));
    public static final Block CASE = block("expedition_cache", new FieldBlock(AbstractBlock.Settings.copy(Blocks.OAK_PLANKS)));
    public static final Block RIB = block("whorl_rib", new FieldBlock(AbstractBlock.Settings.copy(Blocks.BONE_BLOCK)));
    public static final Block VEIN = block("whorl_tissue", new FieldBlock(AbstractBlock.Settings.copy(Blocks.NETHERRACK)));
    public static final Block GLEAM = block("tide_rock", new FieldBlock(AbstractBlock.Settings.copy(Blocks.CALCITE).luminance(s -> 12)));
    public static final Block WISP = block("light_filament", new FieldBlock(AbstractBlock.Settings.copy(Blocks.GLASS).nonOpaque().noCollision().strength(.2f).luminance(s -> 7)));
    public static final Block ORGAN = block("spiracle", new FieldBlock(AbstractBlock.Settings.copy(Blocks.BONE_BLOCK).luminance(s -> 5)));
    public static final Block LAP = block("village_lap",new FieldBlock(AbstractBlock.Settings.copy(Blocks.SMOOTH_QUARTZ).luminance(s -> 6)));
    public static final Block COCOON = block("honey_cot",new FieldBlock(AbstractBlock.Settings.copy(Blocks.BROWN_WOOL).luminance(s -> 4)));
    public static final Block DARK_EYE = block("balancing_eye",new FieldBlock(AbstractBlock.Settings.copy(Blocks.TUFF).luminance(s -> 5)));
    public static final Block FOSSIL = block("fossil_wood",new PillarBlock(AbstractBlock.Settings.copy(Blocks.ANDESITE).strength(1.7f).requiresTool()));
    public static final Block REMAINS = block("praying_skeleton",new PrayerRemains(AbstractBlock.Settings.copy(Blocks.BONE_BLOCK).nonOpaque().strength(1.5f)));
    public static final Block VESSEL = block("curse_vessel",new CurseVessel(AbstractBlock.Settings.copy(Blocks.QUARTZ_BLOCK).nonOpaque().strength(3f)));
    public static final Block SCOPE = block("camp_telescope",new CampScope(AbstractBlock.Settings.copy(Blocks.COPPER_BLOCK).nonOpaque().strength(2f)));
    public static final Block HOIST = block("seeker_winch",new FieldBlock(AbstractBlock.Settings.copy(Blocks.COPPER_BLOCK).luminance(s -> 8)));
    public static final Block HEATER = block("hearth_plate", new HeatStone(AbstractBlock.Settings.copy(Blocks.COPPER_BLOCK)
            .luminance(s -> s.get(HeatStone.ON) ? 8 : 0)));
    public static final Block STONE_LIGHT = block("vibration_stone", new VibrationLamp(AbstractBlock.Settings.copy(Blocks.GLOWSTONE)
            .luminance(s -> s.get(VibrationLamp.ON) ? 15 : 0)));
    public static final Block BEAK_SKULL = block("hammerbeak_skull", new BeakSkull(AbstractBlock.Settings.create()
            .strength(1.4f).nonOpaque().sounds(BlockSoundGroup.BONE).pistonBehavior(PistonBehavior.BLOCK)));
    public static final Block BEAK_NEST = block("hammerbeak_nest", new BeakNest(AbstractBlock.Settings.create().nonOpaque().noCollision()
            .strength(.45f).sounds(BlockSoundGroup.GRASS).pistonBehavior(PistonBehavior.BLOCK)));
    public static final Block NEST = plant("black_egg_nest", 0);
    public static final Block THERMAL = plant("hot_egg_nest", 2);
    public static final Block WATER_CAP = plant("water_cap", 4);

    public static final Block PRAYER = stone("prayer_stone", 0);
    public static final Block ENGRAVED = stone("engraved_stone", 2);
    public static final Block TILE = stone("sun_tile", 3);
    public static final Block INLAY = stone("gold_inlay", 6);
    public static final Block BRICKS = stone("shell_bricks", 0);
    public static final Block LAMP = stone("beacon_lamp", 15);
    public static final Block SALT_ROCK = stone("salt_rock", 3);
    public static final Block LOG = block("inverted_log", new PillarBlock(AbstractBlock.Settings.copy(Blocks.OAK_LOG)));
    public static final Block PLANKS = block("inverted_planks", new Block(AbstractBlock.Settings.copy(Blocks.OAK_PLANKS)));
    public static final Block SAINONA = plant("sainona", 0);
    public static final Block FLOWER = plant("eternal_flower", 5);
    public static final Block BUSH = plant("lantern_bush", 11);
    public static final Block BULB = plant("cup_bulb", 7);
    public static final Block ROPE = block("cave_rope", new RopeBlock(AbstractBlock.Settings.create().strength(.35f)
            .sounds(BlockSoundGroup.WOOL).nonOpaque().noCollision().pistonBehavior(PistonBehavior.DESTROY)));
    public static final Block GLOW = Registry.register(Registries.BLOCK, id("glow_spore"), new GlowBlock(
            AbstractBlock.Settings.create().noCollision().nonOpaque().replaceable().dropsNothing().luminance(s -> 14)
                    .sounds(BlockSoundGroup.SPORE_BLOSSOM).pistonBehavior(PistonBehavior.DESTROY)));
    public static final Block POT = block("expedition_pot", new PotBlock(machine()));
    public static final Block BENCH = block("appraisal_bench", new StationBlock(machine()));
    public static final Block SCALE = block("value_scale", new StationBlock(machine()));
    public static final Block BOX = block("mail_box", new StationBlock(machine()));
    public static final Block BELL = block("calling_bell", new StationBlock(machine().luminance(s -> 12)));
    public static final Block MILL = block("mill_axle", new MillAxle(AbstractBlock.Settings.copy(Blocks.STONE_BRICKS).pistonBehavior(PistonBehavior.BLOCK)
            .nonOpaque().strength(2f).sounds(BlockSoundGroup.WOOD)));
    public static final BlockEntityType<MillSpindle> MILL_TYPE = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            id("mill_axle"), FabricBlockEntityTypeBuilder.create(MillSpindle::new, MILL).build());
    public static final Block STAND = block("relic_stand", new StandBlock(machine().luminance(s->s.get(net.minecraft.state.property.Properties.LIT)?15:0)));
    public static final BlockEntityType<StandEntity> STAND_TYPE = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            id("relic_stand"), FabricBlockEntityTypeBuilder.create(StandEntity::new, STAND).build());
    public static final StatusEffect MASKED = effect("masked_trail", StatusEffectCategory.BENEFICIAL, 0x8bcfad);
    public static final StatusEffect DIVING = effect("diving", StatusEffectCategory.BENEFICIAL, 0x66dbde);
    public static final StatusEffect VISION = effect("fault_vision", StatusEffectCategory.HARMFUL, 0xbb87d4);
    public static final StatusEffect NUMB = effect("deprivation", StatusEffectCategory.HARMFUL, 0x64788d);
    public static final StatusEffect HOLLOW = effect("hollowing", StatusEffectCategory.HARMFUL, 0xc25479);
    public static final StatusEffect PLEDGE = effect("village_oath", StatusEffectCategory.NEUTRAL, 0xbc9164);
    public static final StatusEffect BLESSING = effect("blessing", StatusEffectCategory.BENEFICIAL, 0xffce6b);

    public static void init() {
        HOLLOW.addAttributeModifier(EntityAttributes.GENERIC_MOVEMENT_SPEED, "9ee78722-bda2-4071-b422-d87cba2d531a",
                -.08, EntityAttributeModifier.Operation.MULTIPLY_TOTAL);
        for (String color : List.of("red", "blue", "moon", "black", "white"))
            WHISTLES.add(item(color + "_whistle", new WhistleItem(WHISTLES.size())));
        for (Relic relic : Relic.values()) RELICS.put(relic, item(relic.id, new RelicItem(relic)));
        for (Stratum layer : Stratum.values())
            BEDS.add(Registry.register(Registries.BLOCK, id("relic_bed_" + layer.id), new DigBlock(layer)));
        Fauna.init();
    }

    public static DigBlock bed(Stratum layer) { return BEDS.get(layer.ordinal()); }
    public static RelicItem relic(Relic relic) { return RELICS.get(relic); }
    public static List<Item> entries() { return List.copyOf(ITEMS); }

    private static AbstractBlock.Settings machine() {
        return AbstractBlock.Settings.create().strength(2, 5).nonOpaque().sounds(BlockSoundGroup.COPPER)
                .pistonBehavior(PistonBehavior.BLOCK);
    }
    private static Block stone(String name, int light) {
        return block(name, new Block(AbstractBlock.Settings.copy(Blocks.STONE_BRICKS).requiresTool().luminance(s -> light)));
    }
    private static Block plant(String name, int light) {
        return block(name, new CavePlant(AbstractBlock.Settings.create().nonOpaque().noCollision().breakInstantly()
                .sounds(BlockSoundGroup.GRASS).luminance(s -> light).pistonBehavior(PistonBehavior.DESTROY)));
    }
    private static <B extends Block> B block(String name, B block) {
        Registry.register(Registries.BLOCK, id(name), block);
        item(name, name.equals("sainona") || name.equals("expedition_pot") || name.equals("eternal_flower") ||
                block instanceof OldPaving || block instanceof CutPrism || block instanceof MillAxle || block instanceof BeakSkull || block instanceof BeakNest || block instanceof FieldBlock || block instanceof VibrationLamp || block instanceof CampScope || block instanceof CurseVessel ||
                name.equals("baracocha_vine") || name.equals("water_cap") || name.endsWith("_egg_nest")
                ? new dev.deepwell.depth.InscribedBlockItem(block) : new BlockItem(block, new Item.Settings()));
        return block;
    }
    private static Item food(String name, int value) {
        return item(name, new ExplorerItem(new Item.Settings().food(new FoodComponent.Builder()
                .hunger(value).saturationModifier(value<4?.3f:.65f).build())));
    }
    private static Item material(String name) { return item(name, new Item(new Item.Settings())); }
    private static Item stew(String name, StatusEffect effect, int duration) {
        return item(name, new StewItem(new Item.Settings().maxCount(1).food(new FoodComponent.Builder()
                .hunger(8).saturationModifier(.75f).alwaysEdible()
                .statusEffect(new StatusEffectInstance(effect, duration * 20), 1f).build())));
    }
    public static <I extends Item> I item(String name, I item) {
        ITEMS.add(item);
        return Registry.register(Registries.ITEM, id(name), item);
    }
    private static StatusEffect effect(String name, StatusEffectCategory category, int color) {
        return Registry.register(Registries.STATUS_EFFECT, id(name), new StatusEffect(category, color) {});
    }
}
