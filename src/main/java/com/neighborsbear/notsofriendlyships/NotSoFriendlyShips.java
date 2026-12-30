package com.neighborsbear.notsofriendlyships;

import com.neighborsbear.notsofriendlyships.crew.Pirate;
import com.neighborsbear.notsofriendlyships.sea.Encounters;
import com.neighborsbear.notsofriendlyships.sea.Logbook;
import com.neighborsbear.notsofriendlyships.sea.PirateWaters;
import com.neighborsbear.notsofriendlyships.sea.Wrecks;
import com.neighborsbear.notsofriendlyships.ship.CrewProfile;
import com.neighborsbear.notsofriendlyships.ship.Fleet;
import com.neighborsbear.notsofriendlyships.ship.PirateMark;
import com.neighborsbear.notsofriendlyships.ship.PirateShip;
import com.neighborsbear.notsofriendlyships.world.Worlds;
import com.talhanation.smallships.api.ShipBridge;
import com.talhanation.smallships.world.entity.projectile.AbstractCannonBall;
import com.talhanation.smallships.world.entity.ship.Ship;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(NotSoFriendlyShips.ID)
public class NotSoFriendlyShips {
    public static final String ID = "notsofriendlyships";
    public static final Logger LOGGER = LoggerFactory.getLogger(ID);
    /** 해적이 쫓지 않는 배 */
    public static final TagKey<EntityType<?>> LEFT_ALONE = TagKey.create(Registries.ENTITY_TYPE, id("left_alone"));
    /** 해적이 값지게 여기는 물건 */
    public static final TagKey<Item> TEMPTING = TagKey.create(Registries.ITEM, id("tempting"));

    public NotSoFriendlyShips(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        Content.register(bus);
        Worlds.register(bus);
        NeoForge.EVENT_BUS.register(Fleet.Events.class);
        NeoForge.EVENT_BUS.register(Wrecks.class);
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> event.addListener(new CrewProfile.Loader()));
        NeoForge.EVENT_BUS.addListener(NotSoFriendlyShips::explode);
        NeoForge.EVENT_BUS.addListener(NotSoFriendlyShips::hit);
        NeoForge.EVENT_BUS.addListener(NotSoFriendlyShips::mount);
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract event) -> {
            if (guarded(event.getTarget(), event.getEntity())) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.FAIL);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteractSpecific event) -> {
            if (guarded(event.getTarget(), event.getEntity())) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.FAIL);
            }
        });
        // 바다 밑의 배를 부수면 짐이 쏟아지므로 지키는 동안은 막는다
        NeoForge.EVENT_BUS.addListener((AttackEntityEvent event) -> {
            if (ShipBridge.getShipOf(event.getTarget()) instanceof Ship ship && ship.isSunken() && guarded(ship, event.getEntity())) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener(NotSoFriendlyShips::commands);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    /** 해적의 포탄은 블록을 부수지 않는다. 남의 마을과 집을 지킨다. */
    private static void explode(ExplosionEvent.Detonate event) {
        if (event.getExplosion().getIndirectSourceEntity() instanceof Pirate && !Config.BREAK_BLOCKS.get()) event.getAffectedBlocks().clear();
    }

    private static void hit(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof Pirate)) return;
        if (event.getEntity() instanceof Pirate) event.setCanceled(true);
        else if (event.getEntity() instanceof Player && event.getSource().getDirectEntity() instanceof AbstractCannonBall) event.setAmount((float) (event.getAmount() * Config.PLAYER_CANNON_DAMAGE.get()));
    }

    /** 선원이 지키는 배에는 다른 누구도 앉지 못한다 */
    private static void mount(EntityMountEvent event) {
        if (event.isMounting() && event.getEntityBeingMounted() instanceof Ship ship && !(event.getEntityMounting() instanceof Pirate) && PirateMark.of(ship) == PirateMark.ACTIVE) event.setCanceled(true);
    }

    private static boolean guarded(Entity target, Player player) {
        if (!(ShipBridge.getShipOf(target) instanceof Ship ship) || PirateMark.of(ship) != PirateMark.ACTIVE) return false;
        if (!player.level().isClientSide()) player.displayClientMessage(Component.translatable("message.notsofriendlyships.guarded"), true);
        return true;
    }

    private static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(ID)
                .then(Commands.literal("logbook").executes(context -> Logbook.of(context.getSource().getServer()).read(context.getSource().getPlayerOrException())))
                .then(Commands.literal("summon").requires(source -> source.hasPermission(2)).executes(context -> summon(context.getSource(), null))
                        .then(Commands.argument("crew", ResourceLocationArgument.id()).suggests((context, builder) -> SharedSuggestionProvider.suggestResource(CrewProfile.all().keySet(), builder))
                                .executes(context -> summon(context.getSource(), ResourceLocationArgument.getId(context, "crew")))))
                .then(Commands.literal("waters").requires(source -> source.hasPermission(2)).executes(context -> {
                    CommandSourceStack source = context.getSource();
                    boolean here = PirateWaters.contains(source.getLevel(), source.getPosition().x, source.getPosition().z);
                    source.sendSuccess(() -> Component.translatable("commands.notsofriendlyships.waters." + here), false);
                    return here ? 1 : 0;
                }))
                .then(Commands.literal("clear").requires(source -> source.hasPermission(2)).executes(context -> {
                    int count = 0;
                    for (PirateShip ship : java.util.List.copyOf(Fleet.of(context.getSource().getLevel()).ships())) {
                        ship.vanish();
                        count++;
                    }
                    int cleared = count;
                    context.getSource().sendSuccess(() -> Component.translatable("commands.notsofriendlyships.clear", cleared), true);
                    return cleared;
                })));
    }

    private static int summon(CommandSourceStack source, ResourceLocation crew) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!(player.getVehicle() instanceof Ship ship)) {
            source.sendFailure(Component.translatable("commands.notsofriendlyships.no_ship"));
            return 0;
        }
        CrewProfile profile = crew == null ? null : CrewProfile.all().get(crew);
        PirateShip made = profile == null ? Encounters.begin(source.getLevel(), ship, player) : Encounters.begin(source.getLevel(), ship, player, profile);
        if (made == null) {
            source.sendFailure(Component.translatable("commands.notsofriendlyships.no_room"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.notsofriendlyships.summoned"), true);
        return 1;
    }
}
