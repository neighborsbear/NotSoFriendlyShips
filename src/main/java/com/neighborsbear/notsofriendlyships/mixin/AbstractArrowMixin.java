package com.neighborsbear.notsofriendlyships.mixin;

import com.neighborsbear.notsofriendlyships.crew.FathomBow;
import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractArrow.class)
public abstract class AbstractArrowMixin {
    @Shadow
    protected boolean inGround;

    /** 심해활의 화살은 물속에서도 느려지지 않는다 */
    @Inject(method = "getWaterInertia", at = @At("HEAD"), cancellable = true)
    private void notsofriendlyships$straight(CallbackInfoReturnable<Float> cir) {
        if (FathomBow.flies((AbstractArrow) (Object) this)) cir.setReturnValue(0.99F);
    }

    /** 무중력은 박히거나, 오래 가거나, 느려지면 끝난다. 바다나 허공에 영원히 떠 있지 않게 한다. */
    @Inject(method = "tick", at = @At("TAIL"))
    private void notsofriendlyships$settle(CallbackInfo ci) {
        AbstractArrow arrow = (AbstractArrow) (Object) this;
        if (arrow.level().isClientSide || !arrow.getTags().contains(FathomBow.TAG) || !arrow.isNoGravity()) return;
        if (inGround || arrow.tickCount > 100 || arrow.getDeltaMovement().lengthSqr() < 0.04) arrow.setNoGravity(false);
    }
}
