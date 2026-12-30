package com.neighborsbear.notsofriendlyships;

import com.neighborsbear.notsofriendlyships.crew.BoneDart;
import com.neighborsbear.notsofriendlyships.crew.Captain;
import com.neighborsbear.notsofriendlyships.crew.Deckhand;
import com.neighborsbear.notsofriendlyships.crew.FathomBow;
import com.neighborsbear.notsofriendlyships.crew.Gunner;
import com.neighborsbear.notsofriendlyships.crew.Foundered;
import com.neighborsbear.notsofriendlyships.world.CoinPile;
import com.neighborsbear.notsofriendlyships.world.WeatheredChart;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Content {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, NotSoFriendlyShips.ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NotSoFriendlyShips.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NotSoFriendlyShips.ID);

    public static final DeferredHolder<EntityType<?>, EntityType<Deckhand>> DECKHAND = mob("pirate_deckhand", Deckhand::new, 1.95F);
    public static final DeferredHolder<EntityType<?>, EntityType<Gunner>> GUNNER = mob("pirate_gunner", Gunner::new, 1.99F);
    public static final DeferredHolder<EntityType<?>, EntityType<Captain>> CAPTAIN = mob("pirate_captain", Captain::new, 1.99F);
    /** 해적이 아닌 바다 밑 스켈레톤. 배에 타지 않는다. */
    public static final DeferredHolder<EntityType<?>, EntityType<Foundered>> FOUNDERED = ENTITIES.register("foundered", () -> EntityType.Builder.of(Foundered::new, MobCategory.MONSTER)
            .sized(0.6F, 1.99F).eyeHeight(1.74F).ridingOffset(-0.7F).clientTrackingRange(8).build(NotSoFriendlyShips.ID + ":foundered"));

    public static final DeferredHolder<EntityType<?>, EntityType<BoneDart>> BONE_DART = ENTITIES.register("bone_dart", () -> EntityType.Builder.<BoneDart>of(BoneDart::new, MobCategory.MISC)
            .sized(0.5F, 0.5F).eyeHeight(0.13F).clientTrackingRange(4).updateInterval(20).build(NotSoFriendlyShips.ID + ":bone_dart"));

    /** 바다 밑의 활. 화살이 곧게 나가고 물속에서도 느려지지 않는다. */
    public static final DeferredItem<FathomBow> FATHOM_BOW = ITEMS.register("fathom_bow", () -> new FathomBow(new Item.Properties().durability(384).rarity(Rarity.UNCOMMON)));

    /** 바닥에 쌓이는 금화 더미. 층마다 높이가 2 픽셀씩 늘어난다. */
    public static final DeferredBlock<CoinPile> COIN_PILE = BLOCKS.register("coin_pile", () -> new CoinPile(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD)
            .strength(0.4F).sound(SoundType.CHAIN).noOcclusion()));
    public static final DeferredItem<BlockItem> COIN_PILE_ITEM = ITEMS.register("coin_pile", () -> new BlockItem(COIN_PILE.get(), new Item.Properties()));

    /** 바다에서 건진 낡은 해도. 펼치면 가까운 심해 왕궁이 지도로 바뀐다. */
    public static final DeferredItem<WeatheredChart> WEATHERED_CHART = ITEMS.register("weathered_chart", () -> new WeatheredChart(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<DeferredSpawnEggItem>
            DECKHAND_EGG = egg("pirate_deckhand_spawn_egg", DECKHAND, 0x4F6B3A, 0x9B2D2D),
            GUNNER_EGG = egg("pirate_gunner_spawn_egg", GUNNER, 0xC1C1C1, 0x2B3A5C),
            CAPTAIN_EGG = egg("pirate_captain_spawn_egg", CAPTAIN, 0x20202A, 0xD8A93A),
            FOUNDERED_EGG = egg("foundered_spawn_egg", FOUNDERED, 0x7FA9A3, 0xC8643C);

    private static <T extends Mob> DeferredHolder<EntityType<?>, EntityType<T>> mob(String id, EntityType.EntityFactory<T> factory, float height) {
        // 배와 같은 거리에서 보여야 빈 배가 오는 것처럼 보이지 않는다
        return ENTITIES.register(id, () -> EntityType.Builder.of(factory, MobCategory.MONSTER).sized(0.6F, height).eyeHeight(1.74F).ridingOffset(-0.7F)
                .clientTrackingRange(20).build(NotSoFriendlyShips.ID + ":" + id));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String id, DeferredHolder<EntityType<?>, ? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ITEMS.register(id, () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    static void register(IEventBus bus) {
        ENTITIES.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(Content::attributes);
        bus.addListener(Content::tab);
        bus.addListener(Content::spawns);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(DECKHAND.get(), Zombie.createAttributes().add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.SPAWN_REINFORCEMENTS_CHANCE, 0).build());
        event.put(GUNNER.get(), AbstractSkeleton.createAttributes().build());
        event.put(FOUNDERED.get(), AbstractSkeleton.createAttributes().build());
        event.put(CAPTAIN.get(), AbstractSkeleton.createAttributes().add(Attributes.MAX_HEALTH, 50).add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.ARMOR, 6).add(Attributes.KNOCKBACK_RESISTANCE, 0.4).add(Attributes.MOVEMENT_SPEED, 0.28).build());
    }

    private static void tab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) event.insertAfter(new ItemStack(Items.BOW), new ItemStack(FATHOM_BOW.get()), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) event.accept(COIN_PILE_ITEM);
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(WEATHERED_CHART);
        if (event.getTabKey() != CreativeModeTabs.SPAWN_EGGS) return;
        event.accept(DECKHAND_EGG);
        event.accept(GUNNER_EGG);
        event.accept(CAPTAIN_EGG);
        event.accept(FOUNDERED_EGG);
    }

    /** 물에서만 나온다 */
    private static void spawns(RegisterSpawnPlacementsEvent event) {
        event.register(FOUNDERED.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Foundered::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private Content() {
    }
}
