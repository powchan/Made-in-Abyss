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
    private static final boolean LEGACY=Boolean.getBoolean("deepwell.seedLegacy");
    private static final String PREVIOUS=System.getProperty("deepwell.previous","1.1.0");
    private static final String CURRENT=System.getProperty("deepwell.current","2.2.0-beta.1");
    private static final BlockPos RELAY=new BlockPos(24,240,6);
    private static final BlockPos MARKER=new BlockPos(27,191,5);

    @Override protected void step(MinecraftClient mc) throws Exception {
        if (phase==0 && !(mc.currentScreen instanceof TitleScreen && mc.getOverlay()==null))return;
        if (phase==0) {
            var version=FabricLoader.getInstance().getModContainer("deepwell").orElseThrow().getMetadata().getVersion().getFriendlyString();
            require(version.equals(LEGACY ? PREVIOUS:CURRENT),"Unexpected version "+version);
            Deepwell.LOG.info("[PLAYTEST] Migration version {}",version);
        }
        if (LEGACY) {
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
                require(w.getBlockEntity(gate) instanceof AnchorEntity a && bed.equals(a.partner()),"Legacy pair");
                require(gate.equals(ReturnLedger.get(w).arrival(p.getUuid())),"Legacy waypoint");
                var relay=w.getBlockState(RELAY);
                require(relay.isOf(Content.DEEP_RELAY) && relay.get(RelayBlock.FACING)==Direction.EAST,"Legacy block state");
                require(new Survey(w,RELAY,0).read(RELAY).clear(),"Legacy diversion stopped");
                for(int i=-3;i<=3;i++)require(w.getBlockState(MARKER.up(i)).isOf(Blocks.CYAN_STAINED_GLASS),"Layer boundary changed");
                require(Stratum.at(MARKER.getY())!=Stratum.at(MARKER.getY()+1),"Boundary fixture");
                require(p.getInventory().count(Content.ECHO)==13 && p.getInventory().count(Content.PRISM)==2,"Legacy inventory");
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
            Files.writeString(results.resolve("PASS.txt"),PREVIOUS+" to "+CURRENT+", gate links and return, waypoint, deep relay direction and field,"+
                    " cross-boundary glass, old inventory, new relics in fresh chunks.\n");
            Deepwell.LOG.info("[PLAYTEST] MIGRATION PASS");
            stop=true;mc.scheduleStop();
        }
    }
}
