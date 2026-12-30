package com.neighborsbear.notsofriendlyships.crew;

import com.neighborsbear.notsofriendlyships.NotSoFriendlyShips;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.projectile.AbstractArrow;

/** 심해활. 화살이 떨어지지 않고 물속에서도 느려지지 않는다. 피해와 속도, 퍼짐은 바닐라 활과 같다. */
public class FathomBow extends BowItem {
    /** 곧게 나가는 화살의 표식 */
    public static final String TAG = NotSoFriendlyShips.ID + "_straight";

    public FathomBow(Item.Properties properties) {
        super(properties);
    }

    @Override
    public AbstractArrow customArrow(AbstractArrow arrow, ItemStack projectile, ItemStack weapon) {
        arrow.addTag(TAG);
        arrow.setNoGravity(true);
        return arrow;
    }

    /** 곧게 나가는 화살인지. 서버는 표식으로, 클라이언트는 동기화된 무중력 상태로 안다. */
    public static boolean flies(AbstractArrow arrow) {
        return arrow.level().isClientSide ? arrow.isNoGravity() : arrow.getTags().contains(TAG);
    }

    /** 바닐라 활을 찾는 자리에서는 심해활도 활로 센다 */
    public static boolean counts(ItemStack stack, Item item) {
        return item == Items.BOW && stack.getItem() instanceof FathomBow;
    }
}
