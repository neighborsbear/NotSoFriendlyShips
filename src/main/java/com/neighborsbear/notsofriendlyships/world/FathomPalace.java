package com.neighborsbear.notsofriendlyships.world;

import com.mojang.serialization.MapCodec;
import com.neighborsbear.notsofriendlyships.NotSoFriendlyShips;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/** 바다 밑 해저 바닥에 묻힌 심해 왕궁. 97칸 네모를 16조각 템플릿으로 나눠 잇는다. */
public class FathomPalace extends Structure {
    public static final MapCodec<FathomPalace> CODEC = Structure.simpleCodec(FathomPalace::new);
    /** 한 변의 길이, 가운데까지의 거리, 바닥 아래 층 수, 바닥 위 층 수 */
    public static final int SIZE = 97, HALF = 48, FLOOR = 17, HEIGHT = 26;
    /** 축마다 조각이 시작하는 칸과 조각의 길이 */
    public static final int[] STARTS = {0, 25, 49, 73}, SIZES = {25, 24, 24, 24};

    /** i는 x 방향, j는 z 방향 조각 번호 */
    public static ResourceLocation tile(int i, int j) {
        return NotSoFriendlyShips.id("fathom_palace/" + i + "_" + j);
    }

    public FathomPalace(Structure.StructureSettings settings) {
        super(settings);
    }

    /** 주변 바닥이 평평하고 바다 안에 들어갈 때만 세운다. 가운데가 왕궁의 중심이다. */
    @Override
    public Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        int cx = chunk.getMiddleBlockX(), cz = chunk.getMiddleBlockZ();
        // 높이를 재는 일이 느리므로 깊은 바다인지 먼저 본다
        if (!context.validBiome().test(context.biomeSource().getNoiseBiome(QuartPos.fromBlock(cx), QuartPos.fromBlock(context.chunkGenerator().getSeaLevel() - 3 - HEIGHT), QuartPos.fromBlock(cz), context.randomState().sampler()))) return Optional.empty();
        // 가운데와 네 모서리를 먼저 재서 울퉁불퉁하면 나머지는 재지 않는다
        int[] corners = {height(context, cx, cz), height(context, cx - 45, cz - 45), height(context, cx + 45, cz - 45), height(context, cx - 45, cz + 45), height(context, cx + 45, cz + 45)};
        if (java.util.Arrays.stream(corners).max().getAsInt() - java.util.Arrays.stream(corners).min().getAsInt() > 30) return Optional.empty();
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE, sum = 0;
        for (int i = 0; i < 7; i++) for (int j = 0; j < 7; j++) {
            int y = height(context, cx - 45 + i * 15, cz - 45 + j * 15);
            low = Math.min(low, y);
            high = Math.max(high, y);
            sum += y;
        }
        int average = sum / 49;
        int base = Math.min(average, context.chunkGenerator().getSeaLevel() - 3 - HEIGHT);
        if (high - base > 14 || base - low > 16) return Optional.empty();
        Rotation rotation = Rotation.getRandom(context.random());
        BlockPos origin = new BlockPos(cx - HALF, base - FLOOR, cz - HALF);
        return Optional.of(new Structure.GenerationStub(new BlockPos(cx, base, cz), builder -> {
            for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) {
                builder.addPiece(new FathomPalacePiece(context.structureTemplateManager(), origin, i, j, rotation, cx, cz));
            }
        }));
    }

    private static int height(Structure.GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
    }

    @Override
    public StructureType<?> type() {
        return Worlds.FATHOM_PALACE.get();
    }
}
