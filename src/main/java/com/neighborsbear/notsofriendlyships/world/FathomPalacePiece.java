package com.neighborsbear.notsofriendlyships.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** 심해 왕궁의 조각 하나. 왕궁 전체의 가운데를 축으로 돌고, 물이 차 있는 그대로 두며, 상자와 몹도 함께 가져온다. */
public class FathomPalacePiece extends TemplateStructurePiece {
    private int centreX, centreZ;

    public FathomPalacePiece(StructureTemplateManager templates, BlockPos origin, int i, int j, Rotation rotation, int centreX, int centreZ) {
        super(Worlds.FATHOM_PALACE_PIECE.get(), 0, templates, FathomPalace.tile(i, j), FathomPalace.tile(i, j).toString(),
                settings(rotation, FathomPalace.STARTS[i], FathomPalace.STARTS[j]), origin.offset(FathomPalace.STARTS[i], 0, FathomPalace.STARTS[j]));
        this.centreX = centreX;
        this.centreZ = centreZ;
    }

    public FathomPalacePiece(StructureTemplateManager templates, CompoundTag tag) {
        super(Worlds.FATHOM_PALACE_PIECE.get(), tag, templates, id -> settings(Rotation.valueOf(tag.getString("Rot")), offsetX(id), offsetZ(id)));
        this.centreX = tag.getInt("CX");
        this.centreZ = tag.getInt("CZ");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString("Rot", placeSettings.getRotation().name());
        tag.putInt("CX", centreX);
        tag.putInt("CZ", centreZ);
    }

    /** 조각 이름 fathom_palace/i_j 에서 i와 j를 읽어 축의 시작 칸을 돌려준다 */
    private static int[] index(ResourceLocation id) {
        String path = id.getPath().substring(id.getPath().indexOf('/') + 1);
        String[] ij = path.split("_");
        return new int[]{Integer.parseInt(ij[0]), Integer.parseInt(ij[1])};
    }

    private static int offsetX(ResourceLocation id) {
        return FathomPalace.STARTS[index(id)[0]];
    }

    private static int offsetZ(ResourceLocation id) {
        return FathomPalace.STARTS[index(id)[1]];
    }

    /** 왕궁의 가운데를 축으로 돌린다. 조각의 시작 칸이 offX, offZ일 때 축은 그 조각 안에서 (HALF - offX, HALF - offZ)다. */
    public static StructurePlaceSettings settings(Rotation rotation, int offX, int offZ) {
        return new StructurePlaceSettings().setRotation(rotation).setMirror(Mirror.NONE)
                .setRotationPivot(new BlockPos(FathomPalace.HALF - offX, 0, FathomPalace.HALF - offZ))
                .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK).setLiquidSettings(LiquidSettings.APPLY_WATERLOGGING)
                .setFinalizeEntities(true).setIgnoreEntities(false);
    }

    /** 왕궁 바닥 아래가 비어 있으면 프리즈마린 벽돌로 메워 떠 있지 않게 한다. 청크 안에서만 쓴다. */
    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunk, ChunkPos chunkPos, BlockPos pivot) {
        super.postProcess(level, structures, generator, random, chunk, chunkPos, pivot);
        int minX = Math.max(chunk.minX(), boundingBox.minX()), maxX = Math.min(chunk.maxX(), boundingBox.maxX());
        int minZ = Math.max(chunk.minZ(), boundingBox.minZ()), maxZ = Math.min(chunk.maxZ(), boundingBox.maxZ());
        int base = templatePosition.getY() + FathomPalace.FLOOR;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) for (int z = minZ; z <= maxZ; z++) {
            boolean inner = Math.abs(x - centreX) <= 26 && Math.abs(z - centreZ) <= 26;
            int start = inner ? base - FathomPalace.FLOOR : base - 3;
            at.set(x, start, z);
            if (!level.getBlockState(at).blocksMotion()) continue;
            for (int n = 1; n <= 24; n++) {
                at.setY(start - n);
                if (!chunk.isInside(at)) break;
                BlockState state = level.getBlockState(at);
                if (state.blocksMotion() || !(state.isAir() || state.canBeReplaced() || !state.getFluidState().isEmpty())) break;
                level.setBlock(at, Blocks.PRISMARINE_BRICKS.defaultBlockState(), 2);
            }
        }
    }

    @Override
    protected void handleDataMarker(String marker, BlockPos pos, ServerLevelAccessor level, RandomSource random, BoundingBox box) {
    }
}
