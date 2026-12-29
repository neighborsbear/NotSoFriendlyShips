package com.neighborsbear.notsofriendlyships.sea;

import com.neighborsbear.notsofriendlyships.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec2;
import org.jetbrains.annotations.Nullable;

/**
 * 해적이 다니는 바다. 월드 시드에서 정해지므로 한 번 겪은 바다는 언제나 그런 바다다.
 * 다른 모드가 소문 같은 데에 쓸 수 있다.
 */
public final class PirateWaters {
    /** 시작점 둘레의 안전한 바다. 쫓기던 배도 이리 들어오면 놓여난다. */
    public static boolean isSafe(ServerLevel level, double x, double z) {
        BlockPos spawn = level.getSharedSpawnPos();
        return Math.hypot(x - spawn.getX(), z - spawn.getZ()) < Config.SAFE_RADIUS.get();
    }

    public static boolean contains(ServerLevel level, double x, double z) {
        return name(level, x, z) != null;
    }

    /** 이 자리가 속한 해적 바다의 이름. 같은 바다에서는 늘 같다. 해적 바다가 아니면 null. */
    @Nullable
    public static String name(ServerLevel level, double x, double z) {
        if (isSafe(level, x, z)) return null;
        int size = Config.REGION_SIZE.get(), rx = Mth.floor(x / size), rz = Mth.floor(z / size);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            float[] region = region(level.getSeed(), rx + dx, rz + dz, size);
            if (region != null && Math.hypot(x - region[0], z - region[1]) < region[2]) return (rx + dx) + "," + (rz + dz);
        }
        return null;
    }

    /** 가까운 해적 바다의 가운데. 땅일 수도 있다. 없으면 null. */
    @Nullable
    public static Vec2 nearest(ServerLevel level, double x, double z, int regions) {
        int size = Config.REGION_SIZE.get(), rx = Mth.floor(x / size), rz = Mth.floor(z / size);
        Vec2 best = null;
        for (int dx = -regions; dx <= regions; dx++) for (int dz = -regions; dz <= regions; dz++) {
            float[] region = region(level.getSeed(), rx + dx, rz + dz, size);
            if (region == null || !contains(level, region[0], region[1])) continue;
            if (best == null || Math.hypot(x - region[0], z - region[1]) < Math.hypot(x - best.x, z - best.y)) best = new Vec2(region[0], region[1]);
        }
        return best;
    }

    /** {x, z, 반지름} */
    @Nullable
    private static float[] region(long seed, int rx, int rz, int size) {
        RandomSource random = RandomSource.create(Mth.getSeed(rx, 71, rz) ^ seed * 0x9E3779B97F4A7C15L);
        random.nextLong();
        if (random.nextDouble() >= Config.REGION_SHARE.get()) return null;
        return new float[]{(rx + 0.25F + random.nextFloat() * 0.5F) * size, (rz + 0.25F + random.nextFloat() * 0.5F) * size, size * (0.3F + random.nextFloat() * 0.2F)};
    }

    private PirateWaters() {
    }
}
