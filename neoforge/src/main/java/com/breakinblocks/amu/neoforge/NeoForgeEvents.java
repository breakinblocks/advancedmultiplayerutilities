package com.breakinblocks.amu.neoforge;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.events.ServerEvents;
import com.breakinblocks.amu.neoforge.platform.NeoForgeTeleportHookService;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = AMU.MOD_ID)
public final class NeoForgeEvents {
    private NeoForgeEvents() {}

    @SubscribeEvent
    public static void onServerStarting(ServerAboutToStartEvent event) {
        ServerEvents.onServerStarting(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ServerEvents.onServerStopped(event.getServer());
    }

    @SubscribeEvent
    public static void onLevelSave(LevelEvent.Save event) {
        if (event.getLevel().getServer() != null) {
            ServerEvents.onLevelSave(event.getLevel().getServer());
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        ServerEvents.registerCommands(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ServerEvents.onPlayerJoin(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerQuit(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ServerEvents.onPlayerQuit(player);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerEvents.onServerTick(event.getServer());
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        if (!ServerEvents.onChat(event.getPlayer(), event.getRawText())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer oldPlayer
                && event.getEntity() instanceof ServerPlayer newPlayer) {
            ServerEvents.onRespawn(oldPlayer, newPlayer, event.isWasDeath());
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ServerEvents.onDeath(player);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ServerEvents.onHurt(player, event.getHealthDamage());
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ServerEvents.onChangedDimension(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onNameFormatFirst(PlayerEvent.NameFormat event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ServerEvents.nicknameFor(player).ifPresent(event::setDisplayname);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onNameFormatLast(PlayerEvent.NameFormat event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ServerEvents.markerFor(player)
                    .ifPresent(marker -> event.setDisplayname(marker.copy().append(event.getDisplayname())));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTeleportCommand(EntityTeleportEvent.TeleportCommand event) {
        if (event.isCanceled() || event instanceof NeoForgeTeleportHookService.AMUTeleportEvent) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player) {
            ServerEvents.onForeignTeleport(player);
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BreakBlockEvent event) {
        event.setNotifyClient(true);
        if (event.getPlayer() instanceof ServerPlayer player && !ServerEvents.onInteract(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !ServerEvents.onInteract(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() instanceof ServerPlayer player && !ServerEvents.onInteract(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && !ServerEvents.onInteract(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getEntity() instanceof ServerPlayer player && !ServerEvents.onInteract(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !ServerEvents.onInteract(player)) {
            event.setCanceled(true);
        }
    }
}
