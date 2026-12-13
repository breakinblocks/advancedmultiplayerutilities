package com.breakinblocks.amu.social;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.KitManager;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.network.chat.ChatType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class FirstJoin {
    private FirstJoin() {}

    public static void handle(ServerPlayer player, PlayerData data) {
        AMUConfig.FirstJoin config = AMUConfig.get().misc.firstJoin;
        data.setFirstJoinTime(System.currentTimeMillis());
        if (!config.enabled) {
            return;
        }
        MinecraftServer server = player.getServer();
        for (String kitName : config.kits) {
            KitManager.get(kitName)
                    .ifPresentOrElse(
                            kit -> {
                                try {
                                    kit.giveTo(player, data, false, true);
                                } catch (CommandSyntaxException ignored) {
                                }
                            },
                            () -> AMU.LOGGER.warn("First-join kit '{}' does not exist", kitName));
        }
        if (config.broadcast) {
            server.getPlayerList()
                    .broadcastMessage(
                            Translations.translatable("amu.first_join.welcome", player.getDisplayName())
                                    .withStyle(ChatFormatting.GOLD),
                            ChatType.SYSTEM,
                            Util.NIL_UUID);
        }
        for (String command : config.commands) {
            String resolved =
                    command.replace("{player}", player.getGameProfile().getName());
            server.getCommands().performCommand(server.createCommandSourceStack(), resolved);
        }
    }
}
