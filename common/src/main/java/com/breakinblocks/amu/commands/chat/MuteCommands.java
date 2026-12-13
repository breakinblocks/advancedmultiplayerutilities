package com.breakinblocks.amu.commands.chat;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.WorldData;
import com.breakinblocks.amu.util.DurationInfo;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestLiteralString;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

public final class MuteCommands implements AMUCommand {
    public MuteCommands() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.mute.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(
                Commands.literal("mute")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(context ->
                                        mute(context.getSource(), EntityArgument.getPlayer(context, "player"), ""))
                                .then(Commands.argument("until", StringArgument.greedyString())
                                        .suggests(SuggestLiteralString.suggestLiteral(
                                                "5m", "10m", "1h", "1d", "1w", "*", "<number>[smhdw]"))
                                        .executes(context -> mute(
                                                context.getSource(),
                                                EntityArgument.getPlayer(context, "player"),
                                                StringArgument.getString(context, "until"))))),
                Commands.literal("unmute")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(context ->
                                        unmute(context.getSource(), EntityArgument.getPlayer(context, "player")))));
    }

    private static int mute(CommandSourceStack source, ServerPlayer target, String duration)
            throws CommandSyntaxException {
        DurationInfo info = DurationInfo.parse(duration);
        return PlayerDataStore.getOrCreate(target)
                .map(data -> {
                    data.setMuted(true);
                    WorldData.setMuteTimeout(target.getUUID(), info.until());
                    notify(
                            source,
                            target,
                            Translations.translatable(
                                    "amu.mute.muted",
                                    target.getDisplayName(),
                                    source.getDisplayName(),
                                    info.description()));
                    return 1;
                })
                .orElse(0);
    }

    private static int unmute(CommandSourceStack source, ServerPlayer target) {
        return PlayerDataStore.getOrCreate(target)
                .map(data -> {
                    data.setMuted(false);
                    WorldData.setMuteTimeout(target.getUUID(), -1L);
                    notify(
                            source,
                            target,
                            Translations.translatable(
                                    "amu.mute.unmuted", target.getDisplayName(), source.getDisplayName()));
                    return 1;
                })
                .orElse(0);
    }

    private static void notify(CommandSourceStack source, ServerPlayer target, Component message) {
        for (ServerPlayer player : source.getServer().getPlayerList().getPlayers()) {
            if (player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER) || player == target) {
                player.sendSystemMessage(message, false);
            }
        }
        if (!source.isPlayer()) {
            source.sendSuccess(() -> message, true);
        }
    }
}
