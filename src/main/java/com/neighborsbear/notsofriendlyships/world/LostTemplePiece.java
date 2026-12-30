package com.neighborsbear.notsofriendlyships.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** 가라앉은 신전의 본체. 가운데를 축으로 돌려 놓고, 물이 차 있는 그대로 두며, 상자와 몹도 함께 가져온다. */
public class LostTemplePiece extends TemplateStructurePiece {
    public LostTemplePiece(StructureTemplateManager templates, BlockPos origin, Rotation rotation) {
        super(Worlds.LOST_TEMPLE_PIECE.get(), 0, templates, LostTemple.TEMPLATE, LostTemple.TEMPLATE.toString(), settings(rotation), origin);
    }

    public LostTemplePiece(StructureTemplateManager templates, CompoundTag tag) {
        super(Worlds.LOST_TEMPLE_PIECE.get(), tag, templates, id -> settings(Rotation.valueOf(tag.getString("Rot"))));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString("Rot", placeSettings.getRotation().name());
    }

    public static StructurePlaceSettings settings(Rotation rotation) {
        return new StructurePlaceSettings().setRotation(rotation).setMirror(Mirror.NONE).setRotationPivot(new BlockPos(24, 0, 24))
                .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK).setLiquidSettings(LiquidSettings.APPLY_WATERLOGGING)
                .setFinalizeEntities(true).setIgnoreEntities(false);
    }

    @Override
    protected void handleDataMarker(String marker, BlockPos pos, ServerLevelAccessor level, RandomSource random, BoundingBox box) {
    }
}
