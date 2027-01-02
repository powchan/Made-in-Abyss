package dev.deepwell.item;

import java.util.List;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

public class ExplorerItem extends Item {
    public ExplorerItem(Settings settings) { super(settings); }

    @Override public void appendTooltip(ItemStack stack, World world, List<Text> lines, TooltipContext context) {
        lines.add(Text.translatable(getTranslationKey() + ".tip").formatted(Formatting.GRAY));
        dev.deepwell.explore.ItemTrail.tooltip(stack,lines);
    }
}
