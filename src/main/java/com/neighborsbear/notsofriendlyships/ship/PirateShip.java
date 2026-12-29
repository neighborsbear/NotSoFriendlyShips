package com.neighborsbear.notsofriendlyships.ship;

import com.neighborsbear.notsofriendlyships.Config;
import com.neighborsbear.notsofriendlyships.Content;
import com.neighborsbear.notsofriendlyships.NotSoFriendlyShips;
import com.neighborsbear.notsofriendlyships.crew.Captain;
import com.neighborsbear.notsofriendlyships.crew.Deckhand;
import com.neighborsbear.notsofriendlyships.crew.Gunner;
import com.neighborsbear.notsofriendlyships.crew.Pirate;
import com.neighborsbear.notsofriendlyships.sail.Helm;
import com.neighborsbear.notsofriendlyships.sea.Claims;
import com.neighborsbear.notsofriendlyships.sea.Logbook;
import com.neighborsbear.notsofriendlyships.sea.PirateWaters;
import com.neighborsbear.notsofriendlyships.sea.Wrecks;
import com.neighborsbear.shipwright.deck.Paint;
import com.talhanation.smallships.api.ShipBridge;
import com.talhanation.smallships.api.ShipRegistry;
import com.talhanation.smallships.api.ShipType;
import com.talhanation.smallships.world.entity.ship.Ship;
import com.talhanation.smallships.world.entity.ship.abilities.Bannerable;
import com.talhanation.smallships.world.entity.ship.abilities.Cannonable;
import com.talhanation.smallships.world.item.CannonBallItem;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.entity.BannerPatterns;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.UUID;
import java.util.List;

/** 바다에 떠 있는 해적선 한 척과 그 배가 하려는 일. */
public final class PirateShip {
    public enum Mood {PROWL, HUNT, BOARD, PARLEY, SALVAGE, LEAVE}

    private static final int GRACE = 160, YIELD = 60, LEAP_GAP = 6;

    public final ServerLevel level;
    public final Ship ship;
    public final CrewProfile profile;
    private final Captain captain;
    private final List<Mob> crew = new ArrayList<>();
    private final Helm helm;
    private final Component name;
    private Mood mood = Mood.PROWL;
    @Nullable
    private Ship target;
    private int moodTicks, chase, yielded, lonely, leaped, idle, near, astern;
    private long nextBroadside, hailedAt = -1, angeredAt = Long.MIN_VALUE / 2;
    private boolean warned, provoked, over;
    /** 이 만남을 겪은 사람들과 그 자리 */
    private List<UUID> met = List.of();
    private BlockPos metAt;
    private float damage;
    private Vec3 goal;
    @Nullable
    private ItemEntity flotsam;
    private float errorYaw, errorPitch;

    private PirateShip(ServerLevel level, Ship ship, CrewProfile profile, Captain captain) {
        this.level = level;
        this.ship = ship;
        this.profile = profile;
        this.captain = captain;
        this.name = Component.translatable(profile.crew().captain());
        this.helm = new Helm(level, ship);
        this.goal = ship.position().add(Helm.heading(ship.getYRot()).scale(80));
    }

    // ---------------------------------------------------------------- 진수

    /** 배와 선원을 물 위에 놓는다. 자리가 알맞은지는 부르는 쪽이 먼저 본다. */
    @Nullable
    public static PirateShip launch(ServerLevel level, CrewProfile profile, ResourceLocation shipId, double x, double y, double z, float yaw, int climate) {
        if (profile.crew().drowned()) climate = Pirate.DROWNED;
        ShipType type = ShipRegistry.get(shipId);
        if (type == null) return null;
        RandomSource random = level.random;
        Ship ship = type.summon(level, x, y, z);
        ship.setYRot(yaw);
        ship.yRotO = yaw;
        dress(level, ship, profile);
        arm(ship, profile);
        PirateMark.set(ship, PirateMark.ACTIVE);
        if (!level.addFreshEntity(ship)) return null;

        Captain captain = hand(Content.CAPTAIN.get().create(level), ship, climate);
        captain.arm(new ItemStack(profile.crew().weapon()));
        captain.setCustomName(Component.translatable(profile.crew().captain()));
        PirateShip out = new PirateShip(level, ship, profile, captain);
        out.seat(captain);
        for (int i = 0; i < profile.crew().gunners(); i++) {
            Gunner gunner = hand(Content.GUNNER.get().create(level), ship, climate);
            gunner.arm();
            if (!out.seat(gunner)) break;
        }
        for (int i = 0; i < profile.crew().deckhands(); i++) {
            Deckhand deckhand = hand(Content.DECKHAND.get().create(level), ship, climate);
            deckhand.arm(random.nextInt(3));
            if (!out.seat(deckhand)) break;
        }
        out.post();
        load(level, ship, profile);
        Fleet.of(level).add(out);
        return out;
    }

