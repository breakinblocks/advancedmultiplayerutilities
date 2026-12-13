package com.breakinblocks.amu.commands.chat;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.events.ServerEvents;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class NicknameCommands implements AMUCommand {
    private static final int MAX_LENGTH = 30;

    public NicknameCommands() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.nick.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(
                Commands.literal("nickname")
                        .executes(context -> nickname(
                                context.getSource(), context.getSource().getPlayerOrException(), "", false))
                        .then(Commands.argument("nickname", StringArgument.greedyString())
                                .executes(context -> nickname(
                                        context.getSource(),
                                        context.getSource().getPlayerOrException(),
                                        StringArgument.getString(context, "nickname"),
                                        false))),
                Commands.literal("nicknamefor")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(context -> nickname(
                                        context.getSource(), EntityArgument.getPlayer(context, "player"), "", true))
                                .then(Commands.argument("nickname", StringArgument.greedyString())
                                        .executes(context -> nickname(
                                                context.getSource(),
                                                EntityArgument.getPlayer(context, "player"),
                                                StringArgument.getString(context, "nickname"),
                                                true)))));
    }

    private static int nickname(CommandSourceStack source, ServerPlayer target, String nick, boolean admin) {
        String trimmed = nick.trim();
        if (trimmed.length() > MAX_LENGTH) {
            source.sendFailure(
                    Translations.translatable("amu.nick.too_long", MAX_LENGTH).withStyle(ChatFormatting.RED));
            return 0;
        }
        return PlayerDataStore.getOrCreate(target)
                .map(data -> {
                    data.setNick(trimmed);
                    ServerEvents.refreshDisplayName(target);
                    Component message = trimmed.isEmpty()
                            ? Translations.translatable("amu.nick.reset")
                            : Translations.translatable("amu.nick.changed", trimmed);
                    if (admin) {
                        source.sendSuccess(() -> message, true);
                        if (source.getPlayer() != target) {
                            target.sendSystemMessage(message, false);
                        }
                    } else {
                        target.sendSystemMessage(message, false);
                    }
                    data.sendTabName(source.getServer());
                    return 1;
                })
                .orElse(0);
    }
}
