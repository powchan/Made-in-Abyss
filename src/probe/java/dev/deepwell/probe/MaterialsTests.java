package dev.deepwell.probe;

import dev.deepwell.Deepwell;
import dev.deepwell.depth.Band;
import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.CavePlant;
import dev.deepwell.ruins.Surveyor;
import dev.deepwell.world.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.*;
import net.minecraft.util.math.BlockPos;

/** Find generated specimens first. A recipe accepting a creative stack says
 * nothing about whether a survival player can bring the input home. */
public final class MaterialsTests implements FabricGameTest {
    @GameTest(templateName=EMPTY_STRUCTURE,batchId="foraging",tickLimit=2800)
    public void gathersBerriesAndMinesSilkOre(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        long seed=Surveyor.seed(w);
        var forest=Transect.frame(seed,new Landform(seed),Stratum.FOREST);
        var bush=forest.point(-3,111,-51);
        var rock=forest.point(145,0,-108);
        Explorer.whenReady(t,w,()->{
            try(var e=new Explorer(t,"Miner")){
                var initial=w.getBlockState(bush);
                t.assertTrue(initial.isOf(Catalog.BUSH)&&initial.get(CavePlant.RIPE)&&initial.canPlaceAt(w,bush),
                        "Generated berry plant missing or unsupported");
                try{
                    e.visit(w,bush.east());e.hands(null,null);e.click(bush);
                    t.assertTrue(e.count(Catalog.BERRY)==2&&!w.getBlockState(bush).get(CavePlant.RIPE),"Shrub did not yield berries");
                }finally{w.setBlockState(bush,initial,Block.NOTIFY_LISTENERS);}
                var chunk=w.getChunk(rock);
                var plain=new ItemStack(Items.DIAMOND_PICKAXE);
                var silk=plain.copy();silk.addEnchantment(Enchantments.SILK_TOUCH,1);
                BlockPos.Mutable hit=new BlockPos.Mutable();
                for(var layer:Stratum.values()){
                    Band band=Band.of(layer);
                    var ore=band.block("ore");
                    boolean found=false;
                    scan:for(int y=layer.bottom()+2;y<layer.top();y++)for(int x=0;x<16;x++)for(int z=0;z<16;z++){
                        hit.set(chunk.getPos().getStartX()+x,y,chunk.getPos().getStartZ()+z);
                        if(!chunk.getBlockState(hit).isOf(ore))continue;
                        var state=w.getBlockState(hit);
                        t.assertTrue(plain.isSuitableFor(state),"Cannot mine ore "+layer);
                        var lump=Block.getDroppedStacks(state,w,hit,null,e.player,plain);
                        var whole=Block.getDroppedStacks(state,w,hit,null,e.player,silk);
                        t.assertTrue(lump.size()==1&&lump.get(0).isOf(band.item("raw"))&&lump.get(0).getCount()==1,
                                "Raw ore "+layer+" "+lump);
                        t.assertTrue(whole.size()==1&&whole.get(0).isOf(ore.asItem())&&whole.get(0).getCount()==1,
                                "Silk ore "+layer+" "+whole);
                        found=true;break scan;
                    }
                    t.assertTrue(found,"No ore generated "+layer+" "+rock);
                }
                Deepwell.LOG.info("[SUPPLIES] 7 ore strata, 14 tool drops, harvested generated berries");
            }
            t.complete();
        },bush,rock);
    }
}
