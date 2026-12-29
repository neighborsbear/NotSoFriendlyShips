package com.neighborsbear.notsofriendlyships.sea;

import com.neighborsbear.notsofriendlyships.Config;
import com.neighborsbear.notsofriendlyships.crew.Pirate;
import com.neighborsbear.notsofriendlyships.sail.Helm;
import com.neighborsbear.notsofriendlyships.sail.Hull;
import com.neighborsbear.notsofriendlyships.sail.SeaChart;
import com.neighborsbear.notsofriendlyships.ship.CrewProfile;
import com.neighborsbear.notsofriendlyships.ship.Fleet;
import com.neighborsbear.notsofriendlyships.ship.PirateShip;
import com.talhanation.smallships.api.ShipRegistry;
import com.talhanation.smallships.api.ShipType;
import com.talhanation.smallships.world.entity.ship.Ship;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 해적 바다를 지나는 배에게 가끔, 멀리서 해적선이 다가온다. */
public final class Encounters {
    private static final int EVERY = 200;

    public static void tick(ServerLevel level) {
        if (level.getGameTime() % EVERY != 0 || !Config.ENABLED.get() || level.getDifficulty() == Difficulty.PEACEFUL || !level.dimensionType().natural()) return;
        Depths.search(level);
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (Fleet.count() >= Config.shipLimit(level.getServer().getPlayerCount())) return;
            if (!(player.getVehicle() instanceof Ship ship) || ship.getHelmsman() != player || !PirateShip.isPrey(ship) || Math.abs(ship.getSpeed()) < 0.05F) continue;
            if (!level.getBiome(ship.blockPosition()).is(BiomeTags.IS_OCEAN) || !PirateWaters.contains(level, ship.getX(), ship.getZ())) continue;
            if (level.random.nextDouble() >= Config.CHANCE.get() || PirateShip.sailors(ship).stream().anyMatch(sailor -> Rest.of(level).isResting(sailor, level, ""))) continue;
            if (Fleet.of(level).ships().stream().anyMatch(other -> other.ship.distanceToSqr(ship) < 400 * 400)) continue;
            begin(level, ship, player);
        }
    }

    /** 지금 이 배 앞에 해적을 부른다. 알맞은 바다가 없으면 null. */
    @Nullable
    public static PirateShip begin(ServerLevel level, Ship prey, ServerPlayer player) {
        String climate = climate(level, prey.blockPosition());
        CrewProfile profile = CrewProfile.pick(climate, level.isNight(), level.isThundering() || level.isRaining(), level.random);
        return profile == null ? null : begin(level, prey, player, profile);
    }

    @Nullable
    public static PirateShip begin(ServerLevel level, Ship prey, ServerPlayer player, CrewProfile profile) {
        ResourceLocation id = profile.ships().get(level.random.nextInt(profile.ships().size()));
        ShipType type = ShipRegistry.get(id);
        if (type == null) return null;
        Hull hull = Hull.of(type.summon(level, 0, 0, 0));
        int water = SeaChart.waterAt(level, prey.getX(), prey.getY(), prey.getZ());
        if (water == Integer.MIN_VALUE) return null;
        SeaChart chart = new SeaChart(level, water, hull.depth() + 2);
        int far = Math.min(Config.SPAWN_DISTANCE.get(), (level.getServer().getPlayerList().getSimulationDistance() - 1) * 16 - Mth.ceil(hull.half()) - 8);
        if (far < 48) return null;
        RandomSource random = level.random;
        for (int i = 0; i < 40; i++) {
            // 뒤에서 나타나면 같은 빠르기로는 따라잡지 못하므로 앞쪽 비스듬한 곳을 먼저 고르고, 보고 있는 쪽은 피한다
            float angle = i < 28 ? prey.getYRot() + (random.nextBoolean() ? 1 : -1) * (35 + random.nextFloat() * 75) : random.nextFloat() * 360;
            if (i < 24 && Mth.degreesDifferenceAbs(angle, player.getYRot()) < 45) continue;
            Vec3 at = prey.position().add(Helm.heading(angle).scale(far - random.nextInt(12)));
            float yaw = Helm.yawTo(prey.getX() - at.x, prey.getZ() - at.z);
            BlockPos pos = BlockPos.containing(at.x, water, at.z);
            if (!Helm.fits(chart, hull, at.x, at.z, yaw) || !chart.open(at.x, at.z, hull.half() + 6) || !level.isPositionEntityTicking(pos) || !level.getBiome(pos).is(BiomeTags.IS_OCEAN)) continue;
            if (Config.AVOID_CLAIMS.get() && (Claims.isClaimed(level, pos) || Claims.isClaimed(level, prey.blockPosition()))) continue;
            if (level.getNearestPlayer(at.x, water, at.z, far * 0.75, false) != null) continue;
            PirateShip out = PirateShip.launch(level, profile, id, at.x, water + 1, at.z, yaw, climateIndex(climate(level, pos)));
            if (out == null) return null;
            out.hunt(prey);
            for (ServerPlayer sailor : PirateShip.sailors(prey)) Rest.of(level).rest(sailor, level, "", Config.COOLDOWN_MINUTES.get());
            return out;
        }
        return null;
    }

    public static String climate(ServerLevel level, BlockPos pos) {
        String biome = level.getBiome(pos).unwrapKey().map(key -> key.location().getPath()).orElse("");
        return biome.contains("frozen") || biome.contains("cold") ? "cold" : biome.contains("warm") ? "warm" : "temperate";
    }

    public static int climateIndex(String climate) {
        return climate.equals("cold") ? Pirate.COLD : climate.equals("warm") ? Pirate.WARM : Pirate.TEMPERATE;
    }

    /** 해적을 만난 사람이 언제까지 쉬는지 */
    static final class Rest extends SavedData {
        private final Map<String, Long> until = new HashMap<>();

        static Rest of(ServerLevel level) {
            return level.getServer().overworld().getDataStorage().computeIfAbsent(new Factory<>(Rest::new, Rest::load), "notsofriendlyships");
        }

        static Rest load(CompoundTag tag, HolderLookup.Provider registries) {
            Rest out = new Rest();
            for (String key : tag.getAllKeys()) out.until.put(key, tag.getLong(key));
            return out;
        }

        boolean isResting(ServerPlayer player, ServerLevel level, String kind) {
            return level.getServer().overworld().getGameTime() < until.getOrDefault(kind + player.getUUID(), 0L);
        }

        void rest(ServerPlayer player, ServerLevel level, String kind, int minutes) {
            long now = level.getServer().overworld().getGameTime();
            until.values().removeIf(end -> end <= now);
            until.put(kind + player.getUUID(), now + minutes * 1200L);
            setDirty();
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            until.forEach((id, end) -> tag.putLong(id, end));
            return tag;
        }
    }

    private Encounters() {
    }
}
