package com.breakinblocks.amu.integration;

import net.minecraft.entity.player.EntityPlayerMP;

public final class Permissions {
    private static PermissionProvider provider = new PermissionProvider() {
    };

    private Permissions() {
    }

    public static void setProvider(PermissionProvider newProvider) {
        provider = newProvider;
    }

    public static int getInt(EntityPlayerMP player, int def, String node) {
        return Math.max(0, provider.getInt(player, def, node));
    }

    public static boolean getBool(EntityPlayerMP player, boolean def, String node) {
        return provider.getBool(player, def, node);
    }
}
