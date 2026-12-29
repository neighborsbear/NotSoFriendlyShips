package com.neighborsbear.notsofriendlyships.sail;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * 배가 지나갈 수 있는 물인지. 기둥 하나를 높이 지도 두 번으로 알아내므로 멀리까지 살펴도 가볍다.
 * 다리나 얼음처럼 물 위에 있는 것도 같은 높이 지도에 잡혀 막힌 곳이 된다. 아직 불러오지 않은 곳은 가지 않는다.
 *
 * @param waterY 수면이 있는 물 블록의 높이
 * @param depth  필요한 물의 깊이
 */
public record SeaChart(ServerLevel level, int waterY, int depth) {
    public boolean open(double x, double z) {
        int bx = Mth.floor(x), bz = Mth.floor(z);
        LevelChunk chunk = level.getChunkSource().getChunkNow(bx >> 4, bz >> 4);
        return chunk != null && chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, bx, bz) <= waterY - depth && chunk.getHeight(Heightmap.Types.WORLD_SURFACE, bx, bz) >= waterY
                && level.getWorldBorder().isWithinBounds(bx, bz);
    }

    /** 둘레까지 트인 곳인지 */
    public boolean open(double x, double z, double radius) {
        if (!open(x, z)) return false;
        for (int i = 0; i < 8; i++) if (!open(x + Mth.cos(i * Mth.PI / 4) * radius, z + Mth.sin(i * Mth.PI / 4) * radius)) return false;
        return true;
    }

    /** 두 곳 사이가 폭 radius만큼 트였는지 */
    public boolean straight(double x0, double z0, double x1, double z1, double radius) {
        double far = Math.hypot(x1 - x0, z1 - z0);
        int steps = Math.max(1, Mth.ceil(far / 4));
        double sx = far < 0.01 ? 0 : -(z1 - z0) / far * radius, sz = far < 0.01 ? 0 : (x1 - x0) / far * radius;
        for (int i = 1; i <= steps; i++) {
            double x = Mth.lerp((double) i / steps, x0, x1), z = Mth.lerp((double) i / steps, z0, z1);
            if (!open(x, z) || !open(x + sx, z + sz) || !open(x - sx, z - sz)) return false;
        }
        return true;
    }

    /** 이 자리의 수면 높이. 물이 없으면 Integer.MIN_VALUE. */
    public static int waterAt(ServerLevel level, double x, double y, double z) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(x, y + 3, z).mutable();
        for (int i = 0; i < 8; i++, pos.move(0, -1, 0)) if (level.getFluidState(pos).is(FluidTags.WATER)) return pos.getY();
        return Integer.MIN_VALUE;
    }
}
