package com.neighborsbear.notsofriendlyships.crew;

import com.neighborsbear.notsofriendlyships.Content;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** 물에 잠긴 포수의 살. 물속에서도 느려지지 않는다. */
public class BoneDart extends AbstractArrow {
    public BoneDart(EntityType<? extends BoneDart> type, Level level) {
        super(type, level);
    }

    BoneDart(LivingEntity shooter, Level level, @Nullable ItemStack bow) {
        super(Content.BONE_DART.get(), shooter, level, new ItemStack(Items.ARROW), bow);
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(Items.ARROW);
    }

    @Override
    protected float getWaterInertia() {
        return 0.98F;
    }
}
