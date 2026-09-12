package com.breakinblocks.amu.data;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.util.NbtFiles;
import com.breakinblocks.amu.util.Translations;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class WorldData {
    private static final String ROOT_DIR = "amu";
    private static final String DATA_FILE = "data.dat";
    @Nullable
    private static MinecraftServer server;
    private static boolean dirty;
    private static final SavedTeleportManager.WarpManager WARPS = new SavedTeleportManager.WarpManager();
    private static final Map<UUID, Long> MUTE_TIMEOUTS = new HashMap<>();
    private static int announcementIndex;

    private WorldData() {
    }

    public static void init(MinecraftServer minecraftServer) {
        server = minecraftServer;
        dirty = false;
        load();
    }

    public static void shutdown() {
        saveIfChanged();
        server = null;
        MUTE_TIMEOUTS.clear();
        KitManager.clear();
    }

    @Nullable
    public static MinecraftServer server() {
        return server;
    }

    public static boolean isActive() {
        return server != null;
    }

    public static Path dir(String sub) {
        if (server == null) {
            throw new IllegalStateException("World data accessed while no server is running");
        }
        Path dir = server.getWorldPath(LevelResource.ROOT).resolve(ROOT_DIR);
        if (!sub.isEmpty()) {
            dir = dir.resolve(sub);
        }
        if (Files.notExists(dir)) {
            try {
                Files.createDirectories(dir);
            } catch (IOException e) {
                throw new IllegalStateException("Could not create data directory " + dir, e);
            }
        }
        return dir;
    }

    public static void markDirty() {
        dirty = true;
    }

    public static SavedTeleportManager.WarpManager warps() {
        return WARPS;
    }

    public static int announcementIndex() {
        return announcementIndex;
    }

    public static void setAnnouncementIndex(int value) {
        announcementIndex = value;
        markDirty();
    }

    public static void setMuteTimeout(UUID uuid, long until) {
        if (until > 0L) {
            MUTE_TIMEOUTS.put(uuid, until);
        } else {
            MUTE_TIMEOUTS.remove(uuid);
        }
        markDirty();
    }

    public static Optional<Long> muteTimeout(UUID uuid) {
        return Optional.ofNullable(MUTE_TIMEOUTS.get(uuid));
    }

    public static void tickMuteTimeouts(MinecraftServer minecraftServer) {
        if (MUTE_TIMEOUTS.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        Set<UUID> expired = new HashSet<>();
        MUTE_TIMEOUTS.forEach((id, until) -> {
            if (now >= until) {
                expired.add(id);
            }
        });
        for (UUID id : expired) {
            ServerPlayer player = minecraftServer.getPlayerList().getPlayer(id);
            if (player != null) {
                player.sendSystemMessage(Translations.translatable("amu.mute.expired", player.getDisplayName()), false);
            }
            PlayerDataStore.getOrCreate(minecraftServer, id).ifPresent(data -> {
                data.setMuted(false);
                data.saveIfChanged();
                AMU.LOGGER.info("Mute expired for {}", id);
            });
            MUTE_TIMEOUTS.remove(id);
            markDirty();
        }
    }

    private static void load() {
        Path file = dir("").resolve(DATA_FILE);
        WARPS.read(new CompoundTag());
        MUTE_TIMEOUTS.clear();
        KitManager.clear();
        announcementIndex = 0;
        try {
            NbtFiles.load(file, tag -> {
                WARPS.read(new CompoundTag());
                MUTE_TIMEOUTS.clear();
                KitManager.clear();
                WARPS.read(tag.getCompoundOrEmpty("warps"));
                CompoundTag mutes = tag.getCompoundOrEmpty("mute_timeouts");
                for (String key : mutes.keySet()) {
                    try {
                        MUTE_TIMEOUTS.put(UUID.fromString(key), mutes.getLongOr(key, 0L));
                    } catch (IllegalArgumentException ignored) {
                    }
                }
                KitManager.load(tag.getCompoundOrEmpty("kits"), server.registryAccess());
                announcementIndex = tag.getIntOr("announcement_index", 0);
            });
        } catch (IOException | RuntimeException e) {
            server = null;
            dirty = false;
            throw new IllegalStateException("Refusing to replace unreadable world data " + file, e);
        }
    }

    public static void saveIfChanged() {
        if (!dirty || server == null) {
            return;
        }
        Path file = dir("").resolve(DATA_FILE);
        CompoundTag tag = new CompoundTag();
        tag.put("warps", WARPS.write());
        CompoundTag mutes = new CompoundTag();
        MUTE_TIMEOUTS.forEach((id, until) -> mutes.putLong(id.toString(), until));
        tag.put("mute_timeouts", mutes);
        tag.put("kits", KitManager.save(server.registryAccess()));
        tag.putInt("announcement_index", announcementIndex);
        try {
            NbtFiles.save(file, tag);
            dirty = false;
        } catch (IOException e) {
            AMU.LOGGER.error("Failed to write world data {}: {}", file, e.toString());
        }
    }
}
