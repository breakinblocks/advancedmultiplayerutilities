package com.breakinblocks.amu.commands.backup;

import com.breakinblocks.amu.backup.InventoryBackups;
import com.breakinblocks.amu.backup.InventorySnapshot;
import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.CommandNames;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.TimeFormat;
import com.breakinblocks.amu.util.Translations;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class InvBackupCommands implements AMUCommand {
    private static final int PAGE_SIZE = 10;
    private static final long CONFIRM_WINDOW = 30000L;
    private static final Map<UUID, Pending> PENDING_DELETES = new HashMap<>();

    private record Pending(Path file, long when) {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.inventoryBackup.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(Commands.literal("invbackup")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("save")
                        .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                .executes(ctx -> save(ctx, ""))
                                .then(Commands.argument("label", StringArgumentType.word())
                                        .executes(ctx -> save(ctx, StringArgumentType.getString(ctx, "label"))))))
                .then(Commands.literal("list")
                        .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                .executes(ctx -> list(ctx, 1))
                                .then(Commands.argument("page", IntegerArgumentType.integer(1))
                                        .executes(ctx -> list(ctx, IntegerArgumentType.getInteger(ctx, "page"))))))
                .then(Commands.literal("view")
                        .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                .then(Commands.argument("id", StringArgumentType.string())
                                        .suggests(InvBackupCommands::suggestFiles)
                                        .executes(ctx -> view(ctx, false)))))
                .then(Commands.literal("viewender")
                        .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                .then(Commands.argument("id", StringArgumentType.string())
                                        .suggests(InvBackupCommands::suggestFiles)
                                        .executes(ctx -> view(ctx, true)))))
                .then(Commands.literal("restore")
                        .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                .then(Commands.argument("id", StringArgumentType.string())
                                        .suggests(InvBackupCommands::suggestFiles)
                                        .executes(ctx ->
                                                restore(ctx, StringArgumentType.getString(ctx, "id"), true, false))
                                        .then(Commands.literal("inventory")
                                                .executes(ctx -> restore(
                                                        ctx, StringArgumentType.getString(ctx, "id"), true, false)))
                                        .then(Commands.literal("enderchest")
                                                .executes(ctx -> restore(
                                                        ctx, StringArgumentType.getString(ctx, "id"), false, true)))
                                        .then(Commands.literal("all")
                                                .executes(ctx -> restore(
                                                        ctx, StringArgumentType.getString(ctx, "id"), true, true))))))
                .then(Commands.literal("restoredeath")
                        .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                .executes(InvBackupCommands::restoreDeath)))
                .then(Commands.literal("delete")
                        .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                .then(Commands.argument("id", StringArgumentType.string())
                                        .suggests(InvBackupCommands::suggestFiles)
                                        .executes(ctx -> delete(ctx, false))
                                        .then(Commands.literal("confirm").executes(ctx -> delete(ctx, true))))))
                .then(Commands.literal("prune")
                        .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                .executes(InvBackupCommands::prune))));
    }

    private static GameProfile profile(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return GameProfileArgument.getGameProfiles(ctx, "player").iterator().next();
    }

    private static CompletableFuture<Suggestions> suggestFiles(
            CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        try {
            GameProfile profile = profile(ctx);
            Stream<String> names = InventoryBackups.list(profile.getId()).stream()
                    .map(path -> path.getFileName().toString());
            return SharedSuggestionProvider.suggest(names, builder);
        } catch (CommandSyntaxException e) {
            return builder.buildFuture();
        }
    }

    private static int save(CommandContext<CommandSourceStack> ctx, String label) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        GameProfile profile = profile(ctx);
        ServerPlayer online = source.getServer().getPlayerList().getPlayer(profile.getId());
        if (online == null) {
            source.sendFailure(Translations.translatable("amu.invbackup.player_offline", profile.getName()));
            return 0;
        }
        Optional<Path> file = InventoryBackups.snapshot(online, "manual", label);
        if (file.isEmpty()) {
            source.sendFailure(Translations.translatable("amu.invbackup.save_failed"));
            return 0;
        }
        source.sendSuccess(
                () -> Translations.translatable(
                                "amu.invbackup.saved",
                                profile.getName(),
                                file.get().getFileName().toString())
                        .withStyle(ChatFormatting.GREEN),
                true);
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> ctx, int page) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        GameProfile profile = profile(ctx);
        List<Path> files = InventoryBackups.list(profile.getId());
        if (files.isEmpty()) {
            source.sendSuccess(
                    () -> Translations.translatable("amu.invbackup.none", profile.getName())
                            .withStyle(ChatFormatting.GRAY),
                    false);
            return 0;
        }
        int pages = (files.size() + PAGE_SIZE - 1) / PAGE_SIZE;
        int current = Math.min(page, pages);
        source.sendSuccess(
                () -> Translations.translatable(
                                "amu.invbackup.list_header", profile.getName(), current, pages, files.size())
                        .withStyle(ChatFormatting.GOLD),
                false);
        int start = (current - 1) * PAGE_SIZE;
        for (int i = start; i < Math.min(files.size(), start + PAGE_SIZE); i++) {
            Path file = files.get(i);
            int index = i + 1;
            String name = file.getFileName().toString();
            Optional<InventorySnapshot> snapshot =
                    InventoryBackups.load(file, source.getServer().registryAccess());
            String reason = snapshot.map(
                            s -> s.label() == null || s.label().isBlank() ? s.reason() : s.reason() + " " + s.label())
                    .orElse("?");
            int items = snapshot.map(InventorySnapshot::itemCount).orElse(0);
            int xp = snapshot.map(InventorySnapshot::xpLevel).orElse(0);
            MutableComponent line = Component.literal("#" + index + " ")
                    .withStyle(ChatFormatting.YELLOW)
                    .append(Component.literal(TimeFormat.dateTime(InventoryBackups.timeOf(file)))
                            .withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(" " + reason)
                            .withStyle(InventoryBackups.isDeathFile(file) ? ChatFormatting.RED : ChatFormatting.AQUA))
                    .append(Translations.translatable("amu.invbackup.list_entry", items, xp)
                            .withStyle(ChatFormatting.GRAY));
            line.withStyle(Style.EMPTY
                    .withClickEvent(new ClickEvent(
                            ClickEvent.Action.RUN_COMMAND,
                            CommandNames.action("invbackup view " + profile.getName() + " " + name)))
                    .withHoverEvent(new HoverEvent(
                            HoverEvent.Action.SHOW_TEXT,
                            Translations.translatable("amu.invbackup.click_to_view", name))));
            source.sendSuccess(() -> line, false);
        }
        return files.size();
    }

    private static int view(CommandContext<CommandSourceStack> ctx, boolean ender) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer viewer = source.getPlayerOrException();
        GameProfile profile = profile(ctx);
        InventorySnapshot snapshot = require(source, profile, StringArgumentType.getString(ctx, "id"));
        if (snapshot == null) {
            return 0;
        }
        Component title = Translations.translatable(
                ender ? "amu.invbackup.view_ender_title" : "amu.invbackup.view_title",
                profile.getName(),
                TimeFormat.dateTime(snapshot.time()));
        if (ender) {
            int rows = Math.max(1, Math.min(6, (snapshot.enderChest().size() + 8) / 9));
            SimpleContainer container = new SimpleContainer(rows * 9);
            for (int i = 0; i < snapshot.enderChest().size() && i < container.getContainerSize(); i++) {
                container.setItem(i, snapshot.enderChest().get(i).copy());
            }
            viewer.openMenu(
                    new SimpleMenuProvider((id, inv, p) -> new ReadOnlyChestMenu(id, inv, container, rows), title));
        } else {
            SimpleContainer container = new SimpleContainer(54);
            for (int i = 0;
                    i < InventorySnapshot.MAIN_SIZE && i < snapshot.main().size();
                    i++) {
                container.setItem(i, snapshot.main().get(i).copy());
            }
            for (int i = 0;
                    i < InventorySnapshot.ARMOR_SIZE && i < snapshot.armor().size();
                    i++) {
                container.setItem(
                        InventorySnapshot.MAIN_SIZE + i, snapshot.armor().get(i).copy());
            }
            container.setItem(
                    InventorySnapshot.MAIN_SIZE + InventorySnapshot.ARMOR_SIZE,
                    snapshot.offhand().copy());
            container.setItem(
                    45,
                    marker(
                            Items.ENDER_CHEST,
                            Translations.translatable("amu.invbackup.marker_ender", snapshot.enderItemCount())));
            container.setItem(
                    46,
                    marker(
                            Items.EXPERIENCE_BOTTLE,
                            Translations.translatable("amu.invbackup.marker_xp", snapshot.xpLevel())));
            container.setItem(
                    47,
                    marker(
                            Items.CLOCK,
                            Translations.translatable(
                                    "amu.invbackup.marker_date",
                                    TimeFormat.dateTime(snapshot.time()),
                                    snapshot.reason())));
            viewer.openMenu(
                    new SimpleMenuProvider((id, inv, p) -> new ReadOnlyChestMenu(id, inv, container, 6), title));
        }
        return 1;
    }

    private static ItemStack marker(Item item, Component name) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, name.copy().withStyle(style -> style.withItalic(false)));
        return stack;
    }

    private static int restore(CommandContext<CommandSourceStack> ctx, String id, boolean inventory, boolean enderChest)
            throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        GameProfile profile = profile(ctx);
        InventorySnapshot snapshot = require(source, profile, id);
        if (snapshot == null) {
            return 0;
        }
        return apply(source, profile, snapshot, inventory, enderChest);
    }

    private static int restoreDeath(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        GameProfile profile = profile(ctx);
        Optional<Path> death = InventoryBackups.list(profile.getId()).stream()
                .filter(InventoryBackups::isDeathFile)
                .findFirst();
        if (death.isEmpty()) {
            source.sendFailure(Translations.translatable("amu.invbackup.no_death_snapshot", profile.getName()));
            return 0;
        }
        Optional<InventorySnapshot> snapshot =
                InventoryBackups.load(death.get(), source.getServer().registryAccess());
        if (snapshot.isEmpty()) {
            source.sendFailure(Translations.translatable(
                    "amu.invbackup.load_failed", death.get().getFileName().toString()));
            return 0;
        }
        return apply(source, profile, snapshot.get(), true, false);
    }

    private static int apply(
            CommandSourceStack source,
            GameProfile profile,
            InventorySnapshot snapshot,
            boolean inventory,
            boolean enderChest) {
        ServerPlayer online = source.getServer().getPlayerList().getPlayer(profile.getId());
        if (online != null) {
            InventoryBackups.snapshot(online, "pre_restore", "");
            if (inventory) {
                snapshot.applyInventory(online);
            }
            if (enderChest) {
                snapshot.applyEnderChest(online);
            }
            online.displayClientMessage(
                    Translations.translatable("amu.invbackup.restored_notice").withStyle(ChatFormatting.GOLD), false);
        } else if (!InventoryBackups.restoreOffline(
                source.getServer(), profile.getId(), snapshot, inventory, enderChest)) {
            source.sendFailure(Translations.translatable("amu.invbackup.restore_failed", profile.getName()));
            return 0;
        }
        source.sendSuccess(
                () -> Translations.translatable(
                                "amu.invbackup.restored", profile.getName(), TimeFormat.dateTime(snapshot.time()))
                        .withStyle(ChatFormatting.GREEN),
                true);
        return 1;
    }

    private static int delete(CommandContext<CommandSourceStack> ctx, boolean confirm) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        GameProfile profile = profile(ctx);
        Optional<Path> file = InventoryBackups.resolve(profile.getId(), StringArgumentType.getString(ctx, "id"));
        if (file.isEmpty()) {
            source.sendFailure(
                    Translations.translatable("amu.invbackup.not_found", StringArgumentType.getString(ctx, "id")));
            return 0;
        }
        UUID actor =
                source.getPlayer() == null ? Util.NIL_UUID : source.getPlayer().getUUID();
        String name = file.get().getFileName().toString();
        if (!confirm) {
            PENDING_DELETES.put(actor, new Pending(file.get(), System.currentTimeMillis()));
            source.sendSuccess(
                    () -> Translations.translatable("amu.invbackup.delete_confirm", name, profile.getName())
                            .withStyle(ChatFormatting.YELLOW),
                    false);
            return 1;
        }
        Pending pending = PENDING_DELETES.get(actor);
        if (pending == null
                || !pending.file().equals(file.get())
                || System.currentTimeMillis() - pending.when() > CONFIRM_WINDOW) {
            source.sendFailure(Translations.translatable("amu.invbackup.no_pending_delete"));
            return 0;
        }
        PENDING_DELETES.remove(actor);
        if (!InventoryBackups.delete(file.get())) {
            source.sendFailure(Translations.translatable("amu.invbackup.delete_failed", name));
            return 0;
        }
        source.sendSuccess(
                () -> Translations.translatable("amu.invbackup.deleted", name).withStyle(ChatFormatting.GOLD), true);
        return 1;
    }

    private static int prune(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        GameProfile profile = profile(ctx);
        int before = InventoryBackups.list(profile.getId()).size();
        InventoryBackups.prune(profile.getId());
        int after = InventoryBackups.list(profile.getId()).size();
        source.sendSuccess(
                () -> Translations.translatable("amu.invbackup.pruned", profile.getName(), before - after, after),
                true);
        return before - after;
    }

    private static InventorySnapshot require(CommandSourceStack source, GameProfile profile, String id) {
        Optional<Path> file = InventoryBackups.resolve(profile.getId(), id);
        if (file.isEmpty()) {
            source.sendFailure(Translations.translatable("amu.invbackup.not_found", id));
            return null;
        }
        Optional<InventorySnapshot> snapshot =
                InventoryBackups.load(file.get(), source.getServer().registryAccess());
        if (snapshot.isEmpty()) {
            source.sendFailure(Translations.translatable(
                    "amu.invbackup.load_failed", file.get().getFileName().toString()));
            return null;
        }
        return snapshot.get();
    }
}
