package com.breakinblocks.amu.integration;

import com.breakinblocks.amu.AMU;
import java.util.Optional;
import java.util.UUID;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import net.luckperms.api.query.QueryOptions;
import net.minecraft.server.level.ServerPlayer;

public final class LuckPermsPermissions implements PermissionProvider {
    LuckPermsPermissions() {}

    @Override
    public int getInt(ServerPlayer player, int def, String node) {
        return meta(player.getUUID(), node)
                .map(value -> {
                    try {
                        return Integer.parseInt(value);
                    } catch (NumberFormatException e) {
                        return def;
                    }
                })
                .orElse(def);
    }

    @Override
    public boolean getBool(ServerPlayer player, boolean def, String node) {
        return meta(player.getUUID(), node).map(Boolean::parseBoolean).orElse(def);
    }

    private static Optional<String> meta(UUID uuid, String key) {
        try {
            LuckPerms luckPerms = LuckPermsProvider.get();
            User user = luckPerms.getUserManager().getUser(uuid);
            if (user == null) {
                return Optional.empty();
            }
            Optional<QueryOptions> options = luckPerms.getContextManager().getQueryOptions(user);
            return options.map(o -> user.getCachedData().getMetaData(o).getMetaValue(key));
        } catch (IllegalStateException e) {
            AMU.LOGGER.debug("LuckPerms lookup failed for {}: {}", key, e.toString());
            return Optional.empty();
        }
    }
}
