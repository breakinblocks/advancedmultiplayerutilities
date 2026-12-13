package com.breakinblocks.amu.commands.chat;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.events.ServerEvents;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

public final class RecordingCommands implements AMUCommand {
    public RecordingCommands() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.rec.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(
                status("recording", PlayerData.RecordingStatus.RECORDING),
                status("streaming", PlayerData.RecordingStatus.STREAMING));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> status(String name, PlayerData.RecordingStatus status) {
        return Commands.literal(name)
                .executes(context -> toggle(context.getSource().getPlayerOrException(), status))
                .then(Commands.argument("player", EntityArgument.player())
                        .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                        .executes(context -> toggle(EntityArgument.getPlayer(context, "player"), status)));
    }

    private static int toggle(ServerPlayer player, PlayerData.RecordingStatus status) {
        return PlayerDataStore.getOrCreate(player)
                .map(data -> {
                    boolean enabling = data.recording() != status;
                    data.setRecording(enabling ? status : PlayerData.RecordingStatus.NONE);
                    ServerEvents.refreshDisplayName(player);
                    String key = status == PlayerData.RecordingStatus.RECORDING
                            ? (enabling ? "amu.status.start_record" : "amu.status.stop_record")
                            : (enabling ? "amu.status.start_stream" : "amu.status.stop_stream");
                    Component message = player.getDisplayName()
                            .copy()
                            .withStyle(ChatFormatting.YELLOW)
                            .append(" ")
                            .append(Translations.translatable(key));
                    player.level().getServer().getPlayerList().broadcastSystemMessage(message, false);
                    data.sendTabName(player.level().getServer());
                    return 1;
                })
                .orElse(0);
    }
}
