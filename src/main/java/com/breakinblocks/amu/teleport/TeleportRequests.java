package com.breakinblocks.amu.teleport;

import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;

import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class TeleportRequests {
    private static final Map<UUID, Request> REQUESTS = new LinkedHashMap<>();

    private TeleportRequests() {
    }

    public static final class Request {
        private final UUID id;
        private final UUID source;
        private final UUID target;
        private final boolean here;
        private final long created;

        Request(UUID id, UUID source, UUID target, boolean here, long created) {
            this.id = id;
            this.source = source;
            this.target = target;
            this.here = here;
            this.created = created;
        }

        public UUID id() {
            return id;
        }

        public UUID source() {
            return source;
        }

        public UUID target() {
            return target;
        }

        public boolean here() {
            return here;
        }

        public long created() {
            return created;
        }
    }

    public static Request create(UUID source, UUID target, boolean here) {
        return create(source, target, here, System.currentTimeMillis());
    }

    public static Request create(UUID source, UUID target, boolean here, long created) {
        Request request = new Request(UUID.randomUUID(), source, target, here, created);
        REQUESTS.put(request.id(), request);
        return request;
    }

    public static Optional<Request> get(UUID id) {
        return Optional.ofNullable(REQUESTS.get(id));
    }

    public static Optional<Request> find(UUID source, UUID target) {
        for (Request request : REQUESTS.values()) {
            if (request.source().equals(source) && request.target().equals(target)) {
                return Optional.of(request);
            }
        }
        return Optional.empty();
    }

    public static void remove(UUID id) {
        REQUESTS.remove(id);
    }

    public static Collection<Request> all() {
        return Collections.unmodifiableCollection(REQUESTS.values());
    }

    public static void clear() {
        REQUESTS.clear();
    }

    public static void tick(MinecraftServer server) {
        if (REQUESTS.isEmpty()) {
            return;
        }
        long timeout = AMUConfig.get().teleportation.tpa.requestTimeout * 1000L;
        long now = System.currentTimeMillis();
        Iterator<Request> iterator = REQUESTS.values().iterator();
        while (iterator.hasNext()) {
            Request request = iterator.next();
            if (now > request.created() + timeout) {
                ITextComponent message = Text.color(Translations.translatable("amu.tpa.expired"), TextFormatting.GRAY);
                EntityPlayerMP source = server.getPlayerList().getPlayerByUUID(request.source());
                EntityPlayerMP target = server.getPlayerList().getPlayerByUUID(request.target());
                if (source != null) {
                    source.sendMessage(message.createCopy());
                }
                if (target != null) {
                    target.sendMessage(message.createCopy());
                }
                iterator.remove();
            }
        }
    }
}
