package com.breakinblocks.amu.data;

import com.breakinblocks.amu.api.AMUEvents;
import com.breakinblocks.amu.api.TeleportDestination;
import com.breakinblocks.amu.api.TeleportResult;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.teleport.Teleporter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;

public abstract class SavedTeleportManager {
    private final Map<String, TeleportPos> destinations = new LinkedHashMap<>();

    public void add(String name, TeleportPos destination, EntityPlayerMP actor) {
        String key = name.toLowerCase(Locale.ROOT);
        if (destinations.size() >= maxSize(actor) && !destinations.containsKey(key)) {
            throw new TooManyDestinationsException();
        }
        destinations.put(key, destination);
        AMUEvents.savedTeleportAdded(key, destination.asDestination(), actor, owner());
        onChanged();
    }

    public boolean delete(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        TeleportPos removed = destinations.remove(key);
        if (removed == null) {
            return false;
        }
        AMUEvents.savedTeleportDeleted(key, removed.asDestination(), owner());
        onChanged();
        return true;
    }

    public Optional<TeleportPos> get(String name) {
        return Optional.ofNullable(destinations.get(name.toLowerCase(Locale.ROOT)));
    }

    public TeleportResult teleportTo(String name, EntityPlayerMP player, Teleporter teleporter) {
        String key = name.toLowerCase(Locale.ROOT);
        TeleportPos pos = destinations.get(key);
        if (pos == null) {
            return TeleportResult.UNKNOWN_DESTINATION;
        }
        TeleportDestination.Outcome outcome = AMUEvents.savedTeleportPre(key, player, pos.asDestination(), owner());
        if (outcome.denied()) {
            return TeleportResult.failed(outcome.reason());
        }
        final TeleportPos target = TeleportPos.fromDestination(outcome.destination());
        return target == null
                ? TeleportResult.UNKNOWN_DESTINATION
                : teleporter.teleport(player, p -> Optional.of(target));
    }

    public List<Entry> entries() {
        List<Entry> result = new ArrayList<>();
        for (Map.Entry<String, TeleportPos> entry : destinations.entrySet()) {
            result.add(new Entry(entry.getKey(), entry.getValue()));
        }
        return result;
    }

    public Set<String> names() {
        return destinations.keySet();
    }

    public int size() {
        return destinations.size();
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        for (Map.Entry<String, TeleportPos> entry : destinations.entrySet()) {
            tag.setTag(entry.getKey(), entry.getValue().write());
        }
        return tag;
    }

    public void read(NBTTagCompound tag) {
        destinations.clear();
        for (Object keyObject : tag.func_150296_c()) {
            String key = (String) keyObject;
            destinations.put(key, TeleportPos.read(tag.getCompoundTag(key), owner()));
        }
    }

    protected int maxSize(EntityPlayerMP player) {
        return Integer.MAX_VALUE;
    }

    protected abstract void onChanged();

    @Nullable
    protected abstract UUID owner();

    public static final class Entry {
        private final String name;
        private final TeleportPos destination;

        public Entry(String name, TeleportPos destination) {
            this.name = name;
            this.destination = destination;
        }

        public String name() {
            return name;
        }

        public TeleportPos destination() {
            return destination;
        }
    }

    public static final class TooManyDestinationsException extends RuntimeException {}

    public static final class HomeManager extends SavedTeleportManager {
        private final PlayerData data;

        public HomeManager(PlayerData data) {
            this.data = data;
        }

        @Override
        protected int maxSize(EntityPlayerMP player) {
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
