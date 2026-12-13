package com.breakinblocks.amu.commands.moderation;

import com.breakinblocks.amu.util.Players;
import javax.annotation.Nullable;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.IChatComponent;

final class ModerationFeedback {
    private ModerationFeedback() {}

    static void notifyAdmins(
            MinecraftServer server, ICommandSender sender, @Nullable EntityPlayerMP target, IChatComponent message) {
        for (EntityPlayerMP player : Players.all(server)) {
            if (player == target || player.canCommandSenderUseCommand(2, "")) {
                player.addChatMessage(message.createCopy());
            }
        }
        if (!(sender instanceof EntityPlayerMP)) {
            sender.addChatMessage(message);
        }
    }
}
