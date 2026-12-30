package dev.deepwell.explore;

import dev.deepwell.Deepwell;
import dev.deepwell.item.ExplorerItem;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.potion.PotionUtil;
import net.minecraft.potion.Potions;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.world.World;

/** Clean water and a folded pad. Never cures poison, removes a curse or
 * buys a return pass. The target's own recovery prevents stacked treatments. */
public final class Dressing extends ExplorerItem {
    public Dressing(Settings settings){super(settings);}
    private static boolean water(ItemStack stack){
        return stack.isOf(Items.POTION)&&PotionUtil.getPotion(stack)==Potions.WATER;
    }
    private static boolean treat(ServerPlayerEntity user,ServerPlayerEntity target){
        var w=user.getServerWorld();
        if(w!=target.getWorld()||!Deepwell.inside(w)||!target.isAlive()||target.isSpectator()||user.isSpectator()
                ||target.isCreative()||user.squaredDistanceTo(target)>25||user!=target&&!user.canSee(target))return false;
        ItemStack supply=user.getOffHandStack();
        if(!supply.isOf(Items.WATER_BUCKET)&&!water(supply)){
            user.sendMessage(Text.translatable("deepwell.dressing.water"),true);
            return false;
        }
        if(target.getHealth()>=target.getMaxHealth()||target.hasStatusEffect(StatusEffects.REGENERATION)){
            user.sendMessage(Text.translatable("deepwell.dressing.wait"),true);
            return false;
        }
        if(!target.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION,200,0,false,false,true)))return false;
        target.heal(4);
        if(!user.isCreative()){
            Item vessel=supply.isOf(Items.WATER_BUCKET)?Items.BUCKET:Items.GLASS_BOTTLE;
            user.getMainHandStack().decrement(1);
            user.setStackInHand(Hand.OFF_HAND,ItemUsage.exchangeStack(supply,user,new ItemStack(vessel)));
        }
        w.playSound(null,target.getBlockPos(),SoundEvents.ITEM_BOTTLE_EMPTY,SoundCategory.PLAYERS,.75f,.82f);
        target.sendMessage(Text.translatable("deepwell.dressing.done"),true);
        if(user!=target)user.sendMessage(Text.translatable("deepwell.dressing.help",target.getDisplayName()),true);
        return true;
    }
    @Override public ActionResult useOnEntity(ItemStack stack,PlayerEntity user,LivingEntity entity,Hand hand){
        if(hand!=Hand.MAIN_HAND||!(entity instanceof PlayerEntity)||!Deepwell.inside(user.getWorld()))return ActionResult.PASS;
        if(user.getWorld().isClient)return ActionResult.SUCCESS;
        if(user instanceof ServerPlayerEntity p&&entity instanceof ServerPlayerEntity patient)treat(p,patient);
        // Don't fall through to self-use when the other player is already recovering.
        return ActionResult.CONSUME;
    }
    @Override public TypedActionResult<ItemStack> use(World w,PlayerEntity user,Hand hand){
        var stack=user.getStackInHand(hand);
        if(hand!=Hand.MAIN_HAND||!Deepwell.inside(w))return TypedActionResult.pass(stack);
        if(w.isClient)return TypedActionResult.success(stack,true);
        if(user instanceof ServerPlayerEntity p&&treat(p,p))return TypedActionResult.consume(stack);
        return TypedActionResult.fail(stack);
    }
}
