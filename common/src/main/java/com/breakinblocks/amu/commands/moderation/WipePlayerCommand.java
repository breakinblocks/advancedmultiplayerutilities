package com.breakinblocks.amu.commands.moderation;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.backup.InventoryBackups;
import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.Util;
import net.minecraft.world.level.storage.LevelResource;

public final class WipePlayerCommand implements AMUCommand {
    private static final long CONFIRM_WINDOW = 30000L;
    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private record Pending(UUID target, long when) {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.wipePlayer.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(Commands.literal("wipe_player")
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_ADMIN))
                .then(Commands.argument("player", GameProfileArgument.gameProfile())
                        .executes(ctx -> wipe(
                                ctx.getSource(),
                                GameProfileArgument.getGameProfiles(ctx, "player")
                                        .iterator()
                                        .next(),
                                false))
                        .then(Commands.literal("confirm")
                                .executes(ctx -> wipe(
                                        ctx.getSource(),
                                        GameProfileArgument.getGameProfiles(ctx, "player")
                                                .iterator()
                                                .next(),
                                        true)))));
    }

    private static int wipe(CommandSourceStack source, NameAndId profile, boolean confirm) {
        UUID target = profile.id();
        if (source.getServer().getPlayerList().getPlayer(target) != null) {
            source.sendFailure(Translations.translatable("amu.wipe.player_online"));
            return 0;
        }
        List<Path> files = targets(source, target);
        UUID actor =
                source.getPlayer() == null ? Util.NIL_UUID : source.getPlayer().getUUID();
        if (!confirm) {
            PENDING.put(actor, new Pending(target, System.currentTimeMillis()));
            source.sendSuccess(
                    () -> Translations.translatable("amu.wipe.would_delete", profile.name())
                            .withStyle(ChatFormatting.GOLD),
                    false);
            for (Path file : files) {
                if (Files.exists(file)) {
                    source.sendSuccess(
                            () -> Component.literal("  " + file.getFileName()).withStyle(ChatFormatting.GRAY), false);
                }
            }
            source.sendSuccess(
                    () -> Translations.translatable("amu.wipe.confirm_prompt", profile.name())
                            .withStyle(ChatFormatting.YELLOW),
                    false);
            return 1;
        }
        Pending pending = PENDING.get(actor);
        if (pending == null
                || !pending.target().equals(target)
                || System.currentTimeMillis() - pending.when() > CONFIRM_WINDOW) {
            source.sendFailure(Translations.translatable("amu.wipe.no_pending"));
            return 0;
        }
        PENDING.remove(actor);
        List<String> deleted = new ArrayList<>();
        for (Path file : files) {
            try {
                if (Files.deleteIfExists(file)) {
                    deleted.add(file.getFileName().toString());
                }
            } catch (IOException e) {
                source.sendFailure(Translations.translatable(
                        "amu.wipe.failed", file.getFileName().toString(), e.getMessage()));
            }
        }
        if (PlayerDataStore.deleteFile(target)) {
            deleted.add(target + ".dat (amu)");
        }
        if (InventoryBackups.deleteAll(target)) {
            deleted.add("inventories/" + target);
        }
        AMU.LOGGER.warn("{} wiped player data for {} ({}): {}", source.getTextName(), profile.name(), target, deleted);
        source.sendSuccess(
                () -> Translations.translatable("amu.wipe.done", profile.name(), deleted.size())
                        .withStyle(ChatFormatting.GOLD),
                true);
        for (String name : deleted) {
            source.sendSuccess(() -> Component.literal("  " + name).withStyle(ChatFormatting.GRAY), false);
        }
        return deleted.size();
    }

    private static List<Path> targets(CommandSourceStack source, UUID target) {
        Path playerData = source.getServer().getWorldPath(LevelResource.PLAYER_DATA_DIR);
        Path advancements = source.getServer().getWorldPath(LevelResource.PLAYER_ADVANCEMENTS_DIR);
        Path stats = source.getServer().getWorldPath(LevelResource.PLAYER_STATS_DIR);
        return List.of(
                playerData.resolve(target + ".dat"),
                playerData.resolve(target + ".dat_old"),
                advancements.resolve(target + ".json"),
                stats.resolve(target + ".json"));
    }
}
