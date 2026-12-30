package com.neighborsbear.notsofriendlyships.crew;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** 물에 잠긴 해적과 가라앉은 스켈레톤이 물속에서 움직이고 싸우는 법. 물 밖에서는 다른 해적과 같다. */
final class Deep {
    private static final double PACE = 0.15;

    static boolean swims(PathfinderMob mob) {
        return (mob instanceof Foundered || mob instanceof Pirate pirate && pirate.climate() == Pirate.DROWNED) && mob.isInWater() && !mob.isPassenger();
    }

    /** 가라앉지 않고 가려던 쪽으로 미끄러진다 */
    static boolean travel(PathfinderMob mob) {
        if (!swims(mob) || !mob.isControlledByLocalInstance()) return false;
        mob.move(MoverType.SELF, mob.getDeltaMovement());
        mob.setDeltaMovement(mob.getDeltaMovement().scale(0.9));
        mob.calculateEntityAnimation(true);
        return true;
    }

    /** 헤엄치는 자세로 눕는지 */
    static void pose(PathfinderMob mob) {
        if (!mob.level().isClientSide()) mob.setSwimming(swims(mob) && mob.isUnderWater() && mob.getDeltaMovement().lengthSqr() > 0.004);
    }

    static final class Control extends MoveControl {
        private final PathfinderMob body;

        Control(PathfinderMob mob) {
            super(mob);
            body = mob;
        }

        @Override
        public void tick() {
            if (!swims(body)) {
                super.tick();
                return;
            }
            if (operation != Operation.MOVE_TO) return;
            operation = Operation.WAIT;
            Vec3 way = new Vec3(wantedX - body.getX(), wantedY - body.getY(), wantedZ - body.getZ());
            if (way.lengthSqr() < 0.04) return;
            float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
            body.setYRot(rotlerp(body.getYRot(), yaw, 20));
            body.yBodyRot = body.getYRot();
            Vec3 want = way.normalize().scale(PACE * speedModifier);
            // 바위나 뱃전에 막히면 타고 넘는다
            if (body.horizontalCollision) want = want.add(0, 0.14, 0);
            body.setDeltaMovement(body.getDeltaMovement().lerp(want, 0.25));
        }
    }

    /** 칼을 든 선원은 파고들고, 활을 든 포수는 거리를 두고 쏜다 */
    static final class FightGoal extends Goal {
        private final PathfinderMob mob;
        private int wait, drawn;

        FightGoal(PathfinderMob mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = mob.getTarget();
            return target != null && target.isAlive() && swims(mob);
        }

        @Override
        public void start() {
            mob.setAggressive(true);
            mob.getNavigation().stop();
            drawn = 0;
        }

        @Override
        public void stop() {
            mob.setAggressive(false);
            mob.stopUsingItem();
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
            if (mob.getMainHandItem().getItem() instanceof BowItem) shoot(target);
            else strike(target);
        }

        private void strike(LivingEntity target) {
            if (mob.getBoundingBox().inflate(0.9, 0.5, 0.9).intersects(target.getBoundingBox())) {
                if (wait > 0) return;
                wait = 20;
                mob.swing(InteractionHand.MAIN_HAND);
                mob.doHurtTarget(target);
                return;
            }
            mob.getMoveControl().setWantedPosition(target.getX(), target.getY(0.3), target.getZ(), mob.distanceToSqr(target) > 64 ? 1.3 : 1);
            // 물가나 뱃전 앞에서는 뛰어오른다
            if (target.getY() > mob.getY() + 0.5 && mob.horizontalCollision && !mob.isUnderWater()) mob.setDeltaMovement(mob.getDeltaMovement().x, 0.42, mob.getDeltaMovement().z);
        }

        private void shoot(LivingEntity target) {
            double far = mob.distanceTo(target);
            boolean seen = mob.getSensing().hasLineOfSight(target);
            Vec3 away = mob.position().subtract(target.position()).normalize();
            if (!seen || far > 14) mob.getMoveControl().setWantedPosition(target.getX(), target.getY() + 1, target.getZ(), 0.9);
            else if (far < 6) mob.getMoveControl().setWantedPosition(mob.getX() + away.x * 4, mob.getY() + 0.5, mob.getZ() + away.z * 4, 0.8);
            if (!seen) {
                drawn = 0;
                mob.stopUsingItem();
            } else if (drawn > 0) {
                if (++drawn < 22) return;
                drawn = 0;
                wait = 30;
                mob.stopUsingItem();
                ((RangedAttackMob) mob).performRangedAttack(target, 1);
            } else if (wait == 0 && far < 20) {
                drawn = 1;
                mob.startUsingItem(InteractionHand.MAIN_HAND);
            }
        }
    }

    /** 싸울 상대가 없으면 지키는 곳 둘레를 떠다닌다 */
    static final class DriftGoal extends Goal {
        private final PathfinderMob mob;
        private Vec3 to = Vec3.ZERO;
        private int left;

        DriftGoal(PathfinderMob mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!swims(mob) || mob.getTarget() != null) return false;
            boolean strayed = mob.hasRestriction() && !mob.isWithinRestriction();
            if (!strayed && mob.getRandom().nextInt(40) != 0) return false;
            Vec3 from = mob.hasRestriction() ? Vec3.atCenterOf(mob.getRestrictCenter()) : mob.position();
            to = from.add(mob.getRandom().nextInt(17) - 8, mob.getRandom().nextInt(6) - 1, mob.getRandom().nextInt(17) - 8);
            return mob.level().getFluidState(BlockPos.containing(to)).is(FluidTags.WATER);
        }

        @Override
        public void start() {
            left = 160;
        }

        @Override
        public boolean canContinueToUse() {
            return --left > 0 && swims(mob) && mob.getTarget() == null && mob.position().distanceToSqr(to) > 1;
        }

        @Override
        public void tick() {
            mob.getMoveControl().setWantedPosition(to.x, to.y, to.z, 0.35);
        }
    }

    private Deep() {
    }
}
