package com.breakinblocks.amu.commands.moderation;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.backup.InventoryBackups;
import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.WorldData;
import com.breakinblocks.amu.util.Players;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import com.mojang.authlib.GameProfile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;

public final class WipePlayerCommand implements AMUCommand {
    private static final long CONFIRM_WINDOW = 30000L;
    private static final UUID CONSOLE = new UUID(0L, 0L);
    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private static final class Pending {
        final UUID target;
        final long when;

        Pending(UUID target, long when) {
            this.target = target;
            this.when = when;
        }
    }

    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.wipePlayer.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Collections.singletonList(new AMUCommandBase("wipe_player", 3) {
            @Override
            public String getUsage(ICommandSender sender) {
                return "/wipe_player <player> [confirm]";
            }

            @Override
            protected void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                if (args.length == 0) {
                    throw new CommandException(getUsage(sender));
                }
                boolean confirm = args.length > 1 && args[1].equalsIgnoreCase("confirm");
                wipe(server, sender, profile(server, args[0]), confirm);
            }

            @Override
            protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                if (args.length == 1) {
                    return players(server, args);
                }
                return args.length == 2 ? matching(args, "confirm") : Collections.<String>emptyList();
            }
        });
    }

    private static void wipe(MinecraftServer server, ICommandSender sender, GameProfile profile, boolean confirm)
            throws CommandException {
        UUID target = profile.getId();
        if (Players.byUuid(server, target) != null) {
            throw new CommandException(Translations.text("amu.wipe.player_online"));
        }
        List<Path> files = targets(server, target);
        EntityPlayerMP actorPlayer = AMUCommandBase.player(sender);
        UUID actor = actorPlayer == null ? CONSOLE : actorPlayer.getUniqueID();
        if (!confirm) {
            PENDING.put(actor, new Pending(target, System.currentTimeMillis()));
            AMUCommandBase.reply(
                    sender,
                    Translations.translatable("amu.wipe.would_delete", profile.getName()),
                    EnumChatFormatting.GOLD);
            for (Path file : files) {
                if (Files.exists(file)) {
                    AMUCommandBase.reply(sender, Text.colored("  " + file.getFileName(), EnumChatFormatting.GRAY));
                }
            }
            AMUCommandBase.reply(
                    sender,
                    Translations.translatable("amu.wipe.confirm_prompt", profile.getName()),
                    EnumChatFormatting.YELLOW);
            return;
        }
        Pending pending = PENDING.get(actor);
        if (pending == null
                || !pending.target.equals(target)
                || System.currentTimeMillis() - pending.when > CONFIRM_WINDOW) {
            throw new CommandException(Translations.text("amu.wipe.no_pending"));
        }
        PENDING.remove(actor);
        List<String> deleted = new ArrayList<>();
        for (Path file : files) {
            try {
                if (Files.deleteIfExists(file)) {
                    deleted.add(file.getFileName().toString());
                }
            } catch (IOException e) {
                AMUCommandBase.fail(
                        sender,
                        Translations.translatable(
                                "amu.wipe.failed", file.getFileName().toString(), e.getMessage()));
            }
        }
        if (PlayerDataStore.deleteFile(target)) {
            deleted.add(target + ".dat (amu)");
        }
        if (InventoryBackups.deleteAll(target)) {
            deleted.add("inventories/" + target);
        }
        AMU.LOGGER.warn(
                "{} wiped player data for {} ({}): {}",
                sender.getCommandSenderName(),
                profile.getName(),
                target,
                deleted);
        AMUCommandBase.announce(
                server,
                sender,
                Text.color(
                        Translations.translatable("amu.wipe.done", profile.getName(), deleted.size()),
                        EnumChatFormatting.GOLD));
        for (String name : deleted) {
            AMUCommandBase.reply(sender, Text.colored("  " + name, EnumChatFormatting.GRAY));
        }
    }

    private static List<Path> targets(MinecraftServer server, UUID target) {
        Path world = WorldData.worldDirectory(server);
        Path playerData = world.resolve("playerdata");
        return Arrays.asList(
                playerData.resolve(target + ".dat"),
                playerData.resolve(target + ".dat_old"),
                world.resolve("advancements").resolve(target + ".json"),
                world.resolve("stats").resolve(target + ".json"));
    }
}
