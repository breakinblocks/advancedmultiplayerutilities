package com.breakinblocks.amu.api;

import com.breakinblocks.amu.util.TimeFormat;
import com.breakinblocks.amu.util.Translations;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

@FunctionalInterface
public interface TeleportResult {
    TeleportResult SUCCESS = new TeleportResult() {
        @Override
        public int report(ServerPlayer player) {
            return 1;
        }

        @Override
        public boolean isSuccess() {
            return true;
        }
    };
    TeleportResult ALREADY_REPORTED = player -> 0;
    TeleportResult DIMENSION_NOT_FOUND = failed(Translations.translatable("amu.teleport.dimension_not_found"));
    TeleportResult UNKNOWN_DESTINATION = failed(Translations.translatable("amu.teleport.unknown_destination"));
    TeleportResult PREVENTED = failed(Translations.translatable("amu.teleport.prevented"));
    TeleportResult NOT_FROM_HERE = failed(Translations.translatable("amu.teleport.not_from_here"));
    TeleportResult NOT_TO_HERE = failed(Translations.translatable("amu.teleport.not_to_here"));

    int report(ServerPlayer player);

    default boolean isSuccess() {
        return false;
    }

    static TeleportResult failed(Component message) {
        return player -> {
            player.displayClientMessage(message.copy().withStyle(ChatFormatting.RED), false);
            return 0;
        };
    }

    static TeleportResult onCooldown(long remainingMillis) {
        return player -> {
            player.displayClientMessage(
                    Translations.translatable("amu.teleport.on_cooldown", TimeFormat.pretty(remainingMillis / 1000L))
                            .withStyle(ChatFormatting.RED),
                    false);
            return 0;
        };
    }
}
