package com.breakinblocks.amu.moderation;

import com.breakinblocks.amu.commands.CommandNames;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.util.Text;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;

public final class CommandSpy {
    private CommandSpy() {}

    public static String rootLiteral(String command) {
        return CommandNames.root(command);
    }

    public static void report(EntityPlayerMP executor, String command) {
        AMUConfig.CommandSpy config = AMUConfig.get().admin.commandspy;
        if (!config.enabled || executor.canUseCommand(2, "")) {
            return;
        }
        String root = rootLiteral(command);
        if (config.ignoredCommands.contains(root)) {
            return;
        }
        ITextComponent line = Text.color(
                Text.join(
                        Text.literal("[CS] "),
                        executor.getDisplayName(),
                        ": /" + (command.startsWith("/") ? command.substring(1) : command)),
                TextFormatting.GRAY);
        for (EntityPlayerMP admin : executor.getServer().getPlayerList().getPlayers()) {
            if (admin == executor || !admin.canUseCommand(2, "")) {
                continue;
            }
            if (PlayerDataStore.get(admin.getUniqueID())
                    .map(PlayerData::commandSpy)
                    .orElse(false)) {
                admin.sendMessage(line.createCopy());
            }
        }
    }
}
