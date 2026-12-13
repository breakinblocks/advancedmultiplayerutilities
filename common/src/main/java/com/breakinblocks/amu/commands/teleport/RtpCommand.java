package com.breakinblocks.amu.commands.teleport;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.CommandUtil;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.teleport.DimensionFilter;
import com.breakinblocks.amu.teleport.RtpSearch;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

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
                .then(Commands.argument("maxDistance", IntegerArgumentType.integer(rtp.minDistance, rtp.maxDistance))
                        .requires(source ->
                                CommandUtil.player(source) != null && rtp.customMax(CommandUtil.player(source)))
                        .executes(context -> rtp(
                                context.getSource().getPlayerOrException(),
                                null,
                                rtp.minDistance,
                                IntegerArgumentType.getInteger(context, "maxDistance"))))
                .then(Commands.argument("minDistance", IntegerArgumentType.integer(0, rtp.maxDistance))
                        .requires(source ->
                                CommandUtil.player(source) != null && rtp.customMinMax(CommandUtil.player(source)))
                        .then(Commands.argument("maxDistance", IntegerArgumentType.integer(0, rtp.maxDistance))
                                .executes(context -> rtp(
                                        context.getSource().getPlayerOrException(),
                                        null,
                                        IntegerArgumentType.getInteger(context, "minDistance"),
                                        IntegerArgumentType.getInteger(context, "maxDistance")))))
                .then(Commands.literal("dimension")
                        .requires(source ->
                                CommandUtil.player(source) != null && rtp.otherDimension(CommandUtil.player(source)))
                        .then(Commands.argument("dimension", DimensionArgument.dimension())
                                .executes(context -> rtp(
                                        context.getSource().getPlayerOrException(),
                                        DimensionArgument.getDimension(context, "dimension"),
                                        rtp.minDistance,
                                        rtp.maxDistance))
                                .then(Commands.argument(
                                                "maxDistance",
                                                IntegerArgumentType.integer(rtp.minDistance, rtp.maxDistance))
                                        .requires(source -> CommandUtil.player(source) != null
                                                && rtp.customMax(CommandUtil.player(source)))
                                        .executes(context -> rtp(
                                                context.getSource().getPlayerOrException(),
                                                DimensionArgument.getDimension(context, "dimension"),
                                                rtp.minDistance,
                                                IntegerArgumentType.getInteger(context, "maxDistance"))))
                                .then(Commands.argument("minDistance", IntegerArgumentType.integer(0, rtp.maxDistance))
                                        .requires(source -> CommandUtil.player(source) != null
                                                && rtp.customMinMax(CommandUtil.player(source)))
                                        .then(Commands.argument(
                                                        "maxDistance", IntegerArgumentType.integer(0, rtp.maxDistance))
                                                .executes(context -> rtp(
                                                        context.getSource().getPlayerOrException(),
                                                        DimensionArgument.getDimension(context, "dimension"),
                                                        IntegerArgumentType.getInteger(context, "minDistance"),
                                                        IntegerArgumentType.getInteger(context, "maxDistance"))))))));
    }

    private static int rtp(ServerPlayer player, ServerLevel target, int minDistance, int maxDistance) {
        ServerLevel level = target == null ? player.getLevel() : target;
        if (maxDistance < minDistance) {
            player.displayClientMessage(
                    Translations.translatable("amu.rtp.max_less_than_min").withStyle(ChatFormatting.RED), false);
            return 0;
        }
        boolean exempt = player.hasPermissions(2) && AMUConfig.get().teleportation.adminsExemptDimensionBlacklists;
        if (!exempt && !DimensionFilter.isRtpAllowed(level.dimension())) {
            player.displayClientMessage(
                    Translations.translatable("amu.rtp.not_here").withStyle(ChatFormatting.RED), false);
            return 0;
        }
        return PlayerDataStore.getOrCreate(player)
                .map(data -> data.rtpTeleporter
                        .teleport(player, p -> {
                            p.displayClientMessage(Translations.translatable("amu.rtp.looking"), false);
                            return RtpSearch.find(level, p, minDistance, maxDistance);
                        })
                        .report(player))
                .orElse(0);
    }
}
