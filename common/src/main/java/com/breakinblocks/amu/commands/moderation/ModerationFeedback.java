package com.breakinblocks.amu.commands.moderation;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;
import com.breakinblocks.amu.commands.CommandUtil;

final class ModerationFeedback {
    private ModerationFeedback() {
    }

    static void notifyAdmins(CommandSourceStack source, @Nullable ServerPlayer target, Component message) {
        for (ServerPlayer player : source.getServer().getPlayerList().getPlayers()) {
            if (player.hasPermissions(2) || player == target) {
                player.displayClientMessage(message, false);
            }
        }
        if (!CommandUtil.isPlayer(source)) {
            source.sendSuccess(message, true);
        }
    }
}
