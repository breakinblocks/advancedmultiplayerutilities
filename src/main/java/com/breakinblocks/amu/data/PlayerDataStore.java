package com.breakinblocks.amu.data;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.util.NbtFiles;
import com.mojang.authlib.GameProfile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.util.FakePlayer;

public final class PlayerDataStore {
    private static final Map<UUID, PlayerData> LOADED = new HashMap<>();

    private PlayerDataStore() {}

    public static Path directory() {
        return WorldData.dir("playerdata");
    }

    public static Path playerFile(UUID uuid) {
        return directory().resolve(uuid + ".dat");
    }

    public static boolean hasFile(UUID uuid) {
        return Files.exists(playerFile(uuid)) || Files.exists(NbtFiles.backup(playerFile(uuid)));
    }

    public static Optional<PlayerData> getOrCreate(@Nullable EntityPlayer player) {
        if (player == null || player instanceof FakePlayer) {
            return Optional.empty();
        }
        PlayerData existing = LOADED.get(player.getUniqueID());
        if (existing == null) {
            existing = loaded(player.getUniqueID(), player.getGameProfile().getName());
            LOADED.put(player.getUniqueID(), existing);
        }
        return Optional.of(existing);
    }

    public static Optional<PlayerData> getOrCreate(MinecraftServer server, UUID uuid) {
        PlayerData existing = LOADED.get(uuid);
        if (existing != null) {
            return Optional.of(existing);
        }
        EntityPlayerMP online = server.getPlayerList().getPlayerByUUID(uuid);
        if (online != null) {
            return getOrCreate(online);
        }
        if (server.getPlayerProfileCache() == null) {
            return Optional.empty();
        }
        GameProfile profile = server.getPlayerProfileCache().getProfileByUUID(uuid);
        if (profile == null) {
            return Optional.empty();
        }
        PlayerData data = loaded(uuid, profile.getName());
        LOADED.put(uuid, data);
        return Optional.of(data);
    }

    private static PlayerData loaded(UUID uuid, String name) {
        PlayerData data = new PlayerData(uuid, name);
        data.load();
        return data;
    }

    public static Optional<PlayerData> get(UUID uuid) {
        return Optional.ofNullable(LOADED.get(uuid));
    }

    public static boolean isLoaded(UUID uuid) {
        return LOADED.containsKey(uuid);
    }

    public static void clear() {
        LOADED.clear();
    }

    public static void saveAll() {
        for (PlayerData data : LOADED.values()) {
            data.saveIfChanged();
        }
    }

    public static void forEach(Consumer<PlayerData> consumer) {
        for (PlayerData data : LOADED.values()) {
            consumer.accept(data);
        }
    }

    public static void sendAllTabNames(EntityPlayerMP to) {
        for (PlayerData data : LOADED.values()) {
            data.sendTabName(to);
        }
    }

    public static List<UUID> allKnownPlayers() {
        Path dir = directory();
        if (Files.notExists(dir)) {
            return Collections.emptyList();
        }
        try (Stream<Path> files = Files.list(dir)) {
            List<UUID> result = new ArrayList<>();
            files.filter(path -> path.getFileName().toString().matches(".*\\.dat(?:_old)?"))
                    .forEach(path -> {
                        String base = path.getFileName().toString();
                        try {
                            UUID id = UUID.fromString(base.substring(0, base.indexOf(".dat")));
                            if (!result.contains(id)) {
                                result.add(id);
                            }
                        } catch (IllegalArgumentException ignored) {
                        }
                    });
            return result;
        } catch (IOException e) {
            AMU.LOGGER.error("Failed to list player data: {}", e.toString());
            return Collections.emptyList();
        }
    }

    public static boolean deleteFile(UUID uuid) {
        LOADED.remove(uuid);
        try {
            boolean deletedBackup = Files.deleteIfExists(NbtFiles.backup(playerFile(uuid)));
            return Files.deleteIfExists(playerFile(uuid)) || deletedBackup;
        } catch (IOException e) {
            AMU.LOGGER.error("Failed to delete player data for {}: {}", uuid, e.toString());
            return false;
        }
    }
}
