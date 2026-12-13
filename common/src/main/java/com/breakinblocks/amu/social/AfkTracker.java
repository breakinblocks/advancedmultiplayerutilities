package com.breakinblocks.amu.social;

import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.util.Translations;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class AfkTracker {
    private static final Map<UUID, Vec3> LAST_POSITIONS = new HashMap<>();
    private static final Map<UUID, Float> LAST_YAW = new HashMap<>();

    private AfkTracker() {}

    public static boolean isAfk(ServerPlayer player) {
        return PlayerDataStore.get(player.getUUID()).map(PlayerData::isAfk).orElse(false);
    }

    public static void onActivity(ServerPlayer player) {
        PlayerDataStore.get(player.getUUID()).ifPresent(data -> {
            data.touchActivity();
            if (data.isAfk()) {
                setAfk(player, data, false);
            }
        });
    }

    public static void toggle(ServerPlayer player) {
        PlayerDataStore.getOrCreate(player).ifPresent(data -> {
            data.touchActivity();
            setAfk(player, data, !data.isAfk());
        });
    }

    public static void onJoin(ServerPlayer player, PlayerData data) {
        data.touchActivity();
        data.setAfk(false);
        LAST_POSITIONS.put(player.getUUID(), player.position());
        LAST_YAW.put(player.getUUID(), player.getYRot());
    }

    public static void onQuit(ServerPlayer player) {
        LAST_POSITIONS.remove(player.getUUID());
        LAST_YAW.remove(player.getUUID());
    }

    public static void tick(MinecraftServer server) {
        AMUConfig.Afk config = AMUConfig.get().misc.afk;
        if (!config.enabled) {
            return;
        }
        long now = System.currentTimeMillis();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PlayerData data = PlayerDataStore.get(player.getUUID()).orElse(null);
            if (data == null) {
                continue;
            }
            Vec3 last = LAST_POSITIONS.get(player.getUUID());
            Float lastYaw = LAST_YAW.get(player.getUUID());
            boolean moved = last == null
                    || player.position().distanceToSqr(last) > 0.01D
                    || lastYaw == null
                    || Math.abs(player.getYRot() - lastYaw) > 1.0F;
            LAST_POSITIONS.put(player.getUUID(), player.position());
            LAST_YAW.put(player.getUUID(), player.getYRot());
            if (moved) {
                onActivity(player);
                continue;
            }
            long idle = (now - data.lastActivity()) / 1000L;
            if (!data.isAfk() && idle >= config.timeout(player)) {
                setAfk(player, data, true);
            }
            if (config.kickAfterSeconds > 0 && idle >= config.kickAfterSeconds && !config.exemptKick(player)) {
                player.connection.disconnect(Translations.translatable("amu.afk.kicked"));
            }
        }
    }

    private static void setAfk(ServerPlayer player, PlayerData data, boolean afk) {
        data.setAfk(afk);
        data.sendTabName(player.getServer());
        if (AMUConfig.get().misc.afk.broadcast) {
            Component message = Translations.translatable(
                            afk ? "amu.afk.now_afk" : "amu.afk.no_longer_afk", player.getDisplayName())
                    .withStyle(ChatFormatting.GRAY);
            player.getServer().getPlayerList().broadcastMessage(message, ChatType.SYSTEM, Util.NIL_UUID);
        } else {
            player.displayClientMessage(
                    Translations.translatable(afk ? "amu.afk.you_are_afk" : "amu.afk.you_are_back")
                            .withStyle(ChatFormatting.GRAY),
                    true);
        }
    }
}
