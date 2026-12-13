package com.breakinblocks.amu.commands.moderation;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.social.Announcements;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.TextUtil;
import com.breakinblocks.amu.util.Translations;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

public final class BroadcastCommands implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.broadcast.enabled || AMUConfig.get().misc.announcements.enabled;
    }

    @Override
    public List<ICommand> build() {
        List<ICommand> commands = new ArrayList<>();
        if (AMUConfig.get().admin.broadcast.enabled) {
            commands.add(new AMUCommandBase("broadcast", 2, "bc") {
                @Override
                public String getUsage(ICommandSender sender) {
                    return "/broadcast <message>";
                }

                @Override
                protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                        throws CommandException {
                    if (args.length == 0) {
                        throw new CommandException(getUsage(sender));
                    }
                    send(server, sender, joinFrom(args, 0));
                }
            });
        }
        if (AMUConfig.get().misc.announcements.enabled) {
            commands.add(new AMUCommandBase("announcements", 2) {
                @Override
                public String getUsage(ICommandSender sender) {
                    return "/announcements next";
                }

                @Override
                protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                        throws CommandException {
                    if (args.length == 0 || !args[0].equalsIgnoreCase("next")) {
                        throw new CommandException(getUsage(sender));
                    }
                    Announcements.sendNext(server);
                    reply(sender, Translations.translatable("amu.announcements.sent"));
                }

                @Override
                protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                    return args.length == 1 ? matching(args, "next") : Collections.<String>emptyList();
                }
            });
        }
        return commands;
    }

    private static void send(MinecraftServer server, ICommandSender sender, String message) {
        AMUConfig.Broadcast config = AMUConfig.get().admin.broadcast;
        IChatComponent line = Text.join(
                Text.colored(config.prefix + " ", TextUtil.colorOr(config.color, EnumChatFormatting.GOLD)),
                TextUtil.formatted(message, server, AMUCommandBase.player(sender)));
        server.getConfigurationManager().sendChatMsg(line);
        AMU.LOGGER.info("[Broadcast] {}: {}", sender.getCommandSenderName(), message);
    }
}
