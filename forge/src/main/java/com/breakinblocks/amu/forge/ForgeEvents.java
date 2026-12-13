package com.breakinblocks.amu.forge;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.events.ServerEvents;
import com.breakinblocks.amu.forge.platform.ForgeTeleportHookService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

@Mod.EventBusSubscriber(modid = AMU.MOD_ID)
public final class ForgeEvents {
    private ForgeEvents() {}

    @SubscribeEvent
    public static void onServerStarting(ServerAboutToStartEvent event) {
        ServerEvents.onServerStarting(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ServerEvents.onServerStopped(event.getServer());
    }

    @SubscribeEvent
    public static void onLevelSave(WorldEvent.Save event) {
        if (event.getWorld().getServer() != null) {
            ServerEvents.onLevelSave(event.getWorld().getServer());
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
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && ServerLifecycleHooks.getCurrentServer() != null) {
            ServerEvents.onServerTick(ServerLifecycleHooks.getCurrentServer());
        }
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        if (!ServerEvents.onChat(event.getPlayer(), event.getMessage())) {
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
    public static void onDamage(LivingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ServerEvents.onHurt(player, event.getAmount());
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
        if (event.isCanceled() || event instanceof ForgeTeleportHookService.AMUTeleportEvent) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player) {
            ServerEvents.onForeignTeleport(player);
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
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
