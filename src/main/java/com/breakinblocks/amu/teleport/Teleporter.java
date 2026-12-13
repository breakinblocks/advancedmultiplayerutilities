package com.breakinblocks.amu.teleport;

import com.breakinblocks.amu.api.AMUEvents;
import com.breakinblocks.amu.api.TeleportResult;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.util.Players;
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
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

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
        if (!player.canCommandSenderUseCommand(2, "")
                || !AMUConfig.get().teleportation.adminsExemptDimensionBlacklists) {
            TeleportResult blacklist = pos.checkDimensionBlacklists(player);
            if (!blacklist.isSuccess()) {
                return blacklist;
            }
        }
        Optional<IChatComponent> costFailure = TeleportCost.check(player, config());
        if (costFailure.isPresent()) {
            return TeleportResult.failed(costFailure.get());
        }
        Optional<IChatComponent> denied = AMUEvents.teleportDenied(player);
        if (denied.isPresent()) {
            return TeleportResult.failed(denied.get());
        }
        int warmup = config().warmup(player);
        if (warmup <= 0) {
            return teleportNow(player, pos);
        }
        PENDING_ADD.put(
                player.getUniqueID(),
                new Warmup(
                        player.mcServer.getTickCounter() + warmup * 20L,
                        this,
                        player.posX,
                        player.posY,
                        player.posZ,
                        pos,
                        warmup));
        player.addChatMessage(
                Text.color(Translations.translatable("amu.teleport.warmup", warmup), EnumChatFormatting.YELLOW));
        return TeleportResult.SUCCESS;
    }

    private TeleportResult teleportNow(EntityPlayerMP player, TeleportPos pos) {
        Optional<IChatComponent> costFailure = TeleportCost.check(player, config());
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
            EntityPlayerMP player = Players.byUuid(server, entry.getKey());
            Warmup warmup = entry.getValue();
            if (player == null) {
                done.add(entry.getKey());
            } else if (warmup.when <= now) {
                done.add(entry.getKey());
                warmup.teleporter.teleportNow(player, warmup.destination).report(player);
            } else if (warmup.movedFrom(player)) {
                done.add(entry.getKey());
                player.addChatMessage(
                        Text.color(Translations.translatable("amu.teleport.interrupted"), EnumChatFormatting.RED));
            } else {
                long seconds = (warmup.when - now + 19L) / 20L;
                if (seconds != warmup.announced && seconds > 0L) {
                    warmup.announced = seconds;
                    player.addChatMessage(Text.color(
                            Translations.translatable("amu.teleport.warmup", seconds), EnumChatFormatting.YELLOW));
                }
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
            player.addChatMessage(
                    Text.color(Translations.translatable("amu.teleport.interrupted"), EnumChatFormatting.RED));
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
        private final double startX;
        private final double startY;
        private final double startZ;
        private final TeleportPos destination;
        private long announced;

        Warmup(
                long when,
                Teleporter teleporter,
                double startX,
                double startY,
                double startZ,
                TeleportPos destination,
                long announced) {
            this.when = when;
            this.teleporter = teleporter;
            this.startX = startX;
            this.startY = startY;
            this.startZ = startZ;
            this.destination = destination;
            this.announced = announced;
        }

        boolean movedFrom(EntityPlayerMP player) {
            double dx = player.posX - startX;
            double dy = player.posY - startY;
            double dz = player.posZ - startZ;
            return dx * dx + dy * dy + dz * dz > 0.25D;
        }
    }
}
