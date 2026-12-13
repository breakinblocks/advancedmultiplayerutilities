package com.breakinblocks.amu.commands.moderation;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.moderation.FreezeManager;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;

public final class FreezeCommands implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.freeze.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Arrays.asList(command("freeze", true), command("unfreeze", false));
    }

    private static ICommand command(String name, boolean freeze) {
        return new AMUCommandBase(name, 2) {
            @Override
            public String getUsage(ICommandSender sender) {
                return "/" + name + " <player>";
            }

            @Override
            protected void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                if (args.length == 0) {
                    throw new CommandException(getUsage(sender));
                }
                EntityPlayerMP target = getPlayer(server, sender, args[0]);
                if (freeze) {
                    FreezeManager.freeze(target);
                } else {
                    FreezeManager.unfreeze(target);
                }
                ITextComponent message = Text.color(
                        Translations.translatable(
                                freeze ? "amu.freeze.notify_frozen" : "amu.freeze.notify_unfrozen",
                                target.getDisplayName(),
                                sender.getDisplayName()),
                        TextFormatting.GOLD);
                ModerationFeedback.notifyAdmins(server, sender, target, message);
            }

            @Override
            protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                return args.length == 1 ? players(server, args) : Collections.<String>emptyList();
            }
        };
    }
}
