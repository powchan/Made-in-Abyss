package dev.deepwell.depth;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.deepwell.Deepwell;
import dev.deepwell.ruins.*;
import dev.deepwell.item.ExplorerItem;
import dev.deepwell.world.Stratum;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.fabricmc.fabric.api.registry.StrippableBlockRegistry;
import net.minecraft.block.*;
import net.minecraft.item.BlockItem;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static net.minecraft.block.AbstractBlock.Settings.copy;

/** One immutable registration pass. The catalog is packaged with the mod, not server-configurable. */
public final class Band {
    private static final Band[] BANDS = new Band[7];
    public static Item CHART;
    public static Item LAMP_HAT;
    public final Stratum layer;
    private final Map<String,Block> blocks = new LinkedHashMap<>();
    private final Map<String,Item> items = new LinkedHashMap<>();
    private final Set<Block> cutout = new LinkedHashSet<>();
    private Gear gear;
    public Gear gear(){return gear;}

    private Band(Stratum layer) { this.layer=layer; }
    public static Band of(Stratum layer) { return BANDS[layer.ordinal()]; }
    public static Band at(int index) { return BANDS[index]; }
    public int index() { return layer.ordinal(); }
    public Identifier id(String name) { return Deepwell.id(layer.id+"_"+name); }
    public Block block(String k) { return Objects.requireNonNull(blocks.get(k),k); }
    public BlockState state(String k) { return block(k).getDefaultState(); }
    public Item item(String k) { return Objects.requireNonNull(items.get(k),k); }
    public ItemStack stack(String k, int count) { return new ItemStack(item(k),count); }
    public Collection<Block> cutouts() { return Collections.unmodifiableSet(cutout); }
    public Map<String,Block> blocks() { return Collections.unmodifiableMap(blocks); }
    public Map<String,Item> items() { return Collections.unmodifiableMap(items); }

