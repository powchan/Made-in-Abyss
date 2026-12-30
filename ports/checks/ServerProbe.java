package dev.matrix;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.block.RelayBlock;
import dev.deepwell.block.RelayEntity;
import dev.deepwell.block.ReturnLedger;
import dev.deepwell.explore.Folio;
import dev.deepwell.explore.FindItem;
import dev.deepwell.explore.Catalog;
import dev.deepwell.depth.Band;
import dev.deepwell.field.Survey;
import dev.deepwell.world.Stratum;
import dev.deepwell.wild.FieldJournal;
import dev.deepwell.wild.Species;
import dev.deepwell.ruins.TrialLedger;
import java.util.UUID;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Test driver in a separate jar. Only touches a fresh test server's disposable world. */
public final class ServerProbe {
    private static final UUID A=new UUID(750714,1), B=new UUID(750714,2);
    private static final BlockPos P=new BlockPos(-17,270,-18), Q=P.east(12), LOW=P.down(366);
    private static final String[] RECIPES="RECIPE_PATHS".split(" ");

    private static boolean ours(Identifier id) { return id.getNamespace().equals(Deepwell.ID); }
    private static void check(boolean b,String why) { if(!b) throw new AssertionError(why); }

    private static void run(MinecraftServer server) {
        try {
            var w=server.getWorld(Deepwell.ABYSS);
            check(w!=null,"Missing dimension");
            int run=Integer.getInteger("deepwell.test.round",0);
            check(run==1 || run==2,"Unexpected test round");
            check(server.isOnThread(),"Test requires server thread");
            verifyDefinitions(w);
            verifyRelays(w,run);
            verifyState(w,run);
            verifyCompass(w,run);
            verifyJournal(w,run);
            Deepwell.LOG.info("MATRIX PASS round={} high={} low={} two-ledgers=ok",run,P.getY(),LOW.getY());
        } catch(Throwable t) {
            Deepwell.LOG.error("MATRIX FAIL",t);
        }
    }

    private static void verifyDefinitions(ServerWorld w) {
        long blocks=Registries.BLOCK.getIds().stream().filter(ServerProbe::ours).count();
        int items=0,eggs=0,mobs=0,other=0;
        for(var id:Registries.ITEM.getIds()) if (ours(id)) {
            items++;
            if (Registries.ITEM.get(id) instanceof SpawnEggItem) eggs++;
        }
        for(var id:Registries.ENTITY_TYPE.getIds()) if (ours(id)) {
            var e=Registries.ENTITY_TYPE.get(id).create(w);
            check(e!=null,"Missing entity "+id);
            if (e instanceof LivingEntity mob) {
                check(mob.getMaxHealth()>0,"Missing default attributes "+id);
                mobs++;
            } else other++;
            e.discard();
        }
        Deepwell.LOG.info("MATRIX blocks={} items={} eggs={} mobs={} other={}",blocks,items,eggs,mobs,other);
        check(blocks==539 && items==944 && eggs==90 && mobs==98 && other==5,"Registration totals");
        check(RECIPES.length==845,"Recipe inputs");
        for(String path:RECIPES)
            check(w.getRecipeManager().get(Deepwell.id(path)).isPresent(),"Missing recipe "+path);
        for (var s:Stratum.values()) {
            var pos = new BlockPos(P.getX(),s.bottom()+48,P.getZ());
            var b=Band.of(s);
            for (String name:new String[]{"helmet","chestplate","leggings","boots","sword","pickaxe","shovel","axe","hoe"}) {
                var gear=b.item(name).getDefaultStack();
                check(gear.getMaxDamage()>0 && gear.getMaxCount()==1,"Equipment attributes "+s.id+"/"+name);
            }
            check(w.getBiome(pos).matchesId(Deepwell.id(s.id)),"Missing biome "+s.id);
        }
        Deepwell.LOG.info("MATRIX recipes={} biomes=7",RECIPES.length);
    }

