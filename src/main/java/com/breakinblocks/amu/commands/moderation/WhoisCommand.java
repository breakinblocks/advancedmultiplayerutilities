package com.breakinblocks.amu.commands.moderation;

import com.breakinblocks.amu.backup.InventoryBackups;
import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.data.WorldData;
import com.breakinblocks.amu.util.Leaderboard;
import com.breakinblocks.amu.util.Players;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.TimeFormat;
import com.breakinblocks.amu.util.Translations;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.stats.StatList;
import net.minecraft.util.EnumChatFormatting;

public final class WhoisCommand implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.whois.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Collections.singletonList(new AMUCommandBase("whois", 2) {
            @Override
            public String getUsage(ICommandSender sender) {
                return "/whois <player>";
            }

            @Override
            protected void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                if (args.length == 0) {
                    throw new CommandException(getUsage(sender));
                }
                whois(server, sender, profile(server, args[0]));
            }

            @Override
            protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                return args.length == 1 ? players(server, args) : Collections.<String>emptyList();
            }
        });
    }

    private static void whois(MinecraftServer server, ICommandSender sender, GameProfile profile)
            throws CommandException {
        PlayerData data = PlayerDataStore.getOrCreate(server, profile.getId()).orElse(null);
        if (data == null) {
            throw new CommandException(Translations.text("amu.unknown_player", profile.getName()));
        }
        EntityPlayerMP online = Players.byUuid(server, profile.getId());
        line(sender, "amu.whois.name", profile.getName());
        line(sender, "amu.whois.nickname", data.nick().isEmpty() ? Translations.text("amu.none") : data.nick());
        line(sender, "amu.whois.uuid", profile.getId().toString());
        line(sender, "amu.whois.permission_level", permissionLevel(online));
        if (online != null) {
            line(
                    sender,
                    "amu.whois.game_mode",
                    online.theItemInWorldManager.getGameType().getName());
        }
        TeleportPos pos = online != null ? TeleportPos.of(online) : data.lastSeen();
        if (pos != null) {
            line(
                    sender,
                    online != null ? "amu.whois.position" : "amu.whois.last_position",
                    pos.dimensionLabel() + " " + pos.posAsString());
        }
        if (online != null) {
            line(
                    sender,
                    "amu.whois.health",
                    TimeFormat.twoDecimals(online.getHealth()) + " / " + TimeFormat.twoDecimals(online.getMaxHealth()));
            line(
                    sender,
                    "amu.whois.food",
                    Integer.toString(online.getFoodStats().getFoodLevel()));
        }
        long playTicks = Leaderboard.statsFor(server, profile.getId()).writeStat(StatList.minutesPlayedStat);
        line(sender, "amu.whois.playtime", TimeFormat.ticksToPlaytime(playTicks));
        List<String> flags = new ArrayList<>();
        if (data.isMuted()) {
            String expiry = WorldData.muteTimeout(profile.getId())
                    .map(until -> TimeFormat.pretty(Math.max(0L, (until - System.currentTimeMillis()) / 1000L)))
                    .orElse(Translations.text("amu.duration.indefinite"));
            flags.add(Translations.text("amu.whois.flag_muted", expiry));
        }
        if (data.isFrozen()) {
            flags.add(Translations.text("amu.whois.flag_frozen"));
        }
        if (data.isVanished()) {
            flags.add(Translations.text("amu.whois.flag_vanished"));
        }
        if (data.canFly()) {
            flags.add(Translations.text("amu.whois.flag_fly"));
        }
        if (data.isGod()) {
            flags.add(Translations.text("amu.whois.flag_god"));
        }
        if (data.isAfk()) {
            flags.add(Translations.text("amu.whois.flag_afk"));
        }
        if (data.tpaDisabled()) {
            flags.add(Translations.text("amu.whois.flag_tpa_disabled"));
        }
        line(sender, "amu.whois.flags", flags.isEmpty() ? Translations.text("amu.none") : String.join(", ", flags));
        line(sender, "amu.whois.homes", Integer.toString(data.homes().size()));
        line(
                sender,
                "amu.whois.snapshots",
                Integer.toString(InventoryBackups.list(profile.getId()).size()));
    }

    private static String permissionLevel(EntityPlayerMP online) {
        if (online == null) {
            return "?";
        }
        for (int i = 4; i >= 1; i--) {
            if (online.canCommandSenderUseCommand(i, "")) {
                return Integer.toString(i);
            }
        }
        return "0";
    }

    private static void line(ICommandSender sender, String key, String value) {
        AMUCommandBase.reply(
                sender,
                Text.join(
                        Text.color(Translations.translatable(key), EnumChatFormatting.AQUA),
                        Text.colored(": ", EnumChatFormatting.GRAY),
                        Text.colored(value, EnumChatFormatting.WHITE)));
    }
}
