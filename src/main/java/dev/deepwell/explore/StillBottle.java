package dev.deepwell.explore;

import dev.deepwell.item.ExplorerItem;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;

/**
 * The sample is the organism. Carrying it, touching the pool or stopping
 * before swallowing is harmless. No change to water, bottles or brewing.
 */
public final class StillBottle extends ExplorerItem {
    public StillBottle(Settings settings){super(settings);}
    @Override public UseAction getUseAction(ItemStack stack){return UseAction.DRINK;}
    @Override public int getMaxUseTime(ItemStack stack){return 32;}
    @Override public TypedActionResult<ItemStack> use(World w,PlayerEntity p,Hand hand){
        return ItemUsage.consumeHeldItem(w,p,hand);
    }
    @Override public ItemStack finishUsing(ItemStack stack,World w,LivingEntity user){
        if(!(user instanceof ServerPlayerEntity p)||p.isSpectator()||p.isCreative()||stack.isEmpty())return stack;
        FieldBlock.say(p,"swallowed");
        if(w.getDifficulty()!=Difficulty.PEACEFUL){
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.HUNGER,320,1));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON,120,0));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,200,0));
        }
        return ItemUsage.exchangeStack(stack,p,new ItemStack(Items.GLASS_BOTTLE));
    }
}
