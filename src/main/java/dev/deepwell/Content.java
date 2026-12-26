package dev.deepwell;

import dev.deepwell.block.AnchorBlock;
import dev.deepwell.block.AnchorEntity;
import dev.deepwell.block.RelayBlock;
import dev.deepwell.block.RelayEntity;
import dev.deepwell.explore.Catalog;
import dev.deepwell.item.LegacyCompassItem;
import dev.deepwell.item.MeterItem;
import dev.deepwell.item.ChimeItem;
import dev.deepwell.item.ExplorerItem;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.text.Text;
import net.minecraft.util.Rarity;

import static dev.deepwell.Deepwell.id;

public final class Content {
    private Content() {}
    public static final AnchorBlock GATE = Registry.register(Registries.BLOCK, id("gate"), new AnchorBlock(
            AbstractBlock.Settings.create().strength(-1, 3600000).dropsNothing()
                    .sounds(BlockSoundGroup.ANCIENT_DEBRIS).pistonBehavior(PistonBehavior.BLOCK).luminance(s -> 13)));
    public static final RelayBlock RELAY = block("relay", new RelayBlock(RelayBlock.settings(), false));
    public static final RelayBlock DEEP_RELAY = block("deep_relay", new RelayBlock(RelayBlock.settings(), true));
    public static final Block ECHO_ORE = ore("echo_ore", Blocks.STONE, 7);
    public static final Block PRISM_ORE = ore("prism_ore", Blocks.DEEPSLATE, 10);
    public static final Block STAR_ORE = ore("star_ore", Blocks.BLACKSTONE, 12);
    public static final BlockEntityType<AnchorEntity> GATE_TYPE = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            id("gate"), FabricBlockEntityTypeBuilder.create(AnchorEntity::new, GATE).build());
    public static final BlockEntityType<RelayEntity> RELAY_TYPE = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            id("relay"), FabricBlockEntityTypeBuilder.create(RelayEntity::new, RELAY, DEEP_RELAY).build());

    // Keep old stacks loadable. This alias has no crafting recipe or creative entry.
    public static final Item LEGACY_COMPASS = item("bedrock_drill", new LegacyCompassItem(new Item.Settings().maxCount(1)));
    public static final Item METER = item("field_meter", new MeterItem(new Item.Settings().maxCount(1).rarity(Rarity.UNCOMMON)));
    public static final Item ECHO = item("echo_flake", new ExplorerItem(new Item.Settings()));
    public static final Item PRISM = item("prism", new ExplorerItem(new Item.Settings().rarity(Rarity.UNCOMMON)));
    public static final Item STAR = item("wellstar", new ExplorerItem(new Item.Settings().rarity(Rarity.RARE)));
    public static final Item CHIME = item("star_chime", new ChimeItem(new Item.Settings().maxCount(1).rarity(Rarity.EPIC)));

    public static void init() {
        Catalog.init();
        dev.deepwell.depth.Band.init();
        Registry.register(Registries.ITEM_GROUP, id("tools"), FabricItemGroup.builder()
                .icon(() -> new ItemStack(METER))
                .displayName(Text.translatable("group.deepwell.tools"))
                .entries((context, out) -> {
                    out.add(METER); out.add(CHIME);
                    out.add(ECHO); out.add(PRISM); out.add(STAR);
                    out.add(ECHO_ORE); out.add(PRISM_ORE); out.add(STAR_ORE);
                    Catalog.entries().stream().filter(item -> !dev.deepwell.explore.LegacyRituals.hidden(item)).forEach(out::add);
                }).build());
    }

    private static Block ore(String name, Block parent, int light) {
        return block(name, new Block(AbstractBlock.Settings.copy(parent).strength(3.4f, 4)
                .requiresTool().sounds(BlockSoundGroup.AMETHYST_BLOCK).luminance(s -> light)));
    }
    private static <B extends Block> B block(String name, B value) {
        Registry.register(Registries.BLOCK, id(name), value);
        item(name, new BlockItem(value, new Item.Settings()));
        return value;
    }
    private static Item item(String name, Item item) { return Registry.register(Registries.ITEM, id(name), item); }
}
