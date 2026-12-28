package dev.deepwell.probe;

import dev.deepwell.Deepwell;
import dev.deepwell.depth.*;
import dev.deepwell.world.Stratum;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.*;
import net.minecraft.block.enums.*;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.*;
import net.minecraft.registry.tag.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public final class DepthTests implements FabricGameTest {
    private static final BlockPos P=new BlockPos(48,201,22);
    private static int drops(BlockState s,ServerWorld world,Item expected) {
        return Block.getDroppedStacks(s,world,P,null,null,new ItemStack(Items.DIAMOND_PICKAXE)).stream()
                .filter(i->i.isOf(expected)).mapToInt(ItemStack::getCount).sum();
    }
    private static void place(ServerWorld w,BlockPos p,BlockState s) { w.setBlockState(p,s,Block.NOTIFY_LISTENERS); }
    @GameTest(templateName=EMPTY_STRUCTURE)
    public void survivalMaterials(TestContext ctx) {
        var w=ctx.getWorld().getServer().getWorld(Deepwell.ABYSS);
        w.getChunk(P);
        for(Stratum s:Stratum.values()) {
            Band b=Band.of(s);
            var door=b.state("door");
            ctx.assertTrue(drops(door.with(DoorBlock.HALF,DoubleBlockHalf.UPPER),w,b.item("door"))==0,"Double door drop "+s);
            ctx.assertTrue(drops(door.with(DoorBlock.HALF,DoubleBlockHalf.LOWER),w,b.item("door"))==1,"Missing door "+s);
            ctx.assertTrue(drops(b.state("tiles_slab").with(SlabBlock.TYPE,SlabType.DOUBLE),w,b.item("tiles_slab"))==2,"Double slab "+s);
            ctx.assertTrue(drops(b.state("ore"),w,b.item("raw"))==1,"Missing mineral "+s);
            ctx.assertTrue(b.state("ladder").isIn(BlockTags.CLIMBABLE)&&b.state("log").isIn(BlockTags.LOGS)
                    &&b.stack("planks",1).isIn(ItemTags.PLANKS)&&b.state("fence").isIn(BlockTags.FENCES),"Tags "+s);
            ctx.assertTrue(new ItemStack(Items.DIAMOND_PICKAXE).isSuitableFor(b.state("ore")),"Ore has no tool");
            ctx.assertTrue(new ItemStack(Items.STONE_PICKAXE).isSuitableFor(b.state("ore"))==(b.index()<2),"Mineral tier "+s);
        }
        ctx.complete();
    }
    @GameTest(templateName=EMPTY_STRUCTURE)
    public void regrowAndHarvest(TestContext ctx) {
        var w=ctx.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var p=P.add(0,0,5);
        try(Explorer e=new Explorer(ctx,"Planter")) {
            e.visit(w,p.east(2));
            place(w,p.down(),Blocks.STONE.getDefaultState());
            for(Stratum s:Stratum.values()) {
                Band b=Band.of(s);
                for(String name:new String[]{"berry","herb","cap"}) {
                    var garden=(Garden)b.block(name);
                    place(w,p,garden.getDefaultState());
                    garden.grow(w,w.random,p,w.getBlockState(p));
                    String gain=name.equals("berry")?"fruit":name.equals("herb")?"leaf":"mushroom";
                    int before=e.count(b.item(gain));
                    e.hands(null,null);e.click(p);
                    ctx.assertTrue(e.count(b.item(gain))==before+(name.equals("berry")?2:1)&&!w.getBlockState(p).get(Garden.RIPE),"Failed harvest "+s+name);
                }
                place(w,p,b.state("sapling"));
                for(int y=1;y<=6;y++)for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)place(w,p.add(x,y,z),Blocks.AIR.getDefaultState());
                var tree=(Nursery)b.block("sapling");
                place(w,p.up(3),Blocks.GOLD_BLOCK.getDefaultState());
                tree.grow(w,w.random,p,w.getBlockState(p));
                ctx.assertTrue(w.getBlockState(p).isOf(tree)&&w.getBlockState(p.up(3)).isOf(Blocks.GOLD_BLOCK),"Tree overwrote building "+s);
                place(w,p.up(3),Blocks.AIR.getDefaultState());
                tree.grow(w,w.random,p,w.getBlockState(p));
                ctx.assertTrue(w.getBlockState(p).isOf(b.block("log"))&&w.getBlockState(p.up(3)).isOf(b.block("log")),"Tree did not grow "+s);
                e.hands(b.item("tea"),null);
                var left=e.player.getMainHandStack().finishUsing(w,e.player);
                ctx.assertTrue(left.isOf(Items.GLASS_BOTTLE),"Missing bottle "+s);
                if(s==Stratum.SEA)ctx.assertTrue(!e.player.hasStatusEffect(StatusEffects.WATER_BREATHING),"Legacy tea still grants air");
            }
        }
        ctx.complete();
    }
}
