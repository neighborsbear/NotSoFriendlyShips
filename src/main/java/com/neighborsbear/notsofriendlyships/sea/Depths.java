package com.neighborsbear.notsofriendlyships.sea;

import com.neighborsbear.notsofriendlyships.Config;
import com.neighborsbear.notsofriendlyships.Content;
import com.neighborsbear.notsofriendlyships.crew.Captain;
import com.neighborsbear.notsofriendlyships.crew.Deckhand;
import com.neighborsbear.notsofriendlyships.crew.Gunner;
import com.neighborsbear.notsofriendlyships.crew.Pirate;
import com.neighborsbear.notsofriendlyships.sail.Hull;
import com.neighborsbear.notsofriendlyships.ship.CrewProfile;
import com.neighborsbear.notsofriendlyships.ship.Fleet;
import com.neighborsbear.notsofriendlyships.ship.PirateMark;
import com.neighborsbear.notsofriendlyships.ship.PirateShip;
import com.talhanation.smallships.api.ShipRegistry;
import com.talhanation.smallships.api.ShipType;
import com.talhanation.smallships.world.entity.ship.Ship;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** 바다 밑의 싸움. 물에 잠긴 해적이 바닥에 누운 배를 지키고, 때로는 가라앉은 배 곁에서 일어난다. */
public final class Depths {
    private static final String STIRRED = "NotSoFriendlyStirred", EMPTY = "NotSoFriendlyEmpty";
    private static final int LEASH = 40, SHALLOW = 12;

