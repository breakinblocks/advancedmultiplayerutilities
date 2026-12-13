package com.breakinblocks.amu.util;

import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Teleporter;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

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
        switch (name) {
            case "overworld":
                return 0;
            case "nether":
            case "the_nether":
                return -1;
            case "end":
            case "the_end":
                return 1;
            default:
                break;
        }
        for (Integer id : DimensionManager.getStaticDimensionIDs()) {
            WorldServer world = DimensionManager.getWorld(id);
            if (world != null && normalise(world.provider.getDimensionName()).equals(name)) {
                return id;
            }
        }
        return null;
    }

    private static String normalise(String dimensionName) {
        return dimensionName.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    public static String name(int dimension) {
        WorldServer world =
                DimensionManager.isDimensionRegistered(dimension) ? DimensionManager.getWorld(dimension) : null;
        if (world == null) {
            return Integer.toString(dimension);
        }
        return normalise(world.provider.getDimensionName());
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
        return server.worldServerForDimension(dimension);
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
            WorldServer target = player.mcServer.worldServerForDimension(dimension);
            player.mcServer
                    .getConfigurationManager()
                    .transferPlayerToDimension(player, dimension, new Teleporter(target) {
                        @Override
                        public void placeInPortal(
                                Entity entity, double entityX, double entityY, double entityZ, float entityYaw) {
                            entity.setLocationAndAngles(x, y, z, yaw, pitch);
                        }

                        @Override
                        public boolean placeInExistingPortal(
                                Entity entity, double entityX, double entityY, double entityZ, float entityYaw) {
                            return true;
                        }

                        @Override
                        public boolean makePortal(Entity entity) {
                            return true;
                        }

                        @Override
                        public void removeStalePortalLocations(long worldTime) {}
                    });
        }
        player.playerNetServerHandler.setPlayerLocation(x, y, z, yaw, pitch);
    }

    @Nullable
    public static WorldProvider provider(int dimension) {
        WorldServer world =
                DimensionManager.isDimensionRegistered(dimension) ? DimensionManager.getWorld(dimension) : null;
        return world == null ? null : world.provider;
    }
}
