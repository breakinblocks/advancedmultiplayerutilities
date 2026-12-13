package com.breakinblocks.amu.commands;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.config.AMUConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.permissions.Permissions;
import org.jetbrains.annotations.Nullable;

public final class CommandPermissions {
    public static final PermissionCheck.Require LIST_OTHER_HOMES = require("listhomes/others");
    public static final PermissionCheck.Require RTP_CUSTOM_MAX = require("rtp/custom_max");
    public static final PermissionCheck.Require RTP_CUSTOM_MIN_MAX = require("rtp/custom_min_max");
    public static final PermissionCheck.Require RTP_OTHER_DIMENSION = require("rtp/other_dimension");

    private CommandPermissions() {
    }

    private static PermissionCheck.Require require(String name) {
        return new PermissionCheck.Require(Permission.Atom.create(AMU.id(name)));
    }

    // Parsing and tab completion only carry a PermissionSet. Bind AMU's player-specific
    // checks while the original server and player are still available.
    public static PermissionSet forCommands(PermissionSet base, MinecraftServer server, @Nullable ServerPlayer player) {
        return permission -> {
            if (LIST_OTHER_HOMES.permission().equals(permission)) {
                return server.isSingleplayer() || base.hasPermission(Permissions.COMMANDS_GAMEMASTER);
            }
            if (RTP_CUSTOM_MAX.permission().equals(permission)) {
                return player != null && AMUConfig.get().teleportation.rtp.customMax(player);
            }
            if (RTP_CUSTOM_MIN_MAX.permission().equals(permission)) {
                return player != null && AMUConfig.get().teleportation.rtp.customMinMax(player);
            }
            if (RTP_OTHER_DIMENSION.permission().equals(permission)) {
                return player != null && AMUConfig.get().teleportation.rtp.otherDimension(player);
            }
            return base.hasPermission(permission);
        };
    }
}
