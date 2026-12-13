package com.breakinblocks.amu.data;

import com.breakinblocks.amu.api.AMUEvents;
import com.breakinblocks.amu.api.TeleportDestination;
import com.breakinblocks.amu.api.TeleportResult;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.teleport.Teleporter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

public abstract class SavedTeleportManager {
    private final Map<String, TeleportPos> destinations = new LinkedHashMap<>();

    public void add(String name, TeleportPos destination, ServerPlayer actor) {
        String key = name.toLowerCase();
        if (destinations.size() >= maxSize(actor) && !destinations.containsKey(key)) {
            throw new TooManyDestinationsException();
        }
        destinations.put(key, destination);
        AMUEvents.savedTeleportAdded(key, destination.asDestination(), actor, owner());
        onChanged();
    }

    public boolean delete(String name) {
        String key = name.toLowerCase();
        TeleportPos removed = destinations.remove(key);
        if (removed == null) {
            return false;
        }
        AMUEvents.savedTeleportDeleted(key, removed.asDestination(), owner());
        onChanged();
        return true;
    }

    public Optional<TeleportPos> get(String name) {
        return Optional.ofNullable(destinations.get(name.toLowerCase()));
    }

    public TeleportResult teleportTo(String name, ServerPlayer player, Teleporter teleporter) {
        String key = name.toLowerCase();
        TeleportPos pos = destinations.get(key);
        if (pos == null) {
            return TeleportResult.UNKNOWN_DESTINATION;
        }
        TeleportDestination.Outcome outcome = AMUEvents.savedTeleportPre(key, player, pos.asDestination(), owner());
        if (outcome.denied()) {
            return TeleportResult.failed(outcome.reason());
        }
        TeleportPos target = TeleportPos.fromDestination(outcome.destination());
        return target == null
                ? TeleportResult.UNKNOWN_DESTINATION
                : teleporter.teleport(player, p -> Optional.of(target));
    }

    public Stream<Entry> entries() {
        return destinations.entrySet().stream().map(e -> new Entry(e.getKey(), e.getValue()));
    }

    public Set<String> names() {
        return destinations.keySet();
    }

    public int size() {
        return destinations.size();
    }

    public CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        destinations.forEach((name, pos) -> tag.put(name, pos.write()));
        return tag;
    }

    public void read(CompoundTag tag) {
        destinations.clear();
        for (String key : tag.keySet()) {
            destinations.put(key, TeleportPos.read(tag.getCompoundOrEmpty(key), owner()));
        }
    }

    protected int maxSize(ServerPlayer player) {
        return Integer.MAX_VALUE;
    }

    protected abstract void onChanged();

    @Nullable
    protected abstract UUID owner();

    public record Entry(String name, TeleportPos destination) {}

    public static final class TooManyDestinationsException extends RuntimeException {}

    public static final class HomeManager extends SavedTeleportManager {
        private final PlayerData data;

        public HomeManager(PlayerData data) {
            this.data = data;
        }

        @Override
        protected int maxSize(ServerPlayer player) {
            return AMUConfig.get().teleportation.home.max(player);
        }

        @Override
        protected void onChanged() {
            data.markDirty();
        }

        @Override
        protected UUID owner() {
            return data.uuid();
        }
    }

    public static final class WarpManager extends SavedTeleportManager {
        @Override
        protected void onChanged() {
            WorldData.markDirty();
        }

        @Override
        protected UUID owner() {
            return null;
        }
    }
}
