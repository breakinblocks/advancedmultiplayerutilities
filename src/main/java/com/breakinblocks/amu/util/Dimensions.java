package com.breakinblocks.amu.util;

import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ITeleporter;

public final class Dimensions {
    private Dimensions() {}

    @Nullable
    public static Integer parse(String text) {
        if (text == null) {
            return null;
        }
        String value = text.trim().toLowerCase(Locale.ROOT);
        if (value.isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
        }
        String name = value.contains(":") ? value.substring(value.indexOf(':') + 1) : value;
        for (DimensionType type : DimensionType.values()) {
            if (type.getName().equalsIgnoreCase(name)
                    || type.getName().replace(' ', '_').equalsIgnoreCase(name)) {
                return type.getId();
            }
        }
        for (Integer id : DimensionManager.getStaticDimensionIDs()) {
            DimensionType type = DimensionManager.getProviderType(id);
            if (type != null
                    && (type.getName().equalsIgnoreCase(name)
                            || type.getName().replace(' ', '_').equalsIgnoreCase(name))) {
                return id;
            }
        }
        return null;
    }

    public static String name(int dimension) {
        DimensionType type =
                DimensionManager.isDimensionRegistered(dimension) ? DimensionManager.getProviderType(dimension) : null;
        if (type == null) {
            return Integer.toString(dimension);
        }
        return type.getName().replace(' ', '_');
    }

    public static String label(int dimension) {
        switch (dimension) {
            case 0:
                return "Overworld";
            case -1:
                return "The Nether";
            case 1:
                return "The End";
            default:
                return name(dimension) + " [" + dimension + "]";
        }
    }

    @Nullable
    public static WorldServer world(MinecraftServer server, int dimension) {
        if (!DimensionManager.isDimensionRegistered(dimension)) {
            return null;
        }
        return server.getWorld(dimension);
    }

    public static void teleport(
            EntityPlayerMP player,
            int dimension,
            final double x,
            final double y,
            final double z,
            final float yaw,
            final float pitch) {
        if (player.dimension != dimension) {
            player.changeDimension(dimension, new ITeleporter() {
                @Override
                public void placeEntity(World world, Entity entity, float entityYaw) {
                    entity.setLocationAndAngles(x, y, z, yaw, pitch);
                }
            });
        }
        player.connection.setPlayerLocation(x, y, z, yaw, pitch);
    }
}
