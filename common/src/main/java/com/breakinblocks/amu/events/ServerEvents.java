package com.breakinblocks.amu.events;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.backup.InventoryBackups;
import com.breakinblocks.amu.commands.CommandRegistrar;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.Kit;
import com.breakinblocks.amu.data.KitManager;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.data.WorldData;
import com.breakinblocks.amu.moderation.CommandSpy;
import com.breakinblocks.amu.moderation.FreezeManager;
import com.breakinblocks.amu.moderation.StaffChat;
import com.breakinblocks.amu.platform.Services;
import com.breakinblocks.amu.social.AfkTracker;
import com.breakinblocks.amu.social.Announcements;
import com.breakinblocks.amu.social.ClientView;
import com.breakinblocks.amu.social.FirstJoin;
import com.breakinblocks.amu.social.Motd;
import com.breakinblocks.amu.teleport.DimensionFilter;
import com.breakinblocks.amu.teleport.TeleportRequests;
import com.breakinblocks.amu.teleport.Teleporter;
import com.breakinblocks.amu.util.TimeFormat;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Abilities;

public final class ServerEvents {
    private ServerEvents() {}

    public static void onServerStarting(MinecraftServer server) {
        AMUConfig.load();
        DimensionFilter.clearCaches();
        PlayerDataStore.clear();
        Teleporter.clearWarmups();
        TeleportRequests.clear();
        WorldData.init(server);
        Announcements.reset();
        InventoryBackups.reset();
    }

    public static void onServerStopped(MinecraftServer server) {
        PlayerDataStore.saveAll();
        WorldData.shutdown();
        PlayerDataStore.clear();
        TeleportRequests.clear();
        Teleporter.clearWarmups();
    }

