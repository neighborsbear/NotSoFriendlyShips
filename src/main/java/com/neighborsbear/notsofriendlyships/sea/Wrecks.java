package com.neighborsbear.notsofriendlyships.sea;

import com.neighborsbear.notsofriendlyships.Config;
import com.neighborsbear.notsofriendlyships.ship.PirateMark;
import com.neighborsbear.notsofriendlyships.ship.PirateShip;
import com.talhanation.smallships.api.ShipBridge;
import com.talhanation.smallships.world.entity.ship.Ship;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** 가라앉은 배. 마지막에 탔던 사람에게 자리를 알려 주고, 가까이 가면 물 위로 거품이 올라온다. */
public final class Wrecks {
    private static final String SAILORS = "NotSoFriendlySailors";
    private static final int BUBBLES_SEEN = 96;

    /** 이 배가 가라앉으면 알려 줄 사람들을 배에 적어 둔다 */
    public static void crew(Ship ship, Collection<UUID> sailors) {
        ListTag list = new ListTag();
        sailors.forEach(id -> list.add(NbtUtils.createUUID(id)));
        ship.getPersistentData().put(SAILORS, list);
    }

    private static List<UUID> crew(Ship ship) {
        List<UUID> out = new ArrayList<>();
        for (Tag tag : ship.getPersistentData().getList(SAILORS, Tag.TAG_INT_ARRAY)) out.add(NbtUtils.loadUUID(tag));
        return out;
    }

    /** 배가 막 바닥으로 내려가기 시작했다 */
    public static void sunk(Ship ship) {
        if (!(ship.level() instanceof ServerLevel level) || !Config.TELL_WRECKS.get() || isBare(ship)) return;
        boolean pirates = PirateMark.of(ship) != PirateMark.NONE;
        // 이름을 지어 주지 않은 배에는 Small Ships가 종류를 이름으로 붙인다
        String own = ship.hasCustomName() ? ship.getCustomName().getString(32) : "", kind = BuiltInRegistries.ENTITY_TYPE.getKey(ship.getType()).getPath();
        String name = pirates || own.isBlank() || own.equalsIgnoreCase(kind) ? null : own;
        Logbook.of(level.getServer()).wreck(level, ship.getUUID(), ship.blockPosition(), crew(ship), name, pirates);
    }

    /** 건질 것이 하나도 없는 배 */
    private static boolean isBare(Ship ship) {
        return !(ship instanceof Container hold && !hold.isEmpty()) && ShipBridge.getCannons(ship).isEmpty();
    }

    @SubscribeEvent
    public static void tick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Ship ship) || !(ship.level() instanceof ServerLevel level) || ship.tickCount % 10 != 0) return;
        if (!ship.isSunken()) {
            if (ship.tickCount % 20 != 0 || ship.isSinking() || PirateMark.of(ship) == PirateMark.ACTIVE) return;
            List<ServerPlayer> sailors = PirateShip.sailors(ship);
            if (!sailors.isEmpty()) crew(ship, sailors.stream().map(Entity::getUUID).toList());
            return;
        }
        if (ship.tickCount % 20 == 0) {
            if (PirateMark.of(ship) == PirateMark.ACTIVE) Depths.watch(level, ship);
            else Depths.visit(level, ship);
        }
        if (!Config.TELL_WRECKS.get()) return;
        if (isBare(ship)) {
            if (ship.tickCount % 100 == 0) Logbook.of(level.getServer()).salvaged(ship.getUUID());
            return;
        }
        BlockPos.MutableBlockPos at = ship.blockPosition().mutable();
        while (at.getY() < level.getMaxBuildHeight() && level.getFluidState(at).is(FluidTags.WATER)) at.move(0, 1, 0);
        if (at.getY() - ship.getY() < 3) return;
        double top = at.getY() - 0.1, wide = ship.getBbWidth() * 0.3;
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(ship.getX(), player.getY(), ship.getZ()) > BUBBLES_SEEN * BUBBLES_SEEN) continue;
            spray(level, player, ParticleTypes.CLOUD, ship, top + 0.1, 3, wide);
            spray(level, player, ParticleTypes.SPLASH, ship, top + 0.2, 24, wide);
            spray(level, player, ParticleTypes.BUBBLE_POP, ship, top + 0.2, 16, wide);
            spray(level, player, ParticleTypes.BUBBLE_COLUMN_UP, ship, top - 3, 16, wide);
        }
    }

    private static void spray(ServerLevel level, ServerPlayer player, ParticleOptions what, Ship ship, double y, int count, double wide) {
        level.sendParticles(player, what, true, ship.getX(), y, ship.getZ(), count, wide, 0.05, wide, 0.02);
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof Ship ship && ship.level() instanceof ServerLevel level && ship.isSunken() && ship.getRemovalReason() != null && ship.getRemovalReason().shouldDestroy())
            Logbook.of(level.getServer()).salvaged(ship.getUUID());
    }

    @SubscribeEvent
    public static void server(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 40 == 0) Logbook.tick(event.getServer());
    }

    private Wrecks() {
    }
}
