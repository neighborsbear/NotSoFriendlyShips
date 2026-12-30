package com.neighborsbear.notsofriendlyships.world;

import com.neighborsbear.notsofriendlyships.NotSoFriendlyShips;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** 바다에서 건진 낡은 해도. 펼치면 가장 가까운 심해 왕궁이 표시된 지도로 바뀐다. */
public class WeatheredChart extends Item {
    private static final int COOLDOWN = 40;

    public WeatheredChart(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (level.isClientSide() || !(level instanceof ServerLevel server) || !(player instanceof ServerPlayer)) return InteractionResultHolder.sidedSuccess(held, level.isClientSide());
        if (player.getCooldowns().isOnCooldown(this) || !PalaceSearch.begin(player.getUUID())) return InteractionResultHolder.fail(held);
        player.getCooldowns().addCooldown(this, COOLDOWN);
        UUID id = player.getUUID();
        player.displayClientMessage(Component.translatable("message.notsofriendlyships.chart_reading"), true);
        PalaceSearch.find(server, player.blockPosition()).whenCompleteAsync((found, error) -> unfold(server, id, hand, found, error), server.getServer());
        return InteractionResultHolder.consume(held);
    }

    /** 서버 스레드에서 검색이 끝났을 때 해도를 지도로 바꾼다 */
    private void unfold(ServerLevel level, UUID id, InteractionHand hand, Optional<BlockPos> found, Throwable error) {
        PalaceSearch.end(id);
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
        if (player == null) return;
        if (error != null) NotSoFriendlyShips.LOGGER.error("Unfolding a weathered chart failed", error);
        if (error != null || found.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.notsofriendlyships.chart_nowhere"), true);
            return;
        }
        ItemStack chart = chartIn(player, hand);
        if (chart.isEmpty()) return;
        BlockPos palace = found.get();
        chart.shrink(1);
        ItemStack map = MapItem.create(level, palace.getX(), palace.getZ(), (byte) 3, true, true);
        MapItem.renderBiomePreviewMap(level, map);
        MapItemSavedData.addTargetDecoration(map, palace, "+", MapDecorationTypes.RED_X);
        map.set(DataComponents.ITEM_NAME, Component.translatable("item.notsofriendlyships.fathom_chart"));
        if (player.getItemInHand(hand).isEmpty()) player.setItemInHand(hand, map);
        else if (!player.getInventory().add(map)) player.drop(map, false);
        level.playSound(null, player, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** 쓰는 손에 있으면 그것을, 아니면 인벤토리에서 처음 나오는 해도를 돌려준다. 없으면 빈 스택이다. */
    private ItemStack chartIn(ServerPlayer player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(this)) return held;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (inventory.getItem(i).is(this)) return inventory.getItem(i);
        return ItemStack.EMPTY;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.notsofriendlyships.weathered_chart").withStyle(ChatFormatting.GRAY));
    }
}
