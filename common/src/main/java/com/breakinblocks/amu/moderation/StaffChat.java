package com.breakinblocks.amu.moderation;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;

public final class StaffChat {
    private StaffChat() {}

    public static boolean enabled() {
        return AMUConfig.get().admin.staffchat.enabled;
    }

    public static boolean canUse(ServerPlayer player) {
        return player.permissions()
                .hasPermission(
                        new Permission.HasCommandLevel(PermissionLevel.byId(AMUConfig.get().admin.staffchat.minLevel)));
    }

    public static boolean canUse(CommandSourceStack source) {
        return source.permissions()
                .hasPermission(
                        new Permission.HasCommandLevel(PermissionLevel.byId(AMUConfig.get().admin.staffchat.minLevel)));
    }

    public static boolean inMode(ServerPlayer player) {
        return PlayerDataStore.get(player.getUUID())
                .map(PlayerData::staffChatMode)
                .orElse(false);
    }

    public static void send(MinecraftServer server, Component senderName, String message) {
        AMUConfig.StaffChat config = AMUConfig.get().admin.staffchat;
        MutableComponent line = Component.literal(config.prefix + " ")
                .withStyle(ChatFormatting.AQUA)
                .append(senderName.copy().withStyle(ChatFormatting.AQUA))
                .append(Component.literal(": " + message).withStyle(ChatFormatting.AQUA));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.permissions()
                    .hasPermission(new Permission.HasCommandLevel(PermissionLevel.byId(config.minLevel)))) {
                player.sendSystemMessage(line, false);
            }
        }
        AMU.LOGGER.info("[StaffChat] {}: {}", senderName.getString(), message);
    }
}
