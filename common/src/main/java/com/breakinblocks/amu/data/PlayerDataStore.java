package com.breakinblocks.amu.data;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.platform.Services;
import com.breakinblocks.amu.util.NbtFiles;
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
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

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

    public static Optional<PlayerData> getOrCreate(@Nullable Player player) {
        if (player == null || Services.PLATFORM.isFakePlayer(player)) {
            return Optional.empty();
        }
        return Optional.of(LOADED.computeIfAbsent(
                player.getUUID(), id -> loaded(id, player.getGameProfile().name())));
    }

    public static Optional<PlayerData> getOrCreate(MinecraftServer server, UUID uuid) {
        PlayerData existing = LOADED.get(uuid);
        if (existing != null) {
            return Optional.of(existing);
        }
        ServerPlayer online = server.getPlayerList().getPlayer(uuid);
        if (online != null) {
            return getOrCreate(online);
        }
        if (server.services().nameToIdCache() == null) {
            return Optional.empty();
        }
        return server.services()
                .nameToIdCache()
                .get(uuid)
                .map(profile -> LOADED.computeIfAbsent(uuid, id -> loaded(id, profile.name())));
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
        LOADED.values().forEach(PlayerData::saveIfChanged);
    }

    public static void forEach(Consumer<PlayerData> consumer) {
        LOADED.values().forEach(consumer);
    }

    public static void sendAllTabNames(ServerPlayer to) {
        LOADED.values().forEach(data -> data.sendTabName(to));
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
