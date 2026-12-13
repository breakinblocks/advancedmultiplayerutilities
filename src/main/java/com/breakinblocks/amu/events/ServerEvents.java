package com.breakinblocks.amu.events;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.backup.InventoryBackups;
import com.breakinblocks.amu.commands.CommandRegistrar;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.Kit;
import com.breakinblocks.amu.data.KitException;
import com.breakinblocks.amu.data.KitManager;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.data.WorldData;
import com.breakinblocks.amu.moderation.CommandSpy;
import com.breakinblocks.amu.moderation.FreezeManager;
import com.breakinblocks.amu.moderation.StaffChat;
import com.breakinblocks.amu.social.AfkTracker;
import com.breakinblocks.amu.social.Announcements;
import com.breakinblocks.amu.social.ClientView;
import com.breakinblocks.amu.social.FirstJoin;
import com.breakinblocks.amu.social.Motd;
import com.breakinblocks.amu.teleport.DimensionFilter;
import com.breakinblocks.amu.teleport.TeleportRequests;
import com.breakinblocks.amu.teleport.Teleporter;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.TimeFormat;
import com.breakinblocks.amu.util.Translations;
import java.util.Optional;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.PlayerCapabilities;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;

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

    public static void registerCommands(FMLServerStartingEvent event) {
        AMUConfig.load();
        DimensionFilter.clearCaches();
        CommandRegistrar.register(event);
    }

    public static void onPlayerJoin(EntityPlayerMP player) {
        boolean firstJoin = !PlayerDataStore.hasFile(player.getUniqueID())
                && PlayerDataStore.get(player.getUniqueID())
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
                    } catch (KitException ignored) {
                    }
                }
            }
            ClientView.onJoin(player, data);
            Motd.send(player);
            data.saveIfChanged();
        });
    }

    public static void onPlayerQuit(EntityPlayerMP player) {
        PlayerDataStore.get(player.getUniqueID()).ifPresent(data -> {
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
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
            PlayerData data = PlayerDataStore.get(player.getUniqueID()).orElse(null);
            if (data == null) {
                continue;
            }
            PlayerCapabilities abilities = player.capabilities;
            boolean changed = false;
            if (data.isGod() && !abilities.disableDamage) {
                abilities.disableDamage = true;
                changed = true;
            }
            if (data.canFly() && !abilities.allowFlying) {
                abilities.allowFlying = true;
                changed = true;
            }
            if (changed) {
                player.sendPlayerAbilities();
            }
        }
        TeleportRequests.tick(server);
        FreezeManager.tick(server);
        AfkTracker.tick(server);
        ClientView.tick(server);
        Announcements.tick(server);
        InventoryBackups.tick(server);
        if (server.getTickCounter() % 20 == 0) {
            Teleporter.tickWarmups(server);
            if (WorldData.isActive()) {
                WorldData.tickMuteTimeouts(server);
            }
        }
    }

    public static boolean onChat(EntityPlayerMP player, String message) {
        PlayerData data = PlayerDataStore.get(player.getUniqueID()).orElse(null);
        if (data == null) {
            return true;
        }
        AfkTracker.onActivity(player);
        if (data.isMuted()) {
            player.sendMessage(Text.color(Translations.translatable("amu.mute.you_are_muted"), TextFormatting.RED));
            WorldData.muteTimeout(player.getUniqueID()).ifPresent(until -> {
                long left = Math.max(0L, (until - System.currentTimeMillis()) / 1000L);
                player.sendMessage(Text.color(
                        Translations.translatable("amu.mute.expiry", TimeFormat.pretty(left)), TextFormatting.RED));
            });
            return false;
        }
        if (StaffChat.enabled() && data.staffChatMode() && StaffChat.canUse(player)) {
            StaffChat.send(player.getServer(), player.getDisplayName(), message);
            return false;
        }
        return true;
    }

    public static void onDeath(EntityPlayerMP player) {
        PlayerDataStore.getOrCreate(player).ifPresent(data -> {
            TeleportPos pos = TeleportPos.of(player);
            data.setLastDeath(pos, System.currentTimeMillis());
            data.pushHistory(player, pos);
            InventoryBackups.onDeath(player);
        });
    }

    public static void onRespawn(EntityPlayerMP player) {
        PlayerDataStore.get(player.getUniqueID()).ifPresent(data -> ClientView.onJoin(player, data));
    }

    public static void onHurt(EntityPlayerMP player, float amount) {
        if (amount > 0.0F) {
            Teleporter.cancelWarmup(player);
        }
    }

    public static void onChangedDimension(EntityPlayerMP player) {
        Teleporter.cancelWarmup(player);
        PlayerDataStore.get(player.getUniqueID()).ifPresent(data -> ClientView.onJoin(player, data));
    }

    public static boolean onCommand(EntityPlayerMP player, String command) {
        if (!CommandSpy.rootLiteral(command).equals("afk")) {
            AfkTracker.onActivity(player);
        }
        if (FreezeManager.isFrozen(player) && !FreezeManager.allowsCommand(CommandSpy.rootLiteral(command))) {
            player.sendMessage(Text.color(Translations.translatable("amu.freeze.frozen"), TextFormatting.RED));
            return false;
        }
        CommandSpy.report(player, command);
        return true;
    }

    public static boolean onInteract(EntityPlayerMP player) {
        if (FreezeManager.isFrozen(player)) {
            return false;
        }
        AfkTracker.onActivity(player);
        return true;
    }

    public static void onForeignTeleport(EntityPlayerMP player) {
        if (AMUConfig.get().teleportation.back.onlyOnDeath) {
            return;
        }
        PlayerDataStore.getOrCreate(player).ifPresent(data -> data.pushHistory(player, TeleportPos.of(player)));
    }

    public static Optional<ITextComponent> nicknameFor(EntityPlayerMP player) {
        return PlayerDataStore.get(player.getUniqueID())
                .map(PlayerData::nick)
                .filter(nick -> !nick.isEmpty())
                .map(nick -> (ITextComponent) new TextComponentString(nick));
    }

    public static Optional<ITextComponent> markerFor(EntityPlayerMP player) {
        return PlayerDataStore.get(player.getUniqueID())
                .map(PlayerData::recording)
                .filter(status -> status != PlayerData.RecordingStatus.NONE)
                .map(status -> Text.colored("⏺ ", status.color()));
    }

    public static void refreshDisplayName(EntityPlayerMP player) {
        player.refreshDisplayName();
        AMU.LOGGER.debug("Refreshed display name for {}", player.getName());
    }
}
