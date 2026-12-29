package com.neighborsbear.notsofriendlyships.crew;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.entity.monster.Skeleton;

/** 선장. 키를 잡고, 배에 오른 사람과 직접 칼을 맞댄다. */
public class Captain extends Skeleton implements Pirate {
    private static final EntityDataAccessor<Integer> CLIMATE = SynchedEntityData.defineId(Captain.class, EntityDataSerializers.INT);
    private final Post post = new Post();

    public Captain(EntityType<? extends Captain> type, Level level) {
        super(type, level);
        Pirate.prepare(this);
        moveControl = new Deep.Control(this);
    }

    @Override
    public Post post() {
        return post;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return post.takes(vehicle) && super.canRide(vehicle);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CLIMATE, TEMPERATE);
    }

    @Override
    public int climate() {
        return entityData.get(CLIMATE);
    }

    @Override
    public void setClimate(int climate) {
        entityData.set(CLIMATE, climate);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        Pirate.save(this, tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        Pirate.load(this, tag);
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

    @Override
    public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || Pirate.isOnGuard(this);
    }

    @Override
    protected Component getTypeName() {
        return Pirate.name(this);
    }

    @Override
    protected void registerGoals() {
        Pirate.goals(this, goalSelector, targetSelector);
    }

    @Override
    public boolean isCaptain() {
        return true;
    }

    @Override
    protected boolean isSunBurnTick() {
        return false;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    protected int getBaseExperienceReward() {
        return 30;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        data = super.finalizeSpawn(level, difficulty, reason, data);
        Pirate.settle(this, level);
        arm(new ItemStack(Items.IRON_SWORD));
        setCanPickUpLoot(false);
        return data;
    }

    public void arm(ItemStack weapon) {
        for (EquipmentSlot slot : EquipmentSlot.values()) setItemSlot(slot, ItemStack.EMPTY);
        setItemSlot(EquipmentSlot.MAINHAND, weapon);
        setDropChance(EquipmentSlot.MAINHAND, 0.15F);
    }
}
