package com.breakinblocks.amu.integration;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.platform.Services;
import net.minecraft.server.level.ServerPlayer;

public final class Permissions {
    private static PermissionProvider provider;

    private Permissions() {
    }

    private static PermissionProvider provider() {
        if (provider == null) {
            provider = resolve();
        }
        return provider;
    }

    private static PermissionProvider resolve() {
        if (Services.PLATFORM.isModLoaded("ftbranks")) {
            AMU.LOGGER.info("Using FTB Ranks for permission values");
            return new FTBRanksPermissions();
        }
        if (Services.PLATFORM.isModLoaded("luckperms")) {
            AMU.LOGGER.info("Using LuckPerms for permission values");
            return new LuckPermsPermissions();
        }
        return new PermissionProvider() {
        };
    }

    public static int getInt(ServerPlayer player, int def, String node) {
        return Math.max(0, provider().getInt(player, def, node));
    }

    public static boolean getBool(ServerPlayer player, boolean def, String node) {
        return provider().getBool(player, def, node);
    }
}
