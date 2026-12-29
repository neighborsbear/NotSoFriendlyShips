package com.neighborsbear.notsofriendlyships.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.neighborsbear.notsofriendlyships.Config;
import com.neighborsbear.notsofriendlyships.crew.Pirate;
import com.neighborsbear.notsofriendlyships.ship.PirateMark;
import com.neighborsbear.notsofriendlyships.sea.Wrecks;
import com.talhanation.smallships.world.entity.ship.Ship;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Ship.class, remap = false)
public abstract class ShipMixin {
    /** 해적 선장은 서버 설정(driverEntities)을 고치지 않아도 자기 배를 몬다. 빼앗은 배는 시작값으로 몰 수 없다. */
    @Inject(method = "canDrive", at = @At("HEAD"), cancellable = true)
    private void notsofriendlyships$helm(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        Ship ship = (Ship) (Object) this;
        if (entity instanceof Pirate pirate) cir.setReturnValue(pirate.isCaptain() && PirateMark.of(ship) == PirateMark.ACTIVE && !ship.isSinking() && !ship.isSunken());
        else if (entity instanceof Player && (PirateMark.of(ship) == PirateMark.ACTIVE || PirateMark.of(ship) == PirateMark.BEATEN && !Config.canCapture())) cir.setReturnValue(false);
    }

    @Inject(method = "finishSinking", at = @At("TAIL"))
    private void notsofriendlyships$sunk(CallbackInfo ci) {
        Wrecks.sunk((Ship) (Object) this);
    }

    /** 가라앉은 배가 Small Ships의 시간보다 오래 남을 수 있게 한다 */
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/common/ForgeConfigSpec$DoubleValue;get()Ljava/lang/Object;"), slice = @Slice(from = @At(value = "FIELD", target = "Lcom/talhanation/smallships/config/SmallShipsConfig$Server;shipGeneralDespawnTimeSunken:Lnet/minecraftforge/common/ForgeConfigSpec$DoubleValue;")))
    private Object notsofriendlyships$linger(Object minutes) {
        return Math.max((Double) minutes, Config.SPEC.isLoaded() ? Config.SUNKEN_MINUTES.get() : 0);
    }
}
