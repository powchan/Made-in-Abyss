package dev.deepwell.probe;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.block.AnchorEntity;
import dev.deepwell.block.ReturnLedger;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.Folio;
import dev.deepwell.explore.Relic;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.world.BackupPromptScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Two separate launches. The archived preview already uses a Star Compass.
 * A staged ascent checks the saved protection at both lethal thresholds.
 * Only the crossing positions, old inventory and pending mail are fixtures. */
public final class PreviewMigrationProbe extends ClientProbe {
    private static final Path META=Path.of("legacy-meta.txt");
    private static final boolean SEED=Boolean.getBoolean("deepwell.seedPreview");
    private static final BlockPos START=new BlockPos(-24,-341,-9);
    private static final BlockPos GLASS=START.add(4,0,0).withY(-289);
    private static final String PREVIOUS=System.getProperty("deepwell.previous");
    private static final boolean OLD_STREET="2.2.0-beta.6".equals(PREVIOUS);
    private static final boolean VILLAGER=OLD_STREET||"2.2.0-beta.5".equals(PREVIOUS);

    /** Keep a player block at the location of the future lower street.
     * Seed the debt through the old jar's public gameplay method. */
    private static void oldStreet(ServerPlayerEntity p,boolean create){
        var w=p.getServerWorld();
        long seed=dev.deepwell.ruins.Surveyor.seed(w);
        var site=dev.deepwell.world.Landmark.forCell(seed,new dev.deepwell.world.Landform(seed),0,0,
                dev.deepwell.world.Stratum.CITY);
        var mark=site.point(0,-18,3);
        w.getChunk(site.marker());
        if(create){
            w.setBlockState(mark,Blocks.LAPIS_BLOCK.getDefaultState());
            dev.deepwell.ruins.SiteUse.owe(p,site.marker(),10);
        }
        require(w.getBlockState(mark).isOf(Blocks.LAPIS_BLOCK),"Old construction under village was overwritten");
        for(int i=0;i<2;i++)
            require(dev.deepwell.ruins.SiteUse.balance(p)==5,"Old balance not migrated exactly once");
        if(!create&&!SEED){
            require(!dev.deepwell.world.UnderMarket.exists(w,site),"Lower street fabricated beneath an old village");
            require(dev.deepwell.explore.VillageBook.of(p).generation()==1&&
                !dev.deepwell.explore.VillageLives.resident(p),"Unexpected new permanent choice");
            Deepwell.LOG.info("[PLAYTEST] old village foundations, five pearls of debt once, fresh explorer");
        }
    }

