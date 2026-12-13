package com.breakinblocks.amu.data;

import com.breakinblocks.amu.api.AMUEvents;
import com.breakinblocks.amu.api.TeleportDestination;
import com.breakinblocks.amu.api.TeleportResult;
import com.breakinblocks.amu.teleport.DimensionFilter;
import com.breakinblocks.amu.util.BlockUtil;
import com.breakinblocks.amu.util.Dimensions;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.SPacketEntityVelocity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.Constants;

public final class TeleportPos {
    private final int dimension;
    private final BlockPos pos;

    @Nullable
    private final Float yRot;

    @Nullable
    private final Float xRot;

    @Nullable
    private final UUID playerId;

    public TeleportPos(int dimension, BlockPos pos) {
        this(dimension, pos, null, null, null);
    }

    public TeleportPos(int dimension, BlockPos pos, @Nullable Float yRot, @Nullable Float xRot) {
        this(dimension, pos, yRot, xRot, null);
    }

    public TeleportPos(
            int dimension, BlockPos pos, @Nullable Float yRot, @Nullable Float xRot, @Nullable UUID playerId) {
        this.dimension = dimension;
        this.pos = pos.toImmutable();
        this.yRot = yRot;
        this.xRot = xRot;
        this.playerId = playerId;
    }

    public static TeleportPos of(Entity entity) {
        UUID owner = entity instanceof EntityPlayer ? entity.getUniqueID() : null;
        return new TeleportPos(entity.dimension, entity.getPosition(), entity.rotationYaw, entity.rotationPitch, owner);
    }

    public static TeleportPos read(NBTTagCompound tag, @Nullable UUID playerId) {
        int dim = tag.hasKey("dim", Constants.NBT.TAG_INT) ? tag.getInteger("dim") : 0;
        BlockPos pos = new BlockPos(tag.getInteger("x"), tag.getInteger("y"), tag.getInteger("z"));
        Float yaw = tag.hasKey("yaw", Constants.NBT.TAG_FLOAT) ? tag.getFloat("yaw") : null;
        Float pitch = tag.hasKey("pitch", Constants.NBT.TAG_FLOAT) ? tag.getFloat("pitch") : null;
        return new TeleportPos(dim, pos, yaw, pitch, playerId);
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("dim", dimension);
        tag.setInteger("x", pos.getX());
        tag.setInteger("y", pos.getY());
        tag.setInteger("z", pos.getZ());
        if (yRot != null) {
            tag.setFloat("yaw", yRot);
        }
        if (xRot != null) {
            tag.setFloat("pitch", xRot);
        }
        return tag;
    }

    @Nullable
    public static TeleportPos fromDestination(@Nullable TeleportDestination destination) {
        if (destination == null) {
            return null;
        }
        return new TeleportPos(
                destination.dimension(),
                destination.pos(),
                destination.yRot(),
                destination.xRot(),
                destination.playerId());
    }

    public TeleportDestination asDestination() {
        return new TeleportDestination(dimension, pos, yRot, xRot, playerId);
    }

    public int dimension() {
        return dimension;
    }

    public BlockPos pos() {
        return pos;
    }

    @Nullable
    public Float yRot() {
        return yRot;
    }

    @Nullable
    public Float xRot() {
        return xRot;
    }

    @Nullable
    public UUID playerId() {
        return playerId;
    }

    public TeleportPos withPos(BlockPos newPos) {
        return new TeleportPos(dimension, newPos, yRot, xRot, playerId);
    }

    public TeleportPos safeFor(EntityPlayerMP player) {
        WorldServer world = Dimensions.world(player.getServer(), dimension);
        if (world == null) {
            return this;
        }
        TeleportPos found = findSafe(world, EnumFacing.NORTH, EnumFacing.WEST);
        if (found == null) {
            found = findSafe(world, EnumFacing.SOUTH, EnumFacing.EAST);
        }
        return found == null ? this : found;
    }

    @Nullable
    private TeleportPos findSafe(WorldServer world, EnumFacing first, EnumFacing second) {
        for (BlockPos column : BlockUtil.spiral(pos, 16, first, second)) {
            for (int offset = 0; offset <= 3; offset++) {
                TeleportPos candidate = checkColumn(world, column, offset);
                if (candidate != null) {
                    return candidate;
                }
            }
            for (int offset = -1; offset >= -3; offset--) {
                TeleportPos candidate = checkColumn(world, column, offset);
                if (candidate != null) {
                    return candidate;
                }
            }
        }
        return null;
    }

    @Nullable
    private TeleportPos checkColumn(WorldServer world, BlockPos column, int offset) {
        BlockPos feet = column.up(offset);
        BlockPos head = feet.up();
        boolean clear = !world.getBlockState(feet).causesSuffocation()
                && !world.getBlockState(head).causesSuffocation();
        return clear ? new TeleportPos(dimension, feet, yRot, xRot, playerId) : null;
    }

    public TeleportResult checkDimensionBlacklists(EntityPlayer player) {
        if (!DimensionFilter.isAllowedTo(dimension)) {
            return TeleportResult.NOT_TO_HERE;
        }
        if (!DimensionFilter.isAllowedFrom(player.dimension)) {
            return TeleportResult.NOT_FROM_HERE;
        }
        return TeleportResult.SUCCESS;
    }

    public TeleportResult teleport(EntityPlayerMP player) {
        TeleportDestination original = asDestination();
        TeleportDestination.Outcome outcome = AMUEvents.teleportImmediate(player, original);
        if (outcome.denied()) {
            return TeleportResult.failed(outcome.reason());
        }
        TeleportPos target = outcome.destination().equals(original) ? this : fromDestination(outcome.destination());
        return target.move(player);
    }

    private TeleportResult move(EntityPlayerMP player) {
        WorldServer world = Dimensions.world(player.getServer(), dimension);
        if (world == null) {
            return TeleportResult.DIMENSION_NOT_FOUND;
        }
        int xpLevel = player.experienceLevel;
        float yaw = yRot == null ? player.rotationYaw : yRot;
        float pitch = xRot == null ? player.rotationPitch : xRot;
        Dimensions.teleport(player, dimension, pos.getX() + 0.5D, pos.getY() + 0.1D, pos.getZ() + 0.5D, yaw, pitch);
        if (player.experienceLevel != xpLevel) {
            player.addExperienceLevel(xpLevel - player.experienceLevel);
        }
        player.motionX = 0.0D;
        player.motionY = 0.0D;
        player.motionZ = 0.0D;
        player.connection.sendPacket(new SPacketEntityVelocity(player));
        return TeleportResult.SUCCESS;
    }

    public String distanceString(TeleportPos origin) {
        if (origin.dimension == dimension) {
            double dx = pos.getX() - origin.pos.getX();
            double dz = pos.getZ() - origin.pos.getZ();
            return (int) Math.sqrt(dx * dx + dz * dz) + "m";
        }
        return dimensionLabel();
    }

    public String dimensionLabel() {
        return Dimensions.label(dimension);
    }

    public String posAsString() {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }

    @Override
    public String toString() {
        return dimension + " " + posAsString();
    }
}
