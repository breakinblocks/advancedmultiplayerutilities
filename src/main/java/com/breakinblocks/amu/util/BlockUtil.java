package com.breakinblocks.amu.util;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public final class BlockUtil {
    private BlockUtil() {
    }

    @Nullable
    public static RayTraceResult focusedBlock(EntityPlayerMP player, double maxDistance) {
        Vec3d eyes = player.getPositionEyes(1.0F);
        Vec3d end = eyes.add(player.getLook(1.0F).scale(maxDistance));
        RayTraceResult hit = player.world.rayTraceBlocks(eyes, end, false, false, true);
        return hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK ? hit : null;
    }

    public static List<BlockPos> spiral(BlockPos center, int radius, EnumFacing first, EnumFacing second) {
        List<BlockPos> result = new ArrayList<>();
        result.add(center);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(center);
        EnumFacing[] order = {first, second, first.getOpposite(), second.getOpposite()};
        int length = 1;
        int direction = 0;
        while (length <= radius * 2) {
            for (int pass = 0; pass < 2; pass++) {
                EnumFacing facing = order[direction % 4];
                for (int step = 0; step < length; step++) {
                    pos.move(facing);
                    result.add(pos.toImmutable());
                }
                direction++;
            }
            length++;
        }
        return result;
    }
}
