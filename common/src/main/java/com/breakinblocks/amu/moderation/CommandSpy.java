package com.breakinblocks.amu.moderation;

import com.breakinblocks.amu.commands.CommandNames;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.server.level.ServerPlayer;

public final class CommandSpy {
    private CommandSpy() {}

    public static String rootLiteral(String command) {
        return CommandNames.root(command);
    }

    public static void report(ServerPlayer executor, String command) {
        AMUConfig.CommandSpy config = AMUConfig.get().admin.commandspy;
        if (!config.enabled || executor.hasPermissions(2)) {
            return;
        }
        String root = rootLiteral(command);
        if (config.ignoredCommands.contains(root)) {
            return;
        }
        Component line = new TextComponent("[CS] ")
                .append(executor.getDisplayName())
                .append(": /" + (command.startsWith("/") ? command.substring(1) : command))
                .withStyle(ChatFormatting.GRAY);
        for (ServerPlayer admin : executor.getServer().getPlayerList().getPlayers()) {
            if (admin == executor || !admin.hasPermissions(2)) {
                continue;
            }
            if (PlayerDataStore.get(admin.getUUID()).map(PlayerData::commandSpy).orElse(false)) {
                admin.displayClientMessage(line, false);
            }
        }
    }
}
