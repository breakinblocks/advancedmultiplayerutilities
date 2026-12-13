package com.breakinblocks.amu.util;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

public final class BlockUtil {
    private static final int[][] DIRECTIONS = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};

    private BlockUtil() {}

    @Nullable
    public static MovingObjectPosition focusedBlock(EntityPlayerMP player, double maxDistance) {
        Vec3 eyes = Vec3.createVectorHelper(player.posX, player.posY + player.getEyeHeight(), player.posZ);
        Vec3 look = player.getLook(1.0F);
        Vec3 end = Vec3.createVectorHelper(
                eyes.xCoord + look.xCoord * maxDistance,
                eyes.yCoord + look.yCoord * maxDistance,
                eyes.zCoord + look.zCoord * maxDistance);
        MovingObjectPosition hit = player.worldObj.rayTraceBlocks(eyes, end, false);
        return hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK ? hit : null;
    }

    public static boolean blocksMovement(World world, Coord pos) {
        Block block = world.getBlock(pos.x(), pos.y(), pos.z());
        return block.getMaterial().blocksMovement();
    }

    public static List<Coord> spiral(Coord center, int radius, boolean clockwise) {
        List<Coord> result = new ArrayList<>();
        result.add(center);
        int x = center.x();
        int z = center.z();
        int length = 1;
        int direction = clockwise ? 0 : 2;
        while (length <= radius * 2) {
            for (int pass = 0; pass < 2; pass++) {
                int[] step = DIRECTIONS[direction % 4];
                for (int i = 0; i < length; i++) {
                    x += step[0];
                    z += step[1];
                    result.add(new Coord(x, center.y(), z));
                }
                direction++;
            }
            length++;
        }
        return result;
    }
}
