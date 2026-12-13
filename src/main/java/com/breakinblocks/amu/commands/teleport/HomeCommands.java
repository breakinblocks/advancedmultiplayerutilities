package com.breakinblocks.amu.commands.teleport;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.SavedTeleportManager;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.util.Coord;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import com.mojang.authlib.GameProfile;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

public final class HomeCommands implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().teleportation.home.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Arrays.asList(
                new AMUCommandBase("home", 0) {
                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        home(requirePlayer(sender), args.length == 0 ? "home" : joinFrom(args, 0));
                    }

                    @Override
                    protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                        return matching(args, homeNames(sender));
                    }
                },
                new AMUCommandBase("sethome", 0) {
                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        setHome(requirePlayer(sender), args.length == 0 ? "home" : joinFrom(args, 0));
                    }
                },
                new AMUCommandBase("delhome", 0) {
                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        delHome(requirePlayer(sender), args.length == 0 ? "home" : joinFrom(args, 0));
                    }

                    @Override
                    protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                        return matching(args, homeNames(sender));
                    }
                },
                new AMUCommandBase("listhomes", 0) {
                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        if (args.length == 0) {
                            listHomes(server, sender, requirePlayer(sender).getGameProfile());
                            return;
                        }
                        if (!server.isSinglePlayer() && !isAdmin(sender)) {
                            throw new CommandException("commands.generic.permission");
                        }
                        listHomes(server, sender, profile(server, args[0]));
                    }

                    @Override
                    protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                        return args.length == 1 && isAdmin(sender)
                                ? players(server, args)
                                : Collections.<String>emptyList();
                    }
                });
    }

    private static Set<String> homeNames(ICommandSender sender) {
        EntityPlayerMP player = AMUCommandBase.player(sender);
        if (player == null) {
            return Collections.emptySet();
        }
        return PlayerDataStore.getOrCreate(player)
                .map(data -> data.homes().names())
                .orElse(Collections.<String>emptySet());
    }

    private static void home(EntityPlayerMP player, String name) {
        PlayerDataStore.getOrCreate(player)
                .ifPresent(data -> data.homes()
                        .teleportTo(name, player, data.homeTeleporter)
                        .report(player));
    }

    private static void setHome(EntityPlayerMP player, String name) {
        PlayerDataStore.getOrCreate(player).ifPresent(data -> {
            int minY = AMUConfig.get().teleportation.home.homeMinY;
            if (Coord.of(player).y() < minY) {
                player.addChatMessage(
                        Text.color(Translations.translatable("amu.home.y_too_low", minY), EnumChatFormatting.RED));
                return;
            }
            try {
                data.homes().add(name, TeleportPos.of(player), player);
            } catch (SavedTeleportManager.TooManyDestinationsException e) {
                player.addChatMessage(
                        Text.color(Translations.translatable("amu.home.too_many"), EnumChatFormatting.RED));
                return;
            }
            player.addChatMessage(Translations.translatable("amu.home.set", name.toLowerCase(Locale.ROOT)));
        });
    }

    private static void delHome(EntityPlayerMP player, String name) {
        PlayerDataStore.getOrCreate(player).ifPresent(data -> {
            if (data.homes().delete(name)) {
                player.addChatMessage(Translations.translatable("amu.home.deleted", name.toLowerCase(Locale.ROOT)));
            } else {
                player.addChatMessage(
                        Text.color(Translations.translatable("amu.home.not_found"), EnumChatFormatting.RED));
            }
        });
    }

    private static void listHomes(MinecraftServer server, ICommandSender sender, GameProfile profile) {
        PlayerData data = PlayerDataStore.getOrCreate(server, profile.getId()).orElse(null);
        if (data == null) {
            AMUCommandBase.fail(sender, Translations.translatable("amu.player.unknown", profile.getName()));
            return;
        }
        if (data.homes().names().isEmpty()) {
            sender.addChatMessage(Translations.translatable("amu.none"));
            return;
        }
        sender.addChatMessage(Text.color(
                Translations.translatable("amu.home.list_header", profile.getName()), EnumChatFormatting.GOLD));
        sender.addChatMessage(Text.colored("---", EnumChatFormatting.GOLD));
        TeleportPos origin =
                new TeleportPos(sender.getEntityWorld().provider.dimensionId, Coord.of(sender.getPlayerCoordinates()));
        for (SavedTeleportManager.Entry entry : data.homes().entries()) {
            sender.addChatMessage(destinationLine(sender, entry, origin));
        }
    }

    static IChatComponent destinationLine(ICommandSender sender, SavedTeleportManager.Entry entry, TeleportPos origin) {
        IChatComponent line = Translations.translatable(
                "amu.destination.line",
                Text.colored(entry.name(), EnumChatFormatting.AQUA),
                entry.destination().distanceString(origin));
        if (AMUCommandBase.isAdmin(sender)) {
            Text.runCommand(
                    line,
                    "/tpx " + entry.destination().dimension() + " "
                            + entry.destination().posAsString());
            Text.hover(line, Translations.translatable("amu.click_to_teleport"));
        }
        return line;
    }
}
