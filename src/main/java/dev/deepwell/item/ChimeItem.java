package dev.deepwell.item;

import dev.deepwell.Deepwell;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** A floor-seven reward. It aids exploration, but never bypasses the field. */
public final class ChimeItem extends ExplorerItem {
    public ChimeItem(Settings settings) { super(settings); }

    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (!Deepwell.inside(world)) {
            if (!world.isClient) player.sendMessage(Text.translatable("deepwell.outside"), true);
            return TypedActionResult.fail(stack);
        }
        if (!world.isClient) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 320, 0, false, false));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 1200, 0, false, false));
            player.getItemCooldownManager().set(this, 600);
            world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_BELL_RESONATE, SoundCategory.PLAYERS, 0.6f, 1.4f);
        }
        return TypedActionResult.success(stack, world.isClient);
    }
}
