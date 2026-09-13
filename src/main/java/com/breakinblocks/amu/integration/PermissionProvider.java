package com.breakinblocks.amu.integration;

import net.minecraft.entity.player.EntityPlayerMP;

public interface PermissionProvider {
    default int getInt(EntityPlayerMP player, int def, String node) {
        return def;
    }

    default boolean getBool(EntityPlayerMP player, boolean def, String node) {
        return def;
    }
}
