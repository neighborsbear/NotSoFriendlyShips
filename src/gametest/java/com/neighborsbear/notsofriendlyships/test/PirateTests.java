package com.neighborsbear.notsofriendlyships.test;

import com.neighborsbear.notsofriendlyships.Config;
import com.neighborsbear.notsofriendlyships.Content;
import com.neighborsbear.notsofriendlyships.NotSoFriendlyShips;
import com.neighborsbear.notsofriendlyships.crew.Deckhand;
import com.neighborsbear.notsofriendlyships.crew.Pirate;
import com.neighborsbear.notsofriendlyships.crew.Foundered;
import com.neighborsbear.notsofriendlyships.sail.Helm;
import com.neighborsbear.notsofriendlyships.sea.Logbook;
import com.neighborsbear.notsofriendlyships.sea.PirateWaters;
import com.neighborsbear.notsofriendlyships.ship.CrewProfile;
import com.neighborsbear.notsofriendlyships.ship.Fleet;
import com.neighborsbear.notsofriendlyships.ship.PirateMark;
import com.neighborsbear.notsofriendlyships.ship.PirateShip;
import com.neighborsbear.notsofriendlyships.ship.PirateShip.Mood;
import com.neighborsbear.notsofriendlyships.world.CoinPile;
import com.neighborsbear.notsofriendlyships.world.FathomPalace;
import com.neighborsbear.notsofriendlyships.world.FathomPalacePiece;
import com.neighborsbear.notsofriendlyships.world.PalaceSearch;
import com.talhanation.smallships.api.ShipBridge;
import com.talhanation.smallships.api.ShipRegistry;
import com.talhanation.smallships.world.entity.projectile.AbstractCannonBall;
import com.talhanation.smallships.world.entity.ship.ContainerShip;
import com.talhanation.smallships.world.entity.ship.Ship;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

@GameTestHolder(NotSoFriendlyShips.ID)
@PrefixGameTestTemplate(false)
public class PirateTests {
    private static void log(String text, Object... args) {
        NotSoFriendlyShips.LOGGER.info("[test] " + text, args);
    }

