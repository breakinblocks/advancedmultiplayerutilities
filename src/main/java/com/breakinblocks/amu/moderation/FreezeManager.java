package com.breakinblocks.amu.moderation;

import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.util.Dimensions;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.WorldServer;

public final class FreezeManager {
    private static final Set<String> ALLOWED_COMMANDS =
            new HashSet<>(Arrays.asList("msg", "tell", "w", "r", "pm", "m"));

    private FreezeManager() {}

    public static boolean isFrozen(EntityPlayerMP player) {
        return PlayerDataStore.get(player.getUniqueID())
                .map(PlayerData::isFrozen)
                .orElse(false);
    }

    public static void freeze(EntityPlayerMP target) {
        PlayerDataStore.getOrCreate(target).ifPresent(data -> data.setFrozen(true, TeleportPos.of(target)));
        target.sendMessage(Text.color(Translations.translatable("amu.freeze.frozen"), TextFormatting.RED));
    }

    public static void unfreeze(EntityPlayerMP target) {
        PlayerDataStore.getOrCreate(target).ifPresent(data -> data.setFrozen(false, null));
        target.sendMessage(Text.color(Translations.translatable("amu.freeze.unfrozen"), TextFormatting.GREEN));
    }

    public static boolean allowsCommand(String rootLiteral) {
        return ALLOWED_COMMANDS.contains(rootLiteral);
    }

    public static void tick(MinecraftServer server) {
        boolean notify = server.getTickCounter() % 20 == 0;
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
            PlayerData data = PlayerDataStore.get(player.getUniqueID()).orElse(null);
            if (data == null || !data.isFrozen() || data.frozenPos() == null) {
                continue;
            }
            TeleportPos anchor = data.frozenPos();
            Vec3d target = new Vec3d(
                    anchor.pos().getX() + 0.5D,
                    anchor.pos().getY(),
                    anchor.pos().getZ() + 0.5D);
            WorldServer world = Dimensions.world(server, anchor.dimension());
            if (world == null) {
                continue;
            }
            if (player.dimension != anchor.dimension()
                    || player.getPositionVector().squareDistanceTo(target) > 0.01D) {
                float yaw = anchor.yRot() == null ? player.rotationYaw : anchor.yRot();
                float pitch = anchor.xRot() == null ? player.rotationPitch : anchor.xRot();
                Dimensions.teleport(player, anchor.dimension(), target.x, target.y, target.z, yaw, pitch);
                player.motionX = 0.0D;
                player.motionY = 0.0D;
                player.motionZ = 0.0D;
            }
            if (notify) {
                player.sendStatusMessage(
                        Text.color(Translations.translatable("amu.freeze.frozen"), TextFormatting.RED), true);
            }
        }
    }
}
