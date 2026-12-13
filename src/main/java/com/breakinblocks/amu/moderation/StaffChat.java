package com.breakinblocks.amu.moderation;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.util.Text;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;

public final class StaffChat {
    private StaffChat() {}

    public static boolean enabled() {
        return AMUConfig.get().admin.staffchat.enabled;
    }

    public static boolean canUse(ICommandSender sender) {
        return sender.canUseCommand(AMUConfig.get().admin.staffchat.minLevel, "staffchat");
    }

    public static boolean inMode(EntityPlayerMP player) {
        return PlayerDataStore.get(player.getUniqueID())
                .map(PlayerData::staffChatMode)
                .orElse(false);
    }

    public static void send(MinecraftServer server, ITextComponent senderName, String message) {
        AMUConfig.StaffChat config = AMUConfig.get().admin.staffchat;
        ITextComponent line = Text.join(
                Text.colored(config.prefix + " ", TextFormatting.AQUA),
                Text.color(senderName.createCopy(), TextFormatting.AQUA),
                Text.colored(": " + message, TextFormatting.AQUA));
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
            if (player.canUseCommand(config.minLevel, "staffchat")) {
                player.sendMessage(line.createCopy());
            }
        }
        AMU.LOGGER.info("[StaffChat] {}: {}", senderName.getUnformattedText(), message);
    }
}
