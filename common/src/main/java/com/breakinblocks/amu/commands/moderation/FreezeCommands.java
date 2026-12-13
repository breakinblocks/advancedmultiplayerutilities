package com.breakinblocks.amu.commands.moderation;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.moderation.FreezeManager;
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

public final class FreezeCommands implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.freeze.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(
                Commands.literal("freeze")
                        .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(
                                        ctx -> freeze(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), true))),
                Commands.literal("unfreeze")
                        .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx ->
                                        freeze(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), false))));
    }

    private static int freeze(CommandSourceStack source, ServerPlayer target, boolean freeze) {
        if (freeze) {
            FreezeManager.freeze(target);
        } else {
            FreezeManager.unfreeze(target);
        }
        Component message = Translations.translatable(
                        freeze ? "amu.freeze.notify_frozen" : "amu.freeze.notify_unfrozen",
                        target.getDisplayName(),
                        source.getDisplayName())
                .withStyle(ChatFormatting.GOLD);
        ModerationFeedback.notifyAdmins(source, target, message);
        return 1;
    }
}
