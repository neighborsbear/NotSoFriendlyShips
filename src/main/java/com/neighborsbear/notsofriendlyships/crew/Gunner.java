package com.neighborsbear.notsofriendlyships.crew;

import net.minecraft.nbt.CompoundTag;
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
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.entity.monster.Skeleton;

/** 포수. 활을 쏘는 스켈레톤. */
public class Gunner extends Skeleton implements Pirate {
    private static final EntityDataAccessor<Integer> CLIMATE = SynchedEntityData.defineId(Gunner.class, EntityDataSerializers.INT);
    private final Post post = new Post();

    public Gunner(EntityType<? extends Gunner> type, Level level) {
        super(type, level);
        Pirate.prepare(this);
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
        tag.putInt("Climate", climate());
        tag.putBoolean("AtSea", post.atSea);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setClimate(tag.getInt("Climate"));
        post.atSea = tag.getBoolean("AtSea");
    }

    @Override
    protected void registerGoals() {
        Pirate.goals(this, goalSelector, targetSelector);
    }

    @Override
    protected boolean isSunBurnTick() {
        return false;
    }

    /** 스트레이로 바뀌지 않는다 */
    @Override
    public boolean canFreeze() {
        return false;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        data = super.finalizeSpawn(level, difficulty, reason, data);
        arm();
        setCanPickUpLoot(false);
        return data;
    }

    public void arm() {
        for (EquipmentSlot slot : EquipmentSlot.values()) setItemSlot(slot, ItemStack.EMPTY);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
    }
}
