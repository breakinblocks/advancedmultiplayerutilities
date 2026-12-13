package com.breakinblocks.amu.data;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.util.NbtFiles;
import com.breakinblocks.amu.util.Players;
import com.breakinblocks.amu.util.Translations;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;

public final class WorldData {
    private static final String ROOT_DIR = "amu";
    private static final String DATA_FILE = "data.dat";

    @Nullable
    private static MinecraftServer server;

    private static boolean dirty;
    private static final SavedTeleportManager.WarpManager WARPS = new SavedTeleportManager.WarpManager();
    private static final Map<UUID, Long> MUTE_TIMEOUTS = new HashMap<>();
    private static int announcementIndex;

    private WorldData() {}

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

    public static Path worldDirectory(MinecraftServer minecraftServer) {
        return minecraftServer
                .worldServerForDimension(0)
                .getSaveHandler()
                .getWorldDirectory()
                .toPath();
    }

    public static Path dir(String sub) {
        if (server == null) {
            throw new IllegalStateException("World data accessed while no server is running");
        }
        Path dir = worldDirectory(server).resolve(ROOT_DIR);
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
        for (Map.Entry<UUID, Long> entry : MUTE_TIMEOUTS.entrySet()) {
            if (now >= entry.getValue()) {
                expired.add(entry.getKey());
            }
        }
        for (UUID id : expired) {
            EntityPlayerMP player = Players.byUuid(minecraftServer, id);
            if (player != null) {
                player.addChatMessage(Translations.translatable("amu.mute.expired", player.func_145748_c_()));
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
        WARPS.read(new NBTTagCompound());
        MUTE_TIMEOUTS.clear();
        KitManager.clear();
        announcementIndex = 0;
        try {
            NbtFiles.load(file, tag -> {
                WARPS.read(new NBTTagCompound());
                MUTE_TIMEOUTS.clear();
                KitManager.clear();
                WARPS.read(tag.getCompoundTag("warps"));
                NBTTagCompound mutes = tag.getCompoundTag("mute_timeouts");
                for (Object keyObject : mutes.func_150296_c()) {
                    String key = (String) keyObject;
                    try {
                        MUTE_TIMEOUTS.put(UUID.fromString(key), mutes.getLong(key));
                    } catch (IllegalArgumentException ignored) {
                    }
                }
                KitManager.load(tag.getCompoundTag("kits"));
                announcementIndex = tag.getInteger("announcement_index");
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
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("warps", WARPS.write());
        NBTTagCompound mutes = new NBTTagCompound();
        for (Map.Entry<UUID, Long> entry : MUTE_TIMEOUTS.entrySet()) {
            mutes.setLong(entry.getKey().toString(), entry.getValue());
        }
        tag.setTag("mute_timeouts", mutes);
        tag.setTag("kits", KitManager.save());
        tag.setInteger("announcement_index", announcementIndex);
        try {
            NbtFiles.save(file, tag);
            dirty = false;
        } catch (IOException e) {
            AMU.LOGGER.error("Failed to write world data {}: {}", file, e.toString());
        }
    }
}
