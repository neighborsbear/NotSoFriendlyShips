package com.neighborsbear.notsofriendlyships.test;

import com.neighborsbear.notsofriendlyships.NotSoFriendlyShips;
import com.neighborsbear.notsofriendlyships.sail.Helm;
import com.neighborsbear.notsofriendlyships.ship.CrewProfile;
import com.neighborsbear.notsofriendlyships.ship.Fleet;
import com.neighborsbear.notsofriendlyships.ship.PirateShip;
import com.talhanation.smallships.api.ShipBridge;
import com.talhanation.smallships.api.ShipRegistry;
import com.talhanation.smallships.world.entity.ship.Ship;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** runPhotos로 켜면 바다 월드를 만들어 배와 선원, 싸움을 사진으로 찍고 끝낸다. */
@EventBusSubscriber(modid = NotSoFriendlyShips.ID, value = Dist.CLIENT)
public final class Photographer {
    private record Step(int ticks, Runnable run) {}

    private static final boolean ON = Boolean.getBoolean("notsofriendlyships.photos");
    private static final String ONLY = System.getProperty("notsofriendlyships.photos.only", "all");
    private static final int SEA = -12;
    private static final List<Step> STEPS = new ArrayList<>();
    private static boolean created, planned;
    private static int wait, next;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!ON) return;
        if (!created) {
            if (mc.screen instanceof TitleScreen) {
                created = true;
                createWorld(mc);
            }
            return;
        }
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) return;
        if (!planned) {
            planned = true;
            plan();
            wait = 40;
        }
        if (--wait > 0) return;
        if (next >= STEPS.size()) {
            mc.stop();
            return;
        }
        Step step = STEPS.get(next++);
        step.run.run();
        wait = step.ticks;
    }

    private static void createWorld(Minecraft mc) {
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        LevelSettings settings = new LevelSettings("photos", GameType.SPECTATOR, false, Difficulty.NORMAL, true, rules, WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel("photos-" + System.currentTimeMillis(), settings, new WorldOptions(1, false, false), access -> {
            var flat = new FlatLevelGeneratorSettings(Optional.empty(), access.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.OCEAN), List.of());
            flat.getLayersInfo().add(new FlatLayerInfo(38, Blocks.STONE));
            flat.getLayersInfo().add(new FlatLayerInfo(2, Blocks.SAND));
            flat.getLayersInfo().add(new FlatLayerInfo(13, Blocks.WATER));
            flat.updateLayers();
            return access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions()
                    .replaceOverworldGenerator(access, new FlatLevelSource(flat));
        }, mc.screen);
    }

    private static void server(java.util.function.Consumer<ServerLevel> job) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> job.accept(server.overworld()));
    }

    private static ServerPlayer me(ServerLevel level) {
        return level.getServer().getPlayerList().getPlayers().get(0);
    }

    /** 카메라가 x, y, z에 오게 한다 */
    private static void look(double x, double y, double z, double tx, double ty, double tz) {
        server(level -> {
            Vec3 d = new Vec3(tx - x, ty - y, tz - z);
            me(level).setGameMode(GameType.SPECTATOR);
            me(level).teleportTo(level, x, y - 1.62, z, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
        });
    }

    private static void shoot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), text -> {});
    }

    private static void add(int wait, Runnable run) {
        STEPS.add(new Step(wait, run));
    }

    private static boolean wants(String part) {
        return ONLY.equals("all") && !part.equals("logo") || ONLY.equals(part);
    }

    private static void plan() {
        add(20, () -> {
            Minecraft.getInstance().options.hideGui = true;
            Minecraft.getInstance().options.renderDistance().set(12);
            server(level -> level.setDayTime(3000));
        });
        if (wants("crews")) crews();
        if (wants("fight")) fight("fight", "toll_takers", "smallships:caravel", true);
        if (wants("board")) fight("board", "reavers", "smallships:brigg", false);
        if (wants("meet")) meet();
        if (wants("logo")) logo();
    }

    /** 배마다 옆모습과 갑판을 찍는다. 배는 움직이지 않는다. */
    private static void crews() {
        int[] n = {0};
        String[] seen = {"drifters/smallships:cog/0", "toll_takers/smallships:caravel/1", "sun_bleached/smallships:dhow/2", "frost_wake/smallships:drakkar/1", "storm_chasers/smallships:galleon/0", "old_admiral/shipwright:ship_of_the_line/2", "gilded/shipwright:treasure_ship/0"};
        for (String line : seen) {
            String[] part = line.split("/");
            double x = 1000 + n[0]++ * 200, size = n[0] < 6 ? 14 : n[0] < 7 ? 26 : 40;
            PirateShip[] on = new PirateShip[1];
            add(50, () -> look(x + size, SEA + size * 0.5, -size * 0.6, x, SEA + 3, 0));
            add(30, () -> server(level -> {
                on[0] = PirateShip.launch(level, Sea.profile(part[0]), ResourceLocation.parse(part[1]), x, SEA + 1, 0, 0, Integer.parseInt(part[2]));
                Fleet.of(level).ships().remove(on[0]);
            }));
            add(4, () -> shoot("crew_" + part[0] + "_side"));
            add(14, () -> {
                Mob captain = on[0].captain();
                Vec3 at = captain.position();
                look(at.x + 2.2, at.y + 2.2, at.z + 3, at.x, at.y + 1.2, at.z);
            });
            add(4, () -> shoot("crew_" + part[0] + "_captain"));
            add(14, () -> {
                Mob mate = on[0].crew().stream().filter(mob -> mob != on[0].captain()).max(Comparator.comparingDouble(mob -> mob.distanceToSqr(on[0].captain()))).orElseThrow();
                Vec3 at = mate.position();
                look(at.x - 2.8, at.y + 2.4, at.z + 3.2, at.x, at.y + 1, at.z);
            });
            add(4, () -> shoot("crew_" + part[0] + "_deck"));
        }
        // 갑판이 아닌 땅 위의 세 사람
        double x = 600;
        add(40, () -> look(x, SEA + 3.4, 5, x, SEA + 2.2, 0));
        add(20, () -> server(level -> {
            for (int i = -6; i <= 6; i++) for (int j = -3; j <= 3; j++) level.setBlock(net.minecraft.core.BlockPos.containing(x + i, SEA, j), Blocks.SPRUCE_PLANKS.defaultBlockState(), 3);
            for (int i = 0; i < 6; i++) {
                var type = i % 3 == 0 ? com.neighborsbear.notsofriendlyships.Content.CAPTAIN.get() : i % 3 == 1 ? com.neighborsbear.notsofriendlyships.Content.DECKHAND.get() : com.neighborsbear.notsofriendlyships.Content.GUNNER.get();
                Mob mob = type.create(level);
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), net.minecraft.world.entity.MobSpawnType.COMMAND, null);
                ((com.neighborsbear.notsofriendlyships.crew.Pirate) mob).setClimate(i / 2);
                mob.setNoAi(true);
                mob.moveTo(x - 3.75 + i * 1.5, SEA + 1, 0, 0, 0);
                mob.setYBodyRot(0);
                mob.setYHeadRot(0);
                level.addFreshEntity(mob);
            }
        }));
        add(4, () -> shoot("crew_lineup"));
    }

    /** 이 클라이언트의 사람이 코그를 몰고 쫓기는 모습. 화면 글씨도 함께 본다. */
    private static void fight(String name, String crew, String type, boolean run) {
        double x = run ? -4500 : -6000;
        Ship[] mine = new Ship[1];
        PirateShip[] foe = new PirateShip[1];
        add(60, () -> look(x, SEA + 6, 0, x, SEA, 20));
        add(20, () -> server(level -> {
            mine[0] = ShipRegistry.get(ResourceLocation.parse("smallships:cog")).summon(level, x, SEA + 1, 0);
            level.addFreshEntity(mine[0]);
            foe[0] = PirateShip.launch(level, Sea.profile(crew), ResourceLocation.parse(type), x + 60, SEA + 1, 20, 90, 0);
            me(level).setGameMode(GameType.SURVIVAL);
            me(level).startRiding(mine[0], true);
            foe[0].hunt(mine[0]);
        }));
        add(5, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.options.hideGui = false;
            mc.options.setCameraType(run ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
            if (run) server(level -> ShipBridge.pressSailKey(mine[0]));
        });
        for (int t = 0; t < 900; t++) {
            int tick = t;
            add(1, () -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.screen != null) mc.setScreen(null);
                mc.options.keyUp.setDown(run && tick < 60);
                var ship = mc.level.getEntity(foe[0].ship.getId());
                Vec3 eye = mc.player.getEyePosition();
                if (ship != null) {
                    Vec3 d = ship.position().add(0, 3, 0).subtract(eye);
                    mc.player.setYRot(Helm.yawTo(d.x, d.z));
                    mc.player.setXRot((float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())) + 6);
                }
                if (tick % 60 == 59) {
                    shoot(name + "_" + (tick / 60));
                    NotSoFriendlyShips.LOGGER.info("[photo] {} t={} {} far {} my damage {} health {} client at {} server at {}", name, tick, foe[0].mood(), (int) mine[0].distanceTo(foe[0].ship), mine[0].getDamage(), mc.player.getHealth(), mc.player.position(), mine[0].position());
                }
                server(level -> {
                    if (me(level).getHealth() < 8) me(level).setHealth(20);
                });
            });
        }
        add(5, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.options.keyUp.setDown(false);
            mc.options.hideGui = true;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server(level -> foe[0].vanish());
        });
    }

    /** 해적 바다를 지나는 배에게 저절로 해적이 다가오는지 */
    private static void meet() {
        Ship[] mine = new Ship[1];
        double[] at = new double[2];
        add(10, () -> server(level -> {
            var spot = com.neighborsbear.notsofriendlyships.sea.PirateWaters.nearest(level, 5000, 5000, 6);
            at[0] = spot.x;
            at[1] = spot.y;
            com.neighborsbear.notsofriendlyships.Config.CHANCE.set(1.0);
        }));
        add(120, () -> look(at[0], SEA + 6, at[1], at[0], SEA, at[1] + 20));
        add(10, () -> server(level -> {
            mine[0] = ShipRegistry.get(ResourceLocation.parse("smallships:brigg")).summon(level, at[0], SEA + 1, at[1]);
            level.addFreshEntity(mine[0]);
            me(level).setGameMode(GameType.SURVIVAL);
            me(level).startRiding(mine[0], true);
            ShipBridge.pressSailKey(mine[0]);
        }));
        for (int t = 0; t < 60; t++) {
            int second = t;
            add(20, () -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.screen != null) mc.setScreen(null);
                mc.options.keyUp.setDown(second < 6);
                var ships = Fleet.of(mc.getSingleplayerServer().overworld()).ships();
                if (second % 4 == 0) NotSoFriendlyShips.LOGGER.info("[photo] meet {}s ships {} {}", second, ships.size(), ships.stream().map(s -> s.mood() + " far " + (int) s.ship.distanceTo(mine[0]) + " aboard " + s.ship.getPassengers().size()).toList());
            });
        }
    }

    /** 로고에 쓸 장면: 검은 돛의 해적선이 작은 배를 쫓는다 */
    private static void logo() {
        double x = 6000;
        PirateShip[] foe = new PirateShip[1];
        add(60, () -> look(x, SEA + 20, -20, x, SEA, 10));
        add(60, () -> server(level -> {
            level.setDayTime(2500);
            foe[0] = PirateShip.launch(level, Sea.profile("toll_takers"), ResourceLocation.parse("smallships:galleon"), x, SEA + 1, 0, 0, 0);
            Fleet.of(level).ships().remove(foe[0]);
            Ship small = ShipRegistry.get(ResourceLocation.parse("smallships:cog")).summon(level, x - 9, SEA + 1, 20);
            small.setYRot(25);
            level.addFreshEntity(small);
        }));
        double[][] eyes = {{11, 4, 16, 0, 4, 1}, {10, 3, 15, 0, 3.5, 0}, {8, 2, 16, 0, 3, 0}};
        for (int i = 0; i < eyes.length; i++) {
            int index = i;
            double[] e = eyes[i];
            add(100, () -> look(x + e[0], SEA + e[1], e[2], x + e[3], SEA + e[4], e[5]));
            add(4, () -> {
                for (var entity : Minecraft.getInstance().level.entitiesForRendering()) if (entity instanceof Ship ship) ship.setData(Ship.SAIL_STATE, (byte) 4);
                server(level -> {
                    for (boolean side : new boolean[]{true, false}) {
                        ShipBridge.setBroadsideAim(foe[0].ship, side, 5, 0);
                        ShipBridge.fireBroadside(foe[0].ship, foe[0].captain(), side);
                    }
                });
            });
            add(4, () -> shoot("logo_" + index));
        }
    }
}
