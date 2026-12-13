package com.breakinblocks.amu.commands.moderation;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.moderation.VanishManager;
import com.breakinblocks.amu.util.Players;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.TimeFormat;
import com.breakinblocks.amu.util.Translations;
import com.mojang.authlib.GameProfile;
import java.util.Collections;
import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

public final class SeenCommand implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.seen.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Collections.singletonList(new AMUCommandBase("seen", 0) {
            @Override
            public String getUsage(ICommandSender sender) {
                return "/seen <player>";
            }

            @Override
            protected void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                if (args.length == 0) {
                    throw new CommandException(getUsage(sender));
                }
                seen(server, sender, profile(server, args[0]));
            }

            @Override
            protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                return args.length == 1 ? players(server, args) : Collections.<String>emptyList();
            }
        });
    }

    private static void seen(MinecraftServer server, ICommandSender sender, GameProfile profile)
            throws CommandException {
        PlayerData data = PlayerDataStore.getOrCreate(server, profile.getId()).orElse(null);
        if (data == null) {
            throw new CommandException(Translations.text("amu.unknown_player", profile.getName()));
        }
        boolean admin = AMUCommandBase.isAdmin(sender);
        EntityPlayerMP online = Players.byUuid(server, profile.getId());
        boolean visibleOnline = online != null && (admin || !VanishManager.isVanished(profile.getId()));
        if (visibleOnline) {
            AMUCommandBase.reply(
                    sender, Translations.translatable("amu.seen.online", profile.getName()), EnumChatFormatting.GREEN);
        } else {
            long logout = data.lastLogoutTime();
            AMUCommandBase.reply(
                    sender,
                    Translations.translatable(
                            "amu.seen.offline", profile.getName(), TimeFormat.dateTime(logout), TimeFormat.ago(logout)),
                    EnumChatFormatting.YELLOW);
        }
        AMUCommandBase.reply(
                sender,
                Translations.translatable("amu.seen.first_join", TimeFormat.dateTime(data.firstJoinTime())),
                EnumChatFormatting.GRAY);
        if (admin) {
            TeleportPos pos = online != null ? TeleportPos.of(online) : data.lastSeen();
            if (pos == null) {
                return;
            }
            IChatComponent line = Text.color(
                    Translations.translatable("amu.seen.position", pos.dimensionLabel(), pos.posAsString()),
                    EnumChatFormatting.AQUA);
            Text.runCommand(line, "/tpx " + pos.dimension() + " " + pos.posAsString());
            Text.hover(line, Translations.translatable("amu.click_to_teleport"));
            AMUCommandBase.reply(sender, line);
        }
    }
}
