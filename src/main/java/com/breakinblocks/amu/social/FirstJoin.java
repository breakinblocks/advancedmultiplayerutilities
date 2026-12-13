package com.breakinblocks.amu.social;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.KitException;
import com.breakinblocks.amu.data.KitManager;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;

public final class FirstJoin {
    private FirstJoin() {}

    public static void handle(EntityPlayerMP player, PlayerData data) {
        AMUConfig.FirstJoin config = AMUConfig.get().misc.firstJoin;
        data.setFirstJoinTime(System.currentTimeMillis());
        if (!config.enabled) {
            return;
        }
        MinecraftServer server = player.mcServer;
        for (String kitName : config.kits) {
            if (KitManager.get(kitName).isPresent()) {
                try {
                    KitManager.get(kitName).get().giveTo(player, data, false, true);
                } catch (KitException ignored) {
                }
            } else {
                AMU.LOGGER.warn("First-join kit '{}' does not exist", kitName);
            }
        }
        if (config.broadcast) {
            server.getConfigurationManager()
                    .sendChatMsg(Text.color(
                            Translations.translatable("amu.first_join.welcome", player.func_145748_c_()),
                            EnumChatFormatting.GOLD));
        }
        for (String command : config.commands) {
            String resolved = command.replace("{player}", player.getCommandSenderName());
            server.getCommandManager().executeCommand(server, resolved);
        }
    }
}
