package com.breakinblocks.amu.api;

import java.util.Objects;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;

public final class TeleportDestination {
    private final int dimension;
    private final BlockPos pos;

    @Nullable
    private final Float yRot;

    @Nullable
    private final Float xRot;

    @Nullable
    private final UUID playerId;

    public TeleportDestination(
            int dimension, BlockPos pos, @Nullable Float yRot, @Nullable Float xRot, @Nullable UUID playerId) {
        this.dimension = dimension;
        this.pos = pos.toImmutable();
        this.yRot = yRot;
        this.xRot = xRot;
        this.playerId = playerId;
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

    public TeleportDestination withPos(BlockPos newPos) {
        return new TeleportDestination(dimension, newPos, yRot, xRot, playerId);
    }

    public Outcome allow() {
        return new Outcome(this, new TextComponentString(""), false);
    }

    public Outcome replace(TeleportDestination newDestination) {
        return new Outcome(newDestination, new TextComponentString(""), false);
    }

    public Outcome deny(ITextComponent reason) {
        return new Outcome(this, reason, true);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TeleportDestination)) {
            return false;
        }
        TeleportDestination that = (TeleportDestination) other;
        return dimension == that.dimension
                && pos.equals(that.pos)
                && Objects.equals(yRot, that.yRot)
                && Objects.equals(xRot, that.xRot)
                && Objects.equals(playerId, that.playerId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(dimension, pos, yRot, xRot, playerId);
    }

    public static final class Outcome {
        private final TeleportDestination destination;
        private final ITextComponent reason;
        private final boolean denied;

        public Outcome(TeleportDestination destination, ITextComponent reason, boolean denied) {
            this.destination = destination;
            this.reason = reason;
            this.denied = denied;
        }

        public TeleportDestination destination() {
            return destination;
        }

        public ITextComponent reason() {
            return reason;
        }

        public boolean denied() {
            return denied;
        }
    }
}
