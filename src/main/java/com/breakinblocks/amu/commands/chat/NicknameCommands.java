package com.breakinblocks.amu.commands.chat;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.events.ServerEvents;
import com.breakinblocks.amu.util.Translations;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.IChatComponent;

public final class NicknameCommands implements AMUCommand {
    private static final int MAX_LENGTH = 30;

    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.nick.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Arrays.asList(
                new AMUCommandBase("nickname", 0, "nick") {
                    @Override
                    public String getUsage(ICommandSender sender) {
                        return "/nickname [nickname]";
                    }

                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        nickname(server, sender, requirePlayer(sender), joinFrom(args, 0), false);
                    }
                },
                new AMUCommandBase("nicknamefor", 2, "nickfor") {
                    @Override
                    public String getUsage(ICommandSender sender) {
                        return "/nicknamefor <player> [nickname]";
                    }

                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        if (args.length == 0) {
                            throw new CommandException(getUsage(sender));
                        }
                        nickname(server, sender, getPlayer(server, sender, args[0]), joinFrom(args, 1), true);
                    }

                    @Override
                    protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                        return args.length == 1 ? players(server, args) : Collections.<String>emptyList();
                    }
                });
    }

    private static void nickname(
            MinecraftServer server, ICommandSender sender, EntityPlayerMP target, String nick, boolean admin)
            throws CommandException {
        String trimmed = nick.trim();
        if (trimmed.length() > MAX_LENGTH) {
            throw new CommandException(Translations.text("amu.nick.too_long", MAX_LENGTH));
        }
        PlayerDataStore.getOrCreate(target).ifPresent(data -> {
            data.setNick(trimmed);
            ServerEvents.refreshDisplayName(target);
            IChatComponent message = trimmed.isEmpty()
                    ? Translations.translatable("amu.nick.reset")
                    : Translations.translatable("amu.nick.changed", trimmed);
            if (admin) {
                AMUCommandBase.announce(server, sender, message);
                if (AMUCommandBase.player(sender) != target) {
                    target.addChatMessage(message.createCopy());
                }
            } else {
                target.addChatMessage(message);
            }
            data.sendTabName(server);
        });
    }
}
