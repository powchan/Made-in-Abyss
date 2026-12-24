package dev.deepwell.forge;

import dev.deepwell.Deepwell;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.FireBlock;
import net.minecraft.block.PillarBlock;
import net.minecraft.entity.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.world.Heightmap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.RegisterEvent;

/** Register the shared definitions during the owning Forge registry event. */
@Mod(Deepwell.ID)
public final class ForgeContent {
    private static final Map<Object,List<Consumer<RegisterEvent>>> REGISTRATIONS = new HashMap<>();
    private static final Map<Object,Identifier> PENDING_IDS = new IdentityHashMap<>();
    private static final Map<EntityType<? extends LivingEntity>,Supplier<DefaultAttributeContainer.Builder>> ATTRIBUTES = new IdentityHashMap<>();
    private static final List<Consumer<SpawnPlacementRegisterEvent>> SPAWNS = new ArrayList<>();
    private static final Map<Block,Block> STRIPPED = new IdentityHashMap<>();
    private static final List<Runnable> FIRE = new ArrayList<>();

    private static boolean prepared;

    public ForgeContent() {
        IEventBus bus=FMLJavaModLoadingContext.get().getModEventBus();
        bus.addListener(ForgeContent::onRegister);
        bus.addListener(ForgeContent::attributes);
        bus.addListener(ForgeContent::spawns);
        bus.addListener(ForgeContent::setup);
        MinecraftForge.EVENT_BUS.addListener(ForgeContent::strip);
        ForgePackets.init();
        if (FMLEnvironment.dist.isClient()) dev.deepwell.client.ForgeClient.install(bus);
    }

    public static <T,U extends T> U register(Registry<T> registry,Identifier id,U object) {
        var key=registry.getKey();
        REGISTRATIONS.computeIfAbsent(key,k->new ArrayList<>()).add(e->e.register(key,id,()->object));
        PENDING_IDS.put(object,id);
        return object;
    }

    public static Identifier pending(Object obj) { return Objects.requireNonNull(PENDING_IDS.get(obj)); }
    public static void addAttributes(EntityType<? extends LivingEntity> type,Supplier<DefaultAttributeContainer.Builder> defaults) {
        ATTRIBUTES.put(type,defaults);
    }
    public static <T extends Entity> void addSpawn(EntityType<T> type,SpawnRestriction.Location where,
            Heightmap.Type map,SpawnRestriction.SpawnPredicate<T> test) {
        SPAWNS.add(e->e.register(type,where,map,test,SpawnPlacementRegisterEvent.Operation.REPLACE));
    }
    public static void addStrip(Block from,Block to) { STRIPPED.put(from,to); }
    public static void flammable(Block b,int spread,int burn) {
        FIRE.add(()->((FireBlock)Blocks.FIRE).registerFlammableBlock(b,spread,burn));
    }

    private static void onRegister(RegisterEvent e) {
        // Forge freezes intrusive vanilla holders until the registration phase.
        // Prepare the shared object graph once, then submit each registry's own batch.
        if (!prepared) {
            prepared=true;
            new Deepwell().onInitialize();
        }
        var definitions=REGISTRATIONS.remove(e.getRegistryKey());
        if (definitions!=null) definitions.forEach(r->r.accept(e));
    }
    private static void attributes(EntityAttributeCreationEvent e) {
        ATTRIBUTES.forEach((type,builder)->e.put(type,builder.get().build()));
        ATTRIBUTES.clear();
    }
    private static void spawns(SpawnPlacementRegisterEvent e) {
        SPAWNS.forEach(r->r.accept(e));
        SPAWNS.clear();
    }
    private static void strip(BlockEvent.BlockToolModificationEvent e) {
        if (e.getToolAction()!=ToolActions.AXE_STRIP) return;
        var target=STRIPPED.get(e.getState().getBlock());
        if (target!=null) e.setFinalState(target.getDefaultState().with(PillarBlock.AXIS,e.getState().get(PillarBlock.AXIS)));
    }
    private static void setup(FMLCommonSetupEvent e) {
        e.enqueueWork(()->{
            if (!REGISTRATIONS.isEmpty()) throw new IllegalStateException("Unregistered Deepwell content "+REGISTRATIONS.keySet());
            PENDING_IDS.clear();
            FIRE.forEach(Runnable::run);
            FIRE.clear();
        });
    }
}
