package com.breakinblocks.amu.api;

import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.TimeFormat;
import com.breakinblocks.amu.util.Translations;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

@FunctionalInterface
public interface TeleportResult {
    TeleportResult SUCCESS = new TeleportResult() {
        @Override
        public int report(EntityPlayerMP player) {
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

    int report(EntityPlayerMP player);

    default boolean isSuccess() {
        return false;
    }

    static TeleportResult failed(IChatComponent message) {
        return player -> {
            player.addChatMessage(Text.color(message.createCopy(), EnumChatFormatting.RED));
            return 0;
        };
    }

    static TeleportResult onCooldown(long remainingMillis) {
        return player -> {
            player.addChatMessage(Text.color(
                    Translations.translatable("amu.teleport.on_cooldown", TimeFormat.pretty(remainingMillis / 1000L)),
                    EnumChatFormatting.RED));
            return 0;
        };
    }
}
