package com.breakinblocks.amu.api;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public record TeleportDestination(
        ResourceKey<Level> dimension,
        BlockPos pos,
        Optional<Float> yRot,
        Optional<Float> xRot,
        @Nullable UUID playerId) {
    public TeleportDestination withPos(BlockPos newPos) {
        return new TeleportDestination(dimension, newPos, yRot, xRot, playerId);
    }

    public Outcome allow() {
        return new Outcome(this, new TextComponent(""), false);
    }

    public Outcome replace(TeleportDestination newDestination) {
        return new Outcome(newDestination, new TextComponent(""), false);
    }

    public Outcome deny(Component reason) {
        return new Outcome(this, reason, true);
    }

    public record Outcome(TeleportDestination destination, Component reason, boolean denied) {}
}
