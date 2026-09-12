package com.breakinblocks.amu.commands;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

public final class CommandUtil {
    private CommandUtil() {
    }

    @Nullable
    public static ServerPlayer player(CommandSourceStack source) {
        return source.getEntity() instanceof ServerPlayer player ? player : null;
    }

    public static boolean isPlayer(CommandSourceStack source) {
        return player(source) != null;
    }
}
