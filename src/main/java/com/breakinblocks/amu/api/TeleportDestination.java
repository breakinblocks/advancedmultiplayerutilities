package com.breakinblocks.amu.api;

import com.breakinblocks.amu.util.Coord;
import java.util.Objects;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;

public final class TeleportDestination {
    private final int dimension;
    private final Coord pos;

    @Nullable
    private final Float yRot;

    @Nullable
    private final Float xRot;

    @Nullable
    private final UUID playerId;

    public TeleportDestination(
            int dimension, Coord pos, @Nullable Float yRot, @Nullable Float xRot, @Nullable UUID playerId) {
        this.dimension = dimension;
        this.pos = pos;
        this.yRot = yRot;
        this.xRot = xRot;
        this.playerId = playerId;
    }

    public int dimension() {
        return dimension;
    }

    public Coord pos() {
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

    public TeleportDestination withPos(Coord newPos) {
        return new TeleportDestination(dimension, newPos, yRot, xRot, playerId);
    }

    public Outcome allow() {
        return new Outcome(this, new ChatComponentText(""), false);
    }

    public Outcome replace(TeleportDestination newDestination) {
        return new Outcome(newDestination, new ChatComponentText(""), false);
    }

    public Outcome deny(IChatComponent reason) {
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
        private final IChatComponent reason;
        private final boolean denied;

        public Outcome(TeleportDestination destination, IChatComponent reason, boolean denied) {
            this.destination = destination;
            this.reason = reason;
            this.denied = denied;
        }

        public TeleportDestination destination() {
            return destination;
        }

        public IChatComponent reason() {
            return reason;
        }

        public boolean denied() {
            return denied;
        }
    }
}
