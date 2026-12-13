package com.breakinblocks.amu.commands.teleport;

import com.breakinblocks.amu.api.TeleportResult;
import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.data.WorldData;
import com.breakinblocks.amu.integration.Permissions;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

public final class WarpCommands implements AMUCommand {
    public WarpCommands() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().teleportation.warp.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(
                Commands.literal("warp")
                        .then(Commands.argument("name", StringArgument.greedyString())
                                .suggests(SuggestionProviders.serverOnly((server, context, builder) ->
                                        SuggestionContext.suggest(
                                                visibleWarps(
                                                        context.getSource().entity() instanceof ServerPlayer player
                                                                ? player
                                                                : null),
                                                builder)))
                                .executes(context -> warp(
                                        context.getSource().getPlayerOrException(),
                                        StringArgument.getString(context, "name")))),
                Commands.literal("setwarp")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("name", StringArgument.greedyString())
                                .executes(context -> setWarp(
                                        context.getSource().getPlayerOrException(),
                                        StringArgument.getString(context, "name")))),
                Commands.literal("delwarp")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("name", StringArgument.greedyString())
                                .suggests(SuggestionProviders.serverOnly(
                                        (server, context, builder) -> SuggestionContext.suggest(
                                                WorldData.warps().names(), builder)))
                                .executes(context -> delWarp(
                                        context.getSource().getPlayerOrException(),
                                        StringArgument.getString(context, "name")))),
                Commands.literal("listwarps").executes(context -> listWarps(context.getSource())));
    }

    static boolean canUse(@Nullable ServerPlayer player, String name) {
        return player == null
                || player.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)
                || Permissions.getBool(player, true, "amu.warp." + name.toLowerCase());
    }

    private static List<String> visibleWarps(@Nullable ServerPlayer player) {
        return WorldData.warps().names().stream()
                .filter(name -> canUse(player, name))
                .toList();
    }

    private static int warp(ServerPlayer player, String name) {
        if (!canUse(player, name)) {
            return TeleportResult.UNKNOWN_DESTINATION.report(player);
        }
        return PlayerDataStore.getOrCreate(player)
                .map(data -> WorldData.warps()
                        .teleportTo(name, player, data.warpTeleporter)
                        .report(player))
                .orElse(0);
    }

    private static int setWarp(ServerPlayer player, String name) {
        WorldData.warps().add(name, TeleportPos.of(player), player);
        player.sendSystemMessage(Translations.translatable("amu.warp.set", name.toLowerCase()), false);
        return 1;
    }

    private static int delWarp(ServerPlayer player, String name) {
        if (WorldData.warps().delete(name)) {
            player.sendSystemMessage(Translations.translatable("amu.warp.deleted", name.toLowerCase()), false);
            return 1;
        }
        player.sendSystemMessage(Translations.translatable("amu.warp.not_found"), false);
        return 0;
    }

    private static int listWarps(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        List<String> names = visibleWarps(player);
        if (names.isEmpty()) {
            source.sendSuccess(() -> Translations.translatable("amu.none"), false);
            return 1;
        }
        TeleportPos origin = new TeleportPos(source.getLevel().dimension(), BlockPos.containing(source.getPosition()));
        WorldData.warps()
                .entries()
                .filter(entry -> names.contains(entry.name()))
                .forEach(entry -> source.sendSuccess(() -> HomeCommands.destinationLine(source, entry, origin), false));
        return 1;
    }
}
