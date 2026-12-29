package com.neighborsbear.notsofriendlyships.sail;

import com.talhanation.smallships.api.ShipBridge;
import com.talhanation.smallships.world.entity.ship.Ship;
import net.minecraft.nbt.CompoundTag;

/** 배를 몰 때 알아야 하는 몸집과 성능. Small Ships가 플레이어의 배에 쓰는 값 그대로다. */
public record Hull(float length, float beam, int depth, float maxTurn, float turnStep, float turnDecay, float acceleration, float decay, float headWind, float sideWind, float tailWind) {
    public static Hull of(Ship ship) {
        CompoundTag p = ShipBridge.getProfile(ship);
        return new Hull(p.getFloat("Length"), p.getFloat("Beam"), p.getInt("RequiredDepth"), p.getFloat("MaxRotSpeed"), p.getFloat("RotStep"), Math.max(0.01F, p.getFloat("RotDecay")),
                p.getFloat("Acceleration"), p.getFloat("SpeedDecay"), p.getFloat("HeadWind"), p.getFloat("SideWind"), p.getFloat("TailWind"));
    }

    public float half() {
        return length / 2;
    }
}
