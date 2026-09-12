package com.breakinblocks.amu.integration;

import net.minecraft.server.level.ServerPlayer;

public interface PermissionProvider {
    default int getInt(ServerPlayer player, int def, String node) {
        return def;
    }

    default boolean getBool(ServerPlayer player, boolean def, String node) {
        return def;
    }
}
