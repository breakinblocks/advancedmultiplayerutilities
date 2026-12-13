package com.breakinblocks.amu.backup;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.WorldData;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.storage.LevelResource;

public final class InventoryBackups {
    private static long lastPeriodic;
    private static long lastSnapshotTime;

    private InventoryBackups() {}

    public static boolean enabled() {
        return AMUConfig.get().admin.inventoryBackup.enabled;
    }

    public static Path dir(UUID uuid) {
        return WorldData.dir("inventories").resolve(uuid.toString());
    }

    public static Optional<Path> snapshot(ServerPlayer player, String reason, String label) {
        if (!enabled() || !WorldData.isActive()) {
            return Optional.empty();
        }
        long time = Math.max(System.currentTimeMillis(), lastSnapshotTime + 1L);
        lastSnapshotTime = time;
        InventorySnapshot snapshot = InventorySnapshot.capture(player, reason, label, time);
        Path dir = dir(player.getUUID());
        Path file = dir.resolve(snapshot.fileName());
        try {
            Files.createDirectories(dir);
            NbtIo.writeCompressed(snapshot.write(player.registryAccess()), file);
        } catch (IOException e) {
            AMU.LOGGER.error("Failed to write inventory snapshot {}: {}", file, e.toString());
            return Optional.empty();
        }
        prune(player.getUUID());
        return Optional.of(file);
    }

    public static List<Path> list(UUID uuid) {
        Path dir = dir(uuid);
        if (Files.notExists(dir)) {
            return Collections.emptyList();
        }
        try (Stream<Path> files = Files.list(dir)) {
            List<Path> result =
                    new ArrayList<>(files.filter(p -> p.getFileName().toString().endsWith(".dat"))
                            .toList());
            result.sort(Comparator.comparingLong(InventoryBackups::timeOf).reversed());
            return result;
        } catch (IOException e) {
            AMU.LOGGER.error("Failed to list inventory snapshots for {}: {}", uuid, e.toString());
            return Collections.emptyList();
        }
    }

    public static long timeOf(Path file) {
        String name = file.getFileName().toString();
        int dash = name.indexOf('-');
        try {
            return Long.parseLong(dash < 0 ? name.replace(".dat", "") : name.substring(0, dash));
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    public static boolean isDeathFile(Path file) {
        return file.getFileName().toString().matches("[0-9]+-death(?:-[A-Za-z0-9_-]+)?\\.dat");
    }

    public static Optional<InventorySnapshot> load(Path file, HolderLookup.Provider provider) {
        try {
            CompoundTag tag = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
            return Optional.of(InventorySnapshot.read(tag, provider));
        } catch (IOException | RuntimeException e) {
            AMU.LOGGER.error("Failed to read inventory snapshot {}: {}", file, e.toString());
            return Optional.empty();
        }
    }

    public static Optional<Path> resolve(UUID uuid, String indexOrName) {
        List<Path> files = list(uuid);
        try {
            int index = Integer.parseInt(indexOrName);
            if (index >= 1 && index <= files.size()) {
                return Optional.of(files.get(index - 1));
            }
        } catch (NumberFormatException ignored) {
        }
        return files.stream()
                .filter(p -> p.getFileName().toString().equals(indexOrName))
                .findFirst();
    }

    public static boolean delete(Path file) {
        try {
            return Files.deleteIfExists(file);
        } catch (IOException e) {
            AMU.LOGGER.error("Failed to delete inventory snapshot {}: {}", file, e.toString());
            return false;
        }
    }

    public static boolean deleteAll(UUID uuid) {
        Path dir = dir(uuid);
        if (Files.notExists(dir)) {
            return false;
        }
        for (Path file : list(uuid)) {
            delete(file);
        }
        try {
            Files.deleteIfExists(dir);
        } catch (IOException e) {
            AMU.LOGGER.error("Failed to delete inventory directory {}: {}", dir, e.toString());
        }
        return true;
    }

    public static void prune(UUID uuid) {
        AMUConfig.InventoryBackup config = AMUConfig.get().admin.inventoryBackup;
        int deaths = 0;
        int others = 0;
        for (Path file : list(uuid)) {
            if (isDeathFile(file)) {
                deaths++;
                if (deaths > config.maxDeathsPerPlayer) {
                    delete(file);
                }
            } else {
                others++;
                if (others > config.maxPerPlayer) {
                    delete(file);
                }
            }
        }
    }

    public static void onDeath(ServerPlayer player) {
        if (AMUConfig.get().admin.inventoryBackup.onDeath) {
            snapshot(player, "death", "");
        }
    }

    public static void onLogout(ServerPlayer player) {
        if (AMUConfig.get().admin.inventoryBackup.onLogout) {
            snapshot(player, "logout", "");
        }
    }

    public static void reset() {
        lastPeriodic = System.currentTimeMillis();
    }

    public static void tick(MinecraftServer server) {
        AMUConfig.InventoryBackup config = AMUConfig.get().admin.inventoryBackup;
        if (!config.enabled || config.intervalMinutes <= 0) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastPeriodic < config.intervalMinutes * 60000L) {
            return;
        }
        lastPeriodic = now;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            snapshot(player, "periodic", "");
        }
    }

    public static boolean restoreOffline(
            MinecraftServer server, UUID uuid, InventorySnapshot snapshot, boolean inventory, boolean enderChest) {
        Path playerDir = server.getWorldPath(LevelResource.PLAYER_DATA_DIR);
        Path datFile = playerDir.resolve(uuid + ".dat");
        if (Files.notExists(datFile)) {
            return false;
        }
        try {
            CompoundTag tag = NbtIo.readCompressed(datFile, NbtAccounter.unlimitedHeap());
            int currentVersion =
                    SharedConstants.getCurrentVersion().dataVersion().version();
            tag = DataFixTypes.PLAYER.updateToCurrentVersion(
                    server.getFixerUpper(), tag, tag.getIntOr("DataVersion", currentVersion));
            tag.putInt("DataVersion", currentVersion);
            HolderLookup.Provider provider = server.registryAccess();
            if (inventory) {
                tag.put("Inventory", snapshot.vanillaInventoryTag(provider));
                tag.put("equipment", snapshot.vanillaEquipmentTag(provider));
                tag.putInt("XpLevel", snapshot.xpLevel());
                tag.putFloat("XpP", snapshot.xpProgress());
                tag.putInt("XpTotal", snapshot.xpTotal());
            }
            if (enderChest) {
                tag.put("EnderItems", snapshot.vanillaEnderTag(provider));
            }
            Path temp =
                    File.createTempFile(uuid + "-", ".dat", playerDir.toFile()).toPath();
            NbtIo.writeCompressed(tag, temp);
            Path backup = playerDir.resolve(uuid + ".dat_old");
            Util.safeReplaceFile(datFile, temp, backup);
            return true;
        } catch (IOException e) {
            AMU.LOGGER.error("Failed to restore offline inventory for {}: {}", uuid, e.toString());
            return false;
        }
    }
}
