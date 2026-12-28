package dev.deepwell.depth;

import dev.deepwell.Deepwell;
import dev.deepwell.wild.Habitat;
import net.minecraft.text.Text;
import dev.deepwell.world.Stratum;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class Roost extends Block {
    private final Band band;
    Roost(Band b){super(Settings.copy(Blocks.OAK_PLANKS).strength(1));band=b;}
    @Override public ActionResult onUse(BlockState state,World world,BlockPos p,PlayerEntity player,Hand hand,BlockHitResult hit) {
        ItemStack offering=player.getStackInHand(hand);
        var bait=switch(band.layer){
            case FAULT,CITY -> dev.deepwell.explore.Catalog.FRUIT;
            case SEA -> net.minecraft.item.Items.KELP;
            default -> band.item("fruit");
        };
        if(!offering.isOf(bait)||!player.canModifyBlocks())return ActionResult.PASS;
        if(world instanceof ServerWorld w) {
            if(!Deepwell.inside(w)||Stratum.at(p.getY())!=band.layer) {
                player.sendMessage(Text.translatable("deepwell.wild.nest"),true);
                return ActionResult.CONSUME;
            }
            if(player.getItemCooldownManager().isCoolingDown(this.asItem())) {
                player.sendMessage(Text.translatable("deepwell.wild.rest"),true);
                return ActionResult.CONSUME;
            }
            var visitor=Habitat.lure(w,band,p);
            if(visitor==null) {
                player.sendMessage(Text.translatable("deepwell.wild.crowded"),true);
                return ActionResult.CONSUME;
            }
            player.getItemCooldownManager().set(this.asItem(),440);
            player.sendMessage(Text.translatable("deepwell.wild.lured",visitor.getDisplayName()),true);
            if(!player.isCreative())offering.decrement(1);
            w.playSound(null,p,SoundEvents.BLOCK_BEEHIVE_WORK, SoundCategory.BLOCKS,.7f,1.1f);
        }
        return ActionResult.success(world.isClient);
    }
}
