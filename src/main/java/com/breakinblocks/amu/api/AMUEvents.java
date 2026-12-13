package com.breakinblocks.amu.api;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.WorldServer;

public final class AMUEvents {
    public static final Listeners<RtpCandidate> RTP_CANDIDATE = new Listeners<>();
    public static final Listeners<Teleport> TELEPORT = new Listeners<>();
    public static final Listeners<TeleportImmediate> TELEPORT_IMMEDIATE = new Listeners<>();
    public static final Listeners<SavedTeleportAdded> SAVED_TELEPORT_ADDED = new Listeners<>();
    public static final Listeners<SavedTeleportDeleted> SAVED_TELEPORT_DELETED = new Listeners<>();
    public static final Listeners<SavedTeleportPre> SAVED_TELEPORT_PRE = new Listeners<>();

    private AMUEvents() {}

    @FunctionalInterface
    public interface RtpCandidate {
        boolean allow(WorldServer world, EntityPlayerMP player, BlockPos candidate, int attempt);
    }

    @FunctionalInterface
    public interface Teleport {
        Optional<ITextComponent> denyReason(EntityPlayerMP player);
    }

    @FunctionalInterface
    public interface TeleportImmediate {
        Optional<TeleportDestination.Outcome> onTeleport(EntityPlayerMP player, TeleportDestination destination);
    }

    @FunctionalInterface
    public interface SavedTeleportAdded {
        void onAdded(String name, TeleportDestination destination, EntityPlayerMP actor, @Nullable UUID owner);
    }

    @FunctionalInterface
    public interface SavedTeleportDeleted {
        void onDeleted(String name, TeleportDestination destination, @Nullable UUID owner);
    }

    @FunctionalInterface
    public interface SavedTeleportPre {
        Optional<TeleportDestination.Outcome> onTeleport(
                String name, EntityPlayerMP player, TeleportDestination destination, @Nullable UUID owner);
    }

    public static final class Listeners<T> {
        private final List<T> listeners = new CopyOnWriteArrayList<>();

        public void register(T listener) {
            listeners.add(listener);
        }

        public void unregister(T listener) {
            listeners.remove(listener);
        }

        public List<T> all() {
            return listeners;
        }
    }

    public static boolean allowRtpCandidate(WorldServer world, EntityPlayerMP player, BlockPos candidate, int attempt) {
        for (RtpCandidate listener : RTP_CANDIDATE.all()) {
            if (!listener.allow(world, player, candidate, attempt)) {
                return false;
            }
        }
        return true;
    }

    public static Optional<ITextComponent> teleportDenied(EntityPlayerMP player) {
        for (Teleport listener : TELEPORT.all()) {
            Optional<ITextComponent> reason = listener.denyReason(player);
            if (reason.isPresent()) {
                return reason;
            }
        }
        return Optional.empty();
    }

    public static TeleportDestination.Outcome teleportImmediate(
            EntityPlayerMP player, TeleportDestination destination) {
        TeleportDestination current = destination;
        for (TeleportImmediate listener : TELEPORT_IMMEDIATE.all()) {
            Optional<TeleportDestination.Outcome> outcome = listener.onTeleport(player, current);
            if (outcome.isPresent()) {
                if (outcome.get().denied()) {
                    return outcome.get();
                }
                current = outcome.get().destination();
            }
        }
        return current.allow();
    }

    public static void savedTeleportAdded(
            String name, TeleportDestination destination, EntityPlayerMP actor, @Nullable UUID owner) {
        for (SavedTeleportAdded listener : SAVED_TELEPORT_ADDED.all()) {
            listener.onAdded(name, destination, actor, owner);
        }
    }

    public static void savedTeleportDeleted(String name, TeleportDestination destination, @Nullable UUID owner) {
        for (SavedTeleportDeleted listener : SAVED_TELEPORT_DELETED.all()) {
            listener.onDeleted(name, destination, owner);
        }
    }

    public static TeleportDestination.Outcome savedTeleportPre(
            String name, EntityPlayerMP player, TeleportDestination destination, @Nullable UUID owner) {
        TeleportDestination current = destination;
        for (SavedTeleportPre listener : SAVED_TELEPORT_PRE.all()) {
            Optional<TeleportDestination.Outcome> outcome = listener.onTeleport(name, player, current, owner);
            if (outcome.isPresent()) {
                if (outcome.get().denied()) {
                    return outcome.get();
                }
                current = outcome.get().destination();
            }
        }
        return current.allow();
    }
}
