package com.breakinblocks.amu.util;

import net.minecraft.entity.Entity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;

public final class Coord {
    private final int x;
    private final int y;
    private final int z;

    public Coord(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public static Coord of(Entity entity) {
        return new Coord(
                MathHelper.floor_double(entity.posX),
                MathHelper.floor_double(entity.posY),
                MathHelper.floor_double(entity.posZ));
    }

    public static Coord of(ChunkCoordinates coordinates) {
        return new Coord(coordinates.posX, coordinates.posY, coordinates.posZ);
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }

    public int z() {
        return z;
    }

    public Coord up() {
        return new Coord(x, y + 1, z);
    }

    public Coord down() {
        return new Coord(x, y - 1, z);
    }

    public Coord offset(int dx, int dy, int dz) {
        return new Coord(x + dx, y + dy, z + dz);
    }

    public Coord withY(int newY) {
        return new Coord(x, newY, z);
    }

    public double distanceSq(Coord other) {
        double dx = x - other.x;
        double dy = y - other.y;
        double dz = z - other.z;
        return dx * dx + dy * dy + dz * dz;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Coord)) {
            return false;
        }
        Coord that = (Coord) other;
        return x == that.x && y == that.y && z == that.z;
    }

    @Override
    public int hashCode() {
        return (y + z * 31) * 31 + x;
    }

    @Override
    public String toString() {
        return x + " " + y + " " + z;
    }
}
