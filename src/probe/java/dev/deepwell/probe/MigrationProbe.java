package dev.deepwell.probe;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.block.AnchorEntity;
import dev.deepwell.block.RelayBlock;
import dev.deepwell.block.ReturnLedger;
import dev.deepwell.field.Survey;
import dev.deepwell.world.Stratum;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.world.BackupPromptScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** The first process runs against a previous release. Only a new, uniquely named probe instance is allowed. */
public final class MigrationProbe extends ClientProbe {
    private static final Path META=Path.of("legacy-meta.txt");
    private static final String PREVIOUS=System.getProperty("deepwell.previous","1.1.0");
    private static final String CURRENT=System.getProperty("deepwell.current","2.2.0-beta.5");
    // The first release line had no bestiary. Do not resolve its classes when seeding those jars.
    private static final int PREVIOUS_COUNT=switch(PREVIOUS) {
        case "2.0.0","2.1.0" -> 67;
        case "2.2.0-beta.1" -> 72;
        default -> 0;
    };
    private BlockPos compassGate;
    private static final BlockPos RELAY=new BlockPos(24,240,6);
    private static final BlockPos MARKER=new BlockPos(27,191,5);

    @Override protected void step(MinecraftClient mc) throws Exception {
        if (phase==0 && !(mc.currentScreen instanceof TitleScreen && mc.getOverlay()==null))return;
        if (phase==0) {
            var version=FabricLoader.getInstance().getModContainer("deepwell").orElseThrow().getMetadata().getVersion().getFriendlyString();
            require(version.equals(SEED_LEGACY ? PREVIOUS:CURRENT),"Unexpected version "+version);
            Deepwell.LOG.info("[PLAYTEST] Migration version {}",version);
        }
        if (SEED_LEGACY) {
            if (phase==0)require(!Files.exists(Path.of("saves",ID))&&!Files.exists(META),"Must start in a new instance");
            if (phase<5) {super.step(mc);return;}
            if (phase==5) {
                server(mc,p->{
                    var w=p.getServerWorld();
                    w.setBlockState(RELAY.up(),Blocks.AIR.getDefaultState());
                    w.setBlockState(RELAY,Content.DEEP_RELAY.getDefaultState().with(RelayBlock.FACING,Direction.EAST));
                    for (int i=-3;i<=3;i++)w.setBlockState(MARKER.up(i),Blocks.CYAN_STAINED_GLASS.getDefaultState());
                    p.getInventory().setStack(6,new ItemStack(Content.ECHO,13));
                    p.getInventory().setStack(7,new ItemStack(Content.PRISM,2));
                    p.getInventory().markDirty();
                    require(gate.equals(ReturnLedger.get(w).arrival(p.getUuid())),"Missing legacy link");
                    if(PREVIOUS_COUNT>0) {
                        var old=dev.deepwell.explore.Folio.get(w);
                        old.observe(p.getUuid(),63,false);
                        old.observe(p.getUuid(),PREVIOUS_COUNT-1,true);
                    }
                    var worn=p.getInventory().getStack(5);
                    require(worn.isOf(entryItem()) && worn.getDamage()==1,"Missing worn legacy tool");
                });
                next(30);return;
            }
            Files.writeString(META,bed.asLong()+"\n"+gate.asLong()+"\n");
            photo(mc,"before");
            stop=true;
            mc.scheduleStop();
            return;
        }
        if(phase==0) {
            List<String> positions=Files.readAllLines(META);
            bed=BlockPos.fromLong(Long.parseLong(positions.get(0)));
            gate=BlockPos.fromLong(Long.parseLong(positions.get(1)));
            mc.createIntegratedServerLoader().start(ID,()->mc.setScreen(new TitleScreen()));
            next(25);return;
        }
        if (mc.currentScreen instanceof BackupPromptScreen prompt) {
            var buttons=prompt.children().stream().filter(c -> c instanceof ButtonWidget).map(c -> (ButtonWidget)c).toList();
            if(!buttons.isEmpty() && buttons.get(0).active)buttons.get(0).onPress();
            wait=45;
            return;
        }
        if(mc.player==null||mc.world==null||mc.currentScreen!=null||mc.getOverlay()!=null)return;
        if (phase==1 && Deepwell.inside(mc.world)) {
            server(mc,p->{
                var w=p.getServerWorld();
                require(w.getBlockEntity(gate) instanceof AnchorEntity a && !a.compass() && bed.equals(a.partner()),"Legacy pair");
                require(gate.equals(ReturnLedger.get(w).arrival(p.getUuid())) && ReturnLedger.get(w).origin(p.getUuid())==null,"Legacy waypoint");
                var relay=w.getBlockState(RELAY);
                require(relay.isOf(Content.DEEP_RELAY) && relay.get(RelayBlock.FACING)==Direction.EAST,"Legacy block state");
                require(w.getBlockEntity(RELAY) instanceof dev.deepwell.block.RelayEntity,"Missing legacy block entity");
                var oldSite=new Survey(w,RELAY,12);
                var rock=new dev.deepwell.field.FieldModel(dev.deepwell.ruins.Surveyor.seed(w),dev.deepwell.field.Expeditions.config().stratumStrength);
                for(var pos:java.util.List.of(RELAY,RELAY.east(12))){
                    var reading=oldSite.read(pos);
                    require(reading.imported()==0 && reading.exported()==0 &&
                            Math.abs(reading.strength()-rock.natural(pos.getX(),pos.getY(),pos.getZ()))<1e-9,
                            "Old saved block affected the field at "+pos);
                }
                for(int i=-3;i<=3;i++)require(w.getBlockState(MARKER.up(i)).isOf(Blocks.CYAN_STAINED_GLASS),"Layer boundary changed");
                require(Stratum.at(MARKER.getY())!=Stratum.at(MARKER.getY()+1),"Boundary fixture");
                require(p.getInventory().count(Content.ECHO)==13 && p.getInventory().count(Content.PRISM)==2,"Legacy inventory");
                require(p.getInventory().getStack(5).isOf(Content.LEGACY_COMPASS),"Lost retired item ID");
                if(PREVIOUS_COUNT>0) {
                    var book=dev.deepwell.explore.Folio.get(w);
                    var known=new java.util.BitSet();
                    known.set(PREVIOUS_COUNT-1);
                    require(book.studies(p.getUuid()).equals(known),"Lost old bestiary study");
                    known.set(63);
                    require(book.sightings(p.getUuid()).equals(known),"Lost or shifted old bestiary sightings");
                    Deepwell.LOG.info("[PLAYTEST] retained journal entries 63 and {} across upgrade",PREVIOUS_COUNT-1);
                }
                ExpeditionProbe.verifyFreshChunk(w);
                p.teleport(w,gate.getX()+.5,gate.getY()+1,gate.getZ()+.5,0,86);
                p.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
                p.playerScreenHandler.sendContentUpdates();
            });
            next(40);
        } else if (phase==2 && mc.world.getBlockState(gate).isOf(Content.GATE)) {
            photo(mc,"after");
            use(mc,gate);
            next(50);
        } else if (phase==3 && mc.world.getRegistryKey()==World.OVERWORLD) {
            require(bed.up().equals(mc.player.getBlockPos()),"Return from migrated Abyss");
            photo(mc,"return");
            server(mc,p->{
                p.setStackInHand(Hand.MAIN_HAND,p.getInventory().removeStack(5));
                p.playerScreenHandler.sendContentUpdates();
            });
            next(15);
        } else if (phase==4 && mc.player.getMainHandStack().isOf(Content.LEGACY_COMPASS)) {
            // An old, worn tool should now perform the compass action even above an existing pair.
            mc.interactionManager.interactItem(mc.player,Hand.MAIN_HAND);
            next(55);
        } else if (phase==5 && Deepwell.inside(mc.world)) {
            server(mc,p->{
                var w=p.getServerWorld();
                var records=ReturnLedger.get(w);
                compassGate=records.arrival(p.getUuid());
                require(p.getMainHandStack().isOf(entryItem()) && p.getMainHandStack().getCount()==1
                        && p.getMainHandStack().getDamage()==0,"Legacy tool did not convert to an intact Star Compass");
                require(compassGate!=null && !compassGate.equals(gate) && bed.up().equals(records.origin(p.getUuid()))
                        && w.getBlockEntity(compassGate) instanceof AnchorEntity a && a.compass(),"Missing separate compass landing");
                require(w.getBlockEntity(gate) instanceof AnchorEntity a && bed.equals(a.partner()),"Replaced old pair");
            });
            next(25);
        } else if (phase==6 && mc.world.getBlockState(compassGate).isOf(Content.GATE)) {
            use(mc,compassGate);
            next(55);
        } else if (phase==7 && mc.world.getRegistryKey()==World.OVERWORLD && mc.world.getBlockState(bed).isOf(Content.GATE)) {
            require(bed.up().equals(mc.player.getBlockPos()) && mc.player.getMainHandStack().isOf(entryItem()),"Converted compass return");
            mc.options.sneakKey.setPressed(true);
            next(12);
        } else if (phase==8 && mc.player.isSneaking()) {
            use(mc,bed);
            next(25);
        } else if (phase==9 && mc.world.getBlockState(bed).isOf(Blocks.BEDROCK)) {
            mc.options.sneakKey.setPressed(false);
            server(mc,p->{
                var w=p.getServerWorld().getServer().getWorld(Deepwell.ABYSS);
                require(w.isAir(gate) && w.getBlockEntity(compassGate) instanceof AnchorEntity a && a.compass(),"Wrong gate sealed");
                require(ReturnLedger.get(w).arrival(p.getUuid())==null && ReturnLedger.get(w).origin(p.getUuid())==null,"Stale route after migration");
            });
            next(8);
        } else if (phase==10) {
            photo(mc,"sealed");
            Files.writeString(results.resolve("PASS.txt"),PREVIOUS+" to "+CURRENT+", legacy link and return, retired tool converted, separate compass landing,"+
                    " owner sealed old pair, inert legacy deep relay, cross-boundary glass, inventory, fresh distant chunks without duplicate shafts.\n");
            Deepwell.LOG.info("[PLAYTEST] MIGRATION PASS");
            stop=true;mc.scheduleStop();
        }
    }
}
