package com.breakinblocks.amu.teleport;

import com.breakinblocks.amu.api.AMUEvents;
import com.breakinblocks.amu.api.TeleportResult;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;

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

    public TeleportResult checkCooldown(EntityPlayerMP player) {
        long now = System.currentTimeMillis();
        long next = lastRun + Math.max(0L, config().cooldown(player) * 1000L);
        return now < next ? TeleportResult.onCooldown(next - now) : TeleportResult.SUCCESS;
    }

    public TeleportResult teleport(EntityPlayerMP player, Function<EntityPlayerMP, Optional<TeleportPos>> destination) {
        TeleportResult cooldown = checkCooldown(player);
        if (!cooldown.isSuccess()) {
            return cooldown;
        }
        Optional<TeleportPos> resolved = destination.apply(player);
        if (!resolved.isPresent()) {
            return TeleportResult.ALREADY_REPORTED;
        }
        TeleportPos pos = resolved.get();
        if (!player.canUseCommand(2, "") || !AMUConfig.get().teleportation.adminsExemptDimensionBlacklists) {
            TeleportResult blacklist = pos.checkDimensionBlacklists(player);
            if (!blacklist.isSuccess()) {
                return blacklist;
            }
        }
        Optional<ITextComponent> costFailure = TeleportCost.check(player, config());
        if (costFailure.isPresent()) {
            return TeleportResult.failed(costFailure.get());
        }
        Optional<ITextComponent> denied = AMUEvents.teleportDenied(player);
        if (denied.isPresent()) {
            return TeleportResult.failed(denied.get());
        }
        if (pos.dimension() != player.dimension
                && MinecraftForge.EVENT_BUS.post(new EntityTravelToDimensionEvent(player, pos.dimension()))) {
            return TeleportResult.PREVENTED;
        }
        int warmup = config().warmup(player);
        if (warmup <= 0) {
            return teleportNow(player, pos);
        }
        PENDING_ADD.put(
                player.getUniqueID(),
                new Warmup(player.getServer().getTickCounter() + warmup * 20L, this, player.getPositionVector(), pos));
        player.sendStatusMessage(
                Text.color(Translations.translatable("amu.teleport.warmup", warmup), TextFormatting.YELLOW), true);
        return TeleportResult.SUCCESS;
    }

    private TeleportResult teleportNow(EntityPlayerMP player, TeleportPos pos) {
        Optional<ITextComponent> costFailure = TeleportCost.check(player, config());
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
        for (UUID id : PENDING_REMOVE) {
            WARMUPS.remove(id);
        }
        PENDING_REMOVE.clear();
        if (WARMUPS.isEmpty()) {
            return;
        }
        long now = server.getTickCounter();
        Set<UUID> done = new HashSet<>();
        for (Map.Entry<UUID, Warmup> entry : WARMUPS.entrySet()) {
            EntityPlayerMP player = server.getPlayerList().getPlayerByUUID(entry.getKey());
            Warmup warmup = entry.getValue();
            if (player == null) {
                done.add(entry.getKey());
            } else if (warmup.when <= now) {
                done.add(entry.getKey());
                warmup.teleporter.teleportNow(player, warmup.destination).report(player);
            } else if (player.getPositionVector().squareDistanceTo(warmup.start) > 0.25D) {
                done.add(entry.getKey());
                player.sendStatusMessage(
                        Text.color(Translations.translatable("amu.teleport.interrupted"), TextFormatting.RED), true);
            } else {
                long seconds = (warmup.when - now + 19L) / 20L;
                player.sendStatusMessage(
                        Text.color(Translations.translatable("amu.teleport.warmup", seconds), TextFormatting.YELLOW),
                        true);
            }
        }
        for (UUID id : done) {
            WARMUPS.remove(id);
        }
    }

    public static void cancelWarmup(EntityPlayerMP player) {
        if (WARMUPS.containsKey(player.getUniqueID()) || PENDING_ADD.containsKey(player.getUniqueID())) {
            PENDING_REMOVE.add(player.getUniqueID());
            PENDING_ADD.remove(player.getUniqueID());
            player.sendStatusMessage(
                    Text.color(Translations.translatable("amu.teleport.interrupted"), TextFormatting.RED), true);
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

    private static final class Warmup {
        private final long when;
        private final Teleporter teleporter;
        private final Vec3d start;
        private final TeleportPos destination;

        Warmup(long when, Teleporter teleporter, Vec3d start, TeleportPos destination) {
            this.when = when;
            this.teleporter = teleporter;
            this.start = start;
            this.destination = destination;
        }
    }
}
