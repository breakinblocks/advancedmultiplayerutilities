package com.breakinblocks.amu.integration;

import com.breakinblocks.amu.AMU;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.OptionalInt;

public final class FTBRanksPermissions implements PermissionProvider {
    private final Method getPermissionValue;
    private final Method asInteger;
    private final Method asBoolean;

    FTBRanksPermissions(Method getPermissionValue, Method asInteger, Method asBoolean) {
        this.getPermissionValue = getPermissionValue;
        this.asInteger = asInteger;
        this.asBoolean = asBoolean;
    }

    FTBRanksPermissions() {
        Method value = null;
        Method integer = null;
        Method bool = null;
        try {
            Class<?> api = Class.forName("dev.ftb.mods.ftbranks.api.FTBRanksAPI");
            value = api.getMethod("getPermissionValue", ServerPlayer.class, String.class);
            Class<?> permissionValue = Class.forName("dev.ftb.mods.ftbranks.api.PermissionValue");
            integer = permissionValue.getMethod("asInteger");
            bool = permissionValue.getMethod("asBoolean");
        } catch (ReflectiveOperationException e) {
            AMU.LOGGER.error("FTB Ranks is present but its API could not be resolved: {}", e.toString());
        }
        getPermissionValue = value;
        asInteger = integer;
        asBoolean = bool;
    }

    @Override
    public int getInt(ServerPlayer player, int def, String node) {
        Optional<?> value = lookup(player, node, asInteger);
        return value.map(v -> (Integer) v).orElse(def);
    }

    @Override
    public boolean getBool(ServerPlayer player, boolean def, String node) {
        Optional<?> value = lookup(player, node, asBoolean);
        return value.map(v -> (Boolean) v).orElse(def);
    }

    private Optional<?> lookup(ServerPlayer player, String node, Method converter) {
        if (getPermissionValue == null || converter == null) {
            return Optional.empty();
        }
        try {
            Object permissionValue = getPermissionValue.invoke(null, player, node);
            Object result = converter.invoke(permissionValue);
            if (result instanceof OptionalInt integer) {
                return integer.isPresent() ? Optional.of(integer.getAsInt()) : Optional.empty();
            }
            return result instanceof Optional<?> optional ? optional : Optional.empty();
        } catch (ReflectiveOperationException | RuntimeException e) {
            AMU.LOGGER.debug("FTB Ranks lookup failed for {}: {}", node, e.toString());
            return Optional.empty();
        }
    }
}
