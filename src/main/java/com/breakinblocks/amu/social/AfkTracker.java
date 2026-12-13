package com.breakinblocks.amu.social;

import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.util.Players;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

public final class AfkTracker {
    private static final Map<UUID, double[]> LAST_POSITIONS = new HashMap<>();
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
        LAST_POSITIONS.put(player.getUniqueID(), position(player));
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
        for (EntityPlayerMP player : Players.all(server)) {
            PlayerData data = PlayerDataStore.get(player.getUniqueID()).orElse(null);
            if (data == null) {
                continue;
            }
            double[] last = LAST_POSITIONS.get(player.getUniqueID());
            Float lastYaw = LAST_YAW.get(player.getUniqueID());
            boolean moved = last == null
                    || distanceSq(last, player) > 0.01D
                    || lastYaw == null
                    || Math.abs(player.rotationYaw - lastYaw) > 1.0F;
            LAST_POSITIONS.put(player.getUniqueID(), position(player));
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
                player.playerNetServerHandler.kickPlayerFromServer(Translations.text("amu.afk.kicked"));
            }
        }
    }

    private static double[] position(EntityPlayerMP player) {
        return new double[] {player.posX, player.posY, player.posZ};
    }

    private static double distanceSq(double[] last, EntityPlayerMP player) {
        double dx = player.posX - last[0];
        double dy = player.posY - last[1];
        double dz = player.posZ - last[2];
        return dx * dx + dy * dy + dz * dz;
    }

    private static void setAfk(EntityPlayerMP player, PlayerData data, boolean afk) {
        data.setAfk(afk);
        data.sendTabName(player.mcServer);
        if (AMUConfig.get().misc.afk.broadcast) {
            IChatComponent message = Text.color(
                    Translations.translatable(
                            afk ? "amu.afk.now_afk" : "amu.afk.no_longer_afk", player.func_145748_c_()),
                    EnumChatFormatting.GRAY);
            player.mcServer.getConfigurationManager().sendChatMsg(message);
        } else {
            player.addChatMessage(Text.color(
                    Translations.translatable(afk ? "amu.afk.you_are_afk" : "amu.afk.you_are_back"),
                    EnumChatFormatting.GRAY));
        }
    }
}
