package com.breakinblocks.amu.commands.misc;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.CommandUtil;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.integration.Permissions;
import com.breakinblocks.amu.moderation.VanishManager;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Comparator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.server.level.ServerPlayer;

public final class NearCommand implements AMUCommand {
    private static final int DEFAULT_RADIUS = 200;
    private static final int DEFAULT_MAX_RADIUS = 16;

    public NearCommand() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.near.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(Commands.literal("near")
                .executes(ctx -> show(ctx.getSource(), ctx.getSource().getPlayerOrException(), DEFAULT_RADIUS))
                .then(Commands.argument("radius", IntegerArgumentType.integer(1))
                        .executes(ctx -> show(
                                ctx.getSource(),
                                ctx.getSource().getPlayerOrException(),
                                IntegerArgumentType.getInteger(ctx, "radius"))))
                .then(Commands.argument("player", EntityArgument.player())
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> show(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), DEFAULT_RADIUS))
                        .then(Commands.argument("radius", IntegerArgumentType.integer(1))
                                .executes(ctx -> show(
                                        ctx.getSource(),
                                        EntityArgument.getPlayer(ctx, "player"),
                                        IntegerArgumentType.getInteger(ctx, "radius"))))));
    }

    private static int show(CommandSourceStack source, ServerPlayer target, int requestedRadius) {
        int radius = requestedRadius;
        boolean admin = source.hasPermission(2);
        if (!admin && CommandUtil.isPlayer(source)) {
            int max = Permissions.getInt(CommandUtil.player(source), DEFAULT_MAX_RADIUS, "amu.near.max_radius");
            if (radius > max) {
                source.sendSuccess(
                        Translations.translatable("amu.near.limit_radius", max).withStyle(ChatFormatting.GOLD), false);
                radius = max;
            }
        }
        int finalRadius = radius;
        int radiusSquared = radius * radius;
        List<ServerPlayer> nearby = target.getServer().getPlayerList().getPlayers().stream()
                .filter(other -> other != target)
                .filter(other -> other.getLevel() == target.getLevel())
                .filter(other -> admin || !VanishManager.isVanished(other.getUUID()))
                .filter(other -> other.distanceToSqr(target) < radiusSquared)
                .sorted(Comparator.comparingDouble(other -> other.distanceToSqr(target)))
                .toList();
        source.sendSuccess(
                Translations.translatable("amu.near.players_within", nearby.size(), finalRadius)
                        .withStyle(ChatFormatting.YELLOW),
                false);
        for (ServerPlayer other : nearby) {
            String distance = String.format("%.2f", other.distanceTo(target));
            source.sendSuccess(
                    new TextComponent("• ")
                            .append(other.getDisplayName())
                            .append(" - " + distance + "m")
                            .withStyle(ChatFormatting.AQUA),
                    false);
        }
        return 1;
    }
}
