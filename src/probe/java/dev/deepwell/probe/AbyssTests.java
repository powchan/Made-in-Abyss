package dev.deepwell.probe;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.block.AnchorBlock;
import dev.deepwell.block.AnchorEntity;
import dev.deepwell.block.RelayBlock;
import dev.deepwell.block.ReturnLedger;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.Relic;
import dev.deepwell.field.Survey;
import dev.deepwell.world.Stratum;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.*;
import net.minecraft.recipe.RecipeType;
import net.minecraft.screen.CraftingScreenHandler;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;

public final class AbyssTests implements FabricGameTest {
    private static ServerWorld abyss(TestContext ctx) {
        ServerWorld world = ctx.getWorld().getServer().getWorld(Deepwell.ABYSS);
        ctx.assertTrue(world != null, "Abyss dimension did not load");
        return world;
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 500)
    public void strataAndConstruction(TestContext ctx) {
        ServerWorld world = abyss(ctx);
        ctx.assertTrue(world.getBottomY() == -384 && world.getTopY() == 288, "Wrong dimension height");
        for (Stratum s : Stratum.values()) {
            BlockPos pos = new BlockPos(8, s.bottom() + 42, 7);
            ctx.assertTrue(world.getBiome(pos).matchesId(Deepwell.id(s.id)), "Missing biome " + s.id);
            if (s == Stratum.VORTEX) continue;
            for (int dy = -2; dy <= 2; dy++) {
                BlockPos p = new BlockPos(8,s.bottom()+dy,7);
                world.setBlockState(p,Blocks.GLASS.getDefaultState());
                ctx.assertTrue(world.getBlockState(p).isOf(Blocks.GLASS), "Block could not span " + s.id);
            }
        }
        ctx.assertTrue(world.getBlockState(new BlockPos(2,-384,8)).isOf(Blocks.BEDROCK), "No floor");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 500)
    public void relayAcrossChunks(TestContext ctx) {
        ServerWorld world = abyss(ctx);
        BlockPos pos = new BlockPos(15,228,10);
        BlockPos shaft = pos.east(2);
        BlockPos spill = shaft.east(12);
        world.getChunk(spill);
        world.setBlockState(pos.up(),Blocks.AIR.getDefaultState());
        var baseline=new Survey(world,shaft,12);
        world.setBlockState(pos,Content.RELAY.getDefaultState().with(RelayBlock.FACING, Direction.EAST));
        var original = new Survey(world,shaft,12);
        var r = original.read(shaft);
        ctx.assertTrue(r.equals(baseline.read(shaft)) && r.exported()==0 && r.imported()==0,"Legacy block changed shaft pressure");
        ctx.assertTrue(original.read(spill).equals(baseline.read(spill)),"Legacy spill crossed a chunk boundary");
        var legacy=world.getBlockState(pos);
        var player=ctx.createMockSurvivalPlayer();
        ctx.assertTrue(!legacy.onUse(world,player,Hand.MAIN_HAND,hit(pos)).isAccepted()
                && world.getBlockState(pos)==legacy,"Retired block still rotates on use");
        world.setBlockState(pos.up(),Blocks.REDSTONE_BLOCK.getDefaultState());
        ctx.assertTrue(world.getBlockState(pos)==legacy,"Redstone still changes a retired relay");
        ctx.assertTrue(new Survey(world,shaft,0).read(shaft).equals(r), "Power altered natural strength");
        world.removeBlock(pos.up(),false);
        ctx.assertTrue(world.getBlockState(pos)==legacy && new Survey(world,shaft,0).read(shaft).equals(r),
                "Power removal reactivated a retired block");
        world.setBlockState(pos,world.getBlockState(pos).with(RelayBlock.FACING,Direction.SOUTH));
        var rotated = new Survey(world,shaft,12);
        ctx.assertTrue(rotated.read(spill).equals(baseline.read(spill))
                && rotated.read(shaft.south(12)).equals(baseline.read(shaft.south(12))),"Old orientation still has an effect");
        world.breakBlock(pos,true);
        ctx.assertTrue(new Survey(world,shaft,0).read(shaft).exported() == 0, "Ghost field after removal");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void allCraftingRecipes(TestContext ctx) {
        var world = ctx.getWorld();
        for (String path : List.of("star_compass","field_meter","star_chime")) {
            ctx.assertTrue(world.getRecipeManager().get(Deepwell.id(path)).isPresent(), "Missing recipe: "+path);
        }
        var player = ctx.createMockSurvivalPlayer();
        var grid = new CraftingInventory(new CraftingScreenHandler(0, player.getInventory()),3,3);
        ctx.assertTrue(world.getRecipeManager().get(Deepwell.id("bedrock_drill")).isEmpty(),"Retired recipe still available");
        grid.setStack(3,new ItemStack(Items.COPPER_INGOT));
        grid.setStack(4,new ItemStack(Items.COMPASS));
        grid.setStack(5,new ItemStack(Items.COPPER_INGOT));
        grid.setStack(7,new ItemStack(Items.REDSTONE));
        ctx.assertTrue(world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING,grid,world).isEmpty(),"Diamond bypass");
        craft(ctx,grid,Catalog.relic(Relic.STAR_COMPASS),1,null,Items.DIAMOND,null, Items.COPPER_INGOT,Items.COMPASS,Items.COPPER_INGOT,
                null,Items.REDSTONE,null);
        craft(ctx,grid,Content.METER,1, null,Items.GLASS,null, Items.COPPER_INGOT,Items.COMPASS,Items.COPPER_INGOT,
                null,Items.REDSTONE,null);
        for (String retired : List.of("relay","deep_relay"))
            ctx.assertTrue(world.getRecipeManager().get(Deepwell.id(retired)).isEmpty(),"Retired recipe "+retired);
        craft(ctx,grid,Content.CHIME,1,null,Content.STAR,null,Items.GOLD_INGOT,Content.PRISM,Items.GOLD_INGOT,null,Items.FEATHER,null);
        ctx.complete();
    }

