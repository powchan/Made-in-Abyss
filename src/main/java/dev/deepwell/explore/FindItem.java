package dev.deepwell.explore;

import dev.deepwell.item.ExplorerItem;
import dev.deepwell.world.Stratum;
import java.util.List;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Rarity;
import net.minecraft.world.World;

public final class FindItem extends ExplorerItem {
    public FindItem() { super(new Settings().maxCount(16).rarity(Rarity.UNCOMMON)); }

    public static ItemStack seal(Stratum layer, boolean second) {
        ItemStack stack = new ItemStack(Catalog.SEALED);
        stack.getOrCreateNbt().putInt("Stratum", layer.ordinal());
        stack.getOrCreateNbt().putBoolean("Reverse", second);
        return stack;
    }

    public static Stratum layer(ItemStack stack) {
        int n = stack.hasNbt() ? stack.getNbt().getInt("Stratum") : 0;
        return Stratum.values()[Math.max(0, Math.min(6, n))];
    }

    public static boolean reverse(ItemStack stack) {
        return stack.hasNbt() && stack.getNbt().getBoolean("Reverse");
    }

    @Override public void appendTooltip(ItemStack stack, World world, List<Text> lines, TooltipContext context) {
        lines.add(Text.translatable(layer(stack).key()).styled(style -> style.withColor(layer(stack).color)));
        lines.add(Text.translatable("deepwell.find." + (reverse(stack) ? "moon" : "sun")).formatted(Formatting.GOLD));
        super.appendTooltip(stack, world, lines, context);
    }
}
