package com.breakinblocks.amu.social;

import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.WorldData;
import com.breakinblocks.amu.util.TextUtil;
import net.minecraft.Util;
import net.minecraft.network.chat.ChatType;
import net.minecraft.server.MinecraftServer;

public final class Announcements {
    private static long lastSent;

    private Announcements() {}

    public static void reset() {
        lastSent = System.currentTimeMillis();
    }

    public static void tick(MinecraftServer server) {
        AMUConfig.Announcements config = AMUConfig.get().misc.announcements;
        if (!config.enabled || config.messages.isEmpty() || server.getPlayerCount() == 0) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastSent < config.intervalSeconds * 1000L) {
            return;
        }
        lastSent = now;
        sendNext(server);
    }

    public static void sendNext(MinecraftServer server) {
        AMUConfig.Announcements config = AMUConfig.get().misc.announcements;
        if (config.messages.isEmpty()) {
            return;
        }
        int index = Math.floorMod(WorldData.announcementIndex(), config.messages.size());
        String message = config.messages.get(index);
        WorldData.setAnnouncementIndex((index + 1) % config.messages.size());
        server.getPlayerList()
                .broadcastMessage(TextUtil.formatted(message, server, null), ChatType.SYSTEM, Util.NIL_UUID);
    }
}
