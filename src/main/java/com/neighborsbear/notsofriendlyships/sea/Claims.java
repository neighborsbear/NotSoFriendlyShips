package com.neighborsbear.notsofriendlyships.sea;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.fml.ModList;
import xaero.pac.common.server.api.OpenPACServerAPI;

/** Open Parties and Claims로 보호된 땅인지. 그 모드가 없으면 늘 아니다. */
public final class Claims {
    private static final boolean LOADED = ModList.get().isLoaded("openpartiesandclaims");

    public static boolean isClaimed(ServerLevel level, BlockPos pos) {
        return LOADED && Pac.isClaimed(level, new ChunkPos(pos));
    }

    private static final class Pac {
        static boolean isClaimed(ServerLevel level, ChunkPos chunk) {
            return OpenPACServerAPI.get(level.getServer()).getServerClaimsManager().get(level.dimension().location(), chunk) != null;
        }
    }

    private Claims() {
    }
}
