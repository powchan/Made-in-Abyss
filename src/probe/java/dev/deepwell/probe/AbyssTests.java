package dev.deepwell.probe;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.block.AnchorBlock;
import dev.deepwell.block.AnchorEntity;
import dev.deepwell.block.RelayBlock;
import dev.deepwell.block.ReturnLedger;
import dev.deepwell.field.Survey;
import dev.deepwell.world.Stratum;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.*;
import net.minecraft.recipe.RecipeType;
import net.minecraft.screen.CraftingScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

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
        world.setBlockState(pos,Content.RELAY.getDefaultState().with(RelayBlock.FACING, Direction.EAST));
        var original = new Survey(world,shaft,12);
        var r = original.read(shaft);
        ctx.assertTrue(r.clear(),"No safe shaft");
        ctx.assertTrue(Math.abs(original.read(spill).imported()-r.natural()) < 1e-6, "Incorrect spill strength");
        world.setBlockState(pos.up(),Blocks.REDSTONE_BLOCK.getDefaultState());
        ctx.assertTrue(world.getBlockState(pos).get(RelayBlock.POWERED), "No redstone response");
        ctx.assertTrue(new Survey(world,shaft,0).read(shaft).exported() == 0, "Disabled relay still works");
        world.removeBlock(pos.up(),false);
        ctx.assertTrue(new Survey(world,shaft,0).read(shaft).clear(),"Power removal did not restart relay");
        world.setBlockState(pos,world.getBlockState(pos).with(RelayBlock.FACING,Direction.SOUTH));
        var rotated = new Survey(world,shaft,12);
        ctx.assertTrue(rotated.read(spill).imported() == 0 && rotated.read(shaft.south(12)).imported() > 0,
                "Rotation left stale state");
        world.breakBlock(pos,true);
        ctx.assertTrue(new Survey(world,shaft,0).read(shaft).exported() == 0, "Ghost field after removal");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void allCraftingRecipes(TestContext ctx) {
        var world = ctx.getWorld();
        for (String path : List.of("bedrock_drill","field_meter","relay","deep_relay","star_chime")) {
            ctx.assertTrue(world.getRecipeManager().get(Deepwell.id(path)).isPresent(), "Missing recipe: "+path);
        }
        var player = ctx.createMockSurvivalPlayer();
        var grid = new CraftingInventory(new CraftingScreenHandler(0, player.getInventory()),3,3);
        grid.setStack(1,new ItemStack(Items.COPPER_INGOT));
        grid.setStack(2,new ItemStack(Items.IRON_INGOT));
        grid.setStack(4,new ItemStack(Items.REDSTONE));
        grid.setStack(5,new ItemStack(Items.COPPER_INGOT));
        ctx.assertTrue(world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING, grid, world).isEmpty(), "Diamond bypass");
        grid.setStack(6,new ItemStack(Items.DIAMOND));
        var entry = world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING,grid,world).orElseThrow();
        ctx.assertTrue(entry.value().craft(grid,world.getRegistryManager()).isOf(Content.DRILL),"Wrong diamond output");
        craft(ctx,grid,Content.METER,1, null,Items.GLASS,null, Items.COPPER_INGOT,Items.COMPASS,Items.COPPER_INGOT,
                null,Items.REDSTONE,null);
        craft(ctx,grid,Content.RELAY.asItem(),3,null,Content.ECHO,null, Items.COPPER_INGOT,Items.REDSTONE,Items.COPPER_INGOT,
                null,Content.ECHO,null);
        craft(ctx,grid,Content.DEEP_RELAY.asItem(),1,Items.GOLD_INGOT,null,Content.PRISM,null,null,null,null,null,Content.RELAY.asItem());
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
        ctx.assertTrue(Math.abs(left.natural()-right.strength())<1e-6,"Received field incorrectly re-exported");
        ctx.assertTrue(Math.abs(right.natural()-left.strength())<1e-6,"Feedback loop");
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
            if (block instanceof RelayBlock) ctx.assertTrue(loot.get(0).isOf(block.asItem()), "Relay cannot be reclaimed");
            else ctx.assertTrue(pick.isSuitableFor(block.getDefaultState()), "Wrong mining tags for " + block);
        }
        ctx.assertTrue(Block.getDroppedStacks(Content.GATE.getDefaultState(),world,pos,null,null,pick).isEmpty(), "Gate dropped loot");
        ctx.complete();
    }

    private static BlockHitResult hit(BlockPos pos) {
        return new BlockHitResult(Vec3d.ofCenter(pos), Direction.UP, pos, false);
    }

    private static void use(TestContext ctx, ServerPlayerEntity player, BlockPos pos) {
        ServerWorld world = player.getServerWorld();
        ctx.assertTrue(world.getBlockState(pos).onUse(world,player,Hand.MAIN_HAND,hit(pos)).isAccepted(),"Gate use failed");
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 600)
    public void bedrockRoundTrip(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        ServerPlayerEntity player = ctx.createMockCreativeServerPlayerInWorld();
        BlockPos pos = ctx.getAbsolutePos(new BlockPos(3,1,3));
        world.setBlockState(pos,Blocks.BEDROCK.getDefaultState());
        world.setBlockState(pos.up(),Blocks.AIR.getDefaultState());
        world.setBlockState(pos.up(2),Blocks.AIR.getDefaultState());
        player.setStackInHand(Hand.MAIN_HAND,new ItemStack(Content.DRILL));
        var context = new ItemUsageContext(player, Hand.MAIN_HAND, hit(pos));
        ctx.assertTrue(Content.DRILL.useOnBlock(context).isAccepted(), "Drill rejected overworld bedrock");
        ctx.assertTrue(world.getBlockState(pos).isOf(Content.GATE), "No entrance");
        ctx.assertTrue(world.getEntitiesByClass(ItemEntity.class,new Box(pos).expand(3),e->e.getStack().isOf(Items.BEDROCK)).isEmpty(),
                "Drill dropped bedrock");
        player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
        use(ctx,player,pos);
        ServerWorld below = abyss(ctx);
        ctx.assertTrue(player.getWorld() == below,"Did not enter abyss");
        BlockPos dest = ((AnchorEntity)world.getBlockEntity(pos)).partner();
        ctx.assertTrue(Stratum.at(dest.getY()) == Stratum.RIM,"Did not arrive in first layer");
        ctx.assertTrue(dest.equals(ReturnLedger.get(below).arrival(player.getUuid())),"Missing return coordinates");
        var persisted = BlockEntity.createFromNbt(dest,below.getBlockState(dest),below.getBlockEntity(dest).createNbtWithId());
        ctx.assertTrue(persisted instanceof AnchorEntity saved && pos.equals(saved.partner()),"NBT lost link");
        ctx.assertTrue(below.isAir(player.getBlockPos()) && below.isAir(player.getBlockPos().up()),"Suffocating landing");
        ctx.assertTrue(!Content.DRILL.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND,
                hit(new BlockPos(dest.getX(),-384,dest.getZ())))).isAccepted(),"Drilled abyss floor");
        player.setStackInHand(Hand.MAIN_HAND,new ItemStack(Content.CHIME));
        ctx.assertTrue(Content.CHIME.use(below,player,Hand.MAIN_HAND).getResult().isAccepted(),"Chime failed");
        ctx.assertTrue(player.hasStatusEffect(StatusEffects.SLOW_FALLING) && player.hasStatusEffect(StatusEffects.NIGHT_VISION)
                && player.getItemCooldownManager().isCoolingDown(Content.CHIME),"Chime effects or cooldown missing");
        player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
        use(ctx,player,dest);
        ctx.assertTrue(player.getWorld().getRegistryKey() == World.OVERWORLD && pos.up().equals(player.getBlockPos()),"Wrong return location");
        ctx.assertTrue(!ReturnLedger.get(below).inUse(dest),"Reservation leaked after return");
        BlockPos second=pos.withY(world.getBottomY());
        ctx.assertTrue(second.getY()+2<pos.getY(),"Test gates too close");
        world.setBlockState(second,Blocks.BEDROCK.getDefaultState());
        world.setBlockState(second.up(),Blocks.AIR.getDefaultState());
        world.setBlockState(second.up(2),Blocks.AIR.getDefaultState());
        player.setStackInHand(Hand.MAIN_HAND,new ItemStack(Content.DRILL));
        ctx.assertTrue(Content.DRILL.useOnBlock(new ItemUsageContext(player,Hand.MAIN_HAND,hit(second))).isAccepted(),"Bottom bedrock failed");
        player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
        use(ctx,player,second);
        var dest2=((AnchorEntity)world.getBlockEntity(second)).partner();
        ctx.assertTrue(!dest.equals(dest2),"Same-column entrances collided");
        use(ctx,player,dest2);
        ctx.assertTrue(second.up().equals(player.getBlockPos()),"Returned to wrong Y");
        var away=UUID.randomUUID();
        ReturnLedger.get(below).remember(away,dest);
        ctx.assertTrue(!AnchorBlock.seal(world,pos,player).isAccepted(),"Stranded an offline explorer");
        ctx.assertTrue(AnchorBlock.seal(world,second,player).isAccepted(),"A different door was improperly reserved");
        ctx.assertTrue(below.isAir(dest2) && below.getBlockState(dest).isOf(Content.GATE),"Wrong gate removed");
        ReturnLedger.get(below).forget(away);
        ctx.assertTrue(AnchorBlock.seal(world,pos,player).isAccepted(), "Owner could not seal");
        ctx.assertTrue(world.getBlockState(pos).isOf(Blocks.BEDROCK) && below.isAir(dest), "Seal left orphan blocks");
        ctx.complete();
    }
}
