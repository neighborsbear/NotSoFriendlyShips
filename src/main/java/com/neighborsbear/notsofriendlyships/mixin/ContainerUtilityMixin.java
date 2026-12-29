package com.neighborsbear.notsofriendlyships.mixin;

import com.neighborsbear.notsofriendlyships.ship.PirateMark;
import com.talhanation.smallships.world.entity.ship.ContainerShip;
import com.talhanation.smallships.world.inventory.ContainerUtility;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ContainerUtility.class, remap = false)
public abstract class ContainerUtilityMixin {
    /** 선원이 지키고 있는 짐칸은 열리지 않는다. 짐칸을 여는 길이 여럿이라 마지막 문 하나만 잠근다. */
    @Inject(method = "openShipMenu", at = @At("HEAD"), cancellable = true)
    private static void notsofriendlyships$guarded(Player player, ContainerShip ship, CallbackInfo ci) {
        if (PirateMark.of(ship) != PirateMark.ACTIVE || ship.isSunken() || player.isSpectator()) return;
        if (!player.level().isClientSide()) player.displayClientMessage(Component.translatable("message.notsofriendlyships.guarded"), true);
        ci.cancel();
    }
}
