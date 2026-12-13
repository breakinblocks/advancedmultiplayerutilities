package com.breakinblocks.amu.commands.moderation;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.DurationInfo;
import com.breakinblocks.amu.util.Players;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import com.mojang.authlib.GameProfile;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.UserListBansEntry;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

public final class TempBanCommand implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.tempban.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Collections.singletonList(new AMUCommandBase("tempban", 3) {
            @Override
            public String getUsage(ICommandSender sender) {
                return "/tempban <player> <duration> [reason]";
            }

            @Override
            protected void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                if (args.length < 2) {
                    throw new CommandException(getUsage(sender));
                }
                GameProfile profile = profile(server, args[0]);
                DurationInfo info;
                try {
                    info = DurationInfo.parse(args[1]);
                } catch (DurationInfo.InvalidDurationException e) {
                    throw new CommandException(Translations.text("amu.duration.invalid"));
                }
                String reason = joinFrom(args, 2).trim();
                String finalReason = reason.isEmpty() ? Translations.text("amu.tempban.default_reason") : reason;
                Date expires = info.isIndefinite() ? null : new Date(info.until());
                UserListBansEntry entry =
                        new UserListBansEntry(profile, new Date(), sender.getCommandSenderName(), expires, finalReason);
                server.getConfigurationManager().func_152608_h().func_152687_a(entry);
                EntityPlayerMP online = Players.byUuid(server, profile.getId());
                if (online != null) {
                    online.playerNetServerHandler.kickPlayerFromServer(
                            Translations.text("amu.tempban.kick", finalReason, info.description()));
                }
                IChatComponent message = Text.color(
                        Translations.translatable(
                                "amu.tempban.banned",
                                profile.getName(),
                                sender.func_145748_c_(),
                                info.description(),
                                finalReason),
                        EnumChatFormatting.GOLD);
                ModerationFeedback.notifyAdmins(server, sender, null, message);
            }

            @Override
            protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                if (args.length == 1) {
                    return players(server, args);
                }
                if (args.length == 2) {
                    return matching(args, "5m", "1h", "1d", "1w", "*");
                }
                return Collections.emptyList();
            }
        });
    }
}