    /** 모든 선원 무리가 제대로 읽히고, 배에 다 타고, 선장이 키를 잡는다 */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void everyCrewSails(GameTestHelper helper) {
        helper.assertTrue(CrewProfile.all().size() == 14, "crews: " + CrewProfile.all().size());
        Sea sea = new Sea(helper, 0, 320);
        int[] n = {0};
        List<PirateShip> made = new java.util.ArrayList<>();
        CrewProfile.all().forEach((id, profile) -> profile.ships().forEach(ship -> {
            if (profile.when().deep()) return;
            helper.assertTrue(ShipRegistry.get(ship) != null, id + ": no ship " + ship);
            PirateShip pirates = sea.pirates(id.getPath(), ship.toString(), -200 + n[0] % 5 * 90, -200 + n[0] / 5 * 100, 0);
            made.add(pirates);
            n[0]++;
        }));
        helper.runAfterDelay(20, () -> {
            for (PirateShip p : made) {
                String name = p.profile.crew().captain() + " on " + BuiltInRegistries.ENTITY_TYPE.getKey(p.ship.getType());
                int want = 1 + p.profile.crew().deckhands() + p.profile.crew().gunners(), aboard = p.ship.getPassengers().size();
                log("{}: {} of {} aboard, guns {}, cargo {}", name, aboard, want, ShipBridge.getCannons(p.ship).size(), ((ContainerShip) p.ship).getItemStacks().stream().filter(s -> !s.isEmpty()).count());
                helper.assertTrue(ShipBridge.isHelmsman(p.ship, p.captain()), name + " has no helmsman");
                helper.assertTrue(aboard >= Math.min(want, 4), name + ": only " + aboard + " aboard");
                p.vanish();
            }
            int left = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(sea.x - 400, 0, sea.z - 400, sea.x + 400, 200, sea.z + 400)).size();
            helper.assertTrue(left == 0, "vanished ships dropped " + left + " items");
            sea.close();
            helper.succeed();
        });
    }

    private static void sails(GameTestHelper helper, int slot, String crew, String type, int limit) {
        Sea sea = new Sea(helper, slot, 256);
        // 가는 길을 막는 긴 섬과, 막다른 만
        sea.island(-120, -10, 60, 6);
        sea.island(44, -70, 60, -10);
        PirateShip pirates = sea.pirates(crew, type, 0, -110, 0);
        Vec3 goal = sea.at(-20, 110);
        Helm helm = new Helm(sea.level, pirates.ship);
        // 배가 하려는 일은 끄고 키만 시험한다
        Fleet.of(sea.level).ships().remove(pirates);
        int[] time = {0};
        helper.onEachTick(() -> {
            if (time[0] < 0) return;
            time[0]++;
            helm.sail(goal, null, 4, List.of());
            Ship ship = pirates.ship;
            if (time[0] % 200 == 0) log("{} t={} at {} {} yaw {} speed {} sail {} damage {}", type, time[0], (int) ship.getX() - sea.x, (int) ship.getZ() - sea.z, (int) ship.getYRot(), ship.getSpeed(), ShipBridge.getSailState(ship), ship.getDamage());
            if (ship.position().distanceToSqr(goal) < 15 * 15) {
                log("{} arrived after {} ticks, damage {}", type, time[0], ship.getDamage());
                helper.assertTrue(ship.getDamage() < 1, "ran aground: " + ship.getDamage());
                time[0] = -1;
                sea.close();
                helper.succeed();
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 3000)
    public static void cogRoundsIsland(GameTestHelper helper) {
        sails(helper, 1, "drifters", "smallships:cog", 3000);
    }

    @GameTest(template = "empty", timeoutTicks = 4000)
    public static void galleonRoundsIsland(GameTestHelper helper) {
        sails(helper, 2, "storm_chasers", "smallships:galleon", 4000);
    }

    @GameTest(template = "empty", timeoutTicks = 6000)
    public static void lineShipRoundsIsland(GameTestHelper helper) {
        sails(helper, 3, "old_admiral", "shipwright:ship_of_the_line", 6000);
    }

    /** 움직이는 배를 쫓아가 옆을 대고 맞힌다. 블록은 부서지지 않는다. */
    private static void fights(GameTestHelper helper, int slot, String crew, String type, int turn) {
        Sea sea = new Sea(helper, slot, 320);
        Ship prey = sea.ship("smallships:cog", 0, 0, 0);
        sea.sailor(prey);
        PirateShip pirates = sea.pirates(crew, type, 90, -60, 90);
        pirates.hunt(prey);
        int[] t = {0, 0, 0};
        float[] nearest = {1000};
        helper.onEachTick(() -> {
            if (t[0] < 0) return;
            t[0]++;
            sea.heal();
            // 큰 원을 그리며 달아난다
            Sea.drive(prey, 3, false, t[0] % turn < turn / 6);
            nearest[0] = Math.min(nearest[0], prey.distanceTo(pirates.ship));
            t[1] = Math.max(t[1], sea.level.getEntitiesOfClass(AbstractCannonBall.class, pirates.ship.getBoundingBox().inflate(60)).size());
            if (t[0] % 200 == 0) log("{} t={} {} far {} prey damage {} own damage {} speed {} balls {}", type, t[0], pirates.mood(), (int) prey.distanceTo(pirates.ship), prey.getDamage(), pirates.ship.getDamage(), pirates.ship.getSpeed(), t[1]);
            if (prey.getDamage() > 90) {
                log("{} landed {} damage in {} ticks, nearest {}", type, prey.getDamage(), t[0], nearest[0]);
                helper.assertTrue(pirates.ship.getDamage() < 30, "pirates broke their own ship: " + pirates.ship.getDamage());
                t[0] = -1;
                sea.close();
                helper.succeed();
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 4400)
    public static void caravelHunts(GameTestHelper helper) {
        fights(helper, 4, "toll_takers", "smallships:caravel", 360);
    }

    @GameTest(template = "empty", timeoutTicks = 4400)
    public static void galleonHunts(GameTestHelper helper) {
        fights(helper, 5, "lanternless", "smallships:galleon", 360);
    }

    @GameTest(template = "empty", timeoutTicks = 4400)
    public static void mercifulGalleonHunts(GameTestHelper helper) {
        fights(helper, 10, "storm_chasers", "smallships:galleon", 360);
    }

    @GameTest(template = "empty", timeoutTicks = 4400)
    public static void fewGunsStillFire(GameTestHelper helper) {
        fights(helper, 11, "toll_takers", "smallships:galleon", 100000);
    }

    /** 곧게 달아나는 더 빠른 배에게도 한 번은 쏜다 */
    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void sternChaseStillFires(GameTestHelper helper) {
        Sea sea = new Sea(helper, 12, 320);
        Ship prey = sea.ship("smallships:cog", 0, -290, 0);
        sea.sailor(prey);
        PirateShip pirates = sea.pirates("toll_takers", "smallships:galleon", 45, -270, 60);
        pirates.hunt(prey);
        int[] t = {0, 0};
        helper.onEachTick(() -> {
            if (t[0] < 0) return;
            t[0]++;
            sea.heal();
            Sea.drive(prey, 4, false, false);
            Vec3 rel = pirates.ship.position().subtract(prey.position());
            if (t[0] % 100 == 0) log("stern t={} far {} lead {} yaw {} prey damage {}", t[0], (int) rel.length(), (int) rel.z, (int) pirates.ship.getYRot(), prey.getDamage());
            if (!sea.level.getEntitiesOfClass(AbstractCannonBall.class, pirates.ship.getBoundingBox().inflate(30)).isEmpty() && t[1] == 0) log("stern chaser fired after {}", t[1] = t[0]);
            if (prey.getDamage() < 5) return;
            log("stern chaser hit after {}", t[0]);
            t[0] = -1;
            sea.close();
            helper.succeed();
        });
    }

    /** 돛을 내리면 짐 일부만 받고 떠난다 */
    @GameTest(template = "empty", timeoutTicks = 3600)
    public static void yieldingEndsIt(GameTestHelper helper) {
        Sea sea = new Sea(helper, 6, 256);
        ContainerShip prey = (ContainerShip) sea.ship("smallships:cog", 0, 0, 0);
        for (int i = 0; i < 12; i++) prey.setItem(i, new ItemStack(Items.EMERALD, 10));
        sea.sailor(prey);
        PirateShip pirates = sea.pirates("toll_takers", "smallships:caravel", 70, 20, 90);
        pirates.hunt(prey);
        int[] t = {0};
        helper.onEachTick(() -> {
            if (t[0] < 0) return;
            t[0]++;
            sea.heal();
            Sea.drive(prey, 0, false, false);
            if (t[0] % 200 == 0) log("yield t={} {} far {}", t[0], pirates.mood(), (int) prey.distanceTo(pirates.ship));
            if (pirates.mood() != Mood.LEAVE) return;
            long left = prey.getItemStacks().stream().filter(s -> s.is(Items.EMERALD)).count();
            log("toll taken after {} ticks, {} of 12 stacks left, damage {}", t[0], left, prey.getDamage());
            helper.assertTrue(left == 9, "left " + left);
            helper.assertTrue(((ContainerShip) pirates.ship).getItemStacks().stream().filter(s -> s.is(Items.EMERALD) && s.getCount() == 10).count() >= 3, "toll is not in their hold");
            t[0] = -1;
            sea.close();
            helper.succeed();
        });
    }

    /** 자비 없는 무리는 멈춘 배에 뛰어들고, 갑판에서 사람을 때린다 */
    @GameTest(template = "empty", timeoutTicks = 900)
    public static void boardersLandOnDeck(GameTestHelper helper) {
        Sea sea = new Sea(helper, 7, 256);
        Ship prey = sea.ship("smallships:brigg", 0, 0, 0);
        ServerPlayer sailor = sea.sailor(prey);
        PirateShip pirates = sea.pirates("reavers", "smallships:brigg", 60, 0, 90);
        pirates.hunt(prey);
        int[] t = {0, 0};
        helper.onEachTick(() -> {
            if (t[0] < 0) return;
            t[0]++;
            prey.setDamage(0);
            Sea.drive(prey, 0, false, false);
            long aboard = sea.level.getEntitiesOfClass(Deckhand.class, prey.getBoundingBox().inflate(8, 5, 8)).stream().filter(mob -> mob.post().loose && mob.onGround() && mob.getY() > Sea.WATER + 1).count();
            t[1] = (int) Math.max(t[1], aboard);
            if (t[0] % 200 == 0) log("board t={} {} far {} aboard {} health {}", t[0], pirates.mood(), (int) prey.distanceTo(pirates.ship), aboard, sailor.getHealth());
            if (t[0] % 200 == 0) for (Mob mob : pirates.crew()) if (mob instanceof Deckhand d) log("  {} loose {} "+d.goalSelector.getAvailableGoals().stream().filter(g->g.isRunning()).map(g->g.getGoal().getClass().getSimpleName()).toList()+" sailor "+sailor.position().subtract(prey.position())+" at {} {} {} ground {} water {} target {} in {}", mob.getId(), d.post().loose, mob.getX() - prey.getX(), mob.getY() - prey.getY(), mob.getZ() - prey.getZ(), mob.onGround(), mob.isInWater(), mob.getTarget() == sailor, mob.getVehicle() == prey ? "prey" : mob.getVehicle() == pirates.ship ? "own" : "none");
            boolean struck = sailor.getLastHurtByMob() instanceof Deckhand && sailor.getLastDamageSource() != null && sailor.getLastDamageSource().getDirectEntity() instanceof Deckhand;
            if (t[1] < 2 || !struck) {
                sea.heal();
                return;
            }
            log("{} boarders fought on deck after {} ticks", t[1], t[0]);
            t[0] = -1;
            sea.close();
            helper.succeed();
        });
    }

    /** 바다에 던진 짐을 주우러 간다 */
    @GameTest(template = "empty", timeoutTicks = 2000)
    public static void flotsamDrawsThemOff(GameTestHelper helper) {
        Sea sea = new Sea(helper, 8, 256);
        Ship prey = sea.ship("smallships:cog", 0, 0, 0);
        ServerPlayer sailor = sea.sailor(prey);
        PirateShip pirates = sea.pirates("riggers", "smallships:caravel", 60, 0, 90);
        pirates.hunt(prey);
        int[] t = {0, 0};
        helper.onEachTick(() -> {
            if (t[0] < 0) return;
            t[0]++;
            sea.heal();
            if (t[0] == 200) {
                ItemEntity item = new ItemEntity(sea.level, sea.x + 30, Sea.WATER + 0.5, sea.z - 30, new ItemStack(Items.GOLD_INGOT, 16), 0, 0, 0);
                item.setThrower(sailor);
                sea.level.addFreshEntity(item);
            }
            Sea.drive(prey, 2, false, t[0] % 300 < 60);
            if (pirates.mood() == Mood.SALVAGE) t[1] = 1;
            if (t[0] % 200 == 0) log("flotsam t={} {} at {} {}", t[0], pirates.mood(), pirates.ship.getX() - sea.x - 30, pirates.ship.getZ() - sea.z + 30);
            if (t[1] == 0 || pirates.mood() != Mood.LEAVE) return;
            helper.assertTrue(((ContainerShip) pirates.ship).getItemStacks().stream().anyMatch(s -> s.is(Items.GOLD_INGOT) && s.getCount() == 16), "gold is not aboard");
            log("flotsam picked up after {} ticks", t[0]);
            t[0] = -1;
            sea.close();
            helper.succeed();
        });
    }

    /** 선원을 모두 잃은 배는 짐칸이 열리고, 몰 수는 없고, 오래 두면 가라앉는다 */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void beatenShipIsAPrize(GameTestHelper helper) {
        Sea sea = new Sea(helper, 9, 128);
        Ship prey = sea.ship("smallships:cog", 0, 0, 0);
        ServerPlayer sailor = sea.sailor(prey);
        PirateShip pirates = sea.pirates("drifters", "smallships:cog", 24, 0, 0);
        ContainerShip prize = (ContainerShip) pirates.ship;
        helper.runAfterDelay(20, () -> {
            helper.assertFalse(prize.canDrive(sailor), "player may steer a guarded ship");
            sailor.stopRiding();
            sailor.startRiding(prize, true);
            helper.assertFalse(sailor.getVehicle() == prize, "player sat down on a guarded ship");
            prize.openCustomInventoryScreen(sailor);
            helper.assertTrue(sailor.containerMenu == sailor.inventoryMenu, "guarded hold opened");
            for (Mob mob : List.copyOf(pirates.crew())) mob.kill();
        });
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(PirateMark.of(prize) == PirateMark.BEATEN && pirates.isOver(), "not beaten");
            helper.assertFalse(prize.canDrive(sailor), "prize can be steered");
            prize.openCustomInventoryScreen(sailor);
            helper.assertTrue(sailor.containerMenu != sailor.inventoryMenu, "hold stays shut");
            sailor.closeContainer();
            prize.getPersistentData().putLong(Fleet.BEATEN_AT, sea.level.getGameTime() - Config.WRECK_MINUTES.get() * 1200L);
        });
        helper.runAfterDelay(260, () -> {
            helper.assertTrue(prize.isSinking() || prize.isSunken(), "abandoned ship stays afloat");
            sea.close();
            helper.succeed();
        });
    }

    /** 해적 바다는 시드에서 정해지고, 시작점 둘레에는 없다 */
    @GameTest(template = "empty")
    public static void watersAreFixed(GameTestHelper helper) {
        AtomicInteger in = new AtomicInteger();
        var level = helper.getLevel();
        var spawn = level.getSharedSpawnPos();
        int all = 0;
        for (int x = -20000; x <= 20000; x += 400) for (int z = -20000; z <= 20000; z += 400) {
            boolean here = PirateWaters.contains(level, x, z);
            helper.assertTrue(here == PirateWaters.contains(level, x, z), "changes");
            if (Math.hypot(x - spawn.getX(), z - spawn.getZ()) < Config.SAFE_RADIUS.get()) helper.assertFalse(here, "pirates at the spawn");
            all++;
            if (here) in.incrementAndGet();
        }
        log("pirate waters cover {}%", in.get() * 100 / all);
        helper.assertTrue(in.get() * 100 / all > 5 && in.get() * 100 / all < 40, "share " + in.get() * 100 / all);
        helper.succeed();
    }

    private static void sunkenTime(Ship ship, int ticks) {
        try {
            java.lang.invoke.MethodHandles.privateLookupIn(Ship.class, java.lang.invoke.MethodHandles.lookup()).findVarHandle(Ship.class, "sunkenTime", int.class).set(ship, ticks);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** 가라앉은 배는 자리를 알려 주고, Small Ships의 시간보다 오래 남고, 짐을 건질 수 있고, 사라지면 기록에서도 빠진다 */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void wreckIsRemembered(GameTestHelper helper) {
        Sea sea = new Sea(helper, 14, 96);
        Ship ship = sea.ship("smallships:cog", 0, 0, 0);
        ServerPlayer owner = sea.sailor(ship), stranger = sea.sailor(sea.ship("smallships:cog", 50, 0, 0));
        ((ContainerShip) ship).setItem(0, new ItemStack(Items.DIAMOND, 5));
        Logbook book = Logbook.of(sea.level.getServer());
        helper.runAfterDelay(30, ship::startSinking);
        int[] at = {0};
        helper.onEachTick(() -> {
            if (!ship.isSunken()) return;
            at[0]++;
            if (at[0] == 60) {
                List<Logbook.Entry> page = book.of(owner.getUUID());
                log("wreck {} depth {}", page, ship.getY() - Sea.WATER);
                helper.assertTrue(page.size() == 1 && page.getFirst().kind() == Logbook.Kind.WRECK, "logbook: " + page);
                helper.assertTrue(Math.abs(page.getFirst().x() - ship.getX()) < 2 && Math.abs(page.getFirst().z() - ship.getZ()) < 2, "wrong place");
                helper.assertTrue(page.getFirst().name().equals("Sunken ship"), "name: " + page.getFirst().name());
                helper.assertTrue(book.of(stranger.getUUID()).isEmpty(), "a stranger knows the wreck");
                helper.assertTrue(book.read(owner) == 1, "command");
                owner.setShiftKeyDown(true);
                owner.teleportTo(ship.getX(), ship.getY() + 1, ship.getZ());
                ship.interact(owner, net.minecraft.world.InteractionHand.MAIN_HAND);
                boolean seen = owner.containerMenu.slots.stream().anyMatch(slot -> slot.getItem().is(Items.DIAMOND));
                helper.assertTrue(seen, "the hold of a wreck does not open");
                owner.closeContainer();
                sunkenTime(ship, 16 * 1200);
            } else if (at[0] == 70) {
                helper.assertTrue(!ship.isRemoved(), "the wreck did not linger");
                sunkenTime(ship, 121 * 1200);
            } else if (at[0] == 80) {
                helper.assertTrue(ship.isRemoved(), "the wreck stays forever");
                helper.assertTrue(book.of(owner.getUUID()).isEmpty(), "still in the logbook");
                sea.close();
                helper.succeed();
            }
        });
    }

    /** 해적을 만난 사람만, 같은 바다는 한 번만 적는다. 지도책이 있으면 그 지도에 표시되고, 배가 사라지면 지워진다. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void metWatersAreMarked(GameTestHelper helper) {
        Sea sea = new Sea(helper, 15, 96);
        Ship ship = sea.ship("smallships:cog", 0, 0, 0);
        ServerPlayer player = sea.sailor(ship), stranger = sea.sailor(ship);
        var found = PirateWaters.nearest(sea.level, sea.x, sea.z, 8);
        helper.assertTrue(found != null, "no pirate waters");
        net.minecraft.core.BlockPos met = net.minecraft.core.BlockPos.containing(found.x, 63, found.y);
        Logbook book = Logbook.of(sea.level.getServer());
        book.met(sea.level, met, List.of(player.getUUID()));
        book.met(sea.level, met.offset(5, 0, 5), List.of(player.getUUID()));
        helper.assertTrue(book.of(player.getUUID()).size() == 1 && book.of(stranger.getUUID()).isEmpty(), "logbook: " + book.of(player.getUUID()));
        java.util.UUID wreck = java.util.UUID.randomUUID();
        book.wreck(sea.level, wreck, ship.blockPosition(), List.of(player.getUUID()), "Test", false);
        if (!net.neoforged.fml.ModList.get().isLoaded("boundless_atlas")) {
            sea.close();
            helper.succeed();
            return;
        }
        int[] t = {0};
        ItemStack atlas = new ItemStack(BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("map_atlases:atlas")));
        helper.onEachTick(() -> {
            t[0]++;
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(player));
            if (t[0] == 60) {
                helper.assertTrue(book.of(player.getUUID()).stream().noneMatch(e -> e.state() != 0), "marked without an atlas");
                player.getInventory().setItem(0, atlas);
            } else if (t[0] == 160) {
                var pins = bear.boundlessatlas.server.Cartographer.survey(player, player.getInventory().getItem(0)).pins;
                log("pins {}", pins);
                helper.assertTrue(pins.size() == 2, "pins: " + pins);
                book.salvaged(wreck);
            } else if (t[0] == 260) {
                var pins = bear.boundlessatlas.server.Cartographer.survey(player, player.getInventory().getItem(0)).pins;
                helper.assertTrue(pins.size() == 1, "the wreck is still marked: " + pins);
                sea.close();
                helper.succeed();
            }
        });
    }

    /** 해적선 수는 접속한 사람 수를 따라가되 4척보다 적지도, 16척보다 많지도 않다 */
    @GameTest(template = "empty")
    public static void limitFollowsPlayers(GameTestHelper helper) {
        int[][] want = {{0, 4}, {1, 4}, {4, 4}, {5, 5}, {12, 12}, {16, 16}, {40, 16}};
        for (int[] w : want) helper.assertTrue(Config.shipLimit(w[0]) == w[1], w[0] + " players: " + Config.shipLimit(w[0]));
        helper.succeed();
    }

    /** 바다 밑의 배를 물에 잠긴 해적이 지킨다. 물속에서 칼과 활로 싸우고, 모두 사라져야 짐칸이 열린다. */
    @GameTest(template = "empty", timeoutTicks = 1600)
    public static void drownedFightBelow(GameTestHelper helper) {
        Sea sea = new Sea(helper, 16, 96);
        CrewProfile profile = CrewProfile.all().values().stream().filter(p -> p.when().deep()).min(java.util.Comparator.comparingInt(p -> p.crew().deckhands())).orElseThrow();
        Ship wreck = com.neighborsbear.notsofriendlyships.sea.Depths.lay(sea.level, profile, sea.x, sea.z);
        Ship raft = sea.ship("smallships:cog", 60, 60, 0);
        ServerPlayer diver = sea.sailor(raft);
        diver.stopRiding();
        diver.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING, 99999));
        double startZ = sea.z + 20;
        int[] t = {0}, cuts = {0}, shots = {0}, freed = {0};
        float[] health = {20};
        helper.onEachTick(() -> {
            t[0]++;
            if (t[0] < 40) return;
            List<Mob> guards = sea.level.getEntitiesOfClass(Mob.class, new AABB(wreck.blockPosition()).inflate(70), m -> m instanceof Pirate);
            if (t[0] == 40) {
                log("below: {} guards, wreck at {}", guards.size(), wreck.getY() - Sea.WATER);
                helper.assertTrue(guards.size() == 1 + profile.crew().deckhands() + profile.crew().gunners(), "guards: " + guards.size());
                helper.assertTrue(guards.stream().allMatch(m -> ((Pirate) m).climate() == Pirate.DROWNED && m.requiresCustomPersistence()), "not drowned or not kept");
                // 저장했다 불러와도 지키는 배를 잊지 않는다
                net.minecraft.nbt.CompoundTag tag = guards.getFirst().saveWithoutId(new net.minecraft.nbt.CompoundTag());
                Mob again = (Mob) guards.getFirst().getType().create(sea.level);
                again.load(tag);
                helper.assertTrue(wreck.getUUID().equals(((Pirate) again).post().wreck) && ((Pirate) again).climate() == Pirate.DROWNED, "forgot the wreck");
                diver.setHealth(20);
            }
            if (freed[0] == 0) {
                diver.teleportTo(sea.x, Sea.WATER - 5, startZ);
                diver.setDeltaMovement(Vec3.ZERO);
                if (diver.getHealth() < health[0] && diver.getLastDamageSource() != null) {
                    if (diver.getLastDamageSource().getDirectEntity() instanceof com.neighborsbear.notsofriendlyships.crew.BoneDart) shots[0]++;
                    else if (diver.getLastDamageSource().getEntity() instanceof Pirate) cuts[0]++;
                }
                diver.setHealth(20);
                health[0] = 20;
                if (t[0] % 100 == 0) log("below t={} cuts {} shots {} guards {}", t[0], cuts[0], shots[0], guards.stream().map(m -> String.format("%s %.0f/%.0f", m.getMainHandItem(), m.distanceTo(diver), m.getY() - Sea.WATER)).toList());
                if (cuts[0] > 0 && shots[0] > 0) {
                    helper.assertTrue(PirateMark.of(wreck) == PirateMark.ACTIVE, "unlocked too soon");
                    diver.setShiftKeyDown(true);
                    com.talhanation.smallships.world.inventory.ContainerUtility.openShipMenu(diver, (ContainerShip) wreck);
                    helper.assertTrue(diver.containerMenu == diver.inventoryMenu, "a guarded hold opened");
                    guards.forEach(net.minecraft.world.entity.Entity::discard);
                    freed[0] = t[0];
                    log("below: cut {} and shot {} after {}", cuts[0], shots[0], t[0]);
                }
            } else if (t[0] == freed[0] + 100) {
                helper.assertTrue(PirateMark.of(wreck) == PirateMark.BEATEN, "still locked");
                com.talhanation.smallships.world.inventory.ContainerUtility.openShipMenu(diver, (ContainerShip) wreck);
                helper.assertTrue(diver.containerMenu != diver.inventoryMenu, "the hold does not open");
                diver.closeContainer();
                int risen = com.neighborsbear.notsofriendlyships.sea.Depths.stir(sea.level, wreck, diver);
                helper.assertTrue(risen >= 2, "ambush: " + risen);
                sea.close();
                helper.succeed();
            }
        });
    }

    /** 파운더드는 물에서 나오고 해적이 아니다. 물에 든 사람을 활로 쏘거나 물어뜯는다. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void founderedOfTheSea(GameTestHelper helper) {
        helper.assertTrue(SpawnPlacements.getPlacementType(Content.FOUNDERED.get()) == SpawnPlacementTypes.IN_WATER, "not a water spawn");
        helper.assertTrue(helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.OCEAN).getMobSettings().getMobs(MobCategory.MONSTER).unwrap().stream()
                .anyMatch(spawn -> spawn.type == Content.FOUNDERED.get()), "not spawned in the ocean");
        Sea sea = new Sea(helper, 17, 96);
        Foundered mob = Content.FOUNDERED.get().create(sea.level);
        mob.moveTo(sea.x, Sea.WATER - 3, sea.z, 0, 0);
        mob.finalizeSpawn(sea.level, sea.level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.COMMAND, null);
        sea.level.addFreshEntity(mob);
        helper.assertTrue(mob.getMainHandItem().is(Content.FATHOM_BOW.get()) && !(mob instanceof Pirate), "not a fathom-bow-holding foundered");
        Ship raft = sea.ship("smallships:cog", 60, 60, 0);
        ServerPlayer diver = sea.sailor(raft);
        diver.stopRiding();
        diver.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING, 99999));
        int[] t = {0};
        helper.onEachTick(() -> {
            t[0]++;
            diver.teleportTo(sea.x, Sea.WATER - 3, sea.z + 8);
            diver.baseTick();
            diver.setDeltaMovement(Vec3.ZERO);
            boolean bitten = diver.getHealth() < 20;
            AbstractArrow arrow = sea.level.getEntitiesOfClass(AbstractArrow.class, mob.getBoundingBox().inflate(40), a -> a.getOwner() == mob).stream().findFirst().orElse(null);
            boolean shot = arrow != null;
            if (bitten || shot) {
                log("foundered {} after {} ticks", bitten ? "bit" : "shot", t[0]);
                if (shot) helper.assertTrue(arrow.isNoGravity() || arrow.isRemoved(), "the fathom arrow fell at once");
                sea.close();
                helper.succeed();
                return;
            }
            helper.assertTrue(t[0] < 300, "no shot: target " + mob.getTarget() + " in water " + mob.isInWater() + "/" + diver.isInWater() + " at " + mob.distanceTo(diver));
        });
    }

    /** 심해활의 화살은 물속에서도 곧게 날고, 바닐라 화살은 가라앉는다. 한참 지나면 무중력이 풀린다. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void fathomArrowsFlyStraight(GameTestHelper helper) {
        Sea sea = new Sea(helper, 13, 96);
        ItemStack bow = new ItemStack(Content.FATHOM_BOW.get());
        double x = sea.x - 80, y = Sea.WATER - 2.5;
        AbstractArrow fathom = Content.FATHOM_BOW.get().customArrow(new Arrow(sea.level, x, y, sea.z - 10, new ItemStack(Items.ARROW), bow), new ItemStack(Items.ARROW), bow);
        AbstractArrow plain = new Arrow(sea.level, x, y, sea.z + 10, new ItemStack(Items.ARROW), null);
        fathom.shoot(1, 0, 0, 3, 0);
        plain.shoot(1, 0, 0, 3, 0);
        sea.level.addFreshEntity(fathom);
        sea.level.addFreshEntity(plain);
        helper.runAfterDelay(20, () -> {
            double far = fathom.getX() - x, drop = Math.abs(fathom.getY() - y), near = plain.getX() - x;
            log("fathom arrow {} blocks, drop {}; plain arrow {} blocks", far, drop, near);
            helper.assertTrue(far > 40 && drop < 0.05, "fathom arrow: " + far + " blocks, drop " + drop);
            helper.assertTrue(near < 15, "plain arrow flew " + near + " blocks in water");
        });
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(fathom.isRemoved() || !fathom.isNoGravity(), "the fathom arrow still floats");
            sea.close();
            helper.succeed();
        });
    }

    /** 심해 왕궁은 16조각이 맞물려 바닥에 묻히고, 상자와 금화 더미와 드라운드와 파운더드가 있으며, 해적은 없다 */
    @GameTest(template = "empty", timeoutTicks = 2000)
    public static void palaceStands(GameTestHelper helper) {
        Sea sea = new Sea(helper, 18, 96);
        ServerLevel level = sea.level;
        BlockPos origin = new BlockPos(sea.x - FathomPalace.HALF, Sea.WATER - Sea.DEPTH - FathomPalace.FLOOR, sea.z - FathomPalace.HALF);
        BlockPos max = origin.offset(FathomPalace.SIZE - 1, FathomPalace.FLOOR + FathomPalace.HEIGHT - 1, FathomPalace.SIZE - 1);
        for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) {
            var tile = level.getStructureManager().getOrCreate(FathomPalace.tile(i, j));
            Vec3i size = tile.getSize();
            helper.assertTrue(size.getX() == FathomPalace.SIZES[i] && size.getZ() == FathomPalace.SIZES[j], "tile " + i + "_" + j + " size " + size);
            BlockPos at = origin.offset(FathomPalace.STARTS[i], 0, FathomPalace.STARTS[j]);
            tile.placeInWorld(level, at, at, FathomPalacePiece.settings(Rotation.NONE, FathomPalace.STARTS[i], FathomPalace.STARTS[j]), level.random, 2);
        }
        helper.runAfterDelay(5, () -> {
            int containers = 0, coins = 0;
            Set<ResourceKey<LootTable>> tables = new HashSet<>();
            for (BlockPos pos : BlockPos.betweenClosed(origin, max)) {
                BlockState state = level.getBlockState(pos);
                if (state.is(Content.COIN_PILE.get())) coins++;
                if (state.hasBlockEntity() && level.getBlockEntity(pos) instanceof RandomizableContainer container && container.getLootTable() != null) {
                    containers++;
                    tables.add(container.getLootTable());
                }
            }
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(origin)).create(LootContextParamSets.CHEST);
            for (ResourceKey<LootTable> key : tables) {
                LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
                helper.assertTrue(table != LootTable.EMPTY, "missing loot table " + key.location());
                int items = 0;
                for (int roll = 0; roll < 5; roll++) items += table.getRandomItems(params).size();
                helper.assertTrue(items > 0, "loot table gives nothing: " + key.location());
            }
            List<Entity> all = level.getEntitiesOfClass(Entity.class, new AABB(origin.getX(), origin.getY(), origin.getZ(), max.getX() + 1, max.getY() + 1, max.getZ() + 1), e -> !(e instanceof ServerPlayer));
            List<Foundered> founderedMobs = all.stream().filter(e -> e instanceof Foundered).map(e -> (Foundered) e).toList();
            long drowned = all.stream().filter(e -> e instanceof Drowned).count(), pirates = all.stream().filter(e -> e instanceof Pirate).count();
            boolean bows = founderedMobs.stream().allMatch(f -> f.getMainHandItem().is(Content.FATHOM_BOW.get()));
            log("palace: {} containers in {} loot tables, {} coin piles, {} drowned, {} foundered, {} pirates", containers, tables.size(), coins, drowned, founderedMobs.size(), pirates);
            helper.assertTrue(containers >= 20, "containers " + containers);
            helper.assertTrue(coins >= 400, "coin piles " + coins);
            helper.assertTrue(drowned >= 8 && founderedMobs.size() >= 8, "drowned " + drowned + ", foundered " + founderedMobs.size());
            helper.assertTrue(bows, "a foundered without the fathom bow");
            helper.assertTrue(pirates == 0, "pirates in the palace: " + pirates);
            sea.close();
            helper.succeed();
        });
    }

    /** 금화 더미는 물속에 놓여도 물을 머금고, 층이 쌓이며, 깨면 금화 조각이 나온다 */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void coinPile(GameTestHelper helper) {
        Sea sea = new Sea(helper, 19, 64);
        ServerLevel level = sea.level;
        ServerPlayer player = sea.sailor(sea.ship("smallships:cog", 40, 40, 0));
        BlockPos floor = new BlockPos(sea.x, Sea.WATER - Sea.DEPTH + 1, sea.z);
        pour(level, player, floor.below(), new ItemStack(Content.COIN_PILE_ITEM.get()));
        BlockState first = level.getBlockState(floor);
        helper.assertTrue(first.is(Content.COIN_PILE.get()) && first.getValue(CoinPile.WATERLOGGED) && first.getFluidState().is(FluidTags.WATER), "not kept in water: " + first);
        pour(level, player, floor, new ItemStack(Content.COIN_PILE_ITEM.get()));
        BlockState second = level.getBlockState(floor);
        helper.assertTrue(second.getValue(CoinPile.LAYERS) == 2 && second.getValue(CoinPile.WATERLOGGED), "layers did not stack: " + second);
        level.destroyBlock(floor, true);
        int nuggets = level.getEntitiesOfClass(ItemEntity.class, new AABB(floor).inflate(2)).stream().map(ItemEntity::getItem).filter(stack -> stack.is(Items.GOLD_NUGGET)).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(nuggets == 2, "nuggets " + nuggets);
        helper.assertTrue(level.getFluidState(floor).is(FluidTags.WATER), "the water left");
        sea.close();
        helper.succeed();
    }

    /** 자리에 금화 더미를 한 번 놓는다. 위를 누르면 그 더미에 한 층이 쌓인다. */
    private static void pour(ServerLevel level, Player player, BlockPos on, ItemStack stack) {
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(on).add(0, 0.5, 0), Direction.UP, on, false);
        Content.COIN_PILE_ITEM.get().place(new BlockPlaceContext(new UseOnContext(level, player, InteractionHand.MAIN_HAND, stack, hit)));
    }

    /** 바다에서 건진 낡은 해도는 깊은 바다의 짐 대부분에는 없고, 짐마다 2에서 12퍼센트쯤 들어 있다 */
    @GameTest(template = "empty")
    public static void chartInCargo(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        LootParams params = new LootParams.Builder(helper.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
        int tables = 0;
        for (ResourceLocation id : server.reloadableRegistries().getKeys(Registries.LOOT_TABLE)) {
            if (!id.getNamespace().equals(NotSoFriendlyShips.ID) || !id.getPath().startsWith("cargo/")) continue;
            LootTable table = server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
            int withChart = 0;
            for (int roll = 0; roll < 2000; roll++) {
                if (table.getRandomItems(params).stream().anyMatch(stack -> stack.is(Content.WEATHERED_CHART.get()))) withChart++;
            }
            double share = withChart / 2000.0;
            log("chart in {}: {}", id.getPath(), share);
            helper.assertTrue(share >= 0.02 && share <= 0.12, id + " chart share " + share);
            tables++;
        }
        helper.assertTrue(tables > 0, "no cargo loot tables");
        helper.succeed();
    }

    /** 시험 세계에는 왕궁이 없어서 해도 찾기는 빈 결과로 끝나고, 예외 없이 끝난다 */
    @GameTest(template = "empty", timeoutTicks = 2400)
    public static void chartFindsNothingHere(GameTestHelper helper) {
        Sea sea = new Sea(helper, 20, 96);
        var search = PalaceSearch.find(sea.level, new BlockPos(sea.x, Sea.WATER, sea.z));
        int[] done = {0};
        helper.onEachTick(() -> {
            if (done[0] != 0 || !search.isDone()) return;
            done[0] = 1;
            helper.assertTrue(!search.isCompletedExceptionally(), "the search threw");
            helper.assertTrue(search.join().isEmpty(), "found " + search.join());
            sea.close();
            helper.succeed();
        });
    }
}
