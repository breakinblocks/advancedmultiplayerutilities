package com.breakinblocks.amu.commands.chat;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.events.ServerEvents;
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

public final class RecordingCommands implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.rec.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Arrays.asList(
                status("recording", PlayerData.RecordingStatus.RECORDING),
                status("streaming", PlayerData.RecordingStatus.STREAMING));
    }

    private static ICommand status(String name, PlayerData.RecordingStatus status) {
        return new AMUCommandBase(name, 0) {
            @Override
            public String getUsage(ICommandSender sender) {
                return "/" + name + " [player]";
            }

            @Override
            protected void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                EntityPlayerMP target;
                if (args.length > 0) {
                    if (!isAdmin(sender)) {
                        throw new CommandException("commands.generic.permission");
                    }
                    target = getPlayer(server, sender, args[0]);
                } else {
                    target = requirePlayer(sender);
                }
                toggle(server, target, status);
            }

            @Override
            protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                return args.length == 1 && isAdmin(sender) ? players(server, args) : Collections.<String>emptyList();
            }
        };
    }

    private static void toggle(MinecraftServer server, EntityPlayerMP player, PlayerData.RecordingStatus status) {
        PlayerDataStore.getOrCreate(player).ifPresent(data -> {
            boolean enabling = data.recording() != status;
            data.setRecording(enabling ? status : PlayerData.RecordingStatus.NONE);
            ServerEvents.refreshDisplayName(player);
            String key = status == PlayerData.RecordingStatus.RECORDING
                    ? (enabling ? "amu.status.start_record" : "amu.status.stop_record")
                    : (enabling ? "amu.status.start_stream" : "amu.status.stop_stream");
            ITextComponent message = Text.join(
                    Text.color(player.getDisplayName().createCopy(), TextFormatting.YELLOW),
                    " ",
                    Translations.translatable(key));
            server.getPlayerList().sendMessage(message);
            data.sendTabName(server);
        });
    }
}
