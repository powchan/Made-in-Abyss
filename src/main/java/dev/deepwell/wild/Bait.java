package dev.deepwell.wild;

import dev.deepwell.Deepwell;
import dev.deepwell.explore.Catalog;
import dev.deepwell.item.ExplorerItem;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.*;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.world.World;

/** First click passes through to the vanilla rod in the other hand.
 * On retrieval only an actual wild fish at this angler's float is eligible.
 * No loot-table reroll, no mixin and no interception of an ordinary cast. */
public final class Bait extends ExplorerItem {
    public Bait(){super(new Settings());}
    private static void wear(ItemStack tool,ServerPlayerEntity player,Hand hand){
        tool.damage(1, player, who -> who.sendToolBreakStatus(hand));
    }
    @Override public TypedActionResult<ItemStack> use(World world,PlayerEntity user,Hand hand){
        var stack=user.getStackInHand(hand);
        if(hand!=Hand.MAIN_HAND||!Deepwell.inside(world)||!user.getOffHandStack().isOf(Items.FISHING_ROD))
            return TypedActionResult.pass(stack);
        var line=user.fishHook;
        if(line==null||line.isRemoved()||line.getHookedEntity()!=null)return TypedActionResult.pass(stack);
        if(!(user instanceof ServerPlayerEntity p))return TypedActionResult.success(stack,true);
        var w=p.getServerWorld();
        if(p.isSpectator()||!p.canModifyBlocks()||line.getOwner()!=p||line.getWorld()!=w)
            return TypedActionResult.fail(stack);
        Resident catchable=null;
        if(Angling.baited(p,line)&&Angling.clear(w,p,p.getEyePos(),line.getPos())){
            for(var fish:w.getEntitiesByClass(Resident.class,line.getBoundingBox().expand(2),
                    e->e.angling!=null&&e.angling.atHook(line))){
                catchable=fish;break;
            }
        }
        line.discard();
        w.playSound(null,p.getBlockPos(),SoundEvents.ENTITY_FISHING_BOBBER_RETRIEVE,SoundCategory.PLAYERS,.83f,.91f);
        if(catchable!=null){
            var food=catchable.kind().siteIndex()==Ecology.HAMA?Catalog.HAMA:Catalog.TROUT;
            catchable.discard();
            if(!p.isCreative()){
                wear(p.getOffHandStack(),p,Hand.OFF_HAND);
                stack.decrement(1);
            }
            p.incrementStat(Stats.FISH_CAUGHT);
            p.sendMessage(Text.translatable("deepwell.fish.landed",food.getName()),true);
            if(stack.isEmpty()){
                // The interaction manager writes the returned stack back to
                // this slot. Do not let it erase the last bait's catch.
                p.setStackInHand(hand,new ItemStack(food));
                return TypedActionResult.consume(p.getStackInHand(hand));
            }
            p.getInventory().offerOrDrop(new ItemStack(food));
        }else p.sendMessage(Text.translatable("deepwell.fish.missed"),true);
        return TypedActionResult.consume(stack);
    }
}
