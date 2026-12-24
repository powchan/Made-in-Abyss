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
                case RIM -> user.heal(4);
                case FOREST -> user.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY,500));
                case FAULT -> user.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING,400));
                case GOBLETS -> {user.removeStatusEffect(StatusEffects.POISON);user.removeStatusEffect(StatusEffects.WITHER);}
                case SEA -> user.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING,800));
                case CITY -> user.addStatusEffect(new StatusEffectInstance(StatusEffects.LUCK,1200));
                case VORTEX -> user.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION,1200));
            }
        }
        if(user instanceof PlayerEntity p && !p.isCreative()) {
            if(left.isEmpty())return new ItemStack(Items.GLASS_BOTTLE);
            if(!world.isClient)p.getInventory().offerOrDrop(new ItemStack(Items.GLASS_BOTTLE));
        }
        return left;
    }
}
