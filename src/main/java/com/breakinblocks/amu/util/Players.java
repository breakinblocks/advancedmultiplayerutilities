package com.breakinblocks.amu.util;

import com.mojang.authlib.GameProfile;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class Players {
    private Players() {
    }

    @SuppressWarnings("unchecked")
    public static List<EntityPlayerMP> all(MinecraftServer server) {
        return new ArrayList<>((List<EntityPlayerMP>) server.getConfigurationManager().playerEntityList);
    }

    @Nullable
    public static EntityPlayerMP byUuid(MinecraftServer server, UUID uuid) {
        for (EntityPlayerMP player : all(server)) {
            if (player.getUniqueID().equals(uuid)) {
                return player;
            }
        }
        return null;
    }

    @Nullable
    public static EntityPlayerMP byName(MinecraftServer server, String name) {
        return server.getConfigurationManager().func_152612_a(name);
    }

    public static boolean isAdmin(EntityPlayerMP player) {
        return player.canCommandSenderUseCommand(2, "");
    }

    @Nullable
    public static GameProfile cachedProfile(MinecraftServer server, UUID uuid) {
        return server.func_152358_ax().func_152652_a(uuid);
    }

    @Nullable
    public static GameProfile cachedProfile(MinecraftServer server, String name) {
        return server.func_152358_ax().func_152655_a(name);
    }
}
