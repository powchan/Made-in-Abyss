package dev.deepwell.probe;

import dev.deepwell.Deepwell;
import dev.deepwell.Content;
import dev.deepwell.explore.*;
import dev.deepwell.world.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.test.*;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.Blocks;

/** No assumptions about the choice of seed or which side is nearest the path. */
public final class AssayTests implements FabricGameTest {
    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=600)
    public void unchangedSeamsAndSafePayment(TestContext t){
        for(var layer:Stratum.values()){
            var old=Catalog.bed(layer).getDefaultState();
            t.assertTrue(old.get(DigBlock.DEPOSIT)==0,"Old chunk default");
            for(boolean side:new boolean[]{false,true}){
                var first=FindItem.seal(layer,side);
                t.assertTrue(!first.getNbt().contains("Deposit")&&FindItem.result(first,false)==Relic.find(layer,side),"Old inventory");
                EnumSet<Relic> choices=EnumSet.noneOf(Relic.class);
                for(int i=0;i<4;i++){
                    var stack=FindItem.seal(layer,side,i);
                    var r=FindItem.result(stack,false);
                    var inv=FindItem.result(stack,true);
                    t.assertTrue(r!=inv&&r.current()&&inv.current(),"Degenerate or retired relic");
                    if(layer==Stratum.SEA&&side)t.assertTrue(r==Relic.LIFE_STONE,"Missing personal stone");
                    else t.assertTrue(r.offering()==(layer.ordinal()>=3),"Unsafe payment path");
                    t.assertTrue(r==FindItem.result(FindItem.seal(layer,!side,i),true),"Both sides disagree");
                    choices.add(r);
                }
                if(layer!=Stratum.SEA||!side)t.assertTrue(choices.size()>1,"Depth and side revealed every find");
            }
        }
        t.complete();
    }
    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=600)
    public void digPassTestAndInvert(TestContext t){
        var w=t.getWorld().getServer().getWorld(Deepwell.ABYSS);
        var at=new BlockPos(-25,210,14);
        w.getChunk(at);var site=Catalog.bed(Stratum.GOBLETS).getDefaultState().with(DigBlock.DEPOSIT,2);
        var saved=w.getBlockState(at);
        w.setBlockState(at,site);
        try(var a=new Explorer(t,"Roots"); var b=new Explorer(t,"TestBench")){
            a.visit(w,at.up()); b.visit(w,at.up().east());
            a.hands(Items.BRUSH,null);
            for(int i=0;i<3;i++){
                a.player.getItemCooldownManager().remove(Items.BRUSH);
                a.click(at);
                if(i<2)t.assertTrue(w.getBlockState(at).get(DigBlock.DEPOSIT)==2,"Lost deposit on brush");
            }
            var pack=a.player.getInventory();
            var find=ItemStack.EMPTY;
            for(int n=0;n<pack.size();n++)if(pack.getStack(n).isOf(Catalog.SEALED))find=pack.removeStack(n);
            t.assertTrue(w.getBlockState(at).isOf(Blocks.GRAVEL)&&FindItem.deposit(find)==2&&
                ItemTrail.seal(find)!=null&&FindItem.result(find,false)==Relic.WATER_CUP,"Wrong unsealed find");
            a.player.setStackInHand(Hand.MAIN_HAND,find);
            a.player.setStackInHand(Hand.OFF_HAND,new ItemStack(Items.WATER_BUCKET));
            t.assertTrue(a.use()&&FindItem.tests(a.player.getMainHandStack())==1,"Missing water test");
            var nb=a.player.getMainHandStack().writeNbt(new NbtCompound());
            a.player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
            b.player.setStackInHand(Hand.MAIN_HAND,ItemStack.fromNbt(nb));
            for(Item tool:new Item[]{Items.WATER_BUCKET,Items.TORCH,Catalog.WHISTLES.get(0)}){
                b.player.getItemCooldownManager().remove(Catalog.SEALED);
                b.player.setStackInHand(Hand.OFF_HAND,new ItemStack(tool));
                t.assertTrue(b.use()&&b.player.getOffHandStack().isOf(tool),"Test consumed a reagent");
                t.assertTrue(FindItem.tests(b.player.getMainHandStack())==(tool==Items.WATER_BUCKET?1:tool==Items.TORCH?3:7),"Repeated result counted twice");
            }
            var worn=b.player.getMainHandStack();
            t.assertTrue(FindItem.result(worn,true)==Relic.GHOST_SEEK&&FindItem.result(worn,false)==Relic.WATER_CUP&&
                ItemTrail.seal(worn)!=null&&worn.getCount()==1,"Item changed during observation");
            t.assertTrue(Folio.get(w).known(b.player.getUuid())==0,"Testing should not unlock the journal");
            b.player.setStackInHand(Hand.OFF_HAND,new ItemStack(Content.ECHO));
            t.assertTrue(StationBlock.appraise(b.player)&&b.count(Catalog.SEALED)==0&&b.count(Content.ECHO)==0&&
                    b.count(Catalog.relic(Relic.GHOST_SEEK))==1,"Inversion disagrees with the test");
        }finally{w.setBlockState(at,saved);}
        t.complete();
    }
}
