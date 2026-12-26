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
        check(blocks==496 && items==825 && eggs==64 && mobs==72 && other==2,"Registration totals");
        check(RECIPES.length==870,"Recipe inputs");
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

    private static void verifyRelays(ServerWorld w,int run) {
        w.getChunk(P);
        w.getChunk(Q);
        if (run==1) {
            w.setBlockState(P.up(),Blocks.AIR.getDefaultState());
            w.setBlockState(P,Content.DEEP_RELAY.getDefaultState().with(RelayBlock.FACING,Direction.EAST));
            w.setBlockState(LOW,Content.RELAY.getDefaultState().with(RelayBlock.FACING,Direction.SOUTH));
        }
        check(w.getBlockState(P).isOf(Content.DEEP_RELAY) && w.getBlockEntity(P) instanceof RelayEntity,"Deep relay");
        check(w.getBlockState(LOW).isOf(Content.RELAY) && w.getBlockEntity(LOW) instanceof RelayEntity,"Relay");
        check(w.getBlockState(P).get(RelayBlock.FACING)==Direction.EAST && !w.getBlockState(P).get(RelayBlock.POWERED),"Saved state high");
        check(w.getBlockState(LOW).get(RelayBlock.FACING)==Direction.SOUTH && !w.getBlockState(LOW).get(RelayBlock.POWERED),"Saved state low");
        var initial=new Survey(w,Q,0);
        check(initial.read(Q).imported()>0 && new Survey(w,P,0).read(P).clear(),"Diversion on load");
        var low=LOW.south(12);
        w.getChunk(low);
        check(new Survey(w,low,0).read(low).imported()>0,"Lower spill on load");
        w.setBlockState(P.up(),Blocks.REDSTONE_BLOCK.getDefaultState());
        check(new Survey(w,Q,0).read(Q).imported()==0,"Shutdown");
        w.removeBlock(P.up(),false);
        check(new Survey(w,Q,0).read(Q).imported()>0,"Restart");
        w.setBlockState(P,w.getBlockState(P).with(RelayBlock.FACING,Direction.NORTH));
        check(new Survey(w,Q,0).read(Q).imported()==0 && initial.read(Q).imported()>0,"Rotation and immutable view");
        w.removeBlock(P,false);
        check(new Survey(w,P,0).read(P).exported()==0,"Ghost relay");
        w.setBlockState(P,Content.DEEP_RELAY.getDefaultState().with(RelayBlock.FACING,Direction.EAST));
        check(new Survey(w,Q,0).read(Q).imported()>0,"Replacement");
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
