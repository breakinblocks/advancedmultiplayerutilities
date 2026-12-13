package com.breakinblocks.amu.moderation;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.util.Players;
import com.breakinblocks.amu.util.Text;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

public final class StaffChat {
    private StaffChat() {}

    public static boolean enabled() {
        return AMUConfig.get().admin.staffchat.enabled;
    }

    public static boolean canUse(ICommandSender sender) {
        return sender.canCommandSenderUseCommand(AMUConfig.get().admin.staffchat.minLevel, "staffchat");
    }

    public static boolean inMode(EntityPlayerMP player) {
        return PlayerDataStore.get(player.getUniqueID())
                .map(PlayerData::staffChatMode)
                .orElse(false);
    }

    public static void send(MinecraftServer server, IChatComponent senderName, String message) {
        AMUConfig.StaffChat config = AMUConfig.get().admin.staffchat;
        IChatComponent line = Text.join(
                Text.colored(config.prefix + " ", EnumChatFormatting.AQUA),
                Text.color(senderName.createCopy(), EnumChatFormatting.AQUA),
                Text.colored(": " + message, EnumChatFormatting.AQUA));
        for (EntityPlayerMP player : Players.all(server)) {
            if (player.canCommandSenderUseCommand(config.minLevel, "staffchat")) {
                player.addChatMessage(line.createCopy());
            }
        }
        AMU.LOGGER.info("[StaffChat] {}: {}", senderName.getUnformattedText(), message);
    }
}
