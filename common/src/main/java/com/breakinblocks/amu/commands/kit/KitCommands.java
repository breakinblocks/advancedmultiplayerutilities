package com.breakinblocks.amu.commands.kit;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.CommandNames;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.Kit;
import com.breakinblocks.amu.data.KitManager;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.platform.Services;
import com.breakinblocks.amu.util.BlockUtil;
import com.breakinblocks.amu.util.DurationInfo;
import com.breakinblocks.amu.util.TimeFormat;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.commands.suggestions.SuggestLiteralString;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public final class KitCommands implements AMUCommand {
    private static final DynamicCommandExceptionType UNKNOWN_PLAYER_ID =
            new DynamicCommandExceptionType(id -> Translations.translatable("amu.kit.unknown_player_id", id));

    private static final SuggestionProvider<CommandSourceStack> COOLDOWNS =
            SuggestLiteralString.suggestLiteral("5m", "10m", "1h", "1d", "1w", "*", "<number>[smhdw]");

    public KitCommands() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.kit.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        LiteralArgumentBuilder<CommandSourceStack> kit =
                Commands.literal("kit").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS));
        kit.then(Commands.literal("create_from_player_inv")
                .then(Commands.argument("name", StringArgument.word())
                        .executes(context -> createFromPlayer(
                                context.getSource(), StringArgument.getString(context, "name"), "", false))
                        .then(Commands.argument("cooldown", StringArgument.greedyString())
                                .suggests(COOLDOWNS)
                                .executes(context -> createFromPlayer(
                                        context.getSource(),
                                        StringArgument.getString(context, "name"),
                                        StringArgument.getString(context, "cooldown"),
                                        false)))));
        kit.then(Commands.literal("create_from_player_hotbar")
                .then(Commands.argument("name", StringArgument.word())
                        .executes(context -> createFromPlayer(
                                context.getSource(), StringArgument.getString(context, "name"), "", true))
                        .then(Commands.argument("cooldown", StringArgument.greedyString())
                                .suggests(COOLDOWNS)
                                .executes(context -> createFromPlayer(
                                        context.getSource(),
                                        StringArgument.getString(context, "name"),
                                        StringArgument.getString(context, "cooldown"),
                                        true)))));
        kit.then(Commands.literal("create_from_block_inv")
                .then(Commands.argument("name", StringArgument.word())
                        .executes(context ->
                                createFromBlock(context.getSource(), StringArgument.getString(context, "name"), ""))
                        .then(Commands.argument("cooldown", StringArgument.greedyString())
                                .suggests(COOLDOWNS)
                                .executes(context -> createFromBlock(
                                        context.getSource(),
                                        StringArgument.getString(context, "name"),
                                        StringArgument.getString(context, "cooldown"))))));
        kit.then(Commands.literal("delete")
                .then(Commands.argument("name", StringArgument.word())
                        .suggests(SuggestionProviders.serverOnly(
                                (server, context, builder) -> suggestKits(null, builder)))
                        .executes(context -> delete(context.getSource(), StringArgument.getString(context, "name")))));
        kit.then(Commands.literal("list").executes(context -> list(context.getSource())));
        kit.then(Commands.literal("show")
                .then(Commands.argument("name", StringArgument.word())
                        .suggests(SuggestionProviders.serverOnly(
                                (server, context, builder) -> suggestKits(null, builder)))
                        .executes(context -> show(context.getSource(), StringArgument.getString(context, "name")))));
        kit.then(Commands.literal("give")
                .then(Commands.argument("players", EntityArgument.players())
                        .then(Commands.argument("name", StringArgument.word())
                                .suggests(SuggestionProviders.serverOnly(
                                        (server, context, builder) -> suggestKits(null, builder)))
                                .executes(context -> give(
                                        context.getSource(),
                                        StringArgument.getString(context, "name"),
                                        EntityArgument.getPlayers(context, "players"))))));
        kit.then(Commands.literal("put_in_block_inv")
                .then(Commands.argument("name", StringArgument.word())
                        .suggests(SuggestionProviders.serverOnly(
                                (server, context, builder) -> suggestKits(null, builder)))
                        .executes(context ->
                                putInBlock(context.getSource(), StringArgument.getString(context, "name")))));
        kit.then(Commands.literal("cooldown")
                .then(Commands.argument("name", StringArgument.word())
                        .suggests(SuggestionProviders.serverOnly(
                                (server, context, builder) -> suggestKits(null, builder)))
                        .then(Commands.argument("cooldown", StringArgument.greedyString())
                                .suggests(COOLDOWNS)
                                .executes(context -> setCooldown(
                                        context.getSource(),
                                        StringArgument.getString(context, "name"),
                                        StringArgument.getString(context, "cooldown"))))));
        kit.then(Commands.literal("reset_cooldown")
                .then(Commands.argument("name", StringArgument.word())
                        .suggests(SuggestionProviders.serverOnly(
                                (server, context, builder) -> suggestKits(null, builder)))
                        .executes(context -> resetAll(context.getSource(), StringArgument.getString(context, "name")))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(context -> resetOne(
                                        context.getSource(),
                                        StringArgument.getString(context, "name"),
                                        EntityArgument.getPlayer(context, "player")
                                                .getUUID())))
                        .then(Commands.argument("id", UuidArgument.uuid())
                                .executes(context -> resetOne(
                                        context.getSource(),
                                        StringArgument.getString(context, "name"),
                                        UuidArgument.getUuid(context, "id"))))));
        kit.then(Commands.literal("set_autogrant")
                .then(Commands.argument("name", StringArgument.word())
                        .suggests(SuggestionProviders.serverOnly(
                                (server, context, builder) -> suggestKits(null, builder)))
                        .then(Commands.argument("grant", BooleanArgument.bool())
                                .executes(context -> setAutoGrant(
                                        context.getSource(),
                                        StringArgument.getString(context, "name"),
                                        BooleanArgument.getBool(context, "grant"))))));

        LiteralArgumentBuilder<CommandSourceStack> giveMe = Commands.literal("give_me_kit")
                .then(Commands.argument("name", StringArgument.word())
                        .suggests(SuggestionProviders.serverOnly((server, context, builder) -> suggestKits(
                                context.getSource().entity() instanceof ServerPlayer player ? player : null, builder)))
                        .executes(context -> give(
                                context.getSource(),
                                StringArgument.getString(context, "name"),
                                List.of(context.getSource().getPlayerOrException()))));
        return List.of(kit, giveMe);
    }

    private static CompletableFuture<Suggestions> suggestKits(
            @Nullable ServerPlayer player, SuggestionsBuilder builder) {
        List<String> names = KitManager.all().stream()
                .filter(kit -> kit.playerCanClaim(player))
                .map(Kit::name)
                .toList();
        return SuggestionContext.suggest(names, builder);
    }

    private static int createFromPlayer(CommandSourceStack source, String name, String cooldown, boolean hotbarOnly)
            throws CommandSyntaxException {
        long seconds = DurationInfo.parseSeconds(cooldown);
        KitManager.createFromPlayer(name, source.getPlayerOrException(), seconds, hotbarOnly);
        source.sendSuccess(
                () -> Translations.translatable("amu.kit.created", name).withStyle(ChatFormatting.YELLOW), false);
        return 1;
    }

    private static int createFromBlock(CommandSourceStack source, String name, String cooldown)
            throws CommandSyntaxException {
        long seconds = DurationInfo.parseSeconds(cooldown);
        ServerPlayer player = source.getPlayerOrException();
        BlockHitResult hit = BlockUtil.focusedBlock(player, 5.5D).orElseThrow(KitManager.NOT_LOOKING_AT_BLOCK::create);
        KitManager.createFromBlock(name, player.level(), hit.getBlockPos(), hit.getDirection(), seconds);
        source.sendSuccess(
                () -> Translations.translatable("amu.kit.created", name).withStyle(ChatFormatting.YELLOW), false);
        return 1;
    }

    private static int delete(CommandSourceStack source, String name) throws CommandSyntaxException {
        KitManager.delete(name);
        source.sendSuccess(
                () -> Translations.translatable("amu.kit.deleted", name).withStyle(ChatFormatting.YELLOW), false);
        return 1;
    }

    private static int list(CommandSourceStack source) {
        Collection<Kit> kits = KitManager.all();
        source.sendSuccess(
                () -> Translations.translatable("amu.kit.count", kits.size()).withStyle(ChatFormatting.AQUA), false);
        kits.stream()
                .sorted(Comparator.comparing(Kit::name))
                .forEach(kit -> source.sendSuccess(
                        () -> Component.literal("• " + kit.name())
                                .withStyle(Style.EMPTY
                                        .withColor(ChatFormatting.YELLOW)
                                        .withClickEvent(new ClickEvent.RunCommand(
                                                CommandNames.action("kit show " + kit.name())))),
                        false));
        return 1;
    }

    private static int show(CommandSourceStack source, String name) throws CommandSyntaxException {
        Kit kit = KitManager.require(name);
        source.sendSuccess(() -> Component.literal("-".repeat(40)).withStyle(ChatFormatting.GREEN), false);
        source.sendSuccess(
                () -> Translations.translatable(
                                "amu.kit.name", Component.literal(kit.name()).withStyle(ChatFormatting.YELLOW))
                        .withStyle(ChatFormatting.AQUA),
                false);
        if (kit.cooldown() > 0L) {
            source.sendSuccess(
                    () -> Component.literal("  ")
                            .append(Translations.translatable(
                                    "amu.kit.cooldown",
                                    Component.literal(TimeFormat.pretty(kit.cooldown()))
                                            .withStyle(ChatFormatting.YELLOW)))
                            .withStyle(ChatFormatting.AQUA),
                    false);
        } else if (kit.cooldown() == 0L) {
            source.sendSuccess(
                    () -> Component.literal("  ")
                            .append(Translations.translatable("amu.kit.cooldown.none"))
                            .withStyle(ChatFormatting.AQUA),
                    false);
        } else {
            source.sendSuccess(
                    () -> Component.literal("  ")
                            .append(Translations.translatable("amu.kit.one_time"))
                            .withStyle(ChatFormatting.AQUA),
                    false);
        }
        if (kit.autoGrant()) {
            source.sendSuccess(
                    () -> Component.literal("  ")
                            .append(Translations.translatable("amu.kit.autogranted"))
                            .withStyle(ChatFormatting.AQUA),
                    false);
        }
        source.sendSuccess(
                () -> Component.literal("  ")
                        .append(Translations.translatable("amu.kit.items"))
                        .withStyle(ChatFormatting.AQUA),
                false);
        for (ItemStack stack : kit.items()) {
            source.sendSuccess(
                    () -> Component.literal("  • ")
                            .withStyle(ChatFormatting.YELLOW)
                            .append(Component.literal(stack.getCount() + " x ").withStyle(ChatFormatting.WHITE))
                            .append(stack.getHoverName()),
                    false);
        }
        return 1;
    }

    private static int give(CommandSourceStack source, String name, Collection<ServerPlayer> players)
            throws CommandSyntaxException {
        ServerPlayer self = source.getPlayer();
        if (!source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)
                && self != null
                && players.size() == 1
                && players.contains(self)
                && !Kit.hasPermissionNode(self, name)) {
            throw KitManager.NO_PERMISSION.create(name);
        }
        for (ServerPlayer player : players) {
            KitManager.give(name, player);
        }
        source.sendSuccess(
                () -> Translations.translatable("amu.kit.gave", name, players.size())
                        .withStyle(ChatFormatting.YELLOW),
                false);
        return 1;
    }

    private static int putInBlock(CommandSourceStack source, String name) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        BlockHitResult hit = BlockUtil.focusedBlock(player, 5.5D).orElseThrow(KitManager.NOT_LOOKING_AT_BLOCK::create);
        Kit kit = KitManager.require(name);
        if (!Services.ITEMS.hasInventory(player.level(), hit.getBlockPos(), hit.getDirection())) {
            throw KitManager.NO_INVENTORY.create();
        }
        if (!Services.ITEMS.supportsAtomicInsertion(player.level(), hit.getBlockPos(), hit.getDirection())) {
            throw KitManager.UNSUPPORTED_INVENTORY.create();
        }
        if (!Services.ITEMS.canInsertAll(kit.items(), player.level(), hit.getBlockPos(), hit.getDirection())
                || !Services.ITEMS.insertAll(kit.items(), player.level(), hit.getBlockPos(), hit.getDirection())) {
            throw KitManager.NOT_ENOUGH_SPACE.create();
        }
        source.sendSuccess(
                () -> Translations.translatable("amu.kit.added_items", name).withStyle(ChatFormatting.YELLOW), false);
        return 1;
    }

    private static int setCooldown(CommandSourceStack source, String name, String cooldown)
            throws CommandSyntaxException {
        Kit kit = KitManager.require(name);
        long seconds = DurationInfo.parseSeconds(cooldown);
        KitManager.put(kit.withCooldown(seconds), true);
        Component newTime = seconds < 0L
                ? Translations.translatable("amu.kit.one_time")
                : Component.literal(TimeFormat.pretty(seconds));
        source.sendSuccess(
                () -> Translations.translatable("amu.kit.cooldown_modified", name, newTime)
                        .withStyle(ChatFormatting.YELLOW),
                false);
        return 1;
    }

    private static int resetAll(CommandSourceStack source, String name) throws CommandSyntaxException {
        KitManager.require(name);
        PlayerDataStore.forEach(data -> data.setKitUseTime(name, 0L));
        source.sendSuccess(
                () -> Translations.translatable("amu.kit.cooldown_reset_all", name)
                        .withStyle(ChatFormatting.YELLOW),
                false);
        return 1;
    }

    private static int resetOne(CommandSourceStack source, String name, UUID playerId) throws CommandSyntaxException {
        KitManager.require(name);
        if (!PlayerDataStore.isLoaded(playerId) && !PlayerDataStore.hasFile(playerId)) {
            throw UNKNOWN_PLAYER_ID.create(playerId);
        }
        return PlayerDataStore.getOrCreate(source.getServer(), playerId)
                .map(data -> {
                    data.setKitUseTime(name, 0L);
                    source.sendSuccess(
                            () -> Translations.translatable("amu.kit.cooldown_reset", name, playerId.toString())
                                    .withStyle(ChatFormatting.YELLOW),
                            false);
                    return 1;
                })
                .orElse(0);
    }

    private static int setAutoGrant(CommandSourceStack source, String name, boolean grant)
            throws CommandSyntaxException {
        Kit kit = KitManager.require(name);
        KitManager.put(kit.withAutoGrant(grant), true);
        source.sendSuccess(
                () -> Translations.translatable("amu.kit.autogrant_modified", name, grant)
                        .withStyle(ChatFormatting.YELLOW),
                false);
        return 1;
    }
}