    /** 해적 바다의 물 위나 물속에 있는 사람 가까이, 가끔 바닥에 무언가 있다 */
    static void search(ServerLevel level) {
        if (!Config.DEPTHS.get()) return;
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (player.isCreative() || player.isSpectator() || !(player.isInWater() || player.getVehicle() instanceof Boat)) continue;
            if (level.random.nextDouble() >= Config.DEEP_CHANCE.get() || !PirateWaters.contains(level, player.getX(), player.getZ()) || Encounters.Rest.of(level).isResting(player, level, "deep:")) continue;
            if (Fleet.of(level).ships().stream().anyMatch(ship -> ship.ship.distanceToSqr(player) < 200 * 200)) continue;
            for (int i = 0; i < 24; i++) {
                double angle = level.random.nextDouble() * Math.PI * 2, far = 32 + level.random.nextInt(40);
                double x = player.getX() + Math.cos(angle) * far, z = player.getZ() + Math.sin(angle) * far;
                if (!fits(level, x, z)) continue;
                CrewProfile profile = CrewProfile.pick(Encounters.climate(level, BlockPos.containing(x, level.getSeaLevel(), z)), level.isNight(), level.isThundering() || level.isRaining(), true, level.random);
                if (profile == null || lay(level, profile, x, z) == null) break;
                Encounters.Rest.of(level).rest(player, level, "deep:", Config.DEEP_COOLDOWN_MINUTES.get());
                break;
            }
        }
    }

    /** 깊고 평평한 바다 바닥인지 */
    private static boolean fits(ServerLevel level, double x, double z) {
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (int dx = -7; dx <= 7; dx += 7) for (int dz = -7; dz <= 7; dz += 7) {
            BlockPos at = BlockPos.containing(x + dx, 0, z + dz);
            if (!level.isPositionEntityTicking(at)) return false;
            int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, at.getX(), at.getZ());
            low = Math.min(low, floor);
            high = Math.max(high, floor);
        }
        BlockPos middle = BlockPos.containing(x, high, z);
        return high - low <= 3 && level.getFluidState(middle).is(FluidTags.WATER) && level.getFluidState(middle.above(SHALLOW)).is(FluidTags.WATER)
                && level.getBiome(middle).is(BiomeTags.IS_OCEAN) && !(Config.AVOID_CLAIMS.get() && Claims.isClaimed(level, middle));
    }

    /** 바닥에 배를 눕히고 지키는 해적을 둘러 세운다 */
    @Nullable
    public static Ship lay(ServerLevel level, CrewProfile profile, double x, double z) {
        RandomSource random = level.random;
        ShipType type = ShipRegistry.get(profile.ships().get(random.nextInt(profile.ships().size())));
        if (type == null) return null;
        int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, BlockPos.containing(x, 0, z).getX(), BlockPos.containing(x, 0, z).getZ());
        Ship ship = type.summon(level, x, floor + 0.5, z);
        ship.setYRot(random.nextInt(360));
        ship.yRotO = ship.getYRot();
        PirateShip.dress(level, ship, profile);
        ship.setSunken(true);
        PirateMark.set(ship, PirateMark.ACTIVE);
        if (!level.addFreshEntity(ship)) return null;
        PirateShip.load(level, ship, profile);
        double wide = Hull.of(ship).half() + 3;
        Captain captain = Content.CAPTAIN.get().create(level);
        captain.setClimate(Pirate.DROWNED);
        captain.arm(new ItemStack(profile.crew().weapon()));
        captain.setCustomName(Component.translatable(profile.crew().captain()));
        List<Mob> guards = new ArrayList<>(List.of(captain));
        guards.addAll(hands(level, profile.crew().deckhands(), profile.crew().gunners()));
        for (Mob guard : guards) {
            Pirate.Post post = ((Pirate) guard).post();
            post.wreck = ship.getUUID();
            post.home = ship.blockPosition().above(2);
            post.seen = level.getGameTime();
            guard.restrictTo(post.home, LEASH);
            place(level, guard, ship.position(), 2, wide);
        }
        return ship;
    }

    private static List<Mob> hands(ServerLevel level, int deckhands, int gunners) {
        List<Mob> out = new ArrayList<>();
        for (int i = 0; i < deckhands; i++) {
            Deckhand mob = Content.DECKHAND.get().create(level);
            mob.setClimate(Pirate.DROWNED);
            mob.arm(level.random.nextInt(3));
            out.add(mob);
        }
        for (int i = 0; i < gunners; i++) {
            Gunner mob = Content.GUNNER.get().create(level);
            mob.setClimate(Pirate.DROWNED);
            mob.arm();
            out.add(mob);
        }
        return out;
    }

    private static boolean place(ServerLevel level, Mob mob, Vec3 middle, double near, double far) {
        for (int i = 0; i < 24; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2, r = near + level.random.nextDouble() * (far - near);
            mob.moveTo(middle.x + Math.cos(angle) * r, middle.y + 0.5 + level.random.nextInt(4), middle.z + Math.sin(angle) * r, level.random.nextFloat() * 360, 0);
            if (level.getFluidState(mob.blockPosition().above()).is(FluidTags.WATER) && level.noCollision(mob)) return level.addFreshEntity(mob);
        }
        return false;
    }

    /** 지키는 해적이 남아 있는지 보고, 모두 사라졌으면 짐칸을 푼다 */
    static void watch(ServerLevel level, Ship ship) {
        List<Mob> guards = level.getEntitiesOfClass(Mob.class, ship.getBoundingBox().inflate(LEASH * 2), mob -> mob instanceof Pirate pirate && ship.getUUID().equals(pirate.post().wreck) && mob.isAlive());
        for (Mob guard : guards) {
            Pirate.Post post = ((Pirate) guard).post();
            post.seen = level.getGameTime();
            if (post.home != null && !guard.hasRestriction()) guard.restrictTo(post.home, LEASH);
            LivingEntity target = guard.getTarget();
            if (target != null && (!guard.isWithinRestriction(target.blockPosition()) || !guard.canAttack(target))) guard.setTarget(null);
        }
        // 하나가 알아채면 모두 달려든다
        guards.stream().map(Mob::getTarget).filter(java.util.Objects::nonNull).findFirst().ifPresent(target -> guards.stream().filter(guard -> guard.getTarget() == null).forEach(guard -> guard.setTarget(target)));
        // 막 불러온 둘레의 청크에는 선원이 아직 없을 수 있다
        boolean loaded = ChunkPos.rangeClosed(ship.chunkPosition(), 3).allMatch(chunk -> level.areEntitiesLoaded(chunk.toLong()));
        int empty = guards.isEmpty() && loaded ? ship.getPersistentData().getInt(EMPTY) + 1 : 0;
        ship.getPersistentData().putInt(EMPTY, empty);
        if (empty < 3) return;
        PirateMark.set(ship, PirateMark.BEATEN);
        for (ServerPlayer player : level.players()) if (player.distanceToSqr(ship) < 48 * 48) player.displayClientMessage(Component.translatable("message.notsofriendlyships.beaten"), false);
    }

    /** 가라앉은 배로 잠수한 사람을 해적이 덮칠지. 배마다 한 번만 정한다. */
    static void visit(ServerLevel level, Ship ship) {
        if (!Config.ENABLED.get() || !Config.DEPTHS.get() || level.getDifficulty() == Difficulty.PEACEFUL || ship.getPersistentData().getBoolean(STIRRED)) return;
        for (ServerPlayer player : level.players()) {
            if (player.isCreative() || player.isSpectator() || !player.isUnderWater() || player.distanceToSqr(ship) > 12 * 12) continue;
            if (!PirateWaters.contains(level, ship.getX(), ship.getZ()) || Config.AVOID_CLAIMS.get() && Claims.isClaimed(level, ship.blockPosition())) return;
            ship.getPersistentData().putBoolean(STIRRED, true);
            if (level.random.nextDouble() < Config.STIR_CHANCE.get()) stir(level, ship, player);
            return;
        }
    }

    public static int stir(ServerLevel level, Ship ship, ServerPlayer player) {
        int count = 0;
        for (Mob mob : hands(level, 2 + level.random.nextInt(2), 1)) {
            ((Pirate) mob).post().atSea = true;
            if (!place(level, mob, ship.position(), 10, 18)) continue;
            mob.setTarget(player);
            count++;
        }
        return count;
    }

    private Depths() {
    }
}
