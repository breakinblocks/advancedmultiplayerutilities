package com.breakinblocks.amu.commands.teleport;

import com.breakinblocks.amu.api.TeleportResult;
import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.SavedTeleportManager;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.data.WorldData;
import com.breakinblocks.amu.integration.Permissions;
import com.breakinblocks.amu.util.Coord;
import com.breakinblocks.amu.util.Translations;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

public final class WarpCommands implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().teleportation.warp.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Arrays.asList(
                new AMUCommandBase("warp", 0) {
                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        if (args.length == 0) {
                            throw new CommandException(getUsage(sender) + " <name>");
                        }
                        warp(requirePlayer(sender), joinFrom(args, 0));
                    }

                    @Override
                    protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                        return matching(args, visibleWarps(player(sender)));
                    }
                },
                new AMUCommandBase("setwarp", 2) {
                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        if (args.length == 0) {
                            throw new CommandException(getUsage(sender) + " <name>");
                        }
                        EntityPlayerMP player = requirePlayer(sender);
                        String name = joinFrom(args, 0);
                        WorldData.warps().add(name, TeleportPos.of(player), player);
                        player.addChatMessage(Translations.translatable("amu.warp.set", name.toLowerCase(Locale.ROOT)));
                    }
                },
                new AMUCommandBase("delwarp", 2) {
                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        if (args.length == 0) {
                            throw new CommandException(getUsage(sender) + " <name>");
                        }
                        String name = joinFrom(args, 0);
                        if (WorldData.warps().delete(name)) {
                            sender.addChatMessage(
                                    Translations.translatable("amu.warp.deleted", name.toLowerCase(Locale.ROOT)));
                        } else {
                            sender.addChatMessage(Translations.translatable("amu.warp.not_found"));
                        }
                    }

                    @Override
                    protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                        return matching(args, WorldData.warps().names());
                    }
                },
                new AMUCommandBase("listwarps", 0) {
                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args) {
                        List<String> names = visibleWarps(player(sender));
                        if (names.isEmpty()) {
                            sender.addChatMessage(Translations.translatable("amu.none"));
                            return;
                        }
                        TeleportPos origin = new TeleportPos(
                                sender.getEntityWorld().provider.dimensionId, Coord.of(sender.getPlayerCoordinates()));
                        for (SavedTeleportManager.Entry entry :
                                WorldData.warps().entries()) {
                            if (names.contains(entry.name())) {
                                sender.addChatMessage(HomeCommands.destinationLine(sender, entry, origin));
                            }
                        }
                    }
                });
    }

    static boolean canUse(@Nullable EntityPlayerMP player, String name) {
        return player == null
                || player.canCommandSenderUseCommand(2, "")
                || Permissions.getBool(player, true, "amu.warp." + name.toLowerCase(Locale.ROOT));
    }

    private static List<String> visibleWarps(@Nullable EntityPlayerMP player) {
        List<String> result = new ArrayList<>();
        for (String name : WorldData.warps().names()) {
            if (canUse(player, name)) {
                result.add(name);
            }
        }
        return result;
    }

    private static void warp(EntityPlayerMP player, String name) {
        if (!canUse(player, name)) {
            TeleportResult.UNKNOWN_DESTINATION.report(player);
            return;
        }
        PlayerDataStore.getOrCreate(player)
                .ifPresent(data -> WorldData.warps()
                        .teleportTo(name, player, data.warpTeleporter)
                        .report(player));
    }
}
