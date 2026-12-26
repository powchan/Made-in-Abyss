package dev.deepwell.probe;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.block.AnchorEntity;
import dev.deepwell.block.ReturnLedger;
import dev.deepwell.client.Notebook;
import dev.deepwell.field.Survey;
import dev.deepwell.world.Landform;
import dev.deepwell.world.Stratum;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.LadderBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.world.BackupPromptScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.level.LevelInfo;
import org.lwjgl.glfw.GLFW;

/**
 * ONLY part of the integration test source set. Drives a real Minecraft client
 * and its ordinary integrated server, using a unique disposable save directory.
 */
public class ClientProbe implements ClientModInitializer {
    private static final boolean UPGRADE = Boolean.getBoolean("deepwell.upgrade");
    protected static final String ID = Boolean.getBoolean("deepwell.migration") ? "deepwell-compatibility" :
            UPGRADE ? WorldProbe.SAVE : "deepwell-play-" + System.currentTimeMillis();
    // Fourth-layer shaft below the shelter. No other entity or equipment affects the climb.
    private static final BlockPos BASE = new BlockPos(48,-90,25);
    private static final BlockPos DEMO = new BlockPos(12,265,12);
    protected final Path results = Path.of("proof", ID);
    protected int phase, wait, frame, camera;
    private int cx, cz;
    // Only the archived mod used by MigrationProbe can create a physical Overworld gate.
    protected static final boolean SEED_LEGACY = Boolean.getBoolean("deepwell.seedLegacy");
    protected BlockPos bed, gate; // Overworld floor and Abyss landing, respectively.
    protected static Item entryItem() {
        // 1.0.0 predates the relic catalogue. Resolve the actual item in the running jar.
        return net.minecraft.registry.Registries.ITEM.get(Deepwell.id(SEED_LEGACY ? "bedrock_drill" : "star_compass"));
    }
    private static final int LANDING = -346;
    private BlockPos pool;
    private World continuousWorld;
    private int depth;
    private int returnTicks;
    private double previousY, largestStep;
    private float injury;
    private CompletableFuture<Void> pending;
    protected boolean stop;

