package com.neighborsbear.notsofriendlyships.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.neighborsbear.notsofriendlyships.crew.FathomBow;
import net.minecraft.client.model.SkeletonModel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 심해활을 든 스켈레톤도 활을 겨눈 자세를 한다 */
@Mixin(SkeletonModel.class)
public abstract class SkeletonModelMixin {
    @WrapOperation(method = {"prepareMobModel", "setupAnim"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean notsofriendlyships$bow(ItemStack stack, Item item, Operation<Boolean> original) {
        return original.call(stack, item) || FathomBow.counts(stack, item);
    }
}
