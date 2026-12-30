package com.neighborsbear.notsofriendlyships.world;

import com.mojang.serialization.MapCodec;
import com.neighborsbear.notsofriendlyships.NotSoFriendlyShips;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

/** 바다 밑 해저 바닥에 묻힌 신전. 해저 보물이 모여 있다. */
public class LostTemple extends Structure {
    public static final MapCodec<LostTemple> CODEC = Structure.simpleCodec(LostTemple::new);
    public static final ResourceLocation TEMPLATE = NotSoFriendlyShips.id("lost_temple");
    /** 가로세로 크기, 바닥 아래 층 수, 바닥 위 층 수 */
    public static final int SIZE_XZ = 49, FLOOR = 8, HEIGHT = 24;

    public LostTemple(Structure.StructureSettings settings) {
        super(settings);
    }

    /** 주변 바닥이 평평하고 바다 안에 들어갈 때만 세운다. 가운데가 신전의 중심이다. */
    @Override
    public Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        int cx = chunk.getMiddleBlockX(), cz = chunk.getMiddleBlockZ();
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE, sum = 0;
        for (int i = 0; i < 5; i++) for (int j = 0; j < 5; j++) {
            int y = context.chunkGenerator().getFirstOccupiedHeight(cx - 22 + i * 11, cz - 22 + j * 11, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
            low = Math.min(low, y);
            high = Math.max(high, y);
            sum += y;
        }
        int average = sum / 25;
        if (high - low > 12 || average + HEIGHT + 3 > context.chunkGenerator().getSeaLevel()) return Optional.empty();
        Rotation rotation = Rotation.getRandom(context.random());
        BlockPos origin = new BlockPos(cx - SIZE_XZ / 2, average - FLOOR, cz - SIZE_XZ / 2);
        return Optional.of(new Structure.GenerationStub(new BlockPos(cx, average, cz), builder -> builder.addPiece(new LostTemplePiece(context.structureTemplateManager(), origin, rotation))));
    }

    @Override
    public StructureType<?> type() {
        return Worlds.LOST_TEMPLE.get();
    }
}
