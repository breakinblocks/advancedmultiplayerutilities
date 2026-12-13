package com.breakinblocks.amu.moderation;

import com.breakinblocks.amu.commands.CommandNames;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.util.Players;
import com.breakinblocks.amu.util.Text;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

public final class CommandSpy {
    private CommandSpy() {}

    public static String rootLiteral(String command) {
        return CommandNames.root(command);
    }

    public static void report(EntityPlayerMP executor, String command) {
        AMUConfig.CommandSpy config = AMUConfig.get().admin.commandspy;
        if (!config.enabled || executor.canCommandSenderUseCommand(2, "")) {
            return;
        }
        String root = rootLiteral(command);
        if (config.ignoredCommands.contains(root)) {
            return;
        }
        IChatComponent line = Text.color(
                Text.join(
                        Text.literal("[CS] "),
                        executor.func_145748_c_(),
                        ": /" + (command.startsWith("/") ? command.substring(1) : command)),
                EnumChatFormatting.GRAY);
        for (EntityPlayerMP admin : Players.all(executor.mcServer)) {
            if (admin == executor || !admin.canCommandSenderUseCommand(2, "")) {
                continue;
            }
            if (PlayerDataStore.get(admin.getUniqueID())
                    .map(PlayerData::commandSpy)
                    .orElse(false)) {
                admin.addChatMessage(line.createCopy());
            }
        }
    }
}
