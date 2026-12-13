package com.breakinblocks.amu.commands.teleport;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.CommandPermissions;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.SavedTeleportManager;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.server.players.NameAndId;

public final class HomeCommands implements AMUCommand {
    public HomeCommands() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().teleportation.home.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(
                Commands.literal("home")
                        .executes(context -> home(context.getSource().getPlayerOrException(), "home"))
                        .then(Commands.argument("name", StringArgument.greedyString())
                                .suggests(SuggestionProviders.serverOnly((server, context, builder) ->
                                        SuggestionContext.suggest(homeNames(context), builder)))
                                .executes(context -> home(
                                        context.getSource().getPlayerOrException(),
                                        StringArgument.getString(context, "name")))),
                Commands.literal("sethome")
                        .executes(context -> setHome(context.getSource().getPlayerOrException(), "home"))
                        .then(Commands.argument("name", StringArgument.greedyString())
                                .executes(context -> setHome(
                                        context.getSource().getPlayerOrException(),
                                        StringArgument.getString(context, "name")))),
                Commands.literal("delhome")
                        .executes(context -> delHome(context.getSource().getPlayerOrException(), "home"))
                        .then(Commands.argument("name", StringArgument.greedyString())
                                .suggests(SuggestionProviders.serverOnly((server, context, builder) ->
                                        SuggestionContext.suggest(homeNames(context), builder)))
                                .executes(context -> delHome(
                                        context.getSource().getPlayerOrException(),
                                        StringArgument.getString(context, "name")))),
                Commands.literal("listhomes")
                        .executes(context -> listHomes(
                                context.getSource(),
                                context.getSource().getPlayerOrException().nameAndId()))
                        .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                .requires(Commands.hasPermission(CommandPermissions.LIST_OTHER_HOMES))
                                .executes(context -> listHomes(
                                        context.getSource(),
                                        GameProfileArgument.getGameProfiles(context, "player")
                                                .iterator()
                                                .next()))));
    }

    private static Set<String> homeNames(CommandContext<? extends SuggestionContext> context) {
        if (!(context.getSource().entity() instanceof ServerPlayer player)) {
            return Set.of();
        }
        return PlayerDataStore.getOrCreate(player)
                .map(data -> data.homes().names())
                .orElse(Set.of());
    }

    private static int home(ServerPlayer player, String name) {
        return PlayerDataStore.getOrCreate(player)
                .map(data -> data.homes()
                        .teleportTo(name, player, data.homeTeleporter)
                        .report(player))
                .orElse(0);
    }

    private static int setHome(ServerPlayer player, String name) {
        return PlayerDataStore.getOrCreate(player)
                .map(data -> {
                    int minY = AMUConfig.get().teleportation.home.homeMinY;
                    if (player.blockPosition().getY() < minY) {
                        player.sendSystemMessage(
                                Translations.translatable("amu.home.y_too_low", minY)
                                        .withStyle(ChatFormatting.RED),
                                false);
                        return 0;
                    }
                    try {
                        data.homes().add(name, TeleportPos.of(player), player);
                    } catch (SavedTeleportManager.TooManyDestinationsException e) {
                        player.sendSystemMessage(
                                Translations.translatable("amu.home.too_many").withStyle(ChatFormatting.RED), false);
                        return 0;
                    }
                    player.sendSystemMessage(Translations.translatable("amu.home.set", name.toLowerCase()), false);
                    return 1;
                })
                .orElse(0);
    }

    private static int delHome(ServerPlayer player, String name) {
        return PlayerDataStore.getOrCreate(player)
                .map(data -> {
                    if (data.homes().delete(name)) {
                        player.sendSystemMessage(
                                Translations.translatable("amu.home.deleted", name.toLowerCase()), false);
                        return 1;
                    }
                    player.sendSystemMessage(
                            Translations.translatable("amu.home.not_found").withStyle(ChatFormatting.RED), false);
                    return 0;
                })
                .orElse(0);
    }

    private static int listHomes(CommandSourceStack source, NameAndId profile) {
        return PlayerDataStore.getOrCreate(source.getServer(), profile.id())
                .map(data -> {
                    if (data.homes().names().isEmpty()) {
                        source.sendSuccess(() -> Translations.translatable("amu.none"), false);
                        return 1;
                    }
                    source.sendSuccess(
                            () -> Translations.translatable("amu.home.list_header", profile.name())
                                    .withStyle(ChatFormatting.GOLD),
                            false);
                    source.sendSuccess(() -> Component.literal("---").withStyle(ChatFormatting.GOLD), false);
                    TeleportPos origin =
                            new TeleportPos(source.getLevel().dimension(), BlockPos.containing(source.getPosition()));
                    data.homes()
                            .entries()
                            .forEach(entry -> source.sendSuccess(() -> destinationLine(source, entry, origin), false));
                    return 1;
                })
                .orElseGet(() -> {
                    source.sendFailure(Translations.translatable("amu.player.unknown", profile.name()));
                    return 0;
                });
    }

    static MutableComponent destinationLine(
            CommandSourceStack source, SavedTeleportManager.Entry entry, TeleportPos origin) {
        MutableComponent line = Translations.translatable(
                "amu.destination.line",
                Component.literal(entry.name()).withStyle(ChatFormatting.AQUA),
                entry.destination().distanceString(origin));
        if (source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
            line.withStyle(Style.EMPTY
                    .withClickEvent(new ClickEvent.RunCommand(
                            "/execute in " + entry.destination().dimension().identifier() + " run tp @s "
                                    + entry.destination().posAsString()))
                    .withHoverEvent(new HoverEvent.ShowText(Translations.translatable("amu.click_to_teleport"))));
        }
        return line;
    }
}
