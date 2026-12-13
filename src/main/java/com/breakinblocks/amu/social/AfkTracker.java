package com.breakinblocks.amu.social;

import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;

public final class AfkTracker {
    private static final Map<UUID, Vec3d> LAST_POSITIONS = new HashMap<>();
    private static final Map<UUID, Float> LAST_YAW = new HashMap<>();

    private AfkTracker() {}

    public static boolean isAfk(EntityPlayerMP player) {
        return PlayerDataStore.get(player.getUniqueID()).map(PlayerData::isAfk).orElse(false);
    }

    public static void onActivity(EntityPlayerMP player) {
        PlayerDataStore.get(player.getUniqueID()).ifPresent(data -> {
            data.touchActivity();
            if (data.isAfk()) {
                setAfk(player, data, false);
            }
        });
    }

    public static void toggle(EntityPlayerMP player) {
        PlayerDataStore.getOrCreate(player).ifPresent(data -> {
            data.touchActivity();
            setAfk(player, data, !data.isAfk());
        });
    }

    public static void onJoin(EntityPlayerMP player, PlayerData data) {
        data.touchActivity();
        data.setAfk(false);
        LAST_POSITIONS.put(player.getUniqueID(), player.getPositionVector());
        LAST_YAW.put(player.getUniqueID(), player.rotationYaw);
    }

    public static void onQuit(EntityPlayerMP player) {
        LAST_POSITIONS.remove(player.getUniqueID());
        LAST_YAW.remove(player.getUniqueID());
    }

    public static void tick(MinecraftServer server) {
        AMUConfig.Afk config = AMUConfig.get().misc.afk;
        if (!config.enabled) {
            return;
        }
        long now = System.currentTimeMillis();
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
            PlayerData data = PlayerDataStore.get(player.getUniqueID()).orElse(null);
            if (data == null) {
                continue;
            }
            Vec3d last = LAST_POSITIONS.get(player.getUniqueID());
            Float lastYaw = LAST_YAW.get(player.getUniqueID());
            boolean moved = last == null
                    || player.getPositionVector().squareDistanceTo(last) > 0.01D
                    || lastYaw == null
                    || Math.abs(player.rotationYaw - lastYaw) > 1.0F;
            LAST_POSITIONS.put(player.getUniqueID(), player.getPositionVector());
            LAST_YAW.put(player.getUniqueID(), player.rotationYaw);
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

    private static void setAfk(EntityPlayerMP player, PlayerData data, boolean afk) {
        data.setAfk(afk);
        data.sendTabName(player.getServer());
        if (AMUConfig.get().misc.afk.broadcast) {
            ITextComponent message = Text.color(
                    Translations.translatable(
                            afk ? "amu.afk.now_afk" : "amu.afk.no_longer_afk", player.getDisplayName()),
                    TextFormatting.GRAY);
            player.getServer().getPlayerList().sendMessage(message);
        } else {
            player.sendStatusMessage(
                    Text.color(
                            Translations.translatable(afk ? "amu.afk.you_are_afk" : "amu.afk.you_are_back"),
                            TextFormatting.GRAY),
                    true);
        }
    }
}
