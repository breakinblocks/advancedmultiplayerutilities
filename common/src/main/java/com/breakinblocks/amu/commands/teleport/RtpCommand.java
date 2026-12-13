package com.breakinblocks.amu.commands.teleport;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.CommandPermissions;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.teleport.DimensionFilter;
import com.breakinblocks.amu.teleport.RtpSearch;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

public final class RtpCommand implements AMUCommand {
    public RtpCommand() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().teleportation.rtp.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        AMUConfig.Rtp rtp = AMUConfig.get().teleportation.rtp;
        return List.of(Commands.literal("rtp")
                .executes(context ->
                        rtp(context.getSource().getPlayerOrException(), null, rtp.minDistance, rtp.maxDistance))
                .then(Commands.argument("maxDistance", IntegerArgument.integer(rtp.minDistance, rtp.maxDistance))
                        .requires(Commands.hasPermission(CommandPermissions.RTP_CUSTOM_MAX))
                        .executes(context -> rtp(
                                context.getSource().getPlayerOrException(),
                                null,
                                rtp.minDistance,
                                IntegerArgument.getInteger(context, "maxDistance"))))
                .then(Commands.argument("minDistance", IntegerArgument.integer(0, rtp.maxDistance))
                        .requires(Commands.hasPermission(CommandPermissions.RTP_CUSTOM_MIN_MAX))
                        .then(Commands.argument("maxDistance", IntegerArgument.integer(0, rtp.maxDistance))
                                .executes(context -> rtp(
                                        context.getSource().getPlayerOrException(),
                                        null,
                                        IntegerArgument.getInteger(context, "minDistance"),
                                        IntegerArgument.getInteger(context, "maxDistance")))))
                .then(Commands.literal("dimension")
                        .requires(Commands.hasPermission(CommandPermissions.RTP_OTHER_DIMENSION))
                        .then(Commands.argument("dimension", DimensionArgument.dimension())
                                .executes(context -> rtp(
                                        context.getSource().getPlayerOrException(),
                                        DimensionArgument.getDimension(context, "dimension"),
                                        rtp.minDistance,
                                        rtp.maxDistance))
                                .then(Commands.argument(
                                                "maxDistance",
                                                IntegerArgument.integer(rtp.minDistance, rtp.maxDistance))
                                        .requires(Commands.hasPermission(CommandPermissions.RTP_CUSTOM_MAX))
                                        .executes(context -> rtp(
                                                context.getSource().getPlayerOrException(),
                                                DimensionArgument.getDimension(context, "dimension"),
                                                rtp.minDistance,
                                                IntegerArgument.getInteger(context, "maxDistance"))))
                                .then(Commands.argument("minDistance", IntegerArgument.integer(0, rtp.maxDistance))
                                        .requires(Commands.hasPermission(CommandPermissions.RTP_CUSTOM_MIN_MAX))
                                        .then(Commands.argument(
                                                        "maxDistance", IntegerArgument.integer(0, rtp.maxDistance))
                                                .executes(context -> rtp(
                                                        context.getSource().getPlayerOrException(),
                                                        DimensionArgument.getDimension(context, "dimension"),
                                                        IntegerArgument.getInteger(context, "minDistance"),
                                                        IntegerArgument.getInteger(context, "maxDistance"))))))));
    }

    private static int rtp(ServerPlayer player, ServerLevel target, int minDistance, int maxDistance) {
        ServerLevel level = target == null ? player.level() : target;
        if (maxDistance < minDistance) {
            player.sendSystemMessage(
                    Translations.translatable("amu.rtp.max_less_than_min").withStyle(ChatFormatting.RED), false);
            return 0;
        }
        boolean exempt = player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)
                && AMUConfig.get().teleportation.adminsExemptDimensionBlacklists;
        if (!exempt && !DimensionFilter.isRtpAllowed(level.dimension())) {
            player.sendSystemMessage(
                    Translations.translatable("amu.rtp.not_here").withStyle(ChatFormatting.RED), false);
            return 0;
        }
        return PlayerDataStore.getOrCreate(player)
                .map(data -> data.rtpTeleporter
                        .teleport(player, p -> {
                            p.sendSystemMessage(Translations.translatable("amu.rtp.looking"), false);
                            return RtpSearch.find(level, p, minDistance, maxDistance);
                        })
                        .report(player))
                .orElse(0);
    }
}
