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
import net.minecraft.world.entity.ai.goal.ZombieAttackGoal;
import net.minecraft.world.entity.monster.Zombie;

/** 갑판 선원. 칼이나 도끼를 든 좀비로, 뱃전을 넘어온다. */
public class Deckhand extends Zombie implements Pirate {
    private static final EntityDataAccessor<Integer> CLIMATE = SynchedEntityData.defineId(Deckhand.class, EntityDataSerializers.INT);
    private final Post post = new Post();

    public Deckhand(EntityType<? extends Deckhand> type, Level level) {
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
        goalSelector.addGoal(2, new ZombieAttackGoal(this, 1.0, false));
        Pirate.goals(this, goalSelector, targetSelector);
    }

    @Override
    protected boolean convertsInWater() {
        return false;
    }

    @Override
    protected boolean isSunSensitive() {
        return false;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        data = super.finalizeSpawn(level, difficulty, reason, data);
        // 아기 좀비와 닭을 탄 좀비는 뱃일을 하지 않는다
        if (isPassenger() && reason == MobSpawnType.SPAWN_EGG) stopRiding();
        setBaby(false);
        arm(random.nextInt(3));
        setCanPickUpLoot(false);
        return data;
    }

    public void arm(int kind) {
        for (EquipmentSlot slot : EquipmentSlot.values()) setItemSlot(slot, ItemStack.EMPTY);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(kind == 0 ? Items.STONE_SWORD : kind == 1 ? Items.IRON_AXE : Items.IRON_SWORD));
        setDropChance(EquipmentSlot.MAINHAND, 0.05F);
    }
}
