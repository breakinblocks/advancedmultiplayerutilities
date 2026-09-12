package com.breakinblocks.amu.commands.moderation;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import org.jetbrains.annotations.Nullable;

final class ModerationFeedback {
    private ModerationFeedback() {
    }

    static void notifyAdmins(CommandSourceStack source, @Nullable ServerPlayer target, Component message) {
        for (ServerPlayer player : source.getServer().getPlayerList().getPlayers()) {
            if (player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER) || player == target) {
                player.sendSystemMessage(message, false);
            }
        }
        if (!source.isPlayer()) {
            source.sendSuccess(() -> message, true);
        }
    }
}
