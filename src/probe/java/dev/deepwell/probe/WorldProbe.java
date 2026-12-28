package dev.deepwell.probe;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.level.LevelInfo;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Optional baseline. This class also runs without the mod on the classpath. */
public final class WorldProbe implements ClientModInitializer {
    static final String SAVE = "deepwell-upgrade-control";
    private static final Logger LOG = LoggerFactory.getLogger("deepwell-world-test");
    private static final Path BEFORE = Path.of("before.txt");
    private static final BlockPos CHEST = new BlockPos(5,-55,6);
    private int phase, ticks;
    private CompletableFuture<Void> pending;

    @Override public void onInitializeClient() {
        if (!Boolean.getBoolean("deepwell.probe")) return;
        boolean installed = FabricLoader.getInstance().isModLoaded("deepwell");
        if (!Boolean.getBoolean("deepwell.prepare")) {
            require(installed, "Missing production jar");
            if (Boolean.getBoolean("deepwell.migration")) {
                if ("2.2.0-beta.4".equals(System.getProperty("deepwell.previous"))) new PreviewMigrationProbe().onInitializeClient();
                else new MigrationProbe().onInitializeClient();
            }
            else if (Boolean.getBoolean("deepwell.expedition")) new ExpeditionProbe().onInitializeClient();
            else if (Boolean.getBoolean("deepwell.atlas")) new AtlasProbe().onInitializeClient();
            else if (Boolean.getBoolean("deepwell.loadout")) new LoadoutProbe().onInitializeClient();
            else if (Boolean.getBoolean("deepwell.route")) new RouteProbe().onInitializeClient();
            else new ClientProbe().onInitializeClient();
            return;
        }
        require(!installed && !Files.exists(Path.of("saves", SAVE)), "Expected a fresh control instance without Deepwell");
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            client.options.pauseOnLostFocus=false;
            client.options.onboardAccessibility=false;
            if (!Boolean.getBoolean("deepwell.showProbe")) GLFW.glfwHideWindow(client.getWindow().getHandle());
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            try {
                if (++ticks > 3600) throw new IllegalStateException("Baseline startup timed out");
                step(client);
            } catch (Throwable e) {
                phase=-1;
                LOG.error("[PLAYTEST] baseline failed",e);
                client.scheduleStop();
            }
        });
    }

    private void step(MinecraftClient mc) throws Exception {
        if (phase==0 && mc.currentScreen instanceof TitleScreen && mc.getOverlay()==null) {
            LOG.info("[PLAYTEST] generating overworld with no Deepwell installed");
            var rules=new GameRules();
            rules.get(GameRules.DO_MOB_SPAWNING).set(false,null);
            rules.get(GameRules.NATURAL_REGENERATION).set(false,null);
            var info=new LevelInfo(SAVE,GameMode.SURVIVAL,false,Difficulty.NORMAL,true,rules,DataConfiguration.SAFE_MODE);
            mc.createIntegratedServerLoader().createAndStart(SAVE,info,new GeneratorOptions(750714L,false,false),
                    WorldPresets::createDemoOptions,mc.currentScreen);
            phase=1;
        } else if (phase==1 && mc.player!=null && mc.world!=null && mc.currentScreen==null && mc.getOverlay()==null) {
            var server=mc.getServer();
            pending=server.submit(() -> {
                var w=server.getOverworld();
                require(server.getWorldRegistryKeys().size()==3, "Expected three vanilla dimensions");
                w.setBlockState(CHEST.down(),Blocks.LAPIS_BLOCK.getDefaultState());
                w.setBlockState(CHEST.up(),Blocks.AIR.getDefaultState());
                w.setBlockState(CHEST,Blocks.CHEST.getDefaultState());
                var inventory=(ChestBlockEntity)w.getBlockEntity(CHEST);
                inventory.setStack(8,new ItemStack(Items.EMERALD,19));
                inventory.markDirty();
                try {
                    Files.write(BEFORE,sample(w));
                } catch (IOException e) { throw new IllegalStateException(e); }
                LOG.info("[PLAYTEST] baseline saved 4096 block states, chest inventory and 32 distant terrain heights");
            });
            phase=2;
        } else if (phase==2 && pending.isDone()) {
            pending.join();
            phase=3;
            mc.world.disconnect();
            mc.disconnect();
            mc.setScreen(new TitleScreen());
            Files.writeString(Path.of("baseline-ok.txt"),"Control world saved without the mod.\n");
            LOG.info("[PLAYTEST] control world closed");
            mc.scheduleStop();
        }
    }

    static void verify(ServerWorld world) {
        require(world.getServer().getWorldRegistryKeys().size()==4, "New save registry is missing a dimension");
        List<String> before;
        try { before=Files.readAllLines(BEFORE); }
        catch (IOException e) { throw new IllegalStateException(e); }
        var after=sample(world);
        require(before.size()==after.size(), "Incomplete overworld baseline");
        for(int i=0;i<before.size();i++)
            require(before.get(i).equals(after.get(i)), "Overworld mismatch at sample "+i+": "+before.get(i)+" -> "+after.get(i));
        LOG.info("[PLAYTEST] existing save PASS: 4096 overworld block states, chest with 19 emeralds, 32 distant terrain heights, 4 dimensions");
    }

    private static List<String> sample(ServerWorld world) {
        require(world.getRegistryKey()==World.OVERWORLD && world.getSeed()==750714L,"Unexpected control world");
        var values=new ArrayList<String>();
        var chest=(ChestBlockEntity)world.getBlockEntity(CHEST);
        var stack=chest.getStack(8);
        require(stack.isOf(Items.EMERALD) && stack.getCount()==19,"Lost prior chest contents");
        for (var pos:BlockPos.iterate(0,-63,0,15,-48,15)) values.add(world.getBlockState(pos).toString());
        var manager=world.getChunkManager();
        for(int i=0;i<32;i++) values.add(Integer.toString(manager.getChunkGenerator().getHeight(
                i*167-2000,3200-i*85,Heightmap.Type.WORLD_SURFACE_WG,world,manager.getNoiseConfig())));
        return values;
    }

    private static void require(boolean ok,String error) {
        if(!ok) throw new IllegalStateException(error);
    }
}
