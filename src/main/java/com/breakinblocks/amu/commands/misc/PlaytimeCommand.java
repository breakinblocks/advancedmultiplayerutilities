package com.breakinblocks.amu.commands.misc;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Leaderboard;
import com.breakinblocks.amu.util.TimeFormat;
import com.breakinblocks.amu.util.Translations;
import com.mojang.authlib.GameProfile;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.stats.StatList;
import net.minecraft.util.EnumChatFormatting;

public final class PlaytimeCommand implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.playtime.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Collections.singletonList(new AMUCommandBase("playtime", 0) {
            @Override
            public String getUsage(ICommandSender sender) {
                return "/playtime [player]";
            }

            @Override
            protected void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                if (args.length > 0) {
                    if (!isAdmin(sender)) {
                        throw new CommandException("commands.generic.permission");
                    }
                    GameProfile profile = profile(server, args[0]);
                    show(server, sender, profile.getName(), profile.getId());
                } else {
                    EntityPlayerMP player = requirePlayer(sender);
                    show(server, sender, player.getCommandSenderName(), player.getUniqueID());
                }
            }

            @Override
            protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                return args.length == 1 && isAdmin(sender) ? players(server, args) : Collections.<String>emptyList();
            }
        });
    }

    private static void show(MinecraftServer server, ICommandSender sender, String name, UUID uuid) {
        long ticks = Leaderboard.statsFor(server, uuid).writeStat(StatList.minutesPlayedStat);
        AMUCommandBase.reply(
                sender,
                Translations.translatable("amu.playtime.line", name, TimeFormat.ticksToPlaytime(ticks)),
                EnumChatFormatting.AQUA);
    }
}
