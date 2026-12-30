package com.neighborsbear.notsofriendlyships.test;

import com.neighborsbear.notsofriendlyships.Content;
import com.neighborsbear.notsofriendlyships.NotSoFriendlyShips;
import com.neighborsbear.notsofriendlyships.crew.Foundered;
import com.neighborsbear.notsofriendlyships.sail.Helm;
import com.neighborsbear.notsofriendlyships.ship.CrewProfile;
import com.neighborsbear.notsofriendlyships.ship.Fleet;
import com.neighborsbear.notsofriendlyships.ship.PirateShip;
import com.neighborsbear.notsofriendlyships.world.FathomPalace;
import com.neighborsbear.notsofriendlyships.world.FathomPalacePiece;
import com.talhanation.smallships.api.ShipBridge;
import com.talhanation.smallships.api.ShipRegistry;
import com.talhanation.smallships.world.entity.ship.Ship;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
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
    /** 왕궁 사진의 물 위. 왕궁 바닥 위로 44층 물이 있다. */
    private static final int DEEP_SEA = 12;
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
            // 왕궁 사진은 깊은 바다에서 찍는다. 돌 30층과 모래 2층 위로 물이 차 있고, 물 위는 얕은 쪽 SEA, 깊은 쪽 DEEP_SEA다.
            boolean deep = ONLY.equals("palace");
            flat.getLayersInfo().add(new FlatLayerInfo(deep ? 30 : 38, Blocks.STONE));
            flat.getLayersInfo().add(new FlatLayerInfo(2, Blocks.SAND));
            flat.getLayersInfo().add(new FlatLayerInfo(deep ? 45 : 13, Blocks.WATER));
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
        return ONLY.equals("all") && !part.matches("logo|guide|wreck|deep|palace") || ONLY.equals(part);
    }

    private static void plan() {
        if (wants("wreck")) wreck();
        if (wants("deep")) deep();
        if (wants("palace")) palace();
        add(20, () -> {
            Minecraft.getInstance().options.hideGui = true;
            Minecraft.getInstance().options.renderDistance().set(12);
            server(level -> level.setDayTime(3000));
        });
        if (wants("crews")) crews();
        if (wants("fight")) fight("fight", "toll_takers", "smallships:caravel", true);
        if (wants("board")) fight("board", "reavers", "smallships:brigg", false);
        if (wants("meet")) meet();
        if (wants("guide")) guide();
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

    /** 설명서에 넣을 장면. 실제 무리의 모습은 숨기고 검은 돛의 평범한 해적으로 찍는다. */
    private static CrewProfile plain(boolean mercy) {
        CrewProfile base = Sea.profile("toll_takers");
        var look = new CrewProfile.Look(java.util.Optional.empty(), net.minecraft.world.item.DyeColor.BLACK, net.minecraft.world.item.DyeColor.BLACK, net.minecraft.world.item.DyeColor.WHITE, "dark_oak");
        return new CrewProfile(1, base.ships(), base.when(), look, base.crew(), base.guns(), new CrewProfile.Manner(26, 2, 1, mercy), base.cargo());
    }

    private static void aimAt(Vec3 to, float down) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 d = to.subtract(mc.player.getEyePosition());
        mc.player.setYRot(Helm.yawTo(d.x, d.z));
        mc.player.setXRot((float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())) + down);
    }

    private static void scene(String name, String mine, String type, boolean mercy, double dx, double dz, float yaw, boolean sail, boolean hunt, float down, int ticks, int every) {
        double x = 9000 + Math.floorMod(name.hashCode(), 50) * 600;
        Ship[] ship = new Ship[1];
        PirateShip[] foe = new PirateShip[1];
        add(60, () -> look(x, SEA + 6, 0, x, SEA, 20));
        add(8, () -> server(level -> {
            ship[0] = ShipRegistry.get(ResourceLocation.parse(mine)).summon(level, x, SEA + 1, 0);
            level.addFreshEntity(ship[0]);
            foe[0] = PirateShip.launch(level, plain(mercy), ResourceLocation.parse(type), x + dx, SEA + 1, dz, yaw, 0);
            me(level).setGameMode(GameType.SURVIVAL);
            me(level).startRiding(ship[0], true);
            if (hunt) foe[0].hunt(ship[0]);
            if (sail && ship[0] instanceof com.talhanation.smallships.world.entity.ship.abilities.Sailable) ShipBridge.pressSailKey(ship[0]);
        }));
        add(2, () -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK));
        for (int t = 0; t < ticks; t++) {
            int tick = t;
            add(1, () -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.screen != null) mc.setScreen(null);
                mc.options.keyUp.setDown(sail && tick < 60);
                aimAt(foe[0].ship.position().add(0, 3, 0), down);
                if (name.equals("far")) mc.player.setYRot(mc.player.getYRot() + 18);
                if (tick % every == every - 1) {
                    shoot("g_" + name + "_" + tick / every);
                    var seen = mc.level.getEntity(foe[0].ship.getId());
                    NotSoFriendlyShips.LOGGER.info("[photo] {} {} {} far {} drawn {} yaws {}", name, tick / every, foe[0].mood(), (int) foe[0].ship.distanceTo(ship[0]), seen != null && seen.shouldRenderAtSqrDistance(seen.distanceToSqr(mc.gameRenderer.getMainCamera().getPosition())), (int) foe[0].ship.getYRot() + " " + foe[0].ship.position().subtract(ship[0].position()) + " dmg " + ship[0].getDamage());
                }
                // 포를 막 쏜 순간
                if (name.equals("chase") && !mc.level.getEntitiesOfClass(com.talhanation.smallships.world.entity.projectile.AbstractCannonBall.class, foe[0].ship.getBoundingBox().inflate(40)).isEmpty()) shoot("g_smoke_" + tick);
                server(level -> me(level).setHealth(20));
            });
        }
        add(4, () -> {
            Minecraft.getInstance().options.keyUp.setDown(false);
            Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
            server(level -> foe[0].vanish());
        });
    }

    private static void guide() {
        scene("far", "smallships:cog", "smallships:caravel", true, 100, 30, 110, true, true, 4, 80, 10);
        scene("chase", "smallships:cog", "smallships:galleon", true, 45, 20, 60, true, true, 5, 800, 100);
        scene("board", "smallships:brigg", "smallships:brigg", false, 40, 0, 90, false, true, 12, 300, 15);
        scene("row", "shipwright:rowboat", "smallships:caravel", true, 34, 24, 0, true, false, 5, 120, 15);
        double x = 40000;
        add(40, () -> look(x, SEA + 2.9, 3.4, x, SEA + 2.1, 0));
        add(20, () -> server(level -> {
            for (int i = -8; i <= 8; i++) for (int j = -8; j <= 3; j++) level.setBlock(net.minecraft.core.BlockPos.containing(x + i, SEA, j), Blocks.SPRUCE_PLANKS.defaultBlockState(), 3);
            for (int i = 0; i < 4; i++) {
                Mob mob = (i % 2 == 0 ? com.neighborsbear.notsofriendlyships.Content.DECKHAND.get() : com.neighborsbear.notsofriendlyships.Content.GUNNER.get()).create(level);
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), net.minecraft.world.entity.MobSpawnType.COMMAND, null);
                mob.setNoAi(true);
                mob.moveTo(x - 1.8 + i * 1.2, SEA + 1, 0, 0, 0);
                mob.setYBodyRot(0);
                mob.setYHeadRot(0);
                level.addFreshEntity(mob);
            }
        }));
        add(4, () -> shoot("g_crew"));
        // 이긴 배의 갑판에 선 사람
        PirateShip[] foe = new PirateShip[1];
        double z = 400;
        add(60, () -> look(x + 14, SEA + 9, z - 12, x, SEA + 3, z));
        add(20, () -> server(level -> {
            foe[0] = PirateShip.launch(level, plain(true), ResourceLocation.parse("smallships:brigg"), x, SEA + 1, z, 0, 0);
            Ship mine = ShipRegistry.get(ResourceLocation.parse("smallships:cog")).summon(level, x - 9, SEA + 1, z + 2);
            level.addFreshEntity(mine);
        }));
        add(40, () -> server(level -> List.copyOf(foe[0].crew()).forEach(net.minecraft.world.entity.LivingEntity::discard)));
        add(20, () -> server(level -> {
            me(level).setGameMode(GameType.SURVIVAL);
            me(level).startRiding(foe[0].ship, true);
        }));
        add(4, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.player.setYRot(130);
            mc.player.setXRot(18);
            NotSoFriendlyShips.LOGGER.info("[photo] prize {} riding {}", com.neighborsbear.notsofriendlyships.ship.PirateMark.of(foe[0].ship), mc.player.getVehicle());
        });
        add(4, () -> shoot("g_prize"));
        settings();
        add(10, () -> press(Minecraft.getInstance().screen, "편집"));
        add(4, () -> shoot("g_config_meet"));
    }

    /** 가라앉은 배와 물 위의 거품, 지도책의 표시 */
    private static void wreck() {
        double[] at = new double[2];
        Ship[] ship = new Ship[1];
        add(20, () -> server(level -> {
            var found = com.neighborsbear.notsofriendlyships.sea.PirateWaters.nearest(level, 0, 0, 8);
            at[0] = found.x;
            at[1] = found.y;
        }));
        add(80, () -> look(at[0], SEA + 8, at[1] - 16, at[0], SEA, at[1]));
        add(40, () -> server(level -> {
            for (int i = -14; i <= 14; i++) for (int j = -9; j <= 9; j++) for (int y = SEA - 12; y <= SEA + 1; y++)
                if (i * i / 196.0 + j * j / 81.0 < 1 - Math.max(0, y - SEA) * 0.3) level.setBlock(net.minecraft.core.BlockPos.containing(at[0] + 36 + i, y, at[1] + 20 + j), (y > SEA ? Blocks.GRASS_BLOCK : Blocks.SAND).defaultBlockState(), 2);
            ship[0] = ShipRegistry.get(ResourceLocation.parse("smallships:cog")).summon(level, at[0], SEA + 1, at[1]);
            level.addFreshEntity(ship[0]);
            ((com.talhanation.smallships.world.entity.ship.ContainerShip) ship[0]).setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD, 9));
            var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("map_atlases:atlas"));
            if (item != net.minecraft.world.item.Items.AIR) me(level).getInventory().setItem(0, new net.minecraft.world.item.ItemStack(item));
            me(level).setGameMode(GameType.SURVIVAL);
            me(level).startRiding(ship[0], true);
            var book = com.neighborsbear.notsofriendlyships.sea.Logbook.of(level.getServer());
            book.met(level, ship[0].blockPosition().offset(-34, 0, -22), List.of(me(level).getUUID()));
        }));
        add(400, () -> server(level -> {
            ship[0].startSinking();
            me(level).addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING, 9999));
        }));
        add(30, () -> look(at[0] + 4, SEA + 5, at[1] - 13, at[0], SEA, at[1]));
        for (int i = 0; i < 4; i++) {
            int n = i;
            add(7, () -> {
                shoot("w_bubbles_" + n);
                NotSoFriendlyShips.LOGGER.info("[photo] particles {} wreck {} {}", Minecraft.getInstance().particleEngine.countParticles(), ship[0].position(), ship[0].isSunken());
            });
        }
        add(40, () -> look(at[0] + 7, SEA - 5, at[1] - 9, at[0], SEA - 9, at[1]));
        add(4, () -> shoot("w_deep"));
        add(20, () -> server(level -> {
            me(level).teleportTo(at[0] + 28, SEA + 3, at[1] + 18);
            me(level).setGameMode(GameType.SURVIVAL);
        }));
        add(60, () -> Minecraft.getInstance().player.setYRot(120));
        add(4, () -> shoot("w_beam"));
        add(60, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.player.getInventory().selected = 0;
            mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
        });
        add(4, () -> shoot("w_map"));
        add(10, () -> {
            Minecraft.getInstance().setScreen(new net.minecraft.client.gui.screens.ChatScreen(""));
            Minecraft.getInstance().player.connection.sendCommand("notsofriendlyships logbook");
        });
        add(4, () -> shoot("w_log"));
        settings();
    }

    private static void settings() {
        add(20, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            var config = net.neoforged.fml.config.ModConfigs.getFileMap().get("notsofriendlyships-server.toml");
            mc.setScreen(new net.neoforged.neoforge.client.gui.ConfigurationScreen.ConfigurationSectionScreen(null, net.neoforged.fml.config.ModConfig.Type.SERVER, config, net.minecraft.network.chat.Component.literal("Not So Friendly Ships")));
        });
        add(4, () -> shoot("g_config"));
    }

    /** 물에 잠긴 선원의 모습과 바다 밑 싸움. 선장은 찍지 않는다. */
    private static void deep() {
        double x = 50000;
        add(40, () -> look(x, SEA + 2.9, 3.4, x, SEA + 2.1, 0));
        add(20, () -> server(level -> {
            level.setDayTime(5000);
            for (int i = -8; i <= 8; i++) for (int j = -8; j <= 3; j++) level.setBlock(net.minecraft.core.BlockPos.containing(x + i, SEA, j), Blocks.SPRUCE_PLANKS.defaultBlockState(), 3);
            // 드라운드가 햇볕에 타지 않게 위에 지붕을 씌운다
            for (int i = -5; i <= 5; i++) for (int j = -3; j <= 3; j++) level.setBlock(net.minecraft.core.BlockPos.containing(x + i, SEA + 6, j), Blocks.SPRUCE_PLANKS.defaultBlockState(), 3);
            for (int i = 0; i < 4; i++) {
                // 네 번째 자리는 파운더드이다
                Mob mob = i == 3 ? com.neighborsbear.notsofriendlyships.Content.FOUNDERED.get().create(level) : (i % 2 == 0 ? com.neighborsbear.notsofriendlyships.Content.DECKHAND.get() : com.neighborsbear.notsofriendlyships.Content.GUNNER.get()).create(level);
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), net.minecraft.world.entity.MobSpawnType.COMMAND, null);
                if (mob instanceof com.neighborsbear.notsofriendlyships.crew.Pirate pirate) pirate.setClimate(com.neighborsbear.notsofriendlyships.crew.Pirate.DROWNED);
                mob.setNoAi(true);
                mob.moveTo(x - 1.8 + i * 1.2, SEA + 1, 0, 0, 0);
                mob.setYBodyRot(0);
                mob.setYHeadRot(0);
                level.addFreshEntity(mob);
            }
        }));
        add(60, () -> {});
        // 지붕 그림자가 지기 전에 붙은 불을 끈다
        add(20, () -> server(level -> level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(x - 5, SEA, -3, x + 5, SEA + 5, 3)).forEach(net.minecraft.world.entity.Entity::clearFire)));
        add(4, () -> shoot("d_crew"));
        // 뒤로 돌아선 모습
        add(4, () -> server(level -> {
            for (Mob mob : level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(x - 5, SEA, -3, x + 5, SEA + 5, 3))) {
                mob.setYBodyRot(145);
                mob.setYHeadRot(145);
                mob.setYRot(145);
            }
        }));
        add(20, () -> {});
        add(4, () -> shoot("d_side"));
        // 포수 자리에 바닐라 드라운드를 세워 견준다
        add(20, () -> server(level -> {
            for (Mob mob : level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(x - 5, SEA, -3, x + 5, SEA + 5, 3))) {
                if (!(mob instanceof com.neighborsbear.notsofriendlyships.crew.Gunner)) continue;
                Mob plain = net.minecraft.world.entity.EntityType.DROWNED.create(level);
                plain.setNoAi(true);
                plain.moveTo(mob.getX(), mob.getY(), mob.getZ(), 0, 0);
                plain.setYBodyRot(0);
                plain.setYHeadRot(0);
                mob.discard();
                level.addFreshEntity(plain);
            }
        }));
        add(20, () -> {});
        add(4, () -> shoot("d_compare"));
        double z = 400;
        add(60, () -> look(x + 11, SEA - 5, z - 11, x, SEA - 9, z));
        add(60, () -> server(level -> {
            CrewProfile base = plain(true);
            var crew = new CrewProfile.Crew("entity.notsofriendlyships.pirate_deckhand", net.minecraft.world.item.Items.IRON_SWORD, 5, 3, true);
            Ship wreck = com.neighborsbear.notsofriendlyships.sea.Depths.lay(level, new CrewProfile(1, List.of(ResourceLocation.parse("smallships:brigg")), base.when(), base.look(), crew, base.guns(), base.manner(), base.cargo()), x, z);
            level.getEntitiesOfClass(com.neighborsbear.notsofriendlyships.crew.Captain.class, wreck.getBoundingBox().inflate(30)).forEach(net.minecraft.world.entity.Entity::discard);
            me(level).addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING, 9999, 0, false, false, false));
            me(level).addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 9999, 0, false, false, false));
        }));
        add(4, () -> shoot("d_guard"));
        add(1, () -> server(level -> {
            me(level).setGameMode(GameType.SURVIVAL);
            me(level).getInventory().clearContent();
            me(level).teleportTo(level, x + 9, SEA - 9, z - 9, 45, 0);
        }));
        add(1, () -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK));
        for (int t = 0; t < 160; t++) {
            int tick = t;
            add(1, () -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.screen != null) mc.setScreen(null);
                var near = mc.level.getEntitiesOfClass(Mob.class, mc.player.getBoundingBox().inflate(30), m -> m instanceof com.neighborsbear.notsofriendlyships.crew.Pirate);
                near.stream().min(Comparator.comparingDouble(m -> m.distanceToSqr(mc.player))).ifPresent(m -> aimAt(m.getEyePosition(), 6));
                if (tick % 16 == 15) shoot("d_fight_" + tick / 16);
                server(level -> me(level).setHealth(20));
            });
        }
        add(2, () -> server(level -> level.getEntitiesOfClass(Mob.class, me(level).getBoundingBox().inflate(80)).forEach(net.minecraft.world.entity.Entity::discard)));
        add(2, () -> Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON));
        // 해적 바다에 배를 띄워 두면 바닥에 저절로 나타나는지
        double[] at = new double[2];
        add(20, () -> server(level -> {
            var found = com.neighborsbear.notsofriendlyships.sea.PirateWaters.nearest(level, 0, 0, 8);
            at[0] = found.x;
            at[1] = found.y;
            com.neighborsbear.notsofriendlyships.Config.DEEP_CHANCE.set(1.0);
        }));
        add(60, () -> look(at[0], SEA + 8, at[1] - 16, at[0], SEA, at[1]));
        add(460, () -> server(level -> {
            Ship raft = ShipRegistry.get(ResourceLocation.parse("smallships:cog")).summon(level, at[0], SEA + 1, at[1]);
            level.addFreshEntity(raft);
            me(level).setGameMode(GameType.SURVIVAL);
            me(level).startRiding(raft, true);
        }));
        add(20, () -> server(level -> {
            var wrecks = level.getEntitiesOfClass(Ship.class, me(level).getBoundingBox().inflate(120), s -> s.isSunken() && com.neighborsbear.notsofriendlyships.ship.PirateMark.of(s) == com.neighborsbear.notsofriendlyships.ship.PirateMark.ACTIVE);
            NotSoFriendlyShips.LOGGER.info("[photo] me {} riding {} alive {} waters {} time {}", me(level).position(), me(level).getVehicle(), me(level).isAlive(), com.neighborsbear.notsofriendlyships.sea.PirateWaters.contains(level, me(level).getX(), me(level).getZ()), level.getGameTime());
            NotSoFriendlyShips.LOGGER.info("[photo] found below: {} at {} blocks", wrecks.size(), wrecks.stream().map(s -> (int) s.distanceTo(me(level))).toList());
            com.neighborsbear.notsofriendlyships.Config.DEEP_CHANCE.set(0.0);
        }));
    }

    /** 바다 밑에 묻힌 심해 왕궁과 그 안, 파운더드의 활. 밤눈과 물속 숨을 준다. 몹은 움직이지 않는다. */
    private static void palace() {
        double x = 60000, z = 0;
        int floor = DEEP_SEA - 44;
        // 물안개를 걷어 멀리까지 보이게 하고, 청크를 먼저 불러온다
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ViewportEvent.RenderFog event) -> {
            event.setNearPlaneDistance(10);
            event.setFarPlaneDistance(110);
            event.setCanceled(true);
        });
        add(40, () -> look(x + 62, floor + 44, z + 70, x, floor + 8, z));
        add(160, () -> {});
        add(40, () -> server(level -> {
            BlockPos corner = new BlockPos((int) x - FathomPalace.HALF, floor - FathomPalace.FLOOR, (int) z - FathomPalace.HALF);
            for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) {
                var tile = level.getStructureManager().getOrCreate(FathomPalace.tile(i, j));
                BlockPos at = corner.offset(FathomPalace.STARTS[i], 0, FathomPalace.STARTS[j]);
                tile.placeInWorld(level, at, at, FathomPalacePiece.settings(Rotation.NONE, FathomPalace.STARTS[i], FathomPalace.STARTS[j]), level.random, 2);
            }
            me(level).addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 9999, 0, false, false, false));
            me(level).addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 9999, 0, false, false, false));
            level.getEntitiesOfClass(Mob.class, new AABB(x - 60, floor - 30, z - 60, x + 60, floor + 50, z + 60)).forEach(mob -> mob.setNoAi(true));
        }));
        add(30, () -> Minecraft.getInstance().options.hideGui = true);
        // 중심에서의 상대 위치(층은 바닥 기준)로 카메라를 놓고 찍는다
        palaceShot("palace_wide", x, floor, z, 62, 44, 70, 0, 8, 0);
        palaceShot("palace_front", x, floor, z, 0, 8, 52, 0, 8, 0);
        palaceShot("palace_top", x, floor, z, -46, 32, 46, 0, 4, 0);
        palaceShot("palace_hall", x, floor, z, 0, 8, 14, 0, 8, -12);
        palaceShot("palace_wing", x, floor, z, 11, 6, -1, 11, 5, -6);
        palaceShot("palace_up", x, floor, z, 9, 15, -2, 13, 12, -8);
        palaceShot("palace_dome", x, floor, z, 29, 4, 33, 29, 4, 24);
        palaceShot("palace_hoard", x, floor, z, 0, -4, 8, 0, -10, -2);
        palaceShot("palace_under", x, floor, z, 7, -9, 17, -9, -12, 17);
        // 활을 당긴 파운더드를 가까이서 찍는다
        double bx = x + 60, bz = z;
        Foundered[] mob = new Foundered[1];
        add(30, () -> server(level -> {
            mob[0] = Content.FOUNDERED.get().create(level);
            mob[0].moveTo(bx, floor, bz, 0, 0);
            mob[0].finalizeSpawn(level, level.getCurrentDifficultyAt(mob[0].blockPosition()), MobSpawnType.COMMAND, null);
            mob[0].setNoAi(true);
            mob[0].setAggressive(true);
            mob[0].setYBodyRot(0);
            mob[0].setYHeadRot(0);
            level.addFreshEntity(mob[0]);
        }));
        add(30, () -> look(bx, floor + 1.8, bz + 2.0, bx, floor + 1.5, bz));
        add(4, () -> shoot("d_bow"));
        add(2, () -> server(level -> mob[0].discard()));
    }

    /** 왕궁 중심 기준 상대 위치 (cx, cy, cz)에서 (tx, ty, tz)를 보고 찍는다. 청크가 올라올 시간을 준다. */
    private static void palaceShot(String name, double x, int floor, double z, double cx, double cy, double cz, double tx, double ty, double tz) {
        add(30, () -> look(x + cx, floor + cy, z + cz, x + tx, floor + ty, z + tz));
        add(4, () -> shoot(name));
    }

    private static void press(net.minecraft.client.gui.components.events.ContainerEventHandler in, String word) {
        for (var child : in.children()) {
            if (child instanceof net.minecraft.client.gui.components.Button button && button.getMessage().getString().contains(word)) {
                button.onPress();
                return;
            }
            if (child instanceof net.minecraft.client.gui.components.events.ContainerEventHandler more) press(more, word);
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