    private static void stage(ServerPlayerEntity player,int y) {
        var w=player.getServerWorld();
        var pos=START.withY(y);
        for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++){
            w.setBlockState(pos.add(i,-1,j),Blocks.STONE.getDefaultState());
            for(int h=0;h<=3;h++)w.setBlockState(pos.add(i,h,j),Blocks.AIR.getDefaultState());
        }
        player.teleport(w,pos.getX()+.5,y,pos.getZ()+.5,0,0);
        player.setVelocity(Vec3d.ZERO);
        player.fallDistance=0;
    }

    private void check(ServerPlayerEntity player) {
        var w=player.getServerWorld();
        require(!player.isCreative() && !player.isSpectator() && player.isAlive(),"Expected living survival player");
        require(Deepwell.inside(w) && player.getBlockPos().equals(START),"Departure depth changed");
        var id=player.getUuid();
        var ledger=ReturnLedger.get(w);
        var book=Folio.get(w);
        require(gate.equals(ledger.arrival(id)) && bed.up().equals(ledger.origin(id)),"Lost personal compass return");
        require(w.getBlockEntity(gate) instanceof AnchorEntity a && a.compass(),"Lost compass platform");
        require(book.pass(id)==7 && !book.hollow(id),"Lost prepaid ascent or hollowed early");
        require(book.sightings(id).get(63) && book.studies(id).get(74),"Missing observation across 64-bit boundary");
        if(VILLAGER)require(book.sightings(id).get(95) && book.studies(id).get(95),"Missing village study");
        if(OLD_STREET)oldStreet(player,false);
        require((book.known(id)&Relic.SUN_CANNON.bit)!=0,"Missing old discovery");
        require(book.pending(id)==1,"Lost parcel");
        require(player.getInventory().count(entryItem())==1 &&
                player.getInventory().count(Catalog.relic(Relic.FROST_EYE))==1 &&
                player.getInventory().count(Catalog.relic(Relic.SUN_CANNON))==0,"Wrong equipment or duplicated offering");
        for(int y=-2;y<=3;y++)
            require(w.getBlockState(GLASS.up(y)).isOf(Blocks.CYAN_STAINED_GLASS),"Layer marker overwritten");
    }

    @Override protected void step(MinecraftClient mc) throws Exception {
        if(phase==0){
            if(!(mc.currentScreen instanceof TitleScreen) || mc.getOverlay()!=null)return;
            var version=FabricLoader.getInstance().getModContainer("deepwell").orElseThrow().getMetadata().getVersion().getFriendlyString();
            require(version.equals(SEED?PREVIOUS:System.getProperty("deepwell.current")) && !SEED_LEGACY,"Wrong preview");
            if(SEED)require(!Files.exists(Path.of("saves",ID)) && !Files.exists(META),"Not an empty preview profile");
            else {
                var rows=Files.readAllLines(META);
                bed=BlockPos.fromLong(Long.parseLong(rows.get(0)));
                gate=BlockPos.fromLong(Long.parseLong(rows.get(1)));
                mc.createIntegratedServerLoader().start(ID,()->mc.setScreen(new TitleScreen()));
                next(25);
                return;
            }
        }
        if(SEED && phase<5){super.step(mc);return;}
        if(mc.currentScreen instanceof BackupPromptScreen prompt) {
            var choices=prompt.children().stream().filter(c -> c instanceof ButtonWidget).map(c -> (ButtonWidget)c).toList();
            if(!choices.isEmpty() && choices.get(0).active)choices.get(0).onPress();
            wait=45;
            return;
        }
        if(mc.player==null || mc.world==null || mc.getOverlay()!=null || mc.currentScreen!=null)return;
        if(SEED) {
            switch(phase){
                case 5 -> {
                    server(mc,p->{
                        var w=p.getServerWorld();
                        var book=Folio.get(w);
                        book.identify(p.getUuid(),Relic.SUN_CANNON);
                        book.observe(p.getUuid(),63,false);
                        book.observe(p.getUuid(),74,true);
                        if(VILLAGER)book.observe(p.getUuid(),95,true);
                        if(OLD_STREET)oldStreet(p,true);
                        require(book.post(p.getUuid(),new ItemStack(Content.ECHO,9),0L),"Could not post");
                        p.getInventory().setStack(7,new ItemStack(entryItem()));
                        p.getInventory().setStack(8,new ItemStack(Catalog.relic(Relic.FROST_EYE)));
                        p.setStackInHand(Hand.MAIN_HAND,new ItemStack(Catalog.relic(Relic.SUN_CANNON)));
                        p.playerScreenHandler.sendContentUpdates();
                        stage(p,START.getY());
                        for(int y=-2;y<=3;y++)
                            w.setBlockState(GLASS.up(y),Blocks.CYAN_STAINED_GLASS.getDefaultState());
                    });
                    next(35);
                }
                case 6 -> {mc.options.sneakKey.setPressed(true);next(9);}
                case 7 -> {
                    if(!mc.player.isSneaking())return;
                    mc.interactionManager.interactItem(mc.player,Hand.MAIN_HAND);
                    next(15);
                }
                case 8 -> {mc.options.sneakKey.setPressed(false);server(mc,this::check);next(12);}
                case 9 -> {
                    Files.writeString(META,bed.asLong()+"\n"+gate.asLong()+"\n");
                    photo(mc,"before");
                    stop=true;
                    mc.scheduleStop();
                }
            }
            return;
        }
        switch(phase) {
            case 1 -> {
                if(!Deepwell.inside(mc.world))return;
                server(mc,p->{
                    check(p);
                    if(VILLAGER)Deepwell.LOG.info("[PLAYTEST] retained village study 95");
                    ExpeditionProbe.verifyFreshChunk(p.getServerWorld());
                    Deepwell.LOG.info("[PLAYTEST] preview retained personal arrival, paid VII, journal 63 and 74, old relic, pending mail");
                });
                next(25);
            }
            case 2 -> {photo(mc,"after");server(mc,p->stage(p,-288));next(22);}
            case 3 -> {
                server(mc,p->{
                    var book=Folio.get(p.getServerWorld());
                    require(p.isAlive() && p.getBlockY()==-288 && book.pass(p.getUuid())==0 &&
                            !book.hollow(p.getUuid()),"VII pass not spent exactly once");
                    p.setStackInHand(Hand.MAIN_HAND,p.getInventory().removeStack(8));
                    p.playerScreenHandler.sendContentUpdates();
                });
                mc.options.sneakKey.setPressed(true);
                next(15);
            }
            case 4 -> {
                if(!mc.player.isSneaking() || mc.player.getMainHandStack().isEmpty())return;
                mc.interactionManager.interactItem(mc.player,Hand.MAIN_HAND);
                next(15);
            }
            case 5 -> {
                mc.options.sneakKey.setPressed(false);
                server(mc,p->{
                    require(Folio.get(p.getServerWorld()).pass(p.getUuid())==6 && p.getMainHandStack().isEmpty(),
                            "Legacy rare item could not pay for VI");
                    stage(p,-192);
                });
                next(20);
            }
            case 6 -> {
                server(mc,p->{
                    var w=p.getServerWorld();
                    var book=Folio.get(w);
                    require(!book.hollow(p.getUuid()) && book.pass(p.getUuid())==0 && p.isAlive() && p.getBlockY()==-192,
                            "VI pass not spent exactly once");
                    p.teleport(w,gate.getX()+.5,gate.getY()+1,gate.getZ()+.5,0,89);
                    p.fallDistance=0;
                });
                next(45);
            }
            case 7 -> {
                if(!mc.world.getBlockState(gate).isOf(Content.GATE))return;
                use(mc,gate);
                next(55);
            }
            case 8 -> {
                if(mc.world.getRegistryKey()!=World.OVERWORLD)return;
                require(bed.up().equals(mc.player.getBlockPos()),"Wrong home");
                photo(mc,"return");
                server(mc,p->{
                    var w=p.getServerWorld();
                    var book=Folio.get(w);
                    var id=p.getUuid();
                    var item=book.collect(id,w.getTime());
                    require(item.isOf(Content.ECHO) && item.getCount()==9 && book.collect(id,w.getTime()).isEmpty(),
                            "Lost or duplicated previous parcel");
                    var ledger=ReturnLedger.get(w.getServer().getWorld(Deepwell.ABYSS));
                    require(ledger.origin(id)==null && ledger.arrival(id)==null,"Uncleared preview waypoint");
                    Deepwell.LOG.info("[PLAYTEST] upgraded preview: crossed staged VII and VI with two payments, returned, collected once");
                });
                next(10);
            }
            case 9 -> {
                Files.writeString(results.resolve("PASS.txt"),PREVIOUS+" to "+System.getProperty("deepwell.current")+
                        ", personal compass, staged VII and VI crossings, two payments, cross-layer glass, journal, parcel collected once.\n");
                stop=true;
                mc.scheduleStop();
            }
        }
    }
}
