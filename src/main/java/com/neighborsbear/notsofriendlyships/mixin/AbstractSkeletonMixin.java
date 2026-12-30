package com.neighborsbear.notsofriendlyships.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.neighborsbear.notsofriendlyships.crew.FathomBow;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractSkeleton.class)
public abstract class AbstractSkeletonMixin {
    /** 심해활을 든 스켈레톤은 목표를 직선으로 겨눈다 (바닐라는 0.2 만큼 위로 쏜다) */
    @ModifyExpressionValue(method = "performRangedAttack", at = @At(value = "CONSTANT", args = "doubleValue=0.20000000298023224"))
    private double notsofriendlyships$aim(double lift, @Local(ordinal = 0) ItemStack weapon) {
        return weapon.getItem() instanceof FathomBow ? 0 : lift;
    }

    @Inject(method = "canFireProjectileWeapon", at = @At("HEAD"), cancellable = true)
    private void notsofriendlyships$bow(ProjectileWeaponItem item, CallbackInfoReturnable<Boolean> cir) {
        if (item instanceof FathomBow) cir.setReturnValue(true);
    }
}
