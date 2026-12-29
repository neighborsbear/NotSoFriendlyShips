package com.neighborsbear.notsofriendlyships.ship;

import com.talhanation.smallships.world.entity.ship.Ship;
import net.minecraft.nbt.CompoundTag;

/** 배가 해적의 것인지. Small Ships가 저장하고 클라이언트에도 보내 주는 묶음 안에 적는다. */
public final class PirateMark {
    public static final byte NONE = 0, ACTIVE = 1, BEATEN = 2;
    private static final String TAG = "NotSoFriendly";

    public static byte of(Ship ship) {
        return ship.getData(Ship.UPGRADES).getByte(TAG);
    }

    public static void set(Ship ship, byte mark) {
        CompoundTag tag = ship.getData(Ship.UPGRADES).copy();
        if (mark == NONE) tag.remove(TAG);
        else tag.putByte(TAG, mark);
        ship.setData(Ship.UPGRADES, tag);
    }

    private PirateMark() {
    }
}
