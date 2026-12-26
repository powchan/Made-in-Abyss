package dev.deepwell.item;

import dev.deepwell.explore.Catalog;
import dev.deepwell.explore.Relic;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** One-way migration for the retired item ID, including stacks in old chests. */
public final class LegacyCompassItem extends ExplorerItem {
    public LegacyCompassItem(Settings settings) { super(settings); }

    @Override public net.minecraft.util.ActionResult useOnBlock(net.minecraft.item.ItemUsageContext context) {
        return dev.deepwell.block.AnchorBlock.compassOnBlock(context);
    }

    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient) return TypedActionResult.success(user.getStackInHand(hand), true);
        var compass = Catalog.relic(Relic.STAR_COMPASS);
        user.setStackInHand(hand, new ItemStack(compass));
        return compass.use(world, user, hand);
    }
}
