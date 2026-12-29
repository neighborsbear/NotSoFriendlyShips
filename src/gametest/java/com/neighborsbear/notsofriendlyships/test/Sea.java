package com.neighborsbear.notsofriendlyships.test;

import com.mojang.authlib.GameProfile;
import com.neighborsbear.notsofriendlyships.sail.Helm;
import com.neighborsbear.notsofriendlyships.ship.CrewProfile;
import com.neighborsbear.notsofriendlyships.ship.PirateShip;
import com.talhanation.smallships.api.ShipBridge;
import com.talhanation.smallships.api.ShipRegistry;
import com.talhanation.smallships.world.entity.ship.Ship;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/** 시험용 바다 하나. 시험마다 멀리 떨어진 하늘에 따로 만든다. */
final class Sea {
    static final int WATER = 100, DEPTH = 8;
    final GameTestHelper helper;
    final ServerLevel level;
    final int x, z;
    final List<ServerPlayer> players = new ArrayList<>();

    Sea(GameTestHelper helper, int slot, int half) {
        this.helper = helper;
        this.level = helper.getLevel();
        this.x = 4000 + slot * 1024;
        this.z = 4000;
        BlockState water = Blocks.WATER.defaultBlockState(), stone = Blocks.STONE.defaultBlockState();
        int r = half >> 4;
        for (int cx = -r; cx < r; cx++) for (int cz = -r; cz < r; cz++) {
            level.setChunkForced((x >> 4) + cx, (z >> 4) + cz, true);
            LevelChunk chunk = level.getChunk((x >> 4) + cx, (z >> 4) + cz);
            boolean wx = cx == -r || cx == r - 1, wz = cz == -r || cz == r - 1;
            for (int y = WATER - DEPTH; y <= WATER; y++) {
                var section = chunk.getSection(chunk.getSectionIndex(y));
                for (int i = 0; i < 16; i++) for (int j = 0; j < 16; j++) section.setBlockState(i, y & 15, j, wx || wz || y == WATER - DEPTH ? stone : water, false);
            }
            Heightmap.primeHeightmaps(chunk, EnumSet.allOf(Heightmap.Types.class));
        }
    }

    /** 가운데를 기준으로 한 네모난 섬 */
    void island(int x0, int z0, int x1, int z1) {
        for (int i = x0; i <= x1; i++) for (int j = z0; j <= z1; j++) for (int y = WATER - DEPTH; y <= WATER + 1; y++)
            level.setBlock(new BlockPos(x + i, y, z + j), Blocks.STONE.defaultBlockState(), 2);
    }

    Vec3 at(double dx, double dz) {
        return new Vec3(x + dx, WATER + 1, z + dz);
    }

    Ship ship(String id, double dx, double dz, float yaw) {
        Vec3 at = at(dx, dz);
        Ship ship = ShipRegistry.get(ResourceLocation.parse(id)).summon(level, at.x, at.y, at.z);
        ship.setYRot(yaw);
        level.addFreshEntity(ship);
        return ship;
    }

    ServerPlayer sailor(Ship ship) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "sailor" + level.random.nextInt(100000)), false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.teleportTo(level, ship.getX(), ship.getY() + 1, ship.getZ(), 0, 0);
        player.startRiding(ship, true);
        players.add(player);
        return player;
    }

    PirateShip pirates(String crew, String ship, double dx, double dz, float yaw) {
        Vec3 at = at(dx, dz);
        return PirateShip.launch(level, profile(crew), ResourceLocation.parse(ship), at.x, at.y, at.z, yaw, 0);
    }

    static CrewProfile profile(String id) {
        return CrewProfile.all().get(ResourceLocation.fromNamespaceAndPath("notsofriendlyships", id));
    }

    /** 사람의 배는 그 사람의 클라이언트가 옮기므로 시험에서는 대신 옮겨 준다 */
    static void drive(Ship ship, int sail, boolean left, boolean right) {
        int now = ShipBridge.getSailState(ship);
        if (now == 0 && sail > 0 || now > 0 && sail == 0) ShipBridge.pressSailKey(ship);
        ShipBridge.pressKeys(ship, now > 0 && now < sail, false, left, right);
        Vec3 to = ShipBridge.sweep(ship, Helm.heading(ship.getYRot()).scale(ship.getSpeed()));
        ship.setPos(ship.position().add(to));
    }

    void heal() {
        players.forEach(LivingEntity::removeAllEffects);
        players.forEach(p -> p.setHealth(p.getMaxHealth()));
    }

    void close() {
        for (ServerPlayer player : players) level.getServer().getPlayerList().remove(player);
        level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new net.minecraft.world.phys.AABB(x - 512, 0, z - 512, x + 512, 300, z + 512), e -> !(e instanceof ServerPlayer)).forEach(net.minecraft.world.entity.Entity::discard);
    }
}
