package com.neighborsbear.notsofriendlyships.crew;

import com.talhanation.smallships.api.ShipBridge;
import com.talhanation.smallships.world.entity.ship.Ship;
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
import org.jetbrains.annotations.Nullable;

/** 해적 선원이면 누구나 하는 일. 몸은 바닐라 좀비와 스켈레톤이다. */
public interface Pirate {
    /** 바다의 기후에 따라 다른 언데드가 배를 탄다 */
    int TEMPERATE = 0, COLD = 1, WARM = 2;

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

        boolean takes(Entity vehicle) {
            return vehicle == ship && !loose;
        }
    }

    static void prepare(Mob mob) {
        mob.addTag(ShipBridge.STAY_ON_DECK_TAG);
        mob.setCanPickUpLoot(false);
    }

    static void goals(PathfinderMob mob, GoalSelector goals, GoalSelector targets) {
        goals.addGoal(1, new DeckFightGoal(mob));
        goals.addGoal(7, new WaterAvoidingRandomStrollGoal(mob, 0.8));
        goals.addGoal(8, new LookAtPlayerGoal(mob, Player.class, 24));
        goals.addGoal(9, new RandomLookAroundGoal(mob));
        targets.addGoal(1, new HurtByTargetGoal(mob, Deckhand.class, Gunner.class, Captain.class));
        targets.addGoal(2, new NearestAttackableTargetGoal<>(mob, Player.class, 10, true, false, null));
    }
}
