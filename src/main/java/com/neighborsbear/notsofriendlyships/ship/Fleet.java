package com.neighborsbear.notsofriendlyships.ship;

import com.neighborsbear.notsofriendlyships.Config;
import com.neighborsbear.notsofriendlyships.crew.Pirate;
import com.neighborsbear.notsofriendlyships.sea.Encounters;
import com.talhanation.smallships.world.entity.ship.Ship;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 한 월드에 떠 있는 해적선들 */
public final class Fleet {
    public static final String BEATEN_AT = "NotSoFriendlyBeatenAt";
    private static final Map<ServerLevel, Fleet> FLEETS = new HashMap<>();
    private final List<PirateShip> ships = new ArrayList<>();

    public static Fleet of(ServerLevel level) {
        return FLEETS.computeIfAbsent(level, key -> new Fleet());
    }

    void add(PirateShip ship) {
        ships.add(ship);
    }

    public List<PirateShip> ships() {
        return ships;
    }

    public static int count() {
        return FLEETS.values().stream().mapToInt(fleet -> fleet.ships.size()).sum();
    }

    public static final class Events {
        @SubscribeEvent
        public static void tick(LevelTickEvent.Post event) {
            if (!(event.getLevel() instanceof ServerLevel level) || !level.tickRateManager().runsNormally()) return;
            Fleet fleet = FLEETS.get(level);
            if (fleet != null) {
                for (PirateShip ship : List.copyOf(fleet.ships)) ship.tick();
                fleet.ships.removeIf(PirateShip::isOver);
            }
            Encounters.tick(level);
        }

        /** 저장된 채 남은 해적은 다시 나타나지 않는다. 이긴 배는 짐과 함께 남는다. */
        @SubscribeEvent
        public static void join(EntityJoinLevelEvent event) {
            if (!event.loadedFromDisk() || event.getLevel().isClientSide()) return;
            if (event.getEntity() instanceof Ship ship && PirateMark.of(ship) == PirateMark.ACTIVE && !ship.isSunken() || event.getEntity() instanceof Pirate pirate && pirate.post().atSea) event.setCanceled(true);
        }

        /** 버려진 해적선은 얼마 뒤 가라앉는다. 바다에 빈 배가 쌓이지 않게 한다. */
        @SubscribeEvent
        public static void abandoned(EntityTickEvent.Post event) {
            if (!(event.getEntity() instanceof Ship ship) || ship.level().isClientSide() || ship.tickCount % 100 != 0 || PirateMark.of(ship) != PirateMark.BEATEN) return;
            if (Config.CAPTURE.get()) {
                if (ship.getDriver() != null) PirateMark.set(ship, PirateMark.NONE);
                else if (ship.isSunken()) return;
            }
            if (ship.isSinking() || ship.isSunken() || PirateMark.of(ship) == PirateMark.NONE) return;
            if (ship.level().getGameTime() - ship.getPersistentData().getLong(BEATEN_AT) > Config.WRECK_MINUTES.get() * 1200L) ship.startSinking();
        }

        @SubscribeEvent
        public static void stopped(ServerStoppedEvent event) {
            FLEETS.clear();
        }
    }

    private Fleet() {
    }
}
