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
    public static final Item BOAT = item("mail_balloon", new BalloonItem());
    public static final Item BERRY = item("lantern_berry", new Item(new Item.Settings().food(
            new FoodComponent.Builder().hunger(3).saturationModifier(.4f).build())));
    public static final Item HERB_SOUP = stew("herb_soup", StatusEffects.REGENERATION, 8);
    public static final Item SALT_STEW = stew("salt_stew", StatusEffects.HASTE, 90);
    public static final Item CRAB_POT = stew("shell_chowder", StatusEffects.RESISTANCE, 60);

    public static final Block PRAYER = stone("prayer_stone", 0);
    public static final Block ENGRAVED = stone("engraved_stone", 2);
    public static final Block TILE = stone("sun_tile", 3);
    public static final Block INLAY = stone("gold_inlay", 6);
    public static final Block BRICKS = stone("shell_bricks", 0);
    public static final Block LAMP = stone("beacon_lamp", 15);
    public static final Block SALT_ROCK = stone("salt_rock", 3);
    public static final Block LOG = block("inverted_log", new PillarBlock(AbstractBlock.Settings.copy(Blocks.OAK_LOG)));
    public static final Block PLANKS = block("inverted_planks", new Block(AbstractBlock.Settings.copy(Blocks.OAK_PLANKS)));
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
    public static final Block STAND = block("relic_stand", new StandBlock(machine()));
    public static final BlockEntityType<StandEntity> STAND_TYPE = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            id("relic_stand"), FabricBlockEntityTypeBuilder.create(StandEntity::new, STAND).build());
    public static final StatusEffect NUMB = effect("deprivation", StatusEffectCategory.HARMFUL, 0x64788d);
    public static final StatusEffect HOLLOW = effect("hollowing", StatusEffectCategory.HARMFUL, 0xc25479);
    public static final StatusEffect BLESSING = effect("blessing", StatusEffectCategory.BENEFICIAL, 0xffce6b);

    public static void init() {
        HOLLOW.addAttributeModifier(EntityAttributes.GENERIC_MOVEMENT_SPEED, "9ee78722-bda2-4071-b422-d87cba2d531a",
                -.08, EntityAttributeModifier.Operation.MULTIPLY_TOTAL);
        for (String color : List.of("red", "blue", "moon", "black", "white"))
            WHISTLES.add(item(color + "_whistle", new WhistleItem(WHISTLES.size())));
        for (Relic relic : Relic.values()) RELICS.put(relic, item(relic.id, new RelicItem(relic)));
        for (Stratum layer : Stratum.values())
            BEDS.add(Registry.register(Registries.BLOCK, id("relic_bed_" + layer.id), new DigBlock(layer)));
        RelicItem.init();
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
        item(name, new BlockItem(block, new Item.Settings()));
        return block;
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
