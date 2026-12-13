package com.breakinblocks.amu.commands.social;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.social.Messaging;
import com.breakinblocks.amu.util.Players;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import com.mojang.authlib.GameProfile;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;

public final class MessagingCommands implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.messaging.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Arrays.asList(
                new AMUCommandBase("pm", 0, "m") {
                    @Override
                    public String getUsage(ICommandSender sender) {
                        return "/pm <player> <message>";
                    }

                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        if (args.length < 2) {
                            throw new CommandException(getUsage(sender));
                        }
                        EntityPlayerMP self = requirePlayer(sender);
                        EntityPlayerMP receiver = getPlayer(server, sender, args[0]);
                        if (!muted(self)) {
                            Messaging.sendPrivate(self, receiver, joinFrom(args, 1));
                        }
                    }

                    @Override
                    protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                        return args.length == 1 ? players(server, args) : Collections.<String>emptyList();
                    }
                },
                new AMUCommandBase("r", 0) {
                    @Override
                    public String getUsage(ICommandSender sender) {
                        return "/r <message>";
                    }

                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        if (args.length == 0) {
                            throw new CommandException(getUsage(sender));
                        }
                        EntityPlayerMP self = requirePlayer(sender);
                        if (muted(self)) {
                            return;
                        }
                        UUID partner = PlayerDataStore.get(self.getUniqueID())
                                .map(PlayerData::lastMessagePartner)
                                .orElse(null);
                        if (partner == null) {
                            throw new CommandException(Translations.text("amu.pm.nobody_to_reply"));
                        }
                        EntityPlayerMP receiver = Players.byUuid(server, partner);
                        if (receiver == null) {
                            throw new CommandException(Translations.text("amu.pm.partner_offline"));
                        }
                        Messaging.sendPrivate(self, receiver, joinFrom(args, 0));
                    }
                },
                new AMUCommandBase("ignore", 0) {
                    @Override
                    public String getUsage(ICommandSender sender) {
                        return "/ignore <player>";
                    }

                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        if (args.length == 0) {
                            throw new CommandException(getUsage(sender));
                        }
                        EntityPlayerMP self = requirePlayer(sender);
                        EntityPlayerMP target = getPlayer(server, sender, args[0]);
                        if (target.canCommandSenderUseCommand(2, "")) {
                            throw new CommandException(Translations.text("amu.ignore.cannot"));
                        }
                        boolean added = Messaging.toggleIgnore(self, target.getUniqueID());
                        reply(
                                self,
                                Translations.translatable(
                                        added ? "amu.ignore.added" : "amu.ignore.removed", target.func_145748_c_()),
                                EnumChatFormatting.GRAY);
                    }

                    @Override
                    protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                        return args.length == 1 ? players(server, args) : Collections.<String>emptyList();
                    }
                },
                new AMUCommandBase("ignorelist", 0) {
                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        EntityPlayerMP self = requirePlayer(sender);
                        PlayerData data = PlayerDataStore.getOrCreate(self).orElse(null);
                        if (data == null || data.ignored().isEmpty()) {
                            reply(self, Translations.translatable("amu.ignore.list_empty"), EnumChatFormatting.GRAY);
                            return;
                        }
                        reply(
                                self,
                                Translations.translatable(
                                        "amu.ignore.list_header", data.ignored().size()),
                                EnumChatFormatting.GOLD);
                        for (UUID uuid : data.ignored()) {
                            GameProfile profile = Players.cachedProfile(server, uuid);
                            String name = profile == null ? uuid.toString() : profile.getName();
                            reply(self, Text.colored("• " + name, EnumChatFormatting.AQUA));
                        }
                    }
                });
    }

    private static boolean muted(EntityPlayerMP sender) {
        if (PlayerDataStore.get(sender.getUniqueID()).map(PlayerData::isMuted).orElse(false)) {
            AMUCommandBase.reply(sender, Translations.translatable("amu.mute.you_are_muted"), EnumChatFormatting.RED);
            return true;
        }
        return false;
    }
}
