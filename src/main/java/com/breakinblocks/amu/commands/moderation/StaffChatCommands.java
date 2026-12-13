package com.breakinblocks.amu.commands.moderation;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.moderation.StaffChat;
import com.breakinblocks.amu.util.Translations;
import java.util.Arrays;
import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;

public final class StaffChatCommands implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.staffchat.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Arrays.asList(
                new AMUCommandBase("staffchat", 0) {
                    @Override
                    public String getUsage(ICommandSender sender) {
                        return "/staffchat <message>";
                    }

                    @Override
                    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
                        return StaffChat.canUse(sender);
                    }

                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        if (args.length == 0) {
                            throw new CommandException(getUsage(sender));
                        }
                        send(server, sender, joinFrom(args, 0));
                    }
                },
                new AMUCommandBase("sc", 0) {
                    @Override
                    public String getUsage(ICommandSender sender) {
                        return "/sc [message]";
                    }

                    @Override
                    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
                        return StaffChat.canUse(sender);
                    }

                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        if (args.length == 0) {
                            toggle(requirePlayer(sender));
                        } else {
                            send(server, sender, joinFrom(args, 0));
                        }
                    }
                });
    }

    private static void send(MinecraftServer server, ICommandSender sender, String message) {
        EntityPlayerMP player = AMUCommandBase.player(sender);
        if (player != null
                && PlayerDataStore.get(player.getUniqueID())
                        .map(PlayerData::isMuted)
                        .orElse(false)) {
            AMUCommandBase.reply(player, Translations.translatable("amu.mute.you_are_muted"), EnumChatFormatting.RED);
            return;
        }
        StaffChat.send(server, sender.func_145748_c_(), message);
    }

    private static void toggle(EntityPlayerMP player) {
        PlayerDataStore.getOrCreate(player).ifPresent(data -> {
            boolean enabled = !data.staffChatMode();
            data.setStaffChatMode(enabled);
            AMUCommandBase.reply(
                    player,
                    Translations.translatable(enabled ? "amu.staffchat.mode_on" : "amu.staffchat.mode_off"),
                    EnumChatFormatting.AQUA);
        });
    }
}
