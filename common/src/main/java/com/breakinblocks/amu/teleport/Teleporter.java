package com.breakinblocks.amu.teleport;

import com.breakinblocks.amu.api.AMUEvents;
import com.breakinblocks.amu.api.TeleportResult;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.platform.Services;
import com.breakinblocks.amu.util.Translations;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.phys.Vec3;

public final class Teleporter {
    private static final Map<UUID, Warmup> WARMUPS = new HashMap<>();
    private static final Map<UUID, Warmup> PENDING_ADD = new HashMap<>();
    private static final Set<UUID> PENDING_REMOVE = new HashSet<>();

    private final PlayerData data;
    private final Supplier<AMUConfig.Timed> config;
    private final boolean popHistoryOnTeleport;
    private long lastRun;

    public Teleporter(PlayerData data, Supplier<AMUConfig.Timed> config, boolean popHistoryOnTeleport) {
        this.data = data;
        this.config = config;
        this.popHistoryOnTeleport = popHistoryOnTeleport;
    }

    public AMUConfig.Timed config() {
        return config.get();
    }

    public TeleportResult checkCooldown(ServerPlayer player) {
        long now = System.currentTimeMillis();
        long next = lastRun + Math.max(0L, config().cooldown(player) * 1000L);
        return now < next ? TeleportResult.onCooldown(next - now) : TeleportResult.SUCCESS;
    }

    public TeleportResult teleport(ServerPlayer player, Function<ServerPlayer, Optional<TeleportPos>> destination) {
        TeleportResult cooldown = checkCooldown(player);
        if (!cooldown.isSuccess()) {
            return cooldown;
        }
        Optional<TeleportPos> resolved = destination.apply(player);
        if (resolved.isEmpty()) {
            return TeleportResult.ALREADY_REPORTED;
        }
        TeleportPos pos = resolved.get();
        if (!player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)
                || !AMUConfig.get().teleportation.adminsExemptDimensionBlacklists) {
            TeleportResult blacklist = pos.checkDimensionBlacklists(player);
            if (!blacklist.isSuccess()) {
                return blacklist;
            }
        }
        Optional<Component> costFailure = TeleportCost.check(player, config());
        if (costFailure.isPresent()) {
            return TeleportResult.failed(costFailure.get());
        }
        Optional<Component> denied = AMUEvents.teleportDenied(player);
        if (denied.isPresent()) {
            return TeleportResult.failed(denied.get());
        }
        var targetLevel = player.level().getServer().getLevel(pos.dimension());
        if (targetLevel == null) {
            return TeleportResult.DIMENSION_NOT_FOUND;
        }
        if (!Services.TELEPORT_HOOK.allowTeleport(player, targetLevel, Vec3.atBottomCenterOf(pos.pos()))) {
            return TeleportResult.PREVENTED;
        }
        int warmup = config().warmup(player);
        if (warmup <= 0) {
            return teleportNow(player, pos);
        }
        PENDING_ADD.put(
                player.getUUID(),
                new Warmup(player.level().getServer().getTickCount() + warmup * 20L, this, player.position(), pos));
        player.sendSystemMessage(
                Translations.translatable("amu.teleport.warmup", warmup).withStyle(ChatFormatting.YELLOW), true);
        return TeleportResult.SUCCESS;
    }

    private TeleportResult teleportNow(ServerPlayer player, TeleportPos pos) {
        Optional<Component> costFailure = TeleportCost.check(player, config());
        if (costFailure.isPresent()) {
            return TeleportResult.failed(costFailure.get());
        }
        TeleportPos before = TeleportPos.of(player);
        TeleportResult result = pos.teleport(player);
        if (result.isSuccess()) {
            lastRun = System.currentTimeMillis();
            TeleportCost.charge(player, config());
            if (popHistoryOnTeleport) {
                data.popHistory();
            } else if (!AMUConfig.get().teleportation.back.onlyOnDeath) {
                data.pushHistory(player, before);
            }
        }
        return result;
    }

    public static void tickWarmups(MinecraftServer server) {
        WARMUPS.putAll(PENDING_ADD);
        PENDING_ADD.clear();
        PENDING_REMOVE.forEach(WARMUPS::remove);
        PENDING_REMOVE.clear();
        if (WARMUPS.isEmpty()) {
            return;
        }
        long now = server.getTickCount();
        Set<UUID> done = new HashSet<>();
        for (Map.Entry<UUID, Warmup> entry : WARMUPS.entrySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            Warmup warmup = entry.getValue();
            if (player == null) {
                done.add(entry.getKey());
            } else if (warmup.when() <= now) {
                done.add(entry.getKey());
                warmup.teleporter().teleportNow(player, warmup.destination()).report(player);
            } else if (player.position().distanceToSqr(warmup.start()) > 0.25D) {
                done.add(entry.getKey());
                player.sendSystemMessage(
                        Translations.translatable("amu.teleport.interrupted").withStyle(ChatFormatting.RED), true);
            } else {
                long seconds = (warmup.when() - now + 19L) / 20L;
                player.sendSystemMessage(
                        Translations.translatable("amu.teleport.warmup", seconds)
                                .withStyle(ChatFormatting.YELLOW),
                        true);
            }
        }
        done.forEach(WARMUPS::remove);
    }

    public static void cancelWarmup(ServerPlayer player) {
        if (WARMUPS.containsKey(player.getUUID()) || PENDING_ADD.containsKey(player.getUUID())) {
            PENDING_REMOVE.add(player.getUUID());
            PENDING_ADD.remove(player.getUUID());
            player.sendSystemMessage(
                    Translations.translatable("amu.teleport.interrupted").withStyle(ChatFormatting.RED), true);
        }
    }

    public static boolean hasPendingWarmup(UUID playerId) {
        return (WARMUPS.containsKey(playerId) || PENDING_ADD.containsKey(playerId))
                && !PENDING_REMOVE.contains(playerId);
    }

    public static void clearWarmups() {
        WARMUPS.clear();
        PENDING_ADD.clear();
        PENDING_REMOVE.clear();
    }

    private record Warmup(long when, Teleporter teleporter, Vec3 start, TeleportPos destination) {}
}