    public static void dress(ServerLevel level, Ship ship, CrewProfile profile) {
        CrewProfile.Look look = profile.look();
        ship.setCustomName(Component.translatable("entity.notsofriendlyships.ship"));
        ship.setVariant(Boat.Type.byName(look.wood()));
        look.paint().ifPresent(color -> Paint.set(ship, color));
        ship.setData(Ship.SAIL_COLOR, look.sails().getName());
        if (ship instanceof Bannerable) {
            ItemStack flag = new ItemStack(BannerBlock.byColor(look.flag()));
            var patterns = level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN);
            flag.set(DataComponents.BANNER_PATTERNS, new BannerPatternLayers.Builder().add(patterns.getOrThrow(BannerPatterns.SKULL), look.mark()).build());
            if (flag.getItem() instanceof BannerItem) ship.setData(Ship.BANNER, flag);
        }
    }

    private static void arm(Ship ship, CrewProfile profile) {
        if (!(ship instanceof Cannonable guns)) return;
        int left = Math.min(profile.guns().perSide(), guns.getMaxCannonPerSide()), right = left;
        for (int slot = 0; slot < guns.getTotalCannonSlots(); slot++) {
            boolean starboard = guns.getCannonPosition(slot).isRightSided;
            if ((starboard ? right : left) <= 0) continue;
            if (starboard) right--;
            else left--;
            guns.setCannonInSlot(slot, true);
        }
    }

    /** 포탄은 짐칸에 있는 만큼만 쏜다. 나머지는 빼앗은 짐이다. */
    public static void load(ServerLevel level, Ship ship, CrewProfile profile) {
        if (!(ship instanceof Container hold)) return;
        profile.cargo().ifPresent(key -> {
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, ship.position()).create(LootContextParamSets.CHEST);
            level.getServer().reloadableRegistries().getLootTable(key).getRandomItems(params).forEach(stack -> stow(hold, stack));
        });
        if (ship instanceof Cannonable) for (int left = profile.guns().rounds(); left > 0; ) {
            ItemStack stack = new ItemStack(profile.guns().ammo());
            stack.setCount(Math.min(left, stack.getMaxStackSize()));
            left -= stack.getCount();
            stow(hold, stack);
        }
    }

    private static boolean stow(Container hold, ItemStack stack) {
        for (int i = 0; i < hold.getContainerSize(); i++) {
            if (!hold.getItem(i).isEmpty()) continue;
            hold.setItem(i, stack);
            return true;
        }
        return false;
    }

    private static <T extends Mob & Pirate> T hand(T mob, Ship ship, int climate) {
        mob.setClimate(climate);
        mob.post().ship = ship;
        mob.post().atSea = true;
        mob.moveTo(ship.getX(), ship.getY() + 1.5, ship.getZ(), ship.getYRot(), 0);
        return mob;
    }

    private boolean seat(Mob mob) {
        if (ship.getPassengers().size() >= ship.getMaxPassengers() || !level.addFreshEntity(mob)) return false;
        if (!mob.startRiding(ship)) {
            mob.discard();
            return false;
        }
        crew.add(mob);
        return true;
    }

    /** 포수를 대포 옆자리로 보낸다 */
    private void post() {
        for (var tag : ShipBridge.getSeats(ship)) {
            CompoundTag seat = (CompoundTag) tag;
            if (!seat.getString("Type").equals("GUNNER") || seat.hasUUID("Occupant") || !(ship instanceof Cannonable guns) || !guns.isCannonInSlot(seat.getInt("Slot"))) continue;
            for (Mob mob : crew) if (mob instanceof Gunner && !atGun(mob) && ShipBridge.takeSeat(ship, mob, seat.getInt("Id"))) break;
        }
    }

    private boolean atGun(Mob mob) {
        for (var tag : ShipBridge.getSeats(ship)) {
            CompoundTag seat = (CompoundTag) tag;
            if (seat.hasUUID("Occupant") && seat.getUUID("Occupant").equals(mob.getUUID())) return seat.getString("Type").equals("GUNNER");
        }
        return false;
    }

    // ---------------------------------------------------------------- 매 틱

    public Mood mood() {
        return mood;
    }

    @Nullable
    public Ship target() {
        return target;
    }

    public Captain captain() {
        return captain;
    }

    public List<Mob> crew() {
        return crew;
    }

    public Helm helm() {
        return helm;
    }

    public boolean isOver() {
        return over;
    }

    /** 만남이 이 배에서 시작되었을 때 쫓을 배를 정해 준다 */
    public void hunt(Ship prey) {
        target = prey;
        met = sailors(prey).stream().map(Entity::getUUID).toList();
        metAt = prey.blockPosition();
        enter(Mood.HUNT);
    }

    void tick() {
        if (over) return;
        if (ship.isRemoved()) {
            disband();
            return;
        }
        if (ship.isSinking() || ship.isSunken()) {
            defeated("sunk");
            return;
        }
        crew.removeIf(mob -> mob.isRemoved() || mob.isDeadOrDying());
        if (crew.stream().noneMatch(this::holdsShip)) {
            defeated("beaten");
            return;
        }
        if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            vanish();
            return;
        }
        Player closest = level.getNearestPlayer(ship.getX(), ship.getY(), ship.getZ(), 512, p -> !((Player) p).isSpectator());
        double away = closest == null ? Double.MAX_VALUE : Math.sqrt(closest.distanceToSqr(ship));
        lonely = away > Config.GIVE_UP_DISTANCE.get() + 40 || !level.isPositionEntityTicking(ship.blockPosition()) ? lonely + 1 : 0;
        if (lonely > 100) {
            vanish();
            return;
        }
        moodTicks++;
        if (ship.getDamage() > damage + 0.5F) anger();
        damage = ship.getDamage();
        for (Mob mob : crew) if (mob.getLastHurtByMob() instanceof Player && mob.tickCount - mob.getLastHurtByMobTimestamp() < 5) anger();
        repel();

        if (captain.isDeadOrDying() || captain.isRemoved() || captain.getVehicle() != ship) {
            // 키를 잡을 사람이 없으면 배는 떠돌고, 남은 선원은 그 자리에서 싸운다
            if (target != null && valid(target)) fire(target);
            else target = seek(48);
            return;
        }
        if (target != null && !valid(target)) {
            target = null;
            if (mood != Mood.LEAVE) enter(Mood.LEAVE);
        }
        switch (mood) {
            case PROWL -> prowl();
            case HUNT -> hunt();
            case BOARD -> board();
            case PARLEY -> parley();
            case SALVAGE -> salvage();
            case LEAVE -> leave(away);
        }
    }

    private void enter(Mood next) {
        if (mood == next) return;
        mood = next;
        moodTicks = 0;
        near = 0;
    }

    private void anger() {
        provoked = true;
        angeredAt = level.getGameTime();
    }

    private boolean holdsShip(Mob mob) {
        return mob.getVehicle() == ship || mob.getY() > ship.getY() - 1 && mob.distanceToSqr(ship) < Mth.square(helm.hull().half() + 6) && gapTo(mob.getBoundingBox()) < 1.5;
    }

    // ---------------------------------------------------------------- 쫓을 배

    /** 사람이 탄 배만 쫓는다. 노 젓는 배와 구경하는 사람은 건드리지 않는다. */
    public static boolean isPrey(Ship ship) {
        return !ship.isRemoved() && !ship.isSinking() && !ship.isSunken() && PirateMark.of(ship) == PirateMark.NONE && !ship.getType().is(NotSoFriendlyShips.LEFT_ALONE) && !sailors(ship).isEmpty();
    }

    /** 배에 앉았거나 갑판에 선 사람들 */
    public static List<ServerPlayer> sailors(Ship ship) {
        List<ServerPlayer> out = new ArrayList<>();
        List<AABB> hull = null;
        for (var player : ship.level().players()) {
            if (!(player instanceof ServerPlayer sailor) || player.isSpectator() || player.isCreative() || player.isDeadOrDying() || player.distanceToSqr(ship) > 48 * 48) continue;
            if (player.getVehicle() == ship) {
                out.add(sailor);
                continue;
            }
            if (hull == null) hull = ShipBridge.getHullBoxes(ship);
            for (AABB box : hull) if (box.inflate(0.5, 0, 0.5).expandTowards(0, 3, 0).intersects(player.getBoundingBox())) {
                out.add(sailor);
                break;
            }
        }
        return out;
    }

    private boolean valid(Ship prey) {
        if (prey.isRemoved() || prey.level() != level || prey.isSinking() || prey.isSunken()) return false;
        if (level.getGameTime() % 10 == 0) idle = sailors(prey).isEmpty() ? idle + 10 : 0;
        return idle < 300;
    }

    @Nullable
    private Ship seek(double far) {
        if (level.getGameTime() % 20 != 0) return target;
        Ship best = null;
        for (Ship other : level.getEntitiesOfClass(Ship.class, helm.reach(far), PirateShip::isPrey))
            if (best == null || other.distanceToSqr(ship) < best.distanceToSqr(ship)) best = other;
        return best;
    }

    private List<Ship> others(boolean withTarget) {
        return level.getEntitiesOfClass(Ship.class, helm.reach(64), other -> other != ship && (withTarget || other != target));
    }

    // ---------------------------------------------------------------- 하는 일

    private void prowl() {
        Ship seen = seek(110);
        if (seen != null) {
            hunt(seen);
            return;
        }
        if (moodTicks % 400 == 1 || goal.distanceToSqr(ship.position()) < 400)
            goal = ship.position().add(Helm.heading(ship.getYRot() + (level.random.nextFloat() - 0.5F) * 160).scale(90));
        helm.sail(goal, null, 2, others(true));
        if (moodTicks > 20 * 300) enter(Mood.LEAVE);
    }

    private void hunt() {
        double far = Math.sqrt(target.distanceToSqr(ship));
        chase++;
        if (PirateWaters.isSafe(level, target.getX(), target.getZ()) || far > Config.GIVE_UP_DISTANCE.get() || chase > Config.GIVE_UP_SECONDS.get() * 20) {
            say("gave_up");
            enter(Mood.LEAVE);
            return;
        }
        if (ship.getDamage() > ship.getAttributes().maxHealth * profile.manner().courage()) {
            say("flees");
            enter(Mood.LEAVE);
            return;
        }
        if (hailedAt < 0 && far < 90) {
            hailedAt = level.getGameTime();
            level.playSound(null, target.getX(), target.getY() + 4, target.getZ(), SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(Math.floorMod(ship.getUUID().hashCode(), 8)).value(), SoundSource.HOSTILE, 4, 0.7F);
            say(profile.manner().mercy() ? "hail" : "hail_merciless");
        }
        if (lookForFlotsam()) return;
        // 쏘지 않고 돛을 내리면 받아들인다
        boolean still = Math.abs(target.getSpeed()) < 0.04F && ShipBridge.getSailState(target) == 0;
        yielded = still && hailedAt >= 0 && level.getGameTime() - angeredAt > 200 ? yielded + 1 : 0;
        if (profile.manner().mercy() && yielded > YIELD) {
            say("yield");
            enter(Mood.PARLEY);
            return;
        }
        near = still || far < helm.hull().half() + 14 ? near + 1 : 0;
        if (profile.manner().boards() > leaped && near > (profile.manner().mercy() && !provoked ? 200 : 100)) {
            enter(Mood.BOARD);
            return;
        }
        abeam(profile.manner().range() + helm.hull().beam() / 2, others(true));
        fire(target);
    }

    /** 옆을 나란히 두고 거리를 지킨다 */
    private void abeam(double range, List<Ship> mind) {
        Vec3 rel = ship.position().subtract(target.position());
        double far = Math.max(1, rel.horizontalDistance());
        Vec3 out = new Vec3(rel.x / far, 0, rel.z / far);
        boolean moving = target.getSpeed() > 0.06F;
        Vec3 along = moving ? Helm.heading(target.getYRot()) : new Vec3(-out.z, 0, out.x);
        if (!moving && along.dot(Helm.heading(ship.getYRot())) < 0) along = along.scale(-1);
        if (far > range * 1.9) {
            Vec3 ahead = along.scale(moving ? target.getSpeed() * Math.min(far / 0.4, 160) : 0);
            helm.sail(target.position().add(ahead).add(out.scale(range)), null, 4, mind);
            return;
        }
        Vec3 way = along.add(out.scale(Mth.clamp((range - far) / range * 1.6, -1.2, 1.2)));
        double lead = rel.dot(along);
        // 앞뒤로 어긋나서 대포가 닿지 않으면, 잠깐 옆으로 틀어 한 번 쏘고 다시 쫓는다
        boolean loaded = ship instanceof Cannonable && mood == Mood.HUNT && level.getGameTime() >= nextBroadside;
        astern = moving && loaded && (Math.abs(lead) > 8 || astern > 40) ? astern + 1 : Math.min(astern, 0);
        if (astern > 240) astern = -200;
        else if (astern < 0) astern++;
        if (astern > 40) {
            Vec3 spot = target.position().add(Helm.heading(target.getYRot()).scale(target.getSpeed() * 25)).subtract(ship.position());
            float bearing = Helm.yawTo(spot.x, spot.z);
            float facing = bearing + (Mth.wrapDegrees(bearing - ship.getYRot()) > 0 ? -90 : 90);
            helm.sail(ship.position().add(Helm.heading(facing).scale(60)), facing, 4, mind);
            return;
        }
        int power = !moving ? 2 : lead > 14 ? 1 : lead > 5 ? 2 : lead < -6 ? 4 : 3;
        helm.sail(target.position().add(way.scale(60)), Helm.yawTo(way.x, way.z), power, mind);
    }

    private void fire(Ship prey) {
        long now = level.getGameTime();
        if (now % 3 != 0 || now < nextBroadside || hailedAt >= 0 && warned && !provoked && now - hailedAt < GRACE || !(ship instanceof Cannonable)) return;
        if (now % 60 == 0) {
            errorYaw = (float) level.random.nextGaussian() * profile.guns().error() * 0.5F;
            errorPitch = (float) level.random.nextGaussian() * profile.guns().error() * 0.35F;
        }
        LivingEntity shooter = !captain.isDeadOrDying() && captain.getVehicle() == ship ? captain : crew.stream().filter(mob -> mob instanceof Gunner && mob.getVehicle() == ship).findFirst().orElse(null);
        if (shooter == null) return;
        // 첫 발은 뱃머리 앞에 떨어뜨리는 경고다
        boolean warning = !warned && !provoked && profile.manner().mercy();
        CannonBallItem.Type ammo = profile.guns().ammo() instanceof CannonBallItem ball ? ball.getType() : CannonBallItem.Type.BALL;
        Gunnery.Aim aim = Gunnery.aim(ship, prey, ammo, warning ? 60 : 52, warning ? 14 + prey.getBbWidth() : 0);
        if (aim == null) return;
        ShipBridge.setBroadsideAim(ship, aim.starboard(), aim.pitch() + (warning ? 0 : errorPitch), aim.rotation() + (warning ? 0 : errorYaw));
        if (!aim.bears() || Config.AVOID_CLAIMS.get() && Claims.isClaimed(level, prey.blockPosition())) return;
        ShipBridge.setAmmoPreference(shooter, ammo.name());
        int fired = 0;
        if (warning) {
            for (var tag : ShipBridge.getCannons(ship)) {
                CompoundTag gun = (CompoundTag) tag;
                if (fired == 0 && gun.getBoolean("Starboard") == aim.starboard() && gun.getBoolean("Ready")) fired = one(shooter, gun.getInt("Slot"));
            }
        } else fired = ShipBridge.fireBroadside(ship, shooter, aim.starboard());
        if (fired > 0) nextBroadside = now + Config.BROADSIDE_SECONDS.get() * 20L;
        if (fired > 0 && !warned) {
            warned = true;
            hailedAt = now;
        }
    }

    private int one(LivingEntity shooter, int slot) {
        for (var gun : ((Cannonable) ship).getCannons()) if (gun.getSlotIndex() == slot) {
            gun.trigger(shooter);
            return 1;
        }
        return 0;
    }

    // ---------------------------------------------------------------- 뱃전 넘기

    private void board() {
        boolean slow = target.getSpeed() < 0.12F;
        if (!slow && moodTicks > 100 || moodTicks > 20 * 60 || leaped >= profile.manner().boards()) {
            near = 0;
            enter(Mood.HUNT);
            return;
        }
        double gap = gapTo(target);
        if (gap < LEAP_GAP) {
            helm.heaveTo();
            if (moodTicks % 12 == 0) leap();
        } else abeam(helm.hull().beam() / 2 + 3, others(false));
        if (gap > 12) fire(target);
    }

    private void leap() {
        Mob jumper = null;
        for (Mob mob : crew) if (mob instanceof Deckhand && mob.getVehicle() == ship && (jumper == null || mob.distanceToSqr(target) < jumper.distanceToSqr(target))) jumper = mob;
        List<ServerPlayer> sailors = sailors(target);
        if (jumper == null || sailors.isEmpty()) {
            leaped = profile.manner().boards();
            return;
        }
        // 사람 가까이의 빈자리로 뛴다
        ServerPlayer prey = sailors.get(level.random.nextInt(sailors.size()));
        Vec3 land = null;
        ListTag seats = ShipBridge.getSeats(target);
        for (int i = 0; i < seats.size(); i++) {
            CompoundTag seat = seats.getCompound(i);
            if (seat.hasUUID("Occupant") || seat.getBoolean("Blocked")) continue;
            Vec3 at = new Vec3(seat.getDouble("X"), seat.getDouble("Y"), seat.getDouble("Z"));
            if (land == null || at.distanceToSqr(jumper.position()) + at.distanceToSqr(prey.position()) < land.distanceToSqr(jumper.position()) + land.distanceToSqr(prey.position())) land = at;
        }
        if (land == null) land = prey.position();
        ((Pirate) jumper).post().loose = true;
        Vec3 from = jumper.position();
        jumper.stopRiding();
        jumper.setPos(from.x, Math.max(from.y + 0.6, ship.getY() + 1.8), from.z);
        fling(jumper, land.add(0, 0.8, 0));
        jumper.setTarget(prey);
        jumper.playSound(SoundEvents.ZOMBIE_INFECT, 1.5F, 0.6F);
        leaped++;
    }

    /** 정한 자리에 떨어지도록 던진다. 공기 저항과 중력은 바닐라 값이다. */
    private static void fling(Mob mob, Vec3 to) {
        Vec3 d = to.subtract(mob.position());
        int time = Mth.clamp((int) (d.horizontalDistance() * 1.6) + 8, 12, 26);
        double carry = 0, drop = 0, lift = 0, fall = 0, up = 1, side = 1;
        for (int t = 0; t < time; t++) {
            carry += side;
            side *= 0.91;
            lift += up;
            drop += fall;
            up *= 0.98;
            fall = (fall + 0.08) * 0.98;
        }
        mob.setDeltaMovement(d.x / carry, (d.y + drop) / lift, d.z / carry);
        mob.hasImpulse = true;
        mob.hurtMarked = true;
        mob.setOnGround(false);
    }

    /** 배에 올라온 사람을 막는다 */
    private void repel() {
        if (level.getGameTime() % 10 != 0) return;
        List<ServerPlayer> intruders = sailors(ship);
        for (Mob mob : crew) {
            Pirate.Post post = ((Pirate) mob).post();
            ServerPlayer nearest = null;
            for (ServerPlayer player : intruders) if (nearest == null || player.distanceToSqr(mob) < nearest.distanceToSqr(mob)) nearest = player;
            if (nearest != null) {
                anger();
                mob.setTarget(nearest);
                boolean bow = mob instanceof Gunner;
                if (!bow && !post.loose && mob.getVehicle() == ship && nearest.distanceToSqr(mob) < (mob == captain ? 25 : 100)) {
                    post.loose = true;
                    mob.stopRiding();
                }
            } else if (post.loose && mob.getVehicle() == null && gapTo(mob.getBoundingBox()) < 1.5 && ship.getPassengers().size() < ship.getMaxPassengers()) {
                // 아직 건너편 갑판에서 싸우는 중이면 그대로 둔다
                if (mob.getTarget() != null && mob.getTarget().isAlive() && mob.getY() > ship.getY()) continue;
                post.loose = false;
                if (!mob.startRiding(ship)) post.loose = true;
            }
        }
    }

    private double gapTo(Ship other) {
        double best = Double.MAX_VALUE;
        for (AABB box : ShipBridge.getHullBoxes(other)) best = Math.min(best, gapTo(box));
        return best;
    }

    private double gapTo(AABB box) {
        double best = Double.MAX_VALUE;
        for (AABB own : ShipBridge.getHullBoxes(ship)) {
            double dx = Math.max(0, Math.max(own.minX - box.maxX, box.minX - own.maxX)), dz = Math.max(0, Math.max(own.minZ - box.maxZ, box.minZ - own.maxZ));
            best = Math.min(best, Math.hypot(dx, dz));
        }
        return best;
    }

    // ---------------------------------------------------------------- 싸우지 않고 끝내기

    private void parley() {
        if (level.getGameTime() - angeredAt < 20 || target.getSpeed() > 0.1F) {
            say("betrayed");
            provoked = true;
            anger();
            yielded = 0;
            enter(Mood.HUNT);
            return;
        }
        double gap = gapTo(target);
        if (gap > 9) {
            abeam(helm.hull().beam() / 2 + 8, others(true));
            near = 0;
            // 끝내 다가가지 못하면 그냥 보내 준다
            if (moodTicks > 20 * 90) enter(Mood.LEAVE);
            return;
        }
        helm.heaveTo();
        if (++near < 60) return;
        say(toll() ? "toll" : "toll_empty");
        enter(Mood.LEAVE);
    }

    /** 짐칸에서 몇 묶음을 옮겨 싣는다. 나중에 이 배를 잡으면 되찾을 수 있다. */
    private boolean toll() {
        if (!(target instanceof Container from) || !(ship instanceof Container to)) return false;
        List<Integer> full = new ArrayList<>();
        for (int i = 0; i < from.getContainerSize(); i++) if (!from.getItem(i).isEmpty()) full.add(i);
        int take = Mth.ceil(full.size() * Config.TOLL_SHARE.get());
        for (int n = 0; n < take; n++) {
            int slot = full.remove(level.random.nextInt(full.size()));
            ItemStack stack = from.getItem(slot).copy();
            from.setItem(slot, ItemStack.EMPTY);
            if (!stow(to, stack)) target.spawnAtLocation(stack);
        }
        level.playSound(null, target.getX(), target.getY() + 2, target.getZ(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.HOSTILE, 2, 0.8F);
        return take > 0;
    }

    /** 바다에 던진 값진 짐은 해적의 눈을 돌린다 */
    private boolean lookForFlotsam() {
        if (level.getGameTime() % 20 != 0 || hailedAt < 0) return false;
        int worth = 0;
        ItemEntity nearest = null;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, helm.reach(72), item -> item.isInWater() && item.getOwner() instanceof Player)) {
            worth += item.getItem().is(NotSoFriendlyShips.TEMPTING) ? item.getItem().getCount() * 8 : item.getItem().getCount();
            if (nearest == null || item.distanceToSqr(ship) < nearest.distanceToSqr(ship)) nearest = item;
        }
        if (worth < 64) return false;
        flotsam = nearest;
        say("flotsam");
        enter(Mood.SALVAGE);
        return true;
    }

    private void salvage() {
        if (flotsam == null || flotsam.isRemoved()) {
            flotsam = null;
            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, helm.reach(72), item -> item.isInWater() && item.getOwner() instanceof Player))
                if (flotsam == null || item.distanceToSqr(ship) < flotsam.distanceToSqr(ship)) flotsam = item;
            if (flotsam == null) {
                enter(Mood.LEAVE);
                return;
            }
        }
        if (moodTicks > 20 * 120) {
            enter(Mood.LEAVE);
            return;
        }
        // 가까운데 옆이나 뒤에 있으면 맴돌지 않게 멈춰서 뱃머리부터 돌린다
        Vec3 to = flotsam.position().subtract(ship.position());
        boolean close = to.horizontalDistanceSqr() < 30 * 30, beside = Mth.degreesDifferenceAbs(Helm.yawTo(to.x, to.z), ship.getYRot()) > 35;
        helm.sail(flotsam.position(), null, close ? beside ? 0 : 1 : 3, others(true));
        if (level.getGameTime() % 5 != 0 || !(ship instanceof Container hold)) return;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, helm.reach(12), item -> item.isInWater() && gapTo(item.getBoundingBox()) < 5)) {
            if (stow(hold, item.getItem().copy())) item.discard();
            level.playSound(null, item.getX(), item.getY(), item.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.HOSTILE, 1, 0.6F);
        }
    }

    private void leave(double away) {
        if (level.getGameTime() - angeredAt < 5 && target != null && Math.sqrt(target.distanceToSqr(ship)) < 40) fire(target);
        Player from = level.getNearestPlayer(ship, 256);
        if (from != null && (moodTicks % 100 == 1)) {
            Vec3 out = ship.position().subtract(from.position()).multiply(1, 0, 1);
            goal = ship.position().add((out.lengthSqr() < 1 ? Helm.heading(ship.getYRot()) : out.normalize()).scale(120));
        }
        helm.sail(goal, null, 4, others(true));
        // 멀어진 뒤에야 사라진다
        if (away > 110 && moodTicks > 200) vanish();
    }

    // ---------------------------------------------------------------- 끝

    private void say(String line) {
        if (target == null) return;
        Component text = Component.translatable("message.notsofriendlyships.says", name, Component.translatable("message.notsofriendlyships." + line));
        for (ServerPlayer player : sailors(target)) player.sendSystemMessage(text);
    }

    /** 가라앉거나 선원을 모두 잃었다. 짐은 이긴 사람의 것이다. */
    private void defeated(String line) {
        PirateMark.set(ship, PirateMark.BEATEN);
        ship.getPersistentData().putLong(Fleet.BEATEN_AT, level.getGameTime());
        ship.updateControls(false, false, false, false, null);
        if (target != null) for (ServerPlayer player : sailors(target)) player.displayClientMessage(Component.translatable("message.notsofriendlyships." + line), false);
        if (ship.isSinking() && target != null) Wrecks.crew(ship, sailors(target).stream().map(Entity::getUUID).toList());
        disband();
    }

    private void disband() {
        for (Mob mob : crew) {
            Pirate.Post post = ((Pirate) mob).post();
            post.loose = true;
        }
        if (!met.isEmpty()) Logbook.of(level.getServer()).met(level, metAt, met);
        over = true;
    }

    /** 아무도 보지 않을 때 배와 선원을 함께 치운다. 짐은 쏟지 않는다. */
    public void vanish() {
        for (Mob mob : crew) if (holdsShip(mob)) mob.discard();
        if (ship instanceof Container hold) hold.clearContent();
        ship.discard();
        disband();
    }
}
