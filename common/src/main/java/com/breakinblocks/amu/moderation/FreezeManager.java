package com.breakinblocks.amu.moderation;

import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.util.Translations;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class FreezeManager {
    private static final Set<String> ALLOWED_COMMANDS = Set.of("msg", "tell", "w", "r", "pm", "m");

    private FreezeManager() {}

    public static boolean isFrozen(ServerPlayer player) {
        return PlayerDataStore.get(player.getUUID()).map(PlayerData::isFrozen).orElse(false);
    }

    public static void freeze(ServerPlayer target) {
        PlayerDataStore.getOrCreate(target).ifPresent(data -> data.setFrozen(true, TeleportPos.of(target)));
        target.displayClientMessage(
                Translations.translatable("amu.freeze.frozen").withStyle(ChatFormatting.RED), false);
    }

    public static void unfreeze(ServerPlayer target) {
        PlayerDataStore.getOrCreate(target).ifPresent(data -> data.setFrozen(false, null));
        target.displayClientMessage(
                Translations.translatable("amu.freeze.unfrozen").withStyle(ChatFormatting.GREEN), false);
    }

    public static boolean allowsCommand(String rootLiteral) {
        return ALLOWED_COMMANDS.contains(rootLiteral);
    }

    public static void tick(MinecraftServer server) {
        boolean notify = server.getTickCount() % 20 == 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PlayerData data = PlayerDataStore.get(player.getUUID()).orElse(null);
            if (data == null || !data.isFrozen() || data.frozenPos() == null) {
                continue;
            }
            TeleportPos anchor = data.frozenPos();
            Vec3 target = Vec3.atBottomCenterOf(anchor.pos());
            ServerLevel level = server.getLevel(anchor.dimension());
            if (level == null) {
                continue;
            }
            if (player.getLevel() != level || player.position().distanceToSqr(target) > 0.01D) {
                float yaw = anchor.yRot() == null ? player.getYRot() : anchor.yRot();
                float pitch = anchor.xRot() == null ? player.getXRot() : anchor.xRot();
                player.teleportTo(level, target.x, target.y, target.z, yaw, pitch);
                player.setDeltaMovement(Vec3.ZERO);
            }
            if (notify) {
                player.displayClientMessage(
                        Translations.translatable("amu.freeze.frozen").withStyle(ChatFormatting.RED), true);
            }
        }
    }
}
