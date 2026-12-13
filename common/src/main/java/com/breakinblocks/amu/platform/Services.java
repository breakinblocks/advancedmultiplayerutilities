package com.breakinblocks.amu.platform;

import com.breakinblocks.amu.AMU;
import java.util.ServiceLoader;

public final class Services {
    public static final PlatformService PLATFORM = load(PlatformService.class);
    public static final NetworkService NETWORK = load(NetworkService.class);
    public static final ItemTransferService ITEMS = load(ItemTransferService.class);
    public static final TeleportHookService TELEPORT_HOOK = load(TeleportHookService.class);

    private Services() {}

    private static <T> T load(Class<T> type) {
        T service = ServiceLoader.load(type)
                .findFirst()
                .orElseThrow(
                        () -> new IllegalStateException("No platform service implementation for " + type.getName()));
        AMU.LOGGER.debug("Loaded {} for service {}", service, type.getSimpleName());
        return service;
    }
}
