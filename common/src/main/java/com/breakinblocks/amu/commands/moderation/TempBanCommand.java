package com.breakinblocks.amu.commands.moderation;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.DurationInfo;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Date;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.UserBanListEntry;

public final class TempBanCommand implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.tempban.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(Commands.literal("tempban")
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_ADMIN))
                .then(Commands.argument("player", GameProfileArgument.gameProfile())
                        .then(Commands.argument("duration", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        Stream.of("5m", "1h", "1d", "1w", "*"), builder))
                                .executes(ctx -> ban(ctx, ""))
                                .then(Commands.argument("reason", StringArgumentType.greedyString())
                                        .executes(ctx -> ban(ctx, StringArgumentType.getString(ctx, "reason")))))));
    }

    private static int ban(CommandContext<CommandSourceStack> ctx, String reason) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        DurationInfo info = DurationInfo.parse(StringArgumentType.getString(ctx, "duration"));
        String finalReason = reason.isBlank()
                ? Translations.translatable("amu.tempban.default_reason").getString()
                : reason;
        int count = 0;
        for (NameAndId profile : GameProfileArgument.getGameProfiles(ctx, "player")) {
            Date expires = info.isIndefinite() ? null : new Date(info.until());
            UserBanListEntry entry =
                    new UserBanListEntry(profile, new Date(), source.getTextName(), expires, finalReason);
            source.getServer().getPlayerList().getBans().add(entry);
            ServerPlayer online = source.getServer().getPlayerList().getPlayer(profile.id());
            if (online != null) {
                online.connection.disconnect(
                        Translations.translatable("amu.tempban.kick", finalReason, info.description()));
            }
            Component message = Translations.translatable(
                            "amu.tempban.banned",
                            profile.name(),
                            source.getDisplayName(),
                            info.description(),
                            finalReason)
                    .withStyle(ChatFormatting.GOLD);
            ModerationFeedback.notifyAdmins(source, null, message);
            count++;
        }
        return count;
    }
}
