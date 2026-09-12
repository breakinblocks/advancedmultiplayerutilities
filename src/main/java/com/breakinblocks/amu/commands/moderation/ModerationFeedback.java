package com.breakinblocks.amu.commands.moderation;

import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.ITextComponent;

import javax.annotation.Nullable;

final class ModerationFeedback {
    private ModerationFeedback() {
    }

    static void notifyAdmins(MinecraftServer server, ICommandSender sender, @Nullable EntityPlayerMP target, ITextComponent message) {
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
            if (player == target || player.canUseCommand(2, "")) {
                player.sendMessage(message.createCopy());
            }
        }
        if (!(sender instanceof EntityPlayerMP)) {
            sender.sendMessage(message);
        }
    }
}
