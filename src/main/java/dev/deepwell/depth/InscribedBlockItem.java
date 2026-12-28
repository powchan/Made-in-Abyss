package dev.deepwell.depth;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

public final class InscribedBlockItem extends BlockItem {
    public InscribedBlockItem(Block block) { super(block,new Settings()); }
    @Override public void appendTooltip(ItemStack stack,World world,List<Text> lines,TooltipContext context) {
        lines.add(Text.translatable(getTranslationKey()+".tip").formatted(Formatting.GRAY));
    }
}