    @Override public void onInitializeClient() {
        if (!Boolean.getBoolean("deepwell.probe")) return;
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            client.options.pauseOnLostFocus = false;
            client.options.onboardAccessibility = false;
            if (!Boolean.getBoolean("deepwell.showProbe")) {
                long window=client.getWindow().getHandle();
                GLFW.glfwHideWindow(window);
                // A headless desktop may clamp even a hidden GLFW window to 644 x 461.
                // Render into Minecraft's own offscreen framebuffer at the requested size.
                client.getWindow().setFramebufferWidth(1280);
                client.getWindow().setFramebufferHeight(720);
                client.options.getGuiScale().setValue(2);
                client.onResolutionChanged();
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (stop) return;
            try {
                if (pending != null) {
                    if (!pending.isDone()) return;
                    pending.join();
                    pending = null;
                }
                if (wait > 0) { wait--; return; }
                if (++frame > 1600) throw new IllegalStateException("Timeout stage " + phase + " screen " + client.currentScreen);
                if (client.currentScreen instanceof GameMenuScreen) client.setScreen(null);
                step(client);
            } catch (Throwable problem) {
                Deepwell.LOG.error("[PLAYTEST] failed at phase " + phase, problem);
                try {
                    photo(client,"failure-" + phase);
                    Files.writeString(results.resolve("FAILED.txt"),String.valueOf(problem));
                } catch (Exception ignored) {}
                stop = true;
                client.scheduleStop();
            }
        });
    }

    protected static void require(boolean ok, String reason) {
        if (!ok) throw new IllegalStateException(reason);
    }
    protected void next(int delay) {
        Deepwell.LOG.info("[PLAYTEST] stage {} complete",phase++);
        frame=0;
        wait=delay;
    }

    protected void server(MinecraftClient client, Consumer<ServerPlayerEntity> task) {
        var server = client.getServer();
        var id = client.player.getUuid();
        pending = server.submit(() -> {
            var player = server.getPlayerManager().getPlayer(id);
            require(player != null, "Integrated player missing");
            task.accept(player);
        });
    }

    protected void photo(MinecraftClient mc,String label) throws Exception {
        Files.createDirectories(results);
        try (var im = ScreenshotRecorder.takeScreenshot(mc.getFramebuffer())) {
            im.writeTo(results.resolve(label+".png"));
        }
        Deepwell.LOG.info("[PLAYTEST] captured {}",label);
    }

    protected void step(MinecraftClient mc) throws Exception {
        var p = mc.player;
        var world = mc.world;
        boolean ready = p != null && world != null && mc.currentScreen == null && mc.getOverlay() == null;
        if ((phase==19 || phase==1 && UPGRADE) && mc.currentScreen instanceof BackupPromptScreen prompt) {
            // Only the disposable control and playback saves use this path.
            var buttons=prompt.children().stream().filter(c -> c instanceof ButtonWidget).map(c -> (ButtonWidget)c).toList();
            if(!buttons.isEmpty() && buttons.get(0).active)buttons.get(0).onPress();
            wait=45;
            return;
        }
        switch (phase) {
            case 0 -> {
                if (!(mc.currentScreen instanceof TitleScreen) || mc.getOverlay() != null) return;
                Files.createDirectories(results);
                if (UPGRADE) {
                    Deepwell.LOG.info("[PLAYTEST] opening existing control save {}",ID);
                    mc.createIntegratedServerLoader().start(ID, () -> mc.setScreen(new TitleScreen()));
                    next(20);
                    return;
                }
                Deepwell.LOG.info("[PLAYTEST] creating default-preset survival world {}", ID);
                var rules = new GameRules();
                rules.get(GameRules.DO_MOB_SPAWNING).set(false,null);
                rules.get(GameRules.NATURAL_REGENERATION).set(false,null);
                var level = new LevelInfo(ID,GameMode.SURVIVAL,false,Difficulty.NORMAL,true,rules,DataConfiguration.SAFE_MODE);
                mc.createIntegratedServerLoader().createAndStart(ID,level,new GeneratorOptions(750714L,false,false),
                        WorldPresets::createDemoOptions,mc.currentScreen);
                next(20);
            }
            case 1 -> {
                if (!ready) return;
                server(mc,player -> {
                    var ow=player.getServerWorld();
                    require(ow.getRegistryKey()==World.OVERWORLD,"Wrong starting world");
                    if(UPGRADE) WorldProbe.verify(ow);
                    require(ow.getServer().getWorld(Deepwell.ABYSS)!=null,"Abyss absent in default preset");
                    require(!player.isCreative() && !player.isSpectator(),"Not survival");
                    var bottom=new BlockPos(60,ow.getBottomY(),0);
                    require(ow.getBlockState(bottom).isOf(Blocks.BEDROCK),"No natural bedrock");
                    if (SEED_LEGACY) {
                        bed=bottom.up(5);
                        while (bed.getY()>bottom.getY() && !ow.getBlockState(bed).isOf(Blocks.BEDROCK)) bed=bed.down();
                    } else {
                        int surface=ow.getChunk(60 >> 4,0).sampleHeightmap(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,60 & 15,0);
                        bed=new BlockPos(60,Math.max(64,surface),0);
                    }
                    // Give the test player stable footing even on seeds with water or leaves at x=60.
                    for (int x=-3;x<=4;x++) for(int z=-3;z<=3;z++) {
                        if (!SEED_LEGACY || x!=0 || z!=0) ow.setBlockState(bed.add(x,0,z),Blocks.STONE.getDefaultState());
                        for(int h=1;h<=4;h++) ow.setBlockState(bed.add(x,h,z),Blocks.AIR.getDefaultState());
                    }
                    ow.setBlockState(bed.add(2,0,-2),Blocks.SEA_LANTERN.getDefaultState());
                    player.teleport(ow,SEED_LEGACY ? 62.5 : 60.5,bed.getY()+1,.5,90,SEED_LEGACY ? 36 : -10);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance=0;
                    player.setStackInHand(Hand.MAIN_HAND,new ItemStack(entryItem()));
                    player.setStackInHand(Hand.OFF_HAND,new ItemStack(Content.METER));
                    player.playerScreenHandler.sendContentUpdates();
                    if (SEED_LEGACY) Deepwell.LOG.info("[PLAYTEST] naturally generated bedrock at {}",bed);
                    else Deepwell.LOG.info("[PLAYTEST] compass departure at {}",bed.up());
                });
                next(40);
            }
            case 2 -> {
                if(!ready || !p.getMainHandStack().isOf(entryItem()))return;
                if(SEED_LEGACY) {
                    if(!world.getBlockState(bed).isOf(Blocks.BEDROCK))return;
                    use(mc,bed);
                } else {
                    if(!world.getBlockState(bed).isOf(Blocks.STONE) || !bed.up().equals(p.getBlockPos()))return;
                    photo(mc,"00-compass");
                }
                next(20);
            }
            case 3 -> {
                if(!ready)return;
                if(SEED_LEGACY) {
                    if(!world.getBlockState(bed).isOf(Content.GATE))return;
                    require(p.getMainHandStack().getDamage()==1,"Unexpected legacy drill consumption");
                    photo(mc,"00-bedrock");
                    use(mc,bed);
                } else {
                    require(p.getMainHandStack().isOf(entryItem()) && bed.up().equals(p.getBlockPos()),"Lost departure position or compass");
                    mc.interactionManager.interactItem(p,Hand.MAIN_HAND);
                }
                next(45);
            }
            case 4 -> {
                if (!ready || !Deepwell.inside(world)) return;
                server(mc,player -> {
                    ServerWorld w=player.getServerWorld();
                    gate=ReturnLedger.get(w).arrival(player.getUuid());
                    require(gate!=null && w.getBlockEntity(gate) instanceof AnchorEntity,"Missing landing");
                    if(SEED_LEGACY) {
                        player.getInventory().setStack(5,player.getMainHandStack().copy());
                    } else {
                        require(w.getBlockEntity(gate) instanceof AnchorEntity a && a.compass() && a.partner()==null,"Not a compass landing");
                        require(bed.up().equals(ReturnLedger.get(w).origin(player.getUuid())),"Lost departure position");
                        var item=player.getMainHandStack();
                        require(item.isOf(entryItem()) && item.getCount()==1 && item.getDamage()==0,"Compass consumed or damaged");
                        var ow=w.getServer().getOverworld();
                        require(ow.getBlockState(bed).isOf(Blocks.STONE) && ow.isAir(bed.up()) && ow.isAir(bed.up(2))
                                && ow.getBlockState(bed.withY(ow.getBottomY())).isOf(Blocks.BEDROCK),"Changed the Overworld on departure");
                    }
                    require(Stratum.at(player.getBlockY())==Stratum.RIM,"Arrived below the rim");
                    long seed=w.getChunkManager().getNoiseConfig().getOrCreateRandomDeriver(Deepwell.TERRAIN).split(0,0,0).nextLong();
                    var shape=new Landform(seed);
                    double nearest=1e8;
                    for(int x=-41;x<=41;x++)for(int z=-41;z<=41;z++) {
                        double distance=shape.column(x,z).radius;
                        if(distance<nearest) {nearest=distance;cx=x;cz=z;}
                    }
                    Deepwell.LOG.info("[PLAYTEST] arrival {} well axis {} {}",gate,cx,cz);
                    player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
                    player.playerScreenHandler.sendContentUpdates();
                });
                next(65);
            }
            case 5 -> {
                if(!ready)return;
                photo(mc,"01-arrival");
                mc.options.sneakKey.setPressed(true);
                next(7);
            }
            case 6 -> {
                if(!ready)return;
                mc.interactionManager.interactItem(p,Hand.OFF_HAND);
                next(8);
            }
            case 7 -> {
                mc.options.sneakKey.setPressed(false);
                if(!(mc.currentScreen instanceof Notebook notes))return;
                photo(mc,"02-handbook");
                require(notes.keyPressed(GLFW.GLFW_KEY_5,0,0),"Missing guide shortcut");
                phase=37;
                wait=8;
            }
            case 37,38,39,40 -> {
                require(mc.currentScreen instanceof Notebook,"Lost guide");
                photo(mc,"book-"+(phase-21));
                if(phase==40){
                    require(mc.currentScreen.keyPressed(GLFW.GLFW_KEY_1,0,0),"Missing start shortcut");
                    phase=29;
                }
                mc.currentScreen.keyPressed(GLFW.GLFW_KEY_RIGHT,0,0);
                next(8);
            }
            case 8 -> {
                photo(mc,"03-routes");
                mc.currentScreen.keyPressed(GLFW.GLFW_KEY_RIGHT,0,0);
                phase=31;
                wait=8;
            }
            case 9 -> {
                photo(mc,"04-layers");
                mc.currentScreen.close();
                phase=22;
                wait=10;
            }
            case 10 -> {
                if(!ready)return;
                server(mc,this::ladder);
                next(65);
            }
            case 11 -> {
                if(!ready || !BASE.equals(p.getBlockPos()))return;
                require(p.getHealth()==20,"Idle damage at ladder");
                server(mc,player -> {
                    require(!player.isCreative() && !player.isSpectator() && player.getHealth()==20,"Expected healthy survival explorer");
                    var survey=new Survey(player.getServerWorld(),BASE,0);
                    for(int h=0;h<24;h++){
                        var reading=survey.read(BASE.up(h));
                        require(reading.natural()>0 && reading.exported()==0 && reading.imported()==0,
                                "Expected an unmodified field at ladder height "+h);
                    }
                    Deepwell.LOG.info("[PLAYTEST] natural field at ladder {}",survey.read(BASE));
                });
                photo(mc,"05-test-shaft");
                mc.options.forwardKey.setPressed(true);
                next(0);
            }
            case 12 -> {
                if(!ready)return;
                mc.options.forwardKey.setPressed(true);
                require(p.getHealth()==20,"Damage before initial climb");
                if(p.getY()<BASE.getY()+1.5)return;
                photo(mc,"10-climb");
                next(0);
            }
            case 13 -> {
                if(!ready)return;
                mc.options.forwardKey.setPressed(true);
                double rise=p.getY()-BASE.getY();
                require(rise<22,"No damage on a continuous natural ascent");
                if(p.getHealth()>=20)return;
                mc.options.forwardKey.setPressed(false);
                injury=p.getHealth();
                require(rise>3.5 && injury>0,"Unexpected damage during initial rise");
                Deepwell.LOG.info("[PLAYTEST] natural ascent {} health {}",rise,injury);
                photo(mc,"06-strain");
                next(0);
            }
            case 14 -> {
                if(!ready)return;
                require(p.getHealth()==injury,"Damage continued during descent");
                if(Math.abs(p.getY()-BASE.getY())>.05)return;
                next(55);
            }
            case 15 -> {
                if(!ready)return;
                require(BASE.equals(p.getBlockPos()) && p.getHealth()==injury,"Damage continued while resting");
                server(mc,player -> {
                    require(BASE.equals(player.getBlockPos()) && player.getHealth()==injury,"Unexpected server health or position at rest");
                    Deepwell.LOG.info("[PLAYTEST] descent and rest health {}",player.getHealth());
                    player.clearStatusEffects();
                    player.setHealth(20);
                });
                photo(mc,"07-rest");
                // Health and position arrive in different packets. Wait at the ladder
                // until the reset is visible, then watch every tick of the long drop.
                phase=36;
                wait=1;
            }
            case 36 -> {
                if(!ready||p.getHealth()!=20)return;
                continuousWorld=world;
                server(mc,this::beginDrop);
                phase=33;
                wait=0;
            }
            case 16 -> {
                if(!ready)return;
                if(camera>0) photo(mc, "layer-"+camera);
                if(camera==7){
                    mc.options.hudHidden=false;
                    server(mc,player -> {
                        require(player.isCreative(),"Camera traversal must finish before survival resumes");
                        player.clearStatusEffects();
                        player.teleport(player.getServerWorld(),gate.getX()+.5,gate.getY()+1,gate.getZ()+.5,0,89);
                        player.setVelocity(Vec3d.ZERO);
                        player.fallDistance=0;
                    });
                    phase=42;
                    wait=40;
                    return;
                }
                int view=camera++;
                server(mc,player -> camera(player,view));
                frame=0;
                wait=95;
            }
            case 42 -> {
                if(!ready || !world.getBlockState(gate).isOf(Content.GATE) || !gate.up().equals(p.getBlockPos()))return;
                server(mc,player -> {
                    require(Stratum.at(player.getBlockY())==Stratum.RIM,"Camera did not return to the rim");
                    player.changeGameMode(GameMode.SURVIVAL);
                });
                phase=17;
                wait=30;
            }
            case 17 -> {
                if(!ready || !world.getBlockState(gate).isOf(Content.GATE))return;
                require(!p.isCreative() && !p.isSpectator(),"Expected survival before saving");
                Deepwell.LOG.info("[PLAYTEST] unloading save");
                mc.world.disconnect();
                mc.disconnect();
                mc.setScreen(new TitleScreen());
                next(35);
            }
            case 18 -> {
                if (!(mc.currentScreen instanceof TitleScreen) || mc.getOverlay()!=null)return;
                mc.createIntegratedServerLoader().start(ID, () -> mc.setScreen(new TitleScreen()));
                next(30);
            }
            case 19 -> {
                if(!ready || !Deepwell.inside(world))return;
                server(mc,player -> {
                    var w=player.getServerWorld();
                    require(gate.equals(ReturnLedger.get(w).arrival(player.getUuid())),"Waypoint lost on reload");
                    require(bed.up().equals(ReturnLedger.get(w).origin(player.getUuid())),"Departure lost on reload");
                    require(w.getBlockEntity(gate) instanceof AnchorEntity g && g.compass() && g.partner()==null,"Compass landing lost on reload");
                    Deepwell.LOG.info("[PLAYTEST] landing and departure persisted across integrated server restart");
                });
                next(35);
            }
            case 20 -> {
                if(!ready || !world.getBlockState(gate).isOf(Content.GATE))return;
                use(mc,gate);
                next(40);
            }
            case 21 -> {
                // Old clients can clear DownloadingTerrainScreen before the next frame is rendered.
                if(!ready || world.getRegistryKey()!=World.OVERWORLD || !world.getBlockState(bed).isOf(Blocks.STONE)) {
                    returnTicks=0;
                    return;
                }
                require(bed.up().equals(p.getBlockPos()),"Wrong return coordinates");
                if(++returnTicks<36)return;
                require(world.getBlockState(bed.withY(world.getBottomY())).isOf(Blocks.BEDROCK),"Damaged natural bedrock");
                server(mc,player->{
                    var ledger=ReturnLedger.get(player.getServerWorld().getServer().getWorld(Deepwell.ABYSS));
                    require(ledger.arrival(player.getUuid())==null && ledger.origin(player.getUuid())==null,"Stale return record");
                    require(bed.up().equals(player.getBlockPos()),"Server returned to wrong position");
                });
                next(1);
                phase=41;
            }
            case 41 -> {
                if(!ready)return;
                photo(mc,"08-return");
                Files.writeString(results.resolve("PASS.txt"),"Normal preset, survival Star Compass, surface entry, unchanged bedrock, notes, " +
                        "natural ascent health " + injury + ", rest, continuous survival drop through " +
                        "six boundaries, seven strata, save/reload and return.\n");
                Deepwell.LOG.info("[PLAYTEST] PASS. Returned to {}",p.getBlockPos());
                stop=true;
                mc.scheduleStop();
            }
            case 22 -> {
                if(!ready)return;
                server(mc,player->{
                    var w=player.getServerWorld();
                    for(int dx=-6;dx<=18;dx++)for(int dz=-6;dz<=6;dz++){
                        var stone = (Math.abs(dz)==6 || dx==-6 || dx==18) ? Blocks.CUT_COPPER :
                                (dz==0 && dx>=0 && dx<=12 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES);
                        w.setBlockState(DEMO.add(dx,-1,dz),stone.getDefaultState());
                    }
                    w.setBlockState(DEMO.add(6,7,13),Blocks.DEEPSLATE_TILES.getDefaultState());
                    player.teleport(w,DEMO.getX()+6.5,DEMO.getY()+8,DEMO.getZ()+13.5,180,36);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance=0;
                });
                next(35);
            }
            case 23 -> {
                if(!ready || !p.getOffHandStack().isOf(Content.METER) || !DEMO.add(6,8,13).equals(p.getBlockPos()))return;
                photo(mc,"09-meter");
                mc.interactionManager.interactItem(p,Hand.OFF_HAND);
                phase=32;
                wait=13;
            }
            case 30 -> {
                photo(mc,"02b-measure");
                mc.currentScreen.keyPressed(GLFW.GLFW_KEY_RIGHT,0,0);
                phase=8;
                wait=8;
            }
            case 31 -> {
                photo(mc,"03b-deep");
                mc.currentScreen.keyPressed(GLFW.GLFW_KEY_RIGHT,0,0);
                phase=9;
                wait=8;
            }
            case 32 -> {
                photo(mc,"11-survey");
                phase=10;
                wait=10;
            }
            case 33 -> {
                if(!ready || p.getY()<230)return;
                require(p.getHealth()==20 && !p.isCreative() && !p.isSpectator(),"Expected healthy survival explorer");
                previousY=p.getY();
                depth=-1;
                next(0);
            }
            case 34 -> {
                require(ready && world==continuousWorld && Deepwell.inside(world),"World or screen changed at boundary");
                require(!p.isCreative() && !p.isSpectator() && p.getHealth()==20,"Survival descent caused damage");
                require(p.getBlockX()==pool.getX() && p.getBlockZ()==pool.getZ(),"Horizontal displacement");
                double dy=previousY-p.getY();
                require(dy>=-0.001 && dy<4.1,"Discontinuous vertical motion: "+dy);
                largestStep=Math.max(largestStep,dy);
                previousY=p.getY();
                var band=Stratum.at(p.getBlockY());
                if(band.ordinal()!=depth) {
                    require(band.ordinal()==depth+1,"Missed a layer");
                    depth++;
                    Deepwell.LOG.info("[PLAYTEST] survival drop {} y={} health={}",band.id,p.getY(),p.getHealth());
                }
                if(!p.isTouchingWater())return;
                require(depth==6 && p.getY()<=LANDING+2,"Landed early");
                Deepwell.LOG.info("[PLAYTEST] all six boundaries crossed without world change, largest tick {} landing {}",largestStep,p.getBlockPos());
                next(9);
            }
            case 35 -> {
                require(ready && p.getHealth()==20 && p.isTouchingWater(),"Unsafe water landing");
                photo(mc,"12-descent");
                server(mc,player->{
                    var w=player.getServerWorld();
                    player.changeGameMode(GameMode.CREATIVE);
                    player.getAbilities().flying=true;
                    player.sendAbilitiesUpdate();
                    for(int i=0;i<4;i++)w.removeBlock(pool.down(i),false);
                    for(int i=0;i<3;i++)for(Direction d:Direction.Type.HORIZONTAL)
                        w.removeBlock(pool.down(i).offset(d),false);
                });
                mc.options.hudHidden=true;
                phase=16;
                frame=0;
                wait=10;
            }
            default -> throw new IllegalStateException("Unknown stage");
        }
    }

    // Find a naturally open line, without digging through any layer boundary.
    // The only fixture below the starting position is a small catch pool.
    private void beginDrop(ServerPlayerEntity player) {
        var w=player.getServerWorld();
        search: for(int dx=-8;dx<=8;dx++) for(int dz=-8;dz<=8;dz++) {
            var candidate=new BlockPos(cx+dx,LANDING,cz+dz);
            boolean empty=true;
            for(int y=LANDING-3;y<=257 && empty;y++)
                empty=w.getBlockState(candidate.withY(y)).isAir();
            for(int i=0;i<3 && empty;i++) for(Direction d:Direction.Type.HORIZONTAL)
                if(!w.getBlockState(candidate.down(i).offset(d)).isAir())empty=false;
            if(empty) {
                pool=candidate;
                break search;
            }
        }
        require(pool!=null,"No open shaft");
        w.setBlockState(pool.down(3),Blocks.SEA_LANTERN.getDefaultState());
        for(int i=0;i<3;i++) for(Direction d:Direction.Type.HORIZONTAL)
            w.setBlockState(pool.down(i).offset(d),Blocks.GLASS.getDefaultState());
        for(int i=2;i>=0;i--) w.setBlockState(pool.down(i),Blocks.WATER.getDefaultState());
        require(player.getHealth()==20,"Reset has not reached the server");
        player.teleport(w,pool.getX()+.5,255,pool.getZ()+.5,85,60);
        player.setVelocity(Vec3d.ZERO);
        player.fallDistance=0;
        Deepwell.LOG.info("[PLAYTEST] open shaft, from y=255 to test pool {}",pool);
    }

    protected static void use(MinecraftClient mc,BlockPos pos) {
        mc.interactionManager.interactBlock(mc.player,Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false));
    }

    private void ladder(ServerPlayerEntity player) {
        ServerWorld w=player.getServerWorld();
        for(int dx=-6;dx<=18;dx++) for(int dz=-6;dz<=6;dz++)
            w.removeBlock(DEMO.add(dx,-1,dz),false);
        w.removeBlock(DEMO.add(6,7,13),false);
        for(int dy=-1;dy<=24;dy++) {
            for(int dx=-3;dx<=3;dx++) for(int dz=-1;dz<=3;dz++) {
                var p=BASE.add(dx,dy,dz);
                Block block = (dy==-1 || dy==24 || Math.abs(dx)==3 || dz==-1 || dz==3)
                        ? (dy%6==0 && dx==2 ? Blocks.SEA_LANTERN : Blocks.DEEPSLATE_BRICKS) : Blocks.AIR;
                w.setBlockState(p,block.getDefaultState(),Block.NOTIFY_LISTENERS);
            }
            if(dy>=0 && dy<24)w.setBlockState(BASE.up(dy),Blocks.LADDER.getDefaultState()
                    .with(LadderBlock.FACING,Direction.SOUTH),Block.NOTIFY_LISTENERS);
        }
        toLadder(player,BASE);
    }

    private void toLadder(ServerPlayerEntity player,BlockPos pos) {
        player.teleport(player.getServerWorld(),pos.getX()+.5,pos.getY(),pos.getZ()+.65,180,-25);
        player.setVelocity(Vec3d.ZERO);
        player.fallDistance=0;
    }

    private void camera(ServerPlayerEntity player,int view) {
        int[][] points={{-38,261,17,-114,34},{0,145,4,-28,-6},{-9,76,2,-80,32},
                {0,-20,0,123,22},{-2,-138,0,10,26},{0,-201,3,132,28},{-10,-313,7,-64,71}};
        int[] a=points[view];
        ServerWorld world=player.getServerWorld();
        if(view==0)player.clearStatusEffects();
        if(view==2) player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION,4000,0,false,false,false));
        player.teleport(world,cx+a[0]+.5,a[1],cz+a[2]+.5,a[3],a[4]);
        player.getAbilities().flying=true;
        player.sendAbilitiesUpdate();
        player.setVelocity(Vec3d.ZERO);
        player.fallDistance=0;
        Deepwell.LOG.info("[PLAYTEST] view {} at {}",view+1,player.getBlockPos());
    }
}
