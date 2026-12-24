package dev.deepwell.mixin;

import dev.deepwell.explore.RelicItem;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Old Fabric lacks ALLOW_DEATH. Preserve vanilla totem priority on the server. */
@Mixin(LivingEntity.class)
abstract class SoulLampMixin {
    @Inject(method={"method_6095","tryUseTotem"}, at=@At("RETURN"), cancellable=true, remap=false, require=1)
    private void deepwell$afterTotem(DamageSource source, CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValueZ() && !RelicItem.allowDeath((LivingEntity)(Object)this,source))
            result.setReturnValue(true);
    }
}
