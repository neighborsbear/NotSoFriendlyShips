package com.neighborsbear.notsofriendlyships.crew;

import com.talhanation.smallships.api.ShipBridge;
import com.talhanation.smallships.world.entity.ship.Ship;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** 해적 선원이면 누구나 하는 일. 몸은 바닐라 좀비와 스켈레톤이다. */
public interface Pirate {
    /** 바다의 기후에 따라 다른 언데드가 배를 탄다 */
    int TEMPERATE = 0, COLD = 1, WARM = 2;
    /** 물에 잠긴 해적. 기후와 상관없이 물속에서도 싸운다. */
    int DROWNED = 3;

    Post post();

    int climate();

    void setClimate(int climate);

    default boolean isCaptain() {
        return false;
    }

    /** 선원의 자리. 저장하지 않는다. 다시 불러온 배는 새로 만나는 배가 아니다. */
    final class Post {
        @Nullable
        public Ship ship;
        /** 자리에서 일어나 싸우는 중 */
        public boolean loose;
        /** 바다에서 만난 해적인지. 알로 부른 해적은 그냥 몬스터로 남는다. */
        public boolean atSea;
        /** 바다 밑에서 지키는 배와 그 자리. 이것은 저장된다. */
        @Nullable
        public UUID wreck;
        @Nullable
        public BlockPos home;
        /** 지키는 배가 마지막으로 이 선원을 찾은 때 */
        public long seen;

        boolean takes(Entity vehicle) {
            return vehicle == ship && !loose;
        }
    }

    static void prepare(Mob mob) {
        mob.addTag(ShipBridge.STAY_ON_DECK_TAG);
        mob.setCanPickUpLoot(false);
    }

    /** 물에서 부른 해적은 물에 잠긴 해적이다 */
    static void settle(Mob mob, ServerLevelAccessor level) {
        if (level.getFluidState(mob.blockPosition()).is(FluidTags.WATER)) ((Pirate) mob).setClimate(DROWNED);
    }

    static void save(Mob mob, CompoundTag tag) {
        Post post = ((Pirate) mob).post();
        tag.putInt("Climate", ((Pirate) mob).climate());
        tag.putBoolean("AtSea", post.atSea);
        if (post.wreck != null) tag.putUUID("Wreck", post.wreck);
        if (post.home != null) tag.put("Home", NbtUtils.writeBlockPos(post.home));
    }

    static void load(Mob mob, CompoundTag tag) {
        Post post = ((Pirate) mob).post();
        ((Pirate) mob).setClimate(tag.getInt("Climate"));
        post.atSea = tag.getBoolean("AtSea");
        post.wreck = tag.hasUUID("Wreck") ? tag.getUUID("Wreck") : null;
        post.home = NbtUtils.readBlockPos(tag, "Home").orElse(null);
        post.seen = mob.level().getGameTime();
    }

    /** 지키는 배가 있는 동안은 사람이 멀어져도 사라지지 않는다 */
    static boolean isOnGuard(Mob mob) {
        Post post = ((Pirate) mob).post();
        return post.wreck != null && mob.level().getGameTime() - post.seen < 200;
    }

    static Component name(Mob mob) {
        return Component.translatable(mob.getType().getDescriptionId() + (((Pirate) mob).climate() == DROWNED ? ".drowned" : ""));
    }

    static void goals(PathfinderMob mob, GoalSelector goals, GoalSelector targets) {
        goals.addGoal(0, new Deep.FightGoal(mob));
        goals.addGoal(1, new DeckFightGoal(mob));
        goals.addGoal(6, new Deep.DriftGoal(mob));
        goals.addGoal(7, new WaterAvoidingRandomStrollGoal(mob, 0.8));
        goals.addGoal(8, new LookAtPlayerGoal(mob, Player.class, 24));
        goals.addGoal(9, new RandomLookAroundGoal(mob));
        targets.addGoal(1, new HurtByTargetGoal(mob, Deckhand.class, Gunner.class, Captain.class));
        targets.addGoal(2, new NearestAttackableTargetGoal<>(mob, Player.class, 10, true, false, null));
    }
}