    private static void verifyJournal(ServerWorld w,int run) {
        String[] sites={"forest_carrion","goblets_orbpiercer","sea_lurefin","city_weaver","city_cook",
                "city_turbinid","rim_crimsonjaw","city_mist",
                "rim_hammerbeak","rim_gankimasu","rim_gokouge","forest_rohana",
                "forest_ottobasu","forest_inbyo","fault_madokajack","fault_neritantan",
                "goblets_takeguma","goblets_onitsuchibashi","goblets_kuongatari","sea_kassyogashira",
                "sea_hamashirama","city_mizoujack","vortex_abductor","city_yadone",
                "city_daiokaburi","rim_sakawatari","fault_amakagame","sea_edusan","city_local",
                "vortex_tidebird","goblets_springfish"};
        check(Species.SITE_COUNT==sites.length && FieldJournal.COUNT==98,"Incomplete journal");
        var ids=new java.util.HashSet<Identifier>();
        int eggs=0;
        for(int i=0;i<FieldJournal.COUNT;i++) {
            var page=FieldJournal.page(i);
            var cell=dev.deepwell.wild.JournalIndex.locate(i);
            check(cell.archive()==page.archived() && dev.deepwell.wild.JournalIndex.key(
                    cell.archive(),cell.chapter(),cell.row())==i,"Unreachable journal entry "+i);
            if(i>=67&&!cell.archive()) {
                String home=i==73?"fault":sites[i-67].split("_",2)[0];
                check(Stratum.values()[cell.chapter()].id.equals(home),"Wrong field chapter for "+i);
            }
            var id=Registries.ENTITY_TYPE.getId(page.type());
            check(page.index()==i && page.product()!=null && ours(id) && ids.add(id),"Invalid profile "+i);
            check(!page.notes().getString().isBlank(),"Missing journal notes "+id);
            if(i>=67) {
                var kind=Species.site(i-67);
                check(sites[i-67].equals(id.getPath()) && page.type()==kind.type
                        && page.product()==kind.reward(),"Changed site slot "+i);
            }
            if(!page.elder()) {
                var item=Registries.ITEM.get(Deepwell.id(id.getPath()+"_spawn_egg"));
                check(item instanceof SpawnEggItem,"Missing spawn egg "+id);
                eggs++;
            }
        }
        check(eggs==90,"Missing journal egg coverage");
        for(String sound:java.util.List.of("peep","signal","resonance","talons","wings","shell","quills","bellow"))
            check(Registries.SOUND_EVENT.containsId(Deepwell.id(sound)),"Missing sound "+sound);
        Deepwell.LOG.info("MATRIX notes={} sounds=8",ids.size());
        var book=Folio.get(w);
        if(run==1) {
            for(int i=72;i<FieldJournal.COUNT;i++)check(book.observe(A,i,i!=73),"Duplicate observation "+i);
            check(book.observe(B,73,false),"Aliased second observer");
        }
        check(book.studies(A).get(66) && book.studies(A).get(72) && book.studies(A).get(74)
                && book.studies(A).get(75) && book.studies(A).get(92) && book.studies(A).get(93) && book.studies(A).get(94) && book.studies(A).get(95)
                && book.studies(A).get(96) && book.studies(A).get(97)
                && !book.studies(A).get(73) && book.sightings(A).get(73),"New journal bits lost");
        check(book.sightings(B).get(73) && book.sightings(B).cardinality()==2 && book.studies(B).isEmpty(),
                "Mixed journal owners");
        Deepwell.LOG.info("MATRIX journal round={} profiles={} eggs={} slots=72+73+74+75..97 index=30+68",run,ids.size(),eggs);
    }

    private static void checkNatural(ServerWorld w,BlockPos pos) {
        var ref=new dev.deepwell.field.FieldModel(dev.deepwell.ruins.Surveyor.seed(w),dev.deepwell.field.Expeditions.config().stratumStrength);
        var found=new Survey(w,pos,0).read(pos);
        check(found.exported()==0 && found.imported()==0
                && Math.abs(found.strength()-ref.natural(pos.getX(),pos.getY(),pos.getZ()))<1e-9,
                "Legacy block changed natural reading "+pos);
    }
    private static void verifyRelays(ServerWorld w,int run) {
        w.getChunk(P);
        w.getChunk(Q);
        if (run==1) {
            w.setBlockState(P.up(),Blocks.AIR.getDefaultState());
            w.setBlockState(P,Content.DEEP_RELAY.getDefaultState().with(RelayBlock.FACING,Direction.EAST));
            w.setBlockState(LOW,Content.RELAY.getDefaultState().with(RelayBlock.FACING,Direction.SOUTH)
                    .with(RelayBlock.POWERED,true));
        }
        check(w.getBlockState(P).isOf(Content.DEEP_RELAY) && w.getBlockEntity(P) instanceof RelayEntity,"Deep relay");
        check(w.getBlockState(LOW).isOf(Content.RELAY) && w.getBlockEntity(LOW) instanceof RelayEntity,"Relay");
        check(w.getBlockState(P).get(RelayBlock.FACING)==Direction.EAST && !w.getBlockState(P).get(RelayBlock.POWERED),"Saved state high");
        check(w.getBlockState(LOW).get(RelayBlock.FACING)==Direction.SOUTH && w.getBlockState(LOW).get(RelayBlock.POWERED),"Saved state low");
        var initial=new Survey(w,Q,0).read(Q);
        var low=LOW.south(12);
        w.getChunk(low);
        checkNatural(w,P); checkNatural(w,Q); checkNatural(w,LOW); checkNatural(w,low);
        var saved=w.getBlockState(P);
        w.setBlockState(P.up(),Blocks.REDSTONE_BLOCK.getDefaultState());
        check(w.getBlockState(P)==saved,"Legacy block responded to redstone");
        checkNatural(w,P); checkNatural(w,Q);
        w.removeBlock(P.up(),false);
        check(w.getBlockState(P)==saved,"Redstone removal changed saved state");
        w.setBlockState(P,w.getBlockState(P).with(RelayBlock.FACING,Direction.NORTH));
        check(new Survey(w,Q,0).read(Q).equals(initial),"Stale pressure after changing orientation");
        checkNatural(w,P.north(12));
        w.removeBlock(P,false);
        check(w.getBlockEntity(P)==null,"Ghost legacy block entity");
        checkNatural(w,P);
        w.setBlockState(P,saved);
        check(w.getBlockEntity(P) instanceof RelayEntity,"Missing replacement block entity");
        checkNatural(w,P); checkNatural(w,Q);
    }