    private static void craft(TestContext ctx,CraftingInventory grid,Item output,int amount,Item... ingredients) {
        for (int i=0;i<9;i++) grid.setStack(i,ingredients[i]==null ? ItemStack.EMPTY : new ItemStack(ingredients[i]));
        var world=ctx.getWorld();
        var recipe=world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING,grid,world).orElseThrow();
        var result=recipe.value().craft(grid,world.getRegistryManager());
        ctx.assertTrue(result.isOf(output) && result.getCount()==amount,"Unexpected crafting output for "+output);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void safeLandingAvoidsSuffocationAndMagma(TestContext ctx) {
        ServerWorld w=ctx.getWorld();
        BlockPos at=ctx.getAbsolutePos(new BlockPos(3,1,3));
        w.setBlockState(at,Content.GATE.getDefaultState());
        w.setBlockState(at.up(2),Blocks.STONE.getDefaultState());
        w.setBlockState(at.west(),Blocks.MAGMA_BLOCK.getDefaultState());
        w.setBlockState(at.east(),Blocks.STONE.getDefaultState());
        BlockPos exit=AnchorBlock.landing(w,at);
        ctx.assertTrue(exit!=null && !exit.equals(at.up()) && !exit.equals(at.west().up()),"Blocked exit or hot floor");
        ctx.assertTrue(w.isAir(exit) && w.isAir(exit.up()),"Unsafe headroom");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400)
    public void turnedOutletsDoNotChain(TestContext ctx) {
        ServerWorld w=abyss(ctx);
        BlockPos a=new BlockPos(-3,241,0), b=a.east(12);
        w.setBlockState(a,Content.DEEP_RELAY.getDefaultState().with(RelayBlock.FACING,Direction.EAST));
        w.setBlockState(b,Content.DEEP_RELAY.getDefaultState().with(RelayBlock.FACING,Direction.WEST));
        var scan=new Survey(w,a,12);
        var left=scan.read(a);
        var right=scan.read(b);
        ctx.assertTrue(left.imported()==0 && left.exported()==0 && left.strength()==left.natural(),"Left legacy block active");
        ctx.assertTrue(right.imported()==0 && right.exported()==0 && right.strength()==right.natural(),"Right legacy block active");
        w.removeBlock(a,false);
        w.removeBlock(b,false);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mineableResourcesAndDrops(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        var pick = new ItemStack(Items.DIAMOND_PICKAXE);
        BlockPos pos = ctx.getAbsolutePos(new BlockPos(2,1,2));
        for (var block : List.of(Content.RELAY,Content.DEEP_RELAY,Content.ECHO_ORE,Content.PRISM_ORE,Content.STAR_ORE)) {
            world.setBlockState(pos, block.getDefaultState());
            var loot = Block.getDroppedStacks(block.getDefaultState(),world,pos,world.getBlockEntity(pos),null,pick);
            ctx.assertTrue(!loot.isEmpty(), "Missing loot for " + block);
            if (block instanceof RelayBlock) ctx.assertTrue(loot.stream().allMatch(s->s.isOf(Items.COPPER_INGOT)),
                    "Legacy blocks should only return ordinary copper ingots");
            else ctx.assertTrue(pick.isSuitableFor(block.getDefaultState()), "Wrong mining tags for " + block);
        }
        ctx.assertTrue(Block.getDroppedStacks(Content.GATE.getDefaultState(),world,pos,null,null,pick).isEmpty(), "Gate dropped loot");
        ctx.complete();
    }

    private static BlockHitResult hit(BlockPos pos) {
        return new BlockHitResult(Vec3d.ofCenter(pos), Direction.UP, pos, false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 600)
    public void compassRoundTrip(TestContext ctx) {
        var world=ctx.getWorld();
        var below=abyss(ctx);
        var ledger=ReturnLedger.get(below);
        var origin=new BlockPos(-172,84,-151);
        var bottom=origin.withY(world.getBottomY());
        world.setBlockState(bottom,Blocks.BEDROCK.getDefaultState());
        world.setBlockState(origin.down(),Blocks.STONE.getDefaultState());
        world.setBlockState(origin,Blocks.AIR.getDefaultState());
        world.setBlockState(origin.up(),Blocks.AIR.getDefaultState());
        var compass=Catalog.relic(Relic.STAR_COMPASS);
        try (var visitor=new Explorer(ctx,"CompassDiver")) {
            var player=visitor.player;
            var id=player.getUuid();
            visitor.hands(compass,null);
            visitor.visit(world,origin.withY(world.getTopY()-10));
            ctx.assertTrue(!visitor.use() && player.getServerWorld()==world && ledger.arrival(id)==null
                    && ledger.origin(id)==null,"Started without any safe return point");
            visitor.visit(world,origin);
            ctx.assertTrue(visitor.use() && player.getServerWorld()==below,"Star Compass did not enter the Abyss");
            player.onTeleportationDone();
            var dest=ledger.arrival(id);
            ctx.assertTrue(dest!=null && Stratum.at(dest.getY())==Stratum.RIM && origin.equals(ledger.origin(id)),"Wrong route");
            ctx.assertTrue(visitor.count(compass)==1 && player.getMainHandStack().getDamage()==0,"Compass consumed or damaged");
            ctx.assertTrue(world.getBlockState(origin.down()).isOf(Blocks.STONE) && world.isAir(origin) && world.isAir(origin.up())
                    && world.getBlockState(bottom).isOf(Blocks.BEDROCK),"Changed Overworld terrain");
            var persisted=BlockEntity.createFromNbt(dest,below.getBlockState(dest),below.getBlockEntity(dest).createNbtWithId());
            ctx.assertTrue(persisted instanceof AnchorEntity saved && saved.compass() && saved.partner()==null
                    && saved.driller()==null,"Saved a paired entrance instead of a compass landing");
            ctx.assertTrue(below.isAir(player.getBlockPos()) && below.isAir(player.getBlockPos().up()),"Suffocating landing");
            visitor.hands(Content.CHIME,null);
            ctx.assertTrue(visitor.use() && player.hasStatusEffect(StatusEffects.SLOW_FALLING)
                    && player.hasStatusEffect(StatusEffects.NIGHT_VISION)
                    && player.getItemCooldownManager().isCoolingDown(Content.CHIME),"Chime effects or cooldown missing");
            visitor.hands(compass,null);
            visitor.click(dest);
            player.onTeleportationDone();
            ctx.assertTrue(player.getServerWorld()==world && origin.equals(player.getBlockPos()),"Wrong return location");
            ctx.assertTrue(ledger.origin(id)==null && ledger.arrival(id)==null,"Reservation leaked after return");

            // One isolated platform in the same well. Remove it while the explorer is below.
            var second=origin.withY(world.getTopY()-20);
            world.setBlockState(second.down(),Blocks.STONE.getDefaultState());
            visitor.visit(world,second);
            ctx.assertTrue(visitor.use() && player.getServerWorld()==below && dest.equals(ledger.arrival(id))
                    && second.equals(ledger.origin(id)),"Did not reuse landing or refresh origin on a second trip");
            player.onTeleportationDone();
            world.removeBlock(second.down(),false);
            ctx.assertTrue(AnchorBlock.landing(world,second.down())==null,"Invalid blocked-return fixture");
            ctx.assertTrue(!below.getBlockState(dest).onUse(below,player,Hand.MAIN_HAND,hit(dest)).isAccepted()
                    && player.getServerWorld()==below && second.equals(ledger.origin(id))
                    && dest.equals(ledger.arrival(id)),"Unsafe return or lost reservation");
            world.setBlockState(second.east().down(),Blocks.STONE.getDefaultState());
            visitor.click(dest);
            player.onTeleportationDone();
            ctx.assertTrue(player.getServerWorld()==world && second.east().equals(player.getBlockPos()),"Ignored safe fallback");
            ctx.assertTrue(ledger.arrival(id)==null && ledger.origin(id)==null && world.isAir(second.down())
                    && world.getBlockState(bottom).isOf(Blocks.BEDROCK),"Unexpected block or reservation after fallback");
        }
        ctx.complete();
    }
}