    public static void onLevelSave(MinecraftServer server) {
        if (WorldData.isActive()) {
            WorldData.saveIfChanged();
            PlayerDataStore.saveAll();
        }
    }

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        AMUConfig.load();
        DimensionFilter.clearCaches();
        CommandRegistrar.register(dispatcher);
    }

    public static void onPlayerJoin(ServerPlayer player) {
        boolean firstJoin = !PlayerDataStore.hasFile(player.getUUID())
                && PlayerDataStore.get(player.getUUID())
                        .map(data -> data.firstJoinTime() == 0L)
                        .orElse(true);
        PlayerDataStore.getOrCreate(player).ifPresent(data -> {
            data.setLastSeen(TeleportPos.of(player));
            data.setLastLoginTime(System.currentTimeMillis());
            AfkTracker.onJoin(player, data);
            PlayerDataStore.sendAllTabNames(player);
            data.sendTabName(player.getServer());
            if (firstJoin) {
                FirstJoin.handle(player, data);
            }
            for (Kit kit : KitManager.all()) {
                if (kit.autoGrant()) {
                    try {
                        kit.giveTo(player, data, false);
                    } catch (CommandSyntaxException ignored) {
                    }
                }
            }
            ClientView.onJoin(player, data);
            Motd.send(player);
            data.saveIfChanged();
        });
    }

    public static void onPlayerQuit(ServerPlayer player) {
        PlayerDataStore.get(player.getUUID()).ifPresent(data -> {
            data.setLastSeen(TeleportPos.of(player));
            data.setLastLogoutTime(System.currentTimeMillis());
            data.setStaffChatMode(false);
            data.setAfk(false);
            InventoryBackups.onLogout(player);
            data.saveIfChanged();
        });
        AfkTracker.onQuit(player);
    }

    public static void onServerTick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PlayerData data = PlayerDataStore.get(player.getUUID()).orElse(null);
            if (data == null) {
                continue;
            }
            Abilities abilities = player.getAbilities();
            boolean changed = false;
            if (data.isGod() && !abilities.invulnerable) {
                abilities.invulnerable = true;
                changed = true;
            }
            if (data.canFly() && !abilities.mayfly) {
                abilities.mayfly = true;
                changed = true;
            }
            if (changed) {
                player.onUpdateAbilities();
            }
        }
        TeleportRequests.tick(server);
        FreezeManager.tick(server);
        AfkTracker.tick(server);
        ClientView.tick(server);
        Announcements.tick(server);
        InventoryBackups.tick(server);
        if (server.getTickCount() % 20 == 0) {
            Teleporter.tickWarmups(server);
            if (WorldData.isActive()) {
                WorldData.tickMuteTimeouts(server);
            }
        }
    }

    public static boolean onChat(ServerPlayer player, String message) {
        PlayerData data = PlayerDataStore.get(player.getUUID()).orElse(null);
        if (data == null) {
            return true;
        }
        AfkTracker.onActivity(player);
        if (data.isMuted()) {
            player.displayClientMessage(
                    Translations.translatable("amu.mute.you_are_muted").withStyle(ChatFormatting.RED), false);
            WorldData.muteTimeout(player.getUUID()).ifPresent(until -> {
                long left = Math.max(0L, (until - System.currentTimeMillis()) / 1000L);
                player.displayClientMessage(
                        Translations.translatable("amu.mute.expiry", TimeFormat.pretty(left))
                                .withStyle(ChatFormatting.RED),
                        false);
            });
            return false;
        }
        if (StaffChat.enabled() && data.staffChatMode() && StaffChat.canUse(player)) {
            StaffChat.send(player.getServer(), player.getDisplayName(), message);
            return false;
        }
        return true;
    }

    public static void onDeath(ServerPlayer player) {
        PlayerDataStore.getOrCreate(player).ifPresent(data -> {
            TeleportPos pos = TeleportPos.of(player);
            data.setLastDeath(pos, System.currentTimeMillis());
            data.pushHistory(player, pos);
            InventoryBackups.onDeath(player);
        });
    }

    public static void onRespawn(ServerPlayer oldPlayer, ServerPlayer newPlayer, boolean death) {
        PlayerDataStore.get(newPlayer.getUUID()).ifPresent(data -> ClientView.onJoin(newPlayer, data));
    }

    public static void onHurt(ServerPlayer player, float amount) {
        if (amount > 0.0F) {
            Teleporter.cancelWarmup(player);
        }
    }

    public static void onChangedDimension(ServerPlayer player) {
        Teleporter.cancelWarmup(player);
        PlayerDataStore.get(player.getUUID()).ifPresent(data -> ClientView.onJoin(player, data));
    }

    public static boolean onCommand(ServerPlayer player, String command) {
        if (!CommandSpy.rootLiteral(command).equals("afk")) {
            AfkTracker.onActivity(player);
        }
        if (FreezeManager.isFrozen(player) && !FreezeManager.allowsCommand(CommandSpy.rootLiteral(command))) {
            player.displayClientMessage(
                    Translations.translatable("amu.freeze.frozen").withStyle(ChatFormatting.RED), false);
            return false;
        }
        CommandSpy.report(player, command);
        return true;
    }

    public static boolean onInteract(ServerPlayer player) {
        if (FreezeManager.isFrozen(player)) {
            return false;
        }
        AfkTracker.onActivity(player);
        return true;
    }

    public static void onForeignTeleport(ServerPlayer player) {
        if (AMUConfig.get().teleportation.back.onlyOnDeath) {
            return;
        }
        PlayerDataStore.getOrCreate(player).ifPresent(data -> data.pushHistory(player, TeleportPos.of(player)));
    }

    public static Optional<Component> nicknameFor(ServerPlayer player) {
        return PlayerDataStore.get(player.getUUID())
                .map(PlayerData::nick)
                .filter(nick -> !nick.isEmpty())
                .map(TextComponent::new);
    }

    public static Optional<Component> markerFor(ServerPlayer player) {
        return PlayerDataStore.get(player.getUUID())
                .map(PlayerData::recording)
                .filter(status -> status != PlayerData.RecordingStatus.NONE)
                .map(status -> new TextComponent("⏺ ").withStyle(status.style()));
    }

    public static Component decorateDisplayName(ServerPlayer player, Component original) {
        Component name = nicknameFor(player).orElse(original);
        Optional<Component> marker = markerFor(player);
        if (marker.isPresent()) {
            return marker.get().copy().append(name);
        }
        return name;
    }

    public static void refreshDisplayName(ServerPlayer player) {
        Services.PLATFORM.refreshDisplayName(player);
        AMU.LOGGER.debug(
                "Refreshed display name for {}", player.getGameProfile().getName());
    }
}
