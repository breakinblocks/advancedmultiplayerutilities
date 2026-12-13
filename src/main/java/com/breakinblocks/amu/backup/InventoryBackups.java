package com.breakinblocks.amu.backup;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.WorldData;
import com.breakinblocks.amu.util.NbtFiles;
import com.breakinblocks.amu.util.Players;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;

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

    public static Optional<Path> snapshot(EntityPlayerMP player, String reason, String label) {
        if (!enabled() || !WorldData.isActive()) {
            return Optional.empty();
        }
        long time = Math.max(System.currentTimeMillis(), lastSnapshotTime + 1L);
        lastSnapshotTime = time;
        InventorySnapshot snapshot = InventorySnapshot.capture(player, reason, label, time);
        Path dir = dir(player.getUniqueID());
        Path file = dir.resolve(snapshot.fileName());
        try {
            Files.createDirectories(dir);
            NbtFiles.write(snapshot.write(), file);
        } catch (IOException e) {
            AMU.LOGGER.error("Failed to write inventory snapshot {}: {}", file, e.toString());
            return Optional.empty();
        }
        prune(player.getUniqueID());
        return Optional.of(file);
    }

    public static List<Path> list(UUID uuid) {
        Path dir = dir(uuid);
        if (Files.notExists(dir)) {
            return Collections.emptyList();
        }
        try (Stream<Path> files = Files.list(dir)) {
            List<Path> result = files.filter(p -> p.getFileName().toString().endsWith(".dat"))
                    .collect(Collectors.toCollection(ArrayList::new));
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

    public static Optional<InventorySnapshot> load(Path file) {
        try {
            return Optional.of(InventorySnapshot.read(NbtFiles.read(file)));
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
        for (Path file : files) {
            if (file.getFileName().toString().equals(indexOrName)) {
                return Optional.of(file);
            }
        }
        return Optional.empty();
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

    public static void onDeath(EntityPlayerMP player) {
        if (AMUConfig.get().admin.inventoryBackup.onDeath) {
            snapshot(player, "death", "");
        }
    }

    public static void onLogout(EntityPlayerMP player) {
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
        for (EntityPlayerMP player : Players.all(server)) {
            snapshot(player, "periodic", "");
        }
    }

    public static boolean restoreOffline(
            MinecraftServer server, UUID uuid, InventorySnapshot snapshot, boolean inventory, boolean enderChest) {
        Path playerDir = WorldData.worldDirectory(server).resolve("playerdata");
        Path datFile = playerDir.resolve(uuid + ".dat");
        if (Files.notExists(datFile)) {
            return false;
        }
        try {
            NBTTagCompound tag = NbtFiles.read(datFile);
            if (inventory) {
                tag.setTag("Inventory", snapshot.vanillaInventoryTag());
                tag.setInteger("XpLevel", snapshot.xpLevel());
                tag.setFloat("XpP", snapshot.xpProgress());
                tag.setInteger("XpTotal", snapshot.xpTotal());
            }
            if (enderChest) {
                tag.setTag("EnderItems", snapshot.vanillaEnderTag());
            }
            Path temp = Files.createTempFile(playerDir, uuid + "-", ".dat");
            NbtFiles.write(tag, temp);
            Files.copy(datFile, playerDir.resolve(uuid + ".dat_old"), StandardCopyOption.REPLACE_EXISTING);
            Files.move(temp, datFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            return true;
        } catch (IOException e) {
            AMU.LOGGER.error("Failed to restore offline inventory for {}: {}", uuid, e.toString());
            return false;
        }
    }
}
