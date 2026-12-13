package com.breakinblocks.amu.data;

import com.breakinblocks.amu.api.AMUEvents;
import com.breakinblocks.amu.api.TeleportDestination;
import com.breakinblocks.amu.api.TeleportResult;
import com.breakinblocks.amu.teleport.DimensionFilter;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class TeleportPos {
    private final ResourceKey<Level> dimension;
    private final BlockPos pos;

    @Nullable
    private final Float yRot;

    @Nullable
    private final Float xRot;

    @Nullable
    private final UUID playerId;

    public TeleportPos(ResourceKey<Level> dimension, BlockPos pos) {
        this(dimension, pos, null, null, null);
    }

    public TeleportPos(ResourceKey<Level> dimension, BlockPos pos, @Nullable Float yRot, @Nullable Float xRot) {
        this(dimension, pos, yRot, xRot, null);
    }

    public TeleportPos(
            ResourceKey<Level> dimension,
            BlockPos pos,
            @Nullable Float yRot,
            @Nullable Float xRot,
            @Nullable UUID playerId) {
        this.dimension = dimension;
        this.pos = pos.immutable();
        this.yRot = yRot;
        this.xRot = xRot;
        this.playerId = playerId;
    }

    public static TeleportPos of(Entity entity) {
        UUID owner = entity instanceof Player player ? player.getUUID() : null;
        return new TeleportPos(
                entity.level().dimension(), entity.blockPosition(), entity.getYRot(), entity.getXRot(), owner);
    }

    public static TeleportPos read(CompoundTag tag, @Nullable UUID playerId) {
        Identifier dim = Identifier.tryParse(tag.getStringOr("dim", ""));
        ResourceKey<Level> key = dim == null ? Level.OVERWORLD : ResourceKey.create(Registries.DIMENSION, dim);
        BlockPos pos = new BlockPos(tag.getIntOr("x", 0), tag.getIntOr("y", 0), tag.getIntOr("z", 0));
        Float yaw = tag.getFloat("yaw").isPresent() ? tag.getFloatOr("yaw", 0.0F) : null;
        Float pitch = tag.getFloat("pitch").isPresent() ? tag.getFloatOr("pitch", 0.0F) : null;
        return new TeleportPos(key, pos, yaw, pitch, playerId);
    }

    public CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        tag.putString("dim", dimension.identifier().toString());
        tag.putInt("x", pos.getX());
        tag.putInt("y", pos.getY());
        tag.putInt("z", pos.getZ());
        if (yRot != null) {
            tag.putFloat("yaw", yRot);
        }
        if (xRot != null) {
            tag.putFloat("pitch", xRot);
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
                destination.yRot().orElse(null),
                destination.xRot().orElse(null),
                destination.playerId());
    }

    public TeleportDestination asDestination() {
        return new TeleportDestination(dimension, pos, Optional.ofNullable(yRot), Optional.ofNullable(xRot), playerId);
    }

    public ResourceKey<Level> dimension() {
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

    public TeleportPos safeFor(ServerPlayer player) {
        ServerLevel level = player.level().getServer().getLevel(dimension);
        if (level == null) {
            return this;
        }
        return findSafe(level, Direction.NORTH, Direction.WEST)
                .or(() -> findSafe(level, Direction.SOUTH, Direction.EAST))
                .orElse(this);
    }

    private Optional<TeleportPos> findSafe(ServerLevel level, Direction first, Direction second) {
        for (BlockPos column : BlockPos.spiralAround(pos, 16, first, second)) {
            for (int offset = 0; offset <= 3; offset++) {
                TeleportPos candidate = checkColumn(level, column, offset);
                if (candidate != null) {
                    return Optional.of(candidate);
                }
            }
            for (int offset = -1; offset >= -3; offset--) {
                TeleportPos candidate = checkColumn(level, column, offset);
                if (candidate != null) {
                    return Optional.of(candidate);
                }
            }
        }
        return Optional.empty();
    }

    @Nullable
    private TeleportPos checkColumn(ServerLevel level, BlockPos column, int offset) {
        BlockPos feet = column.relative(Direction.Axis.Y, offset);
        BlockPos head = feet.above();
        boolean clear = !level.getBlockState(feet).isSuffocating(level, feet)
                && !level.getBlockState(head).isSuffocating(level, head);
        return clear ? new TeleportPos(dimension, feet.immutable(), yRot, xRot, playerId) : null;
    }

    public TeleportResult checkDimensionBlacklists(Player player) {
        if (!DimensionFilter.isAllowedTo(dimension)) {
            return TeleportResult.NOT_TO_HERE;
        }
        if (!DimensionFilter.isAllowedFrom(player.level().dimension())) {
            return TeleportResult.NOT_FROM_HERE;
        }
        return TeleportResult.SUCCESS;
    }

    public TeleportResult teleport(ServerPlayer player) {
        TeleportDestination original = asDestination();
        TeleportDestination.Outcome outcome = AMUEvents.teleportImmediate(player, original);
        if (outcome.denied()) {
            return TeleportResult.failed(outcome.reason());
        }
        TeleportPos target = outcome.destination().equals(original) ? this : fromDestination(outcome.destination());
        return target.move(player);
    }

    private TeleportResult move(ServerPlayer player) {
        ServerLevel level = player.level().getServer().getLevel(dimension);
        if (level == null) {
            return TeleportResult.DIMENSION_NOT_FOUND;
        }
        int xpLevel = player.experienceLevel;
        float yaw = yRot == null ? player.getYRot() : yRot;
        float pitch = xRot == null ? player.getXRot() : xRot;
        if (!player.teleportTo(
                level, pos.getX() + 0.5D, pos.getY() + 0.1D, pos.getZ() + 0.5D, Set.of(), yaw, pitch, false)) {
            return TeleportResult.PREVENTED;
        }
        player.setExperienceLevels(xpLevel);
        player.setDeltaMovement(Vec3.ZERO);
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
        return TeleportResult.SUCCESS;
    }

    public String distanceString(TeleportPos origin) {
        if (origin.dimension.equals(dimension)) {
            double dx = pos.getX() - origin.pos.getX();
            double dz = pos.getZ() - origin.pos.getZ();
            return (int) Math.sqrt(dx * dx + dz * dz) + "m";
        }
        return dimensionLabel();
    }

    public String dimensionLabel() {
        Identifier id = dimension.identifier();
        if (id.getNamespace().equals("minecraft")) {
            return switch (id.getPath()) {
                case "overworld" -> "Overworld";
                case "the_nether" -> "The Nether";
                case "the_end" -> "The End";
                default -> id.getPath();
            };
        }
        return id.getPath() + " [" + id.getNamespace() + "]";
    }

    public String posAsString() {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }

    @Override
    public String toString() {
        return dimension.identifier() + " " + posAsString();
    }
}
