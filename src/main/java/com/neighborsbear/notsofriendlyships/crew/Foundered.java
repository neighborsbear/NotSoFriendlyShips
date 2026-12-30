package com.neighborsbear.notsofriendlyships.crew;

import com.neighborsbear.notsofriendlyships.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FleeSunGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RestrictSunGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** 바다 밑에서 올라온 스켈레톤. 해적이 아니어서 배에 타지 않고, 심해활로 물속에서 곧게 쏘며 밤에 뭍의 사람을 노린다. */
public class Foundered extends Skeleton {
    public Foundered(EntityType<? extends Foundered> type, Level level) {
        super(type, level);
        moveControl = new Deep.Control(this);
        setPathfindingMalus(PathType.WATER, 0);
    }

    @Override
    public void travel(Vec3 input) {
        if (!Deep.travel(this)) super.travel(input);
    }

    @Override
    public void updateSwimming() {
        Deep.pose(this);
    }

    @Override
    public boolean isVisuallySwimming() {
        return isSwimming() && !isPassenger();
    }

    /** 헤엄칠 때는 물살에 밀리지 않는다 */
    @Override
    public boolean isPushedByFluid() {
        return !isSwimming();
    }

    @Override
    public boolean checkSpawnObstruction(LevelReader level) {
        return level.isUnobstructed(this);
    }

    /** 스트레이로 바뀌지 않는다 */
    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new Deep.FightGoal(this));
        goalSelector.addGoal(2, new RestrictSunGoal(this));
        goalSelector.addGoal(3, new FleeSunGoal(this, 1.0));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Wolf.class, 6.0F, 1.0, 1.2));
        goalSelector.addGoal(5, new Deep.DriftGoal(this));
        // 물에서 떠도는 동안에는 걷지 않는다
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0) {
            @Override
            public boolean canUse() {
                return !Deep.swims(Foundered.this) && super.canUse();
            }
        });
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::wants));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Turtle.class, 10, true, false, Turtle.BABY_ON_LAND_SELECTOR));
    }

    /** 밤이거나, 물에 들어간 사람만 노린다 */
    private boolean wants(@Nullable LivingEntity target) {
        return target != null && (!level().isDay() || target.isInWater());
    }

    /** 바닐라 활 대신 심해활을 든다. 장비가 떨어질 확률은 바닐라와 같다. */
    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        super.populateDefaultEquipmentSlots(random, difficulty);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Content.FATHOM_BOW.get()));
    }

    /** 물에서 나온다. 자연 생성은 어두워진 뒤 바다 깊은 곳에서만 한다. */
    public static boolean canSpawn(EntityType<Foundered> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (!level.getFluidState(pos.below()).is(FluidTags.WATER) && !MobSpawnType.isSpawner(reason)) return false;
        boolean ok = level.getDifficulty() != Difficulty.PEACEFUL
                && (MobSpawnType.ignoresLightRequirements(reason) || Monster.isDarkEnoughToSpawn(level, pos, random))
                && (MobSpawnType.isSpawner(reason) || level.getFluidState(pos).is(FluidTags.WATER));
        if (!ok || MobSpawnType.isSpawner(reason) || reason == MobSpawnType.REINFORCEMENT) return ok;
        return random.nextInt(40) == 0 && pos.getY() < level.getSeaLevel() - 5;
    }
}
