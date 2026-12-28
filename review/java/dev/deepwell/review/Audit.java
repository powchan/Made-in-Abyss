package dev.deepwell.review;

import dev.deepwell.Deepwell;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.world.BackupPromptScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.level.LevelInfo;
import org.lwjgl.glfw.GLFW;

/** Lives only in the optional QA jar. No existing saves or external listeners. */
public final class Audit implements ClientModInitializer {
    static final String SAVE="well-review-"+System.currentTimeMillis();
    static final Path OUT=Path.of("proof",SAVE);
    static final String SCOPE=System.getProperty("deepwell.scope","both");
    static final int REPETITIONS=Integer.getInteger("deepwell.runs",1);
    private static final long STOP=Long.getLong("deepwell.stop",System.currentTimeMillis()+1_200_000);
    private volatile int phase;
    private volatile Throwable failed;
    private volatile BlockPos useTarget;
    private volatile boolean itemRequested;
    private volatile String shot;
    private volatile UUID owner;
    private int pause, timeouts;
    private boolean stopping;
    private final PairCase pair=new PairCase(this);
    private long tickStart;

    @Override public void onInitializeClient(){
        if(!Boolean.getBoolean("deepwell.review"))return;
        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> {
            mc.options.pauseOnLostFocus=false;
            mc.options.onboardAccessibility=false;
            GLFW.glfwHideWindow(mc.getWindow().getHandle());
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if(stopping)return;
            try{
                if(failed!=null) throw new IllegalStateException("Server-side test failed",failed);
                if(System.currentTimeMillis()>STOP) throw new IllegalStateException("Test time limit reached");
                if(pause>0){pause--;return;}
                if(mc.currentScreen instanceof GameMenuScreen)mc.setScreen(null);
                if(phase!=2 && phase!=6 && ++timeouts>2700)
                    throw new IllegalStateException("World startup timeout "+phase+" "+mc.currentScreen);
                client(mc);
            }catch(Throwable t){
                stopping=true;
                Deepwell.LOG.error("[REVIEW] client failed at {} / {}",phase,pair.state,t);
                try{
                    Files.createDirectories(OUT);
                    Files.writeString(OUT.resolve("FAILED.txt"),String.valueOf(failed==null?t:failed));
                }catch(Exception ignored){}
                mc.scheduleStop();
            }
        });
        ServerTickEvents.START_SERVER_TICK.register(s -> tickStart=System.nanoTime());
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if(failed!=null || !(phase==2 || phase==6))return;
            try{
                pair.step(server,owner,tickStart);
            }catch(Throwable t){
                failed=t;
                Deepwell.LOG.error("[REVIEW] server failed at stage "+pair.state,t);
            }
        });
        ServerChunkEvents.CHUNK_LOAD.register((world,chunk)->{
            if(Deepwell.inside(world))pair.chunkEvent(chunk,true);
        });
        ServerChunkEvents.CHUNK_UNLOAD.register((world,chunk)->{
            if(Deepwell.inside(world))pair.chunkEvent(chunk,false);
        });
    }

    static void log(String format,Object... args){Deepwell.LOG.info("[REVIEW] "+format,args);}
    static void verify(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    void useItem(){itemRequested=true;}
    void use(BlockPos pos){
        verify(useTarget==null,"Concurrent host actions");
        useTarget=pos;
    }
    void photo(String name){shot=name;}
    void reload(){phase=3;}
    void finish(){phase=7;}

    private void client(MinecraftClient mc)throws Exception{
        if(phase==0){
            if(!(mc.currentScreen instanceof TitleScreen)||mc.getOverlay()!=null)return;
            verify(Files.notExists(Path.of("saves",SAVE)) && Files.notExists(OUT),"Fresh directory required");
            Files.createDirectories(OUT);
            var rules=new GameRules();
            rules.get(GameRules.DO_MOB_SPAWNING).set(false,null);
            rules.get(GameRules.NATURAL_REGENERATION).set(false,null);
            rules.get(GameRules.DO_DAYLIGHT_CYCLE).set(false,null);
            rules.get(GameRules.RANDOM_TICK_SPEED).set(0,null);
            var level=new LevelInfo(SAVE,GameMode.SURVIVAL,false,Difficulty.NORMAL,false,rules,DataConfiguration.SAFE_MODE);
            log("new isolated world {} normal survival seed=750714 scope={} repetitions={}",SAVE,SCOPE,REPETITIONS);
            mc.createIntegratedServerLoader().createAndStart(SAVE,level,new GeneratorOptions(750714L,false,false),
                    WorldPresets::createDemoOptions,mc.currentScreen);
            phase=1;pause=20;return;
        }
        if(phase==4){
            if(!(mc.currentScreen instanceof TitleScreen)||mc.getOverlay()!=null)return;
            mc.createIntegratedServerLoader().start(SAVE,()->mc.setScreen(new TitleScreen()));
            phase=5;pause=25;return;
        }
        if(phase==5 && mc.currentScreen instanceof BackupPromptScreen prompt){
            var buttons=prompt.children().stream().filter(c -> c instanceof ButtonWidget).map(c->(ButtonWidget)c).toList();
            if(!buttons.isEmpty() && buttons.get(0).active)buttons.get(0).onPress();
            pause=20;return;
        }
        if(mc.player==null || mc.world==null || mc.currentScreen!=null || mc.getOverlay()!=null)return;
        if(phase==1 || phase==5){
            if(phase==1)owner=mc.player.getUuid();
            verify(owner.equals(mc.player.getUuid()),"Host identity changed on reload");
            log("host online, phase={} dimension={}",phase,mc.world.getRegistryKey().getValue());
            timeouts=0;phase++;return;
        }
        if(shot!=null){
            String name=shot;shot=null;
            try(var image=ScreenshotRecorder.takeScreenshot(mc.getFramebuffer())){image.writeTo(OUT.resolve(name+".png"));}
        }
        if(phase==3){
            log("host saving and closing the integrated server");
            mc.world.disconnect();
            mc.disconnect();
            mc.setScreen(new TitleScreen());
            timeouts=0;phase=4;pause=36;return;
        }
        if(phase==7){
            Files.writeString(OUT.resolve("PASS.txt"),"Integrated server, independent player records, scope "+SCOPE+", outcome PASS.\n");
            log("PASS ending isolated world");
            stopping=true;mc.scheduleStop();return;
        }
        if(itemRequested){
            itemRequested=false;
            mc.interactionManager.interactItem(mc.player,Hand.MAIN_HAND);
        }
        if(useTarget!=null){
            BlockPos pos=useTarget;useTarget=null;
            mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                    new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
        }
    }
}
