package dev.deepwell.probe;

import dev.deepwell.Content;
import dev.deepwell.Deepwell;
import dev.deepwell.explore.*;
import dev.deepwell.fauna.Fauna;
import dev.deepwell.world.*;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.recipe.RecipeType;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.screen.CraftingScreenHandler;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.Difficulty;

public final class ExpansionTests implements FabricGameTest {
    private static ServerWorld abyss(TestContext ctx) { return ctx.getWorld().getServer().getWorld(Deepwell.ABYSS); }
    private static void craft(TestContext ctx,CraftingInventory grid,Item output,int count,Item... input) {
        for (int i=0;i<9;i++) grid.setStack(i,i>=input.length || input[i]==null? ItemStack.EMPTY:new ItemStack(input[i]));
        var w=ctx.getWorld();
        var match=w.getRecipeManager().getFirstMatch(RecipeType.CRAFTING,grid,w);
        ctx.assertTrue(match.isPresent(),"Missing craft "+output);
        var result=match.get().value().craft(grid,w.getRegistryManager());
        ctx.assertTrue(result.isOf(output)&&result.getCount()==count,"Unexpected craft "+result);
    }

    @GameTest(templateName=EMPTY_STRUCTURE)
    public void survivalCrafts(TestContext ctx) {
        var grid=new CraftingInventory(new CraftingScreenHandler(0,ctx.createMockSurvivalPlayer().getInventory()),3,3);
        var ws=Catalog.WHISTLES;
        craft(ctx,grid,ws.get(0),1,null,Items.STRING,null,null,Items.COPPER_INGOT,Items.REDSTONE,null,Items.COPPER_INGOT,null);
        craft(ctx,grid,ws.get(1),1,Content.ECHO,ws.get(0),Catalog.FLUFF);
        craft(ctx,grid,ws.get(2),1,Catalog.SILK,Items.AMETHYST_SHARD,ws.get(1));
        craft(ctx,grid,ws.get(3),1,Content.PRISM,ws.get(2),Catalog.SALT);
        craft(ctx,grid,Catalog.BOAT,2,Items.PAPER,Items.PAPER,Items.PAPER,Items.STRING,Catalog.FLUFF,Items.STRING,null,Items.CHEST,null);
        craft(ctx,grid,Catalog.BOX.asItem(),1,null,Items.PAPER,null,Items.COPPER_INGOT,Items.CHEST,Items.COPPER_INGOT);
        craft(ctx,grid,Catalog.POT.asItem(),1,Items.IRON_INGOT,null,Items.IRON_INGOT,null,Items.COPPER_INGOT);
        craft(ctx,grid,Catalog.BENCH.asItem(),1,Items.COPPER_INGOT,Items.GLASS,Items.COPPER_INGOT,
                Items.OAK_PLANKS,Items.CRAFTING_TABLE,Catalog.PLANKS.asItem());
        craft(ctx,grid,Catalog.ROPE.asItem(),8,Items.STRING,null,null,Items.STRING,null,null,Items.STRING);
        craft(ctx,grid,Catalog.ROPE.asItem(),12,Catalog.SILK);
        craft(ctx,grid,Catalog.STAND.asItem(),1,null,Content.ECHO,null,Items.COPPER_INGOT,Catalog.PRAYER.asItem(),Items.COPPER_INGOT,
                Catalog.PRAYER.asItem(),Catalog.PRAYER.asItem(),Catalog.PRAYER.asItem());
        craft(ctx,grid,Catalog.SCALE.asItem(),1,Items.GOLD_INGOT,Catalog.PEARL,Items.GOLD_INGOT,null,Items.GOLD_INGOT,null,
                Catalog.TILE.asItem(),Catalog.TILE.asItem(),Catalog.TILE.asItem());
        ctx.assertTrue(ctx.getWorld().getRecipeManager().get(Deepwell.id("calling_bell")).isEmpty(),"Retired bell recipe");
        ctx.assertTrue(ctx.getWorld().getRecipeManager().get(Deepwell.id("white_whistle")).isEmpty(),"Unbound white whistle craft");
        ctx.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=800)
    public void sevenActualSitesAndWhistle(TestContext ctx) {
        var world=abyss(ctx);
        long seed=AbyssGenerator.seed(world.getChunkManager().getNoiseConfig());
        var land=new Landform(seed);
        for (var layer : Stratum.values()) {
            Prospect plan=null;
            for (int ring=0;ring<12 && plan==null;ring++)
                for (int dx=-ring;dx<=ring && plan==null;dx++)
                    for (int dz=-ring;dz<=ring && plan==null;dz++)
                        if (Math.max(Math.abs(dx),Math.abs(dz))==ring) plan=Prospect.plan(seed,land,dx,dz,layer);
            ctx.assertTrue(plan!=null,"No plan in "+layer);
            var left=new BlockPos(plan.bedX(false),plan.y(),plan.bedZ(false));
            var right=new BlockPos(plan.bedX(true),plan.y(),plan.bedZ(true));
            world.getChunk(left);
            for (BlockPos bed:List.of(left,right)) {
                var s=world.getBlockState(bed);
                ctx.assertTrue(s.isOf(Catalog.bed(layer)) && s.get(DigBlock.MOON)==bed.equals(right),"Missing natural bed in "+layer);
                ctx.assertTrue(world.getBlockState(bed.up()).isAir(),"Blocked brush surface in "+layer);
            }
            ctx.assertTrue(left.equals(WhistleItem.nearest(world,left.up(),48)),"Missing echo in "+layer);
            world.setBlockState(left,Blocks.STONE.getDefaultState());
            ctx.assertTrue(right.equals(WhistleItem.nearest(world,left.up(),7)),"False echo after excavation in "+layer);
            world.setBlockState(right,Blocks.STONE.getDefaultState());
            ctx.assertTrue(WhistleItem.nearest(world,left.up(),4)==null,"Found excavated bed in "+layer);
            Prospect remote=null;
            for(int a=30;a<32;a++)for(int b=30;b<32;b++){
                var pair=Prospect.columns(seed,a,b,layer,2);
                if(pair!=null)remote=pair;
            }
            var legacy=new BlockPos(remote.bedX(false),layer.bottom()+39,remote.bedZ(false));
            world.getChunk(legacy);
            var oldState=world.getBlockState(legacy);
            world.setBlockState(legacy,Catalog.bed(layer).getDefaultState());
            ctx.assertTrue(legacy.equals(WhistleItem.nearest(world,legacy.up(),3)),"No legacy echo "+layer);
            world.setBlockState(legacy,oldState);
            ctx.assertTrue(WhistleItem.nearest(world,legacy.up(),3)==null,"Stale legacy echo "+layer);
            System.out.println("NATURAL "+layer+" "+left.toShortString());
        }
        ctx.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=500)
    public void brushIdentifyInvertAndBind(TestContext ctx) {
        ServerWorld w=abyss(ctx);
        BlockPos pos=new BlockPos(-12,230,11);
        w.setBlockState(pos,Catalog.bed(Stratum.RIM).getDefaultState());
        w.setBlockState(pos.east(),Catalog.BENCH.getDefaultState());
        try(Explorer e=new Explorer(ctx,"Archaeologist");Explorer friend=new Explorer(ctx,"Colleague")) {
            e.visit(w,pos.up());
            e.hands(Items.BRUSH,null);
            var p=e.player;
            var inv=p.getInventory();
            e.click(pos);e.click(pos);
            ctx.assertTrue(w.getBlockState(pos).get(DigBlock.DUST)==1 && e.count(Catalog.SEALED)==0,"Brush cooldown bypass");
            for(int k=0;k<2;k++) {
                p.getItemCooldownManager().remove(Items.BRUSH);
                e.click(pos);
            }
            ctx.assertTrue(w.getBlockState(pos).isOf(Blocks.GRAVEL) && e.count(Catalog.SEALED)==1 && e.count(Catalog.SHARD)==2
                    && p.getMainHandStack().getDamage()==1,"Incorrect brush rewards");
            int slot=inv.getSlotWithStack(FindItem.seal(Stratum.RIM,false));
            ctx.assertTrue(slot>=0,"Origin not saved");
            p.setStackInHand(Hand.MAIN_HAND,inv.removeStack(slot));
            p.setStackInHand(Hand.OFF_HAND,new ItemStack(Content.ECHO));
            e.click(pos.east());
            ctx.assertTrue(e.count(Catalog.relic(Relic.EMBER_LENS))==1 && e.count(Catalog.SEALED)==0 && e.count(Content.ECHO)==0,
                    "Inversion output or consumption");
            for (var layer:Stratum.values()) for (int n=0;n<2;n++) {
                p.setStackInHand(Hand.MAIN_HAND,FindItem.seal(layer,n==1));
                e.click(pos.east());
                ctx.assertTrue(e.count(Catalog.relic(Relic.find(layer,n==1)))>=1,"Missing appraisal "+layer);
            }
            var book=Folio.get(w);
            ctx.assertTrue(Integer.bitCount(book.known(p.getUuid()))==14 && book.known(friend.player.getUuid())==0,"Records leaked");
            e.hands(Catalog.relic(Relic.LIFE_STONE),Catalog.WHISTLES.get(3));
            e.click(pos.east());
            var white=p.getMainHandStack();
            ctx.assertTrue(WhistleItem.recognizes(white,p) && !WhistleItem.recognizes(white,friend.player),"White whistle identity");
            ctx.assertTrue(p.getOffHandStack().isEmpty(),"Black whistle duplication");
            e.hands(Catalog.HEART,Content.STAR);
            e.click(pos.east());
            ctx.assertTrue(e.count(Catalog.HEART)==1 && e.count(Content.STAR)==1
                    && e.count(Catalog.relic(Relic.ABYSS_CROWN))==0 && book.known(p.getUuid())==16383,
                    "Old heart was spent or a retired crown was discovered");
        }
        ctx.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=500)
    public void storeTradeAndDropOnce(TestContext ctx) {
        var w=abyss(ctx);
        var pos=new BlockPos(11,-234,11);
        Explorer.whenReady(ctx,w,()->trade(ctx,w,pos),pos);
    }
    private void trade(TestContext ctx,ServerWorld w,BlockPos pos) {
        w.setBlockState(pos,Catalog.STAND.getDefaultState());
        w.setBlockState(pos.east(),Catalog.SCALE.getDefaultState());
        try (var e=new Explorer(ctx,"Trader")) {
            e.visit(w,pos.up());
            var stand=(StandEntity)w.getBlockEntity(pos);
            var held=Catalog.relic(Relic.FROST_EYE);
            e.hands(held,null);
            e.click(pos);
            ctx.assertTrue(e.count(held)==0 && stand.display().isOf(held) && w.getBlockState(pos).getComparatorOutput(w,pos)==12,"Display output");
            var copy=BlockEntity.createFromNbt(pos,w.getBlockState(pos),stand.createNbtWithId());
            ctx.assertTrue(copy instanceof StandEntity saved && saved.display().isOf(held),"Display reload");
            e.click(pos);
            ctx.assertTrue(e.count(held)==1 && stand.display().isEmpty(),"Display retrieval");
            e.click(pos.east());
            ctx.assertTrue(e.count(held)==0 && e.count(Catalog.PEARL)==4,"Wrong value for grade one");
            e.player.setStackInHand(Hand.OFF_HAND,new ItemStack(Items.BONE));
            e.click(pos.east());
            ctx.assertTrue(e.count(Catalog.PEARL)==2 && e.count(Catalog.SHELL)==1 && e.count(Items.BONE)==1,"Shop transaction");
            e.hands(held,null);
            e.click(pos);
            w.breakBlock(pos,true);
            int count=w.getEntitiesByClass(ItemEntity.class,new Box(pos).expand(3),it->it.getStack().isOf(held)).stream().mapToInt(i->i.getStack().getCount()).sum();
            ctx.assertTrue(count==1,"Display break expected one item, got "+count);
        }
        ctx.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=500)
    public void courierAndLedgerIsolation(TestContext ctx) {
        var w=abyss(ctx);
        var p=new BlockPos(10,-53,18);
        var upper=ctx.getWorld();
        var box=ctx.getAbsolutePos(new BlockPos(2,1,2));
        upper.setBlockState(box,Catalog.BOX.getDefaultState());
        for(int i=0;i<=6;i++)w.setBlockState(p.up(i),Blocks.AIR.getDefaultState());
        try(var a=new Explorer(ctx,"Sender"); var b=new Explorer(ctx,"Recipient")) {
            a.visit(w,p); b.visit(w,p.east());
            a.hands(Catalog.BOAT,Items.SHULKER_BOX);
            var boat=a.player.getMainHandStack();
            var book=Folio.get(w);
            var from=a.player.getUuid(); var to=b.player.getUuid();
            ctx.assertTrue(!a.use() && a.count(Catalog.BOAT)==1 && book.pending(from)==0,"Nested shipment");
            Catalog.BOAT.useOnEntity(boat,a.player,b.player,Hand.MAIN_HAND);
            ctx.assertTrue(!boat.hasNbt(),"Missing recipient consent");
            b.player.setSneaking(true);
            Catalog.BOAT.useOnEntity(boat,a.player,b.player,Hand.MAIN_HAND);
            b.player.setSneaking(false);
            ctx.assertTrue(boat.getNbt().getUuid("To").equals(to),"Recipient binding");
            a.player.setStackInHand(Hand.OFF_HAND,new ItemStack(Items.DIAMOND,23));
            w.setBlockState(p.up(4),Blocks.STONE.getDefaultState());
            ctx.assertTrue(!a.use() && a.count(Items.DIAMOND)==23,"Launched through roof");
            w.removeBlock(p.up(4),false);
            ctx.assertTrue(a.use() && a.count(Items.DIAMOND)==7 && a.count(Catalog.BOAT)==0,"Quantity or sender debit");
            ctx.assertTrue(book.pending(to)==1 && book.pending(from)==0,"Mail leaked");
            b.visit(upper,box.up());
            b.click(box);
            ctx.assertTrue(b.count(Items.DIAMOND)==0,"Mail arrived early");
            long now=upper.getTime();
            ctx.assertTrue(book.waitTime(to,now)==800,"Layer IV flight time");
            book.visit(to,Stratum.SEA);
            book.identify(to,Relic.FROST_EYE);
            var restored=Folio.read(book.writeNbt(new NbtCompound()));
            ctx.assertTrue(restored.known(to)==Relic.FROST_EYE.bit && (restored.visited(to)&16)!=0,"Collection NBT");
            ctx.assertTrue(restored.collect(to,now+799).isEmpty() && restored.collect(from,now+800).isEmpty(),"Delivery isolation");
            var delivery=restored.collect(to,now+800);
            ctx.assertTrue(delivery.isOf(Items.DIAMOND)&&delivery.getCount()==16 && restored.collect(to,now+801).isEmpty(),"Mail collect once");
            for(int i=0;i<8;i++) ctx.assertTrue(restored.post(to,new ItemStack(Items.STICK),now+i),"Capacity");
            ctx.assertTrue(!restored.post(to,new ItemStack(Items.STICK),now),"Overflow accepted");
            ctx.assertTrue(book.post(to,new ItemStack(Items.EMERALD),now),"Ready mail was not queued");
            b.click(box);
            b.hands(null,null);
            b.click(box);
            ctx.assertTrue(book.pending(to)==1 && b.count(Items.DIAMOND)==0,"Claimed wrong mail");
        }
        ctx.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=300)
    public void kitchenRopeAndFarming(TestContext ctx) {
        var w=ctx.getWorld();
        var pos=ctx.getAbsolutePos(new BlockPos(3,2,3));
        var rope=pos.east(2).up(2);
        w.setBlockState(rope.up(),Blocks.STONE.getDefaultState());
        w.setBlockState(rope,Catalog.ROPE.getDefaultState());
        w.setBlockState(pos.down(),Blocks.CAMPFIRE.getDefaultState());
        w.setBlockState(pos,Catalog.POT.getDefaultState());
        var plant=pos.west();
        w.setBlockState(plant.down(),Blocks.STONE.getDefaultState());
        w.setBlockState(plant,Catalog.BUSH.getDefaultState().with(CavePlant.RIPE,true));
        try (var e=new Explorer(ctx,"Cook")) {
            e.hands(Catalog.ROPE.asItem(),null);
            e.click(rope);
            ctx.assertTrue(w.getBlockState(rope.down()).isIn(BlockTags.CLIMBABLE) && e.count(Catalog.ROPE.asItem())==0,"Rope did not extend");
            w.removeBlock(rope.up(),false);
            e.click(plant);
            ctx.assertTrue(e.count(Catalog.BERRY)==2 && !w.getBlockState(plant).get(CavePlant.RIPE),"Plant farming");
            e.hands(Catalog.FLOWER.asItem(),Catalog.DEW);
            e.click(pos);
            ctx.assertTrue(w.getBlockState(pos).get(PotBlock.MEAL)==1 && e.count(Catalog.DEW)==0 && e.count(Catalog.FLOWER.asItem())==0,"Kitchen did not start");
            e.hands(Items.BOWL,null);
            e.click(pos);
            ctx.assertTrue(e.count(Items.BOWL)==1 && e.count(Catalog.HERB_SOUP)==0,"Early harvest");
        }
        ctx.waitAndRun(165,()->{
            ctx.assertTrue(w.isAir(rope) && w.isAir(rope.down()),"Rope did not collapse");
            ctx.assertTrue(w.getBlockState(pos).get(PotBlock.MEAL)==4 && w.getBlockState(pos).getComparatorOutput(w,pos)==15,"Kitchen did not finish");
            try(var e=new Explorer(ctx,"ServerChef")) {
                e.hands(Items.BOWL,null);
                e.click(pos);
                ctx.assertTrue(e.count(Catalog.HERB_SOUP)==1 && e.count(Items.BOWL)==0 && w.getBlockState(pos).get(PotBlock.MEAL)==0,"Stew serving");
            }
            ctx.complete();
        });
    }
}
