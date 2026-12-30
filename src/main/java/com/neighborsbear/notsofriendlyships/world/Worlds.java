package com.neighborsbear.notsofriendlyships.world;

import com.neighborsbear.notsofriendlyships.NotSoFriendlyShips;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** 바다 밑 구조물의 종류와 그 조각 */
public final class Worlds {
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, NotSoFriendlyShips.ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, NotSoFriendlyShips.ID);

    public static final DeferredHolder<StructureType<?>, StructureType<FathomPalace>> FATHOM_PALACE = TYPES.register("fathom_palace", () -> () -> FathomPalace.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType.StructureTemplateType> FATHOM_PALACE_PIECE = PIECES.register("fathom_palace", () -> (StructurePieceType.StructureTemplateType) FathomPalacePiece::new);

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }

    private Worlds() {
    }
}
