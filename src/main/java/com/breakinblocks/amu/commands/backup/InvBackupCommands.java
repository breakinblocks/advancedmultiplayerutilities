package com.breakinblocks.amu.commands.backup;

import com.breakinblocks.amu.backup.InventoryBackups;
import com.breakinblocks.amu.backup.InventorySnapshot;
import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.commands.CommandNames;
import com.breakinblocks.amu.commands.cheat.InventoryCommands;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.TimeFormat;
import com.breakinblocks.amu.util.Translations;
import com.mojang.authlib.GameProfile;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;

public final class InvBackupCommands implements AMUCommand {
    private static final int PAGE_SIZE = 10;
    private static final long CONFIRM_WINDOW = 30000L;
    private static final UUID CONSOLE = new UUID(0L, 0L);
    private static final List<String> SUBCOMMANDS =
            Arrays.asList("save", "list", "view", "viewender", "restore", "restoredeath", "delete", "prune");
    private static final Map<UUID, Pending> PENDING_DELETES = new HashMap<>();

    private static final class Pending {
        final Path file;
        final long when;

        Pending(Path file, long when) {
            this.file = file;
            this.when = when;
        }
    }

    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.inventoryBackup.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Collections.singletonList(new AMUCommandBase("invbackup", 2) {
            @Override
            public String getUsage(ICommandSender sender) {
                return "/invbackup <" + String.join("|", SUBCOMMANDS) + "> <player> ...";
            }

            @Override
            protected void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                if (args.length < 2) {
                    throw new CommandException(getUsage(sender));
                }
                String sub = args[0].toLowerCase(Locale.ROOT);
                GameProfile profile = profile(server, args[1]);
                String[] rest = Arrays.copyOfRange(args, 2, args.length);
                switch (sub) {
                    case "save":
                        save(server, sender, profile, rest.length > 0 ? rest[0] : "");
                        break;
                    case "list":
                        list(sender, profile, rest.length > 0 ? parseInt(rest[0], 1) : 1);
                        break;
                    case "view":
                        view(sender, profile, id(rest), false);
                        break;
                    case "viewender":
                        view(sender, profile, id(rest), true);
                        break;
                    case "restore": {
                        String mode = rest.length > 1 ? rest[1].toLowerCase(Locale.ROOT) : "inventory";
                        boolean inventory = mode.equals("inventory") || mode.equals("all");
                        boolean ender = mode.equals("enderchest") || mode.equals("all");
                        if (!inventory && !ender) {
                            throw new CommandException("/invbackup restore <player> <id> [inventory|enderchest|all]");
                        }
                        apply(server, sender, profile, require(profile, id(rest)), inventory, ender);
                        break;
                    }
                    case "restoredeath":
                        restoreDeath(server, sender, profile);
                        break;
                    case "delete":
                        delete(sender, profile, id(rest), rest.length > 1 && rest[1].equalsIgnoreCase("confirm"));
                        break;
                    case "prune":
                        prune(sender, profile);
                        break;
                    default:
                        throw new CommandException(getUsage(sender));
                }
            }

            @Override
            protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                if (args.length == 1) {
                    return matching(args, SUBCOMMANDS);
                }
                if (args.length == 2) {
                    return players(server, args);
                }
                String sub = args[0].toLowerCase(Locale.ROOT);
                if (args.length == 3
                        && (sub.equals("view")
                                || sub.equals("viewender")
                                || sub.equals("restore")
                                || sub.equals("delete"))) {
                    EntityPlayerMP online = server.getPlayerList().getPlayerByUsername(args[1]);
                    GameProfile profile = online != null
                            ? online.getGameProfile()
                            : server.getPlayerProfileCache().getGameProfileForUsername(args[1]);
                    if (profile == null) {
                        return Collections.emptyList();
                    }
                    return matching(
                            args,
                            InventoryBackups.list(profile.getId()).stream()
                                    .map(path -> path.getFileName().toString())
                                    .collect(Collectors.toList()));
                }
                if (args.length == 4 && sub.equals("restore")) {
                    return matching(args, "inventory", "enderchest", "all");
                }
                if (args.length == 4 && sub.equals("delete")) {
                    return matching(args, "confirm");
                }
                return Collections.emptyList();
            }
        });
    }

    private static String id(String[] rest) throws CommandException {
        if (rest.length == 0) {
            throw new CommandException("/invbackup <view|viewender|restore|delete> <player> <id>");
        }
        return rest[0];
    }

    private static void save(MinecraftServer server, ICommandSender sender, GameProfile profile, String label)
            throws CommandException {
        EntityPlayerMP online = server.getPlayerList().getPlayerByUUID(profile.getId());
        if (online == null) {
            throw new CommandException(Translations.text("amu.invbackup.player_offline", profile.getName()));
        }
        Optional<Path> file = InventoryBackups.snapshot(online, "manual", label);
        if (!file.isPresent()) {
            throw new CommandException(Translations.text("amu.invbackup.save_failed"));
        }
        AMUCommandBase.announce(
                server,
                sender,
                Text.color(
                        Translations.translatable(
                                "amu.invbackup.saved",
                                profile.getName(),
                                file.get().getFileName().toString()),
                        TextFormatting.GREEN));
    }

    private static void list(ICommandSender sender, GameProfile profile, int page) {
        List<Path> files = InventoryBackups.list(profile.getId());
        if (files.isEmpty()) {
            AMUCommandBase.reply(
                    sender, Translations.translatable("amu.invbackup.none", profile.getName()), TextFormatting.GRAY);
            return;
        }
        int pages = (files.size() + PAGE_SIZE - 1) / PAGE_SIZE;
        int current = Math.min(page, pages);
        AMUCommandBase.reply(
                sender,
                Translations.translatable("amu.invbackup.list_header", profile.getName(), current, pages, files.size()),
                TextFormatting.GOLD);
        int start = (current - 1) * PAGE_SIZE;
        for (int i = start; i < Math.min(files.size(), start + PAGE_SIZE); i++) {
            Path file = files.get(i);
            int index = i + 1;
            String name = file.getFileName().toString();
            Optional<InventorySnapshot> snapshot = InventoryBackups.load(file);
            String reason = snapshot.map(s ->
                            s.label() == null || s.label().trim().isEmpty() ? s.reason() : s.reason() + " " + s.label())
                    .orElse("?");
            int items = snapshot.map(InventorySnapshot::itemCount).orElse(0);
            int xp = snapshot.map(InventorySnapshot::xpLevel).orElse(0);
            ITextComponent line = Text.join(
                    Text.colored("#" + index + " ", TextFormatting.YELLOW),
                    Text.colored(TimeFormat.dateTime(InventoryBackups.timeOf(file)), TextFormatting.WHITE),
                    Text.colored(
                            " " + reason,
                            InventoryBackups.isDeathFile(file) ? TextFormatting.RED : TextFormatting.AQUA),
                    Text.color(Translations.translatable("amu.invbackup.list_entry", items, xp), TextFormatting.GRAY));
            Text.runCommand(line, CommandNames.action("invbackup view " + profile.getName() + " " + name));
            Text.hover(line, Translations.translatable("amu.invbackup.click_to_view", name));
            AMUCommandBase.reply(sender, line);
        }
    }

    private static void view(ICommandSender sender, GameProfile profile, String id, boolean ender)
            throws CommandException {
        EntityPlayerMP viewer = AMUCommandBase.requirePlayer(sender);
        InventorySnapshot snapshot = require(profile, id);
        ITextComponent title = Translations.translatable(
                ender ? "amu.invbackup.view_ender_title" : "amu.invbackup.view_title",
                profile.getName(),
                TimeFormat.dateTime(snapshot.time()));
        if (ender) {
            int rows = Math.max(1, Math.min(6, (snapshot.enderChest().size() + 8) / 9));
            InventoryBasic container = new InventoryBasic("amu.invbackup.view", true, rows * 9);
            for (int i = 0; i < snapshot.enderChest().size() && i < container.getSizeInventory(); i++) {
                container.setInventorySlotContents(
                        i, snapshot.enderChest().get(i).copy());
            }
            InventoryCommands.openChest(viewer, container, title, true);
        } else {
            InventoryBasic container = new InventoryBasic("amu.invbackup.view", true, 54);
            for (int i = 0;
                    i < InventorySnapshot.MAIN_SIZE && i < snapshot.main().size();
                    i++) {
                container.setInventorySlotContents(i, snapshot.main().get(i).copy());
            }
            for (int i = 0;
                    i < InventorySnapshot.ARMOR_SIZE && i < snapshot.armor().size();
                    i++) {
                container.setInventorySlotContents(
                        InventorySnapshot.MAIN_SIZE + i, snapshot.armor().get(i).copy());
            }
            container.setInventorySlotContents(
                    InventorySnapshot.MAIN_SIZE + InventorySnapshot.ARMOR_SIZE,
                    snapshot.offhand().copy());
            container.setInventorySlotContents(
                    45,
                    marker(
                            Item.getItemFromBlock(Blocks.ENDER_CHEST),
                            Translations.translatable("amu.invbackup.marker_ender", snapshot.enderItemCount())));
            container.setInventorySlotContents(
                    46,
                    marker(
                            Items.EXPERIENCE_BOTTLE,
                            Translations.translatable("amu.invbackup.marker_xp", snapshot.xpLevel())));
            container.setInventorySlotContents(
                    47,
                    marker(
                            Items.CLOCK,
                            Translations.translatable(
                                    "amu.invbackup.marker_date",
                                    TimeFormat.dateTime(snapshot.time()),
                                    snapshot.reason())));
            InventoryCommands.openChest(viewer, container, title, true);
        }
    }

    private static ItemStack marker(Item item, ITextComponent name) {
        ItemStack stack = new ItemStack(item);
        stack.setStackDisplayName(TextFormatting.RESET + name.getUnformattedText());
        return stack;
    }

    private static void restoreDeath(MinecraftServer server, ICommandSender sender, GameProfile profile)
            throws CommandException {
        Optional<Path> death = InventoryBackups.list(profile.getId()).stream()
                .filter(InventoryBackups::isDeathFile)
                .findFirst();
        if (!death.isPresent()) {
            throw new CommandException(Translations.text("amu.invbackup.no_death_snapshot", profile.getName()));
        }
        Optional<InventorySnapshot> snapshot = InventoryBackups.load(death.get());
        if (!snapshot.isPresent()) {
            throw new CommandException(Translations.text(
                    "amu.invbackup.load_failed", death.get().getFileName().toString()));
        }
        apply(server, sender, profile, snapshot.get(), true, false);
    }

    private static void apply(
            MinecraftServer server,
            ICommandSender sender,
            GameProfile profile,
            InventorySnapshot snapshot,
            boolean inventory,
            boolean enderChest)
            throws CommandException {
        EntityPlayerMP online = server.getPlayerList().getPlayerByUUID(profile.getId());
        if (online != null) {
            InventoryBackups.snapshot(online, "pre_restore", "");
            if (inventory) {
                snapshot.applyInventory(online);
            }
            if (enderChest) {
                snapshot.applyEnderChest(online);
            }
            AMUCommandBase.reply(
                    online, Translations.translatable("amu.invbackup.restored_notice"), TextFormatting.GOLD);
        } else if (!InventoryBackups.restoreOffline(server, profile.getId(), snapshot, inventory, enderChest)) {
            throw new CommandException(Translations.text("amu.invbackup.restore_failed", profile.getName()));
        }
        AMUCommandBase.announce(
                server,
                sender,
                Text.color(
                        Translations.translatable(
                                "amu.invbackup.restored", profile.getName(), TimeFormat.dateTime(snapshot.time())),
                        TextFormatting.GREEN));
    }

    private static void delete(ICommandSender sender, GameProfile profile, String id, boolean confirm)
            throws CommandException {
        Optional<Path> file = InventoryBackups.resolve(profile.getId(), id);
        if (!file.isPresent()) {
            throw new CommandException(Translations.text("amu.invbackup.not_found", id));
        }
        EntityPlayerMP actorPlayer = AMUCommandBase.player(sender);
        UUID actor = actorPlayer == null ? CONSOLE : actorPlayer.getUniqueID();
        String name = file.get().getFileName().toString();
        if (!confirm) {
            PENDING_DELETES.put(actor, new Pending(file.get(), System.currentTimeMillis()));
            AMUCommandBase.reply(
                    sender,
                    Translations.translatable("amu.invbackup.delete_confirm", name, profile.getName()),
                    TextFormatting.YELLOW);
            return;
        }
        Pending pending = PENDING_DELETES.get(actor);
        if (pending == null
                || !pending.file.equals(file.get())
                || System.currentTimeMillis() - pending.when > CONFIRM_WINDOW) {
            throw new CommandException(Translations.text("amu.invbackup.no_pending_delete"));
        }
        PENDING_DELETES.remove(actor);
        if (!InventoryBackups.delete(file.get())) {
            throw new CommandException(Translations.text("amu.invbackup.delete_failed", name));
        }
        AMUCommandBase.reply(sender, Translations.translatable("amu.invbackup.deleted", name), TextFormatting.GOLD);
    }

    private static void prune(ICommandSender sender, GameProfile profile) {
        int before = InventoryBackups.list(profile.getId()).size();
        InventoryBackups.prune(profile.getId());
        int after = InventoryBackups.list(profile.getId()).size();
        AMUCommandBase.reply(
                sender, Translations.translatable("amu.invbackup.pruned", profile.getName(), before - after, after));
    }

    private static InventorySnapshot require(GameProfile profile, String id) throws CommandException {
        Optional<Path> file = InventoryBackups.resolve(profile.getId(), id);
        if (!file.isPresent()) {
            throw new CommandException(Translations.text("amu.invbackup.not_found", id));
        }
        Optional<InventorySnapshot> snapshot = InventoryBackups.load(file.get());
        if (!snapshot.isPresent()) {
            throw new CommandException(Translations.text(
                    "amu.invbackup.load_failed", file.get().getFileName().toString()));
        }
        return snapshot.get();
    }
}
