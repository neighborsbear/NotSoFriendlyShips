package com.neighborsbear.notsofriendlyships.crew;

import com.talhanation.smallships.api.ShipBridge;
import com.talhanation.smallships.world.entity.ship.Ship;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.BowItem;

import net.minecraft.world.phys.AABB;

import java.util.EnumSet;

/** 갑판은 엔티티라서 바닐라의 길 찾기가 보지 못한다. 갑판 위에서는 곧장 다가가 싸운다. */
final class DeckFightGoal extends Goal {
    private final PathfinderMob mob;
    private int wait, checked;
    private boolean onDeck;

    DeckFightGoal(PathfinderMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        if (target == null || !target.isAlive() || mob.isPassenger() || mob.distanceToSqr(target) > 400 || mob.getMainHandItem().getItem() instanceof BowItem) return false;
        if (mob.tickCount - checked >= 10 || checked == 0) {
            checked = mob.tickCount;
            AABB feet = mob.getBoundingBox().inflate(0.3, 0, 0.3).expandTowards(0, -2, 0);
            onDeck = mob.level().getEntitiesOfClass(Ship.class, feet.inflate(24, 8, 24), ship -> ShipBridge.getHullBoxes(ship).stream().anyMatch(feet::intersects)).size() > 0;
        }
        return onDeck;
    }

    @Override
    public void start() {
        mob.setAggressive(true);
        mob.getNavigation().stop();
    }

    @Override
    public void stop() {
        mob.setAggressive(false);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null) return;
        mob.getLookControl().setLookAt(target, 30, 30);
        if (wait > 0) wait--;
        // 뱃전과 선루의 난간 너머로도 닿게 바닐라보다 조금 멀리 친다
        if (mob.getBoundingBox().inflate(1.6, 1, 1.6).intersects(target.getBoundingBox())) {
            if (wait > 0) return;
            wait = 20;
            mob.swing(InteractionHand.MAIN_HAND);
            mob.doHurtTarget(target);
            return;
        }
        mob.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1);
        if (mob.horizontalCollision && mob.onGround()) mob.getJumpControl().jump();
    }
}
