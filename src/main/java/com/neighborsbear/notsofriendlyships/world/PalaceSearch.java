package com.neighborsbear.notsofriendlyships.world;

import com.neighborsbear.notsofriendlyships.NotSoFriendlyShips;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.Util;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/** 해도가 가리키는 심해 왕궁을 찾는다. 계산은 뒤에서 하고, 청크를 붙잡는 일은 서버 스레드에서 한다. */
public final class PalaceSearch {
    private static final ResourceKey<StructureSet> SET = ResourceKey.create(Registries.STRUCTURE_SET, NotSoFriendlyShips.id("fathom_palaces"));
    /** 플레이어 둘레로 찾는 구역 수 */
    private static final int RINGS = 24;
    /** 지금 해도를 펼치고 있는 플레이어 */
    private static final Set<UUID> ACTIVE = ConcurrentHashMap.newKeySet();

    /** 검색을 시작해도 되면 참을 돌려준다. 끝나면 end로 지워야 한다. */
    public static boolean begin(UUID player) {
        return ACTIVE.add(player);
    }

    public static void end(UUID player) {
        ACTIVE.remove(player);
    }

    /** 가장 가까운 심해 왕궁의 가운데를 찾아 서버 스레드에서 완료한다. 찾지 못하면 비어 있다. 이미 다른 해도가 가리킨 왕궁은 건너뛴다. */
    public static CompletableFuture<Optional<BlockPos>> find(ServerLevel level, BlockPos from) {
        try {
            RegistryAccess access = level.registryAccess();
            Optional<Holder.Reference<StructureSet>> set = access.lookupOrThrow(Registries.STRUCTURE_SET).get(SET);
            if (set.isEmpty()) return done(Optional.empty());
            StructureSet value = set.get().value();
            Holder<Structure> holder = value.structures().getFirst().structure();
            ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
            state.ensureStructuresGenerated();
            if (state.getPlacementsForStructure(holder).isEmpty() || !(value.placement() instanceof RandomSpreadStructurePlacement placement)) return done(Optional.empty());
            int px = from.getX() >> 4, pz = from.getZ() >> 4;
            int spacing = placement.spacing();
            Search search = new Search(level, access, level.getChunkSource().getGenerator(), level.getChunkSource().randomState(), level.getServer().getStructureManager(),
                    state, placement, holder.value(), state.getLevelSeed(), px, pz, Math.floorDiv(px, spacing), Math.floorDiv(pz, spacing));
            return search(level, search, 0);
        } catch (RuntimeException e) {
            NotSoFriendlyShips.LOGGER.error("Could not start the palace search", e);
            return CompletableFuture.failedFuture(e);
        }
    }

    private static CompletableFuture<Optional<BlockPos>> done(Optional<BlockPos> found) {
        return CompletableFuture.completedFuture(found);
    }

    /** 바깥 고리를 하나씩 살핀다. 계산은 뒤에서 하고, 후보가 있는 고리만 서버 스레드에 넘긴다. */
    private static CompletableFuture<Optional<BlockPos>> search(ServerLevel level, Search search, int from) {
        return CompletableFuture.supplyAsync(() -> ring(search, from), Util.backgroundExecutor()).thenComposeAsync(ring -> {
            if (ring == null) return done(Optional.empty());
            for (ChunkPos at : ring.candidates()) {
                Optional<BlockPos> found = accept(level, search, at);
                if (found.isPresent()) return done(found);
            }
            return search(level, search, ring.index() + 1);
        }, level.getServer());
    }

    /** 뒤에서 돌린다. 이 고리에 있는 후보를 가까운 순으로 돌려주고, 없으면 null이다. */
    private static Ring ring(Search search, int from) {
        int spacing = search.placement.spacing();
        for (int r = from; r < RINGS; r++) {
            List<ChunkPos> found = new ArrayList<>();
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                ChunkPos at = search.placement.getPotentialStructureChunk(search.seed, (search.rx + dx) * spacing, (search.rz + dz) * spacing);
                if (!search.placement.isStructureChunk(search.state, at.x, at.z)) continue;
                if (search.structure.findValidGenerationPoint(search.context(at)).isPresent()) found.add(at);
            }
            if (found.isEmpty()) continue;
            found.sort(Comparator.comparingLong(at -> distanceSquared(at, search.px, search.pz)));
            return new Ring(r, found);
        }
        return null;
    }

    private static long distanceSquared(ChunkPos at, int px, int pz) {
        long dx = at.x - px, dz = at.z - pz;
        return dx * dx + dz * dz;
    }

    /** 서버 스레드에서 그 자리의 시작 정보를 확인하고, 쓸 수 있으면 참조를 건다 */
    private static Optional<BlockPos> accept(ServerLevel level, Search search, ChunkPos at) {
        ChunkAccess chunk = level.getChunk(at.x, at.z, ChunkStatus.STRUCTURE_STARTS);
        StructureStart start = level.structureManager().getStartForStructure(SectionPos.bottomOf(chunk), search.structure, chunk);
        if (start == null || !start.isValid() || !start.canBeReferenced()) return Optional.empty();
        level.structureManager().addReference(start);
        return Optional.of(start.getBoundingBox().getCenter());
    }

    private record Ring(int index, List<ChunkPos> candidates) {
    }

    /** 서버 스레드에서 미리 모아 둔 것들. 뒤에서는 이것만 쓴다. */
    private record Search(ServerLevel level, RegistryAccess access, ChunkGenerator generator, RandomState random, StructureTemplateManager templates,
                          ChunkGeneratorStructureState state, RandomSpreadStructurePlacement placement, Structure structure, long seed,
                          int px, int pz, int rx, int rz) {
        Structure.GenerationContext context(ChunkPos at) {
            BiomeSource biomes = generator.getBiomeSource();
            return new Structure.GenerationContext(access, generator, biomes, random, templates, seed, at, level, structure.biomes()::contains);
        }
    }

    private PalaceSearch() {
    }
}
