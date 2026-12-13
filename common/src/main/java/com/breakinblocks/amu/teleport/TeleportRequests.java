package com.breakinblocks.amu.teleport;

import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Translations;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class TeleportRequests {
    private static final Map<UUID, Request> REQUESTS = new LinkedHashMap<>();

    private TeleportRequests() {}

    public record Request(UUID id, UUID source, UUID target, boolean here, long created) {}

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
        return REQUESTS.values().stream()
                .filter(r -> r.source().equals(source) && r.target().equals(target))
                .findFirst();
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
                Component message = Translations.translatable("amu.tpa.expired").withStyle(ChatFormatting.GRAY);
                ServerPlayer source = server.getPlayerList().getPlayer(request.source());
                ServerPlayer target = server.getPlayerList().getPlayer(request.target());
                if (source != null) {
                    source.displayClientMessage(message, false);
                }
                if (target != null) {
                    target.displayClientMessage(message, false);
                }
                iterator.remove();
            }
        }
    }
}
