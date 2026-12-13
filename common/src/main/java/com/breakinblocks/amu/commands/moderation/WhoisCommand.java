package com.breakinblocks.amu.commands.moderation;

import com.breakinblocks.amu.backup.InventoryBackups;
import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.data.WorldData;
import com.breakinblocks.amu.util.Leaderboard;
import com.breakinblocks.amu.util.TimeFormat;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.server.players.NameAndId;
import net.minecraft.stats.Stats;

public final class WhoisCommand implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.whois.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(Commands.literal("whois")
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .then(Commands.argument("player", GameProfileArgument.gameProfile())
                        .executes(ctx -> whois(
                                ctx.getSource(),
                                GameProfileArgument.getGameProfiles(ctx, "player")
                                        .iterator()
                                        .next()))));
    }

    private static int whois(CommandSourceStack source, NameAndId profile) {
        PlayerData data =
                PlayerDataStore.getOrCreate(source.getServer(), profile.id()).orElse(null);
        if (data == null) {
            source.sendFailure(Translations.translatable("amu.unknown_player", profile.name()));
            return 0;
        }
        ServerPlayer online = source.getServer().getPlayerList().getPlayer(profile.id());
        line(source, "amu.whois.name", profile.name());
        line(
                source,
                "amu.whois.nickname",
                data.nick().isEmpty() ? Translations.translatable("amu.none").getString() : data.nick());
        line(source, "amu.whois.uuid", profile.id().toString());
        line(source, "amu.whois.permission_level", permissionLevel(source, online));
        if (online != null) {
            line(
                    source,
                    "amu.whois.game_mode",
                    online.gameMode.getGameModeForPlayer().getName());
        }
        TeleportPos pos = online != null ? TeleportPos.of(online) : data.lastSeen();
        line(
                source,
                online != null ? "amu.whois.position" : "amu.whois.last_position",
                pos.dimensionLabel() + " " + pos.posAsString());
        if (online != null) {
            line(
                    source,
                    "amu.whois.health",
                    TimeFormat.twoDecimals(online.getHealth()) + " / " + TimeFormat.twoDecimals(online.getMaxHealth()));
            line(source, "amu.whois.food", Integer.toString(online.getFoodData().getFoodLevel()));
        }
        long playTicks =
                Leaderboard.statsFor(source.getServer(), profile.id()).getValue(Stats.CUSTOM.get(Stats.PLAY_TIME));
        line(source, "amu.whois.playtime", TimeFormat.ticksToPlaytime(playTicks));
        List<String> flags = new ArrayList<>();
        if (data.isMuted()) {
            String expiry = WorldData.muteTimeout(profile.id())
                    .map(until -> TimeFormat.pretty(Math.max(0L, (until - System.currentTimeMillis()) / 1000L)))
                    .orElse(Translations.translatable("amu.duration.indefinite").getString());
            flags.add(Translations.translatable("amu.whois.flag_muted", expiry).getString());
        }
        if (data.isFrozen()) {
            flags.add(Translations.translatable("amu.whois.flag_frozen").getString());
        }
        if (data.isVanished()) {
            flags.add(Translations.translatable("amu.whois.flag_vanished").getString());
        }
        if (data.canFly()) {
            flags.add(Translations.translatable("amu.whois.flag_fly").getString());
        }
        if (data.isGod()) {
            flags.add(Translations.translatable("amu.whois.flag_god").getString());
        }
        if (data.isAfk()) {
            flags.add(Translations.translatable("amu.whois.flag_afk").getString());
        }
        if (data.tpaDisabled()) {
            flags.add(Translations.translatable("amu.whois.flag_tpa_disabled").getString());
        }
        line(
                source,
                "amu.whois.flags",
                flags.isEmpty() ? Translations.translatable("amu.none").getString() : String.join(", ", flags));
        line(source, "amu.whois.homes", Integer.toString(data.homes().size()));
        line(
                source,
                "amu.whois.snapshots",
                Integer.toString(InventoryBackups.list(profile.id()).size()));
        return 1;
    }

    private static String permissionLevel(CommandSourceStack source, ServerPlayer online) {
        if (online == null) {
            return "?";
        }
        int level = 0;
        for (int i = 4; i >= 1; i--) {
            if (online.permissions().hasPermission(new Permission.HasCommandLevel(PermissionLevel.byId(i)))) {
                level = i;
                break;
            }
        }
        return Integer.toString(level);
    }

    private static void line(CommandSourceStack source, String key, String value) {
        source.sendSuccess(
                () -> Translations.translatable(key)
                        .withStyle(ChatFormatting.AQUA)
                        .append(Component.literal(": ").withStyle(ChatFormatting.GRAY))
                        .append(Component.literal(value).withStyle(ChatFormatting.WHITE)),
                false);
    }
}
