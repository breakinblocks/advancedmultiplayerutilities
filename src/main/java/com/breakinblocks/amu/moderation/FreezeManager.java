package com.breakinblocks.amu.moderation;

import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.util.Dimensions;
import com.breakinblocks.amu.util.Players;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;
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
        target.addChatMessage(Text.color(Translations.translatable("amu.freeze.frozen"), EnumChatFormatting.RED));
    }

    public static void unfreeze(EntityPlayerMP target) {
        PlayerDataStore.getOrCreate(target).ifPresent(data -> data.setFrozen(false, null));
        target.addChatMessage(Text.color(Translations.translatable("amu.freeze.unfrozen"), EnumChatFormatting.GREEN));
    }

    public static boolean allowsCommand(String rootLiteral) {
        return ALLOWED_COMMANDS.contains(rootLiteral);
    }

    public static void tick(MinecraftServer server) {
        boolean notify = server.getTickCounter() % 100 == 0;
        for (EntityPlayerMP player : Players.all(server)) {
            PlayerData data = PlayerDataStore.get(player.getUniqueID()).orElse(null);
            if (data == null || !data.isFrozen() || data.frozenPos() == null) {
                continue;
            }
            TeleportPos anchor = data.frozenPos();
            double targetX = anchor.pos().x() + 0.5D;
            double targetY = anchor.pos().y();
            double targetZ = anchor.pos().z() + 0.5D;
            WorldServer world = Dimensions.world(server, anchor.dimension());
            if (world == null) {
                continue;
            }
            double dx = player.posX - targetX;
            double dy = player.posY - targetY;
            double dz = player.posZ - targetZ;
            if (player.dimension != anchor.dimension() || dx * dx + dy * dy + dz * dz > 0.01D) {
                float yaw = anchor.yRot() == null ? player.rotationYaw : anchor.yRot();
                float pitch = anchor.xRot() == null ? player.rotationPitch : anchor.xRot();
                Dimensions.teleport(player, anchor.dimension(), targetX, targetY, targetZ, yaw, pitch);
                player.motionX = 0.0D;
                player.motionY = 0.0D;
                player.motionZ = 0.0D;
            }
            if (notify) {
                player.addChatMessage(
                        Text.color(Translations.translatable("amu.freeze.frozen"), EnumChatFormatting.RED));
            }
        }
    }
}