    private static void verifyCompass(ServerWorld w,int run) {
        var ledger=ReturnLedger.get(w);
        UUID first=new UUID(750714,3), second=new UUID(750714,4);
        BlockPos gate=new BlockPos(-89,271,43);
        BlockPos startA=new BlockPos(-81,67,38), startB=new BlockPos(-95,81,52);
        // Include the high word of a signed cell key in the persistence check.
        long cell=0xffffffff0000002dL;
        if (run==1) {
            check(ledger.landing(cell)==null && !ledger.inUse(gate)
                    && ledger.origin(first)==null && ledger.origin(second)==null,"Nonempty compass profile");
            ledger.rememberCompass(first,gate,startA,cell);
            ledger.rememberCompass(second,gate,startB,cell);
        }
        check(gate.equals(ledger.landing(cell)) && ledger.landing(45L)==null,"Compass cell key changed");
        check(gate.equals(ledger.arrival(first)) && gate.equals(ledger.arrival(second))
                && ledger.inUse(gate),"Shared compass landing lost");
        check(startA.equals(ledger.origin(first)) && startB.equals(ledger.origin(second)),
                "Compass departure positions mixed or lost");
        if (run==2) {
            ledger.forget(first);
            check(ledger.origin(first)==null && ledger.arrival(first)==null && ledger.inUse(gate)
                    && startB.equals(ledger.origin(second)) && gate.equals(ledger.arrival(second)),
                    "First compass return affected the other explorer");
            ledger.forget(second);
            check(ledger.origin(second)==null && ledger.arrival(second)==null && !ledger.inUse(gate)
                    && gate.equals(ledger.landing(cell)),"Final return lost the reusable landing or kept a reservation");
        }
        Deepwell.LOG.info("MATRIX compass round={} shared-landing=ok independent-origins=ok",run);
    }

    private static void verifyState(ServerWorld w,int run) {
        var ledger=ReturnLedger.get(w);
        var book=Folio.get(w);
        var trials=TrialLedger.get(w);
        BlockPos gate=P.west(5);
        if (run==1) {
            check(!ledger.inUse(gate) && book.visited(A)==0 && book.visited(B)==0,"Nonempty test profile");
            ledger.remember(A,gate);
            ledger.remember(B,gate);
            for(var layer:Stratum.values())book.visit(A,layer);
            book.visit(B,Stratum.RIM);
            trials.put(A,1357L,new TrialLedger.Entry(19,22000L,false,false));
            book.observe(A,66,true);
            book.observe(B,4,false);
            var sealed=FindItem.seal(Stratum.CITY,true);
            sealed.setCount(3);
            check(book.post(A,sealed,42000),"Post");
            sealed.setCount(1);
        }
        check(gate.equals(ledger.arrival(A)) && gate.equals(ledger.arrival(B)),"Arrival persistence");
        check(trials.read(A,1357L).bits()==19 && trials.read(A,1357L).deadline()==22000L
                && trials.read(B,1357L).bits()==0,"Independent trial records");
        check(book.visited(A)==127 && book.visited(B)==1,"Visit masks");
        check(book.studies(A).get(66) && !book.sightings(A).get(4) && book.sightings(B).get(4) && book.studies(B).isEmpty(),"Journal isolation");
        check(book.pending(A)==1 && book.pending(B)==0 && book.waitTime(A,41900)==100,"Mail persistence");
        if (run==2) {
            ledger.forget(A);
            check(ledger.inUse(gate) && ledger.arrival(A)==null && gate.equals(ledger.arrival(B)),"Shared reservation");
            ledger.forget(B);
            check(!ledger.inUse(gate),"Final exit");
            check(book.collect(B,44000).isEmpty(),"Wrong recipient");
            var parcel=book.collect(A,42000);
            check(parcel.isOf(Catalog.SEALED) && parcel.getCount()==3 && book.pending(A)==0,"Mail round trip");
            check(FindItem.layer(parcel)==Stratum.CITY && FindItem.reverse(parcel),"Item metadata lost in mail");
        }
    }
}