    public static void init() {
        CHART=dev.deepwell.explore.Catalog.item("ruin_chart", new Surveyor());
        JsonArray config;
        try(var stream=Band.class.getResourceAsStream("/deepwell-depths.json");
            var in=new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)) {
            config=JsonParser.parseReader(in).getAsJsonArray();
        } catch(IOException ex) {throw new IllegalStateException("Cannot read depths catalog",ex);}
        for(Stratum s:Stratum.values()) {
            Band b=BANDS[s.ordinal()]=new Band(s);
            JsonObject info=config.get(s.ordinal()).getAsJsonObject();
            if(!s.id.equals(info.get("id").getAsString())) throw new IllegalStateException("Layer order mismatch");
            b.gear=new Gear(b,info.getAsJsonObject("gear"));
            if(s==Stratum.RIM){
                Gear cap=new Gear(b,info.getAsJsonObject("gear"),"stone_lamp_hat");
                LAMP_HAT=dev.deepwell.explore.Catalog.item("stone_lamp_hat",cap.make("helmet"));
            }
            info.getAsJsonObject("blocks").entrySet().forEach(e->b.registerBlock(e.getKey(),e.getValue().getAsString()));
            info.getAsJsonObject("items").entrySet().forEach(e->b.registerItem(e.getKey(),b.material(e.getKey(),e.getValue().getAsString())));
            b.registerInternals(info);
        }
    }
    private void registerInternals(JsonObject info) {
        dev.deepwell.wild.Species.register(this,info.getAsJsonArray("animals"));
        StrippableBlockRegistry.register(block("log"),block("stripped_log"));
        StrippableBlockRegistry.register(block("wood"),block("stripped_wood"));
        var fire=FlammableBlockRegistry.getDefaultInstance();
        for(String k:List.of("log","wood","stripped_log","stripped_wood")) fire.add(block(k),5,5);
        for(String k:List.of("planks","wood_slab","wood_stairs","fence","fence_gate","door","trapdoor","ladder")) fire.add(block(k),5,20);
        fire.add(block("leaves"),30,60);
        Registry.register(Registries.ITEM_GROUP,id("supplies"), FabricItemGroup.builder()
             .icon(()->stack("ingot",1)).displayName(Text.literal(layer.numeral+"  ").append(Text.translatable(layer.key())))
             .entries((ctx,out)->items.values().stream()
                     .filter(item->!dev.deepwell.explore.LegacyRituals.hidden(item)).forEach(out::add)).build());
    }
    public void registerItem(String k,Item value) {
        items.put(k,Registry.register(Registries.ITEM,id(k),value));
    }
    private Item material(String key,String type) {
        var basic=new Item.Settings();
        return switch(type) {
            case "fruit" -> new Item(basic.food(new FoodComponent.Builder().hunger(3).saturationModifier(.35f).build()));
            case "mushroom" -> new Item(basic.food(new FoodComponent.Builder().hunger(2).saturationModifier(.65f).build()));
            case "tea" -> new Tisane(this);
            case "base" -> new Item(basic);
            case "tip" -> new ExplorerItem(basic);
            case "treasure" -> new Treasure(this,key.equals("arm"));
            case "armor","tool","meal","ration" -> gear.make(key);
            default -> throw new IllegalArgumentException(type+" "+key);
        };
    }
    private void registerBlock(String k,String type) {
        var rock=copy(Blocks.STONE).strength(1.65f,6).requiresTool();
        var wood=copy(Blocks.OAK_PLANKS).strength(2,3);
        Block b=switch(type) {
            case "stone","glyph" -> new Block(rock);
            case "pillar" -> new PillarBlock(rock);
            case "stairs" -> new StairsBlock(state(k.substring(0,k.length()-7)),rock);
            case "slab" -> new SlabBlock(rock);
            case "wall" -> new WallBlock(rock);
            case "log","wood","stripped_log","stripped_wood" -> new PillarBlock(copy(Blocks.OAK_LOG));
            case "planks" -> new Block(wood);
            case "wood_slab" -> new SlabBlock(wood);
            case "wood_stairs" -> new StairsBlock(state("planks"),wood);
            case "fence" -> new FenceBlock(wood);
            case "fence_gate" -> new FenceGateBlock(WoodType.OAK,wood);
            case "door" -> new DoorBlock(BlockSetType.OAK,copy(Blocks.OAK_DOOR));
            case "trapdoor" -> new TrapdoorBlock(BlockSetType.OAK,copy(Blocks.OAK_TRAPDOOR));
            case "ladder" -> new LadderBlock(copy(Blocks.LADDER));
            case "button" -> new ButtonBlock(BlockSetType.OAK,30,copy(Blocks.OAK_BUTTON));
            case "pressure_plate" -> new PressurePlateBlock(BlockSetType.OAK,copy(Blocks.OAK_PRESSURE_PLATE));
            case "leaves" -> new LeavesBlock(copy(Blocks.OAK_LEAVES));
            case "sapling" -> new Nursery(this);
            case "ore" -> new Block(copy(Blocks.COPPER_ORE).requiresTool().luminance(s->4));
            case "metal" -> new Block(copy(Blocks.IRON_BLOCK).requiresTool());
            case "lamp" -> new Block(rock.luminance(s->15).sounds(BlockSoundGroup.LANTERN));
            case "glass" -> new TransparentBlock(copy(Blocks.GLASS));
            case "pane" -> new PaneBlock(copy(Blocks.GLASS_PANE));
            case "grate" -> new PaneBlock(copy(Blocks.IRON_BARS).requiresTool());
            case "weave" -> new Block(copy(Blocks.WHITE_WOOL));
            case "carpet" -> new CarpetBlock(copy(Blocks.WHITE_CARPET));
            case "crop" -> new Garden(this,k);
            case "jet","thorn" -> new Vent(this,type.equals("thorn"));
            case "nest" -> new Roost(this);
            case "device","rune","switch" -> Mechanism.create(this,k,type);
            default -> throw new IllegalArgumentException(type+" "+k);
        };
        switch(type) {
            case "door","trapdoor","ladder","leaves","sapling","glass","pane","grate","crop" -> cutout.add(b);
        }
        blocks.put(k,Registry.register(Registries.BLOCK,id(k),b));
        registerItem(k,switch(type) {
            case "crop","thorn","jet","nest","device","rune","switch" -> new InscribedBlockItem(b);
            default -> new BlockItem(b,new Item.Settings());
        });
    }
}
