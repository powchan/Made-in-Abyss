package dev.deepwell.explore;

import dev.deepwell.Deepwell;
import dev.deepwell.item.ExplorerItem;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Tie your own hair into the treated tuft. The interference affects the
 * owner's trail in the field. Neither the ascent tracker nor other players
 * are altered. The vanilla effect clock also survives a normal relog. */
public final class GeburoItem extends ExplorerItem {
    public GeburoItem(){super(new Settings().maxCount(8));}

    private static void snip(ItemStack tool,ServerPlayerEntity player,Hand hand){
        tool.damage(1, player, who -> who.sendToolBreakStatus(hand));
    }
    @Override public TypedActionResult<ItemStack> use(World world,PlayerEntity user,Hand hand) {
        var tuft=user.getStackInHand(hand);
        if(hand!=Hand.MAIN_HAND)return TypedActionResult.pass(tuft);
        if(!(user instanceof ServerPlayerEntity player))return TypedActionResult.success(tuft,true);
        var shears=player.getOffHandStack();
        if(!Deepwell.inside(world)||!shears.isOf(Items.SHEARS)||player.isSpectator()){
            player.sendMessage(Text.translatable("deepwell.geburo.cut"),true);
            return TypedActionResult.fail(tuft);
        }
        if(player.hasStatusEffect(Catalog.MASKED)){
            player.sendMessage(Text.translatable("deepwell.geburo.keep"),true);
            return TypedActionResult.fail(tuft);
        }
        if(!player.addStatusEffect(new StatusEffectInstance(Catalog.MASKED,3600,0,false,false,true)))
            return TypedActionResult.fail(tuft);
        if(!player.isCreative()){
            snip(shears,player,Hand.OFF_HAND);
            tuft.decrement(1);
        }
        world.playSound(null,player.getBlockPos(),SoundEvents.ENTITY_SHEEP_SHEAR,SoundCategory.PLAYERS,.57f,.81f);
        player.sendMessage(Text.translatable("deepwell.geburo.tied"),false);
        return TypedActionResult.consume(tuft);
    }
}
