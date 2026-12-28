package dev.deepwell.depth;

import dev.deepwell.item.ExplorerItem;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;

final class Tisane extends ExplorerItem {
    private final Band band;
    Tisane(Band b) {
        super(new Settings().maxCount(16).food(new FoodComponent.Builder().hunger(2).saturationModifier(.25f).alwaysEdible().build()));
        band=b;
    }
    @Override public UseAction getUseAction(ItemStack stack) { return UseAction.DRINK; }
    @Override public ItemStack finishUsing(ItemStack stack,World world,LivingEntity user) {
        ItemStack left=super.finishUsing(stack,world,user);
        if(!world.isClient) {
            switch(band.layer) {
                case RIM -> user.heal(2);
                case FOREST -> user.removeStatusEffect(StatusEffects.MINING_FATIGUE);
                case GOBLETS -> user.removeStatusEffect(StatusEffects.POISON);
                default -> { /* Existing infusions from old worlds remain drinkable. */ }
            }
        }
        if(user instanceof PlayerEntity p && !p.isCreative()) {
            if(left.isEmpty())return new ItemStack(Items.GLASS_BOTTLE);
            if(!world.isClient)p.getInventory().offerOrDrop(new ItemStack(Items.GLASS_BOTTLE));
        }
        return left;
    }
}
