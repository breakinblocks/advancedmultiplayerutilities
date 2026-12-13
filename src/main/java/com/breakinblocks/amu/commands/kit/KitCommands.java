package com.breakinblocks.amu.commands.kit;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.commands.CommandNames;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.Kit;
import com.breakinblocks.amu.data.KitException;
import com.breakinblocks.amu.data.KitManager;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.util.BlockUtil;
import com.breakinblocks.amu.util.ContainerTransfer;
import com.breakinblocks.amu.util.DurationInfo;
import com.breakinblocks.amu.util.Players;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.TimeFormat;
import com.breakinblocks.amu.util.Translations;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MovingObjectPosition;

public final class KitCommands implements AMUCommand {
    private static final List<String> SUBCOMMANDS = Arrays.asList(
            "create_from_player_inv",
            "create_from_player_hotbar",
            "create_from_block_inv",
            "delete",
            "list",
            "show",
            "give",
            "put_in_block_inv",
            "cooldown",
            "reset_cooldown",
            "set_autogrant");
    private static final List<String> COOLDOWNS = Arrays.asList("5m", "10m", "1h", "1d", "1w", "*");

    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.kit.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Arrays.asList(
                new AMUCommandBase("kit", 2) {
                    @Override
                    public String getUsage(ICommandSender sender) {
                        return "/kit <" + String.join("|", SUBCOMMANDS) + "> ...";
                    }

                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        if (args.length == 0) {
                            throw new CommandException(getUsage(sender));
                        }
                        try {
                            dispatch(
                                    server,
                                    sender,
                                    args[0].toLowerCase(Locale.ROOT),
                                    Arrays.copyOfRange(args, 1, args.length));
                        } catch (KitException e) {
                            throw new CommandException(e.component().getUnformattedText());
                        } catch (DurationInfo.InvalidDurationException e) {
                            throw new CommandException(Translations.text("amu.duration.invalid"));
                        }
                    }

                    @Override
                    protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                        if (args.length == 1) {
                            return matching(args, SUBCOMMANDS);
                        }
                        String sub = args[0].toLowerCase(Locale.ROOT);
                        switch (sub) {
                            case "delete":
                            case "show":
                            case "put_in_block_inv":
                            case "cooldown":
                            case "reset_cooldown":
                            case "set_autogrant":
                                if (args.length == 2) {
                                    return matching(args, kitNames(null));
                                }
                                if (args.length == 3 && sub.equals("cooldown")) {
                                    return matching(args, COOLDOWNS);
                                }
                                if (args.length == 3 && sub.equals("reset_cooldown")) {
                                    return players(server, args);
                                }
                                if (args.length == 3 && sub.equals("set_autogrant")) {
                                    return matching(args, "true", "false");
                                }
                                return Collections.emptyList();
                            case "give":
                                if (args.length == 2) {
                                    return players(server, args);
                                }
                                return args.length == 3
                                        ? matching(args, kitNames(null))
                                        : Collections.<String>emptyList();
                            case "create_from_player_inv":
                            case "create_from_player_hotbar":
                            case "create_from_block_inv":
                                return args.length == 3 ? matching(args, COOLDOWNS) : Collections.<String>emptyList();
                            default:
                                return Collections.emptyList();
                        }
                    }
                },
                new AMUCommandBase("give_me_kit", 0) {
                    @Override
                    public String getUsage(ICommandSender sender) {
                        return "/give_me_kit <name>";
                    }

                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        if (args.length == 0) {
                            throw new CommandException(getUsage(sender));
                        }
                        EntityPlayerMP self = requirePlayer(sender);
                        try {
                            give(sender, args[0], Collections.singletonList(self), true);
                        } catch (KitException e) {
                            throw new CommandException(e.component().getUnformattedText());
                        }
                    }

                    @Override
                    protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                        return args.length == 1
                                ? matching(args, kitNames(player(sender)))
                                : Collections.<String>emptyList();
                    }
                });
    }

    private static List<String> kitNames(@Nullable EntityPlayerMP player) {
        return KitManager.all().stream()
                .filter(kit -> kit.playerCanClaim(player))
                .map(Kit::name)
                .sorted()
                .collect(Collectors.toList());
    }

    private static void dispatch(MinecraftServer server, ICommandSender sender, String sub, String[] args)
            throws CommandException, KitException, DurationInfo.InvalidDurationException {
        switch (sub) {
            case "create_from_player_inv":
                createFromPlayer(sender, name(args), AMUCommandBase.joinFrom(args, 1), false);
                return;
            case "create_from_player_hotbar":
                createFromPlayer(sender, name(args), AMUCommandBase.joinFrom(args, 1), true);
                return;
            case "create_from_block_inv":
                createFromBlock(sender, name(args), AMUCommandBase.joinFrom(args, 1));
                return;
            case "delete":
                KitManager.delete(name(args));
                AMUCommandBase.reply(
                        sender, Translations.translatable("amu.kit.deleted", args[0]), EnumChatFormatting.YELLOW);
                return;
            case "list":
                list(sender);
                return;
            case "show":
                show(sender, name(args));
                return;
            case "give":
                if (args.length < 2) {
                    throw new CommandException("/kit give <players> <name>");
                }
                give(sender, args[1], targets(server, sender, args[0]), false);
                return;
            case "put_in_block_inv":
                putInBlock(sender, name(args));
                return;
            case "cooldown":
                if (args.length < 2) {
                    throw new CommandException("/kit cooldown <name> <duration>");
                }
                setCooldown(sender, args[0], AMUCommandBase.joinFrom(args, 1));
                return;
            case "reset_cooldown":
                if (args.length < 2) {
                    resetAll(sender, name(args));
                } else {
                    resetOne(server, sender, args[0], args[1]);
                }
                return;
            case "set_autogrant":
                if (args.length < 2) {
                    throw new CommandException("/kit set_autogrant <name> <true|false>");
                }
                setAutoGrant(sender, args[0], CommandBase.parseBoolean(sender, args[1]));
                return;
            default:
                throw new CommandException("/kit <" + String.join("|", SUBCOMMANDS) + "> ...");
        }
    }

    private static String name(String[] args) throws CommandException {
        if (args.length == 0) {
            throw new CommandException("/kit <subcommand> <name> ...");
        }
        return args[0];
    }

    private static List<EntityPlayerMP> targets(MinecraftServer server, ICommandSender sender, String selector)
            throws CommandException {
        if (selector.equals("@a") || selector.equals("*")) {
            return new ArrayList<>(Players.all(server));
        }
        return Collections.singletonList(CommandBase.getPlayer(sender, selector));
    }

    private static void createFromPlayer(ICommandSender sender, String name, String cooldown, boolean hotbarOnly)
            throws CommandException, KitException, DurationInfo.InvalidDurationException {
        long seconds = DurationInfo.parseSeconds(cooldown);
        KitManager.createFromPlayer(name, AMUCommandBase.requirePlayer(sender), seconds, hotbarOnly);
        AMUCommandBase.reply(sender, Translations.translatable("amu.kit.created", name), EnumChatFormatting.YELLOW);
    }

    private static void createFromBlock(ICommandSender sender, String name, String cooldown)
            throws CommandException, KitException, DurationInfo.InvalidDurationException {
        long seconds = DurationInfo.parseSeconds(cooldown);
        EntityPlayerMP player = AMUCommandBase.requirePlayer(sender);
        MovingObjectPosition hit = BlockUtil.focusedBlock(player, 5.5D);
        if (hit == null) {
            throw new CommandException(Translations.text("amu.kit.not_looking_at_block"));
        }
        KitManager.createFromBlock(name, player.worldObj, hit.blockX, hit.blockY, hit.blockZ, hit.sideHit, seconds);
        AMUCommandBase.reply(sender, Translations.translatable("amu.kit.created", name), EnumChatFormatting.YELLOW);
    }

    private static void list(ICommandSender sender) {
        Collection<Kit> kits = KitManager.all();
        AMUCommandBase.reply(sender, Translations.translatable("amu.kit.count", kits.size()), EnumChatFormatting.AQUA);
        kits.stream()
                .sorted(Comparator.comparing(Kit::name))
                .forEach(kit -> AMUCommandBase.reply(
                        sender,
                        Text.runCommand(
                                Text.colored("• " + kit.name(), EnumChatFormatting.YELLOW),
                                CommandNames.action("kit show " + kit.name()))));
    }

    private static void show(ICommandSender sender, String name) throws KitException {
        Kit kit = KitManager.require(name);
        StringBuilder rule = new StringBuilder();
        for (int i = 0; i < 40; i++) {
            rule.append('-');
        }
        AMUCommandBase.reply(sender, Text.colored(rule.toString(), EnumChatFormatting.GREEN));
        AMUCommandBase.reply(
                sender,
                Translations.translatable("amu.kit.name", Text.colored(kit.name(), EnumChatFormatting.YELLOW)),
                EnumChatFormatting.AQUA);
        if (kit.cooldown() > 0L) {
            AMUCommandBase.reply(
                    sender,
                    Text.join(
                            Text.literal("  "),
                            Translations.translatable(
                                    "amu.kit.cooldown",
                                    Text.colored(TimeFormat.pretty(kit.cooldown()), EnumChatFormatting.YELLOW))),
                    EnumChatFormatting.AQUA);
        } else if (kit.cooldown() == 0L) {
            AMUCommandBase.reply(
                    sender,
                    Text.join(Text.literal("  "), Translations.translatable("amu.kit.cooldown.none")),
                    EnumChatFormatting.AQUA);
        } else {
            AMUCommandBase.reply(
                    sender,
                    Text.join(Text.literal("  "), Translations.translatable("amu.kit.one_time")),
                    EnumChatFormatting.AQUA);
        }
        if (kit.autoGrant()) {
            AMUCommandBase.reply(
                    sender,
                    Text.join(Text.literal("  "), Translations.translatable("amu.kit.autogranted")),
                    EnumChatFormatting.AQUA);
        }
        AMUCommandBase.reply(
                sender,
                Text.join(Text.literal("  "), Translations.translatable("amu.kit.items")),
                EnumChatFormatting.AQUA);
        for (ItemStack stack : kit.items()) {
            AMUCommandBase.reply(
                    sender,
                    Text.join(
                            Text.colored("  • ", EnumChatFormatting.YELLOW),
                            Text.colored(stack.stackSize + " x ", EnumChatFormatting.WHITE),
                            stack.func_151000_E()));
        }
    }

    private static void give(ICommandSender sender, String name, Collection<EntityPlayerMP> players, boolean self)
            throws CommandException, KitException {
        EntityPlayerMP player = AMUCommandBase.player(sender);
        if (self && player != null && !AMUCommandBase.isAdmin(sender) && !Kit.hasPermissionNode(player, name)) {
            throw new CommandException(Translations.text("amu.kit.no_permission", name));
        }
        for (EntityPlayerMP target : players) {
            KitManager.give(name, target);
        }
        AMUCommandBase.reply(
                sender, Translations.translatable("amu.kit.gave", name, players.size()), EnumChatFormatting.YELLOW);
    }

    private static void putInBlock(ICommandSender sender, String name) throws CommandException, KitException {
        EntityPlayerMP player = AMUCommandBase.requirePlayer(sender);
        MovingObjectPosition hit = BlockUtil.focusedBlock(player, 5.5D);
        if (hit == null) {
            throw new CommandException(Translations.text("amu.kit.not_looking_at_block"));
        }
        Kit kit = KitManager.require(name);
        if (!ContainerTransfer.hasInventory(player.worldObj, hit.blockX, hit.blockY, hit.blockZ, hit.sideHit)) {
            throw new CommandException(Translations.text("amu.kit.no_inventory"));
        }
        if (!ContainerTransfer.supportsAtomicInsertion(
                player.worldObj, hit.blockX, hit.blockY, hit.blockZ, hit.sideHit)) {
            throw new CommandException(Translations.text("amu.kit.unsupported_inventory"));
        }
        if (!ContainerTransfer.canInsertAll(
                        kit.items(), player.worldObj, hit.blockX, hit.blockY, hit.blockZ, hit.sideHit)
                || !ContainerTransfer.insertAll(
                        kit.items(), player.worldObj, hit.blockX, hit.blockY, hit.blockZ, hit.sideHit)) {
            throw new CommandException(Translations.text("amu.kit.not_enough_space"));
        }
        AMUCommandBase.reply(sender, Translations.translatable("amu.kit.added_items", name), EnumChatFormatting.YELLOW);
    }

    private static void setCooldown(ICommandSender sender, String name, String cooldown)
            throws KitException, DurationInfo.InvalidDurationException {
        Kit kit = KitManager.require(name);
        long seconds = DurationInfo.parseSeconds(cooldown);
        KitManager.put(kit.withCooldown(seconds), true);
        IChatComponent newTime =
                seconds < 0L ? Translations.translatable("amu.kit.one_time") : Text.literal(TimeFormat.pretty(seconds));
        AMUCommandBase.reply(
                sender,
                Translations.translatable("amu.kit.cooldown_modified", name, newTime),
                EnumChatFormatting.YELLOW);
    }

    private static void resetAll(ICommandSender sender, String name) throws KitException {
        KitManager.require(name);
        PlayerDataStore.forEach(data -> data.setKitUseTime(name, 0L));
        AMUCommandBase.reply(
                sender, Translations.translatable("amu.kit.cooldown_reset_all", name), EnumChatFormatting.YELLOW);
    }

    private static void resetOne(MinecraftServer server, ICommandSender sender, String name, String who)
            throws CommandException, KitException {
        KitManager.require(name);
        UUID playerId;
        EntityPlayerMP online = Players.byName(server, who);
        if (online != null) {
            playerId = online.getUniqueID();
        } else {
            try {
                playerId = UUID.fromString(who);
            } catch (IllegalArgumentException e) {
                playerId = AMUCommandBase.profile(server, who).getId();
            }
        }
        if (!PlayerDataStore.isLoaded(playerId) && !PlayerDataStore.hasFile(playerId)) {
            throw new CommandException(Translations.text("amu.kit.unknown_player_id", playerId.toString()));
        }
        UUID id = playerId;
        PlayerDataStore.getOrCreate(server, id).ifPresent(data -> {
            data.setKitUseTime(name, 0L);
            AMUCommandBase.reply(
                    sender,
                    Translations.translatable("amu.kit.cooldown_reset", name, id.toString()),
                    EnumChatFormatting.YELLOW);
        });
    }

    private static void setAutoGrant(ICommandSender sender, String name, boolean grant) throws KitException {
        Kit kit = KitManager.require(name);
        KitManager.put(kit.withAutoGrant(grant), true);
        AMUCommandBase.reply(
                sender,
                Translations.translatable("amu.kit.autogrant_modified", name, grant),
                EnumChatFormatting.YELLOW);
    }
}
