package com.breakinblocks.amu.commands.chat;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.WorldData;
import com.breakinblocks.amu.util.DurationInfo;
import com.breakinblocks.amu.util.Players;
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

public final class MuteCommands implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.mute.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Arrays.asList(
                new AMUCommandBase("mute", 2) {
                    @Override
                    public String getUsage(ICommandSender sender) {
                        return "/mute <player> [duration]";
                    }

                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        if (args.length == 0) {
                            throw new CommandException(getUsage(sender));
                        }
                        EntityPlayerMP target = getPlayer(server, sender, args[0]);
                        DurationInfo info;
                        try {
                            info = DurationInfo.parse(joinFrom(args, 1));
                        } catch (DurationInfo.InvalidDurationException e) {
                            throw new CommandException(Translations.text("amu.duration.invalid"));
                        }
                        PlayerDataStore.getOrCreate(target).ifPresent(data -> {
                            data.setMuted(true);
                            WorldData.setMuteTimeout(target.getUniqueID(), info.until());
                            notifyStaff(
                                    server,
                                    sender,
                                    target,
                                    Translations.translatable(
                                            "amu.mute.muted",
                                            target.func_145748_c_(),
                                            sender.func_145748_c_(),
                                            info.description()));
                        });
                    }

                    @Override
                    protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                        if (args.length == 1) {
                            return players(server, args);
                        }
                        if (args.length == 2) {
                            return matching(args, "5m", "10m", "1h", "1d", "1w", "*");
                        }
                        return Collections.emptyList();
                    }
                },
                new AMUCommandBase("unmute", 2) {
                    @Override
                    public String getUsage(ICommandSender sender) {
                        return "/unmute <player>";
                    }

                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        if (args.length == 0) {
                            throw new CommandException(getUsage(sender));
                        }
                        EntityPlayerMP target = getPlayer(server, sender, args[0]);
                        PlayerDataStore.getOrCreate(target).ifPresent(data -> {
                            data.setMuted(false);
                            WorldData.setMuteTimeout(target.getUniqueID(), -1L);
                            notifyStaff(
                                    server,
                                    sender,
                                    target,
                                    Translations.translatable(
                                            "amu.mute.unmuted", target.func_145748_c_(), sender.func_145748_c_()));
                        });
                    }

                    @Override
                    protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                        return args.length == 1 ? players(server, args) : Collections.<String>emptyList();
                    }
                });
    }

    private static void notifyStaff(
            MinecraftServer server, ICommandSender sender, EntityPlayerMP target, IChatComponent message) {
        for (EntityPlayerMP player : Players.all(server)) {
            if (player == target || player.canCommandSenderUseCommand(2, "")) {
                player.addChatMessage(message.createCopy());
            }
        }
        if (!(sender instanceof EntityPlayerMP)) {
            sender.addChatMessage(message);
        }
    }
}
